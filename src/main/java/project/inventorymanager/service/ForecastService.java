package project.inventorymanager.service;

import project.inventorymanager.dto.forecast.ProductForecastResponseDto;
import project.inventorymanager.dto.forecast.ReplenishmentResponseDto;
import project.inventorymanager.forecasting.EvaluationReport;

public interface ForecastService {
    ProductForecastResponseDto getForecast(Long productId);

    ReplenishmentResponseDto getRecommendations(boolean onlyReorderNeeded);

    EvaluationReport evaluateAccuracy();
}
