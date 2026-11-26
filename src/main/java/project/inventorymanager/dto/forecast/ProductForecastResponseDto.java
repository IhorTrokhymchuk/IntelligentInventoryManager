package project.inventorymanager.dto.forecast;

import java.util.List;
import project.inventorymanager.forecasting.DemandClass;

public record ProductForecastResponseDto(
        Long productId,
        String productName,
        String uniqCode,
        DemandClass demandClass,
        double adi,
        double cv2,
        String model,
        Double alpha,
        Double mae,
        Double mase,
        int candidatesEvaluated,
        int validationPeriods,
        List<ForecastPeriodDto> history,
        List<ForecastPeriodDto> forecast) {
}
