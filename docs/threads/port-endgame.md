# Thread: port BTW beacons and End Game (M5)

Branch `claude/project-thread-i8toym`, base `dev`. Sources: BTW CE 3.1.1 (CC BY 4.0) decompiled with `tools/decompile_btw.sh` and the server patch stubs. New code, no BTW code copied. Tags: (ran) measured, (read) read from source, (inferred) reasoning, (unknown) not checked.

## Result

Beacons, the respawn beacon, the arcane vessel (Vessel of the Dragon), the infernal enchanter, arcane scrolls and the soul urn builds run on Forge 1.20.1 and are tested headless. (ran, after merging `dev` at `e665e40`) `./gradlew test`: 193 JUnit tests passed (9 new, `EndgameRulesTest`). `tools/run_gametests.sh`: all End Game GameTests pass (28 new, batch `endgame`, `EndgameGameTests`); the only failure was `skeletonwalkstoaspiderandmountsit` (mobs thread), which also fails on clean `dev` at `f7c7526` (ran: 1 required test failed there too, 4 of 4 runs here). Nothing here was run in a client: beam, screen, models and sounds need a playtest.

## What was built

| Area | What | Where (`endgame/`) |
| --- | --- | --- |
| Beacon block | `btcf:beacon` (vanilla recipe replaced: glass, nether star, obsidian; vanilla `minecraft:beacon` recipe switched off). 13 kinds picked by the block under it, tags `btcf:beacon_base/<kind>`. Pyramid level 1 to 4, ranges 20/40/80/160, update every 80 ticks, sky rule (Nether: air or bedrock above) | `beacon/`, `logic/BeaconRules` |
| Effects | haste, fortune, looting, true sight, night vision, hellfire (ring of fire), nausea (skipped by creative and the full soulforged suit), ender antenna spawns, companion (global, no cooldown), jungle spider repel, magnetic pole, blight, dung drop, spawn anchor | `beacon/BeaconEffects`, `BeaconEvents`, `BeaconPotionEffect` |
| Magnetic points | every working non-decorative beacon is a magnetic point (iron and steel doubled), saved data `btcf_beacons` | `beacon/BeaconLocations` |
| Respawn beacon | right click binds (60 tick cooldown, level 4 plus wool knit gives wool boots), respawn range by level 160/2000/any in dimension/any dimension, spot search, fires `steel_beacon_respawn` and `beacon`. Sets `PlayerDeathDrops.boundBeacon` so mystery meat becomes rotten flesh | `beacon/RespawnBeacons` |
| Arcane vessel | 1000 xp cap, regular and dragon xp, spills 20 per orb dragon first, comparator `floor(total/1000*14)+(total>0)`, mechanical power use. Dragon orbs cannot be picked up by players | `vessel/` |
| Infernal enchanter | menu with scroll and item, costs by power (ladders 30 / 15,30 / 10,20,30 / 8,15,23,30 / 6,12,18,24,30), bookshelves in radius 8 must reach the cost, per item limits (`InfernalLimits`), fires `infernal_enchant` | `enchant/`, `logic/InfernalRules` |
| Arcane scrolls | `btcf:arcane_scroll`, enchantment in stack tag `BtcfEnchantment` (same as the mobs thread), one scroll per enchantment in the materials tab | `enchant/ArcaneScrollItem` |
| Soul urn | thrown, possesses the hit creature (+30 % speed, +50 % attack, soul hops on death), builds snow golem, iron golem and wither (overworld, bone and wither skulls) from tags `btcf:golem_heads` etc., loose soul otherwise. Dispenser behaviour | `soul/` |
| Soulforged suit | `SoulforgedArmor` (plate and special families) helper used by nausea and spectacles checks | `SoulforgedArmor` |
| Client | beacon beam renderer (vanilla renderer, tinted), plain screen for the enchanter | `client/` |

