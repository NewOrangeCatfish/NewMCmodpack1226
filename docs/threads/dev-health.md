# dev-health thread (keep dev green, wire features)

Branch `claude/project-thread-6g1ps5`, every change merged into `dev` by its own PR (24, 26, 29, 30). `main` untouched.

## What was done (all ran on JDK 17)
- Baseline: `dev` at `b5cf68c` built, 57 JUnit, 39 GameTests passed.
- PR 24: `VanillaEventHooks` (item_eaten, ender_dragon_killed, cure_villager, summon_wither, entity_interacted), regenerated advancements once btcf items existed, lang writer made stable.
- PR 26: `WiringGameTests` (names, blockstates, item models; first run caught two missing spawn egg models), `tools/check_wiring.py`.
- PR 29: `villager_trade` fired from `BtcfVillager.rewardTradeXp`; generator stopped emptying `bark_boxes.json`.
- PR 30: `stoke_fire` from the bellows, `run_gametests.sh` clean world.

## Findings
- GameTests are not hermetic: `run/world` from an earlier run changes weather and time. Fixed in the script.
- Two generators wrote the same tag files (`gen_advancements.py` and `extract_tags.py`). Fixed: advancements generator skips tags it has no members for.
- The shared `en_us.json` is edited by many threads (indent 1, hand-merged). `gen_advancements.py` now updates only its own keys in place.

## Still open (events needing a hook, owner = the feature thread)
anger_pigmen_with_plants, bait_fishing_rod, beacon, block_converted, boat_with_sail, chicken_explodes, cow_mutant_birth, entity_eaten_by_block_dispenser, fertilize_nether_plant, infernal_enchant, listen_to_music, locate_fortress_bounds_with_pile, locate_fortress_with_pile, piston_pack, piston_shovel, poke_companion, possession, power_cake, redneck_fishing, sheep_dive_bomb, squid_transforms_into_ghast, steel_beacon_respawn, tool_placed, toss_the_milk, use_locator_pile. Most need features that are not ported yet.
