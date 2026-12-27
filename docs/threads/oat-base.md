# OAT part 0: base, meter and measuring runs

OAT (Optimizing All Things) is a second mod in `oat/`, approved by the owner on 2026-12-27 as a mod of its own. How to build,
test, measure and add a fix: `oat/README.md`.

## What part 0 holds

- Own Gradle build (`./gradlew -p oat build`), mod id `oat`.
- A switch per part and per fix in `config/oat.properties`; `-Doat.off=...` for one start. A fix turns off when a mod that
  already does its job is installed.
- One mixin config and one switch file per part (mobs, world, memory, drawing, hiding, startup), so part threads do not edit
  the same files.
- F8 meter, Shift+F8 one-minute report, `/oat tick`, `/oat switches`.
- `oat/tools/bench.py`: the real client with the built jars, a new world, four scenes.
- `WITH_OAT=1 tools/run_gametests.sh` runs btcf's suite with OAT loaded. CI builds and tests OAT and starts the client with it.

## Tested

- (ran) OAT: 6 JUnit and 3 GameTests passed.
- (ran) btcf suite with OAT loaded: 1279 passed, both alone and with `REAL_MODS=all`. The four `--check` tools passed.
- (ran) Production client with both built jars and the full pack: all scenes, and once with the world drawn and the meter on.
- Not tested: a real PC, a graphics card, a dedicated server (needs the EULA), Embeddium or the other mods named in switches.

## Starting numbers

btcf code at commit `b34bb170`, full pack (19 mods), Nightmare Mode on, view distance 12, 4-core cloud machine, 2400 ticks
(2 minutes) measured after 2400 ticks of warm-up. OAT had only the meter. Two runs of each scene, one after the other.

| Scene | mspt avg | p95 | p99 | New KB per tick | GC ms | Heap MB | Entities | Block entities |
|---|---|---|---|---|---|---|---|---|
| normal | 10.0 / 10.6 | 11.6 / 12.3 | 13.1 / 13.8 | 1746 / 1810 | 23 / 16 | 1332 / 1358 | 304 / 314 | 29 / 27 |
| travel | 20.7 / 19.4 | 39.3 / 36.5 | 55.2 / 50.8 | 5674 / 5705 | 1579 / 1598 | 1854 / 1812 | 170 / 162 | 50 / 50 |
| mobs | 19.7 / 20.0 | 22.4 / 22.9 | 24.5 / 25.9 | 3835 / 3983 | 34 / 33 | 1203 / 1201 | 371 / 403 | 0 / 0 |
| create | 10.0 / 9.6 | 11.6 / 11.0 | 14.0 / 13.6 | 2625 / 2549 | 18 / 18 | 1170 / 1184 | 506 / 482 | 1512 / 1512 |

Title screen: 32 to 35 s, about 848 MB heap. `mspt` is milliseconds per server tick.

(ran) The two runs differ by 1 to 7% in average tick time and under 4% in new memory per tick. A gain smaller than that
cannot be told from noise with two runs.

## The broken Create scene: found and fixed (2026-12-27)

(ran) `mobs` and `create` had natural mob spawning on. A new Nightmare world has a spawn-free grace period; the scenes set
the time past it, so btcf switched spawning back on within 32 ticks. A short `create` run held 130 mobs. (inferred) The
missing machines were blown up by creepers among them.

The scenes now switch spawning off again in the same tick, and a run fails if spawning is on or strangers are present.
`create` also grew from 36 to 100 blocks of machines (4200 block entities). **The `mobs` and `create` rows above include
random natural mobs; use these instead** (three runs each, commit `06963f44`, which already has parts 1, 5 and 6 merged,
1200 ticks warm-up):

| Scene | mspt avg | p95 | New KB per tick | Entities | Block entities |
|---|---|---|---|---|---|
| mobs | 14.9 / 13.9 / 13.9 | 19.5 / 16.3 / 16.4 | 2080 / 2089 / 2084 | 241 / 241 / 241 | 0 |
| create | 9.2 / 8.9 / 8.9 | 12.3 / 12.1 / 12.0 | 3070 / 2983 / 3011 | 901 / 901 / 901 | 4200 |

`bench.py --variant on --variant off=all --runs 3` runs two setups in turns and marks a difference only when every run of
one side is above every run of the other.

## Open

- Frame rate is not measured anywhere: it needs a PC with a graphics card (F8, or Shift+F8 for a report).
