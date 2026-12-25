# FEATURES: what Better Than Wolves CE adds (inventory for the 1.20.1 port)

Generated 2026-12-18 from the released BTW CE 3.1.1 jar (Modrinth `btwce`, 48,017,821 bytes, sha512 starts `1ebbbf00844844dc`, matches the Modrinth API) (ran). Tags: (ran) measured by script, (read) read from a file, (inferred) reasoning or heuristic, (unknown) not checked.

Credit: Better Than Wolves by FlowerChild; Community Edition by the BTW Community team. BTW CE and its source are CC BY 4.0 (ran: Modrinth API; read: BTW-Public LICENSE). This folder holds **names and counts only**: no BTW code, textures, sounds or jar content is copied into the repo.

## How this was made

`tools/extract_features.py` (run: `python3 -I tools/extract_features.py <unzipped jar dir> docs/features`, needs a JDK for `javap`) reads `assets/btw/lang/en_US.lang`, the registry classes (`javap` on `BTWBlocks`, `BTWItems`, `BTWAchievements`), the class folders under `btw/` and `CHANGELOG.md`. It writes the tables in `docs/features/`. Re-runnable on a newer BTW jar.

## What is in the tables

Statuses are set by `tools/audit_features.py` from committed evidence (registries, lang file, advancements, Java sources). The missing and unfinished rows, grouped by milestone with a suggested owner, are in `docs/GAPS.md`. Run `python3 -I tools/audit_features.py` after any change; `--check` fails when the tables are stale.

| File | Rows | What it is |
|---|---|---|
| `blocks.tsv` | 513 | Every block display name in BTW's lang file, including colour and wood variants and "Vanilla Blocks Renamed" |
| `items.tsv` | 230 | Every item display name, including "Vanilla Items Renamed" and coloured items |
| `achievements.tsv` | 154 | BTW's achievement tree: name and description. 154 lang keys: 148 distinct registered achievements (150 registrations) and 6 unused keys; tab counts in the Progression paragraph below |
| `systems-strings.tsv` | 118 | Status effects, potions, entities, commands, attributes, death and chat messages, menus |
| `registry-blocks.tsv` | 332 | Static fields of `BTWBlocks` (the code-side block list) |
| `registry-items.tsv` | 211 | Static fields of `BTWItems` |
| `registry-achievements.tsv` | 155 | Static fields of `BTWAchievements` |
| `classes.tsv` | 734 | BTW's own outer classes by package, with a guessed group |
| `changelog-areas.tsv` | 58 | Headings found in the 1,583-line changelog (44 versions, back to 1.0.0) |

Status values: `done`, `needs-playtest`, `wip`, `missing`, `ported-differently`, `skip`. `done` needs a passing headless test; `todo` is no longer used.

Limits of this inventory (important):

- It lists **what exists by name**. It does not hold recipes, numbers, drop tables, world-generation rules or behaviour. Those live in BTW's code (`btw/crafting`, block and item classes, the patches). Reading them means decompiling BTW's own classes, which is allowed (CC BY 4.0) but not done yet. (unknown how large)
- The jar holds 1,805 class files and 2,695 PNGs in total (ran); this inventory covers only `btw/**` own code (734 outer classes) and the lang names.
- The `group_heuristic` column is a keyword guess for planning, not truth (inferred). Roughly 46 blocks and 44 items landed in `other`.
- BTW CE ids (`fcBlockX`, `tile.*`) are 1.6.4-era. The port needs new 1.20.1 registry names.
- Vanilla changes are only visible where BTW renamed vanilla things. Changes to vanilla behaviour (BTW patches vanilla classes at runtime: `output-client-release.patch`, `output-server-release.patch`) are not listed here and need a separate pass (read: earlier notes; inferred scope).

## Systems BTW changes (from names and class folders)

**Progression (achievement tabs):** 150 registered entries (148 distinct names): Getting Started 47, The Iron Age 45, Automation 31, End Game 11, Extras 16. Two entries are registered twice (`craft_soul_urn`, `enter_end`) as hidden root copies in the next tab. The lang file holds 154 keys: 148 match, 6 are unused leftovers. The old counts (42/51/30/15/16 and 46/43/30/10/16) were lang sections, not tabs, and are wrong (ran, `data/achievements.json`, PR 4). Early names hint at the opening game: sharpening a stone, sticks and clubs, a bedroll, campfire cooking, "No More Punching", sunbaked clay, an oven, then iron tools (read: achievements.tsv). The tree is the best ordering guide for the port.

