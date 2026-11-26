package project.inventorymanager.forecasting;

import java.util.List;

public record EvaluationReport(
        int productsEvaluated,
        int testPeriods,
        int adaptiveBetterThanSes,
        List<MethodScore> overall,
        List<ClassScore> byClass) {
}
