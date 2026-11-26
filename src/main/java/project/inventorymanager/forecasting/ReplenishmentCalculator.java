package project.inventorymanager.forecasting;

/**
 * Reorder point policy with periodic review:
 * SS = z * sigma * sqrt(L), ROP = d * L + SS, target = ROP + d * R.
 * An order up to the target level is recommended when stock is at or below ROP.
 */
public class ReplenishmentCalculator {
    private static final double EPSILON = 1e-9;
    private final double leadTimePeriods;
    private final double reviewPeriods;
    private final double serviceLevel;
    private final double zscore;

    public ReplenishmentCalculator(
            double leadTimePeriods, double reviewPeriods, double serviceLevel) {
        if (leadTimePeriods <= 0 || reviewPeriods <= 0) {
            throw new IllegalArgumentException("Lead time and review period must be positive");
        }
        this.leadTimePeriods = leadTimePeriods;
        this.reviewPeriods = reviewPeriods;
        this.serviceLevel = serviceLevel;
        this.zscore = NormalDistribution.inverseCdf(serviceLevel);
    }

    public ReplenishmentPlan calculate(
            double demandPerPeriod, double sigmaPerPeriod, long currentStock) {
        double demand = Math.max(0, demandPerPeriod);
        double sigma = Math.max(0, sigmaPerPeriod);
        long safetyStock = roundUp(zscore * sigma * Math.sqrt(leadTimePeriods));
        long reorderPoint = roundUp(demand * leadTimePeriods) + safetyStock;
        long targetLevel = reorderPoint + roundUp(demand * reviewPeriods);
        boolean reorderNeeded = currentStock <= reorderPoint && targetLevel > currentStock;
        long orderQuantity = reorderNeeded ? targetLevel - currentStock : 0;
        return new ReplenishmentPlan(
                safetyStock, reorderPoint, targetLevel, orderQuantity, reorderNeeded);
    }

    public double getLeadTimePeriods() {
        return leadTimePeriods;
    }

    public double getReviewPeriods() {
        return reviewPeriods;
    }

    public double getServiceLevel() {
        return serviceLevel;
    }

    private static long roundUp(double value) {
        return Math.max(0, (long) Math.ceil(value - EPSILON));
    }
}
