package dev.coinflipintelligence.stats;

import dev.coinflipintelligence.model.CoinFlipGame;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PlayerStreakAnalyzerTest {
    private static CoinFlipGame game(String id, String session, String state, String source,
                                     String winner, String opponent, long time) {
        return new CoinFlipGame(id, session, state, time, time, source, "$1K",
                null, winner, opponent, null, time, 1);
    }

    @Test
    void calculatesWinLossStreaksAndDistinctOpponentsCaseInsensitively() {
        var games = List.of(
                game("1", "s", "COMPLETED", "game", "SeLoFy", "A", 100),
                game("2", "s", "COMPLETED", "game", "B", "selofy", 200),
                game("3", "s", "COMPLETED", "game", "C", "SELOFY", 300),
                game("4", "s", "COMPLETED", "game", "selofy", "D", 400),
                game("5", "s", "COMPLETED", "game", "E", "selofy", 500)
        );
        var report = new PlayerStreakAnalyzer().analyze(games, "s", "selofy");
        assertEquals(5, report.matches());
        assertEquals(2, report.wins());
        assertEquals(3, report.losses());
        assertEquals(5, report.distinctOpponents());
        assertEquals("LOSS", report.currentResult());
        assertEquals(2, report.currentStreak());
        assertEquals(2, report.longestWinStreak());
        assertEquals(2, report.longestLossStreak());
        assertTrue(report.chronologyReliable());
    }

    @Test
    void excludesChatIncompleteOtherSessionsAndUnrelatedPlayers() {
        var games = List.of(
                game("1", "s", "COMPLETED", "game", "winner", "selofy", 100),
                game("2", "s", "COMPLETED", "chat", "winner", "selofy", 200),
                game("3", "s", "INCOMPLETE", "game", "winner", "selofy", 300),
                game("4", "other", "COMPLETED", "game", "winner", "selofy", 400),
                game("5", "s", "COMPLETED", "game", "winner", "someoneElse", 500)
        );
        var report = new PlayerStreakAnalyzer().analyze(games, "s", "selofy");
        assertEquals(1, report.matches());
        assertEquals(1, report.losses());
    }

    @Test
    void deduplicatesRepeatedLocalGameIds() {
        var one = game("same", "s", "COMPLETED", "game", "winner", "selofy", 100);
        var duplicate = game("same", "s", "COMPLETED", "game", "winner", "selofy", 101);
        var report = new PlayerStreakAnalyzer().analyze(List.of(one, duplicate), "s", "selofy");
        assertEquals(1, report.matches());
    }

    @Test
    void flagsCoincidentTimestampsInsteadOfClaimingReliableChronology() {
        var games = List.of(
                game("1", "s", "COMPLETED", "game", "winner", "selofy", 100),
                game("2", "s", "COMPLETED", "game", "selofy", "winner", 100)
        );
        var report = new PlayerStreakAnalyzer().analyze(games, "s", "selofy");
        assertFalse(report.chronologyReliable());
    }

    @Test
    void doesNotInferAnyDirectionalCoinOutcome() {
        var game = game("1", "s", "COMPLETED", "game", "winner", "selofy", 100);
        assertNull(game.outcome());
        var report = new PlayerStreakAnalyzer().analyze(List.of(game), "s", "selofy");
        assertEquals(1, report.losses());
    }

    @Test
    void returnsEmptyReportForPlayerWithoutEligibleMatches() {
        var report = new PlayerStreakAnalyzer().analyze(List.of(), "s", "selofy");
        assertEquals(0, report.matches());
        assertNull(report.currentResult());
    }
}
