# Vanilla changes: everything else (client, network, server, commands, achievements, stats, util)

Area: classes that fit no other area: the whole client (GUI, rendering, models, particles, textures, sound, resources), the network layer, the server and commands, stats and the achievement class, small utilities. Own words, from the patch metadata and new method bodies (read). See [README.md](README.md) for the tags.

## What BTW changes

### Server, network, commands (read)
- `MinecraftServer` gets `setDifficulty`, `setDifficultyForAll`, `getMinSpeedModifier`, a pushed timer speed (`sendTimerSpeedUpdate`, `sendTimerSpeedImmediately`), a debug data buffer, add-on hooks (`AddonHandler.initializeDifficultyCommon`, `initializeDifficultyServer`), a command-manager field and `executeCommand`. Rcon command entry points are replaced.
- `PlayerManager`: respawn rewritten around beacons (fires the steel-beacon respawn event), game rule sync to clients (`syncGamerules`), cheat flag and game-mode setters, nearby-send helpers, add-on hook when a connection is initialised.
- `ServerPacketListener`: new handlers `handleDebugInfo`, `handlePlayerSync`, `handleStartBlockHarvest`, `handleTimerSpeed`; spawn-protection check; a floating kick counter; a custom-packet add-on hook. `PacketListener` interface adds the same handler names plus `handleGameruleSync` and `handleHardcoreSpawnSync`. Packet changes: `EntityStatusEffectS2CPacket` gets `isAmbient` and `isPermanent`; `ExperienceOrbSpawnS2CPacket` gets `notPlayerOwned`; `CreativeInventoryActionC2SPacket` gets a `drop` flag; `ClientCommandC2SPacket` and `PlayerInteractBlockC2SPacket` get new constructors. `Connection`, `IntegratedConnection`, `OutboundConnection` get `close`, `packetSize` and a pause flag; `PendingConnection` renames its login timer; `class_651` adds `isBTWInstalled` (server list marker).
- Commands: `GiveCommand`, `TimeCommand`, `GameRuleCommand` (syncs rules to clients), `DifficultyCommand` (BTW difficulties), `MeCommand` and `SayCommand` (local chat with a range, `BTWMod.enableLocalChat`, `localChatRange`), `SpreadPlayersCommand`, `KickCommand`, `ToggleDownfallCommand`, ban and save commands. `MinecraftDedicatedServer` can disable the hardcore flag (`BTWMod.allowHardcore`) and gets `enableGui`.
- `ServerPlayerInteractionManager` (harvest and block break flow): see [mining.md](mining.md); it also fires block broken, block converted, block interacted and item used achievement events.
- Stats and achievements: `Achievement` is rewritten to carry a tab, parents (a list instead of one parent), event type, hidden, secret, special and colour flags, a trigger predicate and a frame set; `AchievementsAndCriterions` indexes achievements by event type. The BTW data is in `data/achievements.json`. `Stats` gets `getStat`; `StatHandler` is patched.
- Utilities: `Box` (a lot of ray trace and rendering helpers, 15 new), `Vec3d`, `Axis`, `MathHelper` (patched), `Formatting` (strip), `Language` (load), `ChatMessage` (`fromJson`), `Identifier`, `WeightedRandomChestContent` (`addLoot`), `UseAction` (a `miscUse` value), `BlockSoundGroup` (per-sound volume and pitch getters for step, break, place), logging (`getServerLogger`), `LongObjectStorage`, `Bootstrap`.

### Client (read: names and counts only)
148 classes under `client/` (all of them client-only or shared texture classes) are patched: GUI screens (title, game menu, video and controls options, achievements screen with tabs, anvil, creative inventory, survival inventory, villager trading, create and select world), the in-game HUD, text and button widgets, all entity renderers and models, block and item rendering, particles, texture atlas and stitcher, sound loading, resource packs (including a format metadata reader), skin download, the language manager, `MinecraftClient`, `GameRenderer` and `WorldRenderer`. They carry BTW's UI (tabbed achievements, gloom and penalty icons, custom block rendering, texture animations) and the MCPatcher/Optifine-style colour, connected texture and custom item texture hooks (the patch also adds the `com/prupe/mcpatcher` classes, the EMI recipe viewer classes and the Ears skin-feature classes as whole new classes).

## How it maps to 1.20.1

| BTW change | 1.20.1 route |
| --- | --- |
| Difficulty set and locked per world, add-on init hooks | World `SavedData` plus config, plus Forge mod lifecycle events. No server patch. |
| Timer speed pushed to client | Our own packet; client tick-rate change through the client `Timer` is fragile, so prefer a mixin on `Minecraft` or avoid the feature. (inferred) |
| Packets | `SimpleChannel` (Forge network) with our own message classes. |
| Local chat range | `ServerChatEvent` plus a distance filter. |
| Commands | Brigadier commands on `RegisterCommandsEvent`. |
| Achievements | Advancements: tabs are advancement roots; unlock conditions become custom criterion triggers. Tab positions are `display.x`/`display.y`. The JSON in `data/achievements.json` is meant as the source for a generator. |
| Stats | `Stats` registry, custom stats. |
| Block sound groups | `SoundType` per block. |
| GUI changes | Our own screens (`Screen`, `AbstractContainerScreen`), no patching of vanilla ones. |
| Entity renderers and models | `EntityRenderersEvent.RegisterRenderers` and model layers; new models from BTW art are a separate asset job. |
| MCPatcher-style features (connected textures, colour maps, custom item textures) | Resource-pack features of Optifine/Continuity-style mods; not our job. Use vanilla 1.20.1 models and a resource pack. |
| EMI classes, Ears classes | Dropped. EMI and Ears exist as 1.20.1 mods that coexist with ours. |

