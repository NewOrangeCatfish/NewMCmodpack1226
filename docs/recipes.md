# Recipe systems (port)

How BTW's crafting systems exist in the 1.20.1 port. Data comes from `data/recipes/*.json` (extracted by E1). Code is in `io.github.neworangecatfish.btcf.recipe`.

## Data flow

```
data/recipes/*.json  --tools/generate_recipes.py-->  src/main/resources/data/btcf/recipes/**  (1,421 files)
                                                      src/main/resources/data/minecraft/recipes/**  (202 files, forge:false)
                                                      src/main/resources/data/btcf/recipe_manifest.json
```

- Regenerate: `python3 -I tools/generate_recipes.py`. CI runs `--check` and fails when the committed output is stale.
- Ids come from `tools/recipes/idmap.py` (see "Id mapping"). Nothing else decides ids.
- `tools/recipes/vanilla_recipe_ids_1_20_1.txt`: names of the 1,174 vanilla 1.20.1 recipes, used to check that every removed recipe id exists.

## Recipe types

Custom types (all registered by `BtcfRecipeRegistration`, serializer name = type name). Every custom file has `order` (position in BTW's list: lowest first wins) and a `btcf` object with the source row (ignored by the code).

| Type | BTW system | Lookup |
| --- | --- | --- |
| `btcf:cauldron`, `stoked_cauldron`, `crucible`, `stoked_crucible`, `mill_stone`, `loom` | bulk engine | `BtcfRecipes.findBulk(level, BulkSystem, stacks)` |
| `btcf:kiln` | kiln (`cook_time_multiplier`) | `findKiln(level, blockState)` |
| `btcf:saw` | saw | `findSaw(level, blockState)` |
| `btcf:turntable` | turntable (`rotations`, `output_block`, `ejected_items`) | `findTurntable(level, blockState)` |
| `btcf:piston_packing` | piston packing | `findPistonPacking(level, stacks)` |
| `btcf:hopper_filtering` | hopper filter and soul recipes (`soul_recipe`) | `findHopperFiltering(level, stack, filterState, soul)` |
| `btcf:soulforge` | 4x4 shaped or shapeless | `findSoulforge(level, sixteenStacks)` |
| `btcf:log_chopping` | axe plus one item in the grid (`result_low_quality` for axes of tool level 1 or less) | `findLogChopping(level, stack)` |
| `btcf:conditional` | wraps a vanilla shaped or shapeless recipe, matches only while a difficulty parameter has `must_be` | normal crafting table lookup |

Vanilla types used as they are: `minecraft:crafting_shaped`, `crafting_shapeless`, `smelting` (`cookingtime` = 400 shifted left by BTW's `extra_int`), `campfire_cooking` (4800 ticks). Lookups: `findSmelting`, `findCampfire`.

Matching rules (read from BTW's `BulkRecipe`, unit tested in `BulkMatchingTest`): all inputs together, extra items ignored, a tag input needs its count of ONE member item, first match in BTW order wins. The machine threads call the finders and use `BulkRecipe.consume(stacks)` to take the inputs.

Items and blocks are looked up lazily, so a recipe that names something nobody registered yet still parses and just never matches. Vanilla-typed recipes carry `forge:item_exists` and `forge:tag_empty` conditions for the same reason: they switch on by themselves when the item lands.

Difficulty parameters: `RecipeConditions.register("CanMakeEasyStoneTools", level -> ...)`. Unregistered means false (BTW's default modes). The difficulty thread (M1) should register both parameters (`CanMakeEasyStoneTools`, `CanCraftTorchesFromCoal`).

## Id mapping (convention, change it freely)

- `vanilla:<yarn 1.6.4 name>` to a 1.20.1 id with a table (`V`, `VM` in `idmap.py`). Metadata variants (wool and dye colours, wood types, slabs, skulls, flowers) map to separate ids. Yarn 1.6.4 misnames some blocks: `stone_bricks` is cobblestone, `stone_brick` is stone bricks, `stone_block` is stone. Meta 32767 (any) maps to a tag where vanilla has one.
- `btw:<field>` to `btcf:<snake_case>`. When both an item and a block have the same BTW name (11 cases, for example `diamondIngot`, `wickerPane`), the block is `btcf:<name>_block` and the item keeps the plain name.
- BTW metadata is turned into ids by rules for: aesthetic blocks (names read from BTW's `SUBTYPE_*` constants), siding, moulding, corner and decorative families (`btcf:<material>_siding`, `_corner`, `_moulding`, `_column`, `_pedestal`, `_table`), wood stub items, strata variants (`mid_strata_`, `deep_strata_`), colours (`btcf:<colour>_wool_piece`, `_knit_wool`, `_wool_slab`, `_candle`, `_vase`), bark by wood type, tuning fork (`btcf:tuning_fork` with `{Note:n}`), planters, unfired pottery.
- Tags: `BTWTags.coloredDyes[i]` is `forge:dyes/<colour>`, a few map to vanilla or forge tags, the rest to `btcf:<snake_case>` item tags. **Tag members are not extracted yet**, so recipes that need a btcf tag are switched off until someone writes the tag file.
- `recipe_manifest.json` lists every btcf item id (571) and tag (40) the recipes name, with counts. Blocks/items threads: that is the demand list. If you register a different id, edit `idmap.py` and regenerate.

## Not done

See `docs/threads/port-recipes.md`.
