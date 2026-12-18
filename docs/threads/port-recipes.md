# Thread report: port BTW recipe systems

Branch `claude/port-recipes` (from `dev`). Tags: (ran) measured, (read) read from a file, (inferred) reasoning, (unknown) not checked.

## What changed

- **Recipe types, serializers, lookup API** (`io.github.neworangecatfish.btcf.recipe`): 12 custom recipe types plus `btcf:conditional`, registered by annotation (no edit to `BtcfMod`). Pure logic (`logic/BulkMatching`, `logic/GridMatching`) has no Minecraft classes. Facade `BtcfRecipes` has one finder per system. Details in `docs/recipes.md`. (ran: compiles, tests below)
- **Generator** `tools/generate_recipes.py` with id tables in `tools/recipes/idmap.py`: turns the 1,629 rows of `data/recipes/*.json` into 1,421 recipe files and 202 switch-off files for vanilla recipes. `--check` mode is a CI step. (ran)
- **JEI plugin** `jei/BtcfJeiPlugin` (compileOnly, one class, annotation `@JeiPlugin`): one category per custom type, generic layout. It compiles (ran); **it has never been shown in JEI** (unknown: JEI is not on the dev runtime classpath, see Decision 4).
- **Tests**: 21 JUnit tests (17 new) and 14 GameTests (12 new). (ran, numbers below)
- CI: added a step that runs `generate_recipes.py --check`.

## Results (ran)

- Rows to files: shaped 457, shapeless 386 (34 skipped), smelting 18, campfire 9, cauldron 115, stoked cauldron 44, stoked crucible 116, crucible 0, mill stone 19, loom 40, kiln 22, saw 55, turntable 6, piston packing 56, hopper filtering 6, soulforge 66, log chopping 6. Custom total 551, vanilla-typed 870. Removed vanilla: 174 rows gave 202 vanilla recipe ids (smelting and blasting variants included); 4 chainmail ids do not exist in 1.20.1.
- Skipped: 34 shapeless rows from `addLegacyConversionRecipes` (hidden world-format conversions, meaningless in a new world; they are listed in the manifest with the reason).
- Unresolved ids: 0. Referenced btcf ids: 571, btcf tags: 40 (`recipe_manifest.json`).
- Only 38 of the 870 vanilla-typed recipes load today, because the other 832 name btcf items or tags that nobody registered yet. That is by design (conditions); the GameTest checks that each one is loaded exactly when everything it names exists. The number grows as the blocks/items threads land.
- JUnit: 21 tests passed, 0 failed. `GeneratedRecipesTest` checks every generated file (fields, id syntax, counts equal the source rows minus skipped, removed ids exist in vanilla 1.20.1). `tools/run_gametests.sh`: "All 14 required tests passed". GameTests load the real data pack: all 551 custom recipes parse and survive a network round trip, removed vanilla recipes are gone, and lookups work on real rows that use only vanilla items (golden pickaxe in the stoked crucible, poppy in the mill stone, oak log in the saw, soul sand hopper recipes, the 4x4 soulforge ring, conditional wrapper on and off).

## Needs a human or another thread (not done)

1. **Tag contents**: 40 `btcf:*` item tags are used but empty (`BTWTags` members not extracted). Recipes needing them stay off. (unknown size of the extraction)
2. **Id conventions are mine** (`docs/recipes.md`). Wood and stone sub-block shapes, aesthetic block names, colour names, strata names and the `_block` suffix for 11 item/block name clashes must be reconciled with what the blocks/items thread registers. One edit in `idmap.py` plus a regenerate fixes it. Several mappings are (inferred): wood stub damage decoding, `decorative` names (column, pedestal, table), the `bench` name.
3. **Custom recipe classes with code**: `KnittingRecipe`, `FishingRodBaitingRecipe` (listed in the manifest, no recipe emitted), `WoolArmorRecipe` and `WoolBlockRecipe` (4+1 shaped rows emitted as plain shaped recipes with a fixed colour; the colour averaging is not implemented).
4. **Slot counts above 1** in a shaped key (nine wheat to hay) are not representable in a vanilla shaped recipe; the count is ignored and noted in `btcf.notes`. Check with `grep -rl '"notes"' src/main/resources/data/btcf/recipes`.
5. **Damage-value items** (`boneCarving`, `wickerWeaving`, `webUntangling`, sinew extracting, knitting): the 599/299/600 metas are dropped; whoever implements those items decides how progress is stored. (inferred)
6. **Potion**: a vanilla `potion` meta 0 is a water bottle (NBT `minecraft:water`) in the ingredient JSON.
7. **Furnace and campfire times** are generated as BTW numbers (400 << shift, 4800). The doubling of fuel burn time is not done here.
8. **JEI**: never opened in a real client. No catalysts registered (the machine blocks do not exist yet).
9. Data pack removal ids were checked against the 1.20.1 recipe list (names only, `tools/recipes/vanilla_recipe_ids_1_20_1.txt`), not against a running game with other mods.

## Next

- Machine threads call `BtcfRecipes.*`; blocks/items threads read `btcf_ids_referenced` in the manifest.
- Write the tag files, then re-run `GameTests` to see more recipes load.
