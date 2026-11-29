package dev.coinflipintelligence.telemetry;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TelemetryCollectorTest {
    private final TelemetryCollector collector = new TelemetryCollector();

    @Test void ignoresUnrelatedChat() {
        assertNull(collector.collect("hello everyone", "chat", false));
        assertNull(collector.collect("Heads up, server restarting", "chat", false));
    }

    @Test void keepsCoinflipMessage() {
        assertNotNull(collector.collect("A CoinFlip challenge is available", "game", false));
    }

    @Test void keepsResultOnlyInsideActiveGameContext() {
        assertNull(collector.collect("The result is HEADS", "game", false));
        assertNotNull(collector.collect("The result is HEADS", "game", true));
    }

    @Test void truncatesPayload() {
        String longMessage = "CoinFlip " + "x".repeat(900);
        assertEquals(512, collector.collect(longMessage, "game", false).payload().length());
    }
}
