# Obtainability check (thread "Check every item can be made", 2026-12-25)

Walks from an empty inventory in a new world and reports items and stages nothing leads to. Tags: (ran) tested, (inferred) reasoning.

## Run

- `tools/run_gametests.sh` runs it at the end of a full run: a second server, running only the `obtainDump` GameTest, writes what it can give
  to `build/obtainable/dump.json`, then `tools/check_obtainable.py` walks it. `REAL_MODS=all` checks the pack with Create, Mekanism, Tinkers and Ice and Fire. CI runs the mod alone.
- By hand: `BTCF_OBTAIN_DUMP=1 BTCF_GAMETEST_FILTER=obtain tools/run_gametests.sh` (dump only), then `python3 -I tools/check_obtainable.py [--mode nightmare|plain] [--why <item>]`. Report: `build/obtainable/report.md`.
- The dump covers recipes of every type, block drops with each tool, mob drops, villager trades, chest loot, world features, structure blocks and tags.
- What the server cannot list is hand-written in `tools/obtainable/rules.json` (stations, gates, things done in the world, drops made in code).

## It fails when

1. A milestone (first tool, fire, pickaxe, 3x3, furnace, bucket, Nether, stoked fire, Wither, End, Dragon, soulforged steel, Mekanism's first machine) is lost or needs a later stage.
2. An item has no source and is not in `tools/obtainable/known_alone.txt` or `known_with_mods.txt`. After adding a source in code, add its rule to `rules.json`. `--update-known` rewrites a list; read the diff.

## Result (ran)

- The first tool is always reachable: pointy stick from leaves and sharp stone from stone, on the bare land.
- With the four mods every milestone is reachable from the bare land, each at its intended stage.
- The mod alone: the End, the Dragon and soulforged steel need chest loot (the librarian's first level-up takes an enchanted book, as in BTW).
- Energy Core Blueprint: **not** locked behind the Dragon. Tinkers steel (sky slimes, steel clusters) makes it reachable right after the Wither.

## Fixed

| Was | Now |
| --- | --- |
| Create's saw needed iron sheets, which needed the saw (PR 285) | 3 iron ingots |
| No dormant soulforge anywhere: no soulforge, librarian stuck at level 3 | one in each Nether fortress entrance, as BTW |
| No raw egg | a thrown egg that hatches nothing leaves one, as BTW |
| Dung only from the Nightmare Dung Creeper: no tanned leather | a fully fed wolf leaves dung, as BTW |
| BTW carrot, red mushroom, saplings, cocoa beans had no source | one-slot conversion from the vanilla item (BTW has these, except cocoa, which its pods drop) |
| Metallurgic Infuser and Fuelwood Heater needed a vanilla furnace, which BTW cannot craft | the loose brick oven also counts |
| The gold lightning rod melted into 12 steel nuggets (two BTW blocks mixed up) | gives gold only |
| No enchanting table, so no Infernal Enchanter | one on the floor of every desert temple, as BTW |
| No refined diamond, so no blood ingot or blood armour | stoked crucible: diamond ingot and 4 quartz, as Nightmare Mode (with its elemental rod recipe, the Wither's soul, and the rod of a Shadow Blaze killed in an eclipse) |
| With Create, the rifle, rocket launcher and alchemy powder had no recipe (PR 295 added BTW mill stone recipes, which Create switches off) | the Create millstone makes them |

## Open, owner decides

1. **Tinkers casts an Eye of Ender** from molten ender, which skips the librarian chain. Pick: remove that cast.

## Second pass: the 97 missing mod items (ran)

The 72 decorative ones (white stone, strata stone, wooden tables and walls) and 25 others.

| Result | Count |
| --- | --- |
| Were really missing, fixed now | 22 |
| Fixed by the first pass (blood bones) | 1 |
| Could be made already; the check did not know how (mortar, lava, dispenser, blood wood growth, baiting) | 51 |
| BTW 3.1.1 has no way either, a block state, a second id, or our own test block | 17 |
| Still missing | 6 |

Fixed:

| Was | Now |
| --- | --- |
| Wooden decorative recipes were shifted by one: the pedestal shape made a column, the table shape a pedestal, and no recipe made a wooden table or wall | each shape makes BTW's item (column, moulding, pedestal, table, bench, wall) |
| Sawing blood wood planks and parts gave **oak** parts, and three blood wood recipes used oak parts | blood wood parts |
| The mossy white cobble wall recipe made the plain wall | makes the mossy wall |
| No mossy strata or white cobblestone anywhere | a mob spawner slowly turns cobblestone near it mossy, as BTW |
| No Vessel of the Dragon, which a priest needs to level up | one with some experience, and a hand crank, in every jungle temple, as BTW |
| Nothing gave BTW's fresh pumpkin, so no pumpkin pie the BTW way | a vanilla pumpkin converts into one (stems still grow vanilla pumpkins) |
| Mortar did nothing to loose cobbled deepslate or loose deepslate bricks | it sets them |

Still missing:

- `deep_strata_cracked_stone_bricks`, `deep_strata_mossy_stone_bricks`, `mossy_deepslate_bricks`: BTW gets these from structures deep underground that use the deep layer's bricks. Our structures do not.
- `metal_fragment`: in BTW a vanilla anvil drops it instead of itself. Not changed (owner decides).
- `nm_honey_ball`: needs Nightmare's Underworld.
- `companion_slab`: only the BTW saw cuts it, and Create replaces that saw in the pack.

The strata sets do **not** wait for the open question about mined stone turning into rough stone: chipping strata ores already leaves rough stone, which gives the stone pieces.

## Known gaps

About 230 items (mod alone) and 830 (with the mods) are on the lists, and most are **not** proven bugs:

- Ice and Fire and Tinkers: many come from drops or block states made in code, which the check does not model yet.
- Blocks that only exist placed or with silk touch, and vanilla items the pack leaves out (inferred).
- Real gaps: the six above; steel ore blocks (silk touch only). Blood tools have no recipe by owner decision.
- Not ported: Nightmare's priest also sells an enchanting table; its crucible recipes that melt blood gear back into refined diamond; its diamond gear recipes from refined diamond.

## Limits

- It knows whether a route exists, not how long it takes. Counts, spawn rates and trade XP are not modelled. Villager levels are.
- The stage of a Nightmare event drop is taken as "after the Nether" (inferred).
- Nothing here was tried in a real client.
