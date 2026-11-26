package project.inventorymanager.forecasting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class NormalDistributionTest {
    private static final double DELTA = 1e-6;

    @Test
    @DisplayName("Quantiles match standard normal tables")
    void inverseCdf_commonServiceLevels_tableValues() {
        assertEquals(0.0, NormalDistribution.inverseCdf(0.5), DELTA);
        assertEquals(1.281552, NormalDistribution.inverseCdf(0.90), DELTA);
        assertEquals(1.644854, NormalDistribution.inverseCdf(0.95), DELTA);
        assertEquals(2.326348, NormalDistribution.inverseCdf(0.99), DELTA);
        assertEquals(-2.326348, NormalDistribution.inverseCdf(0.01), DELTA);
    }

    @Test
    @DisplayName("Probability outside (0, 1) is rejected")
    void inverseCdf_invalidProbability_throwsException() {
        assertThrows(IllegalArgumentException.class, () -> NormalDistribution.inverseCdf(1));
    }
}
