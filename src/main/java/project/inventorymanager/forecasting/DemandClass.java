package project.inventorymanager.forecasting;

/**
 * Demand pattern categories by Syntetos-Boylan scheme (ADI and CV squared).
 */
public enum DemandClass {
    SMOOTH,
    ERRATIC,
    INTERMITTENT,
    LUMPY;

    public boolean isIntermittentLike() {
        return this == INTERMITTENT || this == LUMPY;
    }
}
