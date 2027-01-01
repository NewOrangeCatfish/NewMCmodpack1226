# Work per ladder step (measurement only, not for dev)

Thread "Measure the work per ladder step". The ladder is a tech tree change the owner has not approved, so nothing here is merged into `dev`. Tags: (ran) measured, (read) read from a file, (inferred) reasoning, (unknown) not checked.

The per-step table and the suggested changes are in the thread's doc: https://claude.ai/artifact/WXubnDWGcZPvP6bhrG9yvZ

## How it was measured

`src/main/java/.../gametest/LadderWorkMeasureGameTests.java` prints `[ladder]` lines with real Tinkers:

```
BTCF_GAMETEST_FILTER=ladder REAL_MODS=tinkers tools/run_gametests.sh
```

The script ends with "FAILED (real mod tconstruct ... did not run)" under a filter, because the filter drops the marker test. The tests themselves passed (ran: 18 of 18, then 3 of 3).

Bronze has no material until a tin ingot exists. For the bronze rows, three temporary tag files under `data/forge/tags/items/` (`ingots/tin`, `ingots/bronze`, `raw_materials/tin`, each one vanilla stand-in item) were added for one run and removed again. They are not committed.

## Main numbers (ran)

- Ticks per full removal of one rock block, with 5 ticks between hits: flint stone 98, iron stone 170, iron deepslate 200, iron deep strata 30, steel deep strata 282, cobalt deep strata 252, iron netherrack 8.
- A pickaxe of harvest level 2 or better needs 10 breaks for stone or deepslate (level 3 for deep strata), and loses 10 durability.
- Swapping to a flint pick after the first hit: stone 42 ticks, deepslate 51.
- Copper (dwarven trait), stone, ticks per hit: y=60 13, y=20 8, y=-20 6, y=-50 5.
- Iron and gold ore: 1 chunk with a stone-tier pick, mean 2.25 from iron tier. Copper ore: mean 3.5 raw. Cobalt ore: 1. Nether gold: mean 4 nuggets.
- Melter on coal: 1 raw copper 379 ticks for 120 mB; 3 iron chunks 103 ticks for 30 mB; 1 iron ingot 303 ticks. On lava (pack override): 2 raw cobalt 651 ticks for 240 mB.
- Casting a pick head (2 ingots): 71 to 92 ticks.
- Iron sledge hammer, one swing: 1 block on stone and on iron ore, 3 on cobblestone. Needs a human check (the test tool was built from 3 materials, so treat it as a hint).
- Repair: one ingot restores the head's durability stat (read: Tinkers `TinkerStationRepairRecipe`, `MaterialRepairModule`).
