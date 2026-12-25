# Vanilla changes: mobs, animals, villagers, AI and spawning

Area: every patched class under `entity/` (except players, effects, damage sources and attributes, which are in [hunger.md](hunger.md)) plus `village/`. Own words, from the patch metadata and new method bodies (read). See [README.md](README.md) for the tags. Numbers (health, damage, drops, trade lists) are extraction packages E5 (`data/mobs.json`, `data/trades.json`), not recorded here.

## What BTW changes

### One shared base: `Entity`, `LivingEntity`, `MobEntity` (read)
- `Entity` gets a component system (`components`, `addComponent`, `getComponent`, `hasComponent`, `initComponents`; `api.entity.component.EntityComponent`, `VariantComponent` for skin or type variants). It also gets about 55 yes/no hooks that other BTW code asks: `canEntityTriggerTripwire`, `doesEntityApplyToSpawnCap`, `doesEntityApplyToSquidPossessionCap`, `attractsLightning`, `isAffectedByMovementModifiers`, `isBeingRainedOn`, `isEntityInsideSuffocatingBlock`, `ejectEntityFromPistonBase`, `flingAwayFromEntity`, and the head-crab family (`getCanBeHeadCrabbed`, `hasHeadCrabbedSquid`, `isImmuneToHeadCrabDamage`). The head-crab idea: a squid can ride a creature's head and steer it (BTW's `BTWSquidEntity`, see the squid event in the achievements data).
- `LivingEntity` gets weight (`isWeighted`, from the `armorWeight` attribute, above 10 means weighted), movement modifiers (`getSpeedModifier`, `getLandMovementModifier`, `getSwimmingHorizontalModifier`, slipperiness by block, ground cover slows by 0.8), a "recently on a chopping block" timer for head drops, drops by chance (`checkForHeadDrop`, `checkForRareDrop` 1 in 800, `checkForScrollDrop`), ambient looting from beacons (`getAmbientLootingModifier`, `BTWBeaconEffects.LOOTING_EFFECT`), `canJump`, `canSwim`, `canJumpMidWater`, air recovery (300), knockback size (0.4).
- `MobEntity` gets armor and enchant probabilities for spawned gear (`armorProbability`, `enchantmentProbability`, `armorEnchantmentProbability`), `canEntityCenterOfMassBeSeen`, despawn timer, a data-watcher flag for "has attack target", and BTW hook names that wrap vanilla ones (`entityLivingOnLivingUpdate`, `entityLivingDropFewItems`, `entityLivingAddRandomArmor`, `entityLivingOnSpawnWithEgg`, `entityLivingSetAttackTarget`, `entityLivingUpdateAITasks`).
- `PathAwareEntity` hosts possession (a soul taking over a creature): `possessionTimer`, `homeDimension`, `attemptToPossessNearbyCreature`, `getPossessionLevel`, `getTimeToFullPossession`, `canSoulAffectEntity`, with achievement events. Possession touches cows, pigs, sheep, chickens, horses, wolves, villagers.
- Tracking: `EntityTracker` and `TrackedEntityInstance` are rewritten (per-entity view distance, custom spawn packets via `EntityWithCustomPacket`, tracking motion and update frequency). `EntityType` gets an id-to-string map with add/remove mapping so BTW entities register by id.
- Spawning: `MobSpawnerHelper` gets pluggable spawn behaviours (`SpawnBehavior`, `DefaultSpawnBehavior`, `WitchSpawnBehavior`, `worldGenSpawnBehaviors`, `canEntitySpawnDuringWorldGen`). `EntityCategory` is rebuilt. Spawn caps use the hook `doesEntityApplyToSpawnCap`.
- `ExperienceOrbEntity`, `ItemEntity`, `FallingBlockEntity`, `LightningBoltEntity`, `TntEntity`: item entities get hardcore-buoy and undertow rules, despawn depends on death count (`DifficultyParam$DeathCountForItemDespawn`), blasting oil detonates; lightning burns tree trunks and strikes lightning rods; falling blocks can hurt entities and replace blocks.

