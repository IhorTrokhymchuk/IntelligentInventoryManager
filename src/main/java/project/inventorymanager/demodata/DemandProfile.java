package project.inventorymanager.demodata;

/**
 * Demand profiles used for synthetic data. Shares reflect a typical small spare
 * parts assortment: few fast movers and many slow, sporadic items.
 */
public enum DemandProfile {
    SMOOTH(0.20),
    ERRATIC(0.20),
    INTERMITTENT(0.35),
    LUMPY(0.25);

    private final double share;

    DemandProfile(double share) {
        this.share = share;
    }

    public double getShare() {
        return share;
    }

    public static DemandProfile forIndex(int index, int total) {
        double position = (index + 0.5) / total;
        double cumulative = 0;
        for (DemandProfile profile : values()) {
            cumulative += profile.share;
            if (position < cumulative) {
                return profile;
            }
        }
        return LUMPY;
    }
}
