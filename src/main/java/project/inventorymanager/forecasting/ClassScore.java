package project.inventorymanager.forecasting;

import java.util.List;

public record ClassScore(DemandClass demandClass, int products, List<MethodScore> scores) {
}
