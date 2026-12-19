# Close the wip rows (thread `Finish in-progress feature rows`, 2026-12-19)

Start: 187 `wip` rows (audit counts). Most were audit false positives: the behaviour was already ported by earlier threads
and the heuristic in `tools/audit_features.py` did not know it. A few were real gaps. Evidence tags: (ran) (read) (inferred).

## Real gaps written (all with GameTests in `gametest/FamilyRowGameTests.java`)
- Falling slabs: `block/FallingSlabBlock` for sand, gravel and sand-and-gravel slabs. The falling entity carries the slab as TOP; `onLand` turns it into a bottom slab or joins a bottom slab below into a double slab (`Level.setBlock` returns false for an identical state, so vanilla would drop an item). Bad break (no shovel) drops 3 piles (`tools/gen_drops.py` BAD_BREAK).
- Mossy white cobble wall, `urn_block` (placed urn, `pottery/UrnBlock`) and the `urn` item placing it. A powered soul hopper above an urn fills it into a `soul_urn` at 8 souls (BTW HopperTileEntity); without an urn it overloads as before. The urn box lift under a hopper is not ported.
- Sapling growers: `flora/BtcfTreeGrower` + `tools/gen_tree_features.py` (datapack features `btcf:sapling/*`). BTW trunk heights: oak 4..6, big oak 5..16, taiga 6..9, taiga pine 7..11, birch 5..7, jungle 4..10, big jungle 10..30 (read from `data/worldgen.json`). Leaf shapes are vanilla's (inferred). Oak 9:1 oak/big oak, spruce 10:10, jungle big only with 2x2 saplings.
- Jack o'lantern (`farm/JackOLanternBlock`): bursts into 1 candle, water turns it into a carved pumpkin and returns the candle. Carved pumpkin bursts into nothing (BTW has no burst item).
- Bonus chest replaced by a bark box with 1 golden dung (`worldgen/BonusBasketFeature`, datapack override `data/minecraft/worldgen/configured_feature/bonus_chest.json`).
- `btcf:wheat` is herbivore and pig food (`btcf_data/animal_foods.json`); creeper oysters squelch once per craft tick (`placed/CraftedSounds`).

## Audit mechanism (new)
`tools/audit_features.py` has `BLOCK_EVIDENCE`, `ITEM_CLASS_EVIDENCE` and more `PORTED_AS` rows. A row may only be `done` while every named test method still exists in a GameTest or JUnit source (`evidence()`); a renamed test sends it back to `wip`. Umbrella records and legacy items are `ported-differently` with a reason.

## Not touched
- Hand-dug clay drop stays as it is (owner: 1 clay + 4 dirt piles).
- Rows that need a client stay `needs-playtest`.
