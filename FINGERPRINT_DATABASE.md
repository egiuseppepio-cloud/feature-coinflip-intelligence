# Plugin fingerprint database

Profiles live in `src/main/resources/plugin_profiles.json` and can be extended without Java changes.

Each profile has a stable `id`, a display name, a `verified` flag, and an `evidence` array. Set verified only when signatures are reproducible and supported by cited public documentation or client captures.

The bundled profiles for UltraCoinFlip, CoinFlipper, DeluxeCoinflip, LiteCoinFlip, ProCoinFlips, EcoBits and Custom Skript are deliberately unverified and have empty evidence arrays. The implementation therefore reports UNKNOWN rather than guessing a plugin from generic words such as “heads” or “tails”.
