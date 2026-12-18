# Thread E2: machine data

Branch `claude/project-thread-zz6rg2`. Outputs: `data/machines.json`, `tools/extract_machines.py`, `tools/extract_machines.sh`. All from BTW CE 3.1.1 (CC BY 4.0). Static reading only, no game run, no EULA step.

## What changed

- `data/machines.json`: 40 entries (21 block entities, 13 block-only machines, 3 power source entities, 1 platform entity entry, 2 shared-rule entries: cooking vessel and furnace changes). Each entry has numbers, rules in our own words, and the BTW class names in `source`. (read)
- Covered: cauldron, crucible (shared vessel rules: cook progress 4350, fire factor 5 plus 3 per ring block so 5 to 29, stoked cooldown 20, tip-out 8 items, explosion sizing), millstone (200 ticks, nausea from ground netherrack every 40 ticks), hopper (19 slots, eject 8 items every 3 ticks, xp 100 cap, soul overload at 8), block dispenser (16 slots), pulley (4 slots, 20-tick rope step), turntable (rotation ticks 10/20/40/80 by switch), loom (200 ticks, up to 17 looms in a row), brick oven (cook time x4, burn time x8, fuel reserve 14200), campfire (all timers), unfired brick (11900 ticks, rain decay 10), cement, finite torch (24000), hamper, wicker basket, bark box, vase, placed tool, anvil (16 mould slots), arcane vessel (1000 xp), infernal enchanter (bookshelf range 8, cost ladders), kiln, hibachi, stoked fire, bellows, saw, hand crank, gear box, axle, screw pump, lens, detector, buddy block, soulforge (4 by 4 grid), wind mill, vertical wind mill, water wheel, moving platform (speed only).
- Also read from the vanilla patch: BTW changes the furnace to burn time x2 and cook time `400 << shift` (shift 2 for unfired bricks, 3 for ore chunks, otherwise 0). The brick oven multiplies cook time by 4 on top. (ran: javap of the patched methods; shift default 0 is (inferred))
- Regenerate: `bash tools/extract_machines.sh` (needs `tools/decompile_btw.sh`; the script decompiles the `api` package into `work/src-api` itself; only Python standard library). (ran)

## How the numbers are tied to the source

Numbers are not typed in by hand. Each one is looked up in the decompiled source by a named constant or by a regex that names the surrounding statement. A pattern that does not match stops the run. The kiln cook-time multiplier counts (9 recipes at 4, 9 at 8, 4 at the default 1, 22 in total) come from parsing the recipe list. (ran)

## Completeness (ran, built into the script, exit code 1 on failure)

| Check | Source side | Output side | Missing |
| --- | --- | --- | --- |
| Block entities registered in `BTWBlocks` | 21 | 21 | 0 |
| Concrete `*TileEntity` files not registered | 0 (23 files, 2 abstract: `BasketTileEntity`, `CookingVesselTileEntity`) | n/a | 0 |
| Block classes implementing `MechanicalBlock` | 11 (vessel base class covered by cauldron, crucible, arcane vessel) | all present | 0 |
| Power source entities (`entity/mechanical/source`) | 3 | 3 | 0 |

The 14 crafting managers are listed in `_completeness.crafting_managers`; their recipes belong to E1.

## Gaps (not in the file, and why)

1. Power network rules (axle length, power levels, what overpowers, gear box direction rules) are only touched where they set a machine number. E9 owns them. Axle power level uses 2 bits (0 to 3). Level 3 is the axle next to a source, not overpower; overpower is the wind mill storm event (600 ticks, then breaks the machines at the ends of the axle line). Corrected after the E9 findings in `docs/power-rules.md` (PR 10). (read)
2. Moving platform, anchor and pulley: only anchor speed 0.05 per tick and the 20-tick rope step. Platform size limits, what blocks a platform and carried-block rules were not read. (unknown)
3. Cement flow and drying steps run in `CementBlock`, only the stored numbers are here. (unknown)
4. Infernal enchanting rules (which enchantment on which item, scroll types, per-item cost multiplier) are in the container and item code, not here. Only the cost ladder, bookshelf range and block strength are. E4 or a follow-up.
5. Hopper filter tags, bellows blow-distance tags and block dispenser behaviours are named but their item lists are not extracted (`Filtering` tags).
6. Block hardness, resistance and drops for machine blocks are in `data/blocks.json` (PR 3); a few values that were handy (saw, kiln, hand crank, anvil, hibachi, arcane vessel, enchanter) are repeated here from the same constructors.
7. Vanilla things keep intermediary names where a number depends on them: soul sand as `class_197.field_442` (inferred from use), fire as `class_197.field_404`, brick item as `class_1069.field_4242`. Re-check after the Yarn remap (E0).
8. Total times that combine numbers (cook ticks per fire factor, kiln totals 2560 to 20480) are our arithmetic, marked `inferred` in the file.

## Next

- Port threads (M3, M4) can read `data/machines.json` now. Rows in `docs/features/*.tsv` stay `todo`; no headless test exists for any machine, so nothing was flipped.
- E9 (power) should pick up gap 1 and 2; its `data/power.json` can reference machine ids from here.
- After E0 lands the Yarn remap, rerun and replace the intermediary names in gap 7.
