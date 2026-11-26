package project.inventorymanager.demodata;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SyntheticDemandGeneratorTest {
    @Test
    @DisplayName("Same seed produces the same series")
    void generate_sameSeed_sameSeries() {
        long[] first = new SyntheticDemandGenerator(7).generate(DemandProfile.LUMPY, 24);
        long[] second = new SyntheticDemandGenerator(7).generate(DemandProfile.LUMPY, 24);
        assertArrayEquals(first, second);
    }

    @Test
    @DisplayName("Smooth profile has demand every month")
    void generate_smoothProfile_noZeroMonths() {
        long[] series = new SyntheticDemandGenerator(1).generate(DemandProfile.SMOOTH, 36);
        assertEquals(36, series.length);
        assertTrue(Arrays.stream(series).allMatch(value -> value >= 1));
    }

    @Test
    @DisplayName("Intermittent profile has zero months and sizes from 1 to 3")
    void generate_intermittentProfile_sporadicSmallSizes() {
        long[] series = new SyntheticDemandGenerator(3).generate(DemandProfile.INTERMITTENT, 36);
        assertTrue(Arrays.stream(series).anyMatch(value -> value == 0));
        assertTrue(Arrays.stream(series).allMatch(value -> value >= 0 && value <= 3));
    }

    @Test
    @DisplayName("Profiles are assigned according to their shares")
    void forIndex_hundredProducts_sharesRespected() {
        Map<DemandProfile, Integer> counts = new EnumMap<>(DemandProfile.class);
        for (int i = 0; i < 100; i++) {
            counts.merge(DemandProfile.forIndex(i, 100), 1, Integer::sum);
        }
        assertEquals(20, counts.get(DemandProfile.SMOOTH).intValue());
        assertEquals(20, counts.get(DemandProfile.ERRATIC).intValue());
        assertEquals(35, counts.get(DemandProfile.INTERMITTENT).intValue());
        assertEquals(25, counts.get(DemandProfile.LUMPY).intValue());
    }
}
