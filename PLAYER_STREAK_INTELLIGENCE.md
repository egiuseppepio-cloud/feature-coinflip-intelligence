# Player Streak Intelligence

**Status:** initial session-scoped analyzer and local commands implemented; BoxPvP live source/grammar validation and cross-session identity remain pending  
**Target:** CoinFlip Intelligence 1.0  
**Runtime target:** Minecraft Java 26.1 exactly, Java 25, Fabric

## 1. Purpose

Player Streak Intelligence (PSI) describes verified player-level wins and losses across completed CoinFlip matches. It answers:

- What is this player's current and longest win/loss streak in the selected session?
- How many verified matches and distinct opponents are represented?
- Is a run unusual under a clearly stated reference model?
- Is the sample trustworthy enough to support a statistical statement?

PSI is **descriptive first**. It must not turn a losing streak into a prediction that the next match is due to be won.

## 2. Player result is not coin side

The existing `results` table and `CoinFlipOutcome` model represent directional coin side (`HEADS` / `TAILS`). They remain reserved for explicitly observed coin outcomes.

PSI uses a separate player-match result:
- `WIN`: the player's victory is explicitly stated by a supported server announcement.
- `LOSS`: the player is explicitly identified as the opponent/defeated participant in that same supported announcement.
- `UNKNOWN`: the player's participation is known, but the winner cannot safely be determined.

A player WIN/LOSS may be known while HEADS/TAILS remains NULL. PSI must never fill or infer the directional outcome field.

## 3. Evidence and admission rules

A match may enter verified PSI counts only when all conditions hold:

1. The game is terminal (`COMPLETED`), not PUBLISHED, ACCEPTED, ANIMATION, INCOMPLETE, CANCELLED, or DISCOVERED.
2. Both participant names and the winner are explicit and unambiguous.
3. The parser rule/profile has a positive fixture proving the exact announcement grammar. The current pattern `winner has won a coinflip ... against opponent` must be checked against a real BoxPvP message before enabling that parser profile.
4. The observation comes from a supported server/system message channel. Ordinary player chat is insufficient by itself: another player can type text that resembles an announcement. Chat-originated matches stay unverified until provenance is validated.
5. The match is not ambiguous and is not a known duplicate.
6. Server and observer-session scope are known.

Do not admit verbal claims, guessed participants, inferred winners, unsupported parser output, or screenshots without trustworthy provenance.

### Confidence labels

- `VERIFIED`: supported parser, explicit terminal winner/participants, validated source channel, unique match observation.
- `UNVERIFIED`: verbal/manual claim, chat-only message, unsupported parser, or incomplete provenance.
- `AMBIGUOUS`: multiple possible matches/participants or unresolved duplicate sightings.
- `EXCLUDED`: not a completed player-vs-player result.

Only VERIFIED observations contribute to streaks, win rates, intervals, screening tests, or any future model. Other labels may appear in diagnostics with an exclusion reason, never mixed into verified denominators.

## 4. Player identity and scope

- Normalize Minecraft usernames case-insensitively with `Locale.ROOT`; preserve observed display spelling separately.
- Scope a player key to a server identity/fingerprint. The same nickname on unrelated servers is not automatically the same player.
- Initial supported scope: one observer `server_session_id` at a time. A reported "same gameplay session" is not necessarily the mod's local connection/session ID.
- Cross-session/global history requires a canonical server match ID or another independently validated deduplication key.
- Do not merge observations from the three local Minecraft windows merely because names, stakes, or timestamps match. Public server announcements may be broadcast to all clients; three windows may be three sightings of one match.
- A local random `game_id` is not a cross-client match identifier.

## 5. Streak construction

For a selected server + observer session + player:

1. Select only admitted VERIFIED player-match results.
2. Order by the match result's observed timestamp. The client timestamp is an observation time, not necessarily authoritative server event time; expose that limitation.
3. If two relevant results have indistinguishable timestamps and no trustworthy sequence, do not invent their order; mark the ordering/streak boundary ambiguous.
4. WIN extends the current win run and breaks a loss run. LOSS extends the current loss run and breaks a win run.
5. An explicit UNKNOWN result for a known participant breaks the current consecutive run. It is not a win or loss.
6. INCOMPLETE, cancelled, unlinked, or ambiguous games do not become losses. If participation is known but the result is unknown, record an unknown boundary so the analyzer does not silently bridge it.
7. A new observer session starts a new session-scoped streak. Cross-session continuity is unavailable until safe canonical deduplication and chronology exist.
8. Count a match once per canonical match identity. Existing per-session exact-event dedupe does not solve duplicate sightings across different client windows.

Report current streak, longest win streak, longest loss streak, verified wins/losses, unknown boundaries, total verified matches, distinct opponents, server/session scope, and evidence coverage. Every percentage must show its denominator.

## 6. Statistical interpretation

For an ideal fair, independent 50/50 process, the probability of **one pre-specified sequence** of 14 losses is:

`P(14 losses in a row) = (1/2)^14 = 1/16,384 = 0.0061035%.`

This is a reference calculation, not a p-value for a streak noticed after looking through many players or sessions. Searching across many players, windows, and streak lengths creates a multiple-comparisons/selection effect. PSI must record the search scope and use an appropriate correction or pre-registered test before describing a streak as statistically anomalous.

A losing streak does not make the next independent fair CoinFlip more likely to be a win. Under that model, the next-match probability remains 50/50. Historical player win rates describe past records; they are not automatically calibrated forecasts of the next match.

