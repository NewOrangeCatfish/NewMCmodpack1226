# Thread: port BTW cooking and heat machines

Branch `claude/project-thread-bs0vfj`, from `dev`. Evidence tags: (ran) measured, (read) read from a file, (inferred) reasoning, (unknown) not checked.

## Result

The heat and cooking machines exist as native 1.20.1 Forge code (blocks, block entities, menus, screens, block states, models, loot, tags, language file). Round 1 is on `dev` (PR 17 and 22). Round 2 (this branch) is described below. The thread added 15 JUnit tests and about 30 GameTests. (ran, details below)

All code is under `io.github.neworangecatfish.btcf.heat`. Numbers come from `data/machines.json`; each class says which entry.

| Machine | Code | What is done | Test (ran) |
| --- | --- | --- | --- |
| Hibachi | `block/HibachiBlock` | LIT property, redstone signal on it or above lights a fire on top, no signal puts it out, in the three `infiniburn` tags so the fire never burns out | `hibachiLightsFireWithSignal` |
| Bellows | `block/BellowsBlock` | contracts and blows on power, stokes fire along 3 blocks front and sides but only over a lit hibachi, stops at the first solid block, pushes item entities | `bellowsStokesFireOverHibachiOnly`, `bellowsStopsAtSolidBlock` |
| Stoked fire | `block/StokedFireBlock` | counter 0 to 2, 42 plus up to 9 ticks per step, back to plain fire at 3, vanishes without a lit hibachi, turns loose brick above into kiln | `stokedFireCountsThenRevertsToFire`, `stokedFireVanishesWithoutHibachi`, `stokedFireTurnsLooseBrickIntoKiln` |
| Kiln and loose brick | `block/KilnBlock` | 16 steps in the COOK property, step wait 160 down to 40 from the stoked ring times recipe multiplier, needs 3 wall blocks, reverts to loose brick without stoked fire | `kilnCooksBlockInSixteenSteps`, `kilnStepTimeFollowsStokedRing`, `kilnWithoutFireRevertsToLooseBrick`, `kilnNeedsThreeWalls` |
| Cauldron | `entity/CauldronBlockEntity` | 9 slots (3x3 screen), progress 4350 at fire factor 5 to 29, recipes, cooks one uncooked food, foul food with dung, stoked recipes, explosion | `cauldronHeatFollowsFireAndRing`, `cauldronRecipeCompletes`, `cauldronCooksOneFoodItem`, `stokedCauldronRecipeNeedsStokedFire`, `cauldronWithExplosivesExplodesOnStokedFire`, `vesselNoFireNoProgress` |
| Crucible | `entity/CrucibleBlockEntity` | stoked recipes, destroys one item of a tagged stack, explosion | `stokedCrucibleRecipeAndIncineration` |
| Campfire | `block/CampfireBlock`, `entity/CampfireBlockEntity` | levels 0 to 3, fuel x16, warm-up 200, large burns 2 per tick, holds one item (4800 ticks), rain and fire spread chances | `campfireWarmsUpThenCooksFood`, `campfireSmallFireDoesNotCook`, `campfireHeatsCauldronOnlyAtMediumOrLarge` |
| Brick oven | `block/OvenBlock`, `entity/OvenBlockEntity` | fuel reserve up to 14200 that does not burn until lit by hand, burn x2 x4, cook `400 << shift` x4, menu and screen | `ovenCooksAtQuadrupleTime`, `ovenFuelReserveDoesNotBurnUntilLit` |
| Furnace change | `HeatEvents` | burn time x2 for all furnace types | `furnaceFuelBurnsTwiceAsLong` |
| Soulforge | `block/SoulforgeBlock`, `entity/SoulforgeBlockEntity`, `menu/SoulforgeMenu` | facing, 10/16 thick, mould mask block entity, 4x4 grid menu, result slot, shaped recipes anywhere in the grid, grid returned on close | `soulforgeGridCraftsShapedRecipe` |

Pure logic with JUnit (`HeatMathTest`, 15 tests): fire factor, cook ticks, explosion power, kiln times, oven and furnace times, oven fuel intake, vessel progress and the stoked cooldown rule, campfire levels, smoulder, fuel cap.

## Seams to the other threads (important for merging)

