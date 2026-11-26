package project.inventorymanager.forecasting;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class MonthlyDemandSeriesTest {
    private static final double DELTA = 1e-9;
    private static final YearMonth FROM = YearMonth.of(2026, 1);
    private static final YearMonth TO = YearMonth.of(2026, 3);

    @Test
    @DisplayName("Shipments are summed per month, months without demand are zero")
    void build_pointsInRange_monthlySums() {
        List<DemandPoint> points = List.of(
                point(1L, 2026, 1, 3),
                point(1L, 2026, 1, 2),
                point(1L, 2026, 3, 4),
                point(1L, 2025, 12, 100));
        assertArrayEquals(new double[]{5, 0, 4},
                MonthlyDemandSeries.build(points, FROM, TO), DELTA);
    }

    @Test
    @DisplayName("Series are built separately for every product")
    void buildByProduct_twoProducts_separateSeries() {
        List<DemandPoint> points = List.of(point(1L, 2026, 2, 1), point(2L, 2026, 3, 7));
        Map<Long, double[]> result = MonthlyDemandSeries.buildByProduct(points, FROM, TO);
        assertEquals(2, result.size());
        assertArrayEquals(new double[]{0, 1, 0}, result.get(1L), DELTA);
        assertArrayEquals(new double[]{0, 0, 7}, result.get(2L), DELTA);
        assertEquals(3, MonthlyDemandSeries.length(FROM, TO));
    }

    private static DemandPoint point(Long productId, int year, int month, long quantity) {
        return new DemandPoint(productId, LocalDateTime.of(year, month, 10, 12, 0), quantity);
    }
}
