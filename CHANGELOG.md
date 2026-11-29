# Changelog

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
