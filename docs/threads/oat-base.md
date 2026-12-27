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

## Starting numbers (first pass)

btcf code at commit `b34bb170`, full pack (19 mods), Nightmare Mode on, view distance 12, 4-core cloud machine, 2400 ticks
(2 minutes) measured after 2400 ticks of warm-up. OAT had only the meter.

| Scene | mspt avg | p95 | p99 | New KB per tick | GC ms | Heap MB | Entities | Block entities |
|---|---|---|---|---|---|---|---|---|
| normal | 10.7 | 13.3 | 22.1 | 2031 | 34 | 1322 | 324 | 27 |
| travel | 21.5 | 40.8 | 54.1 | 5578 | 1311 | 1518 | 199 | 49 |
| mobs | 21.4 | 26.4 | 29.8 | 3921 | 52 | 1205 | 397 | 0 |
| create, run 1 | 10.1 | 12.0 | 13.8 | 2691 | 19 | 1173 | 522 | 1512 |
| create, run 2 | 10.1 | 12.0 | 14.2 | 2705 | 18 | 1186 | 493 | 1512 |

Title screen: 32 to 35 s, 848 MB heap. `mspt` is milliseconds per server tick.

- (ran) Create repeats within 1% on average time when the machine does nothing else. A third run with 4000 measured ticks
  gave 10.95 ms.
- (unknown) How much normal, travel and mobs differ between runs: each has one run so far. Do a second run before judging a
  gain there.

## Open

- **Create scene broke in 2 of 7 runs.** Once one belt, once a motor, bearing, furnaces and hoppers next to the player were
  gone and the floor blocks had dropped as items. Zombies stood there although mob spawning was off. (inferred) an explosion.
  Which mob or event did it is (unknown). The scenes now set `mobGriefing` to false, which was not yet proven over many runs.
  A broken scene fails the run instead of giving numbers, and every lost block is logged.
- Second run of normal, travel and mobs with the final scripts.
- Frame rate is not measured anywhere: it needs a PC with a graphics card (F8, or Shift+F8 for a report).
