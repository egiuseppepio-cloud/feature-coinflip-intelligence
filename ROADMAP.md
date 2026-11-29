# CoinFlip Intelligence — roadmap and completion criteria

This roadmap separates implemented behavior from features that require real server evidence or user-provided configuration. The client must never invent server commands, plugin capabilities, coin outcomes, odds, or bankroll values.

## Runtime-verified baseline

The 0.1.1 manual run confirmed that a retained 0.1.0 database can produce populated games, JSON and CSV exports. The user observed stable counts across a restart (65 events, 26 games, 0 results). The server did not expose a selectable HEADS/TAILS option or a directional outcome during that test. These are environment-specific observations, not proof that every server/plugin behaves the same way.

## Stabilization delivered in 0.1.2–0.1.3

- Filter casual chat such as "someone coin flip me"; a mention alone is not a game.
- Track multiple active candidates. Apply an anonymous screen or result only when exactly one candidate can be identified; otherwise retain the raw event without guessing.
- Run the legacy backfill in one SQLite transaction. A failed/interrupted transaction is rolled back as a whole and can be retried.
- Suppress only exact duplicate telemetry events within a short 250 ms window for the same session and source. Similar messages outside that window remain distinct.
- Make event persistence return whether a row was actually inserted and only feed inserted events to the game tracker, preventing duplicate observations from mutating games.
- Expose the multi-game ambiguous state consistently in HUD and statistics output.
- Add integration coverage across collector, tracker, SQLite, JSON/CSV, and duplicate-event suppression.

The 0.1.3 stabilization work has CI coverage (29 passing tests) but still requires a real-client test with the user's retained database.

## Remaining implementation areas

### A. Server and plugin compatibility
- Build verified profiles for specific CoinFlip plugins from reproducible fixtures, server documentation, or observed messages.
- Parse server help/command suggestions and visible GUI controls only when they are actually exposed to the client.
- Show a command/mode catalogue with evidence and confidence. Do not register /cf, send server commands automatically, or claim a HEADS/TAILS choice exists without evidence.
- Add plugin-specific parsers only after adding anonymized fixtures for each supported format.

### B. Reconstruction and persistence
- Add explicit game identifiers to parser outputs where the server exposes them.
- Correlate a win announcement to a creation only when a shared identifier or unique participant/stake evidence proves the match. If no reliable key exists, keep the record unlinked.
- Add lifecycle expiry for stale PUBLISHED/ACCEPTED/ANIMATION games, with an INCOMPLETE terminal state and an auditable reason.
- Extend deduplication with parser-specific semantic fingerprints only after testing that repeated legitimate games cannot be collapsed.
- Add recovery/consistency checks for databases that were already partially rebuilt by older non-transactional versions; never delete existing user data automatically.

### C. Telemetry and GUI
- Expand beyond visible title/chat collection only when client-visible data is available and the source is documented.
- Add optional GUI detail parsing for visible item text/buttons and packet-level observations only where Fabric 26.1 APIs provide stable, permitted information.
- Treat missing, hidden, or server-only data as unavailable, not inferable.

### D. Statistical analysis
- Separate player choice, observed result, winner, stake and payout as different fields when each is actually observed.
- Add chronological walk-forward evaluation, calibration curves, Brier score/log-loss and minimum-sample safeguards.
- Keep prediction neutral when there are no verified directional outcomes. Historical frequencies do not predict an independent fair RNG.
- Do not use winner identity or payout size as a substitute for HEADS/TAILS.

### E. Bankroll and interface
- Add a configurable/resizable HUD with persistent user preferences and clear data-quality indicators.
- Add a bankroll ledger only after defining user-entered starting balance, stake, payout/fee observations, and correction/undo rules. It must not place bets or send commands.
- Present exposure, net change and drawdown separately; unknown amounts must remain unknown.

## Definition of a stable 1.0 release

- Transactional and recoverable storage migrations have failure/restart tests.
- The collector has negative fixtures for casual chat, generic inventory titles and unrelated messages.
- Concurrent games are correlated only via unambiguous identifiers; ambiguous observations remain unlinked.
- Creation/win correlation has fixtures proving both positive and negative cases.
- Every bundled plugin profile has evidence and anonymized integration fixtures.
- Exported records round-trip without losing null/unknown values.
- Statistical outputs are calibrated and walk-forward validated on a sufficient set of explicitly observed outcomes; otherwise they remain descriptive only.
- HUD preferences and bankroll data persist across restart and are covered by tests.
- The exact Minecraft 26.1 / Java 25 build passes CI and a real client test.
- User database is preserved; /cf stays untouched; the PR is not merged without explicit instruction.
