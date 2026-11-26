package project.inventorymanager.forecasting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import project.inventorymanager.demodata.DemandProfile;
import project.inventorymanager.demodata.SyntheticDemandGenerator;

class ForecastEvaluatorTest {
    private final DemandClassifier classifier = new DemandClassifier();
    private final ForecastEvaluator evaluator =
            new ForecastEvaluator(new ModelSelector(classifier, 12), classifier);

    @Test
    @DisplayName("Synthetic data set: all methods scored, adaptive is not worse than naive")
    void evaluate_syntheticSeries_reportForAllMethods() {
        SyntheticDemandGenerator generator = new SyntheticDemandGenerator(42);
        List<double[]> seriesList = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            long[] demand = generator.generate(DemandProfile.forIndex(i, 20), 24);
            seriesList.add(Arrays.stream(demand).asDoubleStream().toArray());
        }
        EvaluationReport report = evaluator.evaluate(seriesList, 6);
        assertTrue(report.productsEvaluated() > 0);
        assertEquals(6, report.testPeriods());
        assertEquals(ForecastEvaluator.ADAPTIVE, report.overall().get(0).method());
        assertEquals(ForecastEvaluator.SES, report.overall().get(1).method());
        assertEquals(ForecastEvaluator.NAIVE, report.overall().get(2).method());
        assertFalse(report.byClass().isEmpty());
        assertTrue(report.overall().get(0).mase() < report.overall().get(2).mase());
    }

    @Test
    @DisplayName("Series shorter than training plus test window are skipped")
    void evaluate_shortSeries_skipped() {
        EvaluationReport report = evaluator.evaluate(List.of(new double[10]), 6);
        assertEquals(0, report.productsEvaluated());
    }

    @Test
    @DisplayName("Test window must be positive")
    void evaluate_invalidTestPeriods_throwsException() {
        assertThrows(IllegalArgumentException.class, () -> evaluator.evaluate(List.of(), 0));
    }
}
