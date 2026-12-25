# Vanilla changes: mining, tools, enchanting rules

Area: how fast blocks break, which tool works on which block, harvest levels, tool materials, enchantment rules, bows, shears, swords. Own words, from the patch metadata and new method bodies (read). See [README.md](README.md) for the tags. Names are Yarn 1.6.4 names; BTW's added hook names are kept as they are.

## What BTW changes

### The tool model is replaced (read)
- Vanilla asks the item "is this block effective for you?" and "what is your speed multiplier?". BTW removes `Item.isEffectiveOn`, `Item.getMiningSpeedMultiplier` and `ToolItem.getMiningSpeedMultiplier`/`PickaxeItem.isEffectiveOn` and so on, and adds a different trio on `Item`: `getStrVsBlock(stack, world, block, x, y, z)`, `canHarvestBlock(stack, world, block, x, y, z)` and `isEfficientVsBlock(...)`. The position arguments let a block decide by its metadata or neighbours. `ItemStack` and `PlayerInventory` forward the same calls (`ItemStack.getStrVsBlock`, `ItemStack.canHarvestBlock`, `PlayerInventory.getStrVsBlock`, `PlayerInventory.canHarvestBlock`), and `PlayerEntity.getCurrentPlayerStrVsBlock` is rewritten to call them.
- Blocks declare their tool in the block, not in the tool: `Block` gets boolean flags `picksEffectiveOn`, `axesEffectiveOn`, `shovelsEffectiveOn`, `hoesEffectiveOn`, `chiselsEffectiveOn`, `chiselsCanHarvest`, with setters and readers (`setPicksEffectiveOn`, `arePicksEffectiveOn`, ...). `Item` gets static helpers `setAllPicksToBeEffectiveVsBlock`, `setAllAxesToBeEffectiveVsBlock`, `setAllShovelsToBeEffectiveVsBlock`. `Material` also carries `axesEfficientOn` and `axesTreatAsVegetation`.
- Harvest level: `Block.getHarvestToolLevel` and `Block.getEfficientToolLevel` return the tool level a block needs, per block position. So BTW decides "can this tool harvest this block at all" separately from "is this tool fast on it". (read; the number per block is E3 data)
- `ToolItem` gains `getStrVsBlock`, `getToolMaterial`, `isHandheld`. `SwordItem` is rewritten: cobweb breaks at 15 times and only a sword may harvest it; plant-like materials get 1.5 times (the constants 15.0 and 1.5 are in `SwordItem.getStrVsBlock`).
- `ToolMaterial` gets a new material `SOULFORGED_STEEL` and two per-material numbers for the infernal enchanter: `infernalMaxNumEnchants`, `infernalMaxEnchantmentCost`. `Item` carries the same two as setters so single items can override (`setInfernalMaxNumEnchants`, `setInfernalMaxEnchantmentCost`).

### Mining speed modifiers (read)
- `PlayerEntity.getCurrentPlayerStrVsBlock` multiplies by the Efficiency level (`EnchantmentHelper.getEfficiency`), then applies haste and mining fatigue (the constants 0.08 and 0.2 appear next to those two checks; how they combine was not transcribed: (unknown)). Status effects now declare `affectsMiningSpeed`; the player caches a `currentMiningSpeedModifier` updated by `updateMiningSpeedModifier` from all active BTW statuses.
- Mining costs hunger: see [hunger.md](hunger.md) (`addHarvestBlockExhaustion`, default 0.025, `Item.getExhaustionOnUsedToHarvestBlock`).
- The server keeps harvesting state per player: `ServerPlayerInteractionManager` gets `harvestingFromFacing`, `partiallyDestroyedBlockX/Y/Z`, `itemCooldowns` and new methods `survivalTryHarvestBlock`, `tryHarvestBlock`, `uncheckedTryHarvestBlock`. A network packet `handleStartBlockHarvest` tells the server when breaking starts. This is where BTW makes breaking with the wrong tool special (see next point). (read names, inferred purpose)
- Wrong tool: `Block.onBlockDestroyedWithImproperTool`, `onDirtDugWithImproperTool`, `onDirtSlabDugWithImproperTool`, `notifyNeighborDirtDugWithImproperTool`, `onNeighborDirtDugWithImproperTool` exist. The pattern is: digging dirt without a shovel disturbs the neighbour blocks (loose dirt can fall). (inferred from names and the call chain)
- `Block.canToolsStickInBlock` and `canToolStickInBlockSpecialCase` exist; from the names they decide whether a tool can get stuck in a block (inferred).

### Enchantments (read)
- `Enchantment` gets `canBeAppliedByVanillaEnchanter`: some enchantments only come from BTW's infernal enchanter. `EfficiencyEnchantment` and `SilkTouchEnchantment` get new level/power ranges. `EnchantmentHelper` is rewritten (24 methods) and reads two BTW beacon-style potions, `BTWMod.potionFortune` and `potionLooting`, in addition to enchantments.
- `Item.isEnchantmentApplicable` is a new hook so items can refuse enchantments; `ArmorItem`, `BowItem`, `ShearsItem` override it.

### Weapons and gear (read)
- `BowItem`: arrows are taken from the hotbar (`getFirstArrowStackInHotbar`), the arrow item decides the entity (`createArrowEntityForItem`; the body refers to `RottenArrowEntity` and `InfiniteArrowEntity`), pull strength maps to velocity (`getPullStrengthToArrowVelocityMultiplier`), enchantments apply (`applyBowEnchantmentsToArrow`). The bow also burns as furnace fuel (`FurnaceBurnTime.SHAFT`), which is a crafting-table thing: see [crafting.md](crafting.md).
- `ShearsItem`: gets all the new tool hooks, can be damaged in crafting, and has special block cases (blood wood leaves, hemp crop, web, wool slabs).
- `ArmorItem` and `ArmorMaterial`: texture and colour hooks only plus `isEnchantmentApplicable`; the numbers (protection, weight) are BTW data, E4.
- `HoeItem`, `AxeItem`, `PickaxeItem`, `ShovelItem`: constructors are adapted to the new tool model; no new game rule found beyond the hooks above.

