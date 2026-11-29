# Installation

## Requirements
- Minecraft Java Edition **26.1** (exact)
- Fabric Loader 0.19.0 or newer
- Java 25

## Install
1. Create a Minecraft 26.1 Fabric instance.
2. Start it once and close it.
3. Copy the CoinFlip Intelligence JAR into that instance's `mods` directory.
4. Start the Fabric profile and run `/coinflipintel`.

The mod deliberately uses `/coinflipintel` rather than `/cf`, because many multiplayer servers already assign `/cf` to their own CoinFlip plugin. Your server's `/cf` command should remain available.

## Commands
- `/coinflipintel` — command overview
- `/coinflipintel stats` — observed HEADS/TAILS totals
- `/coinflipintel prediction` — historical estimate and confidence interval
- `/coinflipintel plugin` — current plugin fingerprint status
- `/coinflipintel history` — local observation counts
- `/coinflipintel hud` — show/hide HUD
- `/coinflipintel export` — export JSON and CSV
- `/coinflipintel reset` — clear local observation history

The database is `.minecraft/config/coinflip-intelligence/history.sqlite`. Export files are written to the same config directory by `/coinflipintel export`.

## Build
Use JDK 25 and Gradle 9.4.0: `gradle clean test build`. The mod metadata deliberately targets Minecraft `26.1` exactly.

## Upgrade to 0.1.1
The existing `history.sqlite` database is migrated automatically when the mod starts; do not delete it. If the old database contains telemetry events but no game rows, the mod reconstructs the game history once from those retained events. CSV exports now list reconstructed games even when the server announcement does not expose a HEADS/TAILS outcome. Those rows keep the outcome empty and are excluded from directional statistics until the side is explicitly observed.
