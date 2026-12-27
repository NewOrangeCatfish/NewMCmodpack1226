# OAT part 3: server, world

2026-12-27. Mixins in `oat/src/main/java/io/github/neworangecatfish/oat/mixin/world/`. Tags: (ran) measured, (read), (inferred).

## What it does

| Switch | What | Changes how the game plays |
|---|---|---|
| `world.spawnrange` | Mobs that are not "persistent" (monsters, bats, water mobs, not farm animals) spawn in a circle of 6 chunks around a player, not 8. They vanish at 96 blocks, not 128. Their limit is scaled by (radius/8) cubed: 100 becomes 42, 90 becomes 38. | Yes (owner asked to try it) |
| `world.unload` | A tick that is already late unloads 20 chunks, not at least 200. Above 2000 waiting chunks vanilla still unloads without limit. | No |
| `world.savescan` | The walk that looks for chunks to save skips unchanged chunks before the cooldown table lookup. | No |

Radius: line `world.spawnrange.chunks` (4 to 8) in `config/oat.properties`, or `-Doat.spawnChunks=N` for one start.
The limit is scaled where vanilla reads it, so btcf's 90 and the Nightmare stage limits (100 to 130) stay in charge.

## Measured (ran)

4-core cloud machine, full pack, Nightmare on, view distance 12, 2400 ticks after 2400 of warm-up. `mspt` is
milliseconds per server tick. "off" is the whole world part switched off.

Scene `normal` (one player, night), final limit, two runs each, one sitting:

| Setup | mspt avg | p95 | p99 | Monsters loaded | Within 64 blocks |
|---|---|---|---|---|---|
| off (8 chunks) | 14.8 / 15.9 | 18.3 / 19.9 | 21.6 / 22.6 | 100 | 20 / 25 |
| 7 chunks | 12.9 / 13.3 | 16.3 / 16.3 | 18.6 / 18.5 | 67 | 14 / 16 |
| 6 chunks | 12.0 / 10.8 | 14.6 / 13.9 | 16.6 / 17.8 | 43 | 14 / 18 |

6 chunks: about 26 % less tick time than off. 7 chunks: about 15 %. 6 is the default.

- Limit scaled by area instead (first round, 100 becomes 56 at 6 chunks): more monsters near the player than today,
  about 23 against 15 (19 at 7 chunks). Reason (inferred): mobs vanish by straight-line distance, so a small circle
  also loses the deep ones and packs the rest around the player. Hence the cube.
- "Within 64 blocks" swings by about 30 % from run to run. In the first round "off" read 15, in this one 22.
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

- Far fewer monsters are loaded in total (43, not 100). Near the player it is about the same.
- A mob farm whose waiting spot is more than 96 blocks from the kill area stops working.
- `oat/README.md` says OAT changes nothing about play; `world.spawnrange` is the exception.
- `Mob.checkDespawn` is affected through `MobCategory.getDespawnDistance`, for every mob of those categories.

## Not tested

A real PC, a dedicated server, several players, the Nether and End in a measuring scene, farms. One terrain seed and
one spot.

## Checks before merging (ran)

`./gradlew build`, the four `--check` tools, OAT's JUnit (31) and GameTests (10), and btcf's suite with OAT and all real
mods loaded: 1282 passed.