A future player-vs-player forecasting model is a separate feature requiring sufficient verified samples, stable opponent identity, chronological walk-forward evaluation, uncertainty/calibration analysis, baseline comparison, and correction for multiple comparisons. A streak alone is never a betting signal.

## 7. Motivating report: selofy

The user relayed that `selofy` reportedly lost 14 consecutive CoinFlip matches:
- reported period: one gameplay session;
- reported opponents: 14 different players;
- evidence source: verbal report;
- independent match IDs, timestamps, winner messages, and participant records: not supplied.

Classification: **UNVERIFIED anecdote / research lead**.

This report:
- is not inserted into `games`, `results`, `players`, or any verified streak store;
- is not a positive test fixture;
- is not used for training, confidence intervals, win-rate denominators, or predictions;
- may be revisited only if corresponding server announcements or a trustworthy export are collected and validated.

If the 14 matches are later verified, PSI may report a 14-loss run and 14 distinct opponents within the verified scope. It must still state that one streak does not establish server manipulation or predict the fifteenth result.

## 8. Data architecture

Do not overload the current `results` table. The first implementation should be a read-only projection from verified completed game observations, keeping raw telemetry as the evidence source.

Proposed derived record:

| Field | Meaning |
|---|---|
| `server_key` | Server identity/fingerprint scope |
| `observer_session_id` | Local server connection/session |
| `canonical_match_id` | Stable match identity; nullable until source supplies one |
| `local_game_id` | Existing local reconstructed row ID |
| `player_key` | Server-scoped, normalized username |
| `display_name` | Name as seen in the announcement |
| `opponent_key` | Server-scoped opponent identity |
| `player_result` | WIN / LOSS / UNKNOWN |
| `observed_at` | Local observation timestamp |
| `evidence_type` | Parser rule and source channel |
| `confidence` | VERIFIED / UNVERIFIED / AMBIGUOUS / EXCLUDED |
| `exclusion_reason` | Why a candidate was not counted |

A persisted `player_game_results` table may be added only after canonical identity, provenance, migration, and cross-session deduplication are stable. Until then, prefer a derived projection and avoid duplicating facts in SQLite.

## 9. UI/report contract

Example of a verified report:

- Player: `<name>`
- Server/session: `<scope>`
- Verified matches: `n`
- Wins / losses: `w / l`
- Current run: `14 losses`
- Distinct opponents in the run: `14`
- Unknown/ambiguous observations: `u`
- Evidence coverage: `verified / candidate`
- Interpretation: descriptive run; no next-match edge demonstrated.

The UI must clearly separate VERIFIED results from unverified claims. It must not show a fabricated probability of winning next based on streak length.

## 10. Required tests before enabling PSI

1. Fourteen verified losses by one player in one observer session yield current/max loss streak 14 and 14 distinct opponents.
2. A verified win breaks a loss streak and starts a win streak.
3. A loss after wins resets the win run.
4. Explicit UNKNOWN for a known participant breaks, rather than bridges, a streak.
5. Missing/ambiguous player identity is not counted.
6. Verbal/unverified claims are excluded from verified counts.
7. Chat imitating a server announcement is excluded unless source/profile validates it.
8. Unsupported parser profiles are excluded.
9. INCOMPLETE, cancelled, and non-terminal games are excluded from W/L.
10. Player WIN/LOSS is counted even when HEADS/TAILS remains NULL.
11. Username casing variations map to the same server-scoped identity.
12. The same nickname on different server fingerprints is not merged.
13. A new observer session does not continue a session-scoped streak.
14. Duplicate same-client events do not increment a streak twice.
15. One match observed by three local clients is not counted three times; without a canonical match ID, cross-session aggregation stays unavailable/ambiguous.
16. Equal/insufficient timestamps do not create a fabricated event order.
17. Distinct opponents are counted once each within the selected streak.
18. The 14-loss calculation is labeled as a fixed-sequence reference, not a post-hoc p-value.
19. Multi-player/time-window searches apply selection/multiple-testing correction before anomaly language.
20. No streak length changes the independent fair next-flip baseline of 50%.

## 11. Current implementation boundary

The current branch includes `PlayerStreakAnalyzer`, a read-only projection from existing `games` rows, SQLite queries scoped to the current observer session, and local `/coinflipintel players` / `/coinflipintel player <nickname>` commands. It admits only rows with `state=COMPLETED`, explicit winner/opponent, and `source=game`; chat-source rows, incomplete rows, other sessions, and repeated local game IDs are excluded by the analyzer. Timestamp collisions are surfaced as unreliable chronology.

This first implementation does not prove that the GAME channel/regex covers every BoxPvP announcement. The live test must verify that the expected winner messages arrive through that channel. It also does not merge separate Minecraft clients or reconstruct missing results. The `selofy` verbal report remains UNVERIFIED and is not imported.

## 12. Implementation sequence

1. Validate BoxPvP's actual winner announcement with an anonymized server-message fixture and source-channel provenance.
2. Introduce a typed, read-only `PlayerGameResult` projection; keep it separate from `CoinFlipOutcome`.
3. Implement a deterministic pure `PlayerStreakAnalyzer` with session scoping and explicit unknown boundaries.
4. Add unit tests, especially negative/provenance and duplicate-client cases.
5. Integrate with stored games only after the parser evidence contract is met.
6. Add local command/report output with sample size, evidence coverage, opponents, and scope.
7. Consider advanced anomaly screening only after a large verified corpus and pre-specified tests.
