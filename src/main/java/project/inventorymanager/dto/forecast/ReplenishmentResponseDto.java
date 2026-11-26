package project.inventorymanager.dto.forecast;

import java.util.List;

public record ReplenishmentResponseDto(
        double leadTimeMonths,
        double reviewPeriodMonths,
        double serviceLevel,
        int productsTotal,
        int productsToReorder,
        List<ReplenishmentRecommendationDto> recommendations) {
}
