package dev.coinflipintelligence.reconstruction;

import dev.coinflipintelligence.model.CoinFlipGame;
import dev.coinflipintelligence.model.GameState;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CoinFlipGameTrackerTest {
    @Test
    void reconstructsCreatedGameAndUpdatesItWhenSpinning() {
        CoinFlipGameTracker tracker = new CoinFlipGameTracker();

        CoinFlipGame created = tracker.observe(
                "COINFLIP ▶ You have successfully created a coinflip for $1k.",
                "game", "session-1", 100L
        ).orElseThrow();

        assertEquals(GameState.PUBLISHED.name(), created.state());
        assertEquals("$1K", created.amount());
        assertEquals("YOU", created.creator());
        assertEquals(1, tracker.observedGames());

        CoinFlipGame spinning = tracker.observe(
                "CoinFlip GUI: Coinflips - Spinning....",
                "screen", "session-1", 200L
        ).orElseThrow();

        assertEquals(created.gameId(), spinning.gameId());
        assertEquals(GameState.ANIMATION.name(), spinning.state());
        assertEquals(2, spinning.eventCount());
        assertEquals(1, tracker.activeGameCount());
    }

    @Test
    void storesWinnerAnnouncementsAsCompletedGamesWithoutInventingCoinSide() {
        CoinFlipGameTracker tracker = new CoinFlipGameTracker();

        CoinFlipGame game = tracker.observe(
                "COINFLIP ▶ ImNotStryker has won a coinflip of $200k against selofy!",
                "game", "session-1", 300L
        ).orElseThrow();

        assertEquals(GameState.COMPLETED.name(), game.state());
        assertEquals("ImNotStryker", game.winner());
        assertEquals("selofy", game.opponent());
        assertEquals("$200K", game.amount());
        assertNull(game.outcome());
        assertFalse(tracker.isActive());
    }

    @Test
    void recordsOnlyExplicitDirectionalOutcome() {
        CoinFlipGameTracker tracker = new CoinFlipGameTracker();
        tracker.observe("A new CoinFlip challenge has been published", "game", "s", 1L);

        CoinFlipGame result = tracker.observe(
                "The result is HEADS", "game", "s", 2L
        ).orElseThrow();
        assertEquals("HEADS", result.outcome());
        assertEquals(GameState.COMPLETED.name(), result.state());
        assertEquals(0, tracker.activeGameCount());
    }

    @Test
    void doesNotTreatHeadsUpOrHeadsOrTailsAsAnOutcome() {
        CoinFlipGameTracker tracker = new CoinFlipGameTracker();
        tracker.observe("A new CoinFlip challenge has been published", "game", "s", 1L);

        CoinFlipGame update = tracker.observe(
                "Heads up, the coinflip is still spinning", "game", "s", 2L
        ).orElseThrow();
        assertNull(update.outcome());
        assertTrue(tracker.isActive());

        assertTrue(tracker.observe("Heads or tails?", "game", "s", 3L).isEmpty());
        assertTrue(tracker.isActive());
    }

    @Test
    void ignoresGenericCoinflipInventoryScreenTitle() {
        CoinFlipGameTracker tracker = new CoinFlipGameTracker();
        assertTrue(tracker.observe(
                "CoinFlip GUI: Coinflip (1/1)", "screen", "s", 1L
        ).isEmpty());
        assertEquals(GameState.UNKNOWN, tracker.state());
        assertEquals(0, tracker.observedGames());
    }

    @Test
    void ignoresCasualCoinflipChatAndDoesNotMutateActiveGame() {
        CoinFlipGameTracker tracker = new CoinFlipGameTracker();
        assertTrue(tracker.observe(
                "someone coin flip me", "game", "s", 1L
        ).isEmpty());
        assertEquals(0, tracker.observedGames());

        CoinFlipGame created = tracker.observe(
                "You have successfully created a coinflip for $1k",
                "game", "s", 2L
        ).orElseThrow();
        assertTrue(tracker.observe("someone coin flip me", "game", "s", 3L).isEmpty());

        CoinFlipGame spinning = tracker.observe(
                "CoinFlip GUI: Coinflips - Spinning....", "screen", "s", 4L
        ).orElseThrow();
        assertEquals(created.gameId(), spinning.gameId());
        assertEquals(2, spinning.eventCount());
    }

    @Test
    void doesNotGuessWhichConcurrentGameAnUnidentifiedScreenOrOutcomeBelongsTo() {
        CoinFlipGameTracker tracker = new CoinFlipGameTracker();
        tracker.observe("You have successfully created a coinflip for $1k", "game", "s", 1L);
        tracker.observe("You have successfully created a coinflip for $2k", "game", "s", 2L);

        assertEquals(2, tracker.activeGameCount());
        assertEquals("AMBIGUOUS (2)", tracker.stateSummary());
        assertTrue(tracker.observe(
                "CoinFlip GUI: Coinflips - Spinning....", "screen", "s", 3L
        ).isEmpty());
        assertTrue(tracker.observe("The result is HEADS", "game", "s", 4L).isEmpty());
        assertEquals(2, tracker.activeGameCount());
        assertEquals(2, tracker.observedGames());
    }

    @Test
    void ignoresUnrelatedMessageWithoutActiveGame() {
        CoinFlipGameTracker tracker = new CoinFlipGameTracker();
        assertTrue(tracker.observe(
                "The weather is sunny and heads up", "chat", null, 1L
        ).isEmpty());
        assertEquals(GameState.UNKNOWN, tracker.state());
    }
}
