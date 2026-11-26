package project.inventorymanager.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import project.inventorymanager.dto.forecast.ProductForecastResponseDto;
import project.inventorymanager.dto.forecast.ReplenishmentRecommendationDto;
import project.inventorymanager.dto.forecast.ReplenishmentResponseDto;
import project.inventorymanager.forecasting.DemandClass;
import project.inventorymanager.forecasting.DemandClassifier;
import project.inventorymanager.forecasting.DemandPoint;
import project.inventorymanager.forecasting.EvaluationReport;
import project.inventorymanager.forecasting.ForecastEvaluator;
import project.inventorymanager.forecasting.ModelSelector;
import project.inventorymanager.forecasting.ReplenishmentCalculator;
import project.inventorymanager.model.product.Product;
import project.inventorymanager.repositoryservice.InventoryActionRepositoryService;
import project.inventorymanager.repositoryservice.InventoryRepositoryService;
import project.inventorymanager.repositoryservice.ProductRepositoryService;

@ExtendWith(MockitoExtension.class)
class ForecastServiceImplTest {
    private static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-11-15T10:00:00Z"), ZoneOffset.UTC);
    private static final YearMonth FIRST_MONTH = YearMonth.of(2024, 11);
    private static final int HISTORY_MONTHS = 24;
    private static final double DELTA = 1e-9;
    @Mock
    private ProductRepositoryService productRepositoryService;
    @Mock
    private InventoryActionRepositoryService inventoryActionRepositoryService;
    @Mock
    private InventoryRepositoryService inventoryRepositoryService;
    private ForecastServiceImpl forecastService;

    @BeforeEach
    void setUp() {
        DemandClassifier classifier = new DemandClassifier();
        ModelSelector selector = new ModelSelector(classifier, 12);
        forecastService = new ForecastServiceImpl(
                productRepositoryService,
                inventoryActionRepositoryService,
                inventoryRepositoryService,
                selector,
                new ForecastEvaluator(selector, classifier),
                new ReplenishmentCalculator(0.5, 1, 0.95),
                CLOCK,
                HISTORY_MONTHS,
                3,
                6);
    }

    @Test
    @DisplayName("Forecast uses the last 24 complete months and returns a 3-month horizon")
    void getForecast_constantDemand_flatForecastAndFullHistory() {
        when(productRepositoryService.getById(1L)).thenReturn(product(1L, "Filter"));
        when(inventoryActionRepositoryService.getShipments(
                eq(1L), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(constantDemand(1L, 10));

        ProductForecastResponseDto result = forecastService.getForecast(1L);

        assertEquals(HISTORY_MONTHS, result.history().size());
        assertEquals("2024-11", result.history().get(0).period());
        assertEquals("2026-10", result.history().get(HISTORY_MONTHS - 1).period());
        assertEquals(3, result.forecast().size());
        assertEquals("2026-11", result.forecast().get(0).period());
        assertEquals(10.0, result.forecast().get(0).value(), DELTA);
        assertEquals(DemandClass.SMOOTH, result.demandClass());
        verify(inventoryActionRepositoryService).getShipments(1L,
                LocalDateTime.of(2024, 11, 1, 0, 0), LocalDateTime.of(2026, 11, 1, 0, 0));
    }

    @Test
    @DisplayName("Product below reorder point is recommended first with order up to target")
    void getRecommendations_lowStock_reorderRecommendedFirst() {
        stubRecommendationData();

        ReplenishmentResponseDto result = forecastService.getRecommendations(false);

        assertEquals(2, result.productsTotal());
        assertEquals(1, result.productsToReorder());
        ReplenishmentRecommendationDto top = result.recommendations().get(0);
        assertEquals(1L, top.productId().longValue());
        assertTrue(top.reorderNeeded());
        assertEquals(0, top.safetyStock());
        assertEquals(5, top.reorderPoint());
        assertEquals(15, top.targetLevel());
        assertEquals(12, top.orderQuantity());
        ReplenishmentRecommendationDto other = result.recommendations().get(1);
        assertFalse(other.reorderNeeded());
        assertEquals(0, other.currentStock());
    }

    @Test
    @DisplayName("Only products that need reorder are returned when filter is on")
    void getRecommendations_onlyReorderNeeded_filtersList() {
        stubRecommendationData();

        ReplenishmentResponseDto result = forecastService.getRecommendations(true);

        assertEquals(1, result.recommendations().size());
        assertEquals(2, result.productsTotal());
    }

    @Test
    @DisplayName("Accuracy report contains every product with enough history")
    void evaluateAccuracy_varyingDemand_productEvaluated() {
        List<DemandPoint> points = new ArrayList<>();
        for (int i = 0; i < HISTORY_MONTHS; i++) {
            points.add(new DemandPoint(1L,
                    FIRST_MONTH.plusMonths(i).atDay(5).atTime(12, 0), 5L + i % 3));
        }
        when(inventoryActionRepositoryService.getShipments(
                any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(points);

        EvaluationReport report = forecastService.evaluateAccuracy();

        assertEquals(1, report.productsEvaluated());
        assertEquals(6, report.testPeriods());
        assertEquals(3, report.overall().size());
    }

    private void stubRecommendationData() {
        when(productRepositoryService.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(product(2L, "B"), product(1L, "A"))));
        when(inventoryActionRepositoryService.getShipments(
                any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(constantDemand(1L, 10));
        when(inventoryRepositoryService.getStockLevels()).thenReturn(Map.of(1L, 3L));
    }

    private static List<DemandPoint> constantDemand(Long productId, long quantity) {
        List<DemandPoint> points = new ArrayList<>();
        for (int i = 0; i < HISTORY_MONTHS; i++) {
            points.add(new DemandPoint(productId,
                    FIRST_MONTH.plusMonths(i).atDay(10).atTime(12, 0), quantity));
        }
        return points;
    }

    private static Product product(Long id, String name) {
        Product product = new Product();
        product.setId(id);
        product.setName(name);
        product.setUniqCode("CODE-" + id);
        return product;
    }
}
