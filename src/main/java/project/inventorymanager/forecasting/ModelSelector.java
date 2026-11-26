package project.inventorymanager.forecasting;

import java.util.ArrayList;
import java.util.List;

/**
 * Adaptive model selection: the demand pattern defines the pool of candidate
 * models, each candidate (with every smoothing constant from the grid) is
 * evaluated by rolling-origin validation and the one with the lowest MAE wins.
 */
public class ModelSelector {
    public static final double[] ALPHA_GRID = {0.05, 0.1, 0.15, 0.2, 0.25, 0.3, 0.4, 0.5};
    public static final double DEFAULT_SES_ALPHA = 0.2;
    public static final double DEFAULT_SBA_ALPHA = 0.1;
    private static final int MIN_TRAINING_PERIODS = 3;
    private final DemandClassifier classifier;
    private final int validationPeriods;

    public ModelSelector(DemandClassifier classifier, int validationPeriods) {
        if (validationPeriods < 1) {
            throw new IllegalArgumentException("Validation periods must be positive");
        }
        this.classifier = classifier;
        this.validationPeriods = validationPeriods;
    }

    public ModelSelection select(double[] history) {
        DemandClassification classification = classifier.classify(history);
        int validation = Math.min(validationPeriods, history.length - MIN_TRAINING_PERIODS);
        if (validation < 1) {
            ForecastModel fallback = defaultModel(classification.demandClass());
            return new ModelSelection(classification, fallback, fallback.forecast(history),
                    null, null, null, 0, 0);
        }
        List<ForecastModel> candidates = candidatesFor(classification.demandClass());
        ForecastModel best = null;
        ValidationResult bestResult = null;
        for (ForecastModel candidate : candidates) {
            ValidationResult result = ForecastErrors.rollingOrigin(candidate, history, validation);
            if (bestResult == null || result.mae() < bestResult.mae()) {
                best = candidate;
                bestResult = result;
            }
        }
        double scale = ForecastErrors.naiveScale(history, history.length - validation);
        Double mase = scale > 0 ? bestResult.mae() / scale : null;
        return new ModelSelection(classification, best, best.forecast(history),
                bestResult.mae(), bestResult.rmse(), mase, validation, candidates.size());
    }

    public List<ForecastModel> candidatesFor(DemandClass demandClass) {
        List<ForecastModel> candidates = new ArrayList<>();
        if (demandClass.isIntermittentLike()) {
            for (double alpha : ALPHA_GRID) {
                candidates.add(new CrostonModel(alpha));
            }
            for (double alpha : ALPHA_GRID) {
                candidates.add(new SbaModel(alpha));
            }
        } else {
            candidates.add(new SmaModel(3));
            candidates.add(new SmaModel(6));
            for (double alpha : ALPHA_GRID) {
                candidates.add(new SesModel(alpha));
            }
        }
        return candidates;
    }

    private ForecastModel defaultModel(DemandClass demandClass) {
        return demandClass.isIntermittentLike()
                ? new SbaModel(DEFAULT_SBA_ALPHA)
                : new SesModel(DEFAULT_SES_ALPHA);
    }
}
