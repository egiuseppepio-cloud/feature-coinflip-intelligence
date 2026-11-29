# Installation

## Requirements
- Minecraft Java Edition **26.1** (exact)
- Fabric Loader 0.19.0 or newer
- Java 25

## Install
1. Create a Minecraft 26.1 Fabric instance.
2. Start it once and close it.
3. Copy the CoinFlip Intelligence JAR into that instance's `mods` directory.
4. Start the Fabric profile and run `/cf`.

The database is `.minecraft/config/coinflip-intelligence/history.sqlite`. Export files are written to the same config directory by `/cf export`.

## Build
Use JDK 25 and Gradle 9.4.0: `gradle clean test build`. The mod metadata deliberately targets Minecraft `26.1` exactly.
