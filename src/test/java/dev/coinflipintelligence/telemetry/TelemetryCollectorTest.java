package dev.coinflipintelligence.telemetry;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TelemetryCollectorTest {
    private final TelemetryCollector collector = new TelemetryCollector();

    @Test
    void ignoresUnrelatedChat() {
        assertNull(collector.collect("hello everyone", "chat", false));
        assertNull(collector.collect("Heads up, server restarting", "chat", false));
    }

    @Test
    void keepsStructuredCoinflipMessages() {
        assertNotNull(collector.collect("A CoinFlip challenge is available", "game", false));
        assertNotNull(collector.collect(
                "COINFLIP ▶ You have successfully created a coinflip for $1k.",
                "game", false
        ));
        assertNotNull(collector.collect(
                "COINFLIP ▶ ImNotStryker has won a coinflip of $200k against selofy!",
                "game", false
        ));
    }

    @Test
    void ignoresCasualCoinflipMentionThatDoesNotProveAGameExists() {
        assertNull(collector.collect("someone coin flip me", "game", false));
        assertNull(collector.collect("someone coin flip me", "chat", true));
    }

    @Test
    void keepsResultOnlyInsideActiveGameContext() {
        assertNull(collector.collect("The result is HEADS", "game", false));
        assertNotNull(collector.collect("The result is HEADS", "game", true));
        assertNull(collector.collect("Heads or tails?", "game", true));
    }

    @Test
    void collectsOnlySpinningScreens() {
        assertNull(collector.collect("CoinFlip GUI: Coinflip (1/1)", "screen", false));
        assertNotNull(collector.collect("CoinFlip GUI: Coinflips - Spinning....", "screen", false));
    }

    @Test
    void truncatesPayload() {
        String longMessage = "A CoinFlip challenge is available " + "x".repeat(900);
        assertEquals(512, collector.collect(longMessage, "game", false).payload().length());
    }
}