## Unknowns
- Individual client-class changes are not described; they are rendering details tied to the 1.6.4 renderer, which does not exist in 1.20.1.
- Which of the server patches change behaviour that players see beyond the list above.

## Class accounting

Generated by `tools/vanilla_changes_tables.py` (do not edit between the markers).

<!-- BEGIN GENERATED TABLE -->
| Class (Yarn name) | Intermediary | Side | +fields | -fields | +methods | -methods | ~methods | Added hooks (BTW names, first 6) |
| --- | --- | --- | ---: | ---: | ---: | ---: | ---: | --- |
| `com/mojang/blaze3d/platform/GLX` | `class_629` | C | 0 | 0 | 1 | 0 | 3 |  |
| `net/minecraft/Bootstrap` | `class_1541` | CS | 0 | 0 | 1 | 0 | 1 |  |
| `net/minecraft/advancement/Achievement` | `class_814` | CS | 14 | 1 | 17 | 3 | 9 | d, getDescription, isChallenge, registerAchievement, registerStat, setAchievementColor ... |
| `net/minecraft/advancement/AchievementsAndCriterions` | `class_815` | CS | 1 | 0 | 1 | 0 | 1 |  |
| `net/minecraft/client/BlockRenderer` | `class_535` | C | 8 | 0 | 40 | 5 | 82 | clearUVOverride, clearUVRotation, clearUVTransform, doesRenderIDRenderItemIn3D, getOverrideTexture, getRenderAllFaces ... |
| `net/minecraft/client/ClientBrandRetriever` | `ClientBrandRetriever` | C | 0 | 0 | 0 | 0 | 1 |  |
| `net/minecraft/client/ClientException` | `class_1444` | C | 0 | 0 | 0 | 0 | 1 |  |
| `net/minecraft/client/CreativeSlot` | `class_417` | C | 0 | 0 | 0 | 0 | 12 |  |
| `net/minecraft/client/MinecraftClient` | `class_1600` | C | 18 | 0 | 11 | 0 | 65 | didDifficultyCheck, getFpsMetricsData, getIsGamePaused, getRPacketMetricsData, getSPacketMetricsData, getTimer ... |
| `net/minecraft/client/Texture` | `class_1557` | CS | 0 | 0 | 11 | 0 | 0 | getFrameU, getFrameV, getHeight, getMaxU, getMaxV, getMinU ... |
| `net/minecraft/client/TextureRegistry` | `class_1558` | C | 0 | 0 | 1 | 0 | 0 | registerIcon |
| `net/minecraft/client/class_1341` | `class_1341` | C | 0 | 0 | 1 | 0 | 9 |  |
| `net/minecraft/client/class_1483` | `class_1483` | C | 0 | 0 | 0 | 0 | 2 |  |
| `net/minecraft/client/class_1491` | `class_1491` | C | 0 | 0 | 0 | 0 | 16 |  |
| `net/minecraft/client/class_1498` | `class_1498` | C | 0 | 0 | 0 | 0 | 51 |  |
| `net/minecraft/client/class_1534` | `class_1534` | C | 0 | 0 | 0 | 0 | 2 |  |
| `net/minecraft/client/class_1605` | `class_1605` | C | 0 | 0 | 0 | 0 | 11 |  |
| `net/minecraft/client/class_1659` | `class_1659` | C | 0 | 0 | 1 | 0 | 11 | getShouldRenderLegacyModels |
| `net/minecraft/client/class_1663` | `class_1663` | C | 1 | 0 | 0 | 0 | 8 |  |
| `net/minecraft/client/class_349` | `class_349` | C | 0 | 0 | 1 | 0 | 1 |  |
| `net/minecraft/client/class_373` | `class_373` | C | 0 | 0 | 1 | 0 | 4 | isLinkingAScreenshot |
| `net/minecraft/client/class_416` | `class_416` | C | 0 | 0 | 0 | 0 | 8 |  |
| `net/minecraft/client/class_526` | `class_526` | C | 0 | 0 | 0 | 0 | 2 |  |
| `net/minecraft/client/font/TextRenderer` | `class_370` | C | 5 | 0 | 5 | 0 | 35 | applyCustomFormatCodes, getDefaultFont, getHDFont, setDefaultFont, setHDFont |
| `net/minecraft/client/gui/AchievementNotification` | `class_399` | C | 0 | 0 | 0 | 0 | 5 |  |
| `net/minecraft/client/gui/CreativeInventoryListener` | `class_1329` | C | 0 | 0 | 0 | 0 | 4 |  |
| `net/minecraft/client/gui/DrawableHelper` | `class_372` | C | 0 | 0 | 0 | 0 | 9 |  |
| `net/minecraft/client/gui/hud/InGameHud` | `class_371` | C | 14 | 0 | 19 | 0 | 15 | addMovementSpeedDisplay, addSpawnChunksParticles, addTrueSightParticles, drawFoodOverlay, drawPenaltyText, installationIntegrityTest ... |
| `net/minecraft/client/gui/screen/AchievementsScreen` | `class_400` | C | 11 | 1 | 18 | 0 | 10 | applyScissor, drawAchievementConnections, genAchievementTabBackground, handleMouse, isMouseOverLeftButton, isMouseOverRightButton ... |
| `net/minecraft/client/gui/screen/ChatScreen` | `class_359` | C | 0 | 0 | 1 | 0 | 16 | openScreenshotsFolder |
| `net/minecraft/client/gui/screen/DeathScreen` | `class_364` | C | 0 | 0 | 0 | 0 | 7 |  |
| `net/minecraft/client/gui/screen/GameMenuScreen` | `class_385` | C | 0 | 0 | 0 | 0 | 5 |  |
| `net/minecraft/client/gui/screen/Screen` | `class_388` | C | 0 | 0 | 0 | 0 | 21 |  |
| `net/minecraft/client/gui/screen/SettingsScreen` | `class_383` | C | 2 | 0 | 1 | 1 | 4 |  |
| `net/minecraft/client/gui/screen/SleepingChatScreen` | `class_374` | C | 0 | 0 | 0 | 0 | 5 |  |
| `net/minecraft/client/gui/screen/TitleScreen` | `class_624` | C | 0 | 0 | 0 | 0 | 23 |  |
| `net/minecraft/client/gui/screen/VideoOptionsScreen` | `class_398` | C | 0 | 0 | 0 | 0 | 5 |  |
| `net/minecraft/client/gui/screen/ingame/AnvilScreen` | `class_1330` | C | 0 | 0 | 0 | 0 | 12 |  |
| `net/minecraft/client/gui/screen/ingame/CreativeInventoryScreen` | `class_415` | C | 0 | 0 | 0 | 0 | 22 |  |
| `net/minecraft/client/gui/screen/ingame/HandledScreen` | `class_409` | C | 0 | 0 | 8 | 0 | 22 | drawSlotSpecialItems, getGuiLeft, getGuiTop, getTheSlot, getxSize, getySize ... |
| `net/minecraft/client/gui/screen/ingame/InventoryScreen` | `class_418` | C | 0 | 0 | 8 | 1 | 3 | changeEffectSpace, displayDebuffEffects, drawCenteredEffects, drawPotionIcon, drawStatusEffectBackgrounds, drawStatusEffectDescriptions ... |
| `net/minecraft/client/gui/screen/ingame/SurvivalInventoryScreen` | `class_422` | C | 0 | 0 | 1 | 0 | 8 | drawSecondaryOutputIndicator |
| `net/minecraft/client/gui/screen/ingame/VillagerTradingScreen` | `class_423` | C | 2 | 0 | 4 | 1 | 8 | drawTrades, drawXPDisplay, getAssociatedContainerMerchant, isEmeraldOnlyBuyTrade |
| `net/minecraft/client/gui/screen/options/ControlsOptionsScreen` | `class_362` | C | 0 | 0 | 0 | 0 | 7 |  |
| `net/minecraft/client/gui/screen/options/LanguageOptionsScreen` | `class_380` | C | 2 | 0 | 2 | 0 | 7 | confirmResult, openTranslationsLink |
| `net/minecraft/client/gui/screen/world/CreateWorldScreen` | `class_363` | C | 4 | 0 | 0 | 0 | 14 |  |
| `net/minecraft/client/gui/screen/world/SelectWorldScreen` | `class_391` | C | 0 | 0 | 0 | 0 | 22 |  |
| `net/minecraft/client/gui/widget/ButtonWidget` | `class_356` | C | 0 | 0 | 0 | 0 | 9 |  |
| `net/minecraft/client/gui/widget/TextFieldWidget` | `class_367` | C | 0 | 0 | 1 | 0 | 35 | getIsEnabled |
| `net/minecraft/client/input/Input` | `class_516` | C | 1 | 0 | 0 | 0 | 2 |  |
| `net/minecraft/client/input/KeyboardInput` | `class_517` | C | 0 | 0 | 0 | 0 | 2 |  |
| `net/minecraft/client/main/Main` | `Main` | C | 0 | 0 | 0 | 0 | 3 |  |
| `net/minecraft/client/network/AbstractClientPlayerEntity` | `class_1631` | C | 0 | 0 | 5 | 2 | 12 | getCapeUrl, getDownloadImageDelayed, getSkinUrl |
| `net/minecraft/client/network/ClientLoopbackPlayNetworkHandler` | `class_469` | C | 4 | 0 | 9 | 0 | 79 | handleDebugInfo, handleGameruleSync, handleHardcoreSpawnSync, handlePlayerSync, handleTimerSpeed, isTerrainAroundPlayerLoaded ... |
| `net/minecraft/client/network/ClientPlayerInteractionManager` | `class_477` | C | 1 | 0 | 5 | 0 | 30 | getItemCooldowns, getNetClientHandler, isHittingBlock, onBlockBrokenClientSide, sendSlotPacket |
| `net/minecraft/client/network/IntegratedServerLAN` | `class_604` | C | 0 | 0 | 0 | 0 | 8 |  |
| `net/minecraft/client/option/GameOption` | `class_350` | C | 1 | 0 | 1 | 0 | 8 |  |
| `net/minecraft/client/option/GameOptions` | `class_347` | C | 8 | 2 | 1 | 0 | 18 | updateExtendedDebugAccess |
| `net/minecraft/client/particle/BlockDustParticle` | `class_514` | C | 0 | 0 | 2 | 0 | 5 | isGrassTypeBlock |
| `net/minecraft/client/particle/BlockLeakParticle` | `class_491` | C | 0 | 0 | 1 | 0 | 4 |  |
| `net/minecraft/client/particle/EnchantGlyphParticle` | `class_492` | C | 1 | 0 | 2 | 0 | 4 | calculatePosition, setLetterColor |
| `net/minecraft/client/particle/Particle` | `class_502` | C | 0 | 0 | 0 | 0 | 21 |  |
| `net/minecraft/client/particle/ParticleManager` | `class_503` | C | 0 | 0 | 0 | 0 | 9 |  |
| `net/minecraft/client/particle/PortalParticle` | `class_505` | C | 0 | 0 | 0 | 0 | 5 |  |
| `net/minecraft/client/particle/RainSplashParticle` | `class_515` | C | 0 | 0 | 0 | 0 | 2 |  |
| `net/minecraft/client/particle/RedstoneParticle` | `class_506` | C | 0 | 0 | 0 | 0 | 4 |  |
| `net/minecraft/client/particle/SuspendedParticle` | `class_511` | C | 0 | 0 | 0 | 0 | 2 |  |
| `net/minecraft/client/particle/VillageParticle` | `class_512` | C | 0 | 0 | 1 | 0 | 2 | colorize |
| `net/minecraft/client/particle/WaterBubbleParticle` | `class_488` | C | 0 | 0 | 0 | 0 | 2 |  |
| `net/minecraft/client/particle/WaterSplashParticle` | `class_510` | C | 0 | 0 | 0 | 0 | 1 |  |
| `net/minecraft/client/render/BufferBuilder` | `class_520` | C | 0 | 0 | 0 | 0 | 12 |  |
| `net/minecraft/client/render/Camera` | `class_321` | C | 0 | 0 | 1 | 0 | 3 |  |
| `net/minecraft/client/render/ClientTickTracker` | `class_354` | C | 1 | 0 | 3 | 0 | 2 | getTimerSpeed, resetTimerSpeed, setTimerSpeedTarget |
| `net/minecraft/client/render/DownloadedSkinParser` | `class_531` | C | 0 | 0 | 0 | 0 | 5 |  |
| `net/minecraft/client/render/GameRenderer` | `class_524` | C | 4 | 2 | 4 | 0 | 26 | getNightVisionStrength, installationIntegrityTest, modUpdateLightmap, modUpdateLightmapOverworld |
| `net/minecraft/client/render/LoadingScreenRenderer` | `class_351` | C | 0 | 0 | 0 | 0 | 6 |  |
| `net/minecraft/client/render/TextureStitcher` | `class_1529` | C | 0 | 0 | 0 | 0 | 10 |  |
| `net/minecraft/client/render/WorldRenderer` | `class_530` | C | 7 | 0 | 1 | 0 | 39 | getDestroyedBlockIcon |
| `net/minecraft/client/render/block/entity/BeaconBlockEntityRenderer` | `class_1358` | C | 1 | 0 | 0 | 0 | 4 |  |
| `net/minecraft/client/render/block/entity/BlockEntityRenderDispatcher` | `class_598` | C | 0 | 0 | 2 | 0 | 9 | addSpecialRendererForClass, getSpecialRendererMap |
| `net/minecraft/client/render/block/entity/ChestBlockEntityRenderer` | `class_591` | C | 0 | 0 | 0 | 0 | 3 |  |
| `net/minecraft/client/render/block/entity/MobSpawnerBlockEntityRenderer` | `class_594` | C | 0 | 0 | 0 | 0 | 4 |  |
| `net/minecraft/client/render/block/entity/PistonBlockEntityRenderer` | `class_595` | C | 0 | 0 | 0 | 0 | 4 |  |
| `net/minecraft/client/render/block/entity/SignBlockEntityRenderer` | `class_596` | C | 0 | 0 | 0 | 0 | 3 |  |
| `net/minecraft/client/render/block/entity/SkullBlockEntityRenderer` | `class_1359` | C | 3 | 0 | 1 | 0 | 6 | renderInfusedEyes |
| `net/minecraft/client/render/entity/BatEntityRenderer` | `class_1349` | C | 3 | 0 | 0 | 0 | 13 |  |
| `net/minecraft/client/render/entity/BipedEntityRenderer` | `class_559` | C | 0 | 0 | 5 | 2 | 16 | func_82439_b, getCustomArmorResources, loadSecondLayerOfModArmorTexture, renderPlayer, shouldRenderPassModArmor |
| `net/minecraft/client/render/entity/CatEntityRenderer` | `class_567` | C | 1 | 0 | 1 | 1 | 9 | renderPlayer |
| `net/minecraft/client/render/entity/CaveSpiderEntityRenderer` | `class_1632` | C | 0 | 0 | 2 | 2 | 4 | getCaveSpiderTextures, scaleSpider |
| `net/minecraft/client/render/entity/ChickenEntityRenderer` | `class_543` | C | 2 | 0 | 1 | 1 | 9 | renderPlayer |
| `net/minecraft/client/render/entity/CowEntityRenderer` | `class_544` | C | 5 | 0 | 2 | 0 | 4 | renderKickAttackDebug |
| `net/minecraft/client/render/entity/CreeperEntityRenderer` | `class_545` | C | 1 | 0 | 0 | 0 | 12 |  |
| `net/minecraft/client/render/entity/EnderDragonEntityRenderer` | `class_548` | C | 0 | 0 | 1 | 1 | 14 | renderPlayer |
| `net/minecraft/client/render/entity/EndermanEntityRenderer` | `class_549` | C | 0 | 0 | 1 | 1 | 10 | renderPlayer |
| `net/minecraft/client/render/entity/EntityRenderDispatcher` | `class_550` | C | 0 | 0 | 1 | 0 | 11 | addEntityRenderer |
| `net/minecraft/client/render/entity/EntityRenderer` | `class_551` | C | 0 | 0 | 0 | 0 | 13 |  |
| `net/minecraft/client/render/entity/ExperienceOrbEntityRenderer` | `class_553` | C | 0 | 0 | 0 | 0 | 5 |  |
| `net/minecraft/client/render/entity/FallingBlockEntityRenderer` | `class_554` | C | 0 | 0 | 1 | 0 | 5 | shouldRender |
| `net/minecraft/client/render/entity/FishingBobberEntityRenderer` | `class_556` | C | 0 | 0 | 0 | 0 | 5 |  |
| `net/minecraft/client/render/entity/FlyingItemEntityRenderer` | `class_561` | C | 0 | 0 | 0 | 0 | 5 |  |
| `net/minecraft/client/render/entity/HorseBaseEntityRenderer` | `class_1633` | C | 4 | 3 | 0 | 0 | 9 |  |
| `net/minecraft/client/render/entity/ItemFrameEntityRenderer` | `class_1351` | C | 0 | 0 | 0 | 0 | 8 |  |
| `net/minecraft/client/render/entity/LightningEntityRenderer` | `class_563` | C | 0 | 0 | 0 | 1 | 4 |  |
| `net/minecraft/client/render/entity/LivingEntityRenderer` | `class_1635` | C | 0 | 0 | 0 | 0 | 22 |  |
| `net/minecraft/client/render/entity/MobEntityRenderer` | `class_565` | C | 0 | 0 | 1 | 1 | 7 | renderPlayer |
| `net/minecraft/client/render/entity/MooshroomEntityRenderer` | `class_566` | C | 5 | 0 | 2 | 1 | 9 | renderPlayer |
| `net/minecraft/client/render/entity/PigEntityRenderer` | `class_569` | C | 3 | 0 | 0 | 0 | 6 |  |
| `net/minecraft/client/render/entity/PlayerEntityRenderer` | `class_570` | C | 5 | 0 | 4 | 0 | 22 | getBipedModel, loadSecondLayerOfModArmorTexture, removePlayerSlimCaching, shouldRenderPassModArmor |
| `net/minecraft/client/render/entity/SheepEntityRenderer` | `class_571` | C | 8 | 0 | 0 | 0 | 6 |  |
| `net/minecraft/client/render/entity/SilverfishEntityRenderer` | `class_572` | C | 0 | 0 | 1 | 1 | 10 | renderPlayer |
| `net/minecraft/client/render/entity/SkeletonEntityRenderer` | `class_1352` | C | 0 | 0 | 0 | 0 | 7 |  |
| `net/minecraft/client/render/entity/SnowGolemEntityRenderer` | `class_574` | C | 0 | 0 | 0 | 0 | 5 |  |
| `net/minecraft/client/render/entity/SpiderEntityRenderer` | `class_575` | C | 0 | 0 | 0 | 0 | 7 |  |
| `net/minecraft/client/render/entity/SquidEntityRenderer` | `class_576` | C | 0 | 0 | 1 | 1 | 10 | renderPlayer |
| `net/minecraft/client/render/entity/TntEntityRenderer` | `class_577` | C | 0 | 0 | 0 | 0 | 5 |  |
| `net/minecraft/client/render/entity/VillagerEntityRenderer` | `class_580` | C | 5 | 0 | 2 | 1 | 13 | renderEyes, renderPlayer |
| `net/minecraft/client/render/entity/WitchEntityRenderer` | `class_1353` | C | 0 | 0 | 1 | 1 | 11 | renderPlayer |
| `net/minecraft/client/render/entity/WitherEntityRenderer` | `class_1355` | C | 0 | 0 | 1 | 1 | 12 | renderPlayer |
| `net/minecraft/client/render/entity/WolfEntityRenderer` | `class_581` | C | 3 | 0 | 1 | 0 | 8 | renderGlowingEyes |
| `net/minecraft/client/render/entity/ZombieBaseEntityRenderer` | `class_1357` | C | 0 | 0 | 1 | 1 | 17 | renderPlayer |
| `net/minecraft/client/render/entity/model/BiPedModel` | `class_440` | C | 0 | 0 | 0 | 0 | 7 |  |
| `net/minecraft/client/render/entity/model/ChickenEntityModel` | `class_435` | C | 1 | 0 | 1 | 0 | 3 | animateModel |
| `net/minecraft/client/render/entity/model/CowEntityModel` | `class_436` | C | 1 | 0 | 3 | 0 | 1 | adjustRotationAnglesForKickAttack, animateModel, setAngles |
| `net/minecraft/client/render/entity/model/HorseBaseEntityModel` | `class_1628` | C | 29 | 34 | 5 | 2 | 3 | adjustRotationAnglesForKickAttack, animateMouth, applySaddleReinPose, renderAllParts, rotationLerp |
| `net/minecraft/client/render/entity/model/PigEntityModel` | `class_446` | C | 1 | 0 | 2 | 0 | 2 | animateModel, setAngles |
| `net/minecraft/client/render/entity/model/SkeletonEntityModel` | `class_454` | C | 0 | 0 | 0 | 0 | 4 |  |
| `net/minecraft/client/render/entity/model/SquidEntityModel` | `class_458` | C | 0 | 0 | 0 | 0 | 3 |  |
| `net/minecraft/client/render/entity/model/WolfEntityModel` | `class_462` | C | 1 | 0 | 0 | 0 | 4 |  |
| `net/minecraft/client/render/item/HeldItemRenderer` | `class_529` | C | 0 | 0 | 0 | 0 | 11 |  |
| `net/minecraft/client/render/item/ItemRenderer` | `class_560` | C | 1 | 0 | 0 | 0 | 14 |  |
| `net/minecraft/client/render/model/ModelPart` | `class_467` | C | 0 | 0 | 1 | 0 | 14 | renderWithScaleToBaseModel |
| `net/minecraft/client/resource/FallbackResourceManager` | `class_1646` | C | 0 | 0 | 0 | 0 | 6 |  |
| `net/minecraft/client/resource/FontMetadataSerializer` | `class_1677` | C | 0 | 0 | 0 | 0 | 4 |  |
| `net/minecraft/client/resource/PackFormatMetadataSerializer` | `class_1681` | C | 0 | 0 | 0 | 0 | 6 |  |
| `net/minecraft/client/resource/ResourcePackLoader` | `class_1657` | C | 1 | 0 | 2 | 0 | 9 | getShouldRenderLegacyModels |
| `net/minecraft/client/resource/ResourcePackMetadata` | `class_1680` | C | 1 | 0 | 2 | 1 | 2 | getShouldRenderLegacyModels |
| `net/minecraft/client/resource/language/LanguageManager` | `class_1666` | C | 0 | 0 | 2 | 0 | 8 | loadAddonLanguageExtension, safeLoadLanguage |
| `net/minecraft/client/resource/language/TranslationStorage` | `class_1667` | C | 0 | 0 | 0 | 0 | 9 |  |
| `net/minecraft/client/sound/SoundLoader` | `class_623` | C | 2 | 0 | 2 | 0 | 6 | refreshSoundList |
| `net/minecraft/client/sound/SoundSystem` | `class_622` | C | 5 | 0 | 6 | 0 | 30 | add3DSoundToTracker, getMappedSound, getMappedStepSound, loadMappings, registerMapping, update3DSoundTrackerForNewPosition |
| `net/minecraft/client/texture/AbstractTexture` | `class_314` | C | 0 | 0 | 2 | 0 | 2 | finalize, unloadGLTexture |
| `net/minecraft/client/texture/ClockSprite` | `class_582` | C | 2 | 0 | 5 | 0 | 2 | getGlTextureId, getRenderLocations, setGlTextureId, updateActive, updateInert |
| `net/minecraft/client/texture/CompassSprite` | `class_583` | C | 3 | 0 | 7 | 1 | 2 | computeCompassAngle, getGlTextureId, getRenderLocations, setGlTextureId, updateActive, updateCompass ... |
| `net/minecraft/client/texture/PlayerSkinTexture` | `class_525` | C | 2 | 0 | 2 | 0 | 7 | getImageUrlSupplier |
| `net/minecraft/client/texture/ResourceTexture` | `class_1638` | C | 0 | 0 | 0 | 0 | 2 |  |
| `net/minecraft/client/texture/Sprite` | `class_1639` | C | 1 | 0 | 2 | 0 | 27 | getAnimationMetadata, isProcedurallyAnimated |
| `net/minecraft/client/texture/SpriteAtlasTexture` | `class_1533` | C | 0 | 0 | 2 | 0 | 10 | registerIcon |
| `net/minecraft/client/texture/TextureManager` | `class_1532` | C | 0 | 0 | 0 | 0 | 10 |  |
| `net/minecraft/client/texture/TextureUtil` | `class_1641` | C | 0 | 0 | 1 | 0 | 14 |  |
| `net/minecraft/client/util/ScreenshotUtils` | `class_352` | C | 0 | 0 | 1 | 0 | 4 |  |
| `net/minecraft/client/util/Session` | `class_355` | C | 0 | 0 | 0 | 0 | 3 |  |
| `net/minecraft/client/world/ClientWorld` | `class_478` | C | 2 | 1 | 5 | 0 | 27 | getData, queueBlockEntity, setData, unloadEntities, updateActiveChunkMap |
| `net/minecraft/command/AbstractCommand` | `class_955` | CS | 0 | 0 | 0 | 0 | 31 |  |
| `net/minecraft/network/Connection` | `class_630` | CS | 0 | 0 | 2 | 1 | 0 | close, packetSize |
| `net/minecraft/network/IntegratedConnection` | `class_632` | CS | 1 | 0 | 8 | 1 | 15 | close, getOppositeConnection, isPaused, packetSize, setOpposite, setPaused |
| `net/minecraft/network/NetworkEncryptionUtils` | `class_826` | CS | 0 | 0 | 3 | 0 | 13 | encrypt, generateKey |
| `net/minecraft/network/OutboundConnection` | `class_633` | CS | 0 | 0 | 3 | 1 | 27 | close, packetSize |
| `net/minecraft/network/Packet` | `class_700` | CS | 0 | 0 | 0 | 0 | 18 |  |
| `net/minecraft/network/PendingConnection` | `class_801` | CS | 1 | 1 | 0 | 0 | 19 |  |
| `net/minecraft/network/class_642` | `class_642` | CS | 0 | 0 | 1 | 0 | 7 |  |
| `net/minecraft/network/class_651` | `class_651` | CS | 0 | 0 | 2 | 0 | 14 | isBTWInstalled |
| `net/minecraft/network/listener/PacketListener` | `class_701` | CS | 0 | 0 | 6 | 0 | 81 | handleDebugInfo, handleGameruleSync, handleHardcoreSpawnSync, handlePlayerSync, handleStartBlockHarvest, handleTimerSpeed |
| `net/minecraft/network/packet/c2s/play/ClientCommandC2SPacket` | `class_704` | CS | 0 | 0 | 2 | 0 | 7 |  |
| `net/minecraft/network/packet/c2s/play/CreativeInventoryActionC2SPacket` | `class_712` | CS | 1 | 0 | 2 | 0 | 6 |  |
| `net/minecraft/network/packet/c2s/play/PlayerInteractBlockC2SPacket` | `class_731` | CS | 0 | 0 | 1 | 0 | 14 |  |
| `net/minecraft/network/packet/s2c/play/EntityStatusEffectS2CPacket` | `class_730` | CS | 1 | 0 | 1 | 0 | 9 | isPermanent |
| `net/minecraft/network/packet/s2c/play/ExperienceOrbSpawnS2CPacket` | `class_639` | CS | 1 | 0 | 0 | 0 | 6 |  |
| `net/minecraft/resource/AbstractFileResourcePack` | `class_1644` | C | 0 | 0 | 1 | 0 | 10 | getResourcePackFile |
| `net/minecraft/resource/DefaultResourcePack` | `class_1645` | C | 0 | 0 | 0 | 0 | 11 |  |
| `net/minecraft/resource/ReloadableResourceManagerImpl` | `class_1660` | C | 0 | 0 | 0 | 0 | 9 |  |
| `net/minecraft/resource/ZipResourcePack` | `class_1647` | C | 0 | 0 | 0 | 0 | 7 |  |
| `net/minecraft/server/MinecraftServer` | `MinecraftServer` | CS | 8 | 2 | 16 | 2 | 103 | addTickable, executeCommand, getIsServer, getMinSpeedModifier, getServerName, getServerOperation ... |
| `net/minecraft/server/PlayerManager` | `class_743` | CS | 0 | 0 | 7 | 3 | 52 | flagChunksAroundTeleportingEntityForCheckForUnload, respawnPlayer, sendPlayerInfoToAllPlayers, sendToAllNear, setCheatsAllowed, setGameMode ... |
| `net/minecraft/server/ServerPacketListener` | `class_803` | CS | 5 | 2 | 10 | 3 | 33 | getCollidingBoundingBoxesIgnoreSpecifiedEntities, handleDebugInfo, handlePlayerSync, handleStartBlockHarvest, handleTimerSpeed, isBlockWithinSpawnProtection ... |
| `net/minecraft/server/class_738` | `class_738` | S | 1 | 1 | 0 | 0 | 2 |  |
| `net/minecraft/server/class_793` | `class_793` | CS | 0 | 0 | 0 | 0 | 2 |  |
| `net/minecraft/server/command/CommandManager` | `class_765` | CS | 0 | 0 | 0 | 0 | 2 |  |
| `net/minecraft/server/command/DebugCommand` | `class_752` | CS | 0 | 0 | 0 | 0 | 10 |  |
| `net/minecraft/server/command/DifficultyCommand` | `class_1288` | CS | 0 | 1 | 0 | 2 | 6 |  |
| `net/minecraft/server/command/GameRuleCommand` | `class_1289` | CS | 0 | 0 | 0 | 0 | 7 |  |
| `net/minecraft/server/command/GiveCommand` | `class_1159` | CS | 0 | 0 | 0 | 0 | 8 |  |
| `net/minecraft/server/command/KickCommand` | `class_754` | CS | 0 | 0 | 0 | 0 | 6 |  |
| `net/minecraft/server/command/MeCommand` | `class_753` | CS | 0 | 0 | 0 | 0 | 6 |  |
| `net/minecraft/server/command/SayCommand` | `class_749` | CS | 0 | 0 | 0 | 0 | 6 |  |
| `net/minecraft/server/command/SpreadPlayersCommand` | `class_1597` | CS | 0 | 0 | 0 | 0 | 10 |  |
| `net/minecraft/server/command/TimeCommand` | `class_2` | CS | 0 | 0 | 0 | 0 | 8 |  |
| `net/minecraft/server/command/ToggleDownfallCommand` | `class_28` | CS | 0 | 0 | 0 | 0 | 6 |  |
| `net/minecraft/server/dedicated/DedicatedServer` | `class_744` | CS | 0 | 0 | 1 | 1 | 0 | executeCommand |
| `net/minecraft/server/dedicated/MinecraftDedicatedServer` | `class_770` | CS | 0 | 0 | 1 | 1 | 34 | enableGui |
| `net/minecraft/server/dedicated/command/BanCommand` | `class_748` | CS | 0 | 0 | 0 | 0 | 7 |  |
| `net/minecraft/server/dedicated/command/BanIpCommand` | `class_747` | CS | 0 | 0 | 0 | 0 | 8 |  |
| `net/minecraft/server/dedicated/command/SaveAllCommand` | `class_762` | CS | 0 | 0 | 0 | 0 | 5 |  |
| `net/minecraft/server/dedicated/command/SaveOffCommand` | `class_763` | CS | 0 | 0 | 0 | 0 | 5 |  |
| `net/minecraft/server/dedicated/command/SaveOnCommand` | `class_764` | CS | 0 | 0 | 0 | 0 | 5 |  |
| `net/minecraft/server/dedicated/gui/DedicatedServerGui` | `class_776` | S | 0 | 0 | 0 | 0 | 1 |  |
| `net/minecraft/server/integrated/IntegratedServer` | `class_601` | C | 0 | 0 | 0 | 0 | 24 |  |
| `net/minecraft/server/network/DemoServerPlayerInteractionManager` | `class_788` | CS | 0 | 0 | 1 | 1 | 0 | a |
| `net/minecraft/server/network/PacketListenerManager` | `class_805` | CS | 0 | 0 | 0 | 0 | 5 |  |
| `net/minecraft/server/network/ServerPlayerInteractionManager` | `class_799` | CS | 5 | 3 | 4 | 1 | 13 | survivalTryHarvestBlock, tryHarvestBlock, uncheckedTryHarvestBlock |
| `net/minecraft/server/network/class_774` | `class_774` | CS | 0 | 0 | 0 | 0 | 6 |  |
| `net/minecraft/server/rcon/QueryResponseHandler` | `class_810` | CS | 0 | 0 | 0 | 0 | 12 |  |
| `net/minecraft/server/rcon/RconClient` | `class_812` | CS | 0 | 0 | 0 | 0 | 6 |  |
| `net/minecraft/server/world/ServerWorld` | `class_795` | CS | 8 | 1 | 30 | 2 | 41 | addChunkRangeToCheckForUnloadList, addChunkToCheckForUnloadList, areAnyPlayersOnServer, checkChunkShouldBeUnloaded, checkChunksToUnloadList, createSpawnPositionLocked ... |
| `net/minecraft/server/world/ServerWorldManager` | `class_791` | CS | 0 | 0 | 0 | 0 | 13 |  |
| `net/minecraft/sound/AnvilSoundGroup` | `class_1306` | CS | 0 | 0 | 1 | 0 | 3 | getStepId |
| `net/minecraft/sound/BlockSoundGroup` | `class_200` | CS | 1 | 0 | 7 | 0 | 6 | getBreakPitch, getBreakVolume, getPlacePitch, getPlaceVolume, getStepPitch, getStepVolume |
| `net/minecraft/stat/StatHandler` | `class_625` | C | 0 | 0 | 0 | 0 | 14 |  |
| `net/minecraft/stat/Stats` | `class_824` | CS | 0 | 0 | 2 | 0 | 7 | getStat |
| `net/minecraft/text/ChatMessage` | `class_1687` | CS | 0 | 0 | 1 | 0 | 28 | fromJson |
| `net/minecraft/util/Formatting` | `class_1442` | CS | 1 | 1 | 2 | 0 | 13 | strip |
| `net/minecraft/util/Identifier` | `class_1653` | C | 0 | 0 | 2 | 0 | 7 | compareTo |
| `net/minecraft/util/Language` | `class_244` | CS | 0 | 0 | 1 | 0 | 6 | load |
| `net/minecraft/util/ProgressListener` | `class_841` | CS | 0 | 0 | 0 | 0 | 0 |  |
| `net/minecraft/util/RandomVectorGenerator` | `class_936` | CS | 0 | 0 | 1 | 0 | 4 |  |
| `net/minecraft/util/UseAction` | `class_1099` | CS | 1 | 0 | 1 | 0 | 3 |  |
| `net/minecraft/util/WeightedRandomChestContent` | `class_847` | CS | 0 | 0 | 1 | 0 | 5 | addLoot |
| `net/minecraft/util/class_737` | `class_737` | CS | 0 | 0 | 0 | 0 | 4 |  |
| `net/minecraft/util/collection/LongObjectStorage` | `class_835` | CS | 1 | 0 | 0 | 0 | 15 |  |
| `net/minecraft/util/crash/provider/world/LevelSeedProvider` | `class_1290` | CS | 0 | 0 | 0 | 0 | 3 |  |
| `net/minecraft/util/crash/provider/world/LevelSpawnLocationProvider` | `class_1293` | CS | 0 | 0 | 0 | 0 | 3 |  |
| `net/minecraft/util/logging/LogManager` | `class_1555` | CS | 0 | 0 | 2 | 1 | 0 | fine, getServerLogger |
| `net/minecraft/util/logging/LogManagerImpl` | `class_1552` | CS | 0 | 0 | 2 | 1 | 10 | fine, getServerLogger |
| `net/minecraft/util/math/Axis` | `class_804` | CS | 0 | 0 | 2 | 0 | 1 | axesMatch |
| `net/minecraft/util/math/Box` | `class_231` | CS | 0 | 0 | 15 | 0 | 22 | addIntersectingBoxesToCollisionList, addToListIfIntersects, addToRayTrace, expandToInclude, makeTemporaryCopy, renderAsBlock ... |
| `net/minecraft/util/math/MathHelper` | `class_837` | CS | 4 | 0 | 13 | 0 | 27 | calculateLogBaseTwo, calculateLogBaseTwoDeBruijn, fastFloor, floorDiv, getCoordinateRandom, getPositionRandom ... |
| `net/minecraft/util/math/Vec3d` | `class_236` | CS | 0 | 0 | 12 | 0 | 19 | addVector, copyOther, createVectorHelper, distanceSquareFlat, multiply, rotateAsBlockPosAroundJToFacing ... |
<!-- END GENERATED TABLE -->
