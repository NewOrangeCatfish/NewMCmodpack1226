# Pickaxe ladder: ways to skip a step (loot, trades, upgrades, breaking ore)

Research only, 2027-01-02. The ladder is not approved. Nothing here goes into `dev`.
Tags: (ran) measured here with Create, Mekanism, Tinkers and Ice and Fire loaded, (read) read from a data or code file, (inferred) reasoning, (unknown) not checked.

Ladder steps: 1 flint, 2 copper, 3 bronze, 4 iron, 5 deep iron, 6 steel, 7 cobalt, 8 mithril, 9 manyullyn, 10 netherite, 11 adamantium, 12 soulforged steel.
"Skips" assumes the found pick's vanilla level keeps its place in the new ladder; how the new levels are numbered is not decided (inferred).

## Real shortcuts, worst first

| # | How a player does it | Skips | Smallest fix |
| --- | --- | --- | --- |
| 1 | **Loot war pick** (a Tinkers pickaxe). 4.8% of zombie villagers and vindicators hold one and drop it 8.5% of the time, so BTW villages (all zombie villagers) hand them out. Chests: pillager outpost 25%, woodland mansion 15%, mineshaft 6%. The head is a random material; about 1 in 5 is netherite level. (ran) | up to step 10, with luck, from the first village or mineshaft | Switch off the war pick in Tinkers' chest and mob-gear files (data override) |
| 2 | **Create drill** mines with no pick level at all. It took cobalt, ancient debris, obsidian and Nightmare steel ore (9 soulforged steel nuggets per block). Needs andesite alloy and an iron ingot, so step 4. (ran) Contraption drills use the same check (inferred) | step 4 to 11 | Put every locked ore in the `create:non_breakable` tag. Tested: the drill then leaves the ore alone (ran) |
| 3 | **Steel from Tinkers crystal geodes.** Steel clusters grow in two overworld geode types. A flint pick harvests them (ran); an oven turns 9 shards into a steel ingot (read). It becomes a full skip once the ladder lets coal melt steel. Today melting needs 950 and coal gives 800, so it waits for lava from the Nether. Metal sky slimes drop the same shards (read) | step 1 to 6 | Take the steel cluster out of the two geodes and the shard out of the sky slime drop |
| 4 | **Netherite from bastion chests**, reached by a bucket portal. Treasure room: netherite ingot 39%, ancient debris 36%, upgrade template 100% (read). The Tinkers netherite upgrade then makes any pick netherite level (read) | step 4 (today step 1) to 10 | The ladder doc's two items: strip bastion chests, and upgrades stop raising the level |
| 5 | **Vanilla iron pickaxe in chests**: village toolsmith 41%, weaponsmith 26%, stronghold corridor 12%, mineshaft 7%, end city 13%. Diamond pickaxe in bastion and end city chests. (read) | 3 steps or more | Strip pickaxes from chest loot (already in the doc) |
| 6 | **Iron ore with a flint pick** still gives 1 chunk (1 nugget) per block today. 18 blocks is an iron head; 7 nuggets is a bucket and so the Nether. (ran) | steps 2 and 3 | Iron ore needs the bronze pick and drops nothing below it |
| 7 | **Found iron.** Shipwreck and buried treasure chests: about 9 ingots. Zombies drop ingots, iron swords and shovels. Found iron blocks melt back too, and a stone pick collects them: a village blast furnace is 5 ingots, a cauldron 7, a chain just over 1, 3 iron bars or 30 rails make 1. (ran, read) | steps 2 and 3 | No iron in chest and mob loot (include Ice and Fire chests), and no melting of found iron blocks and gear |
| 8 | **Explosions.** Creeper, TNT (craftable before the Nether), mining charge: iron, gold and cobalt ore drop with no pick. Ancient debris survives. (ran) | cobalt: step 4 to 7. Every new ore unless guarded | Locked ores drop only to a good enough tool (`btcf:tool_can_harvest` on every loot branch). Tested on cobalt: nothing drops (ran) |
| 9 | **Blacksmith sells picks**: iron at level 2, diamond at level 4, steel at level 5. Needs a cured villager (soul urn, Nether). (read) | diamond-level pick without deep iron or steel | Remove the pickaxe offers |
| 10 | **Mekanism Atomic Disassembler** is the right tool for every ore (ran) and is reachable right after the Wither (ran, obtainability walk), not at the End as the pack doc says. The Wither can be done early through a bucket portal (inferred) | cobalt to adamantium | Add a late ladder metal to its recipe. This is a gate change. Digital Miner not tested |
| 11 | **Piglin barter** gives Tinkers tool parts of cobalt, steel, manyullyn and others. A pick head: 14 in 20,000 barters. Any such part: under 1 in 100. Metal parts melt back into metal. (ran) | rare jump to 6, 7 or 9 | Remove the Tinkers part from barter |
| 12 | **BTW Block Dispenser** (after the Wither) picks ore blocks up whole, and they can then be melted (ran: takes cobalt ore and ancient debris) | up to step 10 | Add locked ores to `btcf:block_dispenser_keeps` |

## Already broken today, without the ladder

Rows 1, 2 and 4 work in the current pack (today there is no ladder to skip, but they jump to netherite level or mine any ore). The drill on Nightmare steel ore gives soulforged steel, which that ore's own rule should prevent.

## Holds

- **Mekanism still opens only after the Wither.** The first machine (Metallurgic Infuser) is a Wither-stage item (ran). Some cables, tanks and steel casings can be built earlier from Tinkers steel; they run nothing.
- **Bucket portal**: on its own it skips nothing, but only once rows 3, 4, 7 and 2 are closed. Ruined portals also give obsidian and flint and steel.
- **Silk touch** does not get past the level check: a pick that cannot harvest the ore gets nothing (inferred).

## Harmless, leave them

- Fishing: iron chunk or nugget about 1 catch in 500 or rarer, steel nugget rare.
- Copper from drowned (step 2 only).
- Create washing and crushing iron or gold nuggets: needs iron first.
- Smeltery melting live zombies into iron: needs the Nether, long after iron.
- Lustrous modifier: extra nuggets of the ore you are already mining.
- Molten diamond or emerald sprayed to break blocks: no level beyond the fluid's own.
- Molten debris as a byproduct of diamond ore: foundry only, and the foundry is switched off.
- Stone pickaxes held by Nightmare zombies; the bonus chest's low-level pick; the wandering trader (no metals).

## Not tested

- The proposed fixes for rows 1, 3, 4, 5, 7, 9, 10, 11 and 12. Only the drill tag (row 2) and the tool check on cobalt (row 8) were tried.
- Nothing was played by hand or on a client.
- Recipes and heat, ore generation, stats and traits, and work per step belong to other threads.

## How it was checked

`src/main/java/.../gametest/LadderProbeGameTests.java` on branch `claude/project-thread-9prtzq` (not for `dev`):

```
BTCF_GAMETEST_FILTER=ladderProbe REAL_MODS=all tools/run_gametests.sh
```

The run ends with a "real mod did not run" message because the filter skips those tests; read the `LADDERPROBE` lines in `build/gametest.log`.
