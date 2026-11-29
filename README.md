# CoinFlip Intelligence

Client-side Fabric mod for **Minecraft Java Edition 26.1 exactly**. This target is not 26.1.1, 26.1.2, or a broad 26.1.x range.

> Early implementation, evidence-first. The mod does not claim that a fair independent coin flip can be predicted from its history.

## Toolchain
- Minecraft: `26.1` (exact)
- Java: 25
- Fabric Loader: 0.19.5 (metadata minimum 0.19.0)
- Fabric API: 0.145.1+26.1
- Fabric Loom: 1.15.5 using `net.fabricmc.fabric-loom`
- Gradle: 9.4.0

Minecraft 26.1 is unobfuscated; this project uses the game classes as shipped and does not apply Yarn/intermediary mappings.

## Implemented
- Fabric client initializer, HUD overlay and local `/coinflipintel` commands.
- The mod command root is intentionally distinct from the common server-side `/cf` command, so the server's `/cf` remains available.
- Focused chat/game-message collection for CoinFlip-related text.
- Conservative game-state reconstruction and HEADS/TAILS/TESTA/CROCE outcome recognition.
- SQLite history under `.minecraft/config/coinflip-intelligence/`.
- Event, session, game, player, result, prediction, model-performance and rake-history tables.
- JSON and CSV export.
- Beta-binomial estimate and Wilson interval; statistical deviations are only validation candidates, never a proven betting edge.
- Extensible JSON plugin profiles. All bundled plugin profiles are marked unverified and contain no fabricated signatures.
- Session-scoped Player Streak Intelligence: `/coinflipintel players` lists observed participants and `/coinflipintel player <nickname>` reports wins/losses, current and longest streaks, opponent counts and chronology warnings. It reads only completed winner announcements from the client GAME channel; ordinary chat and incomplete games are excluded.
- JUnit tests for probability calculations, reconstruction, PSI streak analysis and SQLite evidence filtering.
- GitHub Actions build with Java 25.

## Build
Install JDK 25 and Gradle 9.4.0:
```bash
gradle clean test build
```
The JAR is produced in `build/libs/`. GitHub Actions uploads the build artifact for pushes and pull requests.

## Install
1. Install Fabric Loader for Minecraft **26.1**.
2. Launch the Fabric 26.1 profile once.
3. Put `coinflip-intelligence-*.jar` in the instance `mods` directory.
4. Launch and use `/coinflipintel`.

Commands: `/coinflipintel stats`, `/coinflipintel prediction`, `/coinflipintel plugin`, `/coinflipintel history`, `/coinflipintel hud`, `/coinflipintel export`, `/coinflipintel reset`, `/coinflipintel players`, `/coinflipintel player <nickname>`.

## Player Streak Intelligence test notes
PSI is session-scoped to the current Minecraft connection. It does not merge the three client windows, and it does not import verbal claims such as the reported 14-loss `selofy` streak. Only completed winner announcements observed through the GAME message channel are included. Validate the BoxPvP announcement source and exact grammar during the first live test; if no eligible message is observed, PSI correctly reports no eligible sample.

## Important limitations
The client cannot read hidden server-side plugin state, RNG seeds, private inventories or data never sent to it. This baseline does not hook arbitrary raw packets or sounds. GUI collection is limited to visible screen titles. Profile matching remains UNKNOWN until real signatures are documented and added. Past outcomes do not make an independent fair RNG predictable.

See `ARCHITECTURE.md`, `STATISTICAL_METHODS.md`, `PRIVACY.md`, and [PLAYER_STREAK_INTELLIGENCE.md](PLAYER_STREAK_INTELLIGENCE.md).
