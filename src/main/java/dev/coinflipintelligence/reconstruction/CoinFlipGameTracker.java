package dev.coinflipintelligence.reconstruction;

import dev.coinflipintelligence.model.CoinFlipGame;
import dev.coinflipintelligence.model.GameState;
import dev.coinflipintelligence.model.GameStateTransition;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reconstructs only games supported by explicit server messages or a visible
 * spinning screen. When several games are active and an observation has no
 * identifier, it is deliberately left unlinked rather than guessed.
 */
public final class CoinFlipGameTracker {
    private static final Pattern COINFLIP =
            Pattern.compile("(?i)\\bcoin[\\s-]*flip\\b");
    private static final Pattern WIN_ANNOUNCEMENT = Pattern.compile(
            "(?i)\\b([A-Za-z0-9_]{1,16})\\s+has\\s+won\\s+a?\\s*coin[\\s-]*flip\\s+of\\s+"
                    + "([$€£]?\\s*\\d[\\d,.]*\\s*[kKmMbB]?)\\s+against\\s+([A-Za-z0-9_]{1,16})\\b"
    );
    private static final Pattern CREATED_ANNOUNCEMENT = Pattern.compile(
            "(?i)\\b(?:successfully\\s+created|created|published|opened)\\b.{0,60}\\bcoin[\\s-]*flip\\b"
                    + "|\\bcoin[\\s-]*flip\\b.{0,60}\\b(?:created|published|opened)\\b"
    );
    private static final Pattern AMOUNT_FOR =
            Pattern.compile("(?i)\\bfor\\s+([$€£]?\\s*\\d[\\d,.]*\\s*[kKmMbB]?)");
    private static final Pattern EXPLICIT_OUTCOME = Pattern.compile(
            "(?i)\\b(?:result|outcome)\\s*(?:is|was|:|=)\\s*(heads?|tails?|testa|croce)\\b"
                    + "|\\b(?:landed\\s+on|side\\s*(?:is|:|=))\\s*(heads?|tails?|testa|croce)\\b"
                    + "|\\b(heads?|tails?|testa|croce)\\s+(?:won|wins|is\\s+the\\s+winning\\s+side)\\b"
    );
    private static final Pattern ACCEPTED_COINFLIP = Pattern.compile(
            "(?i)\\bcoin[\\s-]*flip\\b.{0,40}\\baccept(?:ed|s)?\\b"
                    + "|\\baccept(?:ed|s)?\\b.{0,40}\\bcoin[\\s-]*flip\\b"
    );
    private static final Pattern SPINNING =
            Pattern.compile("(?i)\\b(?:spinning|flipping|rolling|animation)\\b");

    private final Map<String, MutableGame> activeGames = new LinkedHashMap<>();
    private final List<GameStateTransition> pendingTransitions = new ArrayList<>();
    private long observedGames;

    /**
     * Consumes one already-filtered telemetry event and returns the game row
     * that should be inserted/updated. No coin side is inferred from a win.
     */
    public Optional<CoinFlipGame> observe(
            String message, String source, String sessionId, long observedAt
    ) {
        if (message == null || message.isBlank()) return Optional.empty();

        boolean screen = "screen".equalsIgnoreCase(source);
        boolean spinningSignal = SPINNING.matcher(message).find()
                && (screen || COINFLIP.matcher(message).find());
        Matcher outcomeMatcher = EXPLICIT_OUTCOME.matcher(message);
        boolean explicitOutcome = outcomeMatcher.find();

        if (screen && !spinningSignal && !explicitOutcome) {
            // A generic inventory title such as "Coinflip (1/1)" is not a game.
            return Optional.empty();
        }

        Matcher win = WIN_ANNOUNCEMENT.matcher(message);
        if (win.find()) {
            // The announcement proves a completed result with winner/opponent,
            // but does not prove which earlier creation it belongs to.
            MutableGame completed = new MutableGame(
                    sessionId, source, observedAt, GameState.COMPLETED
            );
            completed.winner = win.group(1);
            completed.amount = normalizeAmount(win.group(2));
            completed.opponent = win.group(3);
            completed.endedAt = observedAt;
            completed.eventCount = 1;
            recordTransition(completed, null, GameState.COMPLETED, observedAt,
                    "Explicit winner announcement observed; directional outcome remains unknown unless stated separately");
            observedGames++;
            return Optional.of(completed.snapshot());
        }

        if (CREATED_ANNOUNCEMENT.matcher(message).find()) {
            MutableGame created = new MutableGame(
                    sessionId, source, observedAt, GameState.PUBLISHED
            );
            Matcher amount = AMOUNT_FOR.matcher(message);
            if (amount.find()) created.amount = normalizeAmount(amount.group(1));
            if (message.toLowerCase(Locale.ROOT).contains("you have")) created.creator = "YOU";
            recordTransition(created, null, GameState.PUBLISHED, observedAt,
                    "Explicit CoinFlip creation announcement observed");
            activeGames.put(created.gameId, created);
            observedGames++;
            return Optional.of(created.snapshot());
        }

        boolean acceptedSignal = ACCEPTED_COINFLIP.matcher(message).find();
        if (!spinningSignal && !acceptedSignal && !explicitOutcome) {
            // Do not turn casual chat into DISCOVERED games or mutate an active game.
            return Optional.empty();
        }

        MutableGame target = onlyActiveGame();
        if (target == null) {
            // A spinning screen without a preceding creation is observable, but
            // it cannot be linked if multiple candidates are already active.
            if (spinningSignal && activeGames.isEmpty()) {
                target = new MutableGame(sessionId, source, observedAt, GameState.DISCOVERED);
                recordTransition(target, null, GameState.DISCOVERED, observedAt,
                        "Spinning screen observed without a preceding creation announcement");
                activeGames.put(target.gameId, target);
                observedGames++;
                return Optional.of(target.snapshot());
            }
            return Optional.empty();
        }

        target.sessionId = sessionId != null ? sessionId : target.sessionId;
        target.source = source != null ? source : target.source;
        target.lastObservedAt = observedAt;
        target.eventCount++;

        if (explicitOutcome) {
            String side = firstNonNull(
                    outcomeMatcher.group(1), outcomeMatcher.group(2), outcomeMatcher.group(3)
            );
            target.outcome = normalizeOutcome(side);
            if (target.outcome != null) {
                transition(target, GameState.COMPLETED, observedAt,
                        "Explicit directional outcome observed: " + target.outcome);
                target.endedAt = observedAt;
                activeGames.remove(target.gameId);
            }
        } else if (acceptedSignal) {
            transition(target, GameState.ACCEPTED, observedAt,
                    "Explicit acceptance signal observed");
        } else if (spinningSignal) {
            transition(target, GameState.ANIMATION, observedAt,
                    "CoinFlip spinning/animation signal observed");
        }

        return Optional.of(target.snapshot());
    }

