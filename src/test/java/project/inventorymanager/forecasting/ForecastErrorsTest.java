package project.inventorymanager.forecasting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ForecastErrorsTest {
    private static final double DELTA = 1e-9;

    @Test
    @DisplayName("Rolling origin: naive forecasts 2 and 3 against 3 and 4")
    void rollingOrigin_naiveModel_expectedErrors() {
        ValidationResult result = ForecastErrors.rollingOrigin(
                new NaiveModel(), new double[]{1, 2, 3, 4}, 2);
        assertEquals(1.0, result.mae(), DELTA);
        assertEquals(1.0, result.rmse(), DELTA);
        assertEquals(-1.0, result.bias(), DELTA);
    }

    @Test
    @DisplayName("MASE scale is the in-sample MAE of the naive forecast")
    void naiveScale_knownSeries_meanAbsoluteDifference() {
        assertEquals(1.5, ForecastErrors.naiveScale(new double[]{1, 3, 2, 100}, 3), DELTA);
        assertEquals(0.0, ForecastErrors.naiveScale(new double[]{5}, 1), DELTA);
    }

    @Test
    @DisplayName("Validation window must leave training data")
    void rollingOrigin_invalidPeriods_throwsException() {
        assertThrows(IllegalArgumentException.class,
                () -> ForecastErrors.rollingOrigin(new NaiveModel(), new double[]{1, 2}, 2));
    }
}
