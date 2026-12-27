# OAT: Optimizing All Things

A second mod in this repository, for Minecraft 1.20.1 Forge. It makes the game run lighter and, with one exception, changes
nothing about how it plays. The exception is `world.spawnrange`: mobs spawn within 6 chunks of a player instead of 8, so a mob
farm watched from more than 96 blocks away stops working. It has its own build and does not need btcf. New code written from ideas; no code copied from other mods.

## For players

- Every part and fix has a switch in `config/oat.properties`. Restart the game after a change.
- A fix turns itself off when another mod that already does the job is installed.
- **F8** shows the performance meter. **Shift+F8** records one minute into `oat-reports/` in the game folder.
- `/oat tick` shows the server's tick time and memory. `/oat switches` shows what is on and why something is off.

## Build and test (from the repository root)

```
./gradlew -p oat build                       # oat/build/libs/oat-<version>.jar, with JUnit
oat/tools/test.sh                            # build, JUnit and OAT's GameTests
WITH_OAT=1 REAL_MODS=all tools/run_gametests.sh   # btcf's whole suite with OAT loaded: proves nothing behaves differently
```

## Measuring

```
./gradlew build && ./gradlew -p oat build
python3 -I oat/tools/bench.py                          # six scenes, full pack, two runs each (over an hour)
python3 -I oat/tools/bench.py --scenario mobs --runs 3 --variant on --variant off=mobs --label mobs   # on against off, taking turns
python3 -I oat/tools/bench.py --scenario mobs --runs 1 --jfr
java oat/tools/Hotspots.java build/oat-bench/run/1/run/mobs.jfr build/oat-bench/run/1/run/mobs.txt [names.txt]
```

Scenes: `normal` (one player at night in a normal world), `travel` (flying east, new chunks all the time), `mobs` (240 mobs
in a walled field), `farmobs` (the same mobs in four pens 72 blocks away), `create` (100 copies of a block of Create machines, hoppers and furnaces), `factory` (25 copies of a 30 by 30 floor
of Create machines at work and idle, with harvesters, drills, pipes, arms and btcf's machines on Create shafts; every working
station is watched and the run fails if one never moves). Only when asked for: `mekanism` and `tinkers`
(16 copies of a base of that mod at work), `mekanismidle` and `tinkersidle` (the same standing still), `flat` (the empty
world, to compare them with). Same seed, place and time of
day in every run. The world is not drawn, so frame rate is not measured here: only the meter on a real PC can do that.

| Number | Meaning |
|---|---|
| `mspt_avg`, `p95`, `p99` | milliseconds per server tick: average, and the slowest 5% and 1%. 50 is the limit |
| `block_entity_ms` | of that, the time spent ticking block entities (machines, hoppers, furnaces) |
| `alloc_kb_per_tick` | new memory the server thread uses per tick. Steadier than time on a busy machine |
| `gc_count`, `gc_ms` | memory clean-ups during the measured ticks |
| `heap_mb` | memory in use after a full clean-up, at the end (server and client together) |
| `entities`, `block_entities`, `chunks` | how much was loaded. If these differ between two runs, so will the rest |
| `title_seconds`, `title_heap_mb` | start time and memory at the title screen |

Cloud machines vary. To compare two setups use `--variant` twice with at least `--runs 3`: the script takes turns between
them and prints the difference of the means, marked `apart` when every run of one lies above every run of the other. Run
nothing else meanwhile, and do not count a change as a gain unless it is marked so. `--resume` carries on after a stop.

`mobs`, `create` and `factory` bring their own load: mob spawning is held off in them, and a run with strangers or a broken machine
fails instead of giving numbers.

## Adding a fix (part threads read this)

Each part owns its own files, so that threads do not collide. Your part's name is one of `mobs`, `world`, `memory`,
`drawing`, `hiding`, `startup`, `create`, `mekanism`.

1. Declare the switch in `src/main/resources/oat/switches/<part>.properties`: `name=ids,of,mods,that,already,do,this`.
2. Mixins go in package `oat.mixin.<part>.<name>` and are listed in `src/main/resources/oat.<part>.mixins.json`
   (`client` for client-only ones). The package decides which switch applies. A mixin without a declared switch is not applied.
3. Code that only listens to events: annotate the class with `@Mod.EventBusSubscriber(modid = "oat")` and check
   `OatSwitches.on("<part>.<name>")`. Give it a class name no other class in the package has.
4. GameTests: your own class in `oat/gametest`, with your own `batch` names.
5. Do not edit `build.gradle`, the other parts' files, or the base. If the base lacks something, say so.

Rules for every fix:

- The game behaves the same with the fix on and off. Darkness and fog stay as they are.
- Never `@ModifyArgs` (Forge crashes). Avoid `@Overwrite`: other mods have to live next to ours.
- GameTests never load client mixins. A client change counts as tested only after `oat/tools/bench.py --look` or
  `tools/client_shots/boot_check.py` ran with it.
- btcf's leaves let some mobs through and not others (jungle spider), so a cached collision shape or path type must allow for
  who is asking. Ice and Fire's dragons are made of several boxes; a faster entity search must still find them.

| Part | Does | Minecraft code only this part patches |
|---|---|---|
| mobs | collision, nearby entity search, mob thinking, path finding | entity movement, entity lists, goals and brains, path finding |
| world | spawning, random ticks, chunk unloading, sending entity changes, single-player load smoothing | spawner, chunk ticking, chunk manager |
| memory | block state tables, shared shapes, model trims | state storage, shape cache, model building |
| drawing | animate only visible textures, chunk rebuild time limit, frame limit ahead, weather and sky switches, faster item writing and sorting | texture animation, chunk rebuild timing, particles, options, item quad writing, see-through quad order |
| hiding | skip mobs, chests and machines behind walls (also Create, Mekanism, Tinkers) | where entities and block entities are drawn |
| startup | faster resource lookup and loading | resource pack loading |
| create | machines tick only the behaviours that do something, cheaper item search in vaults | Create's block entities and behaviours |
| mekanism | wall, glass and filler blocks of formed multiblocks sleep until something changes | Mekanism's multiblock and machine block entities, the chunk's ticker list |

The meter (`base.meter`) already times `LevelRenderer.setupRender`, `compileChunks`, `renderChunkLayer` and `renderEntity` at
head and return. Other parts may inject into those too, but must not overwrite them.
