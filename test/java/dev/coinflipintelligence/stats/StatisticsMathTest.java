package dev.coinflipintelligence.stats;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class StatisticsMathTest {
    @Test void emptySampleHasUninformativeInterval() {
        StatisticsMath.Interval interval = StatisticsMath.wilsonInterval(0, 0, 1.96);
        assertEquals(0.0, interval.lower());
        assertEquals(1.0, interval.upper());
    }
    @Test void balancedSampleIncludesFairProbability() {
        StatisticsMath.Interval interval = StatisticsMath.wilsonInterval(500, 1000, 1.96);
        assertTrue(interval.lower() < 0.5);
        assertTrue(interval.upper() > 0.5);
    }
    @Test void betaBinomialUsesUniformPrior() {
        assertEquals(0.5, StatisticsMath.betaBinomialPosteriorMean(0, 0, 1, 1));
        assertEquals(0.5, StatisticsMath.betaBinomialPosteriorMean(9, 9, 1, 1));
    }
    @Test void invalidCountsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> StatisticsMath.wilsonInterval(4, 3, 1.96));
        assertThrows(IllegalArgumentException.class, () -> StatisticsMath.betaBinomialPosteriorMean(-1, 0, 1, 1));
    }
}
