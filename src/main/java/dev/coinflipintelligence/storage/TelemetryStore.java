package dev.coinflipintelligence.storage;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.coinflipintelligence.model.CoinFlipOutcome;
import dev.coinflipintelligence.model.TelemetryEvent;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;
import java.util.*;

public final class TelemetryStore implements AutoCloseable {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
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

    public synchronized void saveEvent(String sessionId, TelemetryEvent event) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT OR IGNORE INTO events(event_key, session_id, observed_at, source, event_type, payload) VALUES(?,?,?,?,?,?)")) {
            statement.setString(1, event.eventKey());
            statement.setString(2, sessionId);
            statement.setLong(3, event.observedAt());
            statement.setString(4, event.source());
            statement.setString(5, event.eventType());
            statement.setString(6, event.payload());
            statement.executeUpdate();
        }
    }

    public synchronized void saveResult(TelemetryEvent event, CoinFlipOutcome outcome) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT OR IGNORE INTO results(event_key, observed_at, outcome) VALUES(?,?,?)")) {
            statement.setString(1, event.eventKey());
            statement.setLong(2, event.observedAt());
            statement.setString(3, outcome.name());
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

    public synchronized long countEvents() throws SQLException { return count("events"); }
    public synchronized long countResults() throws SQLException { return count("results"); }

    private long count(String table) throws SQLException {
        if (!Set.of("events", "results").contains(table)) throw new IllegalArgumentException("Unsupported table");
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
        for (String table : List.of("events", "results", "predictions", "server_sessions", "games")) {
            output.put(table, readRows(table));
        }
        Files.createDirectories(destination.toAbsolutePath().getParent());
        Files.writeString(destination, GSON.toJson(output));
        return destination;
    }

    public synchronized Path exportCsv(Path destination) throws SQLException, IOException {
        StringBuilder csv = new StringBuilder("observed_at,outcome,event_key\n");
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SELECT observed_at,outcome,event_key FROM results ORDER BY observed_at")) {
            while (result.next()) {
                csv.append(result.getLong(1)).append(',').append(result.getString(2)).append(',')
                        .append(csvEscape(result.getString(3))).append('\n');
            }
        }
        Files.createDirectories(destination.toAbsolutePath().getParent());
        Files.writeString(destination, csv);
        return destination;
    }

    private List<Map<String, Object>> readRows(String table) throws SQLException {
        if (!Set.of("events", "results", "predictions", "server_sessions", "games").contains(table)) {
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
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    @Override
    public synchronized void close() throws SQLException {
        connection.close();
    }
}
