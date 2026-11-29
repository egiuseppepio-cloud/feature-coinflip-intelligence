package dev.coinflipintelligence.reconstruction;

import dev.coinflipintelligence.model.CoinFlipOutcome;
import dev.coinflipintelligence.model.GameState;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CoinFlipGameTrackerTest {
    @Test void reconstructsPublishedChallengeAndResult() {
        CoinFlipGameTracker tracker = new CoinFlipGameTracker();
        assertTrue(tracker.accept("A new CoinFlip challenge has been published").isEmpty());
        assertEquals(GameState.PUBLISHED, tracker.state());
        assertEquals(CoinFlipOutcome.HEADS, tracker.accept("The result is HEADS").orElseThrow());
        assertEquals(GameState.RESULT_DETECTED, tracker.state());
        tracker.markCompleted();
        assertEquals(GameState.COMPLETED, tracker.state());
        assertFalse(tracker.isActive());
    }
    @Test void ignoresUnrelatedResultWhenNoCoinflipWasObserved() {
        CoinFlipGameTracker tracker = new CoinFlipGameTracker();
        assertTrue(tracker.accept("The weather is sunny and heads up").isEmpty());
        assertEquals(GameState.UNKNOWN, tracker.state());
    }
    @Test void ambiguousResultIsNotAccepted() {
        CoinFlipGameTracker tracker = new CoinFlipGameTracker();
        tracker.accept("CoinFlip started");
        assertTrue(tracker.accept("Heads or tails?").isEmpty());
    }
}
