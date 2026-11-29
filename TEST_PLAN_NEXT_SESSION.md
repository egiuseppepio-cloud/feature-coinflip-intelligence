# CoinFlip Intelligence 0.1.4 — Test plan for BoxPvP

## Before installing
- Keep the existing Modrinth profile and database. Do not run `/coinflipintel reset`.
- Close all Minecraft instances before replacing the JAR.
- Keep a copy of `.minecraft/config/coinflip-intelligence/history.sqlite` as a backup.
- Install only the artifact built from the 0.1.4 commit and confirm Minecraft Java 26.1 / Java 25.

## Smoke test
1. Launch the Fabric 26.1 profile and connect to BoxPvP.
2. Confirm the mod initializes without a crash.
3. Run `/coinflipintel`, `/coinflipintel stats`, `/coinflipintel history`.
4. Run `/coinflipintel players`. Initially it may correctly say there are no eligible results.
5. Observe one or more real completed CoinFlip winner announcements.
6. Run `/coinflipintel players` again; check that winner and opponent names appear.
7. Run `/coinflipintel player <nickname>` for a winner and for a defeated player. Check W/L are reciprocal for the same match.
8. Run the command again for the same nickname with different letter casing.
9. Run `/coinflipintel export` and inspect the JSON/CSV; verify HEADS/TAILS remains empty unless explicitly stated by the server.
10. Disconnect/reconnect and confirm session history remains in the database but PSI is scoped to the new connection (no cross-session merge).
11. Verify `/cf` still resolves to the server command and is not intercepted by the mod.

## Evidence needed if PSI shows zero matches
- Copy the exact winner announcement text as it appears in the Minecraft client.
- State whether it appeared as normal chat or a system/game overlay.
- Do not send access tokens, session cookies, Microsoft credentials, or the full unredacted database.
- We can add a parser fixture only after the actual source and message format are confirmed.

## Expected limitations
- The verbal report that `selofy` lost 14 times is not imported or counted.
- Results from separate Minecraft windows are not combined.
- No HEADS/TAILS outcome is inferred from who won.
- A losing streak is descriptive and does not predict the next independent fair flip.
