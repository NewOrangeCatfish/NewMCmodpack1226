# Long lag and crash test (2026-12-25)

## Result (ran)

No crash and no btcf exception in 11.5 in-game days with Create, Mekanism, Tinkers and Ice and Fire loaded, Nightmare and
M.E.A. on. The world saved and reloaded cleanly between segments. Heap did not grow out of hand. Three faults found and
fixed.

## How

- `REAL_MODS=all tools/run_soak.sh <days> [fresh]`: the GameTest `soakRun` (does nothing unless `BTCF_SOAK` is set) on
  normal terrain with structures, 4 GB heap, a 4 core cloud machine, no client. No EULA involved.
- Five stand-in players keep chunks loaded: a base, a walker, one killed every 36000 ticks, one in the Nether, one in the End.
- Scripted: hardmode start, Bloodwither by command (day 5), Ender dragon fight with the elemental trial (day 8 to 9). The
  harness hurts the dragons; it is not a real fight. The Bloodwither outhealed that damage and was removed with `/kill` on day 11.
- Profiled with Java Flight Recorder.

## Numbers (ran)

| Days | Server tick, average ms | 99th percentile ms | Heap after clean-up, MB |
|---|---|---|---|
| 0.5 to 6.5 | 15 to 33 | mostly under 50 | 771 to 952 |
| 6.75 to 8 (before the dragon fight) | 29 to 34 | 39 to 53 | 830 to 902 |
| 8.25 to 9 (fighting) | 33 to 40 | 47 to 61 | about 900 |
| 9.25 to 11.5 (after the dragons) | 46 to 51 | 64 to 77 | 900 to 998 |

- A tick must stay under 50 ms to keep 20 a second. The last row is at that limit (see fault 3).
- Threads 21 to 29. Longest single tick 2.8 s (chunk loading around a respawn). One "Can't keep up" line, at start-up.
- btcf code is on about 3 % of server thread samples. Its largest: the no-collision leaves check (0.7 %). The rest is the game.
- Night events seen: Blood Moon with rain, eclipse, hardmode stages, Bloodwither, End fight 3 of 3 dragons.

## Fixed

1. Memory leak: a squid that unloaded kept its state, and the world with it, in a static map. Other static state now also
   drops when the server stops (`ServerStateReset`). Tests: `SoakFindingsGameTests`.
2. Respawn freeze: a random respawn generated a chunk for every candidate column, also in biomes it then refused. The biome
   is now read first (`SpawnPick`). Up to 4.9 s before, 0.65 to 2.6 s after (12 respawns). Still noticeable. Test: `SpawnPickTest`.
3. After the dragon dies the new Shadow Zombies were marked persistent. They did not count toward the monster cap, never
   despawned, and the End held about 230 monsters instead of about 120. The add-on does not mark them. Test:
   `dragonDeathTurnsEndermenIntoShadowZombies`. Not re-measured in the long run. A world where the dragon already died keeps
   the old zombies until they are killed.

## Not explained, not covered

- Every respawn in this test world fell back to the world spawn, which is in the sea here. Cause not checked.
- Twice in the whole run: "UUID of added entity already exists" for a mob head item.
- Fireballs in the End rose to 44 and stayed there.
- Not covered: a client (rendering, client memory), real player fighting and building, Hell (day 100) and later.
