package project.inventorymanager.forecasting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DemandClassifierTest {
    private static final double DELTA = 1e-9;
    private final DemandClassifier classifier = new DemandClassifier();

    @Test
    @DisplayName("Regular demand with low variability is SMOOTH")
    void classify_regularDemand_smooth() {
        DemandClassification result = classifier.classify(new double[]{10, 12, 11, 9, 10, 12});
        assertEquals(DemandClass.SMOOTH, result.demandClass());
        assertEquals(1.0, result.adi(), DELTA);
    }

    @Test
    @DisplayName("Regular demand with high variability is ERRATIC")
    void classify_highlyVariableDemand_erratic() {
        DemandClassification result = classifier.classify(new double[]{1, 20, 2, 25, 1, 30});
        assertEquals(DemandClass.ERRATIC, result.demandClass());
    }

    @Test
    @DisplayName("Sporadic demand with stable sizes is INTERMITTENT, ADI and CV2 are exact")
    void classify_sporadicStableDemand_intermittent() {
        DemandClassification result = classifier.classify(
                new double[]{0, 2, 0, 4, 0, 0, 6, 0});
        assertEquals(DemandClass.INTERMITTENT, result.demandClass());
        assertEquals(8.0 / 3, result.adi(), DELTA);
        assertEquals(1.0 / 6, result.cv2(), DELTA);
        assertEquals(3, result.nonZeroPeriods());
        assertEquals(8, result.totalPeriods());
    }

    @Test
    @DisplayName("Sporadic demand with variable sizes is LUMPY")
    void classify_sporadicVariableDemand_lumpy() {
        DemandClassification result = classifier.classify(
                new double[]{0, 1, 0, 0, 20, 0, 0, 2, 0});
        assertEquals(DemandClass.LUMPY, result.demandClass());
        assertEquals(3.0, result.adi(), DELTA);
    }

    @Test
    @DisplayName("Series without demand is treated as INTERMITTENT")
    void classify_noDemand_intermittent() {
        DemandClassification result = classifier.classify(new double[]{0, 0, 0, 0});
        assertEquals(DemandClass.INTERMITTENT, result.demandClass());
        assertEquals(0, result.nonZeroPeriods());
    }

    @Test
    @DisplayName("Empty series is rejected")
    void classify_emptySeries_throwsException() {
        assertThrows(IllegalArgumentException.class, () -> classifier.classify(new double[0]));
    }
}
