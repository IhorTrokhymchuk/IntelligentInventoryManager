package project.inventorymanager.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import project.inventorymanager.dto.forecast.ProductForecastResponseDto;
import project.inventorymanager.dto.forecast.ReplenishmentResponseDto;
import project.inventorymanager.forecasting.EvaluationReport;
import project.inventorymanager.service.ForecastService;

@Tag(name = "Forecasting", description = "Demand forecasting and replenishment recommendations")
@RestController
@RequiredArgsConstructor
public class ForecastController {
    private final ForecastService forecastService;

    @GetMapping("/forecast/{productId}")
    @PreAuthorize("hasAuthority('EMPLOYEE')")
    @Operation(summary = "Get demand forecast for product",
            description = "Classifies the demand pattern, selects the forecasting model "
                    + "with the lowest validation error and returns history and forecast")
    public ProductForecastResponseDto getForecast(@PathVariable Long productId) {
        return forecastService.getForecast(productId);
    }

    @GetMapping("/replenishment/recommendations")
    @PreAuthorize("hasAuthority('EMPLOYEE')")
    @Operation(summary = "Get replenishment recommendations",
            description = "Safety stock, reorder point and order quantity for every product")
    public ReplenishmentResponseDto getRecommendations(
            @RequestParam(defaultValue = "false") boolean onlyReorderNeeded) {
        return forecastService.getRecommendations(onlyReorderNeeded);
    }

    @GetMapping("/analytics/forecast-accuracy")
    @PreAuthorize("hasAuthority('EMPLOYEE')")
    @Operation(summary = "Evaluate forecast accuracy",
            description = "Rolling-origin comparison of adaptive model selection "
                    + "with SES and naive forecasts on the last test periods")
    public EvaluationReport getForecastAccuracy() {
        return forecastService.evaluateAccuracy();
    }
}
