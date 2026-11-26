package project.inventorymanager.forecasting;

/**
 * One-step-ahead forecasting model. The forecast is a flat level that is used
 * for every period of the forecast horizon.
 */
public interface ForecastModel {
    String getName();

    Double getAlpha();

    double forecast(double[] history);
}
