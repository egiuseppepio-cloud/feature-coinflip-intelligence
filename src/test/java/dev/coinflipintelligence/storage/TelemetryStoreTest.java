package dev.coinflipintelligence.storage;

import dev.coinflipintelligence.model.CoinFlipGame;
import dev.coinflipintelligence.model.CoinFlipOutcome;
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
            TelemetryEvent event = new TelemetryEvent("event-1", 200L, "game", "COINFLIP_TEXT", "The result is HEADS");
            store.saveGame(game);
            store.saveResult(event, game.gameId(), CoinFlipOutcome.HEADS);

            assertEquals(1, store.countResults());
            assertArrayEquals(new long[]{1, 0}, store.outcomeCounts());
            assertTrue(Files.readString(store.exportCsv(temp.resolve("result.csv"))).contains("HEADS"));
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
            assertEquals(0L, store.countResults());
            String csv = Files.readString(store.exportCsv(temp.resolve("backfill.csv")));
            assertTrue(csv.contains("$1K"));
            assertTrue(csv.contains("ImNotStryker"));
            assertTrue(csv.contains("selofy"));

            assertEquals(0L, CoinFlipHistoryRebuilder.rebuildIfEmpty(store, tracker));
            assertEquals(2L, store.countGames());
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
}
