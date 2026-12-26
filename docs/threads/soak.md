# Long lag and crash test (2026-12-25)

## Result (ran)

No crash and no btcf exception in 16 in-game days, plus a replay of the Hell night, with Create, Mekanism, Tinkers and Ice
and Fire loaded, Nightmare and M.E.A. on. The world saved and reloaded cleanly between segments. Heap stayed near 1 GB of
4 GB. Three faults found and fixed (merged into dev, pull request 341).

## How

- `REAL_MODS=all tools/run_soak.sh <days> [fresh]`: the GameTest `soakRun` (does nothing unless `BTCF_SOAK` is set) on
  normal terrain with structures, 4 GB heap, a 4 core cloud machine, no client. No EULA involved.
- Five stand-in players keep chunks loaded: a base, a walker, one killed every 36000 ticks, one in the Nether, one in the End.
- Scripted: hardmode start, Bloodwither by command (day 5), Ender dragon fight with the elemental trial (day 8 to 9), a
  sixth stand-in in the Underworld from day 11.5, calendar jumped to day 99 at day 14 for the Hell night. The harness hurts
  the dragons; it is not a real fight. The Bloodwither outhealed that damage and was removed with `/kill` on day 11.
- Profiled with Java Flight Recorder.

## Numbers (ran)

| Days | Server tick, average ms | 99th percentile ms | Heap after clean-up, MB |
|---|---|---|---|
| 0.5 to 6.5 | 15 to 33 | mostly under 50 | 771 to 952 |
| 6.75 to 8 (before the dragon fight) | 29 to 34 | 39 to 53 | 830 to 902 |
| 8.25 to 9 (fighting) | 33 to 40 | 47 to 61 | about 900 |
| 9.25 to 11.5 (after the dragons) | 46 to 51 | 64 to 77 | 900 to 998 |
| 11.75 to 15.5 (Underworld added, Hell night) | 48 to 66 | 68 to 115 | 960 to 999 |
| Hell night replayed | 53 to 58 | 75 to 93 | 1011 |

- A tick must stay under 50 ms to keep 20 a second. From the dragons on it is at or over that. Six stand-ins keep about six
  areas loaded, far more than one player does, and the saved world still held the extra End zombies of fault 3.
- Threads 21 to 29. Longest single ticks 2 to 3 s (chunk loading around a respawn), except one of 25 s (below).
- btcf code is on about 3 % of server thread samples up to day 11.5. Largest: the no-collision leaves check (0.7 %). On newer
  dev the brick aging check shows as 5 %. A cheaper check did not change the share, so it is most likely the game's own
  memory read landing in our method (inferred). Left as it was.
- Seen: Blood Moon with rain, eclipse, Hell, hardmode stages, Bloodwither, End fight 3 of 3 dragons.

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

- The log shows every respawn at the world spawn. That is the harness: a stand-in never confirms the teleport a client would.
  Its saved data shows the random spawn was assigned (checked on day 12).
- One tick of 25 s early in the first Hell night (day 14.69). The replay of that night, with a watchdog that prints the
  server thread after 4 s, had nothing over 2.3 s. Cause unknown.
- Twice in the whole run: "UUID of added entity already exists" for a mob head item.
- Fireballs in the End rose to 44 and stayed there.
- Not covered: a client (rendering, client memory), real player fighting and building, anything after day 101, the
  Underworld boss.
- The log of days 11.5 to 16 was overwritten (I edited the running script). Its numbers above are the ones read during the
  run.
