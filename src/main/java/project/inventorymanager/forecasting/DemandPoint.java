package project.inventorymanager.forecasting;

import java.time.LocalDateTime;

public record DemandPoint(Long productId, LocalDateTime createdAt, Long quantity) {
}