### Hostile mobs (read)
- Nearly every mob has a new `checkForScrollDrop` (arcane scroll drops) and `initializeAttributes` is rewritten, so health, damage and speed come from BTW's numbers (E5).
- `CreeperEntity`: a "neutered" state (data-watcher), patience counter, `determinedToExplode`, follow distance and wall-breach rules from difficulty parameters (`CreeperFollowDistanceMultiplier`, `CanCreepersBreachWalls`), drops creeper oysters and nitre.
- `EndermanEntity`: places end stone with weights (`endstonePlacementNeighborWeights`), reads the parameter `CanEndermenMovePlayers`, can panic, drops carried blocks, and `Block`/`Material` carry `blocksEndermanPickup`; the stare check refers to `BTWBlocks.carvedPumpkin` (inferred: the usual pumpkin-head rule).
- `SkeletonEntity`: types via `VariantComponent` (normal, wither), separate melee and ranged AI (`aiMeleeAttack`, `aiRangedAttack`), `AreSkeletonsPyromaniacs` parameter, head drop.
- `ZombieEntity`/`ZombiePigmanEntity`: can break blocks and doors per parameters (`CanZombieVillagersBreakBlocks`...), loose food eating, villager cure with an achievement event (`attemptToStartCure`), pigmen anger from ghast fireballs (`ShouldGhastFireballsAngerPigmen`) and Nether plants.
- `SpiderEntity`: spawns webs on a timer (`TIME_BETWEEN_WEBS`, `SpiderWebEntity`), light affects aggression and some spiders are always neutral (hooks `doesLightAffectAggessiveness`, `isAlwaysNeutral`; the rule itself was not read), spider jockey mounting; `CaveSpiderEntity`; `SlimeEntity` spawns only in slime chunks and on certain blocks; `GhastEntity` gets fireball range and spawn-count rules; `BlazeEntity`, `MagmaCubeEntity`, `WitchEntity` (own sounds, drops), `SilverfishEntity` (works with infested stone), `WitherEntity` (summoned by BTW urn; marks a world progress flag), `EnderDragonEntity` (dimension-switch grace period), `GiantEntity`.
- `HostileEntity`: `canSpawnOnBlock`, `canSpawnOnBlockBelow`, sunlight burning check, melee strength hook (`getMeleeAttackStrength`).

### Animals: hunger, grazing, breeding, kicking (read)
- `AnimalEntity` gets about 85 new members: hunger counters (`starvingSpeedModifier`, `famishedSpeedModifier`, `addToHungerCount`), grazing (`grazeProgressCounter`, `canGrazeOnBlock`, `canGrazeMycelium`), eating loose items (`attemptToEatLooseItem`), hand feeding, breeding harness (`BTWItems.breedingHarness`), healing countdown, love state in a data-watcher, `ShouldAnimalsStarveToDeath`. Animals become tempted by items through a tag (`BTWTags.edibleFishingRods`).
- Per species: `ChickenEntity` (grazes, lays by timer, can explode, `timeToLayEgg`), `CowEntity` (milk accumulation, can give birth to a mutant, becomes mooshroom on mycelium, kicks), `PigEntity` (grazes rough vegetation, disrupts earth, food value multiplier), `SheepEntity` (wool accumulation, mutton drops, wolf-bomb event), `HorseBaseEntity` (110 members changed, grazing and kicking), `OcelotEntity` (hunger, startled by players, tabby skin), `WolfEntity` (53 new members: eating loose food, possession, howls, hunger speed), `MooshroomEntity`, `BatEntity`, `IronGolemEntity`. `PassiveEntity` gets adult size fields, child growth ticks, `isTemptingItem`.
- AI goals (`entity/ai/goal/*`, 24 classes) take extra parameters or drop vanilla ones: follow range from difficulty (`VerticalTargetDistance`), `escape sunlight` search ranges, shelter, tempt, breed, door interaction (wooden doors only, `BTWBlocks.woodenDoor`), and the goal selector can reset all tasks safely (`pendingReset`, `removeAllTasks`). Navigation (`EntityNavigation`, `PathNodeNavigator`) learns BTW block rules: `canPathThroughBlock`, `getPathWeightAtLocation`, doors and water.

