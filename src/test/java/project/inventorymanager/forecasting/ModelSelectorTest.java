package project.inventorymanager.forecasting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ModelSelectorTest {
    private static final double DELTA = 1e-9;
    private final ModelSelector selector = new ModelSelector(new DemandClassifier(), 12);

    @Test
    @DisplayName("Smooth demand: SMA/SES pool of 10 candidates")
    void select_smoothDemand_selectsFromSmoothPool() {
        double[] series = {20, 22, 19, 25, 21, 23, 20, 24, 22, 26, 21, 23,
            25, 22, 24, 27, 23, 25, 22, 26, 24, 28, 23, 25};
        ModelSelection selection = selector.select(series);
        assertEquals(DemandClass.SMOOTH, selection.classification().demandClass());
        assertEquals(10, selection.candidatesEvaluated());
        assertEquals(12, selection.validationPeriods());
        assertTrue(Set.of("SMA_3", "SMA_6", "SES").contains(selection.model().getName()));
        assertNotNull(selection.mase());
    }

    @Test
    @DisplayName("Intermittent demand: Croston/SBA pool of 16 candidates")
    void select_intermittentDemand_selectsCrostonFamily() {
        double[] series = {0, 3, 0, 1, 0, 0, 0, 0, 0, 3, 1, 0,
            0, 0, 0, 0, 3, 0, 0, 2, 0, 0, 2, 0};
        ModelSelection selection = selector.select(series);
        assertTrue(selection.classification().demandClass().isIntermittentLike());
        assertEquals(16, selection.candidatesEvaluated());
        assertTrue(Set.of("CROSTON", "SBA").contains(selection.model().getName()));
        assertNotNull(selection.model().getAlpha());
    }

    @Test
    @DisplayName("Constant demand is forecast exactly, MASE is undefined")
    void select_constantDemand_exactForecastWithoutMase() {
        double[] series = new double[12];
        Arrays.fill(series, 5);
        ModelSelection selection = selector.select(series);
        assertEquals(5.0, selection.forecast(), DELTA);
        assertEquals(0.0, selection.mae().doubleValue(), DELTA);
        assertNull(selection.mase());
        assertEquals(9, selection.validationPeriods());
    }

    @Test
    @DisplayName("Too short history falls back to default model without validation")
    void select_shortHistory_fallbackModel() {
        ModelSelection selection = selector.select(new double[]{4, 6, 5});
        assertEquals("SES", selection.model().getName());
        assertEquals(ModelSelector.DEFAULT_SES_ALPHA,
                selection.model().getAlpha().doubleValue(), DELTA);
        assertEquals(0, selection.validationPeriods());
        assertNull(selection.mae());
    }
}
