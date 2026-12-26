# End lag and long freezes (2026-12-25/26)

Follow-up on the open points of `docs/threads/soak.md`.

## Fixed

1. **Server crash: silverfish multiplied without end** (ran). With M.E.A. on, a hit silverfish splits in two. The halves got
   their health before joining the world, and the join handler then set it back to full. So every hit that did less than
   12 damage doubled them for ever. In the stress test the Bloodwither's summoned Ender Dragon brushed one: freezes of up
   to 8 s, then `OutOfMemoryError`. Health is now set after the halves join, a silverfish with 1 health no longer splits,
   and one already split is not split again by a second hit of the same sweep. One silverfish can now make 16 at most.
   Test: `splitSilverfishDoNotMultiplyForEver`.
2. **Respawn freeze** (ran). Choosing a random spawn made far chunks on the server thread. The columns are now drawn at
   death and their chunks made in the background (`HardcoreSpawn.planAhead`). On normal terrain: 0.5 to 5 s freeze before;
   0 to 2 ms after, once the chunks were ready (1.7 to 4.6 s after death). A player who clicks Respawn sooner waits for the
   rest. Same random places as before. Test: `deathMakesTheNextSpawnChunksAhead`.
3. **Unexplained freezes leave a trace** (ran). `diag/StallLogger`: a tick over 5 s writes where the server thread is to
   the log. It caught the 5.5 s world setup tick of the stress test.

## Slowdown after the dragon fight: gone in this run (ran)

`REAL_MODS=all BTCF_SOAK_SCRIPT_DAY=6000 tools/run_soak.sh 3.5 fresh`, five stand-ins, Nightmare and M.E.A. on, 4 cores.

| Phase | Server tick, average ms | 99th percentile ms |
|---|---|---|
| Before the dragon fight | 23 to 30 | 32 to 47 |
| Fight and after all dragons | 32 to 34 | 40 to 54 |

A tick has 50 ms. The End costs about 6 ms after the fight. This run is shorter than the first one and has no Underworld
stand-in and no Hell night, so it does not repeat the 48 to 66 ms phase of `soak.md`, which also ran with the doubled End
zombies fixed there.

## Still open

- The 25 s tick of the first run is still unexplained. The silverfish runaway could cause such a tick (inferred); nothing
  shows that it did. The stall log will name the place if it happens again.
- A thrown diamond pile searches for temples on the server thread: 0.3 to 3.1 s (ran). Its search range is 128 structure
  regions, not the 128 chunks the code comment says. Making it 128 chunks would be quick but stop finding temples farther
  than about 2000 blocks. Owner's call; unchanged.
- M.E.A. 0.3.1 splits a silverfish only when the hit is smaller than the health left after it, and halves what is left. We
  split on any survived hit and halve the health from before it, so ours is tougher. Owner's call; unchanged.
- The mod's two costliest checks on the server thread are the brick aging check (about 8 % of samples) and the leaves
  collision check (about 4 %). Both sit on a game memory read, so the real cost is likely lower (inferred). Unchanged.
- Not covered: a real client, a real player's fight.
