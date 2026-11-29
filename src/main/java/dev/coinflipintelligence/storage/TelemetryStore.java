package dev.coinflipintelligence.storage;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.coinflipintelligence.model.CoinFlipGame;
import dev.coinflipintelligence.model.CoinFlipOutcome;
import dev.coinflipintelligence.model.GameStateTransition;
import dev.coinflipintelligence.model.TelemetryEvent;
import dev.coinflipintelligence.model.StoredTelemetryEvent;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;
import java.util.*;

public final class TelemetryStore implements AutoCloseable {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final long DUPLICATE_EVENT_WINDOW_MS = 250L;
    private final Connection connection;

    public TelemetryStore(Path databaseFile) throws IOException, SQLException {
        Files.createDirectories(databaseFile.toAbsolutePath().getParent());
        connection = DriverManager.getConnection("jdbc:sqlite:" + databaseFile.toAbsolutePath());
        initializeSchema();
    }

    private void initializeSchema() throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA journal_mode=WAL");
            statement.execute("PRAGMA foreign_keys=ON");
            statement.execute("CREATE TABLE IF NOT EXISTS server_sessions (session_id TEXT PRIMARY KEY, started_at INTEGER NOT NULL, ended_at INTEGER, server_fingerprint TEXT)");
            statement.execute("CREATE TABLE IF NOT EXISTS games (game_id TEXT PRIMARY KEY, session_id TEXT, state TEXT NOT NULL, started_at INTEGER NOT NULL, ended_at INTEGER)");
            statement.execute("CREATE TABLE IF NOT EXISTS events (event_key TEXT PRIMARY KEY, session_id TEXT, observed_at INTEGER NOT NULL, source TEXT NOT NULL, event_type TEXT NOT NULL, payload TEXT NOT NULL)");
            statement.execute("CREATE TABLE IF NOT EXISTS players (player_key TEXT PRIMARY KEY, first_seen INTEGER NOT NULL, last_seen INTEGER NOT NULL, observations INTEGER NOT NULL DEFAULT 0)");
            statement.execute("CREATE TABLE IF NOT EXISTS results (result_id INTEGER PRIMARY KEY AUTOINCREMENT, event_key TEXT UNIQUE, observed_at INTEGER NOT NULL, outcome TEXT NOT NULL)");
            statement.execute("CREATE TABLE IF NOT EXISTS predictions (prediction_id INTEGER PRIMARY KEY AUTOINCREMENT, created_at INTEGER NOT NULL, phase TEXT NOT NULL, sample_size INTEGER NOT NULL, probability_heads REAL NOT NULL, probability_tails REAL NOT NULL, recommendation TEXT NOT NULL)");
            statement.execute("CREATE TABLE IF NOT EXISTS model_performance (model_id TEXT NOT NULL, evaluated_at INTEGER NOT NULL, sample_size INTEGER NOT NULL, brier_score REAL, log_loss REAL, calibration_error REAL)");
            statement.execute("CREATE TABLE IF NOT EXISTS rake_history (observed_at INTEGER NOT NULL, amount REAL, currency TEXT, source TEXT)");
            statement.execute("CREATE TABLE IF NOT EXISTS game_state_transitions (transition_id INTEGER PRIMARY KEY AUTOINCREMENT, game_id TEXT NOT NULL, session_id TEXT, from_state TEXT, to_state TEXT NOT NULL, transitioned_at INTEGER NOT NULL, reason TEXT NOT NULL, UNIQUE(game_id,to_state,transitioned_at))");
        }

        // Forward-compatible migration for databases created by 0.1.0.
        ensureColumn("games", "source", "TEXT");
        ensureColumn("games", "amount", "TEXT");
        ensureColumn("games", "creator", "TEXT");
        ensureColumn("games", "winner", "TEXT");
        ensureColumn("games", "opponent", "TEXT");
        ensureColumn("games", "outcome", "TEXT");
        ensureColumn("games", "last_observed_at", "INTEGER NOT NULL DEFAULT 0");
        ensureColumn("games", "event_count", "INTEGER NOT NULL DEFAULT 0");
        ensureColumn("results", "game_id", "TEXT");
    }

    private void ensureColumn(String table, String column, String definition) throws SQLException {
        boolean exists = false;
        try (Statement statement = connection.createStatement();
             ResultSet columns = statement.executeQuery("PRAGMA table_info(" + table + ")")) {
            while (columns.next()) {
                if (column.equalsIgnoreCase(columns.getString("name"))) {
                    exists = true;
                    break;
                }
            }
        }
        if (!exists) {
            try (Statement statement = connection.createStatement()) {
                statement.execute("ALTER TABLE " + table + " ADD COLUMN " + column + " " + definition);
            }
        }
    }

    @FunctionalInterface
    public interface SqlTransaction<T> {
        T execute() throws SQLException;
    }

    /**
     * Runs related storage operations atomically. Exceptions roll back all writes.
     * The method is synchronized and deliberately rejects nested transactions.
     */
    public synchronized <T> T inTransaction(SqlTransaction<T> work) throws SQLException {
        Objects.requireNonNull(work, "work");
        boolean originalAutoCommit = connection.getAutoCommit();
        if (!originalAutoCommit) {
            throw new SQLException("Nested transactions are not supported");
        }

        connection.setAutoCommit(false);
        try {
            T result = work.execute();
            connection.commit();
            return result;
        } catch (SQLException | RuntimeException | Error failure) {
            try {
                connection.rollback();
            } catch (SQLException rollbackFailure) {
                failure.addSuppressed(rollbackFailure);
            }
            throw failure;
        } finally {
            connection.setAutoCommit(originalAutoCommit);
        }
    }

    public synchronized String startSession(String serverFingerprint) throws SQLException {
        String id = UUID.randomUUID().toString();
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO server_sessions(session_id, started_at, server_fingerprint) VALUES(?,?,?)")) {
            statement.setString(1, id);
            statement.setLong(2, System.currentTimeMillis());
            statement.setString(3, serverFingerprint);
            statement.executeUpdate();
        }
        return id;
    }

    public synchronized void endSession(String sessionId) throws SQLException {
        if (sessionId == null) return;
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE server_sessions SET ended_at=? WHERE session_id=?")) {
            statement.setLong(1, System.currentTimeMillis());
            statement.setString(2, sessionId);
            statement.executeUpdate();
        }
    }

    /**
     * Persists an event and returns true only when a new row was inserted.
     * Callers must not feed a duplicate observation into the game tracker.
     */
    public synchronized boolean saveEvent(String sessionId, TelemetryEvent event) throws SQLException {
        if (isRecentDuplicate(sessionId, event)) return false;

        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT OR IGNORE INTO events(event_key, session_id, observed_at, source, event_type, payload) VALUES(?,?,?,?,?,?)")) {
            statement.setString(1, event.eventKey());
            statement.setString(2, sessionId);
            statement.setLong(3, event.observedAt());
            statement.setString(4, event.source());
            statement.setString(5, event.eventType());
            statement.setString(6, event.payload());
            return statement.executeUpdate() == 1;
        }
    }

    private boolean isRecentDuplicate(String sessionId, TelemetryEvent event) throws SQLException {
        String normalizedPayload = event.payload() == null
                ? "" : event.payload().strip().toLowerCase(Locale.ROOT);
        long from = Math.max(0L, event.observedAt() - DUPLICATE_EVENT_WINDOW_MS);
        long to = event.observedAt() + DUPLICATE_EVENT_WINDOW_MS;

        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT 1 FROM events WHERE session_id IS ? AND source=? AND event_type=? "
                        + "AND lower(trim(payload))=? AND observed_at BETWEEN ? AND ? LIMIT 1")) {
            statement.setString(1, sessionId);
            statement.setString(2, event.source());
            statement.setString(3, event.eventType());
            statement.setString(4, normalizedPayload);
            statement.setLong(5, from);
            statement.setLong(6, to);
            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }

    public synchronized List<StoredTelemetryEvent> loadEventsForReconstruction() throws SQLException {
        List<StoredTelemetryEvent> events = new ArrayList<>();
        String sql = "SELECT event_key,session_id,observed_at,source,event_type,payload FROM events "
                + "ORDER BY observed_at,event_key";
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(sql)) {
            while (result.next()) {
                TelemetryEvent event = new TelemetryEvent(
                        result.getString("event_key"),
                        result.getLong("observed_at"),
                        result.getString("source"),
                        result.getString("event_type"),
                        result.getString("payload")
                );
                events.add(new StoredTelemetryEvent(result.getString("session_id"), event));
            }
        }
        return events;
    }

    public synchronized void saveGame(CoinFlipGame game) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO games(game_id, session_id, state, started_at, ended_at, source, amount, creator, winner, opponent, outcome, last_observed_at, event_count) "
                        + "VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?) "
                        + "ON CONFLICT(game_id) DO UPDATE SET "
                        + "session_id=COALESCE(excluded.session_id,games.session_id), state=excluded.state, "
                        + "ended_at=COALESCE(excluded.ended_at,games.ended_at), source=COALESCE(excluded.source,games.source), "
                        + "amount=COALESCE(excluded.amount,games.amount), creator=COALESCE(excluded.creator,games.creator), "
                        + "winner=COALESCE(excluded.winner,games.winner), opponent=COALESCE(excluded.opponent,games.opponent), "
                        + "outcome=COALESCE(excluded.outcome,games.outcome), last_observed_at=excluded.last_observed_at, "
                        + "event_count=MAX(games.event_count,excluded.event_count)")) {
            statement.setString(1, game.gameId());
            statement.setString(2, game.sessionId());
            statement.setString(3, game.state());
            statement.setLong(4, game.startedAt());
            if (game.endedAt() == null) statement.setNull(5, Types.BIGINT);
            else statement.setLong(5, game.endedAt());
            statement.setString(6, game.source());
            statement.setString(7, game.amount());
            statement.setString(8, game.creator());
            statement.setString(9, game.winner());
            statement.setString(10, game.opponent());
            statement.setString(11, game.outcome());
            statement.setLong(12, game.lastObservedAt());
            statement.setInt(13, game.eventCount());
            statement.executeUpdate();
        }
    }

    public synchronized void saveStateTransitions(List<GameStateTransition> transitions) throws SQLException {
        if (transitions == null || transitions.isEmpty()) return;
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT OR IGNORE INTO game_state_transitions(game_id,session_id,from_state,to_state,transitioned_at,reason) VALUES(?,?,?,?,?,?)")) {
            for (GameStateTransition transition : transitions) {
                statement.setString(1, transition.gameId());
                statement.setString(2, transition.sessionId());
                if (transition.fromState() == null) statement.setNull(3, Types.VARCHAR);
                else statement.setString(3, transition.fromState());
                statement.setString(4, transition.toState());
                statement.setLong(5, transition.transitionedAt());
                statement.setString(6, transition.reason());
                statement.addBatch();
            }
            statement.executeBatch();
        }
    }

    public synchronized long countStateTransitions() throws SQLException {
        return count("game_state_transitions");
    }

    public synchronized void saveResult(TelemetryEvent event, CoinFlipOutcome outcome) throws SQLException {
        saveResult(event, null, outcome);
    }

    public synchronized void saveResult(TelemetryEvent event, String gameId, CoinFlipOutcome outcome) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT OR IGNORE INTO results(event_key, game_id, observed_at, outcome) VALUES(?,?,?,?)")) {
            statement.setString(1, event.eventKey());
            statement.setString(2, gameId);
            statement.setLong(3, event.observedAt());
            statement.setString(4, outcome.name());
            statement.executeUpdate();
        }
    }

    public synchronized long[] outcomeCounts() throws SQLException {
        return new long[]{countOutcome("HEADS"), countOutcome("TAILS")};
    }

    private long countOutcome(String outcome) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("SELECT COUNT(*) FROM results WHERE outcome=?")) {
            statement.setString(1, outcome);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? result.getLong(1) : 0L;
            }
        }
    }

    /**
     * Returns only terminal winner announcements observed through the client GAME
     * message channel in the selected local connection session. Chat-originated,
     * incomplete and ambiguous records are intentionally excluded from PSI.
     */
    public synchronized List<CoinFlipGame> loadCompletedGamesForSession(String sessionId) throws SQLException {
        if (sessionId == null || sessionId.isBlank()) return List.of();
        List<CoinFlipGame> games = new ArrayList<>();
        String sql = "SELECT game_id,session_id,state,started_at,ended_at,source,amount,creator,winner,opponent,outcome,last_observed_at,event_count "
                + "FROM games WHERE session_id=? AND state='COMPLETED' AND lower(source)='game' "
                + "AND winner IS NOT NULL AND trim(winner)<>'' AND opponent IS NOT NULL AND trim(opponent)<>'' "
                + "ORDER BY COALESCE(ended_at,last_observed_at),game_id";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, sessionId);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    long ended = result.getLong("ended_at");
                    Long endedAt = result.wasNull() ? null : ended;
                    games.add(new CoinFlipGame(
                            result.getString("game_id"), result.getString("session_id"),
                            result.getString("state"), result.getLong("started_at"), endedAt,
                            result.getString("source"), result.getString("amount"),
                            result.getString("creator"), result.getString("winner"),
                            result.getString("opponent"), result.getString("outcome"),
                            result.getLong("last_observed_at"), result.getInt("event_count")));
                }
            }
        }
        return List.copyOf(games);
    }

    public synchronized List<String> loadPlayerNamesForSession(String sessionId) throws SQLException {
        if (sessionId == null || sessionId.isBlank()) return List.of();
        Map<String, String> names = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        String sql = "SELECT winner,opponent FROM games WHERE session_id=? AND state='COMPLETED' "
                + "AND lower(source)='game' AND winner IS NOT NULL AND opponent IS NOT NULL";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, sessionId);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    String winner = result.getString("winner");
                    String opponent = result.getString("opponent");
                    if (winner != null && !winner.isBlank()) names.putIfAbsent(winner, winner);
                    if (opponent != null && !opponent.isBlank()) names.putIfAbsent(opponent, opponent);
                }
            }
        }
        return List.copyOf(names.values());
    }

    public synchronized long countEvents() throws SQLException { return count("events"); }
    public synchronized long countResults() throws SQLException { return count("results"); }
    public synchronized long countGames() throws SQLException { return count("games"); }

    private long count(String table) throws SQLException {
        if (!Set.of("events", "results", "games", "game_state_transitions").contains(table)) throw new IllegalArgumentException("Unsupported table");
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SELECT COUNT(*) FROM " + table)) {
            return result.next() ? result.getLong(1) : 0L;
        }
    }

    public synchronized void savePrediction(long sampleSize, double heads, double tails, String recommendation) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO predictions(created_at, phase, sample_size, probability_heads, probability_tails, recommendation) VALUES(?,?,?,?,?,?)")) {
            statement.setLong(1, System.currentTimeMillis());
            statement.setString(2, "PRE_ACCEPTANCE");
            statement.setLong(3, sampleSize);
            statement.setDouble(4, heads);
            statement.setDouble(5, tails);
            statement.setString(6, recommendation);
            statement.executeUpdate();
        }
    }

    public synchronized void reset() throws SQLException {
        try (Statement statement = connection.createStatement()) {
            for (String table : List.of("events", "results", "predictions", "games", "players", "model_performance", "rake_history")) {
                statement.executeUpdate("DELETE FROM " + table);
            }
        }
    }

    public synchronized Path exportJson(Path destination) throws SQLException, IOException {
        Map<String, Object> output = new LinkedHashMap<>();
        for (String table : List.of("events", "results", "predictions", "server_sessions", "games", "game_state_transitions")) {
            output.put(table, readRows(table));
        }
        Files.createDirectories(destination.toAbsolutePath().getParent());
        Files.writeString(destination, GSON.toJson(output));
        return destination;
    }

    /**
     * Exports every reconstructed game, including games whose server messages
     * did not reveal the coin side. An empty outcome is deliberate, not a loss.
     */
    public synchronized Path exportCsv(Path destination) throws SQLException, IOException {
        StringBuilder csv = new StringBuilder(
                "game_id,started_at,observed_at,state,amount,creator,winner,opponent,outcome,event_key,source,event_count\n");
        String sql = "SELECT g.game_id,g.started_at,g.last_observed_at,g.state,g.amount,g.creator,g.winner,g.opponent,"
                + "COALESCE(r.outcome,g.outcome) AS outcome,r.event_key,g.source,g.event_count "
                + "FROM games g LEFT JOIN results r ON r.game_id=g.game_id ORDER BY g.started_at";
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(sql)) {
            while (result.next()) {
                List<String> values = new ArrayList<>();
                for (int i = 1; i <= 12; i++) {
                    Object value = result.getObject(i);
                    values.add(csvEscape(value == null ? "" : value.toString()));
                }
                csv.append(String.join(",", values)).append('\n');
            }
        }
        Files.createDirectories(destination.toAbsolutePath().getParent());
        Files.writeString(destination, csv);
        return destination;
    }

    private List<Map<String, Object>> readRows(String table) throws SQLException {
        if (!Set.of("events", "results", "predictions", "server_sessions", "games", "game_state_transitions").contains(table)) {
            throw new IllegalArgumentException("Unsupported export table");
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SELECT * FROM " + table)) {
            ResultSetMetaData metadata = result.getMetaData();
            while (result.next()) {
                Map<String, Object> row = new LinkedHashMap<>();
                for (int i = 1; i <= metadata.getColumnCount(); i++) {
                    row.put(metadata.getColumnLabel(i), result.getObject(i));
                }
                rows.add(row);
            }
        }
        return rows;
    }

    private static String csvEscape(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    @Override
    public synchronized void close() throws SQLException {
        connection.close();
    }
}
