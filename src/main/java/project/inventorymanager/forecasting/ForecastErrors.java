package project.inventorymanager.forecasting;

import java.util.Arrays;

/**
 * Forecast accuracy measures based on rolling-origin (one-step-ahead) evaluation.
 */
public final class ForecastErrors {
    private ForecastErrors() {
    }

    /**
     * Fits the model on series[0..t) and compares the forecast with series[t]
     * for each of the last {@code periods} points of the series.
     */
    public static ValidationResult rollingOrigin(
            ForecastModel model, double[] series, int periods) {
        if (periods < 1 || periods >= series.length) {
            throw new IllegalArgumentException("Invalid number of validation periods: "
                    + periods + " for series of length " + series.length);
        }
        double absSum = 0;
        double squareSum = 0;
        double signedSum = 0;
        for (int t = series.length - periods; t < series.length; t++) {
            double forecast = model.forecast(Arrays.copyOfRange(series, 0, t));
            double error = forecast - series[t];
            absSum += Math.abs(error);
            squareSum += error * error;
            signedSum += error;
        }
        return new ValidationResult(
                absSum / periods, Math.sqrt(squareSum / periods), signedSum / periods);
    }

    /**
     * Mean absolute error of the naive forecast on the first {@code length} points.
     * Used as the scale of MASE.
     */
    public static double naiveScale(double[] series, int length) {
        if (length < 2) {
            return 0;
        }
        double sum = 0;
        for (int i = 1; i < length; i++) {
            sum += Math.abs(series[i] - series[i - 1]);
        }
        return sum / (length - 1);
    }
}
