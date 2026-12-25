# Vanilla changes: blocks and block entities

Area: every patched class under `block/` except the crafting-related ones in [crafting.md](crafting.md) (furnace, anvil, crafting table, brewing stand, cauldron, enchanting table and their block entities) and `block/material/` (in [world.md](world.md)). Own words, from the patch metadata and new method bodies (read). See [README.md](README.md) for the tags. Per-block numbers (hardness, resistance, drops) are extraction package E3 (`data/blocks.json`).

## What BTW changes

### `Block` becomes a hook-heavy base class (read)
`Block` gets 316 new members. They fall into these groups; nearly every vanilla block class then overrides a few of them.

- Tools and harvesting: the effective-tool flags and setters (see [mining.md](mining.md)), `getHarvestToolLevel`, `getEfficientToolLevel`, `canSilkHarvest`, `dropComponentItemsOnBadBreak` (breaking with the wrong tool drops parts, for example a chest gives planks), `dropItemsIndividually`, `dropItemsOnDestroyedByExplosion`, `onBlockDestroyedWithImproperTool`, `idDroppedOnStonecut` and `countDroppedOnStonecut`.
- Support and structure: "hard point" tests that say whether a face can hold something (`hasCenterHardPointToFacing`, `hasLargeCenterHardPointToFacing`, `hasSmallCenterHardPointToFacing`, `hasContactPointToFullFace`, slab, stair and stair-narrow variants), mortar (`hasMortar`, `onMortarApplied`), falling blocks (`isFallingBlock`, `checkForFall`, `scheduleCheckForFall`, `canSupportFallingBlocks`, `onStartFalling`, `onFinishFalling`, `canFallIntoBlockAtPos`, `canBeCrushedByFallingEntity`), strata (`hasStrata`, `getMetadataConversionForStrataLevel`), stickiness to snow, ground cover (`isGroundCover`, `canGroundCoverRestOnBlock`, `groundCoverRestingOnVisualOffset`).
- Facing and rotation: `getFacing`, `setFacing`, `cycleFacing`, `rotateMetadataAroundYAxis`, `rotateOnTurntable`, `canRotateOnTurntable`, `canTransmitRotation*OnTurntable`, `turntableCraftingRotation`, `onCraftedOnTurntable` (the turntable is a machine that rotates blocks and can craft with them).
- Machines and crafting hooks on every block: saw (`onBlockSawed`, `doesBlockBreakSaw`, `doesBlockDropAsItemOnSaw`), kiln (`getCanBeCookedByKiLn`, `getCookTimeMultiplierInKiLn`, `getOutputsWhenCookedByKiln`, `onCookedByKiLn`), crucible (`isIncineratedInCrucible`), mechanical power (`getMechanicalPowerLevelProvidedToAxleAtFacing`, `canInputAxlePowerToFacing` on the jukebox), hopper filter and eject rules (`doesBlockHopperEject`, `doesBlockHopperInsert`, `getHopperFilterIcon`), dispenser (`getStackRetrievedByBlockDispenser`, `isBlockDestroyedByBlockDispenser`, `onRemovedByBlockDispenser`), mining charges (`onBlockDestroyedByMiningCharge`, `postBlockDestroyedByMiningCharge`).
- Fire: `setFireProperties(Flammability)`, `getChanceOfFireSpreadingDirectlyTo`, `getCanBeSetOnFireDirectly`, `getCanBlockLightItemOnFire`, `getDoesFireDamageToEntities`, `onDestroyedByFire`, `getCanBlockBeReplacedByFire`, `infinite burn`, burn time (`setFurnaceBurnTime`, `getFurnaceBurnTime`). `FireBlock` itself has 25 new members: stoked fire textures, and spread and destruction checks per neighbour.
- Growth and vegetation: `canSaplingsGrowOnBlock`, `canReedsGrowOnBlock`, `canCactusGrowOnBlock`, `canNetherWartGrowOnBlock`, `canWildVegetationGrowOnBlock`, `canDomesticatedCropsGrowOnBlock`, `canWeedsGrowInBlock`, `getWeedsGrowthLevel`, `removeWeeds`, `getPlantGrowthOnMultiplier`, `getIsFertilizedForPlantGrowth`, `attemptToApplyFertilizerTo`, `getCanGrassSpreadToBlock`, `spreadGrassToBlock`, `spreadMyceliumToBlock`, `canBeGrazedOn`, `onGrazed`, `onVegetationAboveGrazed`. The cropping idea: crops and plants ask the soil block, not a fixed list.
- Mob interaction: `canMobsSpawnOn`, `canEndermenPickUpBlock`, `blocksEndermanPickup`, `canPathThroughBlock`, `getWeightOnPathBlocked`, `adjustPathWeightOnNotBlocked`, `canWitherDestroyBlock`, `canSpitWebReplaceBlock`, `isBlockInfestable` and `infestBlock` (silverfish), `isBreakableBarricade` (zombies break these), `canLeashKnotOnBlock`, `getBlockIDOnInfest`, animal food values (`chickenItemFoodValue`, `pigItemFoodValue`, `herbivoreItemFoodValue`).
- Pistons: `canBlockBePushedByPiston`, `canBlockBePulledByPiston`, `canBePistonShoveled`, `onPrePistonMove`, `onPreBlockPlacedByPiston`, `onBrokenByPistonPush`, `adjustMetadataForPistonMove`, `getPistonShovelEjectDirection`, `canContainPistonPackingToFacing`. The piston block entity gets packing and shovelling (`attemptToPackItems`, `createPackedBlockOfTypeAtLocation`, `ejectStackOnShoveled`, `shoveledBlock`).
- Physics: `buoyancy` (floating items and blocks in water), `getMovementModifier` (grass and dirt 1.2, ice, sand, leaves slow differently), explosion resistance, redstone conduction (`isRedstoneConductor`, `canRedstoneConnectToSide`).
- Rendering and sounds (client): `renderBlock`, `renderBlockAsItem`, `renderBlockWithTexture`, `renderCrossHatch`, falling-block rendering, per-block step, place and break sound names, texture icons (`getIconByIndex`), colourizer hooks (mcpatcher style), EMI hiding (`hideFromEMI`), `modID` tagging. These can be dropped or redone with 1.20.1 models and sound events.
- Mod bookkeeping: `modID`, `setModID`, `getModId`.