    private void transition(
            MutableGame game, GameState next, long observedAt, String reason
    ) {
        if (game.state == next) return;
        GameState previous = game.state;
        game.state = next;
        recordTransition(game, previous, next, observedAt, reason);
    }

    private void recordTransition(
            MutableGame game, GameState from, GameState to, long transitionedAt, String reason
    ) {
        pendingTransitions.add(new GameStateTransition(
                game.gameId,
                game.sessionId,
                from == null ? null : from.name(),
                to.name(),
                transitionedAt,
                reason
        ));
    }

    /**
     * Marks games with no supported observations for the supplied interval as
     * INCOMPLETE. It never converts inactivity into a successful completion.
     * The returned snapshots are terminal records ready for persistence.
     */
    public List<CoinFlipGame> expireInactiveGames(long now, long inactivityTimeoutMs) {
        if (inactivityTimeoutMs <= 0) {
            throw new IllegalArgumentException("inactivityTimeoutMs must be positive");
        }

        List<CoinFlipGame> expired = new ArrayList<>();
        List<String> expiredIds = new ArrayList<>();
        for (MutableGame game : activeGames.values()) {
            if (now < game.lastObservedAt) continue;
            long inactiveFor = now - game.lastObservedAt;
            if (inactiveFor < inactivityTimeoutMs) continue;

            GameState previous = game.state;
            game.state = GameState.INCOMPLETE;
            game.endedAt = now;
            recordTransition(game, previous, GameState.INCOMPLETE, now,
                    "No supported observation for " + inactiveFor
                            + " ms; previous state was " + previous.name());
            expired.add(game.snapshot());
            expiredIds.add(game.gameId);
        }

        for (String gameId : expiredIds) activeGames.remove(gameId);
        return List.copyOf(expired);
    }

    public List<GameStateTransition> pendingTransitions() {
        return List.copyOf(pendingTransitions);
    }

    public void clearPendingTransitions() {
        pendingTransitions.clear();
    }

    private MutableGame onlyActiveGame() {
        return activeGames.size() == 1 ? activeGames.values().iterator().next() : null;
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

    public GameState state() {
        if (activeGames.size() != 1) return GameState.UNKNOWN;
        return activeGames.values().iterator().next().state;
    }

    public String stateSummary() {
        if (activeGames.isEmpty()) return GameState.UNKNOWN.name();
        if (activeGames.size() > 1) return "AMBIGUOUS (" + activeGames.size() + ")";
        return activeGames.values().iterator().next().state.name();
    }

    public long observedGames() { return observedGames; }

    public int activeGameCount() { return activeGames.size(); }

    public boolean isActive() { return !activeGames.isEmpty(); }

    public void markCompleted() {
        activeGames.values().removeIf(game ->
                game.state == GameState.COMPLETED || game.state == GameState.INCOMPLETE);
    }

    public void reset() {
        activeGames.clear();
        pendingTransitions.clear();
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
