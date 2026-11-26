package project.inventorymanager.forecasting;

/**
 * Classifies a demand series by average demand interval (ADI) and squared
 * coefficient of variation of non-zero demand sizes (CV2).
 */
public class DemandClassifier {
    public static final double ADI_THRESHOLD = 1.32;
    public static final double CV2_THRESHOLD = 0.49;

    public DemandClassification classify(double[] series) {
        if (series == null || series.length == 0) {
            throw new IllegalArgumentException("Demand series must not be empty");
        }
        int nonZero = 0;
        double sum = 0;
        for (double value : series) {
            if (value > 0) {
                nonZero++;
                sum += value;
            }
        }
        double adi = nonZero == 0 ? series.length : (double) series.length / nonZero;
        double cv2 = 0;
        if (nonZero > 1) {
            double mean = sum / nonZero;
            double squares = 0;
            for (double value : series) {
                if (value > 0) {
                    squares += (value - mean) * (value - mean);
                }
            }
            double variance = squares / nonZero;
            cv2 = variance / (mean * mean);
        }
        return new DemandClassification(
                resolveClass(adi, cv2), adi, cv2, nonZero, series.length);
    }

    private DemandClass resolveClass(double adi, double cv2) {
        boolean frequent = adi < ADI_THRESHOLD;
        boolean stable = cv2 < CV2_THRESHOLD;
        if (frequent) {
            return stable ? DemandClass.SMOOTH : DemandClass.ERRATIC;
        }
        return stable ? DemandClass.INTERMITTENT : DemandClass.LUMPY;
    }
}
