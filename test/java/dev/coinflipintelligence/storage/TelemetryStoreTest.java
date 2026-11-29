package dev.coinflipintelligence.storage;

import dev.coinflipintelligence.model.CoinFlipOutcome;
import dev.coinflipintelligence.model.TelemetryEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class TelemetryStoreTest {
    @TempDir Path temp;

    @Test
    void persistsEventsAndResultsAndExportsThem() throws Exception {
        Path database = temp.resolve("history.sqlite");
        try (TelemetryStore store = new TelemetryStore(database)) {
            String session = store.startSession("local-test");
            TelemetryEvent event = new TelemetryEvent("event-1", 123L, "game", "COINFLIP_TEXT", "CoinFlip result: HEADS");
            store.saveEvent(session, event);
            store.saveResult(event, CoinFlipOutcome.HEADS);
            assertEquals(1, store.countEvents());
            assertEquals(1, store.countResults());
            assertArrayEquals(new long[]{1, 0}, store.outcomeCounts());
            assertTrue(store.exportJson(temp.resolve("export.json")).toFile().isFile());
            assertTrue(store.exportCsv(temp.resolve("results.csv")).toFile().isFile());
            store.endSession(session);
        }
    }

    @Test
    void resetClearsEventAndResultHistory() throws Exception {
        try (TelemetryStore store = new TelemetryStore(temp.resolve("reset.sqlite"))) {
            TelemetryEvent event = new TelemetryEvent("event-2", 456L, "chat", "COINFLIP_TEXT", "CoinFlip TAILS");
            store.saveEvent(null, event);
            store.saveResult(event, CoinFlipOutcome.TAILS);
            store.reset();
            assertEquals(0, store.countEvents());
            assertEquals(0, store.countResults());
        }
    }
}