1. **Recipes (wired to the recipe-type port).** `heat/recipe/HeatRecipes` is the only place the machines look up recipes. It checks the in-code lists first (empty by default, the GameTests fill them) and then `recipe.BtcfRecipes` (datapack recipe types from PR 18: bulk systems for cauldron, stoked cauldron, crucible, stoked crucible, kiln, soulforge). Cauldron food cooking and the campfire use the vanilla smelting and campfire recipe types, which PR 18 fills with BTW's rows. Only 38 of the data recipes load today because most name btcf items nobody registered yet (see STATE.md). Every vessel tick sorts the bulk recipes of its type (about 115 for the cauldron); fine for now, cache per reload if it shows in profiling. (ran: GameTests; read: `BtcfRecipes`)
2. **Mechanical power (wired).** The power port landed on `dev` while this thread ran. `BellowsBlock` and `VesselBlock` now implement `power.MechanicalConsumer` (bellows: any side but its front and the top; vessels: the 4 horizontal sides, ignore overpower, per `data/power.json`). `heat/MechPower.source` defaults to `power.MechPower.isPowered`; `MechPower.force` pins an answer per position (used by the tests). A powered vessel spills 8 items per tick away from the powered side. Not done: a powered vessel breaking the axle on the opposite side and other horizontal axles (read in `data/power.json`, unknown if needed). (ran: `bellowsAndVesselAcceptPowerSides`, `poweredVesselTipsItemsOut`)
3. **Registry ids.** This thread registers these ids itself, from `heat/HeatRegistry`: `hibachi`, `bellows`, `stoked_fire`, `loose_brick`, `kiln`, `cauldron`, `crucible`, `campfire`, `oven`, `soulforge` (blocks, block items except stoked fire), block entity types `cauldron`, `crucible`, `campfire`, `oven`, menu types `vessel`, `oven`, `soulforge`. If the block registration thread registers any of these, a duplicate id crashes at load: drop one side. `HeatRegistry.register(bus)` is called from `BtcfMod`. (ran: builds and boots)
4. **Items by id, looked up at run time, absent means skip:** `btcf:hellfire_dust`, `btcf:blasting_oil` (explosion power), `btcf:foul_food` (dung rule), `btcf:burned_meat` (large campfire burns food). The item thread should register these ids or change the strings in `VesselBlockEntity`, `CauldronBlockEntity`, `CampfireBlockEntity`.
5. **Tags (data, `data/btcf/tags`).** Items: `vessel_keeps`, `incinerated_in_crucible`, `dung`, `never_foul`, `oven_shift_2`, `oven_shift_3`. Blocks: `loose_kiln_bricks`, `kiln_walls`. Entries are optional (`required: false`), so missing ids do not break loading. The item thread should fill them (bricks, unfired bricks, ore chunks, dung).

## Round 2 (textures, furnace time, vessel slots, soulforge entity)

- **Vanilla furnace cook time, no mixin.** `AbstractCookingRecipeMixin` runs after every recipe load (reload listener plus server start) and sets every `minecraft`-namespace smelting recipe that is still at the vanilla 200 to 400 (`400 << 0`), by reflection on the one int field of `AbstractCookingRecipe`. Recipes of this mod already carry `400 << shift` from the recipe generator. A mixin would need refmap and AP setup that the project does not have; this needed none. GameTest `vanillaFurnaceRecipesTake400Ticks` checks that no vanilla smelting recipe stays at 200. The oven now takes the time from the recipe (times 4), so the `oven_shift_*` tags were removed. (ran)
- **BTW CE textures.** `tools/gen_heat_assets.py` (needs `work/`) copies the machine block textures and the two GUI textures unchanged into `assets/btcf/textures`, and writes models and block states: hibachi, bellows (normal and compressed), cauldron and crucible, loose brick, kiln with 7 cook overlays, oven (lit and unlit front), campfire (4 levels with flame, spit, supports), soulforge, stoked fire (animated). Credited in `CREDITS.md`. A script check confirmed that every block state, model parent and `btcf:` texture reference resolves (ran). No client ever rendered them, so proportions and look are unverified. (unknown)
- **Vessel GUI is 3x3, not 27 slots.** Read in `CookingVesselContainer`: BTW shows only 3x3 slots at (62, 43), stores outputs in the same slots (`addItemStackToInventoryInSlotRange(0, 8)`) and throws what does not fit out above the vessel. `data/machines.json` ("output_slots 9 to 26", 27 slots) is therefore misleading: the array is 27 long but only 0 to 8 are ever used. The port has 9 slots, outputs merge into them, overflow is dropped above the vessel, and the screen uses BTW's texture, layout and fire icon. (read, ran: `vesselOverflowIsThrownOutAbove`)
- **The "anvil" block entity is the soulforge's.** `AnvilTileEntity` ("fcAnvil") is created by `SoulforgeBlock`. Its 16 bits mean "this cell of the 4x4 grid held a mould item": opening the soulforge puts a mould item in each set cell and clears the mask, breaking the block drops one mould per set bit. In BTW CE 3.1.1 nothing sets a bit any more, so this is a legacy path for old worlds. Ported as `SoulforgeBlockEntity` (mask, save/load, eject, restore on open; the mould item is looked up as `btcf:mould` and skipped while it is not registered). The separate `AnvilBlock` (plain anvil with a workbench screen) is not ported. The soulforge is now directional and 10/16 thick like BTW, and the screen uses BTW's texture and slot positions. (read, ran: `soulforgeKeepsMouldMask`)

