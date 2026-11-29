package dev.coinflipintelligence.stats;

public final class PredictionEngine {
    private static final long MINIMUM_SCREENING_SAMPLE = 200;

    public PredictionReport evaluate(long heads, long tails) {
        if (heads < 0 || tails < 0) throw new IllegalArgumentException("Outcome counts cannot be negative");
        long n = heads + tails;
        double pHeads = StatisticsMath.betaBinomialPosteriorMean(heads, tails, 1.0, 1.0);
        StatisticsMath.Interval interval = StatisticsMath.wilsonInterval(heads, n, 1.959963984540054);
        boolean candidate = n >= MINIMUM_SCREENING_SAMPLE
                && !(interval.lower() <= 0.5 && interval.upper() >= 0.5);
        // Historical deviation is not proof of predictive power or exploitable edge.
        return new PredictionReport(n, pHeads, 1.0 - pHeads, interval, candidate, false,
                candidate ? "SEGNALE DA VALIDARE: nessun vantaggio operativo dimostrato"
                        : "NEUTRALE: nessun vantaggio statistico validato");
    }
}
