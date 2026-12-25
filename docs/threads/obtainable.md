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
- The mod alone: every milestone is reachable from the bare land too (enchanted books now count, from the desert temple's table).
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

Nothing from the first two passes. The Tinkers Eye of Ender cast was removed (owner). Anvil scrap and natural stone dropping rough stone are another thread's work (owner said yes to both).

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

The strata sets do **not** wait for the open question about mined stone turning into rough stone: chipping strata ores already leaves rough stone, which gives the stone pieces.

## Third pass (ran)

| Was | Now |
| --- | --- |
| No brewing stand except in villages and igloo basements; without it the librarian never sells an Eye of Ender | one in every witch hut, as BTW (huts already generated do not change) |
| No cracked or mossy deep strata, deepslate or white stone bricks (the second pass wrongly said BTW has no way for the white ones) | stone bricks with nothing solid below turn mossy under water and cracked under lava, as BTW |
| BTW's saw cuts a companion cube into slabs, and Create replaces that saw | a Create saw recipe in the pack |
| Tinkers cast an Eye of Ender from molten ender | removed (owner); no recipe makes one, and a test holds that. Nightmare's eclipsed endermen still drop them, after the Dragon |

Faults in the check itself, which hid sources that exist:

- No drop that needs a player's kill was ever sampled (phantom membrane, trident, rabbit foot, Ice and Fire trophies).
- Casting recipes that name their result by tag were dropped, so most Tinkers alloys looked unobtainable.
- Slime island plants, entity tags and enchanted books were not modelled.
- Eclipse drops were counted from the Nether on. The eclipse starts after the Dragon.

## Iron pickaxe before the Nether (owner, ran)

| Was | Now |
| --- | --- |
| Seared bricks only cooked in the stoked crucible (needs the Nether) | the brick oven cooks grout too; 4 grout press into a Grout Block that cooks into a block of Seared Bricks (same count, same oven time as four singles) |
| The melter took a seared gauge, which needs glass, which BTW only makes in the stoked crucible | a block of Seared Bricks takes the gauge's place (one line in `tools/techtree_v2.py`) |

`EarlyMelterGameTests` cooks both kinds in a brick oven, then runs a coal-fired melter and pours an iron pickaxe head into a sand cast. The smeltery still needs glass, so it stays behind the Nether.

## Mekanism Generators (owner, 2026-12-25, ran)

Added to the pack (installer and dev runtime, pinned Modrinth version Th4Czz4N, 10.4.16.80).

- Switched off (recipes disabled in `tools/techtree_v2.py`): heat, solar, advanced solar, wind, bio and gas-burning generators, and the MekaSuit geothermal and solar recharging modules.
- Stays: fission reactor, industrial turbine, fusion reactor and their parts.
- Now obtainable: MekaSuit (needs the netherite template from a bastion chest), Meka-Tool, QIO, antimatter. All need dragon breath (the existing gate on Ultimate circuits).
- Bioethanol bucket has no recipe in the add-on itself.
- Tested: 1259 GameTests with all four mods and with the mod alone, `check_obtainable`, the six `--check` tools. The client start check ran with the mod alone. No reactor was built in a world.

## Known gaps

About 220 items (mod alone) and 680 (with the mods) per mode are on the lists, and most are **not** proven bugs. Looked at for things a player needs:

- Vanilla: what is left is removed by BTW or the tech tree on purpose (vanilla tools including netherite, hoppers, TNT and hopper minecarts, dropper), needs silk touch or a sniffer, or is made by code the check does not model (scute, map, firework star, written book, dyed shulker boxes).
- Mekanism: polonium, plutonium, antimatter and the whole QIO storage need Mekanism Generators, which the pack does not have. Adding it is the owner's call.
- Create: what is left is made in the world (encased shafts and cogwheels, weathered copper, toolbox colours), creative only, or replaced (hand crank, wheat flour and dough by BTW's).
- Tinkers: ancient tools (loot made in code), some slime grass blocks and seeds, compatibility metals for mods the pack lacks, and the foundry, which the pack keeps off.
- Real gaps left: steel ore blocks (silk touch only), Nightmare's honey ball (Underworld not finished). Blood tools have no recipe by owner decision.
- Not ported: Nightmare's priest also sells an enchanting table; its crucible recipes that melt blood gear back into refined diamond; its diamond gear recipes from refined diamond.

## Limits

- It knows whether a route exists, not how long it takes. Counts, spawn rates and trade XP are not modelled. Villager levels are.
- The stage of a blood moon drop is taken as "after the Nether" (inferred).
- Nothing here was tried in a real client.