## Not done, and why

- Visual and GUI check in a client (models, textures, screens). Rows stay `needs-playtest`.
- Oven fuel level overlay (`oven_fuel_overlay_0..8`) and the held-item or contents rendering of campfire and vessels.
- The plain `AnvilBlock`, the loose oven variant, unfired crucible and pottery, unfired brick sun baking, cement, finite torch.
- A powered vessel breaking the axle on its opposite side (read in `data/power.json`).
- Stoked fire's "tries to burn neighbours" chance.

## Evidence (ran)

- `./gradlew test --no-daemon`: `JUnit: 19 tests, 19 passed, 0 failed`.
- `tools/run_gametests.sh`: `All 26 required tests passed` (2 skeleton, 24 new). First run had 5 failures, all test mistakes or one rule ambiguity: fire placed without a floor vanished (4 tests), bellows state was reset by the power poll (fixed with `MechPower.force`), and the campfire level order (warm-up now wins over blaze, `(inferred)`, one BTW ambiguity). Then one wrong ring count in a test.
- Full `./gradlew build` on the merged branch: `BUILD SUCCESSFUL`, `JUnit: 41 tests, 41 passed`; `tools/run_gametests.sh`: `All 66 required tests passed` (27 new; includes `cauldronRunsDatapackRecipe`, which runs a recipe loaded from `data/btcf/recipes`). Merge with `dev` had conflicts only in `BtcfMod`, the language file and the pickaxe tag; all three kept both sides.
- A `Tunnel failed, got: 403` line for `files.minecraftforge.net` in the GameTest log is harmless (update check). (ran)
- Feature rows flipped to `needs-playtest` in `docs/features/blocks.tsv`: Kiln, Soulforge, Hibachi, Cauldron, Bellows, Crucible, Campfire, Brick Oven (headless tests passed, look and GUI need a person).

## Campfire check against BTW source (round 2)
(read) `CampfireTileEntity`: cooking (medium+, 4800) and burning (large only, 1200, any held item that is not burned meat) are separate counters. Large fire burning food is intended. Fixed here: independent counters, blaze hysteresis strictly above 2400, rain extinguish without smoulder, first light sets burn 3200. (ran) JUnit `campfireRainPutsOutWithoutSmouldering`, GameTest `campfireLargeFireBurnsHeldFoodAfter1200`.

## Loose oven (round 2b)
(read) BTW has two oven blocks: `idleLooseOven` (crafted from 4 loose brick slabs, needs a solid floor, takes mortar) and `idleOven` (mortared brick oven), same logic. Here `btcf:oven` is the mortared one (mortared textures) and `btcf:loose_oven` the loose one (plain textures, `OvenBlock(props, false)`). `OvenBlock.applyMortar(level, pos)` converts loose to mortared and keeps contents; no item calls it yet because the mortar item and its use are not ported (needs the items/tools thread). idmap and gen_registry now map `idleLooseOven` to `btcf:loose_oven`; the oven recipe (4 loose brick slabs) now gives the loose oven. Registry id `loose_oven` is owned by HeatRegistry. (ran) GameTest `looseOvenBecomesMortaredOvenAndKeepsContents`; 172 JUnit and 147 GameTests passed.

