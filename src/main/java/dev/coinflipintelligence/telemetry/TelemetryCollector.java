package dev.coinflipintelligence.telemetry;

import dev.coinflipintelligence.model.TelemetryEvent;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Locale;
import java.util.regex.Pattern;

public final class TelemetryCollector {
    private static final Pattern COINFLIP_START = Pattern.compile("(?i)\\b(coin\\s*flip|coinflip|coin-flip)\\b");
    private static final Pattern OUTCOME_TERMS = Pattern.compile("(?i)\\b(heads?|tails?|testa|croce)\\b");

    public TelemetryEvent collect(String rawMessage, String source, boolean gameContextActive) {
        if (rawMessage == null || rawMessage.isBlank()) return null;
        String text = rawMessage.strip();
        boolean startsGame = COINFLIP_START.matcher(text).find();
        boolean containsOutcome = OUTCOME_TERMS.matcher(text).find();
        if (!startsGame && !(gameContextActive && containsOutcome)) return null;
        String safeText = text.length() > 512 ? text.substring(0, 512) : text;
        long now = Instant.now().toEpochMilli();
        return new TelemetryEvent(hash(source + "|" + now + "|" + safeText), now, source, "COINFLIP_TEXT", safeText);
    }

    private static String hash(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 is required by Java", impossible);
        }
    }
}
