package dev.coinflipintelligence.telemetry;

import dev.coinflipintelligence.model.TelemetryEvent;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Keeps only structured CoinFlip signals. A casual mention such as
 * "someone coin flip me" is not evidence that a game was created.
 */
public final class TelemetryCollector {
    private static final Pattern WIN_ANNOUNCEMENT = Pattern.compile(
            "(?i)\\b[A-Za-z0-9_]{1,16}\\s+has\\s+won\\s+a?\\s*coin[\\s-]*flip\\s+of\\s+"
                    + "[$€£]?\\s*\\d[\\d,.]*\\s*[kKmMbB]?\\s+against\\s+[A-Za-z0-9_]{1,16}\\b"
    );
    private static final Pattern CREATED_ANNOUNCEMENT = Pattern.compile(
            "(?i)\\b(?:successfully\\s+created|created|published|opened)\\b.{0,60}\\bcoin[\\s-]*flip\\b"
                    + "|\\bcoin[\\s-]*flip\\b.{0,60}\\b(?:created|published|opened)\\b"
    );
    private static final Pattern CHALLENGE_AVAILABLE = Pattern.compile(
            "(?i)\\bcoin[\\s-]*flip\\b.{0,50}\\b(?:challenge|game|match)\\b.{0,30}\\b(?:available|open|pending)\\b"
                    + "|\\b(?:challenge|game|match)\\b.{0,30}\\b(?:available|open|pending)\\b.{0,30}\\bcoin[\\s-]*flip\\b"
    );
    private static final Pattern SPINNING_SCREEN =
            Pattern.compile("(?i)\\b(?:spinning|flipping|rolling|animation)\\b");
    private static final Pattern EXPLICIT_OUTCOME = Pattern.compile(
            "(?i)\\b(?:result|outcome)\\s*(?:is|was|:|=)\\s*(heads?|tails?|testa|croce)\\b"
                    + "|\\b(?:landed\\s+on|side\\s*(?:is|:|=))\\s*(heads?|tails?|testa|croce)\\b"
                    + "|\\b(heads?|tails?|testa|croce)\\s+(?:won|wins|is\\s+the\\s+winning\\s+side)\\b"
    );

    public TelemetryEvent collect(String rawMessage, String source, boolean gameContextActive) {
        if (rawMessage == null || rawMessage.isBlank()) return null;

        String text = rawMessage.strip();
        boolean screen = "screen".equalsIgnoreCase(source);
        boolean structuredGameSignal = WIN_ANNOUNCEMENT.matcher(text).find()
                || CREATED_ANNOUNCEMENT.matcher(text).find()
                || CHALLENGE_AVAILABLE.matcher(text).find();
        boolean explicitOutcome = gameContextActive && EXPLICIT_OUTCOME.matcher(text).find();
        boolean spinningScreen = screen && SPINNING_SCREEN.matcher(text).find();

        if (screen) {
            if (!spinningScreen && !explicitOutcome) return null;
        } else if (!structuredGameSignal && !explicitOutcome) {
            return null;
        }

        String safeText = text.length() > 512 ? text.substring(0, 512) : text;
        long now = Instant.now().toEpochMilli();
        return new TelemetryEvent(
                hash(source + "|" + now + "|" + safeText),
                now,
                source,
                "COINFLIP_TEXT",
                safeText
        );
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
