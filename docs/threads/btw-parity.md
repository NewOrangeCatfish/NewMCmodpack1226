# btw-parity: done rows checked against BTW CE 3.1.1 again

Branch `claude/project-thread-j1tqvc`, merged into dev (hemp fix first, on its own).

## Fixed

| Area | Was wrong | Now |
|---|---|---|
| Hemp seeds | No way to get them at all (progression blocker) | Hoe on grass: 1 in 10 (ran) |
| Tilling | One click to farmland | Grass/dirt/mycelium to loose dirt, then loose dirt to farmland; iron+ hoe leaves it wet next to water (ran) |
| Hunger | Walking, swimming, hitting, being hurt and food poisoning cost nothing; old spending loops | BTW costs (ran) |
| Early rules | Mode rules were defined but never applied: slow hand digging, building mid-jump, animals startling, loose dirt, grass seeds, death drops | Applied; `btw-mining` server config switches the digging off (ran) |
| Sugar cane | Roots block did nothing | Cane needs roots, natural only in swamps and jungles; pumpkins only in plains (ran) |
| Farmland | Missed snow, sky light and nothing-below rules | BTW rules (ran, except snow) |
| Mob drops | Sheep wool blocks, skeleton arrows, witch, spider, pigman, zombie iron odds | BTW drops (ran) |
| Chisels | Sharp stone dug a log in 20 s and stone like a hand (chisel tag had no vanilla blocks) | Fast on logs, stone, deepslate, cobweb; still no drops it should not give (ran) |
| Tinkers pickaxe | Below the block's tier it was treated as a bare hand | Counts as a pickaxe; flint kama tills (ran with Tinkers) |
| Detector rails | Wooden and steel ones were full cubes, no cart could run on them | Real rails: wood any cart, vanilla rail only a loaded cart, steel only a player's (ran) |
| Hand crank | Hunger cost ignored the mode multiplier | Applied (compiled only) |

Tall grass no longer gives wheat seeds (BTW).

## Checked and matching (read)
Recipe re-extraction is identical to `data/recipes`. Sampled numbers match: mill stone, turntable, saw, gear box, hopper, dynamite, beacon base and effects.

## Hunger against the owner's wiki table (read)
Walk, sprint, jump, block break, hit, hurt, fire plough, bow drill and flint and steel match. Two differ, and the BTW CE 3.1.1 source is kept: the hand crank costs 1.0 (table 0.5), and only the upward swim push is scaled by the mode, not distance swum.

## Open
1. Natural stone to BTW rough stone is only done for ores. Big yield change, owner decides.
2. Temples in BTW use hampers; btcf keeps vanilla chests.
3. Mode settings read by nothing: large animal kick strength, skeleton fire, creeper breach, endermen moving players, zombie villagers breaking blocks, follow distances, burning entities lighting fires, campfire trampling, ghast fire angering pigmen, wither skeletons underground, village second crop.
4. Bone meal thrown on farmland does not fertilize.

## Abandoned structures (2026-12-25)
BTW 3.0.0 removed them from Standard and brought them back in Hostile only (its changelog), so only Hostile has them here. Radii around the world spawn are BTW's times 0.6666 (4 times more on large biomes, config `increase-large-biome-HCS`): abandoned village 1500 blocks, partly abandoned 2000, looted temple 1333, carved pumpkins 1667. Only newly generated chunks.
- Partly abandoned village: no glass or chests, wheat instead of other crops, zombie villagers, no golem.
- Abandoned village: also no doors, torches or lanterns, no crops or farm water, loose dirt fields; one villager in twenty stays, as a zombie.
- Looted desert temple: TNT, plate and table gone, floor broken open with a ladder down, 1 to 3 picks of bones, rotten flesh, skull or enchanted book per chest.
- Looted jungle temple: no vessel or hand crank, hidden wall open, 1 to 3 picks of bowls, books or enchanted book per chest.
- Pumpkin patches inside the radius generate carved.

How it differs from BTW: 1.20 villages are templates, so every chest is removed (BTW had only the smithy's), and BTW's per-profession rules are not copied (1.20 villagers have no job at generation). The 1.20 desert temple's sand room with suspicious sand stays. Tests: `AbandonmentGameTests` (villages, temples, pumpkins placed for real), 1185/1185 with and without the four mods, client reaches the title screen (ran). Nobody has seen it in a game.

## Villages of zombie villagers (2026-12-25, owner's choice)
All modes, newly generated chunks. Every village inhabitant is a zombie villager, and no village has an iron golem. A soul urn is the only cure. Each gets one of the five BTW professions at generation (drawn, because 1.20's houses do not say), keeps it through the cure, stays within 16 blocks of home and does not burn in the sun (BTW puts them indoors; many 1.20 village spots are outdoors). A mixin draws the matching vanilla clothes (seen in the dev client: `checks_zombie_villagers.png` in the project files). The guide book says how to cure one.

The route to the End was walked by `check_obtainable`, in both modes, alone and with the four mods: zombie villager, soul urn (Nether first: soul sand, netherrack, rotation), librarian, Eye of Ender. One change with the four mods: an iron-tier pickaxe now waits for the Nether. Tinkers iron already did (seared bricks need stoked fire); the early one was bought from a village blacksmith.

Not built: BTW's zombies turn a killed villager into a zombie villager every time (1.20: half the time on Normal, always on Hard). Cured villagers can raise an iron golem, which attacks the zombie villagers still around. The igloo basement still has a live villager. Not played by hand.

## Village fields and temple loot (2026-12-25)
All modes, newly generated chunks. In every village about one plot in four is planted (growth stage 5, 6, 7 or 0, as BTW's code gives), the rest is loose dirt. Desert and jungle temple chests use BTW's lists (worn gold gear, emeralds, bones, books, lightning rod; no diamonds, iron, saddle or golden apples), plus 1.20's armour trim roll. The desert temple's suspicious sand no longer holds diamonds. The enchanting table stays. BTW's second-crop chance per village is still not read. `check_obtainable` sampled mob drops with neighbouring seeds, so it never saw the 1 in 8 spider eye; fixed, four known gaps gone.

## Untested
Apart from the zombie villagers' clothes, nothing was seen in a real client. Speed-ups of 2026-12-20 are untouched (read). No test for farmland snow reversion or the hand crank multiplier.

## Test results
After the rail fix 5 tests failed with `REAL_MODS=all`; all are fixed:
- Real bug: with Create installed the hopper screen closed as soon as it opened (`MachineBlockEntity.stillValid`). No class-cast crash can happen in game: all mod code goes through `BlockEntityHost.unwrap`; only tests cast directly.
- Test only: hopper and pulley tests cast to the btcf entity and powered it the non-Create way.
- Wolf and bandage: a failed test left a player online far away, so the new dire wolf despawned (reproduced) and the bottle waited for that player.

1003/1003 GameTests, also with `REAL_MODS=all`, build and the four `--check` tools pass (ran). Two tests were fixed at the cause: great harvest put farmland over air; bedroll sleep could see a monster from a neighbouring test.
