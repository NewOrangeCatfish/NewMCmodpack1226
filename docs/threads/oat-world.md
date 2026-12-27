# OAT part 3: server, world

2026-12-27. Mixins in `oat/src/main/java/io/github/neworangecatfish/oat/mixin/world/`. Tags: (ran) measured, (read), (inferred).

## What it does

| Switch | What | Changes how the game plays |
|---|---|---|
| `world.spawnrange` | Mobs that are not "persistent" (monsters, bats, water mobs, not farm animals) spawn in a circle of 6 chunks around a player, not 8. They vanish at 96 blocks, not 128. The mob limit stays whole, so the circle is more crowded than the game without OAT. | Yes (owner asked to try it) |
| `world.unload` | A tick that is already late unloads 20 chunks, not at least 200. Above 2000 waiting chunks vanilla still unloads without limit. | No |
| `world.savescan` | The walk that looks for chunks to save skips unchanged chunks before the cooldown table lookup. | No |

Radius: line `world.spawnrange.chunks` (4 to 8) in `config/oat.properties`, or `-Doat.spawnChunks=N` for one start.
OAT does not touch the mob limit. btcf sets it: 90, and in Nightmare Mode 100, or 130 while a Blood Moon or a solar
eclipse is on (owner, 2026-12-27). Before this, Nightmare raised it by world stage: 100, 110, 120, 130.

## Events (btcf, fixed with this change)

On a Blood Moon or in an eclipse monsters may stand on glass, leaves and slabs and appear in bright places. Neither
worked on dev: the game asks about the block twice (`canSpawnAtBody` and `Mob.checkMobSpawnRules`) and only the first
was answered, and its last check (`PathfinderMob.checkSpawnRules`) refuses light above 12, which is every open spot in
an eclipse's daytime (read in the game code). The test `bloodMoonSpawnsInTorchlightAndOnGlass` now covers all of them.

## Measured (ran)

4-core cloud machine, full pack, Nightmare on, view distance 12, 2400 ticks after 2400 of warm-up. `mspt` is
milliseconds per server tick. "off" is the whole world part switched off.

Normal night (limit 100), four runs each, one sitting, mean and range:

| Setup | mspt avg | p95 | Monsters loaded | Within 64 blocks |
|---|---|---|---|---|
| off (8 chunks, limit 100) | 11.4 (9.9 to 13.2) | 14.2 | 101 | 17 (9 to 24) |
| 6 chunks, limit cut to 42 (no longer used) | 8.0 (7.6 to 8.4) | 9.8 | 43 | 17 (15 to 20) |
| 6 chunks, full limit (in use) | 10.4 (9.6 to 11.4) | 12.9 | 101 | 39 (33 to 45) |

The owner chose the full limit: about twice as many monsters near the player, for 2.4 ms a tick more than the cut limit.
Against 8 chunks the gain is about 1 ms and the two ranges overlap. The earlier "26 % faster" was mostly fewer mobs.

Blood Moon night (limit 130), three runs each, one sitting, after PR 26. `worst` is the slowest single tick seen.

| Setup | mspt avg | p95 | p99 | worst | Monsters loaded | Within 64 blocks |
|---|---|---|---|---|---|---|
| off (8 chunks, limit 130) | 12.0 (10.9 to 13.7) | 15.1 | 20.2 | 56 | 131 | 30 (23 to 35) |
| 6 chunks, limit cut to 55 (not used) | 9.5 (8.5 to 11.0) | 12.0 | 14.0 | 30 | 56 | 29 (27 to 31) |
| 6 chunks, full limit (in use) | 13.0 (10.7 to 15.1) | 16.3 | 19.3 | 45 | 131 | 67 (64 to 70) |

A tick has 50 ms, so the Blood Moon stays far under it. One extra run with a profiler (16 ms avg): path finding is 1.2 %
of server samples, mob AI in all 13 %, movement and collision 15 %. So a path cache is not worth building for an open
scene; walled bases and mob farms, where mobs cannot reach the player, were not measured and could differ.

- "Within 64 blocks" swings a lot from run to run (old 8 chunks: 9 to 24).
- Scene `travel` (flying, new chunks all the time): no difference shown for any setup (22 to 27 ms, two runs of one
  setup differ by up to 5 ms). The 16th run of round one was stopped by a container restart.
- `world.unload` and `world.savescan` alone (8 chunks against off, first round): no difference shown. `savescan` rests
  on a profile: the lookup it skips was 2.4 % of server samples in a 1-day soak with stand-in players.

## Looked at and left alone

- **Random ticks**: 13.9 % of server samples before part 1, of which 9.2 % was btcf's brick ageing check, fixed by
  part 1. The rest is the ticks themselves (inferred from the profile).
- **Sending mob changes**: about 2 % of samples. Skipping unwatched mobs risks mobs jumping on screen.
- **Single-player load smoothing**: only `world.unload`. No chunk sending limit was added.
- **Spawn list lookup** (biome lookup per spawn try, 4 %): the smaller circle cuts it; not cached.

## Owner should know

- The same number of monsters shares a smaller circle: about twice as many within 64 blocks as before OAT.
- A mob farm whose waiting spot is more than 96 blocks from the kill area stops working.
- `oat/README.md` says OAT changes nothing about play; `world.spawnrange` is the exception.
- `Mob.checkDespawn` is affected through `MobCategory.getDespawnDistance`, for every mob of those categories.

## Not tested

A real PC, a dedicated server, several players, the Nether and End in a measuring scene, farms. One terrain seed and
one spot.

## Checks before merging (ran)

`./gradlew build` (634 JUnit), the four `--check` tools, OAT's JUnit (33) and GameTests (19), btcf's suite with OAT and
all real mods (1282 passed), and the client boot check with the built jar.
