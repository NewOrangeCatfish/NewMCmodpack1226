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
| `btcf:wool_shaped` | shaped crafting with `colour_mode` `armor` (result gets `display.color` = average wool colour) or `block` (result is the vanilla wool block of the closest colour). BTW's `WoolArmorRecipe` (4 rows), `WoolBlockRecipe` (1 row) | normal crafting table lookup |
| `btcf:knitting` | knitting needles + exactly 2 wool pieces give the knitting item (damage 599, `display.color` = closest wool colour to the average). BTW's `KnittingRecipe` | normal crafting table lookup |
| `btcf:fishing_rod_baiting` | one fishing rod + one item of `btcf:fishing_bait`, nothing else, gives the baited rod with the rod's tag and damage. BTW's `FishingRodBaitingRecipe` | normal crafting table lookup |
| `btcf:conditional` | wraps a vanilla shaped or shapeless recipe, matches only while a difficulty parameter has `must_be` | normal crafting table lookup |

Vanilla types used as they are: `minecraft:crafting_shaped`, `crafting_shapeless`, `smelting` (`cookingtime` = 400 shifted left by BTW's `extra_int`), `campfire_cooking` (4800 ticks). Lookups: `findSmelting`, `findCampfire`.

Matching rules (read from BTW's `BulkRecipe`, unit tested in `BulkMatchingTest`): all inputs together, extra items ignored, a tag input needs its count of ONE member item, first match in BTW order wins. The machine threads call the finders and use `BulkRecipe.consume(stacks)` to take the inputs.

Items and blocks are looked up lazily, so a recipe that names something nobody registered yet still parses and just never matches. Vanilla-typed recipes carry `forge:item_exists` and `forge:tag_empty` conditions for the same reason: they switch on by themselves when the item lands.

Difficulty parameters: `RecipeConditions.register("CanMakeEasyStoneTools", level -> ...)`. Unregistered means false (BTW's default modes). The difficulty thread (M1) should register both parameters (`CanMakeEasyStoneTools`, `CanCraftTorchesFromCoal`).

## Id mapping (convention, change it freely)

- `vanilla:<yarn 1.6.4 name>` to a 1.20.1 id with a table (`V`, `VM` in `idmap.py`). Metadata variants (wool and dye colours, wood types, slabs, skulls, flowers) map to separate ids. Yarn 1.6.4 misnames some blocks: `stone_bricks` is cobblestone, `stone_brick` is stone bricks, `stone_block` is stone. Meta 32767 (any) maps to a tag where vanilla has one.
- `btw:<field>` to `btcf:<snake_case>`. When both an item and a block have the same BTW name (11 cases, for example `diamondIngot`, `wickerPane`), the block is `btcf:<name>_block` and the item keeps the plain name.
- BTW metadata is turned into ids by rules for: aesthetic blocks (names read from BTW's `SUBTYPE_*` constants), siding, moulding, corner and decorative families (`btcf:<material>_siding`, `_corner`, `_moulding`, `_column`, `_pedestal`, `_table`), wood stub items, strata variants (`mid_strata_`, `deep_strata_`), colours (`btcf:<colour>_wool_piece`, `_knit_wool`, `_wool_slab`, `_candle`, `_vase`), bark by wood type, tuning fork (`btcf:tuning_fork` with `{Note:n}`), planters, unfired pottery.
- Tags: BTW tag ids (`BTWTags`, loc ids such as `wools/colored`, `fishing_bait`) become `btcf:<loc id>` item tags. `tools/extract_tags.py` reads the members from the decompiled `BTWTags` into `data/tags.json` (276 tags: 260 fields plus the 16 coloured dye tags; 1,019 entries; `work/src` needed, so the output is committed). The generator writes `data/btcf/tags/items/<id>.json` from it (btcf members are `required: false`, so a tag works before every item exists). Four tags are empty in BTW's own source (wolf low quality, pig low and high quality, herbivore high quality). The generator owns only the tag files listed in the previous manifest and stops with `TAG CLASH` if a hand-written tag with members is in the way. A BTW `ANY` metadata on a block family maps to an `any` list of ids instead of a made-up tag.
- `recipe_manifest.json` lists every btcf item id (635) and tag (69) the recipes name, with counts. Blocks/items threads: that is the demand list. If you register a different id, edit `idmap.py` and regenerate.

## Not done

See `docs/threads/port-recipes.md`.

## Wool colours

`recipe/logic/WoolColors` (pure logic, unit tested) holds the sixteen wool colours in dye order (0 black ... 15 white), the per-channel integer average and the nearest-colour search. Both are translated from BTW CE's `WoolItem` (CC BY 4.0; credit in CREDITS.md), including the nine blended "hard points" (purple = red + blue, light blue = blue + white, orange = red + yellow ...) and the brightness fallback for greys. A wool item is recognised by its name: `<colour>_wool_piece`, `<colour>_knit_wool`, and the vanilla `<colour>_wool` block. Colours are stored as `display.color` (same tag as dyed leather armour); the armour and knitting items must read that tag when they land. The wool block flip (BTW `15 - index`) is just the colour name here, because 1.20.1 has one block per colour. (inferred for the flip, read for the rest)

## Mid strata is vanilla deepslate (Decision 4)

`idmap.py` maps `btcf:mid_strata_*` ids to vanilla deepslate where vanilla has the block: stone to `deepslate`, the cobblestone family to `cobbled_deepslate*`, stone slab, stairs and wall to `polished_deepslate_*`, stone bricks to `deepslate_bricks`, cracked and chiseled bricks, brick slab, stairs and wall to their deepslate versions. What vanilla lacks becomes a btcf deepslate block (`deepslate_name` in `idmap.py`): `deepslate_` and `deepslate_brick_` siding, corner, bench, moulding, column, pedestal, table (the decorative wall is the vanilla wall), `deepslate_piece`, `deepslate_brick_piece`, `mossy_cobbled_deepslate` (+ `_wall`), `mossy_deepslate_bricks`, `loose_cobbled_deepslate` (+ `_slab`), `loose_deepslate_brick` (+ `_slab`). `tools/gen_registry.py` registers these by renaming the BTW mid-strata variants (`apply_decision_4`): the parts use vanilla `polished_deepslate` and `deepslate_bricks` textures by reference; mossy and loose blocks keep their BTW CE mid-strata textures (no vanilla texture exists). Every other mid-strata block (rough, placed, infested, stairs) is not registered and listed in `blocks.json` under `dropped_records_decision_4`. No recipe is dropped: all 870 vanilla-typed recipes load in `vanillaTypedRecipesLoadWhenTheirItemsExist`. (ran)

## JEI and recipe book categories

- JEI (optional, compileOnly): one category per machine type, plus crafting-grid extensions for `btcf:knitting`, `btcf:fishing_rod_baiting`, `btcf:wool_shaped` and `btcf:conditional` (shows the wrapped recipe). Compiled; never opened in a client. (ran build, unknown client)
- Recipe book: the generator sets `category` from the result id (`book_category`, `cooking_category` in `tools/generate_recipes.py`): building 455, equipment 69, redstone 30, misc 293; cooking food 21 and blocks 2. Name-based heuristic. (inferred)
