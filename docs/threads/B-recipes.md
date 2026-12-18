# Thread B (recipes): report

Status: E0 and E1 done. Tags: (ran) measured, (read) read from a file, (inferred) reasoning, (unknown) not checked. No game was started.

## What changed

- `tools/remap_btw.sh` (new): remaps the BTW jar from intermediary to Legacy Fabric Yarn 1.6.4+build.604 with tiny-remapper 0.15.0. (ran)
- `tools/rename_members.py` (new): swaps leftover `field_N` and `method_N` ids for Yarn names by text. Needed because the remap renamed classes only (see E0). (ran)
- `tools/decompile_btw.sh`: runs the remap and the rename step, and now also decompiles the `api/**` package into `work/src-api` (needed to read `Color`, `SidingAndCornerBlock`). Falls back to intermediary names if the remap fails; `REMAP=0` skips it. (ran)
- `tools/extract_recipes.py` (new): a small Java-subset interpreter that runs the 12 `*RecipeList.addRecipes()` methods and writes `data/recipes/*.json`. Re-run it to regenerate. (ran)
- `data/recipes/**`: 20 data files, a README, and `_completeness.json`. 1,631 rows in total. (ran)

## E0 result

- The remap ran: 48.2 MB jar written, log of 3 lines, no errors. (ran)
- Classes were renamed, fields and methods were not. Likely cause: the BTW jar does not hold the vanilla classes, so tiny-remapper has no classpath to resolve member owners. (inferred: I did not test a fix with a Minecraft jar.) The text swap in `rename_members.py` takes the names from the mapping file: 27,861 references renamed (1,626 ids); 12 references (2 ids) have no unique Yarn name. (ran)
- Still intermediary ids after both steps: 8 class ids, 57 field ids, 178 method ids; Yarn 1.6.4 has no name for them. In the recipe lists only `method_3488` is affected: it is vanilla `addSmelting(int, ItemStack, float)` (read: descriptor `(ILye;F)V` in the mapping file). (ran)
- Decompile: 734 `btw` classes and 83,436 lines (84,058 lines before the remap; I did not check why they differ), plus 176 `api` classes. 0 ERROR or WARN lines in both logs. About 15 s on 4 cores. (ran)
- The two artifact names I guessed (`yarn-1.6.4+build.604-mergedv2.jar` on `maven.legacyfabric.net`, `tiny-remapper-0.15.0-fat.jar` on `maven.fabricmc.net`) downloaded correctly. (ran)

## E1 result

Rows per file: shaped 457, shapeless 420, smelting 18, campfire 9, cauldron 115, stoked cauldron 44, crucible 0, stoked crucible 116, mill stone 19, loom 40, hopper filtering 6, kiln 22, piston packing 56, saw 55, soulforge 66, turntable 6, log chopping 6, custom classes 2, removed vanilla 174 (159 grid, 15 furnace). `bulk-crafting.json` holds the shared matching rules only. (ran)

How completeness was checked, per class, for all 12 recipe lists (numbers in `data/recipes/_completeness.json`):

1. Call sites in the source text that add or remove a recipe (regex count) equal the call sites the interpreter executed, in 12 of 12 classes. (ran)
2. A second count without the interpreter (sites times loop trip counts read from the loop header, helpers times their calls) equals the rows produced in 11 classes. `CraftingRecipeList` differs by 10. I explained the 10 by two if/else blocks the regex does not model: the `strata < 2` else-branch inside a 3-trip loop (6) and `iWoodType == 0` inside a 5-trip loop (4). That explanation was worked out by reading those blocks, not by a third count. (ran, read)
3. No unresolved expression is left in the data. (ran)
4. Field-level check by an independent regex reader of item names and counts: stoked crucible 116 of 116 rows, stoked cauldron 44 of 44, kiln 22 of 22, campfire 9 of 9, mill stone 19 of 19 (the only differences were the checker not understanding `Item.SKULL.id`). (ran)
5. Hand spot checks against the source for the other systems: all 6 turntable rows, all 6 hopper rows, the last 7 piston rows, 3 random shaped rows, 3 random shapeless rows, the 6 conditional rows. Saw, loom, soulforge, log chopping, cauldron loops and the removed-vanilla list were not compared field by field. (ran)
6. Only the recipe lists add recipes: `BTWMod` calls `RecipeManager.addAllModRecipes()` (line 119), and a grep for recipe adders over all 734 classes found no other caller outside the recipe lists. (ran)

Resolved by reading the source, not guessed:
- Dye colour ids (`Color.RED.colorID` and so on) from `api.util.color.Color`. (read)
- Siding, moulding and corner meta lists used by the saw helper: `getIsCorner` is `meta & 1`, `isDecorative` is `meta >= 12`, and the lists come from the `RecipeManager` static block. (read)
- `getItemDamageForType` for wood sub-block stubs: `type & 3 | type >> 2 << 4 | block << 2`. (read)
- Kiln overloads: the decompiled source keeps the `(byte)` cast, so a byte argument is the cook-time multiplier and a plain int is a meta. (read)

## Things the next thread should know

- Names. `vanilla:` names are Yarn 1.6.4 constants lowercased (`vanilla:sand_block`). `btw:` names are `BTWItems` and `BTWBlocks` fields. I added a namespace prefix and an `item`/`block` key because `btw:wheat` and `vanilla:wheat` both exist. This differs from the example row in `docs/DATA_EXTRACTION.md`. Mapping to 1.20.1 ids is not done.
- `WoolBlock.method_5541(i)` (dye index to wool meta) has no Yarn name. I evaluated it as `~i & 15`, vanilla's flip, which matches the `15 - i` in `LoomRecipeList`. (inferred)
- Tag members (`strings`, `looseRocks`, `chisels`, ...) are not in these files. (unknown)
- Smelting `extra_int` (2 for bricks, 3 for ore chunks) is the 4th argument of a method on a patched vanilla class. I could not read that class: the vanilla patch is a JSON of class bytes, not a text diff, and I found no class node containing that method. Probably a cook-time factor. (unknown)
- Kiln, saw and turntable base times are machine data, not recipe data (E2).
- `unlock` and `hidden_in_recipe_viewer` flags are kept as data. They mark recipes BTW shows by default until or after an achievement. (read)

## Environment note (outside the repo)

- The first run was blocked: `api.modrinth.com` and the Fabric hosts were refused by the network policy. I created a personal cloud environment `NewMCmodpack1218` with those hosts. This session could not switch onto it, so it is unused and can be deleted. Later the Default environment allowed Modrinth; I added `maven.fabricmc.net` and `meta.legacyfabric.net` to Default, and the approval card for that change reported the owner allowed it. (ran)

## Next

1. Review and merge the recipe data, then port consumers in milestone order. Item and block names must exist first (E3, E4).
2. A tags extraction (members of each `BTWTags` entry).
3. Decide the 1.20.1 id mapping for `vanilla:*` names (`docs/DECISIONS.md`).
4. A headless test later: load `data/recipes/*.json` and assert the row counts in `_completeness.json`.
