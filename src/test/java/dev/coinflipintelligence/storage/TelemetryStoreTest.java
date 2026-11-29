package dev.coinflipintelligence.storage;

import dev.coinflipintelligence.model.CoinFlipGame;
import dev.coinflipintelligence.model.CoinFlipOutcome;
import dev.coinflipintelligence.model.GameStateTransition;
import dev.coinflipintelligence.model.TelemetryEvent;
import dev.coinflipintelligence.reconstruction.CoinFlipHistoryRebuilder;
import dev.coinflipintelligence.reconstruction.CoinFlipGameTracker;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class TelemetryStoreTest {
    @TempDir Path temp;

    @Test
    void persistsGamesWithoutInventingAnOutcomeAndExportsThem() throws Exception {
        Path database = temp.resolve("history.sqlite");
        try (TelemetryStore store = new TelemetryStore(database)) {
            String session = store.startSession("local-test");
            CoinFlipGame game = new CoinFlipGame(
                    "game-1", session, "COMPLETED", 123L, 123L, "game",
                    "$200K", null, "ImNotStryker", "selofy", null, 123L, 1
            );
            store.saveGame(game);

            assertEquals(1, store.countGames());
            assertEquals(0, store.countResults());
            assertArrayEquals(new long[]{0, 0}, store.outcomeCounts());

            Path json = store.exportJson(temp.resolve("export.json"));
            Path csv = store.exportCsv(temp.resolve("results.csv"));
            assertTrue(Files.readString(json).contains("ImNotStryker"));
            String csvContent = Files.readString(csv);
            assertTrue(csvContent.contains("ImNotStryker"));
            assertTrue(csvContent.contains("$200K"));
            assertTrue(csvContent.contains("game-1"));
            store.endSession(session);
        }
    }

    @Test
    void persistsExplicitResultAndAssociatesItWithGame() throws Exception {
        try (TelemetryStore store = new TelemetryStore(temp.resolve("result.sqlite"))) {
            CoinFlipGame game = new CoinFlipGame(
                    "game-2", null, "COMPLETED", 100L, 200L, "game",
                    null, null, null, null, "HEADS", 200L, 2
            );
            TelemetryEvent event = new TelemetryEvent(
                    "event-1", 200L, "game", "COINFLIP_TEXT", "The result is HEADS"
            );
            store.saveGame(game);
            store.saveResult(event, game.gameId(), CoinFlipOutcome.HEADS);

            assertEquals(1, store.countResults());
            assertArrayEquals(new long[]{1, 0}, store.outcomeCounts());
            assertTrue(Files.readString(
                    store.exportCsv(temp.resolve("result.csv"))
            ).contains("HEADS"));
        }
    }

    @Test
    void deduplicatesOnlyNearIdenticalEventsWithinOneSession() throws Exception {
        try (TelemetryStore store = new TelemetryStore(temp.resolve("dedupe.sqlite"))) {
            String sessionA = store.startSession("server-a");
            String sessionB = store.startSession("server-b");

            assertTrue(store.saveEvent(sessionA, new TelemetryEvent(
                    "event-a1", 1_000L, "game", "COINFLIP_TEXT", "Same announcement"
            )));
            assertFalse(store.saveEvent(sessionA, new TelemetryEvent(
                    "event-a2", 1_100L, "game", "COINFLIP_TEXT", " same announcement "
            )));
            assertEquals(1, store.countEvents());

            assertTrue(store.saveEvent(sessionA, new TelemetryEvent(
                    "event-a3", 1_400L, "game", "COINFLIP_TEXT", "Same announcement"
            )));
            assertTrue(store.saveEvent(sessionB, new TelemetryEvent(
                    "event-b1", 1_050L, "game", "COINFLIP_TEXT", "Same announcement"
            )));
            assertEquals(3, store.countEvents());
        }
    }

    @Test
    void backfillIsAtomicAndCanBeRetriedAfterAStorageFailure() throws Exception {
        Path database = temp.resolve("atomic-backfill.sqlite");
        try (TelemetryStore store = new TelemetryStore(database)) {
            String session = store.startSession("local-test");
            store.saveEvent(session, new TelemetryEvent(
                    "legacy-1", 100L, "game", "COINFLIP_TEXT",
                    "COINFLIP ▶ You have successfully created a coinflip for $1k."
            ));
            store.saveEvent(session, new TelemetryEvent(
                    "legacy-2", 200L, "screen", "COINFLIP_TEXT",
                    "CoinFlip GUI: Coinflips - Spinning...."
            ));

            try (var connection = java.sql.DriverManager.getConnection("jdbc:sqlite:" + database);
                 var statement = connection.createStatement()) {
                statement.execute(
                        "CREATE TRIGGER fail_game_insert BEFORE INSERT ON games "
                                + "BEGIN SELECT RAISE(ABORT, 'simulated storage interruption'); END"
                );
            }

            CoinFlipGameTracker tracker = new CoinFlipGameTracker();
            assertThrows(java.sql.SQLException.class,
                    () -> CoinFlipHistoryRebuilder.rebuildIfEmpty(store, tracker));
            assertEquals(0, store.countGames());

            try (var connection = java.sql.DriverManager.getConnection("jdbc:sqlite:" + database);
                 var statement = connection.createStatement()) {
                statement.execute("DROP TRIGGER fail_game_insert");
            }

            assertEquals(1L, CoinFlipHistoryRebuilder.rebuildIfEmpty(store, tracker));
            assertEquals(1, store.countGames());
            assertEquals(0L, CoinFlipHistoryRebuilder.rebuildIfEmpty(store, tracker));
            assertEquals(1, store.countGames());
        }
    }

    @Test
    void backfillsLegacyTelemetryOnceWithoutGuessingCoinSide() throws Exception {
        try (TelemetryStore store = new TelemetryStore(temp.resolve("backfill.sqlite"))) {
            String session = store.startSession("local-test");
            store.saveEvent(session, new TelemetryEvent(
                    "legacy-1", 100L, "game", "COINFLIP_TEXT",
                    "COINFLIP ▶ You have successfully created a coinflip for $1k."
            ));
            store.saveEvent(session, new TelemetryEvent(
                    "legacy-2", 200L, "screen", "COINFLIP_TEXT",
                    "CoinFlip GUI: Coinflips - Spinning...."
            ));
            store.saveEvent(session, new TelemetryEvent(
                    "legacy-3", 300L, "game", "COINFLIP_TEXT",
                    "COINFLIP ▶ ImNotStryker has won a coinflip of $200k against selofy!"
            ));

            CoinFlipGameTracker tracker = new CoinFlipGameTracker();
            assertEquals(2L, CoinFlipHistoryRebuilder.rebuildIfEmpty(store, tracker));
            assertEquals(2L, store.countGames());
            assertEquals(3L, store.countStateTransitions());
            assertEquals(0L, store.countResults());
            String csv = Files.readString(store.exportCsv(temp.resolve("backfill.csv")));
            assertTrue(csv.contains("$1K"));
            assertTrue(csv.contains("ImNotStryker"));
            assertTrue(csv.contains("selofy"));

            assertEquals(0L, CoinFlipHistoryRebuilder.rebuildIfEmpty(store, tracker));
            assertEquals(2L, store.countGames());
            assertEquals(3L, store.countStateTransitions());
            String json = Files.readString(store.exportJson(temp.resolve("backfill.json")));
            assertTrue(json.contains("game_state_transitions"));
        }
    }

    @Test
    void savesLifecycleTransitionAuditIdempotently() throws Exception {
        try (TelemetryStore store = new TelemetryStore(temp.resolve("transitions.sqlite"))) {
            var transition = new GameStateTransition(
                    "game-timeout", "session-a", "ANIMATION", "INCOMPLETE",
                    10_000L, "No supported observation for 10000 ms; previous state was ANIMATION"
            );
            store.saveStateTransitions(java.util.List.of(transition, transition));
            assertEquals(1L, store.countStateTransitions());

            String json = Files.readString(store.exportJson(temp.resolve("transitions.json")));
            assertTrue(json.contains("INCOMPLETE"));
            assertTrue(json.contains("game-timeout"));
            assertTrue(json.contains("10000 ms"));
        }
    }

    @Test
    void migratesExistingVersion010DatabaseSchema() throws Exception {
        Path database = temp.resolve("legacy.sqlite");
        try (var connection = java.sql.DriverManager.getConnection("jdbc:sqlite:" + database);
             var statement = connection.createStatement()) {
            statement.execute("CREATE TABLE games (game_id TEXT PRIMARY KEY, session_id TEXT, state TEXT NOT NULL, started_at INTEGER NOT NULL, ended_at INTEGER)");
            statement.execute("CREATE TABLE results (result_id INTEGER PRIMARY KEY AUTOINCREMENT, event_key TEXT UNIQUE, observed_at INTEGER NOT NULL, outcome TEXT NOT NULL)");
        }

        try (TelemetryStore store = new TelemetryStore(database)) {
            CoinFlipGame game = new CoinFlipGame(
                    "legacy-game", null, "DISCOVERED", 100L, null, "screen",
                    null, null, null, null, null, 100L, 1
            );
            store.saveGame(game);
            assertEquals(1, store.countGames());
        }
    }
    @Test
    void playerHistoryProjectionIncludesOnlyCompletedGameChannelResultsInRequestedSession() throws Exception {
        try (TelemetryStore store = new TelemetryStore(temp.resolve("player-history.sqlite"))) {
            String session = store.startSession("local-test");
            String otherSession = store.startSession("other-test");
            store.saveGame(new CoinFlipGame("valid", session, "COMPLETED", 10L, 10L,
                    "game", "$1K", null, "Winner", "selofy", null, 10L, 1));
            store.saveGame(new CoinFlipGame("chat", session, "COMPLETED", 20L, 20L,
                    "chat", "$1K", null, "Winner", "selofy", null, 20L, 1));
            store.saveGame(new CoinFlipGame("incomplete", session, "INCOMPLETE", 30L, 30L,
                    "game", "$1K", null, "Winner", "selofy", null, 30L, 1));
            store.saveGame(new CoinFlipGame("other-session", otherSession, "COMPLETED", 40L, 40L,
                    "game", "$1K", null, "Winner", "selofy", null, 40L, 1));

            var eligible = store.loadCompletedGamesForSession(session);
            assertEquals(1, eligible.size());
            assertEquals("valid", eligible.get(0).gameId());
            assertEquals(java.util.List.of("selofy", "Winner"), store.loadPlayerNamesForSession(session));
            assertTrue(store.loadCompletedGamesForSession(null).isEmpty());
        }
    }

}
