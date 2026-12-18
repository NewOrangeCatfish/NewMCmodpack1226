# Thread: port BTW cooking and heat machines

Branch `claude/project-thread-bs0vfj`, from `dev`. Evidence tags: (ran) measured, (read) read from a file, (inferred) reasoning, (unknown) not checked.

## Result

The heat and cooking machines exist as native 1.20.1 Forge code (blocks, block entities, menus, screens, block states, models, loot, tags, language file). The merged branch (with `dev` at `892312f`, power and worldgen ports) has 41 JUnit tests and 47 GameTests passing; 26 GameTests and 15 JUnit tests are new from this thread. (ran, details below)

All code is under `io.github.neworangecatfish.btcf.heat`. Numbers come from `data/machines.json`; each class says which entry.

| Machine | Code | What is done | Test (ran) |
| --- | --- | --- | --- |
| Hibachi | `block/HibachiBlock` | LIT property, redstone signal on it or above lights a fire on top, no signal puts it out, in the three `infiniburn` tags so the fire never burns out | `hibachiLightsFireWithSignal` |
| Bellows | `block/BellowsBlock` | contracts and blows on power, stokes fire along 3 blocks front and sides but only over a lit hibachi, stops at the first solid block, pushes item entities | `bellowsStokesFireOverHibachiOnly`, `bellowsStopsAtSolidBlock` |
| Stoked fire | `block/StokedFireBlock` | counter 0 to 2, 42 plus up to 9 ticks per step, back to plain fire at 3, vanishes without a lit hibachi, turns loose brick above into kiln | `stokedFireCountsThenRevertsToFire`, `stokedFireVanishesWithoutHibachi`, `stokedFireTurnsLooseBrickIntoKiln` |
| Kiln and loose brick | `block/KilnBlock` | 16 steps in the COOK property, step wait 160 down to 40 from the stoked ring times recipe multiplier, needs 3 wall blocks, reverts to loose brick without stoked fire | `kilnCooksBlockInSixteenSteps`, `kilnStepTimeFollowsStokedRing`, `kilnWithoutFireRevertsToLooseBrick`, `kilnNeedsThreeWalls` |
| Cauldron | `entity/CauldronBlockEntity` | 27 slots, progress 4350 at fire factor 5 to 29, recipes, cooks one uncooked food, foul food with dung, stoked recipes, explosion | `cauldronHeatFollowsFireAndRing`, `cauldronRecipeCompletes`, `cauldronCooksOneFoodItem`, `stokedCauldronRecipeNeedsStokedFire`, `cauldronWithExplosivesExplodesOnStokedFire`, `vesselNoFireNoProgress` |
| Crucible | `entity/CrucibleBlockEntity` | stoked recipes, destroys one item of a tagged stack, explosion | `stokedCrucibleRecipeAndIncineration` |
| Campfire | `block/CampfireBlock`, `entity/CampfireBlockEntity` | levels 0 to 3, fuel x16, warm-up 200, large burns 2 per tick, holds one item (4800 ticks), rain and fire spread chances | `campfireWarmsUpThenCooksFood`, `campfireSmallFireDoesNotCook`, `campfireHeatsCauldronOnlyAtMediumOrLarge` |
| Brick oven | `block/OvenBlock`, `entity/OvenBlockEntity` | fuel reserve up to 14200 that does not burn until lit by hand, burn x2 x4, cook `400 << shift` x4, menu and screen | `ovenCooksAtQuadrupleTime`, `ovenFuelReserveDoesNotBurnUntilLit` |
| Furnace change | `HeatEvents` | burn time x2 for all furnace types | `furnaceFuelBurnsTwiceAsLong` |
| Soulforge | `block/SoulforgeBlock`, `menu/SoulforgeMenu` | 4x4 grid menu, result slot, shaped recipes anywhere in the grid, grid returned on close | `soulforgeGridCraftsShapedRecipe` |

Pure logic with JUnit (`HeatMathTest`, 15 tests): fire factor, cook ticks, explosion power, kiln times, oven and furnace times, oven fuel intake, vessel progress and the stoked cooldown rule, campfire levels, smoulder, fuel cap.

## Seams to the other threads (important for merging)

