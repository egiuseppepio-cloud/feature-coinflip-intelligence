package dev.coinflipintelligence.model;

/**
 * A locally reconstructed CoinFlip game.
 *
 * Outcome is intentionally nullable: many server win announcements expose
 * the winner and wager but do not disclose whether HEADS or TAILS won.
 */
public record CoinFlipGame(
        String gameId,
        String sessionId,
        String state,
        long startedAt,
        Long endedAt,
        String source,
        String amount,
        String creator,
        String winner,
        String opponent,
        String outcome,
        long lastObservedAt,
        int eventCount
) {}
