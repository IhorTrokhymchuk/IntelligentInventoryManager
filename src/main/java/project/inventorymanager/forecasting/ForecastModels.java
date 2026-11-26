package project.inventorymanager.forecasting;

final class ForecastModels {
    private ForecastModels() {
    }

    static void requireHistory(double[] history) {
        if (history == null || history.length == 0) {
            throw new IllegalArgumentException("History must contain at least one period");
        }
    }

    static double requireAlpha(double alpha) {
        if (alpha <= 0 || alpha > 1) {
            throw new IllegalArgumentException("Alpha must be in (0, 1], got: " + alpha);
        }
        return alpha;
    }
}
