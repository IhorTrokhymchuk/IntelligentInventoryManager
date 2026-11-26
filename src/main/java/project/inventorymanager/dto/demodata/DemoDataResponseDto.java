package project.inventorymanager.dto.demodata;

public record DemoDataResponseDto(
        long seed,
        int products,
        int months,
        String fromMonth,
        String toMonth,
        long shipments,
        long replenishments) {
}