### Specific blocks (read, names only unless noted)
- Terrain: `DirtBlock` (20 new members, convert with tools, shovel-only, cannot be picked by endermen), `GrassBlock` (39: spread and self-growth chance, sparse dirt top texture, graze), `MyceliumBlock` (26), `SandBlock`, `GravelBlock`, `ClayBlock`, `SnowBlock`, `StoneBlock` (26: stone type by metadata, conversion by tool level, explosion resistance, infested variants), `StoneBrickBlock`, `StoneSlabBlock`, `SlabBlock`, `WallBlock`, `SandstoneBlock`, `QuartzBlock`, `ObsidianBlock` (harvest level), `SoulSandBlock`, `IceBlock` (15: burns directly, melts, movement modifier), `CobwebBlock` (damage levels and conversion by a tool).
- Plants: `CropBlock`, `CarrotsBlock`, `StemBlock` (24), `NetherWartBlock`, `SugarCaneBlock` (saw drop, fluid flow), `TallPlantBlock`, `FlowerBlock`, `DeadBushBlock`, `MushroomPlantBlock`, `LilyPadBlock`, `VineBlock` (climbable, replaced by web spit), `PumpkinBlock`, `CocoaBlock`, `LeavesBlock`/`BaseLeavesBlock` (leaf checks, ash on burn, crush by falling entity), `LogBlock` (26: stump and chewed textures, convert to smouldering, chopping), `PlanksBlock` (burn time per wood type).
- Redstone and rail: `RedstoneWireBlock` (13, connection bit fields), `RedstoneTorchBlock`, `RepeaterBlock`, `ComparatorBlock`, `LeverBlock`, `DetectorRailBlock`, `AbstractRailBlock`, `RailBlock`, `PistonBlock` (27), `PistonExtensionBlock`, `PistonHeadBlock`, `TripwireBlock`, `TripwireHookBlock`, `DaylightDetectorBlock`, `DispenserBlock`, `HopperBlock`, `NoteBlock`.
- Doors and building: `DoorBlock` (sounds, bottom drop suppression, AI open), `TrapdoorBlock`, `FenceGateBlock` (breakable barricade), `ChestBlock`, `BookshelfBlock` (enchanting validity, drops), `CarpetBlock`, `GlassBlock`, `GlowstoneBlock`, `AbstractSignBlock`, `FlowerPotBlock`, `SkullBlock`, `BedBlock`, `CakeBlock` (eat state, slice eating), `TntBlock`, `HayBlock`, `JukeboxBlock` (28 new: disc tilt, power, eject, mechanical power input), `BeaconBlock` and `BeaconBlockEntity` (respawn cooldown, home beacon, pyramid level checks, beam speed, active effect).
- Fluids: `AbstractFluidBlock`, `FluidBlock`, `FlowingFluidBlock` (flow decay from custom sources).
- Portals and special: `NetherPortalBlock` (size limits, possession check chance), `EndPortalBlock`, `EndPortalFrameBlock`, `DragonEggBlock`, `MobSpawnerBlock` plus `SpawnerBlockEntityBehavior` and `MobSpawnerBlockEntity` (spawners can decay; spawn cap `MAX_MOB_SPAWN_COUNT`), `class_1464`.
- Block entities: `BlockEntity` (render and update distance), `ChestBlockEntity` (adjacent chest check), `EnderChestBlockEntity` (a local chest inventory in addition to the global one), `JukeboxBlockEntity`, `SkullBlockEntity` (rotation), `PistonBlockEntity`.
- Dispenser behaviours: 14 classes under `block/dispenser/` are patched. `TNTDispenserBehavior` now builds the primed TNT entity itself, using the dispenser's facing and a half-block offset (read); the other 13 were not read individually. (unknown)

