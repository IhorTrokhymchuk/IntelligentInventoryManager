package project.inventorymanager.forecasting;

import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Aggregates shipment records into monthly demand series.
 */
public final class MonthlyDemandSeries {
    private MonthlyDemandSeries() {
    }

    public static int length(YearMonth from, YearMonth to) {
        if (to.isBefore(from)) {
            throw new IllegalArgumentException("Period end is before period start");
        }
        return (int) ChronoUnit.MONTHS.between(from, to) + 1;
    }

    public static double[] build(List<DemandPoint> points, YearMonth from, YearMonth to) {
        double[] series = new double[length(from, to)];
        for (DemandPoint point : points) {
            addPoint(series, point, from, to);
        }
        return series;
    }

    public static Map<Long, double[]> buildByProduct(
            List<DemandPoint> points, YearMonth from, YearMonth to) {
        int length = length(from, to);
        Map<Long, double[]> result = new HashMap<>();
        for (DemandPoint point : points) {
            double[] series = result.computeIfAbsent(
                    point.productId(), id -> new double[length]);
            addPoint(series, point, from, to);
        }
        return result;
    }

    private static void addPoint(
            double[] series, DemandPoint point, YearMonth from, YearMonth to) {
        YearMonth month = YearMonth.from(point.createdAt());
        if (month.isBefore(from) || month.isAfter(to)) {
            return;
        }
        int index = (int) ChronoUnit.MONTHS.between(from, month);
        series[index] += point.quantity();
    }
}
