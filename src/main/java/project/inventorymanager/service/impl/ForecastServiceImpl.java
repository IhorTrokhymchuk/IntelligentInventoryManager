package project.inventorymanager.service.impl;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import project.inventorymanager.dto.forecast.ForecastPeriodDto;
import project.inventorymanager.dto.forecast.ProductForecastResponseDto;
import project.inventorymanager.dto.forecast.ReplenishmentRecommendationDto;
import project.inventorymanager.dto.forecast.ReplenishmentResponseDto;
import project.inventorymanager.forecasting.DemandClassification;
import project.inventorymanager.forecasting.DemandPoint;
import project.inventorymanager.forecasting.EvaluationReport;
import project.inventorymanager.forecasting.ForecastEvaluator;
import project.inventorymanager.forecasting.ModelSelection;
import project.inventorymanager.forecasting.ModelSelector;
import project.inventorymanager.forecasting.MonthlyDemandSeries;
import project.inventorymanager.forecasting.ReplenishmentCalculator;
import project.inventorymanager.forecasting.ReplenishmentPlan;
import project.inventorymanager.model.product.Product;
import project.inventorymanager.repositoryservice.InventoryActionRepositoryService;
import project.inventorymanager.repositoryservice.InventoryRepositoryService;
import project.inventorymanager.repositoryservice.ProductRepositoryService;
import project.inventorymanager.service.ForecastService;

@Service
@Transactional(readOnly = true)
public class ForecastServiceImpl implements ForecastService {
    private static final double ROUNDING_SCALE = 100.0;
    private final ProductRepositoryService productRepositoryService;
    private final InventoryActionRepositoryService inventoryActionRepositoryService;
    private final InventoryRepositoryService inventoryRepositoryService;
    private final ModelSelector modelSelector;
    private final ForecastEvaluator forecastEvaluator;
    private final ReplenishmentCalculator replenishmentCalculator;
    private final Clock clock;
    private final int historyMonths;
    private final int horizonMonths;
    private final int testPeriods;

    public ForecastServiceImpl(
            ProductRepositoryService productRepositoryService,
            InventoryActionRepositoryService inventoryActionRepositoryService,
            InventoryRepositoryService inventoryRepositoryService,
            ModelSelector modelSelector,
            ForecastEvaluator forecastEvaluator,
            ReplenishmentCalculator replenishmentCalculator,
            Clock clock,
            @Value("${forecast.history-months:24}") int historyMonths,
            @Value("${forecast.horizon-months:3}") int horizonMonths,
            @Value("${forecast.test-periods:6}") int testPeriods) {
        this.productRepositoryService = productRepositoryService;
        this.inventoryActionRepositoryService = inventoryActionRepositoryService;
        this.inventoryRepositoryService = inventoryRepositoryService;
        this.modelSelector = modelSelector;
        this.forecastEvaluator = forecastEvaluator;
        this.replenishmentCalculator = replenishmentCalculator;
        this.clock = clock;
        this.historyMonths = historyMonths;
        this.horizonMonths = horizonMonths;
        this.testPeriods = testPeriods;
    }

    @Override
    public ProductForecastResponseDto getForecast(Long productId) {
        Product product = productRepositoryService.getById(productId);
        YearMonth to = lastCompleteMonth();
        YearMonth from = firstHistoryMonth(to);
        List<DemandPoint> points = inventoryActionRepositoryService.getShipments(
                productId, startOf(from), endOf(to));
        double[] series = MonthlyDemandSeries.build(points, from, to);
        ModelSelection selection = modelSelector.select(series);
        List<ForecastPeriodDto> history = new ArrayList<>();
        for (int i = 0; i < series.length; i++) {
            history.add(new ForecastPeriodDto(from.plusMonths(i).toString(), series[i]));
        }
        List<ForecastPeriodDto> forecast = new ArrayList<>();
        for (int h = 1; h <= horizonMonths; h++) {
            forecast.add(new ForecastPeriodDto(
                    to.plusMonths(h).toString(), round(selection.forecast())));
        }
        DemandClassification classification = selection.classification();
        return new ProductForecastResponseDto(
                product.getId(),
                product.getName(),
                product.getUniqCode(),
                classification.demandClass(),
                round(classification.adi()),
                round(classification.cv2()),
                selection.model().getName(),
                selection.model().getAlpha(),
                round(selection.mae()),
                round(selection.mase()),
                selection.candidatesEvaluated(),
                selection.validationPeriods(),
                history,
                forecast);
    }

