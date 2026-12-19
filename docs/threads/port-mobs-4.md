# Thread: port BTW mobs, part 4

Branch `claude/mobs-part4`, base `dev`. Continues `port-mobs.md`, `-2` and `-3`. Source: BTW CE 3.1.1 (CC BY 4.0), read from `work/src` and the patch decompiler. New code, none copied. Souls and possession are skipped on purpose: the End Game thread (PR 50) owns them and will wire `SquidEvents.possess`.

## What was built

| Area | Where | Notes |
| --- | --- | --- |
| Secondary squid targets | `SquidEvents.findSecondaryTarget`, `SquidRules.validSecondaryTarget` | (read) `ClosestEntitySelectionCriteriaSquidSecondaryTarget`: animals and villagers within 16, at night or in the dark, and in water or with an unobstructed line from the squid to the middle of the body. Searched when no target is set, once per 32 ticks per squid (`(gameTime + id) & 31 == 0`). Players are still looked for first. |
| Wolf panic | `mob/ai/PanicOnHeadCrabGoal` | (read) `PanicOnHeadCrabBehavior`: while a squid rides the wolf it runs to random spots (radius 5, 4 vertical) at speed 1.0, goal priority 2. |
| Chopping block damage type | `data/btcf/damage_type/chopping_block.json`, `AnimalEvents.isChoppingBlock` | id `btcf:chopping_block` (what `PlayerDeathDrops.CHOPPING_BLOCK` expects), death message `death.attack.btcf_chopping_block`. A mob that dies to it rolls its head drop with the quick (divide by 4) rule, like a battleaxe kill. **Nothing deals this damage yet**: the saw block is still the `MachineBlock` placeholder. BTW's saw uses it (x3 damage, 12 base) when the block it faces is a chopping block. |
| Wolf howl | `mob/ai/WolfHowl`, `WolfHowlGoal` | (read) `WolfHowlBehavior` and `SittingWolfHowlBehavior` for all vanilla wolves. Night 13500 to 22500, grown wolves, 80 tick howl. Odds 1/240 on a full moon (wild) or after hearing a howl, 1/4800 for a wild wolf to start a group howl, which tells every loaded wolf within 320 blocks (flat) to expect it for 95 ticks. A sitting wolf only answers. The sound is the vanilla growl, because BTW CE ships no howl file. |
| Spider web | `mob/SpiderWebProjectile`, `mob/ai/SpiderWebGoal`, entity `btcf:spider_web` | (read) `SpiderWebEntity` and the spider patch. A spider has its web ready 24000 ticks after it spawns (cave spider at once). With a target 6 up to 10 blocks away that is not a spider and not in a web, it spits at 1 in 10 per check, then the timer restarts. The ball does no damage and places a cobweb at the target's feet (below first), or in front of the block it hits, or drops `btcf:tangled_web` where a web cannot go. The mechanical power source case is not ported. |
| Witch spawn rule | `mob/WitchSpawnRule` | (read) `WitchSpawnBehavior`: the pure location rule. Nothing calls it yet, because witches come from the world generation port. |
| Squid client | `client/SquidTentacleRender`, `client/ClientSquid`, packet `MobNetwork.Tentacle` | The server sends the tentacle's tick and tip when it starts and when it retracts. The client draws a 2 x 16 x 2 pixel arm (BTW's model), stretched to the length, thinned by `1 - 0.6 sin(progress)`, with the vanilla squid texture by name. A squid riding a mob is drawn upright over its head and the arm starts 2/3 of its height lower (BTW's head-crab offsets). |
| Rows | `docs/features/classes.tsv` | WolfHowlBehavior, SittingWolfHowlBehavior, SpiderWebEntity, WitchSpawnBehavior, SquidRenderer, SquidTentacleModel, SpiderWebRenderer, DireWolfModel set to `wip`. None is `done` because each has a visual or a feel that needs a playtest. |

## Not done (honest list)

1. **Nothing triggers the chopping block damage.** It needs the saw block behaviour.
2. **Squid pose and arm are unseen** (no client was run): the exact height of a squid riding a wolf, whether the arm lines up with the real tip, how the vanilla squid body angles look when forced upright.
3. **Spider web**: the mechanical-power-source branch, a dedicated web renderer (it draws as a thrown item: tangled web, or a cobweb item if that is not registered), and any use of the cobweb's BTW changes (the `web` block is vanilla cobweb here).
4. **Other mob rows** left `todo`: `CowUdderModel`, `ModernBatModel`, `SpiderRenderer`, `CaveSpiderRenderer`, `WolfRenderer` (BTW changes to textures and models, no gameplay), `CreeperOysterBlock`/`Item`, `SpiderEyeBlock`, `SkeletonArrowAttackBehavior` (owned by tools/weapons), `CorpseEye*`, and the hard-core spawn classes (other threads).
5. Souls and possession: skipped as agreed.

## Test evidence (ran)

See the PR description and STATE.md.
