package project.inventorymanager.dto.forecast;

import project.inventorymanager.forecasting.DemandClass;

public record ReplenishmentRecommendationDto(
        Long productId,
        String productName,
        String uniqCode,
        long currentStock,
        DemandClass demandClass,
        String model,
        Double alpha,
        double forecastPerMonth,
        Double mase,
        long safetyStock,
        long reorderPoint,
        long targetLevel,
        long orderQuantity,
        boolean reorderNeeded) {
}