Also: `BtcfItems.overrideFactory` (same idea as `BtcfBlocks.overrideFactory`), `data/recipes_extra/<namespace>/<name>.json` for hand-written recipes (the recipe generator owns `data/*/recipes`, so `tools/generate_recipes.py` now merges this folder and `--check` stays green), a `endgame_arena` GameTest structure.

## Tests

- JUnit: ranges, pyramid levels, magnetic tables, respawn range rules, infernal ladders and limits (ran).
- GameTests: pyramid levels 1 to 4 per kind, broken pyramid, sky, range, haste/looting/fortune/night vision/true sight application, hellfire ring, steel bind and respawn (range 1500 ok, 2500 out), death with a bound beacon drops rotten flesh, vessel absorb/spill/comparator, enchanter costs and apply, scroll tag, urn possession, snow golem, iron golem, wither (ran).
- Test hook: the GameTest arena is far underground, so `BtcfBeaconBlockEntity.forceSky` pins the sky check.
- A golem test mistake worth knowing: vanilla spawns a golem the moment the head is placed on a finished body, so tests place the head first.

## Not done or not tested

- Client: beam colours, enchanter screen, vessel and enchanter models (the generated enchanter model is a full cube, its shape is half height) need a playtest. (unknown)
- Ender antenna spawns and blight spread: only the chance tables are unit tested. (unknown)
- Possession: speed, attack and the soul hop are tested; per species behaviours are not done. Nether growth from souls not done.
- Dragon xp: orbs near a dying dragon are marked and cannot be picked up; the hopper and soul conversion path is not done.
- True sight and ender spectacles only mark the effect; the spawn chunk particle view is client side and not done.
- Steel tools and armor stats come from the blocks and items thread; no extra End Game behaviour was added there.

## Follow-up (second PR): possession by species, blight, sight, hopper, tests

Read from the BTW patch with `tools/extract_mobs_patch_decompile.py` (PathAwareEntity, Wolf, Sheep, Chicken, Pig, Villager, Cow, Horse, NetherPortalBlock, InGameHud, the Enderman stare check). (read)

Result (ran, on `dev` merged at the time): `./gradlew build` 202 JUnit tests passed (2 new `SightRulesTest`); `tools/run_gametests.sh`: every End Game test passes (batch `endgame` 29, new batch `endgame2` 19). The one failing test, `hungrywildwolfhuntsapig` (mobs part 3), fails the same way on clean `dev` (checked in a separate worktree). `python3 -I tools/generate_recipes.py --check` and `tools/gen_advancements.py --check` are current.

