package dev.coinflipintelligence.fingerprint;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

public final class PluginFingerprintEngine {
    public record Report(String status, String pluginName, double confidence, String note) {}
    private int profileCount;

    public PluginFingerprintEngine() {
        try (InputStream stream = getClass().getResourceAsStream("/plugin_profiles.json")) {
            if (stream != null) {
                JsonObject root = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
                JsonArray profiles = root.getAsJsonArray("profiles");
                profileCount = profiles == null ? 0 : profiles.size();
            }
        } catch (Exception ignored) {
            profileCount = 0;
        }
    }

    public Report report() {
        return new Report("UNKNOWN", "Non identificato", 0.0,
                profileCount + " profili caricati; nessuna firma verificata disponibile.");
    }
}
