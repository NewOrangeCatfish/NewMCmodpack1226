# Server tick performance audit

Thread "Check server tick performance". Branch `claude/project-thread-e3bh69`, base `dev` at `0ae8e990`. Tags: (ran) measured, (read) read from code, (inferred) reasoning.

## Result in one paragraph

The per-tick code of btcf is cheap. No handler costs more than about 1 microsecond per entity per tick, and an ordinary player tick costs about 3 microseconds (ran). The one real problem found was not speed but a **server crash**: a random tick on any loose cobblestone, stone brick or white stone stair threw an exception (ran), and an exception in a random tick stops a real server. It is fixed and guarded by a test. Two cheap wins were taken (inventory scan twice as fast, no entity query for fed animals).

## Bug fixed: loose stairs crashed on a random tick

`StairBlock` forwards `tick` and `randomTick` to its base block and passes its own state. `LavaReceiverBlock` (loose cobblestone, stone brick, white cobble, white stone brick) read `lava_cracks` from that state, which a stair does not have, so `getValue` threw `IllegalArgumentException`. Four stairs blocks had random ticks on (`loose_cobblestone_stairs`, `loose_stone_brick_stairs`, `loose_white_cobble_stairs`, `loose_white_stone_brick_stairs`) (ran). Fix: `LavaReceiverBlock.tick` and `randomTick` return when the state has no `lava_cracks`. Test: `PerfGameTests.noBtcfBlockThrowsOnTick` ticks and random-ticks the default state of all 500 btcf blocks, and `randomTickCostPerBlock` does the same for all 104 randomly ticking ones; both fail on any exception.

## Numbers (ran, 2 cores, cloud container; JIT warmed, nanoseconds per call)

| What | Cost | Note |
| --- | --- | --- |
| `LivingTickEvent`, all handlers together | 80 to 970 ns | cow 870, squid 970, zombie 80 |
| `PlayerTickEvent`, ordinary tick | about 3,000 ns | `PlayerRules.tick` 480, `BeaconEvents.playerTick` 740 |
| Inventory scan for achievements (every 20th tick), 36 stacks | 200,000 before, 90,000 after | about 100 open `item_obtained` criteria |
| `SpecialItemEntities.afterTick` | 152 before, 19 to 45 after | every item entity, every tick |
| Idle block entity ticks | 30 to 1,400 ns | loom 1,400, cauldron 1,230, oven 480 |
| Random tick of btcf blocks | 0.5 to 14 microseconds | the 30 to 36 microsecond rows are first-call JIT noise (400 calls) |

Scale: 1,000 animals cost about 0.9 ms per tick in handlers; 20 players about 0.06 ms plus 0.09 ms per second each for the scan. Not a problem at that size.

## Changes

- `lava/LavaReceiverBlock.java`: guard (crash fix).
- `advancement/BtcfTriggers.java`: `item_obtained` works out the item id string and the tag answers once per stack instead of once per open criterion (inventory scan 200 to 90 microseconds).
- `mob/AnimalEvents.java`: `eatLooseFood` (every 15 ticks per animal) skips its entity query when the animal is not hungry enough to want any food (`mayEatLooseFood`, the hunger half of `looseFoodWanted`).
- `item/SpecialItemEntities.java`: the sapling item is looked up once, not by name on every grounded item entity tick.
- `tool/VanillaBlockRules.java`: the rule map is read without a lock (hardness, drop and explosion checks call it constantly, from any thread).
- `gametest/PerfGameTests.java`: the benchmark and the all-blocks tick test. Numbers print as `[btcf-perf]` lines in `build/gametest.log`; the budgets are generous (20 microseconds per living entity, 100 microseconds per player tick, 2 ms per scan, 50 microseconds per idle block entity) and only catch an order of magnitude regression.

## Looked at and left alone (read)

- Screw pump `WaterSource.hasValidSource`: breadth first with a visited set and a 20,000 cell cap; flowing water spreads at most 7 blocks from a source, so real searches are small. Pumping re-checks with reach 4 every tick rate, the 512 reach only on random ticks.
- Power: `PowerWalk` walks are capped at 64; mills do their full check every 20 ticks, staggered by entity id; axle recompute is bounded by the 4 axle rule.
- Mob goals (`GrazeGoal`, `MoveToGrazeGoal`, `SkeletonMountGoal`, wolf and squid goals) all have cooldowns. Squid `checkForHeadCrab` runs one small entity query per BTW squid per tick; fine below a few hundred squids, throttle it if a playtest shows squid farms.
- `DetectorLogicBlock` scans one block of entities every 4 ticks per logic block of a beam; a 128 block beam is 32 queries per tick while lit. Fine.
- Saved data: `setDirty` is only called on change.
- `getPersistentData()` on item entities and animals allocates an empty tag per entity once; minor memory only.
- Not measured: chunk generation features, packets, client rendering, a real server with players (unknown).

## Test interference found and fixed

The first version of the all-blocks and random-tick sweeps let saplings grow into trees and plants spread outside their test template. After merging `dev`, two unrelated tests (`noMeatRightAfterHardcoreSpawn`, `wolfThatEatsRottenFleshBecomesADireWolf`) then failed together in 3 of 5 full runs (ran), and passed on clean `dev` (677 of 677) and with the sweeps switched off (681 of 681). The sweeps now clear the space around their test spot (`wipeAround`); after that 2 of 3 full runs were green and the third failed only on the lens flake below (ran). Cause of the two failures is inferred, not proven.

## Flaky test seen

`lensBeamLightsDetectorAtADistance` (MachineGameTests, batch `btcf_machine_lens_distance`) failed in 4 of about 14 full runs on this branch and passed in the others (clean `dev`: 0 of 2); it reads timing (beam 20 blocks, 30/100/160 tick checks). Not touched, the machines thread owns it.
