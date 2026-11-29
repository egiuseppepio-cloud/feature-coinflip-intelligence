package dev.coinflipintelligence.stats;

public final class StatisticsMath {
    private StatisticsMath() {}
    public record Interval(double lower, double upper) {}

    public static Interval wilsonInterval(long successes, long trials, double z) {
        if (trials <= 0) return new Interval(0.0, 1.0);
        if (successes < 0 || successes > trials || !Double.isFinite(z) || z <= 0) {
            throw new IllegalArgumentException("Invalid binomial sample or z-score");
        }
        double n = trials;
        double p = successes / n;
        double z2 = z * z;
        double denominator = 1.0 + z2 / n;
        double center = (p + z2 / (2.0 * n)) / denominator;
        double margin = z * Math.sqrt((p * (1.0 - p) / n) + (z2 / (4.0 * n * n))) / denominator;
        return new Interval(Math.max(0.0, center - margin), Math.min(1.0, center + margin));
    }

    public static double betaBinomialPosteriorMean(long heads, long tails, double alpha, double beta) {
        if (heads < 0 || tails < 0 || alpha <= 0 || beta <= 0) {
            throw new IllegalArgumentException("Counts must be non-negative and priors positive");
        }
        return (heads + alpha) / (heads + tails + alpha + beta);
    }
}
