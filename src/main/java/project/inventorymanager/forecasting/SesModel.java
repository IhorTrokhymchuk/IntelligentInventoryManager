package project.inventorymanager.forecasting;

/**
 * Simple exponential smoothing: F(t+1) = alpha * Y(t) + (1 - alpha) * F(t).
 */
public class SesModel implements ForecastModel {
    private final double alpha;

    public SesModel(double alpha) {
        this.alpha = ForecastModels.requireAlpha(alpha);
    }

    @Override
    public String getName() {
        return "SES";
    }

    @Override
    public Double getAlpha() {
        return alpha;
    }

    @Override
    public double forecast(double[] history) {
        ForecastModels.requireHistory(history);
        double level = history[0];
        for (int i = 1; i < history.length; i++) {
            level = alpha * history[i] + (1 - alpha) * level;
        }
        return level;
    }
}
