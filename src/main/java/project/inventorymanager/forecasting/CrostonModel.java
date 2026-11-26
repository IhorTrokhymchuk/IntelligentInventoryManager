package project.inventorymanager.forecasting;

/**
 * Croston's method: separate exponential smoothing of non-zero demand sizes
 * and of intervals between them. Forecast = size / interval.
 */
public class CrostonModel implements ForecastModel {
    private final double alpha;

    public CrostonModel(double alpha) {
        this.alpha = ForecastModels.requireAlpha(alpha);
    }

    @Override
    public String getName() {
        return "CROSTON";
    }

    @Override
    public Double getAlpha() {
        return alpha;
    }

    @Override
    public double forecast(double[] history) {
        ForecastModels.requireHistory(history);
        double size = 0;
        double interval = 0;
        int periodsSinceDemand = 1;
        boolean initialized = false;
        for (double value : history) {
            if (value > 0) {
                if (initialized) {
                    size = size + alpha * (value - size);
                    interval = interval + alpha * (periodsSinceDemand - interval);
                } else {
                    size = value;
                    interval = periodsSinceDemand;
                    initialized = true;
                }
                periodsSinceDemand = 1;
            } else {
                periodsSinceDemand++;
            }
        }
        if (!initialized) {
            return 0;
        }
        return correction() * size / interval;
    }

    protected double correction() {
        return 1;
    }
}
