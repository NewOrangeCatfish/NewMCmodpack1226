# Vanilla changes: world, dimensions, generation, structures, saves

Area: `world/` (World, chunks, biomes, generators, features, carvers, level data), `structure/` (villages, strongholds, mineshafts, temples, Nether fortress and every piece class), `block/material/`, and the portal teleporter. Own words, from the patch metadata and new method bodies (read). See [README.md](README.md) for the tags. Ore counts, tree rules and world-gen numbers are extraction package E6 (`data/worldgen.json`), not recorded here.

## What BTW changes

### `World` and level data (read)
- `World` gets 91 new members and 192 changed ones. New ideas: an active-chunk map separate from loaded chunks (`activeChunksCoordsList`, `addToActiveChunkMap`, `LOADED_CHUNKS_UPDATE_RANGE`), ambient beacon effects at a position (`getAmbientBeaconEffectAtLocation`, `BeaconEffectHandler`, `AmbientBeaconEffect`), lightning rules (`canLightningStrikeAtPos`), `canBlockSuffocateEntity`, a difficulty parameter reader (`getDifficultyParameter`, used all over [hunger.md](hunger.md) and [mobs.md](mobs.md)), an add-on loading hook (`AddonHandler.initializeMods`), and a `mouseOverRayTrace` used by blocks with custom hit boxes. (read names; purposes inferred)
- `ServerWorld` gets a chunk tracker and a "check chunks for unload" list around spawn (`addChunkToCheckForUnloadList`, `checkChunksToUnloadList`), a data-sync manager, and a no-players tick counter. `ServerChunkProvider` keeps a spawn chunk set, safe load and save methods and `unloadChunksIfNotNearSpawn`.
- `LevelProperties` stores BTW data: a global ender chest inventory (all players share one), a `DataStorage` for per-world data entries (`getData`/`setData`, `saveModInfoToNBT`, `loadModInfoFromNBT`), difficulty, locked difficulty, hardcore flag. `LevelInfo` carries the difficulty and whether it is locked (`BTWDifficulties.DIFFICULTY_LOCKED`, `HOSTILE_LOCKED`, `STANDARD`). The save handlers (`SaveHandler`, `WorldSaveHandler`, `EmptySaveHandler`, `AnvilLevelStorage`, `LevelStorage`) add `loadModSpecificData`/`saveModSpecificData`, a level list and rename support. `GameRuleManager` adds debug-menu access levels (`DISABLED`, `CREATIVE_ONLY`, `PUBLIC`, `EXTENDED_DEBUG_ACCESS`).
- Dimensions: `Dimension` gets fog, cloud height, background colour, void fog hooks; the End dimension and the Nether set them; `TheNetherDimension` reads `ShouldNetherHaveGloom` (see hunger). `LayeredBiomeSource` receives the difficulty (`BTWDifficulties.STANDARD` appears), so biome layout can depend on difficulty. (read)

