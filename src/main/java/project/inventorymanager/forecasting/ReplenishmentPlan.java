package project.inventorymanager.forecasting;

public record ReplenishmentPlan(
        long safetyStock,
        long reorderPoint,
        long targetLevel,
        long orderQuantity,
        boolean reorderNeeded) {
}
