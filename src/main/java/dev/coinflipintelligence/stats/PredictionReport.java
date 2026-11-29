package dev.coinflipintelligence.stats;
public record PredictionReport(long sampleSize, double probabilityHeads, double probabilityTails,
        StatisticsMath.Interval observedInterval, boolean possibleDeviation, boolean validatedEdge,
        String recommendation) {}