### Villagers and trading (read)
- `VillagerEntity` has 55 new members: professions as ids (farmer, blacksmith and so on), per-profession trade lists built in code, trade level and trade experience (data-watcher ids), custom trades and level-up trades (`addCustomTrade`, `addCustomLevelUpTrade`, `checkForLevelUpTrade`), mandatory trades per profession (`checkForProfessionMandatoryTrades`), and a "dirty peasant" state with a soap interaction (see the achievements data).
- `TradeOffer` gets `tradeLevel`, `isMandatory`, `clearUses`; `TraderOfferList` checks which stacks are valid for slot 1 or 2; `Merchant` and `Trader` interfaces gain level and XP. `VillagerScreenHandler` syncs them (see [crafting.md](crafting.md)).
- `Village` and `VillageState` check BTW's wooden door instead of the vanilla door.

### Projectiles, thrown and vehicles (read)
- Arrows can be picked up and collected by hoppers (`addArrowToPlayerInv`, `canHopperCollect`), notify blocks they hit (`notifyCollidingBlockOfImpact`; the detector block reacts). Wither skulls spread blight in an area. The fishing bobber has bait (`isBaited`, `loseBait`) and needs a large enough water body. Eggs drop a raw egg item. Eye of ender stores item damage. Boats and minecarts can be consumed by block dispensers and drop their own items; `disableMinecartChanges` is a BTW switch.

## How it maps to 1.20.1

| BTW change | 1.20.1 route |
| --- | --- |
| Component system on `Entity` | Forge capabilities (`ICapabilityProvider` on entities via `AttachCapabilitiesEvent<Entity>`). |
| Hooks asked of every entity (tripwire, spawn cap, lightning, rain) | Our own base classes for our mobs; vanilla mobs use events (`EntityJoinLevelEvent`, `LightningStrikeEvent`) or small mixins. |
| New attributes (`armor`, `armorWeight`, `hungerCost`) | Registered `Attribute` objects with modifiers; `EntityAttributeModificationEvent` for adding to existing entity types. |
| Possession, head crabs, squid ghast | Capabilities plus our own AI goals. Mixins only to reach vanilla fields we cannot hook through events. |
| Spawn behaviours and caps | `MobSpawnSettings`/biome modifiers (data pack) for biomes; `MobSpawnEvent.PositionCheck` (`FinalizeSpawn`) for rules; `SpawnPlacementRegisterEvent` for placement predicates. |
| Mob stats and drops | Attribute defaults via `EntityAttributeCreationEvent`; loot tables as JSON (global loot modifiers for the scroll and head drops). |
| Animal hunger and grazing | Our own AI goals and a hunger capability on `Animal`; goals are added in `EntityJoinLevelEvent`. |
| Villager trade system | Our own `Villager` subclass or replace vanilla `VillagerTrades` maps via `VillagerTradesEvent`; trade level, XP and mandatory trades stored in a capability. Data in `data/trades.json` (E5). |
| Pathing and door rules | Mixin on `PathNavigation`/`WalkNodeEvaluator`, or our own node evaluator. This is where a mixin is hard to avoid. (inferred) |
| Arrow, bobber, wither skull changes | Our own projectile classes and events (`ProjectileImpactEvent`). |
| Item entity rules (despawn by death count, hardcore buoy) | `ItemExpireEvent`, a tick event on `ItemEntity`, or our own item entity class registered by item (`Item.createEntity`). |

## Unknowns
- Mob stats, drop tables and trade lists are not recorded here (E5).
- Which of vanilla's AI goals are replaced and which only get new parameters: only the member lists were read, not each goal body.

## Class accounting

Generated by `tools/vanilla_changes_tables.py` (do not edit between the markers).