| Area | What | Where |
| --- | --- | --- |
| Possession model | Rewritten after the BTW source. My first version possessed everything and gave speed and attack bonuses; BTW has neither. Only species in tag `btcf:possessable` (chicken, pig, cow, mooshroom, sheep, wolf, villager, horse, donkey, mule, skeleton horse, zombie horse) plus the squid. Level 1 on possession, level 2 after 2400 + rand(2400) ticks. Nether: 1 in 1000 per tick per unpossessed creature. A possessed creature that dies passes the soul within 16 blocks. Advancement `possession` goes to players within 33 blocks, `source` is `btcf:death`, `btcf:soul_urn`, `btcf:hopper_filtering`, `btcf:hopper_explosion`, `btcf:nether_exposure`, `btcf:nether_portal` or `minecraft:wolf` | `soul/Possession` |
| Species at level 2 | Chicken: 3 to 5 feathers, soul jumps, `chicken_explodes`. Pig: zombified piglin. Villager: witch. Sheep: rises (+0.08341 per tick, no fall damage) until sheared; wool bomb when 16 blocks above ground with a free wolf within 8: shears itself, drops 1 to 3 wool, `sheep_dive_bomb` when it dies of the fall. Wolf: 6 in 12000 per tick starts a 200 tick attempt that possesses a creature within 16 blocks. Cow and horse: 7 in 8 births are taken over: cow half stillborn calf and half mutant (not in the End), horse always mutant (not in the End). Mutant: 1 in 20 cave spider, 3 in 20 ten bats, 3 in 20 five silverfish, otherwise squid, `cow_mutant_birth` | `soul/PossessionBehaviours` |
| Squid | `Possession.initiate` calls `SquidEvents.possess` for squids (cap 50 stays there) and marks level 2. Both sides read the flag `btcf_possessed` | `soul/Possession` |
| Hopper seams | `Possession.attemptAroundBlock(level, pos, count, range, source)` for the hopper (soul sand filter: 1 soul in 8 each, range 16; overload: 4 souls) and the nether portal (1 in 10 per random tick, 1 soul, range 16). `ArcaneVesselBlockEntity.insertRegularXp(amount, powered)` for the hopper XP step (20 points, not while powered, regular xp only). The hopper block does not exist yet (machines thread), so nothing calls these. (read, tested through the API) | `soul/`, `vessel/` |
| Blight | New block `btcf:blight` with property `stage` 0 to 5 (levels 0 to 3 plus roots of level 2 and 3). Random tick: covered blight dies back to dirt or roots, uncovered roots grow back, kills leaves (vines from level 2), spreads (1 target at stage 0, 2 at stage 1, 4 from stage 2, roots below and above dirt), evolves beside water, lava or a nether portal. Spreads to grass and dirt always, farmland from level 1, mycelium from level 2, loose dirt. Not in the End. Hoe gives loose dirt, drops 8 dirt piles, saplings can grow. The spawn anchor roll (1 in 10000 per update) plants it on a random grass block in range. BTW CE textures (13) with credit | `blight/BlightBlock`, `beacon/BeaconEffects.blight` |
| Ender antenna | Rolls split so the dice can be scripted; `BeaconEffects.enderAntenna` and `spawnAntennaMob` are public. Real spawns need a full playtest | `beacon/BeaconEffects` |
| Spectacles | An enderman is not angered by the stare of a player with the spectacles (`EnderManAngerEvent`) | `SightEvents` |
| True sight (client) | Particles where monsters can spawn within 10 blocks for the spectacles or the potion, spawn chunk rings (potion only, overworld), screen blur overlay for the spectacles (BTW CE texture). The spawn test copies the vanilla monster rule (free space, solid floor, no block light, sky light 7 or less) and the chunk rings are vanilla's 19 x 19 and 11 x 11 chunks; BTW's own test and ring sizes are not read. (inferred) | `client/SightClient`, `logic/SightRules` |
| Other | `fully_possessed` fact on `entity_interacted`; `tools/gen_advancements.py` now expects `minecraft:squid` (the port uses the vanilla squid) and was regenerated (icons of 5 advancements now point at real items); rows in `docs/features/*.tsv` flipped: `done` for the beacon effect classes and the beacon chat strings, `needs-playtest` for the vessel, enchanter, urn, scroll, spectacles, blight | |

Not done: possession rendering (wolf head spin and possessed eyes, sheep and cow looks), possession sounds as BTW's own, the nether portal random tick hook (needs a mixin or a portal block replacement; the API is there), the hopper block itself, mutant cow and horse look. Needs a playtest: all client parts.

## Follow-up (third PR): possession rendering, nether portal hook, dynamite, steel axe, soul flux

Read from the BTW source: `WolfEntityModel` (head spin), `NetherPortalBlock` patch, `DynamiteItem`, `DynamiteEntity`, `AxeItemSteel`, `SoulFluxItem`. (read)

Result (ran): `./gradlew build` green (verifyMixinJar: 8 mixin classes, all SRG), JUnit incl. 3 new `ClientPossessionTest`; `tools/run_gametests.sh`: all 326 required tests pass. `tools/audit_features.py --check` is up to date.

