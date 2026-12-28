# What earlier checks skipped (2026-12-28)

Tags: (ran) measured, (read) read in code, (inferred), (unknown).

## Result

One bug found and fixed. The reactors and the squid arm are fine.

**Fixed: the second of two players to respawn froze the whole game for 2 to 7 s.** (ran, two real clients) A player who
dies while another was just cast out is put beside them. That path did not wait for any chunk: right after the first player
arrived, almost nothing was made there, so the server made it on the spot, and both players stood still.

- The death screen now waits for a made place near the other player, and draws such places at death too
  (`HardcoreSpawn.nearPlaceReady`).
- Any made place within 100 blocks of them will do. Waiting for a few chosen places held the second player for the full
  20 s limit (ran), so more are looked at every tick. Right after an arrival this puts the second player closer to the
  first than an even draw would (inferred).
- Tests: `aClickBesideAnotherPlayerWaits` (fails on the old code) and `aClickBesideMadeGroundDoesNotWait`.

## Respawn with two real clients (ran)

Host and guest, Create, Mekanism, Tinkers, Ice and Fire, Nightmare on, survival, normal world, 4 cores, both clients drawn
by the processor. Times are for this machine only.

| Case | Longest server stop | Time on the death screen |
|---|---|---|
| Both die at once, before the fix | 2.3 to 6.9 s | |
| Both die at once, after, OAT on (6 rounds) | 0.18 to 0.60 s | 10 to 16 s |
| Both die at once, after, OAT off (3 rounds) | 0.23 to 0.36 s | 11 to 13 s |
| One dies while the other plays, OAT on | 0.14 to 0.68 s | 2 to 10 s |
| A quiet game, for comparison | about 0.05 to 0.1 s | |

- Guest leaves during the wait and comes back: comes back dead, one click respawns, the guide book and spawn data are kept.
- Host leaves during the wait and opens the world again: the death screen is there, one click respawns.
- The wait with two dead players is long here because places for both are being made at once while two games are drawn
  by the processor. A real PC should be much quicker (inferred).

## Mekanism (ran, `REAL_MODS=mekanism`, with and without OAT)

- `fusionReactorBurns`: lit by a filled hohlraum, burns 200 ticks, is opened and built again. All traced numbers are the
  same with and without OAT.
- `fissionReactorMeltsDown`: the explosions break 101 of 125 blocks. With OAT no block of the broken reactor stays asleep,
  and it forms and sleeps again when rebuilt.

## Squid arm in an eclipse (ran, real client)

The arm takes the eclipse look like the body and gets its own look back afterwards. The attack is random, so the client
driver got a `tentacle <tick>` command that draws it on demand.

## The test driver

- `ingame` counted the player's own ticks to press Respawn. A player who joins dead may never be ticked, so it looked
  like a stuck respawn. A real click works (ran). It counts for itself now.
- New for two clients: `gaps` (longest server tick and stop), a stack printout when the server stops for a second, and the
  time spent on the death screen.
- Before a new run of `multiplayer.sh`, check that no old client is still running: it reads the same command file.

## Not tested

A dedicated server (EULA), real network lag, three or more players, a real PC, radiation from a meltdown, pipes feeding the
machines. A first spawn set to random (`initialSpawnIsHardcore`, off by default) still does not wait when a second player
joins beside the first (read).
