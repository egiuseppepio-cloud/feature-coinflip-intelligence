package dev.coinflipintelligence.model;

/**
 * Immutable audit entry for a reconstructed game's lifecycle transition.
 * A null fromState denotes the first observed state of a game.
 */
public record GameStateTransition(
        String gameId,
        String sessionId,
        String fromState,
        String toState,
        long transitionedAt,
        String reason
) {}
