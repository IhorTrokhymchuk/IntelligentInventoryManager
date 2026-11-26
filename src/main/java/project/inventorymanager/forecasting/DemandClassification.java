package project.inventorymanager.forecasting;

public record DemandClassification(
        DemandClass demandClass,
        double adi,
        double cv2,
        int nonZeroPeriods,
        int totalPeriods) {
}
