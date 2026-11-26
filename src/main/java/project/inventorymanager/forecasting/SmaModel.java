package project.inventorymanager.forecasting;

/**
 * Simple moving average over the last {@code window} periods.
 */
public class SmaModel implements ForecastModel {
    private final int window;

    public SmaModel(int window) {
        if (window < 1) {
            throw new IllegalArgumentException("Window must be positive");
        }
        this.window = window;
    }

    @Override
    public String getName() {
        return "SMA_" + window;
    }

    @Override
    public Double getAlpha() {
        return null;
    }

    @Override
    public double forecast(double[] history) {
        ForecastModels.requireHistory(history);
        int size = Math.min(window, history.length);
        double sum = 0;
        for (int i = history.length - size; i < history.length; i++) {
            sum += history[i];
        }
        return sum / size;
    }
}
