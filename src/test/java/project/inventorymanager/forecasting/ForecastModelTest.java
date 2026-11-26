package project.inventorymanager.forecasting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ForecastModelTest {
    private static final double DELTA = 1e-9;
    private static final double[] INTERMITTENT = {0, 0, 3, 0, 0, 0, 3};

    @Test
    @DisplayName("SES with alpha 0.5: 10 -> 11 -> 12.5")
    void ses_knownSeries_expectedLevel() {
        assertEquals(12.5, new SesModel(0.5).forecast(new double[]{10, 12, 14}), DELTA);
    }

    @Test
    @DisplayName("SMA uses only the last window periods")
    void sma_longerHistory_averageOfWindow() {
        assertEquals(46.0 / 3, new SmaModel(3).forecast(new double[]{10, 12, 14, 20}), DELTA);
    }

    @Test
    @DisplayName("SMA with window longer than history averages all periods")
    void sma_shortHistory_averageOfAll() {
        assertEquals(11.0, new SmaModel(6).forecast(new double[]{10, 12}), DELTA);
        assertNull(new SmaModel(6).getAlpha());
        assertEquals("SMA_6", new SmaModel(6).getName());
    }

    @Test
    @DisplayName("Naive forecast equals the last observation")
    void naive_anySeries_lastValue() {
        assertEquals(7.0, new NaiveModel().forecast(new double[]{1, 4, 7}), DELTA);
    }

    @Test
    @DisplayName("Croston: size 3, interval 3 -> 3.5, forecast 3 / 3.5")
    void croston_intermittentSeries_sizeDividedByInterval() {
        assertEquals(3.0 / 3.5, new CrostonModel(0.5).forecast(INTERMITTENT), DELTA);
    }

    @Test
    @DisplayName("SBA applies the (1 - alpha / 2) correction to Croston")
    void sba_intermittentSeries_correctedCroston() {
        assertEquals(0.75 * 3.0 / 3.5, new SbaModel(0.5).forecast(INTERMITTENT), DELTA);
        assertEquals("SBA", new SbaModel(0.5).getName());
    }

    @Test
    @DisplayName("Croston returns zero when there was no demand")
    void croston_noDemand_zero() {
        assertEquals(0.0, new CrostonModel(0.1).forecast(new double[]{0, 0, 0}), DELTA);
    }

    @Test
    @DisplayName("Invalid parameters are rejected")
    void models_invalidParameters_throwException() {
        assertThrows(IllegalArgumentException.class, () -> new SesModel(0));
        assertThrows(IllegalArgumentException.class, () -> new CrostonModel(1.5));
        assertThrows(IllegalArgumentException.class, () -> new SmaModel(0));
        assertThrows(IllegalArgumentException.class,
                () -> new SesModel(0.2).forecast(new double[0]));
    }
}
