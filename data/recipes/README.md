# data/recipes

All recipes of BTW CE 3.1.1 as plain JSON, extracted from the recipe lists (E1). Facts only, in our own format. No BTW or Mojang code is in this folder.

Regenerate (needs `work/` from `tools/decompile_btw.sh`):

```
bash tools/decompile_btw.sh
python3 -I tools/extract_recipes.py
```

The script exits non-zero if a completeness check fails.

## Files

One file per system. Each file is `{system, description, semantics[], source_classes[], row_count, rows[]}`.

| File | Rows | What |
| --- | --- | --- |
| `shaped-crafting.json` | 457 | 3x3 grid recipes (includes 6 difficulty-conditional rows, 5 with a custom result class) |
| `shapeless-crafting.json` | 420 | shapeless grid recipes |
| `smelting.json` | 18 | furnace inputs added by BTW |
| `campfire.json` | 9 | campfire cooking |
| `cauldron.json` | 115 | cauldron |
| `stoked-cauldron.json` | 44 | cauldron on a stoked fire |
| `crucible.json` | 0 | BTW defines no unstoked crucible recipe |
| `stoked-crucible.json` | 116 | crucible on a stoked fire |
| `millstone.json` | 19 | mill stone |
| `loom.json` | 40 | loom |
| `hopper-filtering.json` | 6 | hopper filters (3 filter, 3 soul-sand) |
| `kiln.json` | 22 | kiln |
| `piston-packing.json` | 56 | piston packing |
| `saw.json` | 55 | saw |
| `soulforge.json` | 66 | soulforge 4x4 grid (24 in `SoulforgeRecipeList`, 42 in `CraftingRecipeList`) |
| `turntable.json` | 6 | turntable |
| `log-chopping.json` | 6 | axe plus log in the grid (extra system, not in the 14) |
| `custom-crafting.json` | 2 | recipe classes that run code, plus a description of each custom class |
| `bulk-crafting.json` | 0 | shared engine of six systems, with the matching rules; no rows of its own |
| `removed-vanilla.json` | 174 | vanilla recipes BTW removes (159 grid, 15 furnace) |
| `_completeness.json` | | generated check numbers (see below) |

## Names

- `btw:<field>`: the field name in `BTWItems` or `BTWBlocks` (BTW's own name, camel case). Names ending in `StubID` are BTW's stub items for wood sub-blocks.
- `vanilla:<name>`: the Legacy Fabric Yarn 1.6.4 field name of the vanilla item or block, lower-cased (`vanilla:gold_nugget`, `vanilla:sand_block`). These are 1.6.4 names, not 1.20.1 ids. Mapping to 1.20.1 registry names is a later step (`docs/DECISIONS.md`).
- The key says which registry: `"item"` or `"block"`. A namespace prefix is used because the same short name exists on both sides (for example `btw:wheat` and `vanilla:wheat`). This differs from the example row in `docs/DATA_EXTRACTION.md`, which had no prefix.
- `{"tag": "strings"}`: a BTW tag (`BTWTags.strings`). Tag contents are not in these files (that is a data job for the items and blocks extraction). `count` on a tag entry is the stack size asked for.

## Stack fields

`{"item": ..., "count": n, "meta": m}`. `meta` is only present when the source gave one. `32767` means any meta. A stack with no `meta` was written without one in the source (bare item or one-argument stack).

Smelting and campfire inputs are item ids with no count or meta because the source keys them by id.

## Row fields by system

- Grid systems (`shaped`, `soulforge`): `output`, `shape`, `pattern` (rows of key characters, space = empty), `key` (character to ingredient).
- `shapeless`: `output`, `shape`, `inputs`.
- Bulk systems (`cauldron`, `stoked-cauldron`, `stoked-crucible`, `millstone`, `loom`): `inputs`, `outputs`.
- `kiln`, `saw`: `input_block`, `metas`, `outputs`; kiln adds `cook_time_multiplier`.
- `turntable`: `input_block`, `metas`, `output_block` (null = block is removed), `output_meta`, `rotations`, `ejected_items`.
- `piston-packing`: `inputs`, `output` (`block`, `meta`), `secondary_outputs`, `visual_output`.
- `hopper-filtering`: `input`, `filter`, `hopper_output`, `filtered_output`, `soul_recipe`.
- `log-chopping`: `input`, `output`, `secondary_outputs`, plus `*_low_quality` variants.
- All rows: `source` is the BTW class and method that added the row.
- Optional on any row: `unlock` (`default_after_achievement` or `default_until_achievement`, an achievement constant name), `hidden_in_recipe_viewer` (BTW hides it in EMI), `condition` (`difficulty_parameter`, `must_be`), `custom_class`.

## Row order

Rows keep the order in which BTW adds them. For the bulk systems and for piston packing the first matching recipe wins, so order matters. Do not sort.

## Completeness checks (ran)

`_completeness.json` holds, for each of the 12 recipe list classes:

1. `call_sites_in_text`: call sites that add or remove a recipe, counted by regex over the source text (all comments stripped).
2. `call_sites_executed`: distinct call sites the interpreter reached. Equal to the text count for every class, so no site was skipped.
3. `recipes_and_removals_produced`: rows written, expanded through for-loops and helper methods.
4. `regex_expected_with_loops_and_helpers`: a second count made without the interpreter: sites times the trip count of the enclosing loop (read from the loop header), helper methods times their number of calls. It does not model `if`. `explained_if_else_difference` is the gap, and it exists only in `CraftingRecipeList` (-10: an if/else inside a 3-trip loop and an `if` inside a 5-trip loop).
5. `loops_expanded`: every for-loop run, with trip counts.
6. `interpreter_errors` and `interpreter_warnings`: both empty.

`counts_agree` is true for all 12 classes. These checks show every call site ran the expected number of times. They do not prove each field was read right. Field-level checks were done for five systems by an independent reader and for a few dozen other rows by hand; saw, loom, soulforge, log chopping and removed-vanilla were not compared field by field (see `docs/threads/B-recipes.md`).

## Known gaps

- `smelting.json` `extra_int` (2 or 3): the 4th argument of a method on a vanilla class that BTW patches. That class is not in `btw/**`. Meaning unknown, probably a cook-time factor (inferred).
- Tag contents (`strings`, `looseRocks`, ...) are not listed here.
- Recipes created at run time by other code (none found: only the recipe lists add recipes, `BTWMod` calls `RecipeManager.addAllModRecipes()` once; ran: grep over all 734 classes).
- Vanilla recipes BTW did not touch are not listed (they are vanilla).
- Add-on recipes from EMI shims are not recipes.