### Terrain, strata and ores (read)
- `SurfaceChunkGenerator` adds `generateStrata`, `generateTerrain`, `replaceBlocksForBiome`, extra brown mushrooms, and `btwPostProcessChunk`; the four structure getters (mineshaft, village, scattered features, stronghold) are exposed. Strata means stone layers by depth (inferred from the infested block names `infestedDeepStrataStone`, `infestedMidStrataStone` in biome code). `Block.hasStrata`, `getMetadataConversionForStrataLevel` exist (see [blocks.md](blocks.md)).
- `Nether`, `End` and `Flat` chunk generators have BTW terrain and biome replace hooks; flat worlds can still make witch huts and temples (`generateWitchHut`, `generateJungleTemple`, `generateDesertTemple`). The Nether gets its fortress generator from BTW (`NetherBridgeMapGen`).
- Caves and ravines: the three carvers are rewritten (`generateCaveNode`, `generateLargeCaveNode`, `generateRavine`, `recursiveGenerate`).
- `BiomeDecorator`: `genModdedOre`, diamond generation only when exposed to air (`diamondGenAirExposed`), a forkable random (`forkedRand`), add-on decoration hook (`AddonHandler.decorateWorld`). `OreFeature` gains an "air exposure" ratio (`isBlockExposedToAir`, `setNeedsAirExposure`) and `shouldSpawnOreBlock`.
- Biomes: top and filler blocks with metadata, sky, grass and foliage colour methods, rain and snow checks (`canRainInBiome`, `canSnowAt`, `canLightningStrikeInBiome`), slimes on the surface (`canSlimesSpawnOnSurface`, swamp), desert lightning rule, jungle extra reeds, extreme hills add silverfish blocks and emeralds. Biome lists drive sugarcane and pumpkin placement (`validBiomeList`, `addBiomeToGenerator`); a class `class_3` keeps desert, jungle and swamp biome lists.
- Features: giant trees can place a stump (`attemptToPlaceStump`), dungeons filter loot by depth (`MIDDLE_LOOT_DEPTH`, `DEEPEST_LOOT_DEPTH`), desert wells get a loot basket, pumpkins use fresh and carved pumpkin blocks within a hardcore-spawn radius. Many small features (lakes, springs, flowers, lily pads, vines, glowstone) are patched with unspecified rule changes (member lists only: (unknown) what each does).

### Structures (read)
- Every structure start gets `getCheckRange` and `getSpawnStructureAtCoords`; the base `StructureFeature` gets `recursiveGenerate` and `callGetSpawnStructureAtCoords`. `StructurePiece` gets `damageContainerItems`, `generateStructureContainerContents`, `getMetadataTwistedWithGen` and uses BTW blocks: chest, idle loose oven, wooden door, finite unlit torch, ladder, hamper, wicker basket, soulforge, farmland, loose dirt, carrot and wheat crops, infested stone brick.
- Villages: `class_50` (village start) stores crop choice (`primaryCropBlockID`, `secondaryCropBlockID`, `VillageSecondaryCropChance`), an abandonment level and desert-biome list; most village pieces change which blocks they place (finite torches, BTW doors, ladders). Temples keep a looted-radius check with the hardcore spawn code (`HardcoreSpawnUtils.isInLootedTempleRadius`) and get loot lists (`lootListArray`, `lootedLootListArray`); the witch hut piece spawns extra witches and a loot basket (`spawnAdditionalWitches`, `addLootBasket`). Strongholds, mineshafts and the Nether fortress change chest content and block types.
- `Material`: new flags `blocksEndermenPickup`, `breaksSaw`, `canMobsSpawnOn`, `canNetherMobsSpawnOn`, `axesEfficientOn`, `axesTreatAsVegetation` (see [mining.md](mining.md)).
- `Explosion`: secondary explosions queued and run later (`addSecondaryExplosionNoFX`, `performSecondaryExplosions`, `suppressFX`). `PortalTeleporter` (server only) has two changed methods; what changed was not read. (unknown)
- Chunk storage: `RegionFileFormat` gets a lock (`syncLock`), `ThreadedAnvilChunkStorage` is lightly changed. (read: names)

## How it maps to 1.20.1

| BTW change | 1.20.1 route |
| --- | --- |
| Per-world difficulty parameters and locked difficulty | World `SavedData` plus a config file; no mixin on `LevelData` needed. |
| Global ender chest and `DataStorage` per world | `SavedData` on the overworld (`DimensionDataStorage`), with a capability for access. |
| Strata (3 stone layers) | New block types plus a `ConfiguredFeature`/`PlacedFeature` ore setup and a **replacement of the terrain stone block per depth**. Strata is the hardest part for vanilla compatibility; options are a noise-router based `SurfaceRules` rule (data pack) or a world-gen mixin. Decision for the world-gen port thread. (inferred) |
| Ores exposed to air rule, diamond rules | Our own `Feature` subclasses; placement via data-pack JSON (`placed_feature`, `biome_modifier`). |
| Biome rules (grass colours, lightning, slime surface) | Biome JSON and `BiomeSpecialEffects` for colours; lightning and slime rules by events. |
| Structures (village, temple, fortress changes) | Data-pack structures (`structure`, `structure_set`, template pools) plus processors; BTW blocks swapped in with `StructureProcessor`. Loot via loot tables. |
| Caves and ravines | `CarverConfiguration` JSON in the biome, own `WorldCarver` class if the shape changes. |
| Nether and End terrain | `NoiseGeneratorSettings` JSON for the dimension, or our own `ChunkGenerator`. |
| Dimension fog and cloud rules | `DimensionSpecialEffects` (client) and dimension type JSON. |
| Active-chunk map, unload logic | Not needed in 1.20.1 (ticket system); drop unless a feature depends on it. |
| `Material` flags | Block tags and `BlockBehaviour.Properties` (1.20 has no materials). Flags like `breaksSaw` become tags. |
| Secondary explosions | `ExplosionEvent.Detonate` plus a delayed task queue. |
| Save hooks | `LevelEvent.Save/Load`, `SavedData` per feature. |

