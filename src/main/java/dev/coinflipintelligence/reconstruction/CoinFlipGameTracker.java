package dev.coinflipintelligence.reconstruction;

import dev.coinflipintelligence.model.CoinFlipGame;
import dev.coinflipintelligence.model.GameState;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class CoinFlipGameTracker {
    private static final Pattern COINFLIP =
            Pattern.compile("(?i)\\bcoin[\\s-]*flip\\b");
    private static final Pattern WIN_ANNOUNCEMENT = Pattern.compile(
            "(?i)\\b([A-Za-z0-9_]{1,16})\\s+has\\s+won\\s+a?\\s*coin[\\s-]*flip\\s+of\\s+"
                    + "([$€£]?\\s*\\d[\\d,.]*\\s*[kKmMbB]?)\\s+against\\s+([A-Za-z0-9_]{1,16})\\b");
    private static final Pattern CREATED_ANNOUNCEMENT = Pattern.compile(
            "(?i)\\b(?:successfully\\s+created|created|published|opened)\\b.{0,60}\\bcoin[\\s-]*flip\\b"
                    + "|\\bcoin[\\s-]*flip\\b.{0,60}\\b(?:created|published|opened)\\b");
    private static final Pattern AMOUNT_FOR = Pattern.compile(
            "(?i)\\bfor\\s+([$€£]?\\s*\\d[\\d,.]*\\s*[kKmMbB]?)");
    private static final Pattern EXPLICIT_OUTCOME = Pattern.compile(
            "(?i)\\b(?:result|outcome)\\s*(?:is|was|:|=)\\s*(heads?|tails?|testa|croce)\\b"
                    + "|\\b(?:landed\\s+on|side\\s*(?:is|:|=))\\s*(heads?|tails?|testa|croce)\\b"
                    + "|\\b(heads?|tails?|testa|croce)\\s+(?:won|wins|is\\s+the\\s+winning\\s+side)\\b");
    private static final Pattern ACCEPTED =
            Pattern.compile("(?i)\\b(?:accept(?:ed)?|accettat[oaie]?)\\b");
    private static final Pattern SPINNING =
            Pattern.compile("(?i)\\b(?:spinning|flipping|rolling|animation)\\b");
    private static final Pattern PAYMENT =
            Pattern.compile("(?i)\\b(?:paid|payout|pagat[oaie]?)\\b");
    private MutableGame active;
    private long observedGames;

    /**
     * Consumes one already-filtered telemetry event and returns the game row
     * that should be inserted/updated. No coin side is inferred from a win.
     */
    public Optional<CoinFlipGame> observe(
            String message, String source, String sessionId, long observedAt
    ) {
        if (message == null || message.isBlank()) return Optional.empty();

        if ("screen".equalsIgnoreCase(source)
                && !SPINNING.matcher(message).find()
                && !EXPLICIT_OUTCOME.matcher(message).find()) {
            // A generic inventory title such as "Coinflip (1/1)" is not a game.
            return Optional.empty();
        }

        Matcher win = WIN_ANNOUNCEMENT.matcher(message);
        if (win.find()) {
            MutableGame completed = new MutableGame(
                    sessionId, source, observedAt, GameState.COMPLETED
            );
            completed.winner = win.group(1);
            completed.amount = normalizeAmount(win.group(2));
            completed.opponent = win.group(3);
            completed.endedAt = observedAt;
            completed.eventCount = 1;
            active = completed;
            observedGames++;
            return Optional.of(completed.snapshot());
        }

        boolean coinflipMessage = COINFLIP.matcher(message).find();
        boolean hasActiveGame = active != null && isActive(active.state);
        if (!coinflipMessage && !hasActiveGame) return Optional.empty();

        if (CREATED_ANNOUNCEMENT.matcher(message).find()) {
            active = new MutableGame(sessionId, source, observedAt, GameState.PUBLISHED);
            Matcher amount = AMOUNT_FOR.matcher(message);
            if (amount.find()) active.amount = normalizeAmount(amount.group(1));
            if (message.toLowerCase(Locale.ROOT).contains("you have")) active.creator = "YOU";
            observedGames++;
            return Optional.of(active.snapshot());
        }

        if (!hasActiveGame) {
            active = new MutableGame(sessionId, source, observedAt, GameState.DISCOVERED);
            observedGames++;
        }

        active.sessionId = sessionId != null ? sessionId : active.sessionId;
        active.source = source != null ? source : active.source;
        active.lastObservedAt = observedAt;
        active.eventCount++;

        Matcher outcomeMatcher = EXPLICIT_OUTCOME.matcher(message);
        if (outcomeMatcher.find()) {
            String side = firstNonNull(outcomeMatcher.group(1), outcomeMatcher.group(2), outcomeMatcher.group(3));
            active.outcome = normalizeOutcome(side);
            if (active.outcome != null) {
                active.state = GameState.COMPLETED;
                active.endedAt = observedAt;
            }
        } else if (ACCEPTED.matcher(message).find()) {
            active.state = GameState.ACCEPTED;
        } else if (SPINNING.matcher(message).find()) {
            active.state = GameState.ANIMATION;
        } else if (PAYMENT.matcher(message).find()) {
            active.state = GameState.PAYMENT_DETECTED;
            active.endedAt = observedAt;
        }

        return Optional.of(active.snapshot());
    }

    private static String firstNonNull(String first, String second, String third) {
        if (first != null) return first;
        if (second != null) return second;
        return third;
    }

    private static String normalizeOutcome(String value) {
        if (value == null) return null;
        return switch (value.toLowerCase(Locale.ROOT)) {
            case "head", "heads", "testa" -> "HEADS";
            case "tail", "tails", "croce" -> "TAILS";
            default -> null;
        };
    }

    private static String normalizeAmount(String value) {
        return value == null ? null : value.replaceAll("\\s+", "").toUpperCase(Locale.ROOT);
    }

    private static boolean isActive(GameState state) {
        return state != GameState.UNKNOWN && state != GameState.COMPLETED && state != GameState.INCOMPLETE;
    }

    public GameState state() {
        return active == null ? GameState.UNKNOWN : active.state;
    }

    public long observedGames() { return observedGames; }

    public boolean isActive() {
        return active != null && isActive(active.state);
    }

    public void markCompleted() {
        if (active != null && (active.state == GameState.RESULT_DETECTED
                || active.state == GameState.PAYMENT_DETECTED)) {
            active.state = GameState.COMPLETED;
        }
    }

    public void reset() {
        active = null;
        observedGames = 0;
    }

    private static final class MutableGame {
        private final String gameId = UUID.randomUUID().toString();
        private String sessionId;
        private GameState state;
        private final long startedAt;
        private Long endedAt;
        private String source;
        private String amount;
        private String creator;
        private String winner;
        private String opponent;
        private String outcome;
        private long lastObservedAt;
        private int eventCount;

        private MutableGame(String sessionId, String source, long observedAt, GameState initialState) {
            this.sessionId = sessionId;
            this.source = source;
            this.startedAt = observedAt;
            this.lastObservedAt = observedAt;
            this.state = initialState;
            this.eventCount = 1;
        }

        private CoinFlipGame snapshot() {
            return new CoinFlipGame(gameId, sessionId, state.name(), startedAt, endedAt,
                    source, amount, creator, winner, opponent, outcome, lastObservedAt, eventCount);
        }
    }
}
