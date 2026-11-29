package dev.coinflipintelligence.stats;

import dev.coinflipintelligence.model.CoinFlipGame;

import java.util.*;

/**
 * Conservative, session-scoped player W/L analysis. This is a descriptive
 * projection over completed winner announcements; it never infers HEADS/TAILS.
 */
public final class PlayerStreakAnalyzer {
    public enum Result { WIN, LOSS }

    public record PlayerGameResult(
            String gameId, String sessionId, long observedAt,
            String playerName, String opponentName, Result result
    ) {}

    public record Report(
            String playerName, String sessionId, int matches, int wins, int losses,
            int distinctOpponents, String currentResult, int currentStreak,
            int longestWinStreak, int longestLossStreak,
            int currentStreakOpponents, boolean chronologyReliable
    ) {
        public String toItalianSummary() {
            if (matches == 0) {
                return "PSI — " + playerName + ": nessun risultato COMPLETED idoneo in questa sessione. "
                        + "Servono annunci di vittoria nel canale GAME con entrambi i nickname espliciti.";
            }
            String current = currentResult == null ? "nessuna" :
                    (currentResult.equals("WIN") ? "vittorie" : "sconfitte") + " x" + currentStreak;
            double rate = wins * 100.0 / matches;
            return String.format(Locale.ROOT,
                    "PSI — %s | Partite idonee: %d | V: %d | S: %d | Win rate storico: %.1f%% | "
                            + "Serie attuale: %s | Max vittorie: %d | Max sconfitte: %d | "
                            + "Avversari distinti: %d | Avversari nella serie attuale: %d | "
                            + "Ordine cronologico: %s. Descrittivo, non predice la prossima partita.",
                    playerName, matches, wins, losses, rate, current,
                    longestWinStreak, longestLossStreak, distinctOpponents,
                    currentStreakOpponents, chronologyReliable ? "affidabile" : "AMBIGUO (timestamp coincidenti)");
        }
    }

    public Report analyze(Collection<CoinFlipGame> games, String sessionId, String playerName) {
        if (playerName == null || playerName.isBlank()) {
            throw new IllegalArgumentException("playerName must not be blank");
        }
        String target = playerName.strip();
        Map<String, PlayerGameResult> unique = new LinkedHashMap<>();
        for (CoinFlipGame game : games) {
            if (game == null || !Objects.equals(sessionId, game.sessionId())) continue;
            if (!"COMPLETED".equals(game.state()) || !"game".equalsIgnoreCase(game.source())) continue;
            if (blank(game.gameId()) || blank(game.winner()) || blank(game.opponent())) continue;
            String winner = game.winner().strip();
            String opponent = game.opponent().strip();
            Result result;
            String other;
            if (winner.equalsIgnoreCase(target)) {
                result = Result.WIN;
                other = opponent;
            } else if (opponent.equalsIgnoreCase(target)) {
                result = Result.LOSS;
                other = winner;
            } else {
                continue;
            }
            long timestamp = game.endedAt() != null ? game.endedAt() : game.lastObservedAt();
            unique.putIfAbsent(game.gameId(), new PlayerGameResult(
                    game.gameId(), game.sessionId(), timestamp, target, other, result));
        }

        List<PlayerGameResult> ordered = new ArrayList<>(unique.values());
        ordered.sort(Comparator.comparingLong(PlayerGameResult::observedAt)
                .thenComparing(PlayerGameResult::gameId));
        boolean chronologyReliable = true;
        for (int i = 1; i < ordered.size(); i++) {
            if (ordered.get(i - 1).observedAt() == ordered.get(i).observedAt()) {
                chronologyReliable = false;
                break;
            }
        }

        int wins = 0, losses = 0, longestWins = 0, longestLosses = 0;
        int run = 0, currentOpponents = 0;
        Result runResult = null;
        Set<String> allOpponents = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        Set<String> runOpponents = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (PlayerGameResult result : ordered) {
            allOpponents.add(result.opponentName());
            if (result.result() == Result.WIN) wins++; else losses++;
            if (result.result() == runResult) {
                run++;
            } else {
                runResult = result.result();
                run = 1;
                runOpponents.clear();
            }
            runOpponents.add(result.opponentName());
            if (runResult == Result.WIN) longestWins = Math.max(longestWins, run);
            else longestLosses = Math.max(longestLosses, run);
        }
        if (!ordered.isEmpty()) currentOpponents = runOpponents.size();
        return new Report(target, sessionId, ordered.size(), wins, losses, allOpponents.size(),
                runResult == null ? null : runResult.name(), run, longestWins, longestLosses,
                currentOpponents, chronologyReliable);
    }

    private static boolean blank(String value) { return value == null || value.isBlank(); }
}
