# dev-health thread (keep dev green, wire features)

Branch `claude/project-thread-6g1ps5`, every change merged into `dev` by its own PR (24, 26, 29, 30). `main` untouched.

## What was done (all ran on JDK 17)
- Baseline: `dev` at `daba550` built, 57 JUnit, 39 GameTests passed.
- PR 24: `VanillaEventHooks` (item_eaten, ender_dragon_killed, cure_villager, summon_wither, entity_interacted), regenerated advancements once btcf items existed, lang writer made stable.
- PR 26: `WiringGameTests` (names, blockstates, item models; first run caught two missing spawn egg models), `tools/check_wiring.py`.
- PR 29: `villager_trade` fired from `BtcfVillager.rewardTradeXp`; generator stopped emptying `bark_boxes.json`.
- PR 30: `stoke_fire` from the bellows, `run_gametests.sh` clean world.

## Findings
- GameTests are not hermetic: `run/world` from an earlier run changes weather and time. Fixed in the script.
- Two generators wrote the same tag files (`gen_advancements.py` and `extract_tags.py`). Fixed: advancements generator skips tags it has no members for.
- The shared `en_us.json` is edited by many threads (indent 1, hand-merged). `gen_advancements.py` now updates only its own keys in place.

## Later cycles (2026-12-19)
- PR 67: hungry-wolf GameTest keeps only the pig goal (animals of neighbouring arenas were targeted), farm day-time tests in own batches.
- PR 101: `squid_transforms_into_ghast`, `block_converted` (work stump); generator scans main code for fired events.
- Last check at `61d8aca0`: build ok, 506 GameTests pass. 34 of 37 events fire.

## Still open
`entity_eaten_by_block_dispenser`, `poke_companion`, `toss_the_milk`: features not ported (possession, companion cube, milk throwing). Known flake: `blockDispenserCollectsItemsAndBlocksWhenPowerDrops` (fixed delays).
