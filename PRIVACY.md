# Privacy

- All observations are processed on the client and stored locally.
- Only messages matching a small CoinFlip vocabulary are retained, plus subsequent messages while a reconstructed CoinFlip is active.
- Stored message text is truncated to 512 characters.
- No chat sender names or player UUIDs are stored by the current collector.
- No data is uploaded to an external service.
- JSON and CSV exports are written only after the user runs `/coinflipintel export`.
- Use `/coinflipintel reset` to clear local event, result, prediction and derived-history tables.

A relevant message may contain personal data even when it passes the CoinFlip filter; inspect exports before sharing them.
