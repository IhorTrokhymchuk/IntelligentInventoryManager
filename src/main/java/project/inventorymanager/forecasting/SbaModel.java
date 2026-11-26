package project.inventorymanager.forecasting;

/**
 * Syntetos-Boylan approximation: Croston forecast multiplied by (1 - alpha / 2)
 * to remove the positive bias of the original method.
 */
public class SbaModel extends CrostonModel {
    public SbaModel(double alpha) {
        super(alpha);
    }

    @Override
    public String getName() {
        return "SBA";
    }

    @Override
    protected double correction() {
        return 1 - getAlpha() / 2;
    }
}
