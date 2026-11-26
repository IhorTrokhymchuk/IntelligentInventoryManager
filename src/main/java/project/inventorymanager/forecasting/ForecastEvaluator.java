package project.inventorymanager.forecasting;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Out-of-sample comparison of the adaptive model selection with baseline methods.
 * The last {@code testPeriods} points of every series are hidden; for each of them
 * the whole selection procedure is run on the preceding data only (rolling origin).
 */
public class ForecastEvaluator {
    public static final String ADAPTIVE = "ADAPTIVE";
    public static final String SES = "SES_0.2";
    public static final String NAIVE = "NAIVE";
    public static final int MIN_TRAINING_PERIODS = 12;
    private static final List<String> METHODS = List.of(ADAPTIVE, SES, NAIVE);
    private final ModelSelector selector;
    private final DemandClassifier classifier;
    private final ForecastModel sesBaseline = new SesModel(ModelSelector.DEFAULT_SES_ALPHA);
    private final ForecastModel naiveBaseline = new NaiveModel();

    public ForecastEvaluator(ModelSelector selector, DemandClassifier classifier) {
        this.selector = selector;
        this.classifier = classifier;
    }

    public EvaluationReport evaluate(Collection<double[]> seriesList, int testPeriods) {
        if (testPeriods < 1) {
            throw new IllegalArgumentException("Test periods must be positive");
        }
        Accumulator overall = new Accumulator();
        Map<DemandClass, Accumulator> byClass = new EnumMap<>(DemandClass.class);
        int adaptiveWins = 0;
        for (double[] series : seriesList) {
            int trainEnd = series.length - testPeriods;
            if (trainEnd < MIN_TRAINING_PERIODS) {
                continue;
            }
            double scale = ForecastErrors.naiveScale(series, trainEnd);
            if (scale <= 0) {
                continue;
            }
            double[] training = Arrays.copyOfRange(series, 0, trainEnd);
            DemandClass demandClass = classifier.classify(training).demandClass();
            double[][] scores = scoreSeries(series, trainEnd, scale);
            overall.add(scores);
            byClass.computeIfAbsent(demandClass, key -> new Accumulator()).add(scores);
            if (scores[0][1] < scores[1][1]) {
                adaptiveWins++;
            }
        }
        List<ClassScore> classScores = new ArrayList<>();
        byClass.forEach((demandClass, accumulator) -> classScores.add(
                new ClassScore(demandClass, accumulator.products, accumulator.toScores())));
        return new EvaluationReport(overall.products, testPeriods, adaptiveWins,
                overall.toScores(), classScores);
    }

    /**
     * Returns per-method [MAE, MASE, bias] for one series, in the order of METHODS.
     */
    private double[][] scoreSeries(double[] series, int trainEnd, double scale) {
        int periods = series.length - trainEnd;
        double[][] sums = new double[METHODS.size()][2];
        for (int t = trainEnd; t < series.length; t++) {
            double[] history = Arrays.copyOfRange(series, 0, t);
            double[] forecasts = {
                selector.select(history).forecast(),
                sesBaseline.forecast(history),
                naiveBaseline.forecast(history)
            };
            for (int m = 0; m < forecasts.length; m++) {
                double error = forecasts[m] - series[t];
                sums[m][0] += Math.abs(error);
                sums[m][1] += error;
            }
        }
        double[][] scores = new double[METHODS.size()][3];
        for (int m = 0; m < METHODS.size(); m++) {
            double mae = sums[m][0] / periods;
            scores[m][0] = mae;
            scores[m][1] = mae / scale;
            scores[m][2] = sums[m][1] / periods;
        }
        return scores;
    }

    private static class Accumulator {
        private final double[][] totals = new double[METHODS.size()][3];
        private int products;

        void add(double[][] scores) {
            products++;
            for (int m = 0; m < scores.length; m++) {
                for (int k = 0; k < scores[m].length; k++) {
                    totals[m][k] += scores[m][k];
                }
            }
        }

        List<MethodScore> toScores() {
            List<MethodScore> result = new ArrayList<>();
            for (int m = 0; m < METHODS.size(); m++) {
                double divisor = products == 0 ? 1 : products;
                result.add(new MethodScore(METHODS.get(m), totals[m][0] / divisor,
                        totals[m][1] / divisor, totals[m][2] / divisor));
            }
            return result;
        }
    }
}
