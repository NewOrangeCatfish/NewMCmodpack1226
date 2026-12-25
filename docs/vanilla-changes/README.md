# Vanilla changes: what BTW CE 3.1.1 changes in Minecraft 1.6.4

One file per area. Each says what BTW changes (in our own words, with class names as the source) and how that maps to 1.20.1 (event, mixin, data pack, config). Written for extraction package E8 on 2026-12-18. Tags: (read) read from the patch files, (inferred) reasoning from names, (unknown) not checked, (ran) measured by a script.

## What the "patch files" really are (ran)

`DATA_EXTRACTION.md` assumed text diffs. They are not. `output-client-release.patch` and `output-server-release.patch` inside the BTW jar are gzip-compressed JSON written by the asm-delta tool (a bytecode patcher). `tools/vanilla_changes_tables.py` reads them.

- Each file has a `differenceList`: client 30,506 entries, server 23,021 entries. Entry kinds: add a class, replace the instructions of a method, add or remove a method or field, change an access flag, change a class version, change interfaces or signatures.
- Method bodies are embedded as tiny Java class files (hex). They hold only the **new** code. The old (vanilla) code is not in the patch, so "what changed" is read as "what the new version does", plus lists of what was added, removed or replaced.
- Class and member names are Fabric intermediary names (`class_864`). The Legacy Fabric Yarn 1.6.4 mapping (`yarn-1.6.4+build.604-v2.jar` from `repo.legacyfabric.net`, 13,614 lines, 1,572 classes) gives readable names for all 647 patched vanilla classes (ran: every one mapped). Yarn is CC0.
- Besides vanilla classes, the patch **adds** whole classes: client 1,758, server 1,920. By top package: `btw` 761 and `api` 366 (BTW's own code, in both), `emi` 413 (the EMI recipe viewer), `com` 200 (MCPatcher and Ears skin features), `net` 18 on the client and 180 on the server (server GUI and download helpers under `net/minecraft/src`). EMI, MCPatcher and Ears are third-party code bundled into the jar; they are not part of BTW's design and are not ported (see [others.md](others.md)).
- 615 client entries (454 server) are class-version changes: the jar is recompiled for Java 17 class files. This is not a game change.

## Counts (ran, `tools/vanilla_changes_tables.py`)

- Patched vanilla classes: **647** (client patch 621, server patch 485, in both 459, client only 162, server only 26).
- Across all of them: 3,287 added methods, 7,595 replaced method bodies, 279 removed methods, 856 added fields, 132 removed fields. A replaced body is often a whole-class rewrite (for example `PlayerEntity`, `World`, `Block`) so the replaced count says "touched", not "behaviour changed".

| Area | File | Classes | What is in it |
| --- | --- | ---: | --- |
| Hunger and player | [hunger.md](hunger.md) | 13 | Food scale, exhaustion, regeneration, fat, gloom, status effects, player data, sleeping |
| Mining and tools | [mining.md](mining.md) | 15 | Tool model, harvest levels, mining speed, enchantments, bows, shears |
| Crafting and menus | [crafting.md](crafting.md) | 36 | Recipe types, fuel and cook time, furnace, enchanting, anvil, menu plumbing |
| Mobs and villagers | [mobs.md](mobs.md) | 102 | Entity base hooks, hostile mobs, animals, AI, villagers, projectiles, vehicles |
| World and generation | [world.md](world.md) | 107 | World, chunks, biomes, structures, materials, level data and saves |
| Items | [items.md](items.md) | 37 | `Item` and `ItemStack` hooks, specific items |
| Blocks | [blocks.md](blocks.md) | 111 | `Block` hooks, specific blocks, block entities, dispenser behaviours |
| Everything else | [others.md](others.md) | 226 | Client, network, server, commands, achievements class, stats, utilities |
| Total | | 647 | |

## Completeness check (ran)

Every patched vanilla class is listed once, in exactly one area file, in the generated table at the bottom of that file. The check:

```bash
python3 -I tools/vanilla_changes_tables.py --mappings work/yarn/mappings/mappings.tiny --check
```

It fails if a patched class is missing, listed twice or in the wrong area file, or if a file lists a class that is not patched. Last result: `CHECK OK: all 647 patched vanilla classes appear exactly once across 8 area files`. To rebuild the tables after changing the area rules, run the same command with `--write`.

How to reproduce from scratch: `tools/decompile_btw.sh` (gets the jar), then fetch the Yarn mapping as described at the top of `tools/vanilla_changes_tables.py` and unzip it to `work/yarn/`.

## How far the prose goes (read this before trusting a sentence)

- Class tables are complete and exact (ran).
- The prose of each area is based on member lists for all classes and on method bodies I actually read for the main classes: `HungerManager`, `PlayerEntity`, `ServerPlayerEntity`, `FoodItem`, `Item`, `ToolItem`, `SwordItem`, `PlayerInventory`, `Block`, the dispenser TNT behaviour, and the mob and animal member lists. Statements about purpose from a name alone are marked (inferred). Many lightly patched classes have only a member list and no explanation: the area files list them as (unknown).
- No exact numbers are claimed except constants I saw in a read body. Per-block, per-item and per-mob numbers belong to E3, E4, E5, E6, E7.
- Nothing from the patch or from Mojang code is copied here.

## Open for follow-up

1. A second pass that reads every replaced body for classes marked (unknown), starting with `World`, `Entity`, `LivingEntity`, `AnimalEntity`, `VillagerEntity`, `WolfEntity`, `PistonBlockEntity`.
2. The 1.20.1 route column is a proposal; a port thread should confirm each one when it starts the system.
