package dev.coinflipintelligence.integration;

import dev.coinflipintelligence.model.CoinFlipGame;
import dev.coinflipintelligence.model.TelemetryEvent;
import dev.coinflipintelligence.reconstruction.CoinFlipGameTracker;
import dev.coinflipintelligence.storage.TelemetryStore;
import dev.coinflipintelligence.telemetry.TelemetryCollector;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class TelemetryPipelineIntegrationTest {
    @TempDir Path temp;

    @Test
    void collectsReconstructsPersistsAndExportsWithoutInventingAnOutcome() throws Exception {
        TelemetryCollector collector = new TelemetryCollector();
        CoinFlipGameTracker tracker = new CoinFlipGameTracker();

        try (TelemetryStore store = new TelemetryStore(temp.resolve("pipeline.sqlite"))) {
            String session = store.startSession("integration-server");

            TelemetryEvent createdEvent = collector.collect(
                    "COINFLIP ▶ You have successfully created a coinflip for $1k.",
                    "game", tracker.isActive()
            );
            assertNotNull(createdEvent);
            assertTrue(store.saveEvent(session, createdEvent));
            CoinFlipGame created = tracker.observe(
                    createdEvent.payload(), createdEvent.source(), session, createdEvent.observedAt()
            ).orElseThrow();
            store.saveGame(created);

            TelemetryEvent spinningEvent = collector.collect(
                    "CoinFlip GUI: Coinflips - Spinning....", "screen", tracker.isActive()
            );
            assertNotNull(spinningEvent);
            assertTrue(store.saveEvent(session, spinningEvent));
            CoinFlipGame spinning = tracker.observe(
                    spinningEvent.payload(), spinningEvent.source(), session, spinningEvent.observedAt()
            ).orElseThrow();
            store.saveGame(spinning);
            assertEquals(created.gameId(), spinning.gameId());

            assertNull(collector.collect("someone coin flip me", "game", tracker.isActive()));

            TelemetryEvent winnerEvent = collector.collect(
                    "COINFLIP ▶ ImNotStryker has won a coinflip of $200k against selofy!",
                    "game", tracker.isActive()
            );
            assertNotNull(winnerEvent);
            assertTrue(store.saveEvent(session, winnerEvent));
            CoinFlipGame winner = tracker.observe(
                    winnerEvent.payload(), winnerEvent.source(), session, winnerEvent.observedAt()
            ).orElseThrow();
            store.saveGame(winner);

            assertEquals(3, store.countEvents());
            assertEquals(2, store.countGames());
            assertEquals(0, store.countResults());

            String json = Files.readString(store.exportJson(temp.resolve("export.json")));
            String csv = Files.readString(store.exportCsv(temp.resolve("results.csv")));
            assertTrue(json.contains("\"games\""));
            assertTrue(csv.contains("ImNotStryker"));
            assertTrue(csv.contains("$200K"));
            assertTrue(csv.contains("ANIMATION"));
            assertFalse(csv.contains("someone coin flip me"));
            assertArrayEquals(new long[]{0, 0}, store.outcomeCounts());
        }
    }

    @Test
    void duplicateEventIsNotFedIntoTheTrackerAgain() throws Exception {
        CoinFlipGameTracker tracker = new CoinFlipGameTracker();

        try (TelemetryStore store = new TelemetryStore(temp.resolve("duplicate-pipeline.sqlite"))) {
            String session = store.startSession("integration-server");
            TelemetryEvent first = new TelemetryEvent(
                    "duplicate-1", 10_000L, "game", "COINFLIP_TEXT",
                    "You have successfully created a coinflip for $1k"
            );
            TelemetryEvent repeated = new TelemetryEvent(
                    "duplicate-2", 10_100L, "game", "COINFLIP_TEXT",
                    " You have successfully created a coinflip for $1k "
            );

            assertTrue(store.saveEvent(session, first));
            CoinFlipGame created = tracker.observe(
                    first.payload(), first.source(), session, first.observedAt()
            ).orElseThrow();
            store.saveGame(created);

            assertFalse(store.saveEvent(session, repeated));
            assertEquals(1, store.countEvents());
            assertEquals(1, store.countGames());
            assertEquals(1, tracker.observedGames());
        }
    }
}