## How it maps to 1.20.1

| BTW change | 1.20.1 route |
| --- | --- |
| Block says which tool class is effective | Block tags: `minecraft:mineable/pickaxe` etc. plus our own tags for chisel and for "any tool is slow". Tags are data pack JSON and also readable by other mods. |
| Harvest level per block position | `needs_*_tool` tags give a fixed level. Per-position levels (by metadata) become blockstate properties read by our own `TierSortingRegistry` tier, or a `LivingEntity` harvest check via `PlayerEvent.HarvestCheck`. Use the event for the exceptions. (inferred) |
| Mining speed per item and block | `PlayerEvent.BreakSpeed` for the per-position numbers; base speeds in item `Tier` objects. |
| Wrong-tool dirt disturbance | `BlockEvent.BreakEvent` or the block class's own `playerWillDestroy`; no mixin needed if we own the block classes. |
| Tool material `SOULFORGED_STEEL` | A new `Tier` registered with `TierSortingRegistry`, numbers from `data/items.json`. |
| Infernal enchanter limits per tool | Item property read by our enchanter menu. |
| `canBeAppliedByVanillaEnchanter` | `Enchantment.canApplyAtEnchantingTable` override, or `EnchantmentHelper` is bypassed by our table menu. Use the Forge hook `IForgeEnchantment` if available, else mixin. |
| Efficiency/Silk Touch ranges | Our own `Enchantment` subclasses replace the vanilla ones in the registry only if wanted; otherwise leave vanilla and add our own enchantments. Decision for the porting thread. |
| Bow rewrite (hotbar arrows, rotten and infinite arrows) | Item class of our own plus `ArrowLooseEvent` / `ArrowNockEvent`; arrows are our own entities. |
| Harvest packet (`handleStartBlockHarvest`) | Our own `SimpleChannel` packet, or `PlayerInteractEvent.LeftClickBlock` for the start. |

## Unknowns
- Per-block harvest levels and speeds (E3, `data/blocks.json`).
- The exact haste and fatigue formula in `getCurrentPlayerStrVsBlock`.
- Whether the Efficiency enchantment's new ranges change level caps for the vanilla table (the numbers are inside `EfficiencyEnchantment.getMinimumPower`, not read).

## Class accounting

Generated by `tools/vanilla_changes_tables.py` (do not edit between the markers).

<!-- BEGIN GENERATED TABLE -->
| Class (Yarn name) | Intermediary | Side | +fields | -fields | +methods | -methods | ~methods | Added hooks (BTW names, first 6) |
| --- | --- | --- | ---: | ---: | ---: | ---: | ---: | --- |
| `net/minecraft/enchantment/EfficiencyEnchantment` | `class_1126` | CS | 0 | 0 | 0 | 0 | 5 |  |
| `net/minecraft/enchantment/Enchantment` | `class_1127` | CS | 1 | 0 | 1 | 0 | 14 | canBeAppliedByVanillaEnchanter |
| `net/minecraft/enchantment/EnchantmentHelper` | `class_1129` | CS | 0 | 0 | 1 | 0 | 23 |  |
| `net/minecraft/enchantment/SilkTouchEnchantment` | `class_1141` | CS | 0 | 0 | 0 | 0 | 6 |  |
| `net/minecraft/item/ArmorItem` | `class_1028` | CS | 2 | 0 | 6 | 0 | 15 | getDisplayColor, isEnchantmentApplicable, registerTextures |
| `net/minecraft/item/ArmorMaterial` | `class_1029` | CS | 0 | 0 | 1 | 0 | 7 |  |
| `net/minecraft/item/AxeItem` | `class_1067` | CS | 0 | 0 | 1 | 1 | 0 | a |
| `net/minecraft/item/BowItem` | `class_1033` | CS | 1 | 0 | 13 | 0 | 9 | applyBowEnchantmentsToArrow, canItemBeFiredAsArrow, createArrowEntityForItem, getAnimationIcon, getCurrentPullStrength, getDrawIcon ... |
| `net/minecraft/item/HoeItem` | `class_1068` | CS | 0 | 0 | 1 | 0 | 4 | isHandheld |
| `net/minecraft/item/PickaxeItem` | `class_1078` | CS | 0 | 0 | 2 | 2 | 0 | a |
| `net/minecraft/item/ShearsItem` | `class_1089` | CS | 0 | 0 | 9 | 2 | 2 | canHarvestBlock, getEnchantability, getStrVsBlock, isDamagedInCrafting, isEfficientVsBlock, isEnchantmentApplicable ... |
| `net/minecraft/item/ShovelItem` | `class_1090` | CS | 0 | 0 | 1 | 1 | 0 | a |
| `net/minecraft/item/SwordItem` | `class_1101` | CS | 0 | 0 | 3 | 2 | 12 | canHarvestBlock, getStrVsBlock, isHandheld |
| `net/minecraft/item/ToolItem` | `class_1054` | CS | 0 | 0 | 3 | 1 | 8 | getStrVsBlock, getToolMaterial, isHandheld |
| `net/minecraft/item/ToolMaterial` | `class_1070` | CS | 3 | 0 | 4 | 1 | 8 | getInfernalMaxEnchantmentCost, getInfernalMaxNumEnchants |
<!-- END GENERATED TABLE -->
