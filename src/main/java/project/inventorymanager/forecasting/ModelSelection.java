package project.inventorymanager.forecasting;

public record ModelSelection(
        DemandClassification classification,
        ForecastModel model,
        double forecast,
        Double mae,
        Double rmse,
        Double mase,
        int validationPeriods,
        int candidatesEvaluated) {
}