    @Override
    public ReplenishmentResponseDto getRecommendations(boolean onlyReorderNeeded) {
        YearMonth to = lastCompleteMonth();
        YearMonth from = firstHistoryMonth(to);
        Map<Long, double[]> seriesByProduct = loadSeries(from, to);
        Map<Long, Long> stockLevels = inventoryRepositoryService.getStockLevels();
        int length = MonthlyDemandSeries.length(from, to);
        List<Product> products = productRepositoryService.findAll(Pageable.unpaged())
                .getContent();
        List<ReplenishmentRecommendationDto> recommendations = new ArrayList<>();
        for (Product product : products) {
            double[] series = seriesByProduct.getOrDefault(product.getId(), new double[length]);
            long stock = stockLevels.getOrDefault(product.getId(), 0L);
            recommendations.add(recommend(product, series, stock));
        }
        int toReorder = (int) recommendations.stream()
                .filter(ReplenishmentRecommendationDto::reorderNeeded)
                .count();
        List<ReplenishmentRecommendationDto> result = recommendations.stream()
                .filter(dto -> !onlyReorderNeeded || dto.reorderNeeded())
                .sorted(Comparator
                        .comparing(ReplenishmentRecommendationDto::reorderNeeded).reversed()
                        .thenComparing(Comparator.comparingLong(
                                ReplenishmentRecommendationDto::orderQuantity).reversed())
                        .thenComparing(ReplenishmentRecommendationDto::productName))
                .toList();
        return new ReplenishmentResponseDto(
                replenishmentCalculator.getLeadTimePeriods(),
                replenishmentCalculator.getReviewPeriods(),
                replenishmentCalculator.getServiceLevel(),
                products.size(),
                toReorder,
                result);
    }

    @Override
    public EvaluationReport evaluateAccuracy() {
        YearMonth to = lastCompleteMonth();
        YearMonth from = firstHistoryMonth(to);
        return forecastEvaluator.evaluate(loadSeries(from, to).values(), testPeriods);
    }

    private ReplenishmentRecommendationDto recommend(
            Product product, double[] series, long stock) {
        ModelSelection selection = modelSelector.select(series);
        double sigma = selection.rmse() != null ? selection.rmse() : standardDeviation(series);
        ReplenishmentPlan plan = replenishmentCalculator.calculate(
                selection.forecast(), sigma, stock);
        return new ReplenishmentRecommendationDto(
                product.getId(),
                product.getName(),
                product.getUniqCode(),
                stock,
                selection.classification().demandClass(),
                selection.model().getName(),
                selection.model().getAlpha(),
                round(selection.forecast()),
                round(selection.mase()),
                plan.safetyStock(),
                plan.reorderPoint(),
                plan.targetLevel(),
                plan.orderQuantity(),
                plan.reorderNeeded());
    }

    private Map<Long, double[]> loadSeries(YearMonth from, YearMonth to) {
        List<DemandPoint> points = inventoryActionRepositoryService.getShipments(
                startOf(from), endOf(to));
        return MonthlyDemandSeries.buildByProduct(points, from, to);
    }

    private YearMonth lastCompleteMonth() {
        return YearMonth.now(clock).minusMonths(1);
    }

    private YearMonth firstHistoryMonth(YearMonth to) {
        return to.minusMonths(historyMonths - 1L);
    }

    private static LocalDateTime startOf(YearMonth month) {
        return month.atDay(1).atStartOfDay();
    }

    private static LocalDateTime endOf(YearMonth month) {
        return month.plusMonths(1).atDay(1).atStartOfDay();
    }

    private static double standardDeviation(double[] series) {
        double mean = 0;
        for (double value : series) {
            mean += value;
        }
        mean /= series.length;
        double squares = 0;
        for (double value : series) {
            squares += (value - mean) * (value - mean);
        }
        return Math.sqrt(squares / series.length);
    }

    private static double round(double value) {
        return Math.round(value * ROUNDING_SCALE) / ROUNDING_SCALE;
    }

    private static Double round(Double value) {
        return value == null ? null : round(value.doubleValue());
    }
}