## Unknowns
- World-gen numbers (E6): ore counts, strata heights, tree and structure frequencies.
- What the many lightly patched features change; each needs a body read in the E6 thread.
- Which patched structure piece is which: the pieces have only intermediary names in Yarn 1.6.4 (see the table).

## Class accounting

Generated by `tools/vanilla_changes_tables.py` (do not edit between the markers).

<!-- BEGIN GENERATED TABLE -->
| Class (Yarn name) | Intermediary | Side | +fields | -fields | +methods | -methods | ~methods | Added hooks (BTW names, first 6) |
| --- | --- | --- | ---: | ---: | ---: | ---: | ---: | --- |
| `net/minecraft/block/material/Material` | `class_63` | CS | 6 | 0 | 11 | 0 | 19 | blocksEndermenPickup, breaksSaw, getAxesEfficientOn, getAxesTreatAsVegetation, getMobsCanSpawnOn, setAxesEfficientOn ... |
| `net/minecraft/block/material/MaterialColor` | `class_65` | CS | 1 | 0 | 0 | 0 | 2 |  |
| `net/minecraft/structure/MineshaftStructure` | `class_1252` | CS | 0 | 0 | 2 | 0 | 5 | getCheckRange, getSpawnStructureAtCoords |
| `net/minecraft/structure/NetherFortressStructure` | `class_1259` | CS | 0 | 0 | 2 | 0 | 5 | getCheckRange, getSpawnStructureAtCoords |
| `net/minecraft/structure/StrongholdStructure` | `class_9` | CS | 0 | 0 | 2 | 0 | 6 | getCheckRange, getSpawnStructureAtCoords |
| `net/minecraft/structure/StructureFeature` | `class_33` | CS | 0 | 0 | 4 | 1 | 9 | callGetSpawnStructureAtCoords, getCheckRange, getSpawnStructureAtCoords, recursiveGenerate |
| `net/minecraft/structure/StructurePiece` | `class_34` | CS | 0 | 0 | 3 | 0 | 28 | damageContainerItems, generateStructureContainerContents, getMetadataTwistedWithGen |
| `net/minecraft/structure/TempleStructure` | `class_1279` | CS | 0 | 0 | 2 | 0 | 7 | getCheckRange, getSpawnStructureAtCoords |
| `net/minecraft/structure/VillageStructure` | `class_37` | CS | 0 | 0 | 2 | 0 | 5 | getCheckRange, getSpawnStructureAtCoords |
| `net/minecraft/structure/class_1254` | `class_1254` | CS | 0 | 0 | 2 | 0 | 8 | filterChestMinecartContents |
| `net/minecraft/structure/class_1266` | `class_1266` | CS | 1 | 0 | 2 | 0 | 5 | deserialize, serialize |
| `net/minecraft/structure/class_1267` | `class_1267` | CS | 0 | 0 | 0 | 0 | 5 |  |
| `net/minecraft/structure/class_1269` | `class_1269` | CS | 0 | 0 | 0 | 0 | 7 |  |
| `net/minecraft/structure/class_1271` | `class_1271` | CS | 0 | 0 | 0 | 0 | 7 |  |
| `net/minecraft/structure/class_1274` | `class_1274` | CS | 0 | 0 | 0 | 0 | 12 |  |
| `net/minecraft/structure/class_1284` | `class_1284` | CS | 2 | 0 | 4 | 0 | 5 | addLootBasket, initContentsArray, spawnAdditionalWitches |
| `net/minecraft/structure/class_19` | `class_19` | CS | 0 | 0 | 0 | 0 | 6 |  |
| `net/minecraft/structure/class_24` | `class_24` | CS | 0 | 0 | 0 | 0 | 7 |  |
| `net/minecraft/structure/class_25` | `class_25` | CS | 0 | 0 | 0 | 0 | 3 |  |
| `net/minecraft/structure/class_40` | `class_40` | CS | 0 | 0 | 0 | 0 | 5 |  |
| `net/minecraft/structure/class_41` | `class_41` | CS | 1 | 4 | 0 | 0 | 7 |  |
| `net/minecraft/structure/class_42` | `class_42` | CS | 1 | 2 | 0 | 0 | 7 |  |
| `net/minecraft/structure/class_43` | `class_43` | CS | 0 | 0 | 0 | 0 | 4 |  |
| `net/minecraft/structure/class_45` | `class_45` | CS | 0 | 0 | 0 | 0 | 5 |  |
| `net/minecraft/structure/class_46` | `class_46` | CS | 0 | 0 | 0 | 0 | 6 |  |
| `net/minecraft/structure/class_47` | `class_47` | CS | 0 | 0 | 0 | 0 | 6 |  |
| `net/minecraft/structure/class_48` | `class_48` | CS | 0 | 0 | 0 | 0 | 5 |  |
| `net/minecraft/structure/class_49` | `class_49` | CS | 0 | 0 | 0 | 0 | 8 |  |
| `net/minecraft/structure/class_5` | `class_5` | CS | 2 | 1 | 0 | 0 | 6 |  |
| `net/minecraft/structure/class_50` | `class_50` | CS | 5 | 1 | 9 | 0 | 3 | addDesertBiome, checkIfModSpecificDataRequiresInit, getAbandonmentLevel, getPrimaryCropBlockID, getSecondaryCropBlockID, initializeModSpecificData ... |
| `net/minecraft/structure/class_52` | `class_52` | CS | 0 | 0 | 0 | 0 | 4 |  |
| `net/minecraft/structure/class_53` | `class_53` | CS | 1 | 0 | 0 | 0 | 15 |  |
| `net/minecraft/structure/class_56` | `class_56` | CS | 0 | 0 | 0 | 0 | 4 |  |
| `net/minecraft/structure/class_6` | `class_6` | CS | 2 | 3 | 1 | 0 | 6 | fillVesselWithExperience |
| `net/minecraft/world/BlockView` | `class_1158` | CS | 0 | 0 | 10 | 0 | 0 | editClass, getBiome, getBrightness, getLightmapCoordinates, getMaxBuildHeight, isAir ... |
| `net/minecraft/world/DemoServerWorld` | `class_787` | CS | 0 | 0 | 0 | 0 | 2 |  |
| `net/minecraft/world/EmptySaveHandler` | `class_104` | C | 0 | 0 | 3 | 1 | 9 | getSaveHandler, loadModSpecificData, saveModSpecificData |
| `net/minecraft/world/GameRuleManager` | `class_1439` | CS | 5 | 0 | 3 | 0 | 9 | getGameRuleIntValue |
| `net/minecraft/world/LayeredBiomeSource` | `class_1175` | CS | 1 | 0 | 2 | 0 | 14 | getDifficulty |
| `net/minecraft/world/SaveHandler` | `class_101` | CS | 0 | 0 | 3 | 1 | 0 | getSaveHandler, loadModSpecificData, saveModSpecificData |
| `net/minecraft/world/World` | `class_1150` | CS | 7 | 2 | 91 | 12 | 192 | SetBlockMetadataWithNotify, addAreaAroundChunkToActiveChunkMap, addDetailsToCrashReport, addEntityToActiveChunkMap, addFireworkParticle, addToActiveChunkMap ... |
| `net/minecraft/world/WorldSaveHandler` | `class_98` | CS | 0 | 0 | 4 | 1 | 15 | getDimensionDirectory, getSaveHandler, loadModSpecificData, saveModSpecificData |
| `net/minecraft/world/biome/BeachBiome` | `class_1169` | CS | 0 | 0 | 0 | 0 | 1 |  |
| `net/minecraft/world/biome/Biome` | `class_1170` | CS | 4 | 2 | 8 | 1 | 24 | canLightningStrikeInBiome, canRainInBiome, canSlimesSpawnOnSurface, canSnowAt, getFoliageColor, getGrassColor ... |
| `net/minecraft/world/biome/BiomeCache` | `class_1172` | CS | 0 | 0 | 0 | 0 | 6 |  |
| `net/minecraft/world/biome/BiomeDecorator` | `class_1174` | CS | 2 | 0 | 1 | 0 | 6 | genModdedOre |
| `net/minecraft/world/biome/DesertBiome` | `class_1176` | CS | 0 | 0 | 1 | 0 | 2 | canLightningStrikeInBiome |
| `net/minecraft/world/biome/EndBiome` | `class_1190` | CS | 0 | 0 | 1 | 0 | 2 | getSkyColor |
| `net/minecraft/world/biome/ExtremeHillsBiome` | `class_1177` | CS | 6 | 1 | 3 | 0 | 2 | addEmeralds, addSilverfishBlocks, initSilverfish |
| `net/minecraft/world/biome/IceBiome` | `class_1181` | CS | 0 | 0 | 0 | 0 | 1 |  |
| `net/minecraft/world/biome/JungleBiome` | `class_1182` | CS | 1 | 0 | 0 | 0 | 4 |  |
| `net/minecraft/world/biome/MushroomBiome` | `class_1183` | CS | 0 | 0 | 0 | 0 | 1 |  |
| `net/minecraft/world/biome/RiverBiome` | `class_1187` | CS | 0 | 0 | 0 | 0 | 1 |  |
| `net/minecraft/world/biome/SwampBiome` | `class_1188` | CS | 0 | 0 | 3 | 0 | 4 | canSlimesSpawnOnSurface, getFoliageColor, getGrassColor |
| `net/minecraft/world/chunk/Chunk` | `class_1196` | CS | 0 | 0 | 6 | 1 | 48 | generateHeightmap, getBlockLightValueNoSky, getBlockNaturalLightValue, getClosestEntityMatchingCriteriaWithinRangeSq |
| `net/minecraft/world/chunk/ChunkCache` | `class_1164` | CS | 1 | 1 | 13 | 0 | 21 | getBiome, getBrightness, getLightmapCoordinates, getMaxBuildHeight, isAir, isEmpty ... |
| `net/minecraft/world/chunk/ClientChunkProvider` | `class_476` | C | 0 | 0 | 0 | 0 | 15 |  |
| `net/minecraft/world/chunk/EndChunkGenerator` | `class_1219` | CS | 0 | 0 | 2 | 2 | 15 | generateTerrain, replaceBlocksForBiome |
| `net/minecraft/world/chunk/FlatChunkGenerator` | `class_1213` | CS | 3 | 0 | 1 | 0 | 14 |  |
| `net/minecraft/world/chunk/NetherChunkGenerator` | `class_1214` | CS | 1 | 1 | 2 | 2 | 15 | generateNetherTerrain, replaceBlocksForBiome |
| `net/minecraft/world/chunk/RegionFileFormat` | `class_1202` | CS | 1 | 0 | 0 | 0 | 11 |  |
| `net/minecraft/world/chunk/ServerChunkProvider` | `class_794` | CS | 6 | 6 | 8 | 4 | 15 | forceAddToChunksToUnload, getCurrentChunkProvider, getCurrentProvider, isSpawnChunk, safeLoadChunk, safeSaveChunk ... |
| `net/minecraft/world/chunk/SurfaceChunkGenerator` | `class_1218` | CS | 1 | 0 | 9 | 2 | 15 | btwPostProcessChunk, generateAdditionalBrownMushrooms, generateStrata, generateTerrain, getMineshaftGenerator, getScatteredFeatureGenerator ... |
| `net/minecraft/world/chunk/ThreadedAnvilChunkStorage` | `class_1205` | CS | 0 | 0 | 0 | 0 | 12 |  |
| `net/minecraft/world/class_1440` | `class_1440` | CS | 0 | 0 | 1 | 0 | 4 | getGameRuleIntValue |
| `net/minecraft/world/dimension/Dimension` | `class_1208` | CS | 0 | 0 | 8 | 0 | 20 | getBackgroundColor, getCloudHeight, getFogColor, getWorldType, hasGround, hasVoidFog ... |
| `net/minecraft/world/dimension/TheEndDimension` | `class_1211` | CS | 0 | 0 | 5 | 0 | 15 | getBackgroundColor, getCloudHeight, getFogColor, hasGround, isFogThick |
| `net/minecraft/world/dimension/TheNetherDimension` | `class_1209` | CS | 0 | 0 | 2 | 0 | 11 | getFogColor, isFogThick |
| `net/minecraft/world/explosion/Explosion` | `class_1147` | CS | 2 | 0 | 2 | 0 | 5 | addSecondaryExplosionNoFX, performSecondaryExplosions |
| `net/minecraft/world/gen/GeneratorConfig` | `class_36` | CS | 0 | 0 | 0 | 0 | 15 |  |
| `net/minecraft/world/gen/carver/Carver` | `class_1216` | CS | 0 | 0 | 3 | 2 | 1 | generate, getRand, recursiveGenerate |
| `net/minecraft/world/gen/carver/CaveCarver` | `class_1215` | CS | 0 | 0 | 3 | 3 | 1 | generateCaveNode, generateLargeCaveNode, recursiveGenerate |
| `net/minecraft/world/gen/carver/NetherCaveCarver` | `class_1217` | CS | 0 | 0 | 3 | 3 | 1 | generateCaveNode, generateLargeCaveNode, recursiveGenerate |
| `net/minecraft/world/gen/carver/RavineCarver` | `class_1212` | CS | 0 | 0 | 2 | 2 | 1 | generateRavine, recursiveGenerate |
| `net/minecraft/world/gen/class_3` | `class_3` | CS | 3 | 0 | 10 | 0 | 2 | addDesertBiome, addJungleBiome, addSwampBiome |
| `net/minecraft/world/gen/feature/AbstractGiantTreeFeature` | `class_1237` | CS | 0 | 0 | 1 | 0 | 3 | attemptToPlaceStump |
| `net/minecraft/world/gen/feature/BigTreeFeature` | `class_1220` | CS | 0 | 0 | 0 | 0 | 15 |  |
| `net/minecraft/world/gen/feature/BirchTreeFeature` | `class_1221` | CS | 0 | 0 | 0 | 0 | 2 |  |
| `net/minecraft/world/gen/feature/BonusChestFeature` | `class_1222` | S | 0 | 0 | 0 | 0 | 1 |  |
| `net/minecraft/world/gen/feature/CactusFeature` | `class_1223` | S | 0 | 0 | 0 | 0 | 1 |  |
| `net/minecraft/world/gen/feature/DeadbushFeature` | `class_1225` | S | 0 | 0 | 0 | 0 | 1 |  |
| `net/minecraft/world/gen/feature/DesertWellFeature` | `class_1226` | CS | 1 | 0 | 4 | 0 | 2 | addLootBasket, addModBlocks, initContentsArray |
| `net/minecraft/world/gen/feature/DungeonFeature` | `class_1238` | CS | 2 | 0 | 1 | 0 | 4 | filterChestContentsForDepth |
| `net/minecraft/world/gen/feature/FillerBlockFeature` | `class_1244` | S | 0 | 0 | 0 | 0 | 1 |  |
| `net/minecraft/world/gen/feature/FlowerPatchFeature` | `class_1228` | CS | 0 | 0 | 0 | 0 | 2 |  |
| `net/minecraft/world/gen/feature/GlowstoneClusterFeature` | `class_1232` | S | 0 | 0 | 0 | 0 | 1 |  |
| `net/minecraft/world/gen/feature/GlowstoneFeature` | `class_1236` | S | 0 | 0 | 0 | 0 | 1 |  |
| `net/minecraft/world/gen/feature/JungleTreeFeature` | `class_1249` | CS | 0 | 0 | 0 | 0 | 4 |  |
| `net/minecraft/world/gen/feature/LakesFeature` | `class_1235` | CS | 0 | 0 | 0 | 0 | 2 |  |
| `net/minecraft/world/gen/feature/LilyPadFeature` | `class_1192` | S | 0 | 0 | 0 | 0 | 1 |  |
| `net/minecraft/world/gen/feature/NetherFireFeature` | `class_1231` | S | 0 | 0 | 0 | 0 | 1 |  |
| `net/minecraft/world/gen/feature/NetherSpringFeature` | `class_1233` | S | 0 | 0 | 0 | 0 | 1 |  |
| `net/minecraft/world/gen/feature/OakTreeFeature` | `class_1247` | CS | 0 | 0 | 0 | 0 | 3 |  |
| `net/minecraft/world/gen/feature/OreFeature` | `class_1239` | CS | 1 | 0 | 6 | 0 | 3 | isBlockExposedToAir, setNeedsAirExposure, setNoAirExposure, shouldSpawnOreBlock |
| `net/minecraft/world/gen/feature/PineTreeFeature` | `class_1240` | CS | 0 | 0 | 0 | 0 | 2 |  |
| `net/minecraft/world/gen/feature/PumpkinFeature` | `class_1241` | CS | 1 | 0 | 4 | 0 | 2 | addBiomeToGenerator, checkIfFresh, isBiomeValid |
| `net/minecraft/world/gen/feature/SpringFeature` | `class_1245` | S | 0 | 0 | 0 | 0 | 1 |  |
| `net/minecraft/world/gen/feature/SpruceTreeFeature` | `class_1246` | CS | 0 | 0 | 0 | 0 | 2 |  |
| `net/minecraft/world/gen/feature/SugarcaneFeature` | `class_1242` | CS | 1 | 0 | 3 | 0 | 2 | addBiomeToGenerator, isBiomeValid |
| `net/minecraft/world/gen/feature/TallGrassFeature` | `class_1248` | S | 0 | 0 | 0 | 0 | 1 |  |
| `net/minecraft/world/gen/feature/VineFeature` | `class_1250` | S | 0 | 0 | 0 | 0 | 1 |  |
| `net/minecraft/world/level/LevelInfo` | `class_1156` | CS | 2 | 0 | 5 | 0 | 14 | disableCommands, enableCommands, getDifficulty, isDifficultyLocked |
| `net/minecraft/world/level/LevelProperties` | `class_100` | CS | 4 | 0 | 17 | 2 | 62 | getData, getDifficulty, getGlobalEnderChestInventory, getLastPlayed, getSizeOnDisk, getVanillaDimension ... |
| `net/minecraft/world/level/ReadOnlyLevelProperties` | `class_97` | CS | 0 | 0 | 7 | 1 | 39 | getDifficulty, getLastPlayed, getSizeOnDisk, getVanillaDimension, setSpawnX, setSpawnY ... |
| `net/minecraft/world/level/storage/AnvilLevelStorage` | `class_94` | CS | 0 | 0 | 2 | 0 | 11 | getLevelList, getSaveLoader2 |
| `net/minecraft/world/level/storage/LevelStorage` | `class_99` | CS | 0 | 0 | 7 | 1 | 11 | getLevelList, getLevelProperties, getSaveLoader2, getWorldInfoCustom, isWorldGlobal, levelExists ... |
| `net/minecraft/world/level/storage/LevelStorageAccess` | `class_102` | CS | 0 | 0 | 6 | 0 | 0 | getLevelList, getLevelProperties, getSaveLoader2, isWorldGlobal, levelExists, renameLevel |
<!-- END GENERATED TABLE -->