1. **Recipes (wired to the recipe-type port).** `heat/recipe/HeatRecipes` is the only place the machines look up recipes. It checks the in-code lists first (empty by default, the GameTests fill them) and then `recipe.BtcfRecipes` (datapack recipe types from PR 18: bulk systems for cauldron, stoked cauldron, crucible, stoked crucible, kiln, soulforge). Cauldron food cooking and the campfire use the vanilla smelting and campfire recipe types, which PR 18 fills with BTW's rows. Only 38 of the data recipes load today because most name btcf items nobody registered yet (see STATE.md). Every vessel tick sorts the bulk recipes of its type (about 115 for the cauldron); fine for now, cache per reload if it shows in profiling. (ran: GameTests; read: `BtcfRecipes`)
2. **Mechanical power (wired).** The power port landed on `dev` while this thread ran. `BellowsBlock` and `VesselBlock` now implement `power.MechanicalConsumer` (bellows: any side but its front and the top; vessels: the 4 horizontal sides, ignore overpower, per `data/power.json`). `heat/MechPower.source` defaults to `power.MechPower.isPowered`; `MechPower.force` pins an answer per position (used by the tests). A powered vessel spills 8 items per tick away from the powered side. Not done: a powered vessel breaking the axle on the opposite side and other horizontal axles (read in `data/power.json`, unknown if needed). (ran: `bellowsAndVesselAcceptPowerSides`, `poweredVesselTipsItemsOut`)
3. **Registry ids.** This thread registers these ids itself, from `heat/HeatRegistry`: `hibachi`, `bellows`, `stoked_fire`, `loose_brick`, `kiln`, `cauldron`, `crucible`, `campfire`, `oven`, `soulforge` (blocks, block items except stoked fire), block entity types `cauldron`, `crucible`, `campfire`, `oven`, menu types `vessel`, `oven`, `soulforge`. If the block registration thread registers any of these, a duplicate id crashes at load: drop one side. `HeatRegistry.register(bus)` is called from `BtcfMod`. (ran: builds and boots)
4. **Items by id, looked up at run time, absent means skip:** `btcf:hellfire_dust`, `btcf:blasting_oil` (explosion power), `btcf:foul_food` (dung rule), `btcf:burned_meat` (large campfire burns food). The item thread should register these ids or change the strings in `VesselBlockEntity`, `CauldronBlockEntity`, `CampfireBlockEntity`.
5. **Tags (data, `data/btcf/tags`).** Items: `vessel_keeps`, `incinerated_in_crucible`, `dung`, `never_foul`, `oven_shift_2`, `oven_shift_3`. Blocks: `loose_kiln_bricks`, `kiln_walls`. Entries are optional (`required: false`), so missing ids do not break loading. The item thread should fill them (bricks, unfired bricks, ore chunks, dung).

## Not done, and why

- **Cook time of vanilla furnaces (`400 << shift`).** 1.20.1 has no event for it; it needs a mixin or a changed recipe time. The brick oven has it built in. (read: `data/machines.json` `furnace_vanilla_changes`; the mixin setup is not in the project yet.)
- **Textures.** Models point at vanilla textures (loaded at run time, nothing copied into the repo) as placeholders. BTW CE textures were not extracted because `work/` is not present in this workspace; `CREDITS.md` register unchanged. Menu and block models were never loaded by a client, so look and feel is unverified. (unknown)
- **Rendering of held items** (campfire item, vessel contents) and any block entity renderer.
- **Anvil block entity** (`AnvilTileEntity`, 16-bit mould mask, 4x4): purpose of the mask is unclear from the data, not ported. (unknown)
- Stoked fire's "tries to burn neighbours" chance, loose oven block (the `looseOven` variant), unfired crucible and pottery, unfired brick sun baking (`unfired_brick` entry), cement, finite torch.
- Recipes themselves, JEI display, advancements.

## Evidence (ran)

- `./gradlew test --no-daemon`: `JUnit: 19 tests, 19 passed, 0 failed`.
- `tools/run_gametests.sh`: `All 26 required tests passed` (2 skeleton, 24 new). First run had 5 failures, all test mistakes or one rule ambiguity: fire placed without a floor vanished (4 tests), bellows state was reset by the power poll (fixed with `MechPower.force`), and the campfire level order (warm-up now wins over blaze, `(inferred)`, one BTW ambiguity). Then one wrong ring count in a test.
- Full `./gradlew build` on the merged branch: `BUILD SUCCESSFUL`, `JUnit: 41 tests, 41 passed`; `tools/run_gametests.sh`: `All 66 required tests passed` (27 new; includes `cauldronRunsDatapackRecipe`, which runs a recipe loaded from `data/btcf/recipes`). Merge with `dev` had conflicts only in `BtcfMod`, the language file and the pickaxe tag; all three kept both sides.
- A `Tunnel failed, got: 403` line for `files.minecraftforge.net` in the GameTest log is harmless (update check). (ran)
- Feature rows flipped to `needs-playtest` in `docs/features/blocks.tsv`: Kiln, Soulforge, Hibachi, Cauldron, Bellows, Crucible, Campfire, Brick Oven (headless tests passed, look and GUI need a person).
