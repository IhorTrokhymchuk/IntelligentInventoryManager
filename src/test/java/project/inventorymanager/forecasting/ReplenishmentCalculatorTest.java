package project.inventorymanager.forecasting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ReplenishmentCalculatorTest {
    private final ReplenishmentCalculator calculator = new ReplenishmentCalculator(0.5, 1, 0.95);

    @Test
    @DisplayName("SS = ceil(1.645 * 4 * sqrt(0.5)) = 5, ROP = 5 + 5, target = 10 + 10")
    void calculate_lowStock_orderUpToTarget() {
        ReplenishmentPlan plan = calculator.calculate(10, 4, 8);
        assertEquals(5, plan.safetyStock());
        assertEquals(10, plan.reorderPoint());
        assertEquals(20, plan.targetLevel());
        assertEquals(12, plan.orderQuantity());
        assertTrue(plan.reorderNeeded());
    }

    @Test
    @DisplayName("Stock above reorder point needs no order")
    void calculate_enoughStock_noOrder() {
        ReplenishmentPlan plan = calculator.calculate(10, 4, 100);
        assertFalse(plan.reorderNeeded());
        assertEquals(0, plan.orderQuantity());
    }

    @Test
    @DisplayName("No demand and no stock needs no order")
    void calculate_zeroDemand_noOrder() {
        ReplenishmentPlan plan = calculator.calculate(0, 0, 0);
        assertFalse(plan.reorderNeeded());
        assertEquals(0, plan.reorderPoint());
    }

    @Test
    @DisplayName("Lead time must be positive")
    void constructor_invalidLeadTime_throwsException() {
        assertThrows(IllegalArgumentException.class,
                () -> new ReplenishmentCalculator(0, 1, 0.95));
    }
}
