# Thread: port BTW mobs, part 3

Branch `claude/mobs-part3`, base `dev`. Continues `port-mobs.md` and `port-mobs-2.md`. Source: BTW CE 3.1.1 (CC BY 4.0), decompiled with `tools/decompile_btw.sh`; vanilla patch classes read with `tools/extract_mobs_patch_decompile.py`. New code, none copied. Art and sounds are credited in `CREDITS.md`.

## What was built

| Area | Where | Notes |
| --- | --- | --- |
| Squid tentacle attack | `mob/squid/SquidEvents`, `SquidRules` | Vanilla squid with BTW behaviour. In the dark (night, or light 0 to 1) it picks a player within 16: deep (dark and in water), wet (night and in water) or dry (night, visible, parameter `ShouldSquidsAttackDryPlayers`, default on). Tentacle: range 6, 100 tick cooldown, 20 ticks, tip at sin(tick/20 x pi) of the way, a hit on the way out sends it back, the target is flung (pulled toward the squid, up 0.75, speed capped), dismounted, a blocking player drops the held item, animals get a zero damage hit. Bubbles and sounds come from the server. |
| Squid hunting | `mob/squid/SquidHuntGoal` | swims at the target at 0.4 per tick, stays under the surface (0.5 depth rule) unless possessed. |
| Head crab | `SquidEvents` | a squid out of water and not rising jumps on a wolf or zombie within 0.5 blocks (grown, not carrying anything), bites for 1 every 40 ticks (zombies are immune), uses the carrier's target for its own tentacle attack. |
| Possession | `SquidEvents.possess` | flag in the entity's persistent data, persistent, air refilled, leaps (up 1.0, cooldown 200, 10 ticks of propulsion in water), 25 percent roll per leap to turn into a ghast while falling in the air with room. Cap 50 possessed squids per level. A possessed carrier that dies passes the soul on. **The source of possession (BTW's soul and wolf possession system) is not ported**, so nothing possesses a squid by itself yet; `SquidEvents.possess` is the hook. Death thread hook `PlayerDeathDrops.headCrabbedSquid` is set to "a squid rides the player". |
| Zombie secondary targets | `mob/ai/ZombieSecondaryTargetGoal` | cows, sheep, pigs, horses, villagers, and squids that are out of water. Read from `isValidZombieSecondaryTarget`. |
| Wild wolf targeting | `mob/ai/WildWolfRules`, `WildWolfTargetGoal` | hungry wild wolves hunt chickens, sheep, pigs; starving ones also cows; hostile ones (starving, angry, or a full moon night after day 1) hunt players and villagers. Vanilla's prey goals are removed. No line of sight needed. |
| Villager breeding | `villager/VillagerBreedGoal`, `BtcfVillager` | a diamond (or `btcf:diamond_ingot`) puts an adult in love; two in love within 8 blocks walk together, hop every 15 to 19 ticks and after 100 ticks a baby is born. Baby profession: a parent's, one time in three another of the same caste (farmer; blacksmith, butcher; librarian, priest). Parents wait 6000 ticks. Saved as `BtcfInLove`. |
| Hunger skins | `client/HungerSkins`, `mob/MobNetwork`, `client/ClientHunger` | 30 BTW textures. The server tells trackers the level on change and on start tracking. |
| Sounds | `mob/MobSounds` | 31 BTW files for squid, witch and priest level-up in resource namespace `btcf_mobs`; the vanilla squid and witch events are replaced on play. |

## Fixes found on the way

- **Goal tick rate.** Vanilla ticks goals that do not ask otherwise every second tick. My part 2 goals counted ticks (barricade 240, howl 80) so they took twice as long in a real game, and the skeleton mount test failed about half the runs because it used `tickCount % 10` on a goal that only ticks on odd or even ticks. Fixed: `requiresUpdateEveryTick` on the counting goals and `reducedTickDelay` on check intervals. The skeleton test passed 4 runs of 4 afterwards, and the full suite 3 of 3.
- **Parameters.** `ShouldSkeletonsSeekSpiderMounts` (default off) gates skeleton mounting and `CanZombiesBreakBlocks` (default off) gates the target-based barricade breaking (BTW's "hostile" variant). Both are in `MobRules`; the tests turn them on.

## Not done (honest list)

1. **No wolf howl sound.** BTW CE ships no wolf sound files at all (its `assets/btw/sound/entity` holds squid, villager priest, witch and enderman only), so the dire wolf still plays the vanilla growl low. Enderman `change_dimension` and priest `infuse` files are not used.
2. **Possession source** (souls, wolf possession attempts, `wolf_possessed_eyes.png`) is not ported. Squid possession works once something calls `SquidEvents.possess`.
3. **Squid client side**: no tentacle arm model, no head-crab pose or squid-on-head offset, vanilla squid model. Server effects only. The attack is visible as bubbles, sound and the target flying.
4. Secondary squid targets (BTW `secondarySquidTarget` criteria) were not read; squids only hunt players.
5. Famished sheep wool layer, breeding harness textures, cat texture: not used.
6. Wolf head-crab panic goal (`PanicOnHeadCrabBehavior`) not ported; the carrier keeps its normal AI.
7. Everything visual or audible needs a playtest: hunger skins, sounds, squid feel, wolf and zombie targeting feel.

## Test evidence (ran)

See the PR description and STATE.md.
