# Pickaxe ladder check: mining levels, stats and traits

Branch `claude/project-thread-r9y3o4`. **Test code only, not for `dev`** (the ladder is a tech tree change the owner has not approved). Tags: (ran) measured, (read) read from a file, (inferred) reasoning, (unknown) not checked.

## Verdict

The 12 step ladder works in real Tinkers 3.12.1.231 with Forge tiers (ran). It does not work by only adding tiers and materials: four things must change with it, and three of the doc's traits need changing.

## Proposed table (ran, wood handle and binding)

| # | Pick | Durability | Mining speed | Hit damage | Head: durability / speed / attack | Trait |
| --- | --- | --- | --- | --- | --- | --- |
| 1 | Flint or stone | 100 | 3.5 | 2.5 | 100 / 3.5 / 0.5 | as Tinkers (jagged, stonebound) |
| 2 | Copper | 180 | 4.25 | 2.75 | 180 / 4.25 / 0.75 | experienced (was dwarven) |
| 3 | Bronze | 270 | 4.75 (5.25 fresh) | 3.0 | 270 / 4.75 / 1.0 | maintained, bonus cut from 6 to 0.5 |
| 4 | Iron | 360 | 5.5 | 3.25 | 360 / 5.5 / 1.25 | magnetic |
| 5 | Deep iron | 470 | 6.0 | 3.5 | 470 / 6.0 / 1.5 | reinforced (was stoneshield) |
| 6 | Steel | 682 | 6.75 | 3.9 | 620 / 6.75 / 1.75 | ductile |
| 7 | Cobalt | 760 | 7.56 | 4.1 | 760 / 7.0 / 2.1 | lightweight |
| 8 | Mithril | 900 | 8.0 (10 with momentum) | 4.3 | 900 / 8.0 / 2.3 | momentum |
| 9 | Manyullyn | 1100 | 10.0 | 4.5 (up to 6.1) | 1100 / 10.0 / 2.5 | ambush |
| 10 | Netherite | 1350 | 10.75 | 4.7 | 1350 / 10.75 / 2.7 | worldbound |
| 11 | Adamantium | 1600 | 11.5 | 5.0 | 1600 / 11.5 / 3.0 | reinforced |
| 12 | Soulforged steel | 2250 | 12.0 | 5.0 | BTW item, not Tinkers | none |

Where a later step does not feel better than an earlier one:

- Reinforced saved about a quarter of the wear (27 of 100, ran), so adamantium lasts about as long as soulforged (about 2,100 against 2,250, inferred).
- Mithril with momentum (10.0) ties manyullyn.
- Manyullyn's ambush hits for 5.5 with you at full health and 6.1 with both at full health, more than netherite, adamantium and soulforged (ran). It is a weapon bonus on a pickaxe; I would leave it.
- Soulforged ties adamantium in damage. An adamantium pick with three haste upgrades mines at 23.5 against soulforged's 12; soulforged with Efficiency V does 38 (ran). Upgrades move to the next head when the head is swapped (ran through the Tinkers API, not the station screen).

## Must change when the ladder is built (each tried on this branch)

1. **BTW's ore and stone rules count 0 to 3, not tiers.** With only tiers added, flint and copper picks took iron ore (ran). `OreConversion` and `NaturalStone` must ask the tool's mining tier. After the change every pick, sledge hammer and vein hammer gets exactly its own ores over 19 blocks (ran).
2. **Diamond, emerald and netherite upgrades raise the level.** Diamond made a copper pick steel level, emerald made it iron level, netherite made it netherite level (ran). Overrides without `set_stat` fix it (ran).
3. **Traits never fire on BTW stone and ores.** btcf cancels the break, so momentum and magnetic did nothing on stone, deepslate, deep strata stone and iron ore (ran). This is true on `dev` today. Calling Tinkers' after-break hooks fixes it (ran, `tinkers/TinkersAfterBreak`).
4. **Tags.** Raising a level only needs the block added to a higher tag. Lowering does not: `minecraft:deepslate` must leave `needs_iron_tool` for bronze. Tinkers' cobalt ore is iron level today and must go to steel; ancient debris to manyullyn.

## Traits the doc names

| Doc says | Result |
| --- | --- |
| Copper: faster the deeper you go | True, but too much: 11 at y=0 and 16.4 at y=-58 with Tinkers' own numbers (ran), more than any pick. Dwarven is Java, so it was swapped out. |
| Bronze: (hidden trait) | Maintained gave 12.5 speed on a fresh pick (ran), double iron. Cut by a data override. |
| Iron: pulls drops to you | True on cobblestone and copper ore; on BTW stone and ores only with fix 3. |
| Deep iron: stone sometimes costs no wear | False. Stoneshield saved nothing on stone, deepslate, deep strata, cobblestone or gravel, and on netherrack it ate drops (ran). Reinforced does what the doc says. |
| Cobalt: mines fast | True, +8%. |
| Mithril: faster the longer you mine | True, +25%; on BTW stone and ores only with fix 3. |
| Manyullyn: long lasting, best weapon so far | True. |
| Netherite: does not burn in lava | True with worldbound (ran). |
| Steel (ductile) | +10% durability, +5% damage. |

## Heads and hammers

- Deep iron, mithril, netherite and adamantium load as materials and build a pickaxe, sledge hammer and vein hammer (ran).
- Only netherite has a molten fluid in Tinkers. Deep iron, mithril and adamantium need new fluids before a head can be cast (ran: 0 casting recipes).
- Bronze exists only if some mod tags a bronze ingot (read).
- A hammer takes the best level of its head and its large plates (ran). You still need the metal, so nothing is skipped.
- Every other Tinkers head was moved to the step that makes it and capped below that step's ladder metal (`tools/gen_ladder_test.py`). Which step makes each side material is (inferred).
- `btcf:nm_blood` is left at 1200 / 8 / 3 at steel level. That beats cobalt and mithril. It needs refined diamond and blood orbs (read), but whether that is late enough is open.

## Open for the final version

1. Sledge and vein hammers dig one block when the middle block is BTW stone, deepslate or a BTW ore (ran, true on `dev` today). Cobblestone, copper ore, obsidian and the new ores dig 3x3. Keep (my pick, it protects BTW's mining) or let hammers dig BTW stone 3x3.
2. The blood head above: leave (my pick, it is Nightmare content) or cap to steel numbers.

## Tests (ran)

- `ladder` GameTests with real Tinkers: 18 of 18 passed.
- Whole suite on this branch with real Tinkers: 3 of about 1,340 failed. Two are missing placeholder models and names. One is `aStonePickTurnsIronOreIntoRoughStoneAndThrowsAChunk`, which the ladder changes on purpose (stone no longer gets iron). So CI on this branch is red.

## Not tested (unknown)

Anything on the client (looks, tooltips, station screens), a person playing it, crafting or casting a new head for real, Create, Mekanism or Ice and Fire loaded at the same time, and ore world generation (placeholder blocks).

## How to run

```
mkdir -p work/scan/tconstruct   # unpack the Tinkers jar's data/ folder there
python3 -I tools/gen_ladder_test.py proposed      # or: stock
BTCF_GAMETEST_FILTER=ladder ./gradlew runGameTestServer -PrealMods=tinkers -PsrgMcp=<srg-mcp.srg>
```

Numbers print as `LADDER ...` lines in the log.
