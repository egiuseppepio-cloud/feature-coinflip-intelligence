package dev.coinflipintelligence.runtime;

import dev.coinflipintelligence.fingerprint.PluginFingerprintEngine;
import dev.coinflipintelligence.model.CoinFlipGame;
import dev.coinflipintelligence.model.CoinFlipOutcome;
import dev.coinflipintelligence.stats.PlayerStreakAnalyzer;
import dev.coinflipintelligence.model.GameStateTransition;
import dev.coinflipintelligence.model.TelemetryEvent;
import dev.coinflipintelligence.reconstruction.CoinFlipHistoryRebuilder;
import dev.coinflipintelligence.reconstruction.CoinFlipGameTracker;
import dev.coinflipintelligence.stats.PredictionEngine;
import dev.coinflipintelligence.stats.PredictionReport;
import dev.coinflipintelligence.storage.TelemetryStore;
import dev.coinflipintelligence.telemetry.TelemetryCollector;
import net.minecraft.client.Minecraft;

import java.io.IOException;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public final class CoinFlipRuntime {
    private static final long DEFAULT_GAME_INACTIVITY_TIMEOUT_MS = 10L * 60L * 1000L;
    private static final long LIFECYCLE_SWEEP_INTERVAL_MS = 5_000L;

    private final TelemetryStore store;
    private final TelemetryCollector collector = new TelemetryCollector();
    private final CoinFlipGameTracker tracker = new CoinFlipGameTracker();
    private final PredictionEngine predictionEngine = new PredictionEngine();
    private final PluginFingerprintEngine fingerprintEngine = new PluginFingerprintEngine();
    private final Path configDirectory;
    private String sessionId;
    private final Map<String, CoinFlipGame> pendingLifecycleGames = new LinkedHashMap<>();
    private long lastLifecycleSweepAt;
    private boolean hudVisible = true;
    private String lastScreenTitle = "";

    public CoinFlipRuntime(Path configDirectory) throws IOException, SQLException {
        this.configDirectory = configDirectory;
        this.store = new TelemetryStore(configDirectory.resolve("history.sqlite"));
        long rebuiltGames = CoinFlipHistoryRebuilder.rebuildIfEmpty(store, tracker);
        if (rebuiltGames > 0) {
            dev.coinflipintelligence.CoinFlipIntelligenceClient.LOGGER.info(
                    "Reconstructed {} historical CoinFlip games from retained telemetry", rebuiltGames);
        }
    }

    private CoinFlipRuntime() {
        this.configDirectory = Path.of(".");
        this.store = null;
    }

    public static CoinFlipRuntime inMemoryFallback() { return new CoinFlipRuntime(); }

    public void onJoin() {
        if (store == null) return;
        tracker.reset();
        pendingLifecycleGames.clear();
        lastLifecycleSweepAt = 0L;
        try {
            sessionId = store.startSession("unidentified-local-session");
        } catch (SQLException exception) {
            dev.coinflipintelligence.CoinFlipIntelligenceClient.LOGGER.error("Unable to start telemetry session", exception);
        }
    }

    public void onDisconnect() {
        if (store == null) return;
        try {
            store.endSession(sessionId);
            sessionId = null;
            tracker.reset();
        } catch (SQLException exception) {
            dev.coinflipintelligence.CoinFlipIntelligenceClient.LOGGER.error("Unable to close telemetry session", exception);
        }
    }

    public void onMessage(String message, String source) {
        TelemetryEvent event = collector.collect(message, source, tracker.isActive());
        if (event == null) return;
        try {
            if (store != null && !store.saveEvent(sessionId, event)) return;

            Optional<CoinFlipGame> reconstructed = tracker.observe(
                    event.payload(), event.source(), sessionId, event.observedAt()
            );
            if (reconstructed.isEmpty()) return;

            CoinFlipGame game = reconstructed.get();
            persistPendingChanges(game, event);
            if (game.outcome() != null) tracker.markCompleted();
        } catch (SQLException exception) {
            dev.coinflipintelligence.CoinFlipIntelligenceClient.LOGGER.error("Unable to persist CoinFlip observation", exception);
        } catch (IllegalArgumentException exception) {
            dev.coinflipintelligence.CoinFlipIntelligenceClient.LOGGER.warn("Ignoring unsupported CoinFlip outcome", exception);
        }
    }

    public void onTick(Minecraft client) {
        sweepGameLifecycle(System.currentTimeMillis());
        if (client.screen == null) {
            lastScreenTitle = "";
            return;
        }
        String title = client.screen.getTitle().getString();
        if (!title.equals(lastScreenTitle)) {
            lastScreenTitle = title;
            String lower = title.toLowerCase(Locale.ROOT);
            if (lower.contains("coinflip") || lower.contains("coin flip")) {
                onMessage("CoinFlip GUI: " + title, "screen");
            }
        }
    }

    private void sweepGameLifecycle(long now) {
        if (now < lastLifecycleSweepAt
                || now - lastLifecycleSweepAt < LIFECYCLE_SWEEP_INTERVAL_MS) {
            return;
        }
        lastLifecycleSweepAt = now;

        for (CoinFlipGame expired : tracker.expireInactiveGames(
                now, DEFAULT_GAME_INACTIVITY_TIMEOUT_MS)) {
            pendingLifecycleGames.put(expired.gameId(), expired);
        }

        try {
            persistPendingChanges(null, null);
        } catch (SQLException exception) {
            dev.coinflipintelligence.CoinFlipIntelligenceClient.LOGGER.error(
                    "Unable to persist incomplete CoinFlip lifecycle state", exception);
        }
    }

    /**
     * Persists the latest game snapshot and its transition audit in one SQLite
     * transaction. Pending entries are retained in memory if persistence fails.
     */
    private void persistPendingChanges(CoinFlipGame latestGame, TelemetryEvent resultEvent)
            throws SQLException {
        List<GameStateTransition> transitions = tracker.pendingTransitions();
        if (store == null) {
            pendingLifecycleGames.clear();
            tracker.clearPendingTransitions();
            return;
        }

        store.inTransaction(() -> {
            if (latestGame != null) store.saveGame(latestGame);
            for (CoinFlipGame pending : pendingLifecycleGames.values()) store.saveGame(pending);
            store.saveStateTransitions(transitions);
            if (latestGame != null && latestGame.outcome() != null && resultEvent != null) {
                store.saveResult(resultEvent, latestGame.gameId(),
                        CoinFlipOutcome.valueOf(latestGame.outcome()));
            }
            return null;
        });

        pendingLifecycleGames.clear();
        tracker.clearPendingTransitions();
    }

    public String playerStreakSummary(String nickname) {
        if (store == null) return "PSI non disponibile: storage non inizializzato.";
        if (sessionId == null) return "PSI: entra in un server e riprova. Le serie sono separate per sessione.";
        if (nickname == null || nickname.isBlank()) return "Inserisci un nickname Minecraft valido.";
        try {
            PlayerStreakAnalyzer.Report report = new PlayerStreakAnalyzer().analyze(
                    store.loadCompletedGamesForSession(sessionId), sessionId, nickname);
            return report.toItalianSummary();
        } catch (SQLException exception) {
            return "PSI non disponibile: " + exception.getMessage();
        }
    }

    public String playersSummary() {
        if (store == null) return "PSI non disponibile: storage non inizializzato.";
        if (sessionId == null) return "PSI: entra in un server per vedere i giocatori della sessione.";
        try {
            List<String> names = store.loadPlayerNamesForSession(sessionId);
            if (names.isEmpty()) return "PSI: nessun risultato candidato dal canale GAME in questa sessione.";
            return "Giocatori osservati in questa sessione (" + names.size() + "): "
                    + String.join(", ", names) + ". Usa /coinflipintel player <nickname>.";
        } catch (SQLException exception) {
            return "Elenco giocatori non disponibile: " + exception.getMessage();
        }
    }

    public String currentSessionId() { return sessionId; }

    public boolean isHudVisible() { return hudVisible; }
    public boolean toggleHud() { hudVisible = !hudVisible; return hudVisible; }

    public String hudSummary() {
        try {
            long events = store == null ? 0 : store.countEvents();
            long games = store == null ? 0 : store.countGames();
            long results = store == null ? 0 : store.countResults();
            return "Eventi: " + events + " | Partite: " + games + " | Esiti: " + results + " | Stato: " + tracker.stateSummary();
        } catch (SQLException exception) {
            return "Storage non disponibile | Stato: " + tracker.stateSummary();
        }
    }

    public String hudPrediction() {
        PredictionReport report = currentPrediction();
        return String.format(Locale.ROOT, "P(Testa) %.1f%% | P(Croce) %.1f%% | n=%d | NEUTRALE",
                report.probabilityHeads() * 100.0, report.probabilityTails() * 100.0, report.sampleSize());
    }

    public String statsSummary() {
        try {
            long[] counts = store == null ? new long[]{0, 0} : store.outcomeCounts();
            return "Testa: " + counts[0] + " | Croce: " + counts[1] + " | Campione: " + (counts[0] + counts[1])
                    + " | Stato partita: " + tracker.stateSummary();
        } catch (SQLException exception) {
            return "Statistiche non disponibili: " + exception.getMessage();
        }
    }

    public String createPrediction() {
        PredictionReport report = currentPrediction();
        try {
            if (store != null) store.savePrediction(report.sampleSize(), report.probabilityHeads(),
                    report.probabilityTails(), report.recommendation());
        } catch (SQLException exception) {
            dev.coinflipintelligence.CoinFlipIntelligenceClient.LOGGER.error("Unable to save prediction", exception);
        }
        return String.format(Locale.ROOT,
                "%s | P(Testa)=%.2f%% P(Croce)=%.2f%% | IC95%% osservato=[%.2f%%, %.2f%%] | n=%d. La storia non predice un RNG indipendente.",
                report.recommendation(), report.probabilityHeads() * 100.0, report.probabilityTails() * 100.0,
                report.observedInterval().lower() * 100.0, report.observedInterval().upper() * 100.0,
                report.sampleSize());
    }

    private PredictionReport currentPrediction() {
        try {
            long[] counts = store == null ? new long[]{0, 0} : store.outcomeCounts();
            return predictionEngine.evaluate(counts[0], counts[1]);
        } catch (SQLException exception) {
            return predictionEngine.evaluate(0, 0);
        }
    }

    public String pluginSummary() {
        PluginFingerprintEngine.Report report = fingerprintEngine.report();
        return "Plugin: " + report.pluginName() + " | Stato: " + report.status()
                + " | Confidenza: " + report.confidence() * 100 + "% | " + report.note();
    }

    public String historySummary() {
        try {
            return "Storico locale: " + (store == null ? 0 : store.countEvents()) + " eventi, "
                    + (store == null ? 0 : store.countGames()) + " partite, "
                    + (store == null ? 0 : store.countResults()) + " esiti. Database: config/coinflip-intelligence/history.sqlite.";
        } catch (SQLException exception) {
            return "Storico non disponibile.";
        }
    }

    public String exportData() {
        if (store == null) return "Export non disponibile: storage non inizializzato.";
        try {
            Path json = store.exportJson(configDirectory.resolve("export.json"));
            Path csv = store.exportCsv(configDirectory.resolve("results.csv"));
            return "Export completato: " + json.toAbsolutePath() + " e " + csv.toAbsolutePath();
        } catch (Exception exception) {
            return "Export fallito: " + exception.getMessage();
        }
    }

    public String resetData() {
        if (store == null) return "Reset non disponibile: storage non inizializzato.";
        try {
            store.reset();
            tracker.reset();
            return "Storico locale azzerato.";
        } catch (SQLException exception) {
            return "Reset fallito: " + exception.getMessage();
        }
    }
}