## Round 3: mixin, furnace shift, mortar
- (ran) Mixin is set up, see `docs/MIXINS.md`. The vanilla furnace time is now a mixin on the `AbstractCookingRecipe` constructor; the reflection reload listener is gone. The per-recipe BTW shift needed no extra code: all shifted recipes are this mod's own recipes and carry `400 << shift` from the recipe generator (unfired bricks 1600, ore chunks 3200, checked by `vanillaFurnaceRecipesTake400Ticks`).
- (read, ran) Mortar has no item of its own in BTW: clay ball, slime ball and nether sludge (tag `btcf:mortar`) turn a loose masonry block or the loose oven into its mortared block (`MortarApplication`: right click and dispenser). 30 loose-to-mortared pairs; the loose stairs of mid and deep strata (`loose_cobbled_deepslate_stairs` etc.) are paired with the mid and deep strata stairs by inference. Properties such as facing, half and slab type are copied. GameTest `mortarTurnsLooseBlocksIntoMortaredOnes`.
- Not done: the particle event 2274 of BTW (a slime place sound stands in), double slab and other part blocks (`brick_siding` etc.) are not mortarable in BTW either.

## Round 4: refmap, vanilla-changes sweep
- (ran) Refmap: see `docs/MIXINS.md`; `verifyMixinJar` runs in `build`. Production jar not started (EULA); SRG correctness is shown by refmap content only.
- (read, ran) Done: tool tiers (wood 10 uses, stone 50, iron 500, diamond 1561, gold 32, speeds and damage from `data/items.json`), armor durability and enchantability, fuel values (oak 400, spruce 300, birch 500, jungle 200, blaze rod 12800, bow 50), block hardness and resistance (planks, fence gates, logs, chests, bookshelf, crafting table, jukebox, furnace, quartz, sandstone, stone and stone bricks, pistons), harvest levels (planks/gates/chests/bookshelf/stone/deepslate iron, sandstone and enchanting table diamond), wrong-tool parts (saw dust, bark, sticks, books, sand/gravel/dirt/soul sand piles, stone pieces), correct-tool stone drop `btcf:loose_cobblestone`, dirt family drop `btcf:loose_dirt`. GameTests in `VanillaChangesGameTests`, JUnit `VanillaMaterialsTest`, `VanillaFuelTest`, `VanillaBlockRulesDataTest`. Wooden planks bad-break uncertainties (axe-effective flag assumed) are inferred.
- Skipped, with reason:
  - Mining speed with haste/fatigue, mining exhaustion, hunger, death drops, food: core rules and food threads.
  - Mobs, villagers, trades, spawn rules: mobs thread. Strata, structures, ores, worldgen: worldgen thread. Recipes and tags: recipes thread.
  - Sword cobweb and plant speed: equal to vanilla 1.20.1.
  - Non-BTW woods (acacia, dark oak, cherry...), other vanilla blocks BTW does not patch: left vanilla.
  - Steel tool material, mattock, battle axe, diamond shears, chisel item behaviour: items thread (not a vanilla change).
  - Bow rewrite, enchanting bookshelf count, infernal enchanter: End Game thread / not decoded.
  - Dirt-dug-by-hand neighbour disturbance, falling loose blocks, hemp and sapling behaviours: blocks drops thread (PR 48).
  - Mid strata and deepslate drops: Decision 4 (no mid piece item); deepslate only gets the harvest tag.
  - Clay conditional drops (needs difficulty parameter), silk touch changes, local chat, secondary explosions, beacon respawn: separate owners or no data.
  - Vanilla fuel for logs, wool, saplings, flowers: BTW values live in undecoded patched code (unknown).
  - Client, UI, MCPatcher, EMI, Ears items: not ported by design.
- Known flaky on dev (also without this branch): `hungrywildwolfhuntsapig` (failed 4 of 4 runs here, including clean dev), `skeletonwalkstoaspiderandmountsit`, and the three power tests above.
