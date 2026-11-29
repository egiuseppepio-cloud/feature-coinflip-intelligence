# Architecture

The mod is client-only and initializes from `CoinFlipIntelligenceClient`. Fabric message events feed a focused telemetry collector; no server plugin code or hidden state is accessed.

## Pipeline
1. `TelemetryCollector` filters incoming chat/game messages for CoinFlip terms and caps stored message length.
2. `CoinFlipGameTracker` advances a conservative state machine.
3. Recognized outcomes are persisted as results.
4. `PredictionEngine` derives a beta-binomial posterior estimate and Wilson interval from stored outcomes.
5. The HUD and client commands render summaries.
6. `TelemetryStore` stores data locally in SQLite and exports JSON/CSV.

Add collection sources in `telemetry`, parsers in `reconstruction`, and documented signatures in `plugin_profiles.json`. Any additional prediction model must use chronological walk-forward validation before its output can be described as validated.

The client cannot infer a secret RNG seed, inspect hidden plugin state, or recover packets never sent to it. A GUI disappearing is not treated as proof a game completed.
