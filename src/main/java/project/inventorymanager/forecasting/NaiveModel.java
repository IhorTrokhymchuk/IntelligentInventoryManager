package project.inventorymanager.forecasting;

public class NaiveModel implements ForecastModel {
    @Override
    public String getName() {
        return "NAIVE";
    }

    @Override
    public Double getAlpha() {
        return null;
    }

    @Override
    public double forecast(double[] history) {
        ForecastModels.requireHistory(history);
        return history[history.length - 1];
    }
}
