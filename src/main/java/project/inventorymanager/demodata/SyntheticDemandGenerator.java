package project.inventorymanager.demodata;

import java.util.Random;

/**
 * Generates reproducible monthly demand series for a given profile.
 * The same seed always produces the same data set.
 */
public class SyntheticDemandGenerator {
    private static final double SEASON_AMPLITUDE = 0.2;
    private static final int MONTHS_IN_YEAR = 12;
    private final Random random;

    public SyntheticDemandGenerator(long seed) {
        this.random = new Random(seed);
    }

    public long[] generate(DemandProfile profile, int months) {
        if (months < 1) {
            throw new IllegalArgumentException("Months must be positive");
        }
        return switch (profile) {
            case SMOOTH -> smooth(months);
            case ERRATIC -> erratic(months);
            case INTERMITTENT -> intermittent(months);
            case LUMPY -> lumpy(months);
            default -> throw new IllegalArgumentException("Unknown profile: " + profile);
        };
    }

    public Random getRandom() {
        return random;
    }

    private long[] smooth(int months) {
        double base = 8 + random.nextDouble() * 22;
        double trend = (random.nextDouble() - 0.5) * 0.02;
        int phase = random.nextInt(MONTHS_IN_YEAR);
        long[] series = new long[months];
        for (int i = 0; i < months; i++) {
            double level = base * season(i, phase) * (1 + trend * i);
            double value = level + random.nextGaussian() * 0.2 * level;
            series[i] = Math.max(1, Math.round(value));
        }
        return series;
    }

    private long[] erratic(int months) {
        double base = 5 + random.nextDouble() * 15;
        int phase = random.nextInt(MONTHS_IN_YEAR);
        long[] series = new long[months];
        for (int i = 0; i < months; i++) {
            double value = base * season(i, phase) * logNormal(0.9);
            series[i] = Math.max(1, Math.round(value));
        }
        return series;
    }

    private long[] intermittent(int months) {
        double probability = 0.25 + random.nextDouble() * 0.35;
        long[] series = new long[months];
        for (int i = 0; i < months; i++) {
            if (random.nextDouble() < probability) {
                series[i] = 1 + random.nextInt(3);
            }
        }
        return series;
    }

    private long[] lumpy(int months) {
        double probability = 0.15 + random.nextDouble() * 0.3;
        long[] series = new long[months];
        for (int i = 0; i < months; i++) {
            if (random.nextDouble() < probability) {
                series[i] = 1 + Math.round(4 * logNormal(1.0));
            }
        }
        return series;
    }

    private double season(int month, int phase) {
        return 1 + SEASON_AMPLITUDE * Math.sin(2 * Math.PI * (month + phase) / MONTHS_IN_YEAR);
    }

    private double logNormal(double sigma) {
        return Math.exp(sigma * random.nextGaussian() - sigma * sigma / 2);
    }
}