| Area | What | Where |
| --- | --- | --- |
| Wolf head spin | The server sends one `HeadSpin` packet (SimpleChannel `btcf:endgame`) to trackers when the 200 tick possession attempt starts. The client counts 125 ticks at 0.008 turn per tick. `WolfModelMixin` (client mixin, tail of `setupAnim`) adds the turn to the head `zRot`. | `endgame/net/EndgameNetwork`, `client/ClientPossession`, `mixin/WolfModelMixin` |
| Possessed eyes | An `EyesLayer` on the wolf renderer, only while the spin runs, texture `possessed_eyes.png` from BTW CE (CC BY 4.0, in CREDITS.md and assets-register) | `client/EndgameClient` |
| Nether portal | `NetherPortalBlockMixin` at the head of `randomTick`: in the overworld 1 in 10 ticks calls `Possession.attemptAroundBlock(level, pos, 1, 16, nether_portal)`. GameTest scripts the dice. | `mixin/NetherPortalBlockMixin` |
| Dynamite | New entity `btcf:dynamite` (own physics: gravity 0.04, drag 0.98, bounce, 100 tick fuse, power 1.5 explosion that breaks blocks, lava or fire lights it, an unlit stick at rest becomes an item, a blast in a pool throws up fish 1 in 25). The item throws at speed 0.75, lights itself if the thrower carries a flint and steel (1 damage). Dispenser: unlit, speed 1.1, random 6. Client uses `ThrownItemRenderer`. | `endgame/explosive/` |
| Steel axe | `UseAnim.BLOCK`, 72000 use time, sneak skips (BTW `AxeItemSteel`). Only the pose: the blocking damage reduction is not ported. | `endgame/SteelAxeItem` |
| Soul flux | Glows like an enchanted item | `EndgameRegistry` |
| Infused skull | New block and item `btcf:infused_skull` (BTW skull type 5, 8 by 8 by 8, facing, glows as an item, BTW CE entity texture for the block model). Shapeless recipe soul urn + soul flux + wither skeleton skull (`data/recipes_extra/btcf/infused_skull.json`). It is now the head of the wither build: plain wither skulls no longer count (BTW checks skull type 5). Wall variant and the skull entity look are not done. | `endgame/InfusedSkullBlock`, `soul/SoulStructures` |

Still open in GAPS (endgame): `BarkItem`, `NetherBrickItem`, `NetherSludgeItem` (generic items, the mortar behaviour belongs to the blocks thread), `SoulSandPileItem` (needs the spawn location list and a flying soul sand entity), `UnfiredNetherBrickItem` (places as an unfired pottery subtype; crafting sound only), the vanilla block classes (end stone, ender chest, netherrack, nether brick, sugar cane) and the 4 placeholder machine blocks (soulforge and friends, cooking thread). Needs a playtest: wolf spin and eyes, dynamite look and flight, steel axe pose.

## Follow-up (fourth PR): wall skull, ender chests, soul sand pile, small rows

Result (ran): `tools/run_gametests.sh` All 380 required tests passed; `./gradlew build` run before the final merge; `tools/audit_features.py --check` current. GitHub CI is red on every branch because the account's payments failed (the runner never starts, annotation "recent account payments have failed"), so only local runs count.

| Area | What | Where |
| --- | --- | --- |
| Infused wall skull | `btcf:infused_wall_skull`, placed on a wall by the same item (`StandingAndWallBlockItem`), drops the item, counts as a wither head | `endgame/InfusedWallSkullBlock` |
| Ender chests | BTW antenna rule: an ender block under the chest and a beacon above it (L above, within L sideways, with at least L levels). Level 0 = this chest's own 27 slots, 1 = per dimension "low power", 2 = per dimension, 3 = whole world, 4 = the player's own vanilla ender chest. Stored in overworld saved data `btcf_ender_chests`; a solid block above blocks opening; breaking drops the chest's own contents (explosions do not yet). Sound `enderman.stare` at 0.25 x level. | `endgame/enderchest/` |
| Soul sand pile | The locator thread already ported the item and the flying trail (`locator/SoulSandPileItem`), so my own copy was dropped. I added what it lacked: the overworld target. `SpawnLocations` (saved list of hardcore spawn points, filled by `HardcoreSpawn.record`) and a branch in the locator item that points at the nearest one; its overworld test now checks that. | `endgame/pile/SpawnLocations`, `locator/SoulSandPileItem` |
| Netherrack | Hardness 0.6 (BTW) via `tools/gen_vanilla_block_rules.py` | `btcf_data/vanilla_blocks.json` |
| Nether star | Crafting with a nether star plays the BTW cave sound | `endgame/NetherStarCrafting` |
| Steel tools | Already done by the tools thread (`SteelTools`, `ToolBlocking` with the (1 + d) x 0.5 reduction); my duplicate `SteelAxeItem` was removed | |

