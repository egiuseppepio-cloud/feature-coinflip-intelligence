package dev.coinflipintelligence.reconstruction;

import dev.coinflipintelligence.model.CoinFlipGame;
import dev.coinflipintelligence.model.CoinFlipOutcome;
import dev.coinflipintelligence.model.StoredTelemetryEvent;
import dev.coinflipintelligence.storage.TelemetryStore;

import java.sql.SQLException;
import java.util.Objects;
import java.util.Optional;

public final class CoinFlipHistoryRebuilder {
    private CoinFlipHistoryRebuilder() {}

    /**
     * Repairs databases created by 0.1.0, which retained telemetry but never
     * persisted reconstructed games. The complete rebuild is one SQLite
     * transaction: a process interruption rolls it back, allowing a full retry.
     */
    public static long rebuildIfEmpty(TelemetryStore store, CoinFlipGameTracker tracker) throws SQLException {
        tracker.reset();
        try {
            return store.inTransaction(() -> {
                // Check inside the transaction so the condition and rebuild are atomic.
                if (store.countGames() != 0) return 0L;

                long rebuiltGames = 0L;
                String previousSession = null;
                boolean firstEvent = true;

                for (StoredTelemetryEvent stored : store.loadEventsForReconstruction()) {
                    if (firstEvent || !Objects.equals(previousSession, stored.sessionId())) {
                        tracker.reset();
                        previousSession = stored.sessionId();
                        firstEvent = false;
                    }

                    long gamesBefore = tracker.observedGames();
                    Optional<CoinFlipGame> reconstructed = tracker.observe(
                            stored.event().payload(),
                            stored.event().source(),
                            stored.sessionId(),
                            stored.event().observedAt()
                    );

                    if (reconstructed.isPresent()) {
                        CoinFlipGame game = reconstructed.get();
                        store.saveGame(game);
                        if (tracker.observedGames() > gamesBefore) rebuiltGames++;

                        if (game.outcome() != null) {
                            store.saveResult(
                                    stored.event(), game.gameId(),
                                    CoinFlipOutcome.valueOf(game.outcome())
                            );
                        }
                    }

                    store.saveStateTransitions(tracker.pendingTransitions());
                    tracker.clearPendingTransitions();
                }
                return rebuiltGames;
            });
        } catch (SQLException | RuntimeException | Error failure) {
            tracker.reset();
            throw failure;
        }
    }
}
