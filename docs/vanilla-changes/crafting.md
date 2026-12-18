# Vanilla changes: crafting, smelting, containers and menus

Area: the crafting grid, recipe types, furnace and fuel rules, brewing, enchanting, anvil, trading menu, slot and menu plumbing. Own words, from the patch metadata and new method bodies (read). BTW's own 14 recipe systems (millstone, saw, kiln, turntable, crucible and so on) live in BTW's own classes, not in the patch; they are extraction package E1. See [README.md](README.md) for the tags.

## What BTW changes

### Recipe plumbing (read)
- `RecipeDispatcher` (vanilla's crafting manager) gets new entry points: `addShapedRecipeWithCustomClass`, `addShapelessRecipes`, `createRecipe`, `createShapelessRecipe`, `findMatchingIRecipe`, `getMatchingRecipeIndex`, `getRecipes`, `removeRecipe`, `removeShapelessRecipe`. Ingredients can be tags as well as stacks: the bodies use BTW's `Tag`, `TagInstance` and `TagOrStack`.
- `RecipeType` gains `matches`, `getSecondaryOutput`, `hasSecondaryOutput`. `ShapedRecipeType` is rewritten (its `ingredients` field is removed, `recipeItems`, `condition`, `isEnabled`, `getRecipeWidth/Height`, `setSecondaryOutput`, an `id` are added). `ShapelessRecipeType` gains the same plus `transferInputNBT`. Recipes can therefore be switched off by a condition, have a second output, and be addressed by id. The dye, firework and map recipe types get ids and `matches`.
- Items take part in crafting: `Item.onUsedInCrafting`, `isConsumedInCrafting`, `isDamagedInCrafting`, `onDamagedInCrafting`, `onBrokenInCrafting`, `doesConsumeContainerItemWhenCrafted`. `ItemStack` gets `ignoreMeta`, `matches`, `matchesId` for ingredient comparison. `CraftingResultSlot` remembers the recipe that produced the output (`currentRecipe`, `setRecipe`) and hands overflow to the player or drops it (`ItemUtils.givePlayerStackOrEjectSilent`). `CraftingInventory` exposes `getInventoryWidth`, `getStackList`.
- `PlayerEntity.timesCraftedThisTick` limits crafting per tick (see [hunger.md](hunger.md)).

### Furnace, fuel and cooking (read)
- Vanilla's one fuel table is replaced by per-thing burn time: `Item.getFurnaceBurnTime`, `Block.getFurnaceBurnTime`, with setters (`setfurnaceburntime`, `setFurnaceBurnTime`) taking BTW's `FurnaceBurnTime` constants (such as `COAL`, `KINDLING`, `BLAZE_ROD`, `SHAFT`, planks per wood type). Campfire and brick oven also ask the item: `getCampfireBurnTime`, `getCanBeFedDirectlyIntoCampfire`, `getCanBeFedDirectlyIntoBrickOven`.
- `FurnaceBlockEntity` gets `BASE_BURN_TIME_MULTIPLIER`, `DEFAULT_COOK_TIME`, `getCookTimeForCurrentItem` and a side-aware slot list (`getAccessibleSlotsFromSide`) for hoppers. `SmeltingRecipeRegistry` gets `addSmelting` and a per-recipe cook-time shift map (`cookTimeBinaryShiftMap`, `getCookTimeBinaryShift`): some recipes cook in half or double time by bit shift. The numeric table is E1/E2 data.
- `FurnaceBlock`: rotates on a turntable, may transmit turntable rotation, has its own textures (full front lit and unlit) and drop-count and silk-touch hooks. Why the vanilla furnace still exists in BTW is not shown by the patch. (unknown)
- `Block.getCookTimeMultiplierInKiln`, `getOutputsWhenCookedByKiln`, `onCookedByKiLn` and the saw and turntable hooks sit on `Block` (see [blocks.md](blocks.md)).

### Brewing, enchanting, anvil, villager menu (read)
- `BrewingStandBlock` and `CauldronBlock`: new shape, rendering and hopper insertion; the brewing logic itself is not rewritten. `BrewingStandBlockEntity` and `FurnaceBlockEntity` lose `method_5355` and gain side-aware slot access.
- `EnchantingScreenHandler` counts bookshelves itself (`checkForSurroundingBookshelves`) with constants for the vanilla limits (`MAX_VANILLA_BOOKSHELF_COUNT`, range limits horizontal and vertical), so BTW changes how many shelves count. It also fires an enchant achievement event. `EnchantingTableBlock` gets a harvest-level hook and its own piston behaviour (`getPistonInteractionType`; the value was not read).
- `AnvilBlock` loses its vanilla render and break code and gains BTW's: placement, turntable rotation, drop count, silk-touch handling and a custom menu opened through `BTWMod.serverOpenCustomInterface`. `AnvilItem` is patched. The vanilla repair screen is not used (inferred from the `AnvilScreenHandler` having only a `setProperty` addition).
- `VillagerScreenHandler` syncs the trader's level and trade XP (`associatedVillagerTradeLevel`, `...XP`, `...MaxXP`) to the client; the trade code is in [mobs.md](mobs.md).
- All screen handlers gain `setProperty`; `ScreenHandler` gets merge helpers (`mergeItemStack`, `mergeItemStackFavoringHotbar`, `attemptToMergeWithSlot`), `packClickData` and an `actionId` counter; the old "player restriction" (`isNotRestricted`, `setPlayerRestriction`) is removed and replaced by `isPlayerNotUsingContainer`/`setPlayerIsPresent`.
- `CraftingTableBlock`: textures, harvest-level hook and `dropComponentItemsOnBadBreak` (breaking it with the wrong tool drops parts, with `BTWItems.sawDust` referenced). `Slot` gets `getSlotIndex`, `doDrawHoveringEffect`.

## How it maps to 1.20.1

| BTW change | 1.20.1 route |
| --- | --- |
| Shaped/shapeless recipes with conditions, ids, secondary output, tag ingredients | Data-driven: recipes as JSON in the data pack, with `conditions` (Forge conditional recipes) and tag ingredients. Secondary output needs our own `RecipeSerializer` (and `RecipeType` for BTW's 14 systems). |
| Items that are damaged or consumed in crafting | `Item.hasCraftingRemainingItem` and `getCraftingRemainingItem` for simple cases; our own recipe class for the rest. |
| Per-item fuel burn time | `FurnaceFuelBurnTimeEvent` (Forge) or the item/block `getBurnTime` override. Data in `data/` JSON, not a table in code. |
| Cook time shifts | Our own `AbstractCookingRecipe` subclass with a `cookingTime` per recipe (data). |
| Enchanting bookshelf rule | A mixin or our own enchanting menu. Our own menu is cleaner (we own it already for the infernal enchanter). |
| Anvil replacement | Our own menu/block and screen; do not touch `AnvilMenu`. |
| Villager trade menu | Our own merchant menu or `MerchantMenu` subclass; sync trade level and XP in the menu's data slots. |
| Merge helpers, click data, action id | Not needed in 1.20.1: menu click handling is already stable; keep our own `quickMoveStack` per menu. |

## Unknowns
- The actual recipe lists are in BTW's recipe classes (E1), not here.
- Whether `ScreenHandler`'s changes affect shift-click behaviour for every vanilla menu: not read in detail.

## Class accounting

Generated by `tools/vanilla_changes_tables.py` (do not edit between the markers).

<!-- BEGIN GENERATED TABLE -->
| Class (Yarn name) | Intermediary | Side | +fields | -fields | +methods | -methods | ~methods | Added hooks (BTW names, first 6) |
| --- | --- | --- | ---: | ---: | ---: | ---: | ---: | --- |
| `net/minecraft/block/AnvilBlock` | `class_1299` | CS | 1 | 4 | 18 | 9 | 6 | canPlaceBlockAt, canRotateOnTurntable, canSilkHarvest, getDropCount, getFacing, getRenderBoundingBox ... |
| `net/minecraft/block/BrewingStandBlock` | `class_111` | CS | 8 | 0 | 9 | 1 | 16 | doesBlockHopperInsert, getRenderBoundingBox, registerTextures, renderBlock, shouldRenderSide, spawnParticles |
| `net/minecraft/block/CauldronBlock` | `class_117` | CS | 3 | 0 | 5 | 0 | 16 | getTexture, registerTextures, renderBlock |
| `net/minecraft/block/CraftingTableBlock` | `class_214` | CS | 2 | 0 | 3 | 0 | 4 | dropComponentItemsOnBadBreak, getTexture, registerTextures |
| `net/minecraft/block/EnchantingTableBlock` | `class_131` | CS | 2 | 0 | 7 | 0 | 9 | displayMagicLetters, getHarvestToolLevel, getPistonInteractionType, getTexture, registerTextures, shouldRenderSide ... |
| `net/minecraft/block/FurnaceBlock` | `class_138` | CS | 4 | 0 | 14 | 1 | 14 | canRotateOnTurntable, canTransmitRotationHorizontallyOnTurntable, canTransmitRotationVerticallyOnTurntable, getCanBlockLightItemOnFire, getDropCount, getIDDroppedOnSilkTouch ... |
| `net/minecraft/block/entity/BrewingStandBlockEntity` | `class_215` | CS | 0 | 0 | 2 | 1 | 25 | getAccessibleSlotsFromSide |
| `net/minecraft/block/entity/EnchantingTableBlockEntity` | `class_219` | CS | 1 | 0 | 0 | 0 | 7 |  |
| `net/minecraft/block/entity/FurnaceBlockEntity` | `class_221` | CS | 2 | 0 | 4 | 1 | 26 | getAccessibleSlotsFromSide, getCookTimeForCurrentItem |
| `net/minecraft/inventory/CraftingInventory` | `class_1011` | CS | 0 | 0 | 2 | 0 | 15 | getInventoryWidth, getStackList |
| `net/minecraft/inventory/EnderChestInventory` | `class_1023` | CS | 0 | 0 | 1 | 0 | 8 |  |
| `net/minecraft/inventory/slot/CraftingResultSlot` | `class_1025` | CS | 1 | 0 | 2 | 0 | 6 | getCraftMatrix, setRecipe |
| `net/minecraft/inventory/slot/FurnaceOutputSlot` | `class_1017` | CS | 0 | 0 | 0 | 0 | 6 |  |
| `net/minecraft/inventory/slot/Slot` | `class_1026` | CS | 0 | 0 | 3 | 0 | 16 | doDrawHoveringEffect, getSlotIndex |
| `net/minecraft/inventory/slot/class_1019` | `class_1019` | CS | 0 | 0 | 2 | 0 | 4 | markDirty |
| `net/minecraft/item/AnvilItem` | `class_1424` | CS | 0 | 0 | 0 | 0 | 2 |  |
| `net/minecraft/recipe/ArmorDyeRecipeType` | `class_1434` | CS | 1 | 0 | 4 | 0 | 5 | getId, getSecondaryOutput, hasSecondaryOutput, matches |
| `net/minecraft/recipe/FireworkRecipeType` | `class_1435` | CS | 1 | 0 | 4 | 0 | 5 | getId, getSecondaryOutput, hasSecondaryOutput, matches |
| `net/minecraft/recipe/MapCloningRecipeType` | `class_1436` | CS | 1 | 0 | 4 | 0 | 5 | getId, getSecondaryOutput, hasSecondaryOutput, matches |
| `net/minecraft/recipe/MapUpscaleRecipeType` | `class_1437` | CS | 0 | 0 | 0 | 0 | 3 |  |
| `net/minecraft/recipe/NineGoldRecipeDispatcher` | `class_1111` | CS | 0 | 0 | 0 | 0 | 2 |  |
| `net/minecraft/recipe/RecipeDispatcher` | `class_1112` | CS | 0 | 0 | 9 | 0 | 5 | addShapedRecipeWithCustomClass, addShapelessRecipes, createRecipe, createShapelessRecipe, findMatchingIRecipe, getMatchingRecipeIndex ... |
| `net/minecraft/recipe/RecipeType` | `class_1114` | CS | 0 | 0 | 3 | 0 | 0 | getSecondaryOutput, hasSecondaryOutput, matches |
| `net/minecraft/recipe/ShapedRecipeType` | `class_1115` | CS | 5 | 1 | 13 | 1 | 6 | getId, getRecipeHeight, getRecipeItems, getRecipeWidth, getSecondaryOutput, hasSecondaryOutput ... |
| `net/minecraft/recipe/ShapelessRecipeType` | `class_1116` | CS | 4 | 0 | 12 | 0 | 5 | getId, getRecipeItems, getSecondaryOutput, hasSecondaryOutput, isEnabled, matches ... |
| `net/minecraft/recipe/SmeltingRecipeRegistry` | `class_1110` | CS | 1 | 0 | 2 | 0 | 5 | addSmelting, getCookTimeBinaryShift |
| `net/minecraft/screen/AnvilScreenHandler` | `class_1421` | CS | 0 | 0 | 1 | 0 | 11 | setProperty |
| `net/minecraft/screen/BeaconScreenHandler` | `class_1419` | CS | 0 | 0 | 1 | 0 | 6 | setProperty |
| `net/minecraft/screen/BrewingScreenHandler` | `class_1003` | CS | 0 | 0 | 1 | 0 | 6 | setProperty |
| `net/minecraft/screen/CraftingScreenHandler` | `class_1012` | CS | 0 | 0 | 0 | 0 | 6 |  |
| `net/minecraft/screen/EnchantingScreenHandler` | `class_1013` | CS | 3 | 0 | 4 | 0 | 9 | checkForSurroundingBookshelves, setProperty |
| `net/minecraft/screen/FurnaceScreenHandler` | `class_1016` | CS | 0 | 0 | 1 | 0 | 6 | setProperty |
| `net/minecraft/screen/PlayerScreenHandler` | `class_1018` | CS | 0 | 0 | 1 | 0 | 6 | getPlayer |
| `net/minecraft/screen/ScreenHandler` | `class_1002` | CS | 1 | 0 | 11 | 2 | 29 | attemptToMergeWithSlot, attemptToMergeWithSlotIfEmpty, getNextActionId, isPlayerNotUsingContainer, mergeItemStack, mergeItemStackFavoringHotbar ... |
| `net/minecraft/screen/ScreenHandlerListener` | `class_1006` | CS | 0 | 0 | 0 | 0 | 0 |  |
| `net/minecraft/screen/VillagerScreenHandler` | `class_1021` | CS | 3 | 0 | 4 | 0 | 10 | detectAndSendChangesToBTSMTradeVariables, onCrafterAdded, sendProgressBarUpdateToAllCrafters, setProperty |
<!-- END GENERATED TABLE -->
