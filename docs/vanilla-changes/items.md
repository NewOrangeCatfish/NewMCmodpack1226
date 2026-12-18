# Vanilla changes: items

Area: patched classes under `item/` that are not tools, armor or food (those are in [mining.md](mining.md) and [hunger.md](hunger.md)). Own words, from the patch metadata and new method bodies (read). See [README.md](README.md) for the tags. Item numbers are extraction package E4 (`data/items.json`).

## What BTW changes

### `Item` and `ItemStack` get the same kind of hooks as `Block` (read)
- `Item` gets 85 new members. Groups:
  - Tool model: `getStrVsBlock`, `canHarvestBlock`, `isEfficientVsBlock`, `getExhaustionOnUsedToHarvestBlock` (see [mining.md](mining.md)).
  - Crafting: `onUsedInCrafting`, `isConsumedInCrafting`, `isDamagedInCrafting`, `onDamagedInCrafting`, `onBrokenInCrafting`, `doesConsumeContainerItemWhenCrafted` (see [crafting.md](crafting.md)).
  - Fuel and fire: `getFurnaceBurnTime`, `getCampfireBurnTime`, `getCanBeFedDirectlyIntoCampfire`, `getCanBeFedDirectlyIntoBrickOven`, `getCanItemStartFireOnUse`, `getCanItemBeSetOnFireOnUse`, `isIncineratedInCrucible` and its setters.
  - Use: `getItemUseWarmupDuration` (default 7), `getItemRightClickCooldown` and `setItemRightClickCooldown` (a per-item cooldown in ticks, stored as a long), `updateUsingItem`, `ignoreDamageWhenComparingDuringUse`, `isMultiUsePerClick`, `canItemBeUsedByPlayer`, `onItemUsedByBlockDispenser`, `shouldApplyAttributesWhenHeld`, `shouldApplyAttributesWhenWorn` (items can carry attribute modifiers when held or worn), `isHandheld`, `shouldRotate`.
  - Entity form: `getCustomItemEntity`, `setCustomItemEntity`, `createItemAsEntityInWorld`, `onUpdateAsItemEntity` (items can spawn as special entities, for example a stack of blasting oil), `getBuoyancy` and setters.
  - Animal feed: pig, chicken and herbivore food values (`setPigFoodValue`, `getChickenFoodValue`, `setAsBasicHerbivoreFood`, base value 6400 as seen in the setters).
  - Infernal enchanter limits (`setInfernalMaxNumEnchants`, `setInfernalMaxEnchantmentCost`).
  - Display: `getAnimationIcon`, `getHopperFilterIcon`, `getDisplayColor`, texture registration, `hideFromEMI` (an EMI integration), `getModId` and `setModID`, the filterable-size constants (`FILTERABLE_NARROW`, `...THIN`, `...SMALL`, `...FINE`, `...SOLID_BLOCK`) for hopper filters.
  - Removed: the `MINECART_TNT` static and `Item.getMiningSpeedMultiplier`/`isEffectiveOn`.
- `ItemStack` gets `ignoreMeta`, matching helpers (`matches`, `matchesId`, `isEqual`, `isItemEqual`), `getTimeOfLastUse`/`setTimeOfLastUse`, `getAccumulatedChance`/`setAccumulatedChance` (a per-stack chance counter), `getStackSize`/`setStackSize`, and fires achievement events (eaten, item used, item used on entity).
- `BlockItem` (items that place blocks): asks the block for furnace burn time, buoyancy, food values and filter icon, so block items follow block properties. `PlaceableItem`, `StoneSlabItem` (place rules), `WallHangableItem` and `WoodenDoorItem` (placement sounds).

