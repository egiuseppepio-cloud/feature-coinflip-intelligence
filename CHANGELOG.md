# Changelog

## 0.1.4 — 2026-11-29
- Add first session-scoped Player Streak Intelligence implementation and local player commands.
- Add SQLite projection filtering for completed GAME-channel winner announcements.
- Add W/L streak, distinct-opponent, duplicate-ID and timestamp-order analysis.
- Add regression tests for evidence filtering and player streak calculations.

## Unreleased
- Add session-scoped Player Streak Intelligence commands: `/coinflipintel players` and `/coinflipintel player <nickname>`.
- Derive W/L records only from completed winner announcements received through the client GAME message channel; exclude chat-source, incomplete and ambiguous records.
- Add a deterministic player streak analyzer with case-insensitive names, per-game deduplication, opponent counts and timestamp-order warnings.
- Specify Player Streak Intelligence as a separate player-level WIN/LOSS projection; keep HEADS/TAILS results distinct.
- Require verified server announcements, explicit participants/winner, canonical match identity, and observer-session scope; exclude verbal/chat-only claims and unresolved cross-client sightings.
- Document the `selofy` 14-loss report as UNVERIFIED context only, not a database record, training datum, or fixture.
- Record game lifecycle transitions in an additive SQLite audit table and include them in JSON exports.
- Mark active games INCOMPLETE after 10 minutes without supported observations; inactivity never implies a win/loss or HEADS/TAILS result.
- Persist lifecycle snapshots and transition audit atomically, including during legacy backfill.
- Add timeout-boundary, transition-reason, idempotency and export regression tests.

## 0.1.3
- Make telemetry persistence report whether an event was actually inserted; duplicate observations no longer reach or mutate the game tracker.
- Show the multi-game ambiguous state consistently in both HUD and statistics command output.
- Expose the multi-game ambiguous state in HUD and statistics summaries instead of showing UNKNOWN.
- Add an integration regression test proving a deduplicated create event does not create or update a second game.

## 0.1.2
- Filter casual CoinFlip chat mentions that do not prove a game was created or started.
- Keep multiple active game candidates and refuse to associate an unidentified screen/result when more than one candidate is active.
- Make the legacy history rebuild atomic so a storage failure rolls back the full rebuild and a later startup can retry it.
- Suppress exact duplicate telemetry observations arriving within a 250 ms window in the same session and source.
- Add an end-to-end collector -> tracker -> SQLite -> JSON/CSV integration test.
- Continue to leave HEADS/TAILS unknown unless the server explicitly reports the outcome.

## 0.1.1
- Persist reconstructed CoinFlip games instead of collecting telemetry events only.
- Capture winner, opponent and wager from supported win announcements without guessing HEADS/TAILS.
- Persist explicit directional outcomes and link them to their reconstructed game.
- Export reconstructed games in CSV even when the server does not reveal the coin side.
- Migrate existing 0.1.0 SQLite databases in place and backfill game rows from previously collected telemetry when needed.
- Rebuilds existing 0.1.0 telemetry into game rows once on first startup when the games table is empty.

## 0.1.0
- Initial Minecraft Java 26.1 exact-target baseline.
- Client-side message collection, conservative result reconstruction, SQLite storage, basic statistics, HUD and local commands.