<!-- BEGIN GENERATED TABLE -->
| Class (Yarn name) | Intermediary | Side | +fields | -fields | +methods | -methods | ~methods | Added hooks (BTW names, first 6) |
| --- | --- | --- | ---: | ---: | ---: | ---: | ---: | --- |
| `net/minecraft/entity/EndCrystalEntity` | `class_958` | CS | 0 | 0 | 2 | 0 | 10 |  |
| `net/minecraft/entity/Entity` | `class_864` | CS | 8 | 0 | 58 | 0 | 127 | addComponent, afterSpawn, animateDamage, appliesConstantForceWhenRidingBoat, attractsLightning, canCollideWithEntity ... |
| `net/minecraft/entity/EntityCategory` | `class_872` | CS | 0 | 0 | 1 | 0 | 8 |  |
| `net/minecraft/entity/EntityTracker` | `class_790` | CS | 2 | 2 | 6 | 6 | 4 | addEntityToTracker, removeEntityFromAllTrackingPlayers, sendPacketToAllAssociatedPlayers, sendPacketToAllPlayersTrackingEntity |
| `net/minecraft/entity/EntityType` | `class_867` | CS | 1 | 0 | 4 | 0 | 10 | addMapping, getEntityIDFromClass, removeMapping |
| `net/minecraft/entity/ExperienceOrbEntity` | `class_869` | CS | 1 | 0 | 5 | 0 | 16 | checkBlockCollision, getLightmapCoordinates, getOrbSize, pushOutOfBlocks |
| `net/minecraft/entity/FallingBlockEntity` | `class_963` | CS | 2 | 2 | 5 | 0 | 15 | attemptToReplaceBlockAtPosition, canReplaceBlockAtPosition, doesRenderOnFire |
| `net/minecraft/entity/FireworkRocketEntity` | `class_1415` | CS | 0 | 0 | 6 | 0 | 13 | getLightmapCoordinates, handleStatus, setVelocityClient, shouldRender |
| `net/minecraft/entity/ItemEntity` | `class_964` | CS | 3 | 0 | 13 | 0 | 20 | canEntityTriggerTripwire, checkBlockCollision, checkForItemDespawn, checkForItemInteractions, detonateBlastingOil, doesBlockHaveUndertow ... |
| `net/minecraft/entity/LightningBoltEntity` | `class_961` | CS | 4 | 2 | 5 | 0 | 6 | burnTreeTrunk, hasHitTreeTrunk, isStrikingLightningRod, onStrikeBlock, shouldRender |
| `net/minecraft/entity/LivingEntity` | `class_1699` | CS | 4 | 0 | 36 | 1 | 114 | animateDamage, canJump, canJumpMidWater, canSwim, checkForHeadDrop, checkForRareDrop ... |
| `net/minecraft/entity/MobSpawnerHelper` | `class_1162` | CS | 2 | 1 | 7 | 0 | 5 | canCreatureTypeSpawnInMaterial, canEntitySpawnDuringWorldGen, checkIfAnimalCanSpawn, getVerticalOffsetForPos, removeCustomWorldGenSpawnBehavior, setWorldGenSpawnBehavior |
| `net/minecraft/entity/PathAwareEntity` | `class_877` | CS | 3 | 0 | 26 | 0 | 21 | attemptToPossessCreaturesAroundBlock, attemptToPossessNearbyCreature, attemptToPossessNearbyCreatureOnDeath, canSoulAffectEntity, entityCreatureEntityInit, getCanCreatureBePossessedFromDistance ... |
| `net/minecraft/entity/PortalTeleporter` | `class_1163` | S | 0 | 0 | 0 | 0 | 2 |  |
| `net/minecraft/entity/TntEntity` | `class_966` | CS | 0 | 0 | 2 | 0 | 11 |  |
| `net/minecraft/entity/TrackedEntityInstance` | `class_800` | CS | 14 | 14 | 9 | 9 | 5 | getPacketForThisEntity, informAllAssociatedPlayersOfItemDestruction, removeFromWatchingList, removePlayerFromTracker, sendEventsToPlayers, sendLocationToAllClients ... |
| `net/minecraft/entity/ai/control/MoveControl` | `class_884` | CS | 0 | 0 | 0 | 0 | 6 |  |
| `net/minecraft/entity/ai/goal/AttackWithOwnerGoal` | `class_932` | CS | 0 | 0 | 1 | 0 | 3 | shouldContinue |
| `net/minecraft/entity/ai/goal/AvoidSunlightGoal` | `class_919` | CS | 0 | 0 | 0 | 0 | 4 |  |
| `net/minecraft/entity/ai/goal/BreedGoal` | `class_889` | CS | 0 | 0 | 0 | 1 | 6 |  |
| `net/minecraft/entity/ai/goal/CatSitOnBlockGoal` | `class_910` | CS | 0 | 0 | 0 | 0 | 8 |  |
| `net/minecraft/entity/ai/goal/CreeperIgniteGoal` | `class_921` | CS | 0 | 0 | 0 | 0 | 5 |  |
| `net/minecraft/entity/ai/goal/DoorInteractGoal` | `class_890` | CS | 0 | 0 | 0 | 0 | 6 |  |
| `net/minecraft/entity/ai/goal/EatGrassGoal` | `class_891` | CS | 0 | 0 | 0 | 0 | 7 |  |
| `net/minecraft/entity/ai/goal/EscapeSunlightGoal` | `class_892` | CS | 2 | 0 | 0 | 0 | 5 |  |
| `net/minecraft/entity/ai/goal/FollowOwnerGoal` | `class_894` | CS | 0 | 0 | 1 | 0 | 6 | handleTeleportation |
| `net/minecraft/entity/ai/goal/FollowParentGoal` | `class_895` | CS | 0 | 0 | 0 | 0 | 6 |  |
| `net/minecraft/entity/ai/goal/FollowTargetGoal` | `class_927` | CS | 2 | 0 | 3 | 0 | 5 | getFollowRange |
| `net/minecraft/entity/ai/goal/Goal` | `class_896` | CS | 0 | 0 | 0 | 0 | 8 |  |
| `net/minecraft/entity/ai/goal/GoalSelector` | `class_897` | CS | 2 | 0 | 6 | 0 | 7 | hasPendingReset, processPendingReset, removeAllTasks, removeAllTasksOfClass, resetAllTasks, setPendingReset |
| `net/minecraft/entity/ai/goal/LongDoorInteractGoal` | `class_912` | CS | 0 | 0 | 0 | 0 | 5 |  |
| `net/minecraft/entity/ai/goal/MeleeAttackGoal` | `class_905` | CS | 1 | 1 | 0 | 0 | 7 |  |
| `net/minecraft/entity/ai/goal/RevengeGoal` | `class_926` | CS | 0 | 0 | 0 | 0 | 3 |  |
| `net/minecraft/entity/ai/goal/SitGoal` | `class_920` | CS | 0 | 0 | 1 | 0 | 5 | isTryingToSit |
| `net/minecraft/entity/ai/goal/TemptGoal` | `class_923` | CS | 0 | 0 | 1 | 0 | 7 | shouldContinueFollowing |
| `net/minecraft/entity/ai/goal/TrackOwnerAttackerGoal` | `class_931` | CS | 0 | 0 | 1 | 0 | 3 | shouldContinue |
| `net/minecraft/entity/ai/goal/TrackTargetGoal` | `class_933` | CS | 1 | 0 | 0 | 0 | 8 |  |
| `net/minecraft/entity/ai/goal/WanderAroundGoal` | `class_917` | CS | 0 | 0 | 0 | 0 | 4 |  |
| `net/minecraft/entity/ai/pathing/EntityNavigation` | `class_934` | CS | 0 | 0 | 5 | 1 | 27 | func_111269_d, getPathToEntity, getPathToXYZ, tryMoveToEntity, tryMoveToXYZ |
| `net/minecraft/entity/ai/pathing/PathNodeNavigator` | `class_88` | CS | 0 | 0 | 6 | 0 | 11 | CanPathThroughClosedWoodDoor, canPathThroughBlock, canPathThroughOpenWoodDoor, canPathThroughWater, getPathWeightAtLocation, shouldOffsetPositionIfPathingOutOfBlock |
| `net/minecraft/entity/boss/BossBarProvider` | `class_1408` | C | 0 | 0 | 0 | 0 | 0 |  |
| `net/minecraft/entity/boss/WitherEntity` | `class_1410` | CS | 0 | 0 | 7 | 1 | 37 | checkForScrollDrop, getHeadPitch, getHeadYaw, getLightmapCoordinates, modSpecificOnLivingUpdate, summonWitherAtLocation |
| `net/minecraft/entity/boss/dragon/EnderDragonEntity` | `class_959` | CS | 1 | 0 | 0 | 0 | 23 |  |
| `net/minecraft/entity/class_868` | `class_868` | CS | 1 | 0 | 1 | 0 | 1 |  |
| `net/minecraft/entity/data/DataTracker` | `class_878` | CS | 0 | 0 | 1 | 0 | 22 | writeUpdatedEntries |
| `net/minecraft/entity/data/Merchant` | `class_983` | C | 0 | 0 | 3 | 0 | 7 | getCurrentTradeLevel, getCurrentTradeMaxXP, getCurrentTradeXP |
| `net/minecraft/entity/data/Trader` | `class_1143` | CS | 0 | 0 | 4 | 0 | 0 | getCurrentTradeLevel, getCurrentTradeMaxXP, getCurrentTradeXP, setTraderOfferList |
| `net/minecraft/entity/decoration/AbstractDecorationEntity` | `class_1396` | CS | 0 | 0 | 1 | 0 | 15 | shouldSetPositionOnLoad |
| `net/minecraft/entity/decoration/ItemFrameEntity` | `class_1397` | CS | 0 | 0 | 1 | 0 | 15 | shouldRender |
| `net/minecraft/entity/decoration/LeashKnotEntity` | `class_1698` | CS | 0 | 0 | 1 | 0 | 15 | shouldRender |
| `net/minecraft/entity/decoration/painting/PaintingEntity` | `class_874` | CS | 0 | 0 | 1 | 0 | 8 |  |
| `net/minecraft/entity/mob/BlazeEntity` | `class_967` | CS | 0 | 0 | 2 | 0 | 17 | checkForScrollDrop, getLightmapCoordinates |
| `net/minecraft/entity/mob/CaveSpiderEntity` | `class_968` | CS | 0 | 0 | 0 | 0 | 4 |  |
| `net/minecraft/entity/mob/CreeperEntity` | `class_969` | CS | 3 | 0 | 19 | 1 | 18 | checkForScrollDrop, damage, dropHead, dropLoot, getAmbientSound, getClientFuseTime ... |
| `net/minecraft/entity/mob/EndermanEntity` | `class_970` | CS | 3 | 0 | 13 | 0 | 24 | angerNearbyEndermen, canPickUpBlock, checkForScrollDrop, doesBlockBlockPickingUp, dropCarriedBlock, emitParticles ... |
| `net/minecraft/entity/mob/GhastEntity` | `class_972` | CS | 7 | 0 | 12 | 0 | 17 | attractsLightning, canSee, checkForScrollDrop, doesEntityApplyToSquidPossessionCap, fireAtTarget, getCanSpawnHereNoPlayerDistanceRestrictions ... |
| `net/minecraft/entity/mob/GiantEntity` | `class_973` | S | 0 | 0 | 0 | 0 | 1 |  |
| `net/minecraft/entity/mob/HostileEntity` | `class_975` | CS | 0 | 0 | 7 | 1 | 10 | canSpawnOnBlock, canSpawnOnBlockBelow, checkForCatchFireInSun, entityMobAttackEntity, entityMobAttackEntityFrom, entityMobOnLivingUpdate ... |
| `net/minecraft/entity/mob/MagmaCubeEntity` | `class_974` | CS | 0 | 0 | 3 | 2 | 20 | checkForScrollDrop, getLightmapCoordinates, setSize |
| `net/minecraft/entity/mob/MobEntity` | `class_871` | CS | 6 | 0 | 31 | 1 | 71 | attractsLightning, canEntityCenterOfMassBeSeen, doesEntityApplyToSpawnCap, entityLivingAddRandomArmor, entityLivingDropFewItems, entityLivingOnLivingUpdate ... |
| `net/minecraft/entity/mob/SilverfishEntity` | `class_977` | CS | 0 | 0 | 1 | 0 | 17 | checkForScrollDrop |
| `net/minecraft/entity/mob/SkeletonEntity` | `class_978` | CS | 13 | 2 | 11 | 4 | 22 | checkForScrollDrop, damage, dropHead, getSkeletonType, initComponents, preInitCreature ... |
| `net/minecraft/entity/mob/SlimeEntity` | `class_979` | CS | 1 | 0 | 14 | 0 | 25 | canSpawnOnBlockInSlimeChunk, canSwim, checkForScrollDrop, getDefaultSlipperinessOnGround, getSlipperinessRelativeToBlock, getSoundPitch ... |
| `net/minecraft/entity/mob/SpiderEntity` | `class_980` | CS | 3 | 0 | 18 | 0 | 19 | checkForLooseFood, checkForScrollDrop, checkForSpiderSkeletonMounting, doEyesGlow, doesLightAffectAggessiveness, dropsSpiderEyes ... |
| `net/minecraft/entity/mob/WitchEntity` | `class_1414` | CS | 1 | 0 | 4 | 0 | 15 | canSpawn, checkForScrollDrop, handleStatus, isConsumingPotion |
| `net/minecraft/entity/mob/ZombieEntity` | `class_982` | CS | 2 | 1 | 19 | 2 | 31 | attemptToStartCure, canSoulAffectEntity, checkForLooseFood, checkForScrollDrop, checkLostFromHome, dropHead ... |
| `net/minecraft/entity/mob/ZombiePigmanEntity` | `class_976` | CS | 0 | 0 | 6 | 1 | 18 | angerNearbyPigmen, becomeAngryWhenPigAttacked, checkForScrollDrop, dropHead, getArmorItem, shouldBeAngeredByDamage |
| `net/minecraft/entity/passive/AnimalEntity` | `class_942` | CS | 18 | 1 | 85 | 0 | 21 | addToHungerCount, attemptToBeHandFedItem, attemptToEatItem, attemptToEatItemForBreeding, attemptToEatLooseItem, attemptToPossessNearbyCreatureOnDeath ... |
| `net/minecraft/entity/passive/BatEntity` | `class_1402` | CS | 1 | 1 | 3 | 0 | 24 | attractsLightning, checkForScrollDrop, dropLoot |
| `net/minecraft/entity/passive/ChickenEntity` | `class_943` | CS | 1 | 1 | 23 | 1 | 13 | getCanCreatureTypeBePossessed, getFoodValueMultiplier, getGrazeBlockForPos, getGrazeDuration, getGrazeHeadRotationMagnitudeDivisor, getGrazeHeadRotationRateMultiplier ... |
| `net/minecraft/entity/passive/CowEntity` | `class_944` | CS | 3 | 0 | 24 | 0 | 13 | birthMutant, canGrazeMycelium, checkForGrazeSideEffects, convertToMooshroom, getCanCreatureTypeBePossessed, getMountedHeightOffset ... |
| `net/minecraft/entity/passive/HorseBaseEntity` | `class_1712` | CS | 2 | 0 | 16 | 0 | 110 | birthMutant, dropLoot, getAngryAnimationProgress, getCanCreatureTypeBePossessed, getEatingAnimationProgress, giveBirthAtTargetLocation ... |
| `net/minecraft/entity/passive/IronGolemEntity` | `class_952` | CS | 0 | 0 | 2 | 0 | 25 | getAttackTicksLeft, handleStatus |
| `net/minecraft/entity/passive/MooshroomEntity` | `class_946` | CS | 0 | 0 | 5 | 0 | 5 | checkForGrazeSideEffects, checkForMyceliumSpread, convertToMooshroom, squirtMilk, tickMovement |
| `net/minecraft/entity/passive/OcelotEntity` | `class_947` | CS | 1 | 0 | 7 | 0 | 27 | checkForLooseFood, getItemFoodValue, getMeleeAttackStrength, isAffectedByMovementModifiers, isTooHungryToHeal, onNearbyAnimalAttacked ... |
| `net/minecraft/entity/passive/PassiveEntity` | `class_862` | CS | 2 | 2 | 7 | 0 | 13 | adjustSizeForAge, adjustedSizeToScale, canChildGrow, canLoveJuiceRegenerate, entityAgeableInteract, getTicksForChildToGrow ... |
| `net/minecraft/entity/passive/PigEntity` | `class_948` | CS | 0 | 0 | 14 | 0 | 23 | canGrazeOnRoughVegetation, damage, getCanCreatureTypeBePossessed, getDisruptsEarthOnGraze, getFoodValueMultiplier, getGrazeDuration ... |
| `net/minecraft/entity/passive/SheepEntity` | `class_949` | CS | 4 | 1 | 26 | 1 | 28 | blendParentColors, checkForWolfBomb, dropMutton, getCanCreatureTypeBePossessed, getFoodValueMultiplier, getMountedHeightOffset ... |
| `net/minecraft/entity/passive/SnowGolemEntity` | `class_950` | CS | 0 | 0 | 0 | 0 | 7 |  |
| `net/minecraft/entity/passive/TameableEntity` | `class_880` | CS | 0 | 0 | 3 | 0 | 18 | handleStatus, isAITryingToSit, isSecondaryTargetForSquid |
| `net/minecraft/entity/passive/VillagerEntity` | `class_985` | CS | 23 | 2 | 55 | 8 | 35 | addCustomLevelUpTrade, addCustomTrade, checkForInvalidTrades, checkForLevelUpTrade, checkForLooseMilk, checkForNewTrades ... |
| `net/minecraft/entity/passive/WolfEntity` | `class_954` | CS | 15 | 0 | 53 | 1 | 40 | areEyesGlowing, attemptToBeHandFedItem, attemptToEatLooseItem, attemptToShit, attemptUseStackOn, getCanBeHeadCrabbed ... |
| `net/minecraft/entity/predicate/CanPickUpItemEntityPredicate` | `class_1565` | CS | 0 | 0 | 0 | 0 | 1 |  |
| `net/minecraft/entity/predicate/class_1711` | `class_1711` | CS | 0 | 0 | 0 | 0 | 2 |  |
| `net/minecraft/entity/projectile/AbstractArrowEntity` | `class_990` | CS | 0 | 0 | 9 | 0 | 20 | addArrowToPlayerInv, canHopperCollect, getCorrespondingItem, getDamageMultiplier, notifyAnyCollidingBlocks, notifyCollidingBlockOfImpact ... |
| `net/minecraft/entity/projectile/ExplosiveProjectileEntity` | `class_992` | CS | 0 | 0 | 3 | 0 | 15 | getLightmapCoordinates, shouldRender |
| `net/minecraft/entity/projectile/FishingBobberEntity` | `class_993` | CS | 4 | 0 | 9 | 0 | 14 | checkForBite, isBodyOfWaterLargeEnoughForFishing, loseBait, setVelocityClient, shouldRender |
| `net/minecraft/entity/projectile/SmallFireballEntity` | `class_994` | S | 0 | 0 | 0 | 0 | 1 |  |
| `net/minecraft/entity/projectile/WitherSkullEntity` | `class_1418` | CS | 2 | 0 | 6 | 0 | 12 | attemptSpreadBlightToBlock, isHighExplosive, readCustomDataFromNbt, spreadBlightInArea, writeCustomDataToNbt |
| `net/minecraft/entity/thrown/EggEntity` | `class_997` | CS | 0 | 0 | 0 | 0 | 4 |  |
| `net/minecraft/entity/thrown/EyeOfEnderEntity` | `class_991` | CS | 1 | 0 | 6 | 0 | 13 | getItemDamage, getLightmapCoordinates, setItemDamage, setVelocityClient, shouldRender |
| `net/minecraft/entity/thrown/ThrowableEntity` | `class_996` | CS | 0 | 0 | 5 | 0 | 15 | isEntityProtected, setThrower, setVelocityClient, shouldRender |
| `net/minecraft/entity/vehicle/AbstractMinecartEntity` | `class_965` | CS | 4 | 0 | 7 | 0 | 48 | animateDamage, canCollideWithEntity, onBlockDispenserConsume, setVelocityClient, snapPositionToRailWithOffset |
| `net/minecraft/entity/vehicle/BoatEntity` | `class_962` | CS | 3 | 0 | 9 | 0 | 26 | animateDamage, breakBoat, canCollideWithEntity, onBlockDispenserConsume, setVelocityClient |
| `net/minecraft/entity/vehicle/ChestMinecartEntity` | `class_1573` | CS | 0 | 0 | 1 | 0 | 7 | dropWholeCart |
| `net/minecraft/entity/vehicle/FurnaceMinecartEntity` | `class_1575` | CS | 0 | 0 | 0 | 0 | 15 |  |
| `net/minecraft/entity/vehicle/StorageMinecartEntity` | `class_1574` | CS | 0 | 0 | 0 | 0 | 20 |  |
| `net/minecraft/village/TradeOffer` | `class_1144` | CS | 2 | 0 | 6 | 0 | 16 | clearUses, isMandatory, setMandatory |
| `net/minecraft/village/TraderInventory` | `class_1020` | CS | 0 | 0 | 1 | 0 | 18 | resetRecipeAndSlotsModProcessing |
| `net/minecraft/village/TraderOfferList` | `class_1145` | CS | 0 | 0 | 3 | 0 | 8 | isStackValidForFirstSlotOfRecipe, isStackValidForSecondSlotOfRecipe |
| `net/minecraft/village/Village` | `class_938` | CS | 0 | 0 | 0 | 0 | 35 |  |
| `net/minecraft/village/VillageState` | `class_941` | CS | 0 | 0 | 0 | 0 | 17 |  |
<!-- END GENERATED TABLE -->