A GameTest lesson: batch `endgame2` runs before batch `m1`, and a Wither joining the world sets `WorldProgressData.witherSummoned` for good, which widens the hardcore spawn ring and fails two M1 tests. Tests that summon a wither belong in batch `endgame` (runs after `m1`).

Still open in GAPS (endgame): `EndStoneBlock` (movement modifier, kiln overlay), `NetherBrickBlock` (drops loose nether bricks, mortar), `SugarCaneBlockBase` (no growth in the End, slows walkers), `BloodWoodLogBlockItem`, `DormantSoulforgeBlockItem`, `NetherrackBlockItem`, `FlintAndSteelItem` (1 in 4 start chance), `BarkItem`, `NetherBrickItem`, `NetherSludgeItem`, `UnfiredNetherBrickItem`. Needs a playtest: ender chest screens and sounds, pile flight, wall skull look.

## Follow-up (fifth PR): the small Nether and End rows

Result (ran): `tools/run_gametests.sh` All 426 required tests passed, `audit_features.py --check` current, GAPS has no `missing` End Game rows left.

| BTW class | What | Where |
| --- | --- | --- |
| FlintAndSteelItem | One use in four starts anything; every use costs 0.01 exhaustion (times the difficulty cost multiplier) and 1 durability. The other three uses play the sound, damage the tool and are cancelled. The cooking thread's campfire lighting goes through the same right click, so it follows the rule. GameTest runs 400 uses (about 75 percent blocked).  | `endgame/NetherMisc` |
| NetherrackBlockItem | Netherrack placed by an entity outside an ultra warm dimension becomes `btcf:falling_netherrack`. | `endgame/NetherMisc` |
| SugarCaneBlockBase | No growth in the End (`CropGrowEvent.Pre`), walkers on the ground inside a cane block keep 0.8 of their horizontal speed. The 3 block height cap and age 15 growth equal vanilla. | `endgame/NetherMisc` |
| NetherBrickBlock | Loot table `minecraft:nether_bricks` drops the loose nether brick block with the right tool, nothing otherwise (the wrong tool part is inferred). | `tools/gen_vanilla_block_rules.py` |
| EndStoneBlock | BTW only sets a movement modifier of 1.0 (none) and the kiln overlay; vanilla end stone is kept (row set to ported-differently). | |
| BloodWoodLogBlockItem | Blood wood logs are not campfire fuel (still furnace fuel). | `heat/entity/CampfireBlockEntity` |
| DormantSoulforgeBlockItem | Crafting the soulforge plays an anvil landing (0.3, pitch 0.9 to 1.0). | `endgame/NetherStarCrafting` |
| Ender chest | An explosion that destroys a chest spills its own inventory. | `endgame/enderchest/EnderChests` |
| BarkItem, NetherBrickItem, NetherSludgeItem | Already done by the item spec: bark per wood with burn time 25, a plain nether brick, sludge in the mortar tag. The audit now counts them as generic classes. | `tools/audit_features.py` |

Still open: `UnfiredNetherBrickItem` (places as unfired pottery subtype 7, and plays a slime sound when crafted; the unfired pottery block is not subtyped in the port), animals fleeing from flint and steel attempts, the pick efficiency level of netherrack. Needs a playtest: all sounds.