## How it maps to 1.20.1

| BTW change | 1.20.1 route |
| --- | --- |
| Tool, harvest level, drop rules | Block tags, loot tables with conditions, `BlockEvent.BreakEvent`. Our own block classes for BTW blocks. |
| Hard points, mortar, falling, strata | Our own `Block` base class for BTW blocks plus a capability-free interface (`IBTWBlock`) that vanilla blocks do not implement. For vanilla blocks, add the behaviour through events and block tags. This is a lot of surface; the porting thread should decide the interface first. |
| Fire and burn properties | `FireBlock.setFlammable` via `FireBlock` registration events (`FireBlockEvent`), `getFlammability` on the block, burn time by event. |
| Turntable, saw, kiln, crucible, mechanical power, hopper filter | BTW's own block entities and recipes (E1, E2, E9); for vanilla blocks as inputs, recipes match by block tag. |
| Growth rules for crops and trees | `PlantType`/`canSustainPlant` (Forge) and `BonemealEvent`; random tick overrides in our own crop classes. Soil checks use block tags. |
| Pistons (shovel, pack, push rules) | A mixin on `PistonStructureResolver` and `PistonBaseBlock` is the only reliable way; or BTW's own piston block. Decision for the block port thread. (inferred) |
| Buoyancy | Entity tick event for `ItemEntity` and falling blocks; fluid tags for water. |
| Stepping, place and break sounds | `SoundType` per block, data in a table. |
| Rendering hooks | Block models JSON, `BlockEntityRenderer`, no vanilla patch. |
| Spawner decay | `BlockEntity` capability or a mixin on `BaseSpawner`. |
| Beacons (levels, home beacon, effects by region) | Our own beacon block entity or a mixin on `BeaconBlockEntity`; effects through a registry. |
| Dispenser behaviours | `DispenserBlock.registerBehavior` for items (public in 1.20.1); no patch needed. |

## Unknowns
- Block numbers and drops (E3).
- The non-TNT dispenser behaviours.
- How each vanilla block's override changes behaviour beyond the hook names (needs a body-by-body read for the numeric parts).

## Class accounting

Generated by `tools/vanilla_changes_tables.py` (do not edit between the markers).