### Specific items (read)
- `DyeItem`: bone meal gets `applyBoneMeal` and `creativeGrow`; cocoa powder gets its own icon; colour indices through BTW's `Color`.
- `SkullItem`: types `PLAYER`, `CREEPER`, `INFUSED`, `WITHER_SKELETON`, `ZOMBIE`, `SKELETON` as constants.
- `PotionItem`: 14 new members (instant effects, multi-use per click, dispenser use, colour and glint).
- `FishingRodItem` (bait event, cast icon), `NameTagItem` (opens BTW's rename container), `EnchantedBookItem` (tooltip, enchantments, rarity), `MusicDiscItem` (descriptions), `FilledMapItem` and `EmptyMapItem` (tooltip), `BoatItem` and `MinecartItem` (dispenser use), `GlassBottleItem` (hits water and lava), `CarrotOnAStickItem` (handheld), `SpawnEggItem` (display colour, sets an entity variant through `VariantComponent.set`), `SignItem`, `BedItem`, `BucketItem`, `LilyPadItem`, `SnowLayerItem`, `SnowballItem`, `EnderPearlItem`, `EnderEyeItem`, `FireChargeItem`, `CropItem`, `SeedItem`, `RedstoneItem`, `NetworkSyncedItem`, `BookItem`, `AnvilItem`: patched, most with small constructor or rule changes that the member lists do not explain. (unknown)
- `ItemGroup` (creative tabs) gets ids, columns, enchantments and book display; `MapState` adds visibility rules for locations on a map.

## How it maps to 1.20.1

| BTW change | 1.20.1 route |
| --- | --- |
| Hooks on every item | Our own item base class for BTW items. For vanilla items use `IForgeItem` hooks (`getBurnTime`, `getCraftingRemainingItem`, `onEntityItemUpdate`, `createEntity`) and events. |
| Per-item cooldown | `Player.getCooldowns()` (`ItemCooldowns`), already built in, in ticks. |
| Attributes when held or worn | `ItemAttributeModifierEvent` and `Item.getDefaultAttributeModifiers(EquipmentSlot)`. |
| Custom item entity | `Item.createEntity` (Forge) and `onEntityItemUpdate`. |
| Animal food values | An item tag per animal plus a data value; goals read the data. |
| Filterable sizes for hopper filters | Our own filter block entity; item property in data. |
| Stack accumulated chance and last-use time | Item NBT tags or a stack capability. |
| Skull types, spawn egg variants | Data components are not in 1.20.1: use NBT on the item or separate items. |
| Creative tab layout | `CreativeModeTab` registration, `BuildCreativeModeTabContentsEvent`. |

## Unknowns
- The list of unexplained small patches above.
- Numbers (E4).

## Class accounting

Generated by `tools/vanilla_changes_tables.py` (do not edit between the markers).

<!-- BEGIN GENERATED TABLE -->
| Class (Yarn name) | Intermediary | Side | +fields | -fields | +methods | -methods | ~methods | Added hooks (BTW names, first 6) |
| --- | --- | --- | ---: | ---: | ---: | ---: | ---: | --- |
| `net/minecraft/item/BedItem` | `class_1030` | S | 0 | 0 | 0 | 0 | 1 |  |
| `net/minecraft/item/BlockItem` | `class_1096` | CS | 2 | 1 | 19 | 2 | 9 | getBuoyancy, getChickenFoodValue, getDisplayColor, getFurnaceBurnTime, getHerbivoreFoodValue, getHopperFilterIcon ... |
| `net/minecraft/item/BoatItem` | `class_1031` | CS | 0 | 0 | 1 | 0 | 2 | onItemUsedByBlockDispenser |
| `net/minecraft/item/BookItem` | `class_1425` | CS | 0 | 0 | 0 | 0 | 3 |  |
| `net/minecraft/item/BucketItem` | `class_1036` | S | 0 | 0 | 0 | 0 | 1 |  |
| `net/minecraft/item/CarrotOnAStickItem` | `class_1426` | CS | 0 | 0 | 2 | 0 | 4 | isHandheld, shouldRotate |
| `net/minecraft/item/CropItem` | `class_1432` | S | 0 | 0 | 0 | 0 | 1 |  |
| `net/minecraft/item/DyeItem` | `class_1056` | CS | 2 | 0 | 6 | 1 | 8 | applyBoneMeal, creativeGrow, getTexture, registerTextures |
| `net/minecraft/item/EmptyMapItem` | `class_1427` | CS | 0 | 0 | 1 | 0 | 2 | appendTooltip |
| `net/minecraft/item/EnchantedBookItem` | `class_1428` | CS | 0 | 0 | 6 | 0 | 11 | appendTooltip, getEnchantments, getRarity, hasEnchantmentGlint, initializeStackOnGiveCommand, onStartUse |
| `net/minecraft/item/EnderEyeItem` | `class_1058` | CS | 0 | 0 | 0 | 0 | 3 |  |
| `net/minecraft/item/EnderPearlItem` | `class_1059` | CS | 0 | 0 | 0 | 0 | 2 |  |
| `net/minecraft/item/FilledMapItem` | `class_1073` | CS | 0 | 0 | 3 | 1 | 7 | appendTooltip, onUpdate |
| `net/minecraft/item/FireChargeItem` | `class_1062` | CS | 0 | 0 | 0 | 0 | 2 |  |
| `net/minecraft/item/FishingRodItem` | `class_1063` | CS | 1 | 0 | 6 | 0 | 6 | getAnimationIcon, getCastIcon, getCastTexture, isHandheld, registerTextures, shouldRotate |
| `net/minecraft/item/GlassBottleItem` | `class_1032` | CS | 0 | 0 | 2 | 0 | 4 | getTexture, registerTextures |
| `net/minecraft/item/Item` | `class_1069` | CS | 24 | 1 | 85 | 3 | 60 | appendTooltip, canHarvestBlock, canItemBeUsedByPlayer, createItemAsEntityInWorld, doZombiesConsume, doesConsumeContainerItemWhenCrafted ... |
| `net/minecraft/item/ItemStack` | `class_1071` | CS | 1 | 0 | 23 | 3 | 66 | canHarvestBlock, copy, getAccumulatedChance, getRarity, getStackSize, getStrVsBlock ... |
| `net/minecraft/item/LilyPadItem` | `class_1100` | S | 0 | 0 | 0 | 0 | 1 |  |
| `net/minecraft/item/MinecartItem` | `class_1075` | CS | 0 | 0 | 1 | 0 | 2 | onItemUsedByBlockDispenser |
| `net/minecraft/item/MusicDiscItem` | `class_1082` | CS | 0 | 0 | 5 | 0 | 7 | appendTooltip, getByName, getDescription, getRarity, getTexture |
| `net/minecraft/item/NameTagItem` | `class_1725` | CS | 0 | 0 | 1 | 0 | 2 | onStartUse |
| `net/minecraft/item/NetworkSyncedItem` | `class_1040` | CS | 0 | 0 | 0 | 0 | 3 |  |
| `net/minecraft/item/PlaceableItem` | `class_1097` | CS | 0 | 1 | 1 | 1 | 1 |  |
| `net/minecraft/item/PotionItem` | `class_1080` | CS | 3 | 0 | 14 | 0 | 21 | appendTooltip, getColor, getDisplayColor, getTexture, hasEnchantmentGlint, isInstant ... |
| `net/minecraft/item/RedstoneItem` | `class_1083` | S | 0 | 0 | 0 | 0 | 1 |  |
| `net/minecraft/item/SeedItem` | `class_1087` | S | 0 | 0 | 0 | 0 | 1 |  |
| `net/minecraft/item/SignItem` | `class_1091` | CS | 0 | 0 | 0 | 0 | 2 |  |
| `net/minecraft/item/SkullItem` | `class_1433` | CS | 7 | 0 | 3 | 0 | 9 | getTexture, registerTextures |
| `net/minecraft/item/SnowLayerItem` | `class_1585` | CS | 0 | 0 | 0 | 0 | 2 |  |
| `net/minecraft/item/SnowballItem` | `class_1093` | CS | 0 | 0 | 0 | 0 | 2 |  |
| `net/minecraft/item/SpawnEggItem` | `class_1076` | CS | 1 | 0 | 5 | 0 | 10 | getDisplayColor, registerTextures |
| `net/minecraft/item/StoneSlabItem` | `class_1095` | CS | 0 | 0 | 2 | 1 | 6 | canPlaceItemBlockOnSide, getTexture |
| `net/minecraft/item/WallHangableItem` | `class_1431` | CS | 0 | 0 | 1 | 0 | 3 | placementSoundFX |
| `net/minecraft/item/WoodenDoorItem` | `class_1055` | CS | 0 | 0 | 1 | 0 | 3 | doorPlaceSFX |
| `net/minecraft/item/itemgroup/ItemGroup` | `class_1041` | CS | 1 | 1 | 14 | 0 | 19 | containsEnchantments, getColumn, getEnchantments, getIconMeta, getId, getIndex ... |
| `net/minecraft/item/map/MapState` | `class_89` | CS | 0 | 0 | 3 | 0 | 9 | isEntityLocationVisibleOnMap, isLocationVisibleOnMap |
<!-- END GENERATED TABLE -->