## Sixth PR: wet pottery and leftovers (2026-12-19)

New package `pottery` (behaviour for spec blocks, nothing re-registered). BTW read: `UnfiredPotteryBlock`, `UnfiredClayBlock`, `UnfiredNetherBrickItem`, `TurntableRecipeList`, `KilnRecipeList`.

| BTW | What the port does | Where |
| --- | --- | --- |
| UnfiredClayBlock | `btcf:unfired_clay` needs a sturdy floor (not leaves), breaks and drops 9 clay balls when broken or when the floor goes. | `pottery/UnfiredPotteryBlock`, `tools/gen_drops.py` |
| UnfiredPotteryBlock subtypes 0 to 4 | `unfired_crucible`, `unfired_planter` (full box), `unfired_vase` (10 wide, full height), `unfired_urn` (6 wide, 10 high), `unfired_mould` (6 wide, 2 high). Same floor rule, drop themselves. The models are plain boxes (BTW draws a hollow crucible, ribbed urn: not copied). | `pottery/PotteryRegistry` |
| subtypes 5 to 8 | `unfired_crude_brick_placed` (wet clay brick, drops the wet brick item) and `unfired_nether_brick_placed` (drops nether sludge). They lie along X or Z like the sun-dried brick (`BrickShape`) and a turntable turns them a quarter turn. The items `unfired_brick` and `unfired_nether_brick` place them (the sun-dried `unfired_crude_brick` is the brick thread's). | `pottery/UnfiredBrickBlock` |
| turntable chain | From the recipe generator (read, unchanged): clay block, crucible, planter, vase, urn, wet brick, gone, 8 turns each, ejecting 1, 2, 2, 2, 1, 1 clay (9 in all, a GameTest checks it). | `data/btcf/recipes/turntable` |
| kiln | From the recipe generator: crucible, planter, vase, urn, wet brick, wet nether brick, multiplier 4. A GameTest fires an urn on the real kiln. | `data/btcf/recipes/kiln` |
| UnfiredNetherBrickItem | Item places the block, slime sound when crafted (0.25, pitch 0.7). | `placed/CraftedSounds` |
| FireStarterItem.notifyNearbyAnimalsOfAttempt | Every flint and steel attempt makes animals within 6 blocks flee the player (they get the player as last attacker, so the vanilla panic goal runs). BTW keeps it for 150 ticks, vanilla forgets after 100. | `endgame/NetherMisc.startleNearbyAnimals` |
| NetherrackBlock.getEfficientToolLevel 2 | A pickaxe below tool level 2 (wood, gold, stone) digs netherrack at hand speed; the tool's speed is divided out in `PlayerEvent.BreakSpeed`. | `endgame/NetherMisc.netherrackSpeed` |

(ran) Build green, 455 of 455 GameTests (7 in batch `pottery`, 2 in `endgame2`), audit, recipe and vanilla rule checks up to date. Asset generator: `tools/gen_registry.py` now writes box models and axis block states for the wet pottery (`gen_drops.UNFIRED_BOXES`, `UNFIRED_BRICKS`); the `unfired_crude_brick.png` and `unfired_brick.png` textures stay (brick and item threads use them) but the placed wet bricks use `unfired_pottery` and `nether_sludge`, as BTW does.

Not done: the uncooked cake, cookies, pie and bread blocks (BTW subtypes 9 to 14, placeholders `uncooked_*_block`), a hollow crucible look. Note: a run of `gen_registry.py` also rewrites `placed_tool.json` and drops the two brick textures; restore them from git before committing (not caused by this change).

## Seventh PR: uncooked food, hollow pottery models, generator fixes (2026-12-19)

| What | How | Where |
| --- | --- | --- |
| Uncooked cake, pumpkin pie, bread dough, cookies | Blocks `uncooked_cake_block` (14 x 8 x 14), `uncooked_pumpkin_pie_block` (12 x 4 x 12, pie top texture), `uncooked_bread_block` (loaf, along X or Z), `uncooked_cookies_block` (8 cookies, along X or Z). Same floor rule. Items `unbaked_cake`, `unbaked_pumpkin_pie`, `bread_dough`, `unbaked_cookies` place them; breaking gives the item back. Piston packing and kiln recipes already existed; a GameTest checks the kiln outputs (cake, pie, bread, 8 cookies). | `pottery/` |
| Hollow models | Unfired crucible (9 boxes), planter (9 boxes), vase (5 boxes), urn (5 boxes) are element models with the BTW box coordinates (read from `UnfiredPotteryBlock.renderBlock`, `PlanterBlock.renderEmptyPlanterBlock`); selection and collision stay the BTW bounding boxes. Cookies are 8 small boxes. | `tools/gen_drops.py` (`UNFIRED_ELEMENTS`), `tools/gen_registry.py` |
| Generator trap | `tools/gen_registry.py` now keeps rows of `docs/assets-register.tsv` that other generators wrote (while their file exists) and keeps the existing key order of the shared lang file (new keys sorted at the end). A run on a clean tree changes nothing. The `placed_tool.json` and brick texture problems came from an old generated-files list and are gone on current dev. | `tools/gen_registry.py` |

## Eighth PR: placed stone clusters and the infused skull advancement (2026-12-19)

| BTW | What the port does | Where |
| --- | --- | --- |
| PlacedStoneBlock, PlacedWhiteStoneBlock, ClusterBlock | Blocks `upper_strata_placed_stone`, `deep_strata_placed_stone`, `white_stone_placed_stone` hold up to four pieces, flags `sw se ne nw` (BTW mask bits 1, 2, 4, 8). Needs a sturdy floor, no collision. Breaking drops one piece per corner (loot tables per flag). | `cluster/PlacedStoneBlock`, `tools/gen_registry.py` |
| ClusterBlockItem, StoneItem, WhiteStoneItem | The items `stone_piece`, `deep_strata_stone_piece`, `white_stone` are block items. The cluster block says it can be replaced by its own piece, so a click on or next to a cluster fills the corner under the click; a full cluster starts a new one above. An empty hand takes the piece under the click out. A turntable turns the corners. | `cluster/ClusterRegistry` |
| models | Three look variants per corner chosen at random by the blockstate (BTW chooses by position; the selection box is the plain quarter cell, 3 sixteenths high). | `GD.PLACED_STONE_MODELS` |
| StoneBrickItem, WhiteStoneBrickItem | Plain items already (one item per strata); the audit counts them as generic. | `tools/audit_features.py` |
| get_infused_skull achievement | The item and the trigger already worked; the audit did not see Java-registered items. It now reads `ITEMS.register("name"` calls, and a GameTest awards the advancement with the skull and both prerequisites. | `AdvancementGameTests`, `tools/audit_features.py` |

Needs a playtest: how the pieces look and the click corner feel.

Follow-up in the same thread (ninth PR): the rest of the cluster.

| BTW | What the port does | Where |
| --- | --- | --- |
| midStrataPlacedStone | New block `btcf:deepslate_placed_stone` (Decision 4 renames the mid strata to deepslate; `tools/recipes/idmap.py` maps `mid_strata_placed_stone` to it, texture is the BTW mid strata stone). Its piece is the existing `deepslate_piece`. | `tools/recipes/idmap.py`, `cluster/ClusterRegistry` |
| getStackRetrievedByBlockDispenser | A block dispenser takes all pieces of a cluster in one stack. | `machine/DispenserRules.retrieved` |
| convertBlock (survivalTryHarvestBlock) | A tool that cannot harvest the cluster (hand, shovel) takes one piece per break, highest corner first (mask 8, nw), the tool loses 1 durability; a pickaxe breaks the whole cluster; a single piece breaks as usual. | `cluster/ClusterEvents` |
