# Thread C: block and item stats (E3, E4)

Branch `claude/project-thread-5zpc71`. Outputs: `data/blocks.json`, `data/items.json`, `tools/extract_blocks_items.py`, `tools/extract_blocks_items.sh`, `tools/check_blocks_items.py`. All from BTW CE 3.1.1 (CC BY 4.0). No game run, no EULA step.

## What changed

- `data/blocks.json`: 300 block records (284 registry rows plus 16 coloured candles), 15 materials, 30 step sounds. Per block: id, class chain, hardness, resistance, light value and opacity, step sound, flammability, buoyancy, furnace burn time, effective tool classes, harvest and efficient tool level, constant overrides, per-metadata tables, drop and spawn calls, and the BTW class name in `source`. (read)
- `data/items.json`: 206 item records, plus `tool_materials`, `armor_materials`, `armor_base_durability_by_slot`, and `custom_block_items` (block to item class). Per item: id, class chain, durability, stack size, burn time, food values and effects, armor slot, weight, knockback resistance, damage reduction and durability, tool class, material, speed, damage, enchantability. (read)
- Regenerate: `bash tools/extract_blocks_items.sh` (needs `tools/decompile_btw.sh` run first; makes a venv under `work/` and installs `tree-sitter` and `tree-sitter-java` from PyPI). Check: `python3 -I tools/check_blocks_items.py`.
- Method: tree-sitter parse of every decompiled class, then partial evaluation of each `new Block(...)` and `new Item(...)` call: constructor arguments are bound, `super(...)` chains are followed, `this.setX(...)` calls, `this.field = ...` writes and `if` conditions on known values are executed in order, then the trailing `.setY(...)` chain is applied. Output holds numbers, names and flags only, never code. (ran)

## Completeness (ran, `tools/check_blocks_items.py`)

| File | Registry rows | Extracted | Listed as not extracted | Silently missing |
| --- | --- | --- | --- | --- |
| blocks | 332 | 330 (284 blocks, 1 array of 16 candles, 15 materials, 30 sounds) | 2 | 0 |
| items | 211 | 206 | 5 | 0 |

Not extracted, with reason (read):
- `structureVoid`: declared in `BTWBlocks`, never assigned in 3.1.1. Dead field.
- `potentialFluidSources`: a `boolean[]`, not a block.
- `woodSidingStubID`, `woodMouldingStubID`, `woodCornerStubID`, `woodMouldingDecorativeStubID`, `woodSidingDecorativeStubID`: plain int ids in `BTWItems`, not items.

Other checks (ran): 300 distinct block ids, 206 distinct item ids, 0 negative-hardness surprises, 0 records with an unresolved property in items.

How many records carry each value: hardness 294 of 300, resistance 112 (the rest use the vanilla rule that setting hardness raises resistance to 5 x hardness, so each block also has `explosion_resistance_inferred`), step sound 280, light value 30, flammability 68, effective tool 225, tool level 43, drop calls 188, per-metadata tables 25. Items: durability 57, food 43, armor 21, tool 11, burn time 23, stack size 56 (the rest use the default 64, (inferred)).

## Gaps (what is not in the files, and why)

1. Six blocks have no hardness call in BTW code: `stakeString`, `detectorLogic`, `glowingDetectorLogic` (default 0.0) and `workbench`, `chest`, `web` (vanilla constructors, 2.5, 2.5, 4.0). Written as `properties_inferred`, not read. (inferred)
2. Nine stair blocks copy hardness, resistance and step sound from a vanilla block (`class_197.field_499` and similar): `whiteStoneStairs`, `stoneStairs`, `bloodWoodStairs`, `midStrataCobblestoneStairs`, `deepStrataCobblestoneStairs`, `midStrataStoneBrickStairs`, `deepStrataStoneBrickStairs`, `midStrataStoneStairs`, `deepStrataStoneStairs`. Stored as `derived_from`. The vanilla values are not in the decompiled BTW source. (unknown)
3. 14 string properties are built from arrays or concatenation and stayed `unresolved`: translation key of 10 loose and strata stairs, texture of 4 bark boxes.
4. Placement rules, light emission rules, spawn rules and anything else done through vanilla-named methods (`method_NNN`) are kept under their intermediary names in `constant_overrides`, `metadata_overrides`, `vanilla_named_overrides` and `unmapped_vanilla_calls`. Without the Yarn remap (E0) they cannot be named with certainty. Names that BTW itself gives (`canMobsSpawnOn`, `getHarvestToolLevel`, `doesBlockBreakSaw`, `getMovementModifier` and similar) are readable. (read)
5. Normal harvest drops: simple ones appear as `method_398` (item dropped) and `method_431` (damage value) in `constant_overrides` or `metadata_overrides`. Drops that depend on world state, fortune or random rolls are not tabled. Drop and item-spawn calls found in a block class (mostly `dropComponentItemsOnBadBreak`, broken with the wrong tool) are tabled with counts for 188 blocks. Vanilla items in drops keep intermediary names, for example `class_1069.field_4212`.
6. Vanilla blocks and vanilla items that BTW changes (stone hardness, vanilla tools, vanilla food) are not here. That is E8. Exception: the vanilla tool material and armor material tables, which BTW's own tools and armor use, were decoded and are in `items.json`.
7. Block and item ids in this file are BTW 1.6.4 ids. Mapping to 1.20.1 registry names is a later step.

## Mapping assumptions (inferred, from how BTW calls the vanilla methods)

`method_442` setHardness, `method_430` setResistance (vanilla stores 3 x resistance), `method_393` setLightValue, `method_462` setLightOpacity, `method_401` setStepSound, `method_440` setTickRandomly, `method_433` setUnlocalizedName, `method_5546` setTextureName, `method_406` setCreativeTab. Items: `method_3365` setUnlocalizedName, `method_3348` setCreativeTab, `method_6325` setTextureName, `method_3373` setMaxStackSize, `method_3376` setMaxDamage, `method_3340` setAlwaysEdible. Step sounds `class_197.field_484` to `field_491` are wood, gravel, grass, stone, metal, glass, cloth, sand by which BTW blocks use them. All listed under `mapping_assumptions` in both JSON files. Once E0 lands, re-run and compare.

## Findings other threads need

- **The `.patch` files are not text diffs.** They are gzip JSON in ASM-delta format. Each entry holds a Java class file as hex (`content` or `methodNode`). Write the hex to a `.class` file and run `javap -c -p` to read the patched method. This is how the tool and armor material numbers were read (`class_1070` and `class_1029` constructors in `<clinit>`). E8 should use the same route; `docs/DATA_EXTRACTION.md` says "diffs", which is wrong. The method is in `read_patch_enums` in `tools/extract_blocks_items.py`. (ran)
- BTW changes vanilla tool durability: wood 10 uses, stone 50, iron 500, diamond 1561, gold 32, soulforged steel 2250 with harvest level 4. Armor durability uses a base of 16 for every slot. (read)
- `api.*` classes (BTW's public API package) hold the base classes and enums for blocks and items, and `tools/decompile_btw.sh` skips them. `extract_blocks_items.sh` decompiles them into `work/src-api`. E0 should add this to the main script. (ran)

## Next

- After E0 lands the Yarn remap: re-run, replace intermediary names, fill gap 4.
- E8 or a follow-up: vanilla block and item changes, to settle gap 2 and gap 6.
- Port threads can read `data/blocks.json` and `data/items.json` now. Rows stay `todo` in `docs/features/registry-*.tsv`; this thread did not change them.