<!-- BEGIN GENERATED TABLE -->
| Class (Yarn name) | Intermediary | Side | +fields | -fields | +methods | -methods | ~methods | Added hooks (BTW names, first 6) |
| --- | --- | --- | ---: | ---: | ---: | ---: | ---: | --- |
| `net/minecraft/block/AbstractFluidBlock` | `class_153` | CS | 2 | 0 | 15 | 0 | 31 | addFlowVectorAtTarget, getCanBlockBeIncinerated, getColor, getLight, getStackRetrievedByBlockDispenser, getTexture ... |
| `net/minecraft/block/AbstractPressurePlateBlock` | `class_1445` | S | 0 | 0 | 0 | 0 | 2 |  |
| `net/minecraft/block/AbstractRailBlock` | `class_1446` | CS | 0 | 0 | 5 | 2 | 16 | canRotateOnTurntable, getBlockBoundsFromPoolBasedOnState, renderBlock, rotateMetadataAroundYAxis, shouldRenderSide |
| `net/minecraft/block/AbstractRedstoneGateBlock` | `class_1449` | CS | 0 | 0 | 8 | 0 | 31 | canRotateOnTurntable, getTexture, renderBlock, rotateAroundJAxis, shouldRenderSide, triggersBuddy ... |
| `net/minecraft/block/AbstractSignBlock` | `class_184` | CS | 1 | 0 | 12 | 1 | 13 | doesBlockHopperEject, getBlockBoundsFromPoolBasedOnState, getPreventsFluidFlow, getRenderBoundingBox, getSignTexture, getTexture ... |
| `net/minecraft/block/BaseLeavesBlock` | `class_204` | CS | 1 | 0 | 9 | 0 | 3 | appendCollisionBoxes, canBeCrushedByFallingEntity, canPathThroughBlock, canSupportFallingBlocks, hasLargeCenterHardPointToFacing, isBreakableBarricade ... |
| `net/minecraft/block/BeaconBlock` | `class_1300` | CS | 1 | 0 | 4 | 0 | 8 | registerTextures, renderBlock, shouldRenderSide |
| `net/minecraft/block/BedBlock` | `class_109` | CS | 3 | 0 | 4 | 0 | 19 | getTexture, onDestroyedByFire, registerTextures |
| `net/minecraft/block/Block` | `class_197` | CS | 30 | 0 | 316 | 4 | 107 | adjustMetadataForPistonMove, adjustPathWeightOnNotBlocked, appendItemStacks, areAxesEffectiveOn, areHoesEffectiveOn, arePicksEffectiveOn ... |
| `net/minecraft/block/BookshelfBlock` | `class_110` | CS | 0 | 0 | 4 | 2 | 2 | dropComponentItemsOnBadBreak, getHarvestToolLevel, getTexture, isBookshelfValidForEnchanting |
| `net/minecraft/block/CactusBlock` | `class_115` | CS | 2 | 0 | 10 | 0 | 13 | canEndermenPickUpBlock, canStayNextToBlock, doEndermenIgnoreNeighbors, getRenderBoundingBox, getTexture, getWeightOnPathBlocked ... |
| `net/minecraft/block/CakeBlock` | `class_116` | CS | 5 | 0 | 14 | 2 | 16 | breakNaturally, eatCakeSliceLocal, getBlockBoundsFromPoolBasedOnState, getEatState, getRenderBoundingBox, getStackRetrievedByBlockDispenser ... |
| `net/minecraft/block/CarpetBlock` | `class_1596` | CS | 0 | 0 | 4 | 0 | 16 | appendItemStacks, getTexture, registerTextures, shouldRenderSide |
| `net/minecraft/block/CarrotsBlock` | `class_1301` | CS | 1 | 0 | 5 | 0 | 5 | getBaseGrowthChance, getStackRetrievedByBlockDispenser, getTexture, incrementGrowthLevel, registerTextures |
| `net/minecraft/block/ChestBlock` | `class_118` | CS | 0 | 0 | 10 | 1 | 21 | canRotateOnTurntable, canSilkHarvest, canSupportFallingBlocks, dropComponentItemsOnBadBreak, getBlockBoundsFromPoolBasedOnState, getHarvestToolLevel ... |
| `net/minecraft/block/ClayBlock` | `class_119` | CS | 0 | 0 | 5 | 1 | 2 | canBePistonShoveled, canTransmitRotationVerticallyOnTurntable, dropComponentItemsOnBadBreak, getBonusDrops |
| `net/minecraft/block/CobwebBlock` | `class_211` | CS | 1 | 0 | 12 | 0 | 8 | canConvertBlock, convertBlock, getDamageLevel, getEfficientToolLevel, getTexture, isEffectiveItemConversionTool ... |
| `net/minecraft/block/CocoaBlock` | `class_121` | CS | 1 | 0 | 10 | 0 | 19 | getBlockBoundsFromPoolBasedOnState, getRenderBoundingBox, getStackRetrievedByBlockDispenser, getTexture, onCreativeBonemealApplied, registerTextures ... |
| `net/minecraft/block/ComparatorBlock` | `class_1447` | CS | 0 | 0 | 3 | 0 | 23 | getTexture, renderBlock |
| `net/minecraft/block/CropBlock` | `class_122` | CS | 1 | 0 | 17 | 2 | 12 | attemptToGrow, canBeGrazedOn, canGrowOnBlock, canWeedsGrowInBlock, dropSeeds, getBaseGrowthChance ... |
| `net/minecraft/block/DaylightDetectorBlock` | `class_1448` | CS | 0 | 0 | 2 | 2 | 11 | getTexture, registerTextures |
| `net/minecraft/block/DeadBushBlock` | `class_123` | CS | 2 | 0 | 4 | 1 | 3 | canBeGrazedOn, canGrowOnBlock, canSpitWebReplaceBlock, isReplaceableVegetation |
| `net/minecraft/block/DetectorRailBlock` | `class_124` | CS | 1 | 0 | 8 | 0 | 13 | getTexture, isOn, isOnFromMetadata, registerTextures, setIsOn, setIsOnInMetadata ... |
| `net/minecraft/block/DirtBlock` | `class_127` | CS | 0 | 0 | 20 | 0 | 1 | canBePistonShoveled, canConvertBlock, canEndermenPickUpBlock, canReedsGrowOnBlock, canSaplingsGrowOnBlock, canWildVegetationGrowOnBlock ... |
| `net/minecraft/block/DispenserBlock` | `class_128` | CS | 3 | 0 | 5 | 1 | 17 | getDispenserFacing, getFacing, getTexture, registerTextures, setFacing |
| `net/minecraft/block/DoorBlock` | `class_129` | CS | 4 | 0 | 16 | 0 | 25 | getBlockBoundsFromPoolBasedOnState, getCanBlockBeIncinerated, getPreventsFluidFlow, getRenderBoundingBox, getTexture, isBottomDoorPart ... |
| `net/minecraft/block/DragonEggBlock` | `class_130` | CS | 0 | 0 | 4 | 4 | 10 | onBlockDestroyedLandingFromFall, renderBlock, shouldRenderSide |
| `net/minecraft/block/EndPortalBlock` | `class_194` | CS | 0 | 0 | 8 | 1 | 13 | canWitherDestroyBlock, getStackRetrievedByBlockDispenser, onTick, registerTextures, renderBlock, shouldRenderSide ... |
| `net/minecraft/block/EndPortalFrameBlock` | `class_195` | CS | 2 | 0 | 10 | 1 | 12 | canWitherDestroyBlock, getEyeTexture, getPistonInteractionType, getStackRetrievedByBlockDispenser, getTexture, registerTextures ... |
| `net/minecraft/block/FacingBlock` | `class_126` | CS | 0 | 0 | 1 | 0 | 2 | rotateMetadataAroundYAxis |
| `net/minecraft/block/FenceGateBlock` | `class_135` | CS | 0 | 0 | 14 | 2 | 13 | canPathThroughBlock, dropComponentItemsOnBadBreak, getBlockBoundsFromPoolBasedOnState, getHarvestToolLevel, getTexture, getWeightOnPathBlocked ... |
| `net/minecraft/block/FireBlock` | `class_137` | CS | 2 | 0 | 25 | 3 | 21 | canBlockBeDestroyedByFire, canFireReplaceBlock, checkForFireSpreadAndDestructionToOneBlockLocation, checkForFireSpreadFromLocation, checkForFireSpreadToOneBlockLocation, checkForSmoulderingSpreadFromLocation ... |
| `net/minecraft/block/FlowerBlock` | `class_112` | CS | 0 | 0 | 1 | 2 | 10 | canBeGrazedOn |
| `net/minecraft/block/FlowerPotBlock` | `class_1303` | CS | 3 | 0 | 8 | 1 | 14 | canGroundCoverRestOnBlock, getMetadataForItemStack, getPlantStackForMetadata, groundCoverRestingOnVisualOffset, isFlowerPot, renderBlock ... |
| `net/minecraft/block/FlowingFluidBlock` | `class_154` | CS | 0 | 0 | 2 | 0 | 12 | getSmallestFlowDecayFromCustomSources, onNeighborUpdate |
| `net/minecraft/block/FluidBlock` | `class_155` | CS | 0 | 0 | 0 | 0 | 6 |  |
| `net/minecraft/block/GlassBlock` | `class_140` | CS | 0 | 0 | 5 | 0 | 6 | canRotateOnTurntable, canTransmitRotationHorizontallyOnTurntable, canTransmitRotationVerticallyOnTurntable, hasLargeCenterHardPointToFacing |
| `net/minecraft/block/GlowstoneBlock` | `class_152` | CS | 0 | 0 | 3 | 0 | 4 | hasLargeCenterHardPointToFacing, shouldRenderNeighborFullFaceSide, shouldRenderSide |
| `net/minecraft/block/GrassBlock` | `class_141` | CS | 12 | 0 | 39 | 1 | 9 | attempToSpreadGrassToLocation, canBeGrazedOn, canBePistonShoveled, canConvertBlock, canEndermenPickUpBlock, canGrassSpreadFromLocation ... |
| `net/minecraft/block/GravelBlock` | `class_142` | CS | 0 | 0 | 5 | 0 | 2 | canBePistonShoveled, canEndermenPickUpBlock, dropComponentItemsOnBadBreak, isBreakableBarricade, onBlockDestroyedWithImproperTool |
| `net/minecraft/block/HayBlock` | `class_1592` | CS | 0 | 0 | 5 | 0 | 4 | c, canBePistonShoveled, canMobsSpawnOn, registerTextures, renderBlock |
| `net/minecraft/block/HopperBlock` | `class_1452` | CS | 3 | 0 | 5 | 0 | 24 | getTexture, registerTextures, shouldRenderSide |
| `net/minecraft/block/IceBlock` | `class_148` | CS | 0 | 0 | 15 | 1 | 6 | breakNaturally, getCanBeSetOnFireDirectly, getCanBeSetOnFireDirectlyByItem, getChanceOfFireSpreadingDirectlyTo, getMovementModifier, getStackRetrievedByBlockDispenser ... |
| `net/minecraft/block/JukeboxBlock` | `class_175` | CS | 5 | 0 | 28 | 2 | 9 | breakNaturally, breakPowerSourceThatOpposePoweredFacing, canInputAxlePowerToFacing, canInputMechanicalPower, canOutputMechanicalPower, ejectRecord ... |
| `net/minecraft/block/LeavesBlock` | `class_150` | CS | 6 | 0 | 17 | 2 | 17 | appendItemStacks, canGroundCoverRestOnBlock, canMobsSpawnOn, generateAshOnBurn, getColor, getMovementModifier ... |
| `net/minecraft/block/LeverBlock` | `class_151` | CS | 0 | 0 | 8 | 1 | 17 | canGroundCoverRestOnBlock, canRotateAroundBlockOnTurntableToFacing, getBlockBoundsFromPoolBasedOnState, getFacing, groundCoverRestingOnVisualOffset, onRotatedAroundBlockOnTurntableToFacing ... |
| `net/minecraft/block/LilyPadBlock` | `class_210` | CS | 0 | 0 | 7 | 1 | 8 | canBlocksBePlacedAgainstThisBlock, canGroundCoverRestOnBlock, canGrowOnBlock, getColor, getTint, renderBlock |
| `net/minecraft/block/LogBlock` | `class_206` | CS | 5 | 2 | 26 | 0 | 9 | appendItemStacks, c, canConvertBlock, canEndermenPickUpBlock, canSupportLeaves, convertBlock ... |
| `net/minecraft/block/MobSpawnerBlock` | `class_159` | CS | 1 | 0 | 5 | 0 | 7 | getPistonInteractionType, getStackRetrievedByBlockDispenser, registerTextures |
| `net/minecraft/block/MushroomPlantBlock` | `class_160` | CS | 0 | 0 | 4 | 1 | 5 | canBeCrushedByFallingEntity, canGrowOnBlock, onCreativeBonemealApplied |
| `net/minecraft/block/MyceliumBlock` | `class_162` | CS | 4 | 2 | 26 | 0 | 7 | attempToSpreadMyceliumToLocation, canBeGrazedOn, canBePistonShoveled, canConvertBlock, canEndermenPickUpBlock, canMobsSpawnOn ... |
| `net/minecraft/block/NetherPortalBlock` | `class_169` | CS | 6 | 0 | 6 | 1 | 13 | getBlockBoundsFromPoolBasedOnState, getStackRetrievedByBlockDispenser, shouldRenderSide, spawnParticles |
| `net/minecraft/block/NetherWartBlock` | `class_163` | CS | 1 | 0 | 6 | 1 | 10 | attemptToAffectBlockWithSoul, canGrowOnBlock, getTexture, registerTextures, renderBlock |
| `net/minecraft/block/NoteBlock` | `class_161` | CS | 0 | 0 | 1 | 0 | 6 | isIncineratedInCrucible |
| `net/minecraft/block/ObsidianBlock` | `class_167` | CS | 0 | 0 | 2 | 2 | 1 | getHarvestToolLevel, getPistonInteractionType |
| `net/minecraft/block/PistonBlock` | `class_227` | CS | 4 | 0 | 27 | 2 | 24 | canBlockBePushedByPiston, canContainPistonPackingToFacing, canRotateOnTurntable, canShovelEjectToFacing, canSupportFallingBlocks, canTransmitRotationHorizontallyOnTurntable ... |
| `net/minecraft/block/PistonExtensionBlock` | `class_229` | CS | 0 | 0 | 9 | 1 | 19 | appendCollisionBoxes, canSupportFallingBlocks, getBlockBoundsFromPoolBasedOnState, getShoveledTileEntity, getStackRetrievedByBlockDispenser, isPistonMovingThroughPosition ... |
| `net/minecraft/block/PistonHeadBlock` | `class_228` | CS | 1 | 0 | 13 | 0 | 18 | canContainPistonPackingToFacing, canSupportFallingBlocks, getAsPistonMovingBoundingBox, getBlockBoundsFromPoolBasedOnState, getStackRetrievedByBlockDispenser, getTexture ... |
| `net/minecraft/block/PlanksBlock` | `class_213` | CS | 3 | 1 | 7 | 0 | 6 | appendItemStacks, dropComponentItemsOnBadBreak, getFurnaceBurnTime, getFurnaceBurnTimeByWoodType, getHarvestToolLevel, getTexture ... |
| `net/minecraft/block/PumpkinBlock` | `class_172` | CS | 2 | 0 | 7 | 1 | 5 | canBeGrazedOn, getTexture, isBreakableBarricade, registerTextures, rotateMetadataAroundYAxis |
| `net/minecraft/block/QuartzBlock` | `class_1455` | CS | 8 | 0 | 4 | 0 | 8 | appendItemStacks, getTexture, registerTextures, renderBlock |
| `net/minecraft/block/RailBlock` | `class_173` | CS | 1 | 0 | 2 | 0 | 4 | getTexture, registerTextures |
| `net/minecraft/block/RedstoneLampBlock` | `class_179` | CS | 0 | 0 | 1 | 0 | 6 |  |
| `net/minecraft/block/RedstoneOreBlock` | `class_178` | S | 0 | 0 | 0 | 0 | 1 |  |
| `net/minecraft/block/RedstoneTorchBlock` | `class_164` | CS | 0 | 0 | 4 | 1 | 14 | isIndirectlyPoweredLocal, spawnParticles, triggersBuddy |
| `net/minecraft/block/RedstoneWireBlock` | `class_177` | CS | 9 | 0 | 13 | 1 | 23 | canGroundCoverRestOnBlock, canRedstoneConnectToSide, getConnectingSides, getIconByIndex, getTint, groundCoverRestingOnVisualOffset ... |
| `net/minecraft/block/RepeaterBlock` | `class_125` | CS | 0 | 0 | 5 | 0 | 12 | canRedstoneConnectToSide, renderBlock, spawnParticles |
| `net/minecraft/block/SandBlock` | `class_182` | CS | 0 | 1 | 7 | 9 | 1 | canBePistonShoveled, canCactusGrowOnBlock, canEndermenPickUpBlock, canReedsGrowOnBlock, dropComponentItemsOnBadBreak, getMovementModifier ... |
| `net/minecraft/block/SandstoneBlock` | `class_181` | CS | 3 | 0 | 8 | 0 | 5 | appendItemStacks, doesItemRenderAsBlock, dropComponentItemsOnBadBreak, getHarvestToolLevel, getTexture, registerTextures ... |
| `net/minecraft/block/SkullBlock` | `class_1305` | CS | 0 | 0 | 10 | 3 | 17 | canRotateOnTurntable, getBlockBoundsFromPoolBasedOnState, getStackRetrievedByBlockDispenser, getTexture, isBlockRestingOnThatBelow, registerTextures ... |
| `net/minecraft/block/SlabBlock` | `class_143` | CS | 0 | 0 | 14 | 3 | 10 | canGroundCoverRestOnBlock, canMobsSpawnOn, getBlockBoundsFromPoolBasedOnState, getIsUpsideDown, groundCoverRestingOnVisualOffset, hasLargeCenterHardPointToFacing ... |
| `net/minecraft/block/SnowBlock` | `class_186` | CS | 0 | 0 | 1 | 0 | 4 | canBePistonShoveled |
| `net/minecraft/block/SoulSandBlock` | `class_145` | CS | 1 | 0 | 7 | 0 | 3 | canNetherWartGrowOnBlock, doesItemRenderAsBlock, dropComponentItemsOnBadBreak, getHopperFilterIcon, registerTextures, renderBlock ... |
| `net/minecraft/block/StemBlock` | `class_189` | CS | 4 | 0 | 24 | 4 | 13 | canBeGrazedOn, canGrowFruitAt, canGrowOnBlock, canThisPlantGrowOnThisBlockID, canWeedsGrowInBlock, checkForGrowth ... |
| `net/minecraft/block/StoneBlock` | `class_192` | CS | 1 | 0 | 26 | 0 | 2 | appendItemStacks, canConvertBlock, convertBlock, dropComponentItemsOnBadBreak, getBlockIDOnInfest, getConversionLevelForTool ... |
| `net/minecraft/block/StoneBrickBlock` | `class_185` | CS | 3 | 1 | 13 | 0 | 6 | appendItemStacks, getBlockIDOnInfest, getStoneType, getStrata, getTexture, hasMortar ... |
| `net/minecraft/block/StoneSlabBlock` | `class_191` | CS | 9 | 0 | 14 | 0 | 7 | appendItemStacks, canMobsSpawnOn, dropComponentItemsOnBadBreak, getBlockType, getHarvestToolLevel, getStepSoundInternal ... |
| `net/minecraft/block/SugarCaneBlock` | `class_180` | CS | 2 | 0 | 7 | 0 | 12 | canBeGrazedOn, doesBlockDropAsItemOnSaw, getPreventsFluidFlow, onEntityCollision, renderBlock |
| `net/minecraft/block/TallPlantBlock` | `class_193` | CS | 2 | 0 | 16 | 0 | 11 | appendItemStacks, canBeGrazedOn, canSpitWebReplaceBlock, doOffset, getColor, getHerbivoreItemFoodValue ... |
| `net/minecraft/block/TntBlock` | `class_201` | CS | 2 | 0 | 3 | 0 | 12 | getTexture, onDestroyedByFire, registerTextures |
| `net/minecraft/block/TorchBlock` | `class_203` | S | 0 | 0 | 0 | 0 | 1 |  |
| `net/minecraft/block/TrapdoorBlock` | `class_205` | CS | 4 | 0 | 16 | 6 | 13 | canPathThroughBlock, dropComponentItemsOnBadBreak, getBlockBoundsFromPoolBasedOnState, getCanGrassGrowUnderBlock, getHarvestToolLevel, getHopperFilterIcon ... |
| `net/minecraft/block/TripwireBlock` | `class_208` | CS | 0 | 0 | 6 | 1 | 18 | getBlockBoundsFromPoolBasedOnState, renderBlock, shouldRenderSide |
| `net/minecraft/block/TripwireHookBlock` | `class_207` | CS | 0 | 0 | 3 | 1 | 20 | getBlockBoundsFromPoolBasedOnState, renderBlock, shouldRenderSide |
| `net/minecraft/block/VineBlock` | `class_209` | CS | 0 | 0 | 11 | 0 | 19 | canSpitWebReplaceBlock, getBlockBoundsFromPoolBasedOnState, getColor, getStackRetrievedByBlockDispenser, getTint, isBlockClimbable ... |
| `net/minecraft/block/WallBlock` | `class_1307` | CS | 0 | 0 | 26 | 0 | 13 | appendCollisionBoxes, appendItemStacks, canConnectToBlockToFacing, canGroundCoverRestOnBlock, getBlockBoundsFromPoolBasedOnState, getStepSoundInternal ... |
| `net/minecraft/block/dispenser/ArmorDispenserBehavior` | `class_1583` | CS | 0 | 0 | 0 | 1 | 1 |  |
| `net/minecraft/block/dispenser/BoatDispenserBehavior` | `class_1372` | CS | 0 | 0 | 0 | 2 | 1 |  |
| `net/minecraft/block/dispenser/BucketDispenserBehavior` | `class_1374` | CS | 0 | 0 | 0 | 1 | 1 |  |
| `net/minecraft/block/dispenser/DyeDispenserBehavior` | `class_1543` | CS | 0 | 0 | 0 | 2 | 1 |  |
| `net/minecraft/block/dispenser/FireballDispenserBehavior` | `class_1382` | CS | 0 | 0 | 0 | 0 | 3 |  |
| `net/minecraft/block/dispenser/FireworksDispenserBehavior` | `class_1381` | CS | 0 | 0 | 0 | 0 | 3 |  |
| `net/minecraft/block/dispenser/FlintAndStillDispenserBehavior` | `class_1542` | CS | 0 | 0 | 0 | 2 | 1 |  |
| `net/minecraft/block/dispenser/FluidDispenserBehavior` | `class_1373` | CS | 0 | 0 | 0 | 1 | 1 |  |
| `net/minecraft/block/dispenser/ItemDispenserBehavior` | `class_1338` | CS | 0 | 0 | 0 | 0 | 7 |  |
| `net/minecraft/block/dispenser/MinecartDispenserBehavior` | `class_1383` | CS | 0 | 0 | 0 | 2 | 1 |  |
| `net/minecraft/block/dispenser/PotionDispenserBehavior` | `class_1378` | CS | 0 | 0 | 0 | 0 | 2 |  |
| `net/minecraft/block/dispenser/ProjectileDispenserBehavior` | `class_1370` | CS | 0 | 0 | 0 | 0 | 5 |  |
| `net/minecraft/block/dispenser/SpawnEggDispenserBehavior` | `class_1380` | CS | 0 | 0 | 0 | 0 | 2 |  |
| `net/minecraft/block/dispenser/TNTDispenserBehavior` | `class_1544` | CS | 0 | 0 | 0 | 0 | 2 |  |
| `net/minecraft/block/entity/BeaconBlockEntity` | `class_1308` | CS | 10 | 0 | 14 | 2 | 27 | canBeaconSeeSky, getActiveEffect, getBeamSpeed, getSquaredRenderDistance, getUpdateOffset, isHomeBeacon ... |
| `net/minecraft/block/entity/BlockEntity` | `class_226` | CS | 0 | 0 | 2 | 0 | 22 | getSquaredDistance, getSquaredRenderDistance |
| `net/minecraft/block/entity/ChestBlockEntity` | `class_216` | CS | 0 | 0 | 4 | 0 | 25 | clearContents, isAdjacentChest, validateNeighborConnection |
| `net/minecraft/block/entity/DaylightDetectorBlockEntity` | `class_1460` | CS | 0 | 0 | 0 | 0 | 2 |  |
| `net/minecraft/block/entity/EnderChestBlockEntity` | `class_220` | CS | 1 | 0 | 3 | 0 | 7 | fromNbt, getLocalEnderChestInventory, toNbt |
| `net/minecraft/block/entity/JukeboxBlockEntity` | `class_176` | CS | 0 | 0 | 5 | 0 | 5 | canInputOutput, canInsertDiskFromTop, ejectDisk, ejectDiskFromSide |
| `net/minecraft/block/entity/MobSpawnerBlockEntity` | `class_222` | CS | 0 | 0 | 1 | 0 | 7 | isDecayed |
| `net/minecraft/block/entity/PistonBlockEntity` | `class_230` | CS | 4 | 0 | 25 | 0 | 16 | attemptToPackItems, countItemsOfTypeInList, createPackedBlockOfTypeAtLocation, destroyAndDropIfShoveled, ejectStackOnShoveled, getCollisionIgnoreDirection ... |
| `net/minecraft/block/entity/SkullBlockEntity` | `class_1311` | CS | 0 | 0 | 2 | 0 | 9 | getRotation, getSkullRotationServerSafe |
| `net/minecraft/block/entity/SpawnerBlockEntityBehavior` | `class_1586` | CS | 2 | 0 | 3 | 0 | 13 | hasReachedSpawnCap, onDecay |
| `net/minecraft/block/entity/class_1464` | `class_1464` | CS | 0 | 0 | 1 | 0 | 7 | onDecay |
<!-- END GENERATED TABLE -->
