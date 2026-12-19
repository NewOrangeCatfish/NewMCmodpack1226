# Vanilla changes: hunger, health and player status

Area: food, hunger, exhaustion, health regeneration, the fat/hunger/health penalty ladders, gloom, status effects, damage sources, sleeping rules, player data. Written in our own words from the metadata and the new method bodies in BTW CE 3.1.1's two patch files (read). Names are Legacy Fabric Yarn 1.6.4 names; BTW's own added hook names are used as they are. See [README.md](README.md) for how the patch files are read and what the tags mean.

Evidence: (read) = read from a method body or member list in the patch. (inferred) = reasoning from names and calls. (unknown) = not checked. No Mojang code is copied here.

## What BTW changes

### Hunger and food scale (read)
- `HungerManager` stores food on a finer scale: the cap in `add` is 60 where 1.6.4 uses 20, and old saves are converted on load (a save without BTW's marker `fcFoodLevelAdjusted` gets its food level multiplied by 3 and saturation reset to 0). So one vanilla shank is 3 points. The patch deletes the old accessors and rewrites `add`, `update`, `serialize`, `deserialize`.
- Eating: `FoodItem` gets a new constructor and BTW-only hooks: `getHungerRestored`, `getWolfHealAmount`, `isWolfFood`, `isMultiUsePerClick`, `doZombiesConsume` (whether zombies treat it as food). Saturation (fat) only comes from food that does not fit: the excess over 60 times the food's saturation value divided by 3, capped at 20 (corrected by the port-food-death thread after reading `HungerManager.add` in full, see Decision 5).
- Exhaustion: one point of food is spent per 1.33 exhaustion. `addExhaustion` caps stored exhaustion at 40. Every 600 ticks the server adds 0.5 exhaustion to the player (`ServerPlayerEntity.updateExhaustionWithTime`, the constants 600 and 0.5 are in the method body).
- Fat: while saturation is high compared to food level (`shouldBurnFatBeforeHunger`: saturation greater than twice (food plus 5) divided by 6), exhaustion burns saturation (0.125 per 0.5 exhaustion) instead of food. The player's fat level (`BTWStatusCategories.FAT`) is re-read at the end of every `update` and written to the player (`setFatPenaltyLevel`).
- Penalties are synced as data-watcher bytes on `PlayerEntity`: fat, hunger and health penalty levels, plus gloom level. Status effects of a BTW kind (`BTWPlayerStatuses`, `StatusCategory`) replace vanilla's one-effect-per-type view of the player: `getStatusForCategory`, `getAllActiveStatusEffects`.

### Regeneration and starvation (read)
- Natural regeneration needs food above 24 points (8 vanilla shanks), `naturalRegeneration` on, and a hurt player. It heals 1 health when a timer reaches 400 ticks times the difficulty parameter `HealthRegenDelayMultiplier`. Sleeping in a bed that `blocksHealing` (BTW `BedBlockBase`) does not heal.
- Starvation: at food 0 and saturation about 0, 1 damage every 80 ticks if difficulty is above peaceful. Damage source `STARVE` is unchanged.
- `HungerManager.update` reads the world difficulty and a BTW difficulty parameter set (`api.world.difficulty.DifficultyParam$*`). The parameters used by the classes in this area: `HealthRegenDelayMultiplier`, `HungerIntensiveActionCostMultiplier` (jump cost), `AnimalKickStrengthMultiplier`, `ShouldNetherHaveGloom`.

### Exhaustion sources (read)
- Jumping costs 0.2 exhaustion (more when sprinting), scaled by `HungerIntensiveActionCostMultiplier` (`PlayerEntity.addExhaustionForJump`).
- Harvesting a block adds exhaustion of `Item.getExhaustionOnUsedToHarvestBlock`, default 0.025 (`PlayerEntity.addHarvestBlockExhaustion`).
- Armor makes hunger cost more: `BTWAttributes.hungerCost` is read as a multiplier on every `addExhaustion` call (`getArmorExhaustionModifier`). Armor also has a weight attribute (`BTWAttributes.armorWeight`); above 10 the entity counts as weighted and `canSwim`/`canJump` fail (`LivingEntity.isWeighted`).
- Damage taken adds exhaustion through `DamageSource.getExhaustion` (the patch lists the damage-source factory methods as changed, (read) only as a list).

### Gloom (read)
- Gloom is a new darkness stat on players, 3 data-watcher fields on `PlayerEntity` plus `inGloomCounter`. The server decides `isInGloom` from: not creative or invulnerable, no night vision effect, the dimension (the Nether only if `ShouldNetherHaveGloom`), and light at the player's position (the exact light threshold sits in the method body past the part I read: (unknown)). The counter moves the level up in steps (the constant 1200 ticks is in `updateGloomState`).
- The client reacts: `ClientPlayerEntity` has constants for gloom cave sounds, growl sounds and a field-of-view change with in and out ramps (`updateGloomFOVMultiplier`, `updateGloomState`). Gloom can also cause bites (`minimumGloomBiteChance`, `maximumGloomBiteChance` on `ServerPlayerEntity`).

### Other player state (read)
- Respawn: hardcore spawn data (`hardcoreSpawnChunk`, `timeOfLastSpawnAssignment`, `timeOfLastDimensionSwitch`, `respawnAssignmentCooldownTimer`), death position and count, beacon-bound respawn (`validateBoundRespawnBeacon`, `getValidatedRespawnCoordinates`, `BeaconRespawnValidationResult`). Sleeping rule: `canSleep` (`CanSleepEnum`) is changed; bed sleeping is faster by `BED_SLEEP_SPEED_MODIFIER`.
- Equipment checks for set bonuses: soulforged helm and boots, full soulforged suit (`isWearingSoulforgedHelm`, `isWearingSoulforgedBoots`, `isWearingFullSuitSoulforgedArmor`), ender spectacles, wind mill blade as a sail (`isPlayerHoldingSail`).
- Per-player free-form storage: `getData`/`setData` with `api.world.data.DataStorage`, on `ServerPlayerEntity`, `ClientPlayerEntity`, `OtherClientPlayerEntity`.
- Crafting counts per tick (`timesCraftedThisTick`), a "special key" flag (`usingSpecialKey`), a timer-speed modifier the server can push to the client (`timerSpeedModifier`).
- Head drops and mystery meat on death (`dropHead`, `dropMysteryMeat`, `checkForHeadDrop` with a chopping-block damage source and the battleaxe).
- Drinking: `canDrink` is true only when the player has the hunger effect; `canConsume` gates eating on the hunger manager.
- `StatusEffect` gains `origColor`, `tickEveryBase`, `isNegative`, `hasIcon`, `getIconLevel`, `getFormattedDuration`; status effects can apply attribute modifiers through `EntityAttributeInstanceImpl` with an extra per-operation view (`getModifiersForOperation`).
- `PlayerInventory` hooks are in [mining.md](mining.md) (tool speed) and the achievement event for items entering the inventory is in `data/achievements.json`.

## How it maps to 1.20.1

| BTW change | 1.20.1 route |
| --- | --- |
| Food scale 0 to 60, exhaustion 1.33 per point, fat burning, 400-tick regen | Replace the food stats with our own capability on the player (not the vanilla `FoodData`). A mixin on `FoodData.tick` is the least bad option if other mods must still see a `FoodData`; the cleaner way is to cancel vanilla food ticking and run our own tick from `TickEvent.PlayerTickEvent`. Values go in a config/data file. Decision for the porting thread. (inferred) |
| `FoodItem` extras (wolf food, zombie food, multi-use) | Item properties as data: our own `FoodProperties` wrapper or item capabilities; wolf and zombie behaviour is read by mixins or events on the mob side. (inferred) |
| Difficulty parameters | A config object with one section per difficulty plus a world-level selector. No vanilla equivalent. |
| Gloom level and sounds | Server: a player capability ticked from `PlayerTickEvent`, synced with a packet or entity data. Client: sounds and FOV via `ComputeFovModifierEvent` and a client tick. |
| Penalty levels (fat, hunger, health) | Mob effects or attribute modifiers owned by us (a custom `MobEffect` per category) plus a capability to hold the level. |
| Soulforged set bonus checks | `LivingEquipmentChangeEvent` caching a flag in a capability, or a plain item check helper. |
| Hardcore respawn and beacon-bound respawn | `PlayerEvent.PlayerRespawnEvent` and `PlayerSetSpawnEvent`, plus a saved-data store for spawn state. (inferred) |
| Sleep rules | `PlayerSleepInBedEvent`, `SleepingTimeCheckEvent`, `CanContinueSleepingEvent`. |
| Status effect extras | Our own `MobEffect` subclasses and attribute modifiers; no mixin needed for new effects. |

## Unknowns
- The light threshold and cadence of gloom, and exact gloom damage numbers, were not read to the end. Needs a follow-up read of `ServerPlayerEntity.updateGloomState` and `isInGloom` (E7 owns the numbers in `data/player-systems.json`).
- Armor weight and hunger-cost numbers per armor item belong to E4 (`data/items.json`).

## Class accounting

Every patched vanilla class assigned to this area (generated by `tools/vanilla_changes_tables.py`, do not edit between the markers). Columns count BTW's additions (+), removals (-) and body replacements (~). `Side`: C = client patch, S = server patch.

<!-- BEGIN GENERATED TABLE -->
| Class (Yarn name) | Intermediary | Side | +fields | -fields | +methods | -methods | ~methods | Added hooks (BTW names, first 6) |
| --- | --- | --- | ---: | ---: | ---: | ---: | ---: | --- |
| `net/minecraft/entity/attribute/EntityAttributeInstanceImpl` | `class_1707` | CS | 0 | 0 | 2 | 0 | 13 | d, getModifiersForOperation |
| `net/minecraft/entity/damage/DamageSource` | `class_856` | CS | 0 | 0 | 0 | 0 | 28 |  |
| `net/minecraft/entity/effect/StatusEffect` | `class_860` | CS | 2 | 0 | 7 | 0 | 23 | getAttributeModifiers, getFormattedDuration, getIconLevel, getTickEveryBase, hasIcon, isNegative |
| `net/minecraft/entity/effect/StatusEffectStrings` | `class_1105` | CS | 0 | 0 | 3 | 0 | 16 | getColor, getPotionColorCache |
| `net/minecraft/entity/player/ClientPlayerEntity` | `class_518` | C | 17 | 0 | 11 | 0 | 39 | addExhaustion, addExhaustionWithoutVisualFeedback, getData, getFOVSpeedModifier, isClimbingBlock, isLocalPlayerAndHittingBlock ... |
| `net/minecraft/entity/player/ControllablePlayerEntity` | `class_481` | C | 1 | 0 | 1 | 0 | 21 | setVelocityClient |
| `net/minecraft/entity/player/HungerManager` | `class_1001` | CS | 0 | 0 | 4 | 0 | 13 | getPrevFoodLevel, setFoodLevel, setSaturationLevelClient, shouldBurnFatBeforeHunger |
| `net/minecraft/entity/player/OtherClientPlayerEntity` | `class_519` | C | 1 | 0 | 3 | 0 | 12 | getData, getMountedHeightOffset, setData |
| `net/minecraft/entity/player/PlayerEntity` | `class_988` | CS | 34 | 0 | 103 | 4 | 126 | addExhaustionForJump, addExhaustionWithoutVisualFeedback, addHarvestBlockExhaustion, addRawChatMessage, addStackToCurrentHeldStackIfEmpty, afterSpawn ... |
| `net/minecraft/entity/player/PlayerInventory` | `class_987` | CS | 1 | 0 | 10 | 3 | 37 | addItemStackToInventory, canHarvestBlock, getStrVsBlock, placeItemBackInInventory, scrollInHotbar, setCurrentItem ... |
| `net/minecraft/entity/player/ServerPlayerEntity` | `class_798` | CS | 12 | 2 | 22 | 3 | 63 | addRawChatMessage, checkForHeadDrop, customModDrops, dropMysteryMeat, getData, incrementAndGetWindowID ... |
| `net/minecraft/item/FoodItem` | `class_1065` | CS | 1 | 0 | 6 | 0 | 12 | doZombiesConsume, getHungerRestored, getWolfHealAmount, isMultiUsePerClick, isWolfFood |
| `net/minecraft/util/CanSleepEnum` | `class_989` | CS | 0 | 1 | 1 | 0 | 3 |  |
<!-- END GENERATED TABLE -->
