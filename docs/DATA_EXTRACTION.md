# Data extraction: recipes, numbers and rules from BTW CE

The name lists in `docs/features/` say what exists. They do not hold recipes, cook times, hardness, drop tables, spawn rules or vanilla changes. This file says how to get them, in parallel, without copying code.

## What was tested (cloud workspace, 2026-12-18)

- `tools/decompile_btw.sh` downloads BTW CE 3.1.1 from Modrinth (sha512 checked against the Modrinth API), downloads Vineflower 1.12.0 from Maven Central (sha1 checked), unpacks the jar into `work/` and decompiles only `btw/**` (ran).
- Result: 734 classes, 84,058 lines, 0 warnings or errors in the log, 24 seconds on 2 cores (ran).
- Recipes are plain readable calls such as `RecipeManager.addMillStoneRecipe(output, input)` and `RecipeManager.addSawRecipe(...)` inside `btw.crafting.recipe.*RecipeList` (read from the decompiled `MillstoneRecipeList` and `SawRecipeList`). Ingredient counts and colour or wood metadata are visible.
- Vanilla things appear under Fabric intermediary names (`class_1069`, `field_4258`). BTW's own names (`BTWItems.flour`) are already readable (read).
- The jar also holds `output-client-release.patch` (6.2 MB) and `output-server-release.patch` (6.0 MB): BTW's changes to vanilla (ran: file sizes). They are **not text diffs**: each is a gzip JSON in asm-delta format (bytecode patches). Entries hold class files as hex (`content`, `methodNode`, `newNode`) with only the new code of changed methods. Write the hex to a `.class` file and read it with `javap -c -p`, or decompile it with Vineflower (see `tools/extract_mobs_patch_decompile.py`, PR 6, which gives each one-method stub a unique name and decompiles a folder in one run). The vanilla side is read as "what the new version does"; there is no vanilla source to diff against. The patches also bundle third-party code (EMI, MCPatcher, Ears) that is not BTW design. (ran, threads C, D, E5)
- The `api/**` package (base classes, `Flammability`, `FurnaceBurnTime`, `Color`, tool and armor base classes) is not under `btw/**` and must be decompiled too (`work/src-api`). `tools/decompile_btw.sh` does this since PR 1; before that `tools/extract_blocks_items.sh` and `tools/extract_machines.sh` did it themselves. (ran)
- E0 result (PR 1, ran): the remap runs (48.2 MB jar, no errors) but renamed classes only, not fields and methods, probably because the BTW jar holds no vanilla classes for tiny-remapper to resolve owners against (inferred). `tools/rename_members.py` swaps the leftover ids by text from the mapping file (27,861 references). Still intermediary after both steps: 8 class ids, 57 field ids, 178 method ids. Threads C, D, E5 and E6 read the patch with the Yarn mapping as a name lookup and do not need the remapped jar. Original plan was: Legacy Fabric Yarn `net.legacyfabric:yarn:1.6.4+build.604` (exists, read from `meta.legacyfabric.net`; hosts `repo.legacyfabric.net`, `maven.legacyfabric.net`) applied with `net.fabricmc:tiny-remapper` 0.15.0 (host `maven.fabricmc.net`) to the unpacked jar before decompiling. Without it a reader can still resolve most names from context, but the remap removes the guessing.

## Rules

- Everything under `work/` is local reading material and is gitignored. Never commit decompiled code, patches, jars or textures.
- Record facts in our own format and words. A recipe, a number or a rule is a fact; do not paste BTW or Mojang source into the repo. Cite the BTW class name in a `source` field.
- The patch files hold Mojang's changed method bodies as bytecode. Read them, summarise the change in your own words, never copy decompiled bodies into the repo.
- Every extractor states how it checked completeness (for example: count of `add*Recipe` call sites versus rows written, with loops expanded and listed) and tags claims (ran), (read), (inferred), (unknown).
- Do not run Minecraft or the BTW server (EULA). Static reading only.

## Work packages (disjoint outputs, so threads can run in parallel without conflicts)

