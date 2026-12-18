# Data extraction: recipes, numbers and rules from BTW CE

The name lists in `docs/features/` say what exists. They do not hold recipes, cook times, hardness, drop tables, spawn rules or vanilla changes. This file says how to get them, in parallel, without copying code.

## What was tested (cloud workspace, 2026-12-18)

- `tools/decompile_btw.sh` downloads BTW CE 3.1.1 from Modrinth (sha512 checked against the Modrinth API), downloads Vineflower 1.12.0 from Maven Central (sha1 checked), unpacks the jar into `work/` and decompiles only `btw/**` (ran).
- Result: 734 classes, 84,058 lines, 0 warnings or errors in the log, 24 seconds on 2 cores (ran).
- Recipes are plain readable calls such as `RecipeManager.addMillStoneRecipe(output, input)` and `RecipeManager.addSawRecipe(...)` inside `btw.crafting.recipe.*RecipeList` (read from the decompiled `MillstoneRecipeList` and `SawRecipeList`). Ingredient counts and colour or wood metadata are visible.
- Vanilla things appear under Fabric intermediary names (`class_1069`, `field_4258`). BTW's own names (`BTWItems.flour`) are already readable (read).
- The jar also holds `output-client-release.patch` (6.2 MB) and `output-server-release.patch` (6.0 MB): BTW's changes to vanilla, as diffs (ran: file sizes). That is the exact record of the vanilla behaviour BTW changes.
- Not run yet (unknown): remapping intermediary names to readable names. Plan: Legacy Fabric Yarn `net.legacyfabric:yarn:1.6.4+build.604` (exists, read from `meta.legacyfabric.net`; hosts `repo.legacyfabric.net`, `maven.legacyfabric.net`) applied with `net.fabricmc:tiny-remapper` 0.15.0 (host `maven.fabricmc.net`) to the unpacked jar before decompiling. Without it a reader can still resolve most names from context, but the remap removes the guessing.

## Rules

- Everything under `work/` is local reading material and is gitignored. Never commit decompiled code, patches, jars or textures.
- Record facts in our own format and words. A recipe, a number or a rule is a fact; do not paste BTW or Mojang source into the repo. Cite the BTW class name in a `source` field.
- The patch files contain Mojang code as context lines. Read them, summarise the change in your own words, never copy hunks.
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
| E10 | `BTWAchievements` and unlock hooks | `data/achievements.json` | Tab, prerequisites, unlock condition per achievement; settles the tab-count mismatch in `docs/FEATURES.md` |

A port thread for a system (milestones M1 to M7 in `docs/FEATURES.md`) starts only after the matching extraction data is merged or at least on a branch it can read.

## Row format (example, JSON)

```json
{"system": "millstone", "inputs": [{"item": "wheat", "count": 1}], "outputs": [{"item": "flour", "count": 1}], "source": "btw.crafting.recipe.MillstoneRecipeList", "notes": ""}
```

Item and block ids are BTW names for BTW things and vanilla names for vanilla things (lowercase, no mod prefix yet). Mapping to 1.20.1 registry names is a later step and is recorded in `docs/DECISIONS.md`.

## Optional later cross-check

BTW's own wiki lists recipes in human form but was not reachable from the chat workspace (unknown from cloud threads). A runtime dump of recipe lists from a booted BTW server would be the ground truth for loops, but it needs the Minecraft EULA, so it is the owner's call and not planned.
