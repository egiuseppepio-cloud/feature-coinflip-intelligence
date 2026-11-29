package dev.coinflipintelligence.reconstruction;

import dev.coinflipintelligence.model.CoinFlipOutcome;
import dev.coinflipintelligence.model.GameState;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

public final class CoinFlipGameTracker {
    private static final Pattern HEADS = Pattern.compile("(?i)\\b(heads?|testa)\\b");
    private static final Pattern TAILS = Pattern.compile("(?i)\\b(tails?|croce)\\b");
    private GameState state = GameState.UNKNOWN;
    private long observedGames;

    public Optional<CoinFlipOutcome> accept(String message) {
        if (message == null || message.isBlank()) return Optional.empty();
        String text = message.toLowerCase(Locale.ROOT);

        if (text.contains("coinflip") || text.contains("coin flip") || text.contains("coin-flip")) {
            if (state == GameState.UNKNOWN || state == GameState.COMPLETED || state == GameState.INCOMPLETE) {
                state = GameState.DISCOVERED;
                state = GameState.PUBLISHED;
                observedGames++;
            }
        }
        if (text.contains("accept") || text.contains("accepted") || text.contains("accettat")) {
            if (state == GameState.PUBLISHED || state == GameState.DISCOVERED) state = GameState.ACCEPTED;
        }
        if (text.contains("flipping") || text.contains("rolling") || text.contains("animation")) {
            if (state == GameState.ACCEPTED || state == GameState.PUBLISHED) state = GameState.ANIMATION;
        }

        boolean active = isActive();
        if (!active) return Optional.empty();
        boolean heads = HEADS.matcher(text).find();
        boolean tails = TAILS.matcher(text).find();
        if (heads == tails) {
            if (text.contains("paid") || text.contains("payout") || text.contains("pagat")) state = GameState.PAYMENT_DETECTED;
            if (text.contains("completed") || text.contains("finished") || text.contains("conclus")) state = GameState.COMPLETED;
            return Optional.empty();
        }
        state = GameState.RESULT_DETECTED;
        return Optional.of(heads ? CoinFlipOutcome.HEADS : CoinFlipOutcome.TAILS);
    }

    public GameState state() { return state; }
    public long observedGames() { return observedGames; }
    public boolean isActive() {
        return state != GameState.UNKNOWN && state != GameState.COMPLETED
                && state != GameState.INCOMPLETE && state != GameState.RESULT_DETECTED;
    }
    public void markCompleted() {
        if (state == GameState.RESULT_DETECTED || state == GameState.PAYMENT_DETECTED) {
            state = GameState.COMPLETED;
        }
    }
    public void reset() { state = GameState.UNKNOWN; observedGames = 0; }
}