| Id | Reads | Writes | Notes |
| --- | --- | --- | --- |
| E0 | pipeline | `tools/remap_btw.sh`, update `tools/decompile_btw.sh` | Add the Yarn remap; re-run; report class and line counts |
| E1 | `btw.crafting.recipe.*`, crafting managers | `data/recipes/<system>.json` | All 14 recipe systems plus shaped and shapeless crafting and smelting; loops expanded |
| E2 | tile entities and block classes of machines | `data/machines.json` | Cook times, fuel and stoking rules, capacity, power use |
| E3 | `btw.block.**`, `BTWBlocks` | `data/blocks.json` | Hardness, resistance, harvest tool and level, drops, light, flammability, placement rules |
| E4 | `btw.item.**`, `BTWItems` | `data/items.json` | Durability, tool speed, armor values and weight, food values, effects |
| E5 | `btw.entity.**`, villager and trade classes | `data/mobs.json`, `data/trades.json` | Mob stats, drops, spawn and AI changes, all trade lists by profession and level |
| E6 | `btw.world.**` | `data/worldgen.json` | Ores, trees, structures, biomes, Nether fortress, spawn rules |
| E7 | player, difficulty, hardcore spawn, status classes | `data/player-systems.json` | Hunger, health, fat and gloom ladders, damage, difficulty modes, commands, beacons |
| E8 | both `.patch` files | `docs/vanilla-changes/<area>.md` | One file per area (hunger, mining, crafting, mobs, world ...). Own words, no Mojang code |
| E9 | power classes | `data/power.json`, `docs/power-rules.md` | Sources, transmission, consumers, what blocks or breaks a network |
| tags | BTWTags members | `data/tags.json` (`tools/extract_tags.py`, needs `work/src`) | 276 item tags with their members; the recipe generator writes them as `btcf:` tags |
| E10 | `BTWAchievements` and unlock hooks | `data/achievements.json` | Tab, prerequisites, unlock condition per achievement; settles the tab-count mismatch in `docs/FEATURES.md` |
| food | `FoodItem`, `HungerManager`, `CakeBlock`, `Item.<clinit>`, `ServerPlayerEntity` death drops (patch stubs), `data/items.json` | `data/food.json`, `data/death-drops.json` (`tools/extract_food.py`, needs `work/`; `--check` compares), then `tools/gen_food_rules.py` writes `rules/food_values.json` | Food points on the 0 to 60 scale for 43 BTW and 25 vanilla foods, cake, death drop numbers |

A port thread for a system (milestones M1 to M7 in `docs/FEATURES.md`) starts only after the matching extraction data is merged or at least on a branch it can read.

## Row format (illustrative example, JSON; real rows are in `data/recipes/`)

```json
{"inputs": [{"item": "btw:wheat", "count": 1}], "outputs": [{"item": "btw:flour", "count": 1}], "source": "btw.crafting.recipe.MillstoneRecipeList.addRecipes"}
```

Item and block ids carry a namespace prefix and the registry key, because `btw:wheat` and `vanilla:wheat` both exist: `btw:<field>` is the field name in `BTWItems` or `BTWBlocks`, `vanilla:<name>` is the lower-cased Legacy Fabric Yarn 1.6.4 constant (`vanilla:sand_block`), and the key is `"item"` or `"block"`. Tags are `{"tag": "strings"}` (tag members are not extracted yet). Full format in `data/recipes/README.md` (PR 1). Other data files (blocks, items, machines, mobs, trades, worldgen) still carry BTW 1.6.4 ids or intermediary and Yarn names as noted in each thread report. Mapping to 1.20.1 registry names is a later step and is recorded in `docs/DECISIONS.md`. (Each file in `data/recipes/` holds `system`, `description`, `semantics`, `source_classes`, `row_count` and a `rows` list; `removed-vanilla.json` and `bulk-crafting.json` differ, see its README.)

## Optional later cross-check

BTW's own wiki lists recipes in human form but was not reachable from the chat workspace (unknown from cloud threads). A runtime dump of recipe lists from a booted BTW server would be the ground truth for loops, but it needs the Minecraft EULA, so it is the owner's call and not planned.