**Processing and crafting machines (14 crafting managers):** bulk crafting, campfire, cauldron, stoked cauldron, crucible, stoked crucible, hopper filtering, kiln, loom, mill stone, piston packing, saw, soulforge, turntable (ran: `btw/crafting/manager`).

**Block entities (22 plus beacons and dispensers):** anvil, arcane vessel, bark box, basket, campfire, cauldron, cement, cooking vessel, crucible, finite torch, hamper, hopper, infernal enchanter, loom, millstone, oven, placed tool, pulley, turntable, unfired brick, vase, wicker basket; beacon effects (companion, decorative, ender antenna, hellfire, magnetic point, nausea, spawn anchor); block dispenser with behaviours for broadhead arrows, dynamite, mortar, rotten arrows, soul urn (ran: class names).

**Mechanical power:** wind mill, vertical wind mill, water wheel as power sources; moving platforms and anchors as entities (ran: `btw/entity/mechanical`). Axles, gearboxes, hand crank and pulley are in the block lists.

**Player condition systems:** four status ladders in the lang file: gloom (gloom, dread, terror), hunger (peckish to starving), health (hurt to dying), fat (plump to obese) (ran: `status.*`). Death messages for saw, chopping block, groth, groth spores, melon, pumpkin, gloom (ran). Hardcore spawn ("cast to the winds", spawn near other players) in `btw/util/hardcorespawn` (ran).

**Difficulty modes:** standard, relaxed, hostile, classic, hostile-locked (read: earlier notes; class `BTWDifficulties` exists, ran).

**Mobs and entities:** The Beast (dire wolf), jungle spider, BTW cave spider, BTW squid, witch spawn behaviour, five villager professions (farmer, blacksmith, butcher, librarian, priest) with trade lists; entity objects: broadhead and rotten and infinite arrows, dynamite, mining charge, urn, soul sand, spider web, canvas, corpse eye, locator pile (ran).

**World:** nine tree-grower classes, a bonus basket generator, a Nether fortress map generator, custom world data and save handler (ran). Spawn-biome rule and Hostile world behaviour from the server notes (read: earlier notes).

**Commands:** global chat, panorama, server location, set world spawn (ran), plus difficulty-related strings.

**Client side:** 12 GUI classes, 20 entity renderers, 6 tile-entity renderers, particles, textures, 8 network packets with 10 client handlers (ran). EMI recipe-viewer support exists (ran: `assets/emi`); in 1.20.1 this maps to JEI.

**Not ported on purpose (proposal, owner to confirm):** the BTW "Addon API" (22 changelog mentions); in 1.20.1, other mods use Forge's own APIs instead.

## Proposed port order (follows the achievement tabs)

| Milestone | Scope | Why here |
|---|---|---|
| M-1 | Data extraction E0 to E10 (`docs/DATA_EXTRACTION.md`): recipes, numbers, vanilla changes | Ports need the real numbers; runs in parallel with M0 |
| M0 | Forge 1.20.1 project, mod id, CI, build on a 1.20.1 MDK | Nothing else can be tested without it |
| M1 | Core rules: hardcore spawn, hunger/health/fat/gloom ladders, difficulty modes, commands | Everything later depends on these |
| M2 | Getting Started tab (47): primitive tools, campfire, bedroll, clay, oven, wood and stone changes | First hours of play |
| M3 | Iron Age tab (45): iron tools, anvil, kiln, crucible, cauldron, food and farming (hemp, flour, bread) | Core crafting loop |
| M4 | Automation tab (31): mechanical power, axles, gearboxes, mill stone, saw, hopper, turntable, piston packing, loom | The tech tree |
| M5 | End Game tab (11): soulforge, steel, beacons, nether and ender content | Late game |
| M6 | Extras tab (16), villagers and trades, mobs, world generation, remaining aesthetic blocks (289 blocks fall in the building heuristic; the lang file suggests many are wool slabs, wool knit, vases and candles in 16 colours each, (inferred)) | Long tail |
| M7 | Textures, sounds, lang, JEI recipes, config, server pack | Polish |

Each milestone is a set of rows in the tables above. A row flips to `done` only with a passing headless test (GameTest or server boot), or an explicit note that it needs a human playtest on the owner's PC (cloud sessions cannot see the game).
