# Thread report: port BTW recipe systems

Branch `claude/port-recipes` (from `dev`). Tags: (ran) measured, (read) read from a file, (inferred) reasoning, (unknown) not checked.

## What changed

- **Recipe types, serializers, lookup API** (`io.github.neworangecatfish.btcf.recipe`): 12 custom recipe types plus `btcf:conditional`, registered by annotation (no edit to `BtcfMod`). Pure logic (`logic/BulkMatching`, `logic/GridMatching`) has no Minecraft classes. Facade `BtcfRecipes` has one finder per system. Details in `docs/recipes.md`. (ran: compiles, tests below)
- **Generator** `tools/generate_recipes.py` with id tables in `tools/recipes/idmap.py`: turns the 1,629 rows of `data/recipes/*.json` into 1,421 recipe files and 202 switch-off files for vanilla recipes. `--check` mode is a CI step. (ran)
- **JEI plugin** `jei/BtcfJeiPlugin` (compileOnly, one class, annotation `@JeiPlugin`): one category per custom type, generic layout. It compiles (ran); **it has never been shown in JEI** (unknown: JEI is not on the dev runtime classpath, see Decision 4).
- **Tests**: 21 JUnit tests (17 new) and 14 GameTests (12 new). (ran, numbers below)
- CI: added a step that runs `generate_recipes.py --check`.

## Results (ran)

- Rows to files: shaped 457, shapeless 386 (34 skipped), smelting 18, campfire 9, cauldron 115, stoked cauldron 44, stoked crucible 116, crucible 0, mill stone 19, loom 40, kiln 22, saw 55, turntable 6, piston packing 56, hopper filtering 6, soulforge 66, log chopping 6. Custom total 551, vanilla-typed 870. Removed vanilla: 174 rows gave 202 vanilla recipe ids (smelting and blasting variants included); 4 chainmail ids do not exist in 1.20.1.
- Skipped: 34 shapeless rows from `addLegacyConversionRecipes` (hidden world-format conversions, meaningless in a new world; they are listed in the manifest with the reason).
- Unresolved ids: 0. Referenced btcf ids: 571, btcf tags: 40 (`recipe_manifest.json`).
- Only 38 of the 870 vanilla-typed recipes load today, because the other 832 name btcf items or tags that nobody registered yet. That is by design (conditions); the GameTest checks that each one is loaded exactly when everything it names exists. The number grows as the blocks/items threads land.
- JUnit: 21 tests passed, 0 failed. `GeneratedRecipesTest` checks every generated file (fields, id syntax, counts equal the source rows minus skipped, removed ids exist in vanilla 1.20.1). `tools/run_gametests.sh`: "All 14 required tests passed". GameTests load the real data pack: all 551 custom recipes parse and survive a network round trip, removed vanilla recipes are gone, and lookups work on real rows that use only vanilla items (golden pickaxe in the stoked crucible, poppy in the mill stone, oak log in the saw, soul sand hopper recipes, the 4x4 soulforge ring, conditional wrapper on and off).

## Needs a human or another thread (not done)

1. ~~Tag contents~~ done in the follow-up (see below).
2. **Id conventions are mine** (`docs/recipes.md`). Wood and stone sub-block shapes, aesthetic block names, colour names, strata names and the `_block` suffix for 11 item/block name clashes must be reconciled with what the blocks/items thread registers. One edit in `idmap.py` plus a regenerate fixes it. Several mappings are (inferred): wood stub damage decoding, `decorative` names (column, pedestal, table), the `bench` name.
3. ~~Custom recipe classes with code~~ done in the follow-up (see below).
4. **Slot counts above 1** in a shaped key (nine wheat to hay) are not representable in a vanilla shaped recipe; the count is ignored and noted in `btcf.notes`. Check with `grep -rl '"notes"' src/main/resources/data/btcf/recipes`.
5. **Damage-value items** (`boneCarving`, `wickerWeaving`, `webUntangling`, sinew extracting, knitting): the 599/299/600 metas are dropped; whoever implements those items decides how progress is stored. (inferred)
6. **Potion**: a vanilla `potion` meta 0 is a water bottle (NBT `minecraft:water`) in the ingredient JSON.
7. **Furnace and campfire times** are generated as BTW numbers (400 << shift, 4800). The doubling of fuel burn time is not done here.
8. **JEI**: never opened in a real client. No catalysts registered (the machine blocks do not exist yet).
9. Data pack removal ids were checked against the 1.20.1 recipe list (names only, `tools/recipes/vanilla_recipe_ids_1_20_1.txt`), not against a running game with other mods.

## Next

- Machine threads call `BtcfRecipes.*`; blocks/items threads read `btcf_ids_referenced` in the manifest.
- Write the tag files, then re-run `GameTests` to see more recipes load.


## Follow-up (second PR into `dev`): tags and the custom recipe classes

(ran) after merging `dev` at `445bfcc`: `./gradlew build` 99 JUnit tests passed; `tools/run_gametests.sh` "All 98 required tests passed"; `generate_recipes.py --check` up to date.

- **Tags**: `tools/extract_tags.py` reads `BTWTags` (read) into `data/tags.json`: 276 tags (260 fields plus 16 coloured dye tags), 1,019 entries, 0 warnings. The generator writes 276 `data/btcf/tags/items/*.json`. Recipes now name 635 btcf ids and 69 btcf tags (was 571 and 40) because ANY-meta rows now use real tags or id lists. Only BTW's own four empty tags are empty. The generator first deleted other threads' hand-written tag files in that folder (caught by their GameTest `stokedCrucibleRecipeAndIncineration`); it now owns only the files in its previous manifest and stops on a clash.
- **Knitting, FishingRodBaiting, wool colours**: `btcf:knitting`, `btcf:fishing_rod_baiting`, `btcf:wool_shaped` (4 wool armour rows and the wool block row), plus `recipe/logic/WoolColors`. The two directly registered classes are emitted to `data/btcf/recipes/crafting/custom/`; manifest system `custom-crafting`, 18 systems now, 1,423 recipe files. Unregistered items keep them off through conditions, like the other grid recipes.
- Tests: `WoolColorsTest` (6, pure logic), tag checks and class checks in `GeneratedRecipesTest`, and 5 GameTests that load synthetic recipes over vanilla items and run `matches` and `assemble`: knitting (colour and damage, wrong counts), baiting (damage kept, extras refused), wool armour and wool block (average colour, purple from red plus blue), network round trips, and the generated tags in the real registry.
- Colour storage is `display.color`; the armour and knitting items (blocks/items thread) must read it. BTW stores the wool colour in its own item field. (inferred decision)
- **Not done**: reconciling `idmap.py` with the ids the blocks/items thread registers. At merge time `dev` has no general block or item registry (only heat, power, mob and worldgen ones), so there is nothing to reconcile against yet. Whoever lands the registry edits `idmap.py` and regenerates; the manifest `btcf_ids_referenced` is the list to compare.

## Follow-up 2: deepslate and the registry (PRs 41 and the next one)

(ran) Build 184 JUnit tests passed; `tools/run_gametests.sh` "All 162 required tests passed". Decision 4: mid strata ids in recipes map to vanilla deepslate where it has the block, otherwise to new btcf deepslate blocks that the registry generator registers (see `docs/recipes.md`). Nothing is dropped: 551 custom recipes, 870 vanilla-typed, 1,423 recipe files, all 870 load. Registry: 452 blocks, 236 items. `skeletonwalkstoaspiderandmountsit` (mob thread) fails in about half the runs, also on a clean `dev` checkout: flaky on `dev`, not caused by this change. PR 41 first dropped 54 recipes; this follow-up brings them back.

## Follow-up 3: feature audit, JEI extensions, recipe book categories

(ran) `./gradlew build` 184 JUnit tests plus `FeatureAuditTest`; `tools/run_gametests.sh` 164 GameTests passed; the three `--check` tools are up to date.

- `tools/audit_features.py` sets the status of all 2,447 rows in `docs/features/*.tsv` from committed evidence and writes `docs/GAPS.md` (missing and wip rows by milestone, suggested owner). Totals: done 1,082, needs-playtest 120, wip 638, missing 469, ported-differently 129, skip 9. Owner and milestone are keyword heuristics. (inferred)
- JEI crafting-grid extensions for the four custom grid types; recipe book categories in the generator (see `docs/recipes.md`).

## Follow-up 4: advancement ids and audit closing

- `tools/gen_advancements.py` now maps BTW refs to the ids other threads registered under a different name (`btcf_registry/external.json`: unlitCampfire to `campfire`, idleLooseOven to `loose_oven`, windMill to `windmill`, windMillBlade to `sail`), plus `tools/advancement_ids.json` (chest to `minecraft:chest`). Runed Skull is `minecraft:wither_skeleton_skull` (Item.SKULL metadata 1, inferred); Nether Plant keeps only the spores (the metadata-2 vegetation variant has no item). Infused Skull (metadata 5) has no 1.20.1 item yet and stays wip. The lang file writer used indent 1 while the committed file has 2; fixed so it no longer rewrites the shared file.
- New `assets/minecraft/lang/en_us.json` carries BTW's vanilla renames (Cistern, Powder Keg, Dead Weight, Runed Skull, Cream of Mushroom, Ancient Manuscript, Damp Firework, Venom Sac, Cocoa Powder, Raw and Cooked Fish, Iron Shears). Keys checked against the 1.20.1 vanilla lang (ran).
- `tools/audit_features.py` fixes: rows once set to `missing` are recomputed; blocks whose drop rule is generated (`tools/gen_drops.py` loot tables) are no longer wip; two lang keys without a BTW translation_key are aliased.
- Tests: `FeatureAuditTest` also checks the overlay file and that every btcf item an advancement asks for is registered (only `infused_skull` is allowed pending).
- New totals over 2,447 rows: done 1,220, needs-playtest 134, wip 505, missing 450, ported-differently 129, skip 9.

## Follow-up 5: progressive crafting items

- `item/ProgressiveCraftingItem` (bone carving, web untangling, sinew extracting beef and wolf, wicker weaving, knitting), hooked in by `item/ItemSetup` through `BtcfItems.overrideFactory`. Hold use: every 4 ticks the damage counts down by 1 plus the difficulty parameter `ProgressiveCraftingAdditionalProgressPerTick`; at 0 the held stack becomes the result (fish hook, string, sinew, wicker pane) and knitting hands out the closest knit wool and leaves the needles. Written from BTW CE's `ProgressiveCraftingItem` (read). Recipes create these items at damage max-1 (599, wicker 299), as BTW does: the generator adds `{Damage:N}` to those results.
- 5 GameTests in `ItemGameTests` (step counts match the formula, results, knit wool colour). Sounds are vanilla stand-ins (inferred); particles and the client hold animation are not done.
- Audit: an item with an override hook counts as `done` when a GameTest names it, else `needs-playtest`. Totals now: done 1,238, needs-playtest 143, wip 479, missing 449, ported-differently 129, skip 9.
- Not done here (owner suggestions in `docs/GAPS.md`): infused skull (BTW skull type 5, made from a soul urn, soul flux and a runed skull; no item exists yet, endgame), cement and chocolate milk buckets (need fluids), piles, dung, soap, stump remover and the other BTW item classes.

## Follow-up 6: fluids and cement

- `fluid/BtcfFluids` is the shared fluid base: Forge fluid types, source and flowing fluids for milk and chocolate milk, and the hooks that give the spec blocks `milk_fluid` and `chocolate_milk_fluid` the `LiquidBlock` class. Other threads place milk with `BtcfFluids.MILK_SOURCE.get().defaultFluidState().createLegacyBlock()` (cow squirting, dispensers); the vanilla milk bucket is the bucket of the milk fluid. Flow numbers are water-like (slope distance 2, level drop 1), not BTW's AbstractFluidBlock numbers (unknown).
- `ChocolateMilkBucketItem`: on a block it pours chocolate milk, in the air it is drunk (nutrition 9, saturation 0.25, clears effects, refused while Hunger is active) and leaves an empty bucket.
- `cement/CementBlock` and `CementBucketItem`: BTW cement is not a fluid but a spreading block with its own rules (source, pour down to distance 16, spread on floors, dries to stone when its dry time passes 12, ticks every 20 game ticks). BTW keeps distance and dry time in a tile entity; here they are block state properties. Not done: render height by distance, the drying texture, BTW's exact flow-blocking rule (any non-replaceable block blocks it here, inferred).
- Placed bucket blocks (`placed_*_bucket`) and the falling-entity combine rule are not ported.
- 4 GameTests in `FluidGameTests` (cement spreads and dries to stone, pours down, chocolate bucket pours, milk fluid flows). Not seen in a client.

## Follow-up 7: dung and plain piles

- `item/DungItem`: on a sheep it hits for 0 damage (the sheep flinches) and is kept; nothing on other animals (BTW `DungItem.canUseOnEntity`, read). GameTest `dungStartlesSheepOnly`.
- Dirt, sand and gravel piles are plain materials in BTW (the classes only set name and texture, read), so they need no class; the audit counts them as done.
- Not done: soul sand pile and the locator piles (emerald and diamond): they spawn a flying `SoulSandEntity` that moves toward the closest spawn location or the Nether fortress and fires the locate achievements. Needs an entity; suggested owner endgame or mobs.
- ItemGameTests and FluidGameTests run in their own batches: the mob GameTest `squidSecondaryTargetNeedsNightAndSight` picks up any animal within 16 blocks, so a neighbouring test that spawns animals breaks it.

## Follow-up 8: placed buckets, falling-fill rule, cement polish

- `bucket/PlacedBucketBlock` (one class, five registry blocks: `placed_bucket`, `placed_water_bucket`, `placed_milk_bucket`, `placed_cement_bucket`, `placed_milk_chocolate_bucket`): a bucket standing in the world, a `FallingBlock` with a FACING state (UP is upright). A full bucket facing sideways spills into the block in front and turns into an empty placed bucket; upright it keeps its contents. Breaking it drops the bucket item. The cement and chocolate milk bucket items now place it (BTW buckets are PlaceAsBlockItems): top face of a block that holds it gives upright, a side face gives a tilted bucket with the mouth away from the wall (inferred, BTW's facing table was not read).
- Fill rule: an empty upright bucket implements `LiquidBlockContainer`, so water flowing in from above fills it. Milk is a puddle block (mobs thread), so `MilkPuddleBlock` calls `PlacedBucketBlock.tryFill(level, pos, content)` when a puddle sits over an empty bucket, which fills it with milk or chocolate milk and uses the puddle up (BTW's falling milk entity combines the same way). The cow squirt in `CowMilk` fills a bucket directly. Vanilla water, milk and empty buckets are NOT taken over (they would stop scooping water through the vanilla use path); the blocks `placed_bucket`, `placed_water_bucket` and `placed_milk_bucket` are only reachable through the fill rule and `tryFill` for now. A decision for the owner.
- Cement: flow-blocking now follows BTW: solid blocks, doors, signs and climbables stop it, placed buckets, baskets and sugar cane do not; blocks it flows into are broken and drop (poppy test). Model height by distance and dry time and the drying texture come from `tools/gen_registry.py` (221 state variants, 18 models). BTW's base `getPreventsFluidFlow` lives in a patched vanilla class we have no source for, so the base rule is the vanilla 1.6.4 one (inferred).
- Not done: tilted collision shapes, lava pillow block (obsidian or cobblestone here), spilling water in the Nether (it only fizzes).

## Follow-up 9 (recipes thread, 2026-12-19): sneak placing, tilted collision, legacy rows, strings

- Coordinator decision: vanilla buckets keep scooping and pouring. Sneak + right click on a block with an empty, water or milk bucket places it as a `PlacedBucketBlock` (`bucket/BucketPlacement`, same convention as placed tools). The cement and chocolate milk buckets place on a plain click. (ran: `sneakingPlacesVanillaBuckets`)
- Tilted bucket collision: `PlacedBucketBlock.shapeFor(facing)` gives each facing its own box, the upright box rotated like the blockstate model (a tilted bucket hangs on the wall behind it). (ran: `tiltedBucketHasItsOwnCollisionBox`)
- Audit: rows whose name starts with "Old", and classes in a `legacy` package, are `skip` (BTW keeps them to convert saves from before its 1.0 rewrite; a new mod has no old saves). Rule only applies to rows that were `missing`. The Infused Skull item row is `done` (endgame thread). (inferred)
- Strings: mill placement messages are per mill kind with BTW's text, the saw death message is BTW's "rests in pieces", the dire wolf is "The Beast". Open string rows are mostly world-creation menu text, commands and Groth/melon/pumpkin death messages that need features we do not have.
- Left for other owners: block step sounds (blocks), client GUI and packet classes (extras, M7).

## Follow-up 10 (recipes thread, 2026-12-19): create-world difficulty, review doc

- Create-world screen: a Difficulty button at the bottom left (`client/CreateWorldDifficulty`, `ScreenEvent.Init.Post` on `CreateWorldScreen`, hidden below 620 px width) cycles Standard, Relaxed, Hostile, Classic (the restricted `hostile_locked` mode is not offered). The tooltip shows BTW's three description lines. The pick goes to `core/difficulty/WorldCreationChoice` (expires after 5 minutes) and `DifficultyData.create()` reads it once for a brand-new world. (ran: JUnit `WorldCreationChoiceTest`, GameTest `pickedDifficultyBecomesTheNewWorldsMode`; unknown: the button in a real client)
- `/difficulty` with an unknown mode now also prints `commands.difficulty.usage`. BTW's `/setworldspawn` takes the same arguments as vanilla's, so it stays vanilla (`ported-differently`); the two `command.time.*` strings are not used by BTW code (`skip`).
- Not done: the Mode menu strings (Hardcore Survival or Survival classic, Creative lines), lock-difficulty screen and the Borderless Fullscreen option.
- `docs/REVIEW.md` is the owner's morning review (what `dev` adds, totals, playtest checklist, known issues, how to build).

## Follow-up 11 (recipes thread, 2026-12-19): Mode menu text, borderless fullscreen, recipe check

- `tools/generate_recipes.py --check` ignored single files outside the managed folders, so `crafting_secondary.json` (added by the M7 client thread) always read as out of date. The check now compares those files too. (ran: passes, and fails when the file is edited)
- Mode menu: BTW's description lines for Survival (random respawn, "Get a compass to make it back to spawn") and Creative, and the "Mode:" label, replace the vanilla texts in `assets/minecraft/lang/en_us.json` (`selectWorld.gameMode`, `.survival.info`, `.creative.info` and the old `.line1..3` keys). The name "Hardcore Survival" and the classic Survival entry are not ported: vanilla 1.20.1 keeps its Survival and permadeath Hardcore names, and BTW's classic respawn is the Classic difficulty mode. (inferred: BTW code never reads these keys)
- Borderless Fullscreen: a button at the bottom left of the video settings screen (`client/BorderlessFullscreen`) removes the window border and stretches the window over the primary monitor, and restores it. Not saved between runs, disabled while real fullscreen is on. (unknown: GLFW calls not run headless; needs a playtest)

## Follow-up 12 (recipes thread, 2026-12-19): armor weight, bed and crank messages, local chat

- Armor weight (read: BTW `ArmorItem`, E4 `data/items.json`): only the plate armor has weight (helm 10, breastplate 14, leggings 12, boots 8, total 44). `core/hunger/ArmorWeight` holds the numbers; each piece adds `round(w / 44, 2)` to the hunger cost multiplier (base 1.0), and `PlayerExhaustionMixin` multiplies every `Player.causeFoodExhaustion` call by it, so the full suit doubles the hunger cost. A client tooltip (`client/ArmorTooltips`) adds "+Medium Hunger Cost" and "+10 Armor Weight" (BTW size words by 0.08, 0.16, 0.24). (ran: JUnit `ArmorWeightTest`, GameTest `plateArmorMultipliesExhaustion` runs the mixin; unknown: the tooltip look). Not done: weighted swimming (weight above 10 cannot swim), and the exhaustion that `PlayerRules` adds straight to the food data is not multiplied.
- Beds (`bed/BedRules`): in a dimension where beds do not work a bed says "You are too troubled to rest here" and does not explode (BTW `BedBlockBase`). (ran: overworld check only; the Nether path is not run headless)
- Hand crank: a player too hungry for the crank gets "You're too exhausted for manual labor". Local chat lines read "[Local] <name> message" (`chat.type.local`). The Hunger effect is named Food Poisoning (minecraft lang overlay).
- Audit: BTW's "alternative use" key is sneak here, the achievements key is vanilla's advancement key, `generic.armor` exists in vanilla (all `ported-differently`).
- Still open string rows: beacon respawn texts (the End Game thread has four more specific ones), world spawn failure, `[WARNING]`, enchanted book language, and the death-screen "Respawn Randomly" and "Respawn Nearby" labels (need client knowledge of the hardcore spawn rule).

## Follow-up 13 (recipes thread, 2026-12-19): heavy armor swimming, exhaustion multiplier, death-screen labels

- Heavy armor: `player/WeightedSwimming` (tick event on both sides): a player in water whose worn armor weighs more than 10 cannot rise, sinks at 0.06 blocks per tick and does not swim. BTW's sink rate is not known (inferred). Plate boots alone (8) still swim. (ran: GameTest `weightedPlayerCannotRiseInWater` on the logic; unknown: how it feels in water)
- The extra jump (0.2 sprinting 1.0) and block break (0.025) exhaustion BTW adds in `PlayerRules` now go through `Player.causeFoodExhaustion`, so the armor hunger cost multiplies them too. (ran: `plateArmorMultipliesJumpExhaustionToo`)
- Death screen: when a player dies the server sends the label kind (`net/BtcfNetwork.RespawnSync`, ordinal of `core/spawn/RespawnKind`): NORMAL "Respawn" (classic modes, a bed, a soft respawn), RANDOM "Respawn Randomly", NEARBY "Respawn Nearby" (corrected in Follow-up 14). `client/DeathScreenLabels` swaps the vanilla button text. (ran: JUnit `RespawnKindTest`; unknown: the packet and the button in a client. BTW's label rules are read from its lang names only, the soft respawn label is a guess)
- Audit: BTW's three beacon respawn texts count as ported under the End Game thread's four specific ones. Open string rows left: `[WARNING]`, world spawn failure, enchanted book language (BTW code that triggers them is in patched vanilla classes we have no source for).

## Follow-up 14 (recipes thread, 2026-12-19): the last three string rows, death-screen rule corrected

- Read BTW's patched vanilla methods (hex class files in `work/jar/output-*-release.patch`, `javap` plus the Yarn mapping, dumps in gitignored `work/patchdump/`). (read)
- Death screen (`DeathScreen.init`): "Respawn Nearby" shows only in a hardcore-spawn world when the player's own last spawn assignment is younger than 10800 ticks (a soft respawn); "Respawn Randomly" in a hardcore-spawn world otherwise; plain "Respawn" when the mode has no hardcore spawn. My Follow-up 13 rule (another player's spawn) was wrong. `RespawnKind.decide(hardcoreSpawn, softRespawn)` now has two inputs. (read; ran JUnit `RespawnKindTest`; unknown: the button in a client)
- Enchanted book (`EnchantedBookItem.onItemRightClick`): right click sends the chat line "The language of this text is unfamiliar to you" (`item/EnchantedBookMessage`, key `item.btcf.enchanted_book.languageUnfamiliar`). (ran: GameTest `enchantedBookIsUnfamiliar`)
- `message.warning` and `message.worldSpawn.failed` come from login-time reporting that BTW's overworld spawn-biome search failed (patched `PlayerManager.onPlayerConnect`). Vanilla 1.20.1's spawn search always ends in a spawn, so these two are `ported-differently`. (read, inferred)
- Audit: systems-strings has 0 missing rows (98 done, 18 ported-differently, 2 skip).

## Follow-up 15 (recipes thread, 2026-12-19): missing class rows

- Real gaps closed: `item/CorpseEyeItem` (thrown corpse eye on the vanilla eye of ender entity, flies to the last death place, drops again with one more damage, damage 9 breaks; `mixin/EyeOfEnderAccessor` forces the drop), `item/SpecialItemEntities` with `mixin/ItemEntityMixin` (blood wood sapling items are fire immune and plant themselves on soul sand or a soul sand planter; items marked floating, the dynamite fish, float up in water and hop out of lava). (ran: 5 GameTests in `ItemEntityGameTests`; unknown: the eye in flight in a client, BTW's blood trail particles are not ported)
- Classification: 143 `classes.tsv` rows moved out of `missing` through `PORTED_AS` in `tools/audit_features.py`, each with its reason in the status note. 33 block item metadata classes are `ported-differently` (every variant is its own block and item). Entity, model, GUI, packet and registry classes point at their counterparts (ArrowItems, SpiderWebProjectile, MillRenderer, VesselScreen, BtcfNetwork, BtcfBlocks and so on). Unused classes are `skip` with the proof: InfiniteArrowEntity and its renderer (nothing spawns it), the empty SoulSandRenderer, ItemTemplate. (read for the BTW side; the anchor class of each entry is checked against our source by the audit)
- Left missing (31): campfire, oven and basket tile renderers (stack and lid drawing), lifted block and moving anchor renderers, ModernBatModel, PlayerModel and PlayerArmorModel (fat body scale), ArcaneVesselXPTexture, CanvasArt, the BTW armor item classes (weights and infernal enchant costs), Bandage, Bone (stack 16), Chisel, ShovelItemStone, Door items, ClusterBlockItem, ThrowableItem, MiningChargeBlockItem and four block classes no registered block uses.

## Follow-up 16 (recipes thread, 2026-12-19): the last missing rows

- Vanilla armor weights read from the patched `Item` static initializer: chain 2/3/3/2, iron 5/8/7/4, diamond 6/8/7/4, gold 5/8/7/4 (helmet, chest, legs, boots); leather and BTW's other armors have none. `ArmorWeight.VANILLA_WEIGHTS`; an iron set now costs 1.54 times the hunger and counts as weighted (sinks). (read; ran JUnit `vanillaSetsHaveTheBtwWeights` and GameTest `ironArmorIsWeightedToo`)
- Bones stack to 16 (`mixin/ItemAccessor`, set in `ItemSetup`). (ran: `bonesStackTo16`)
- Client: `heat/client/CampfireRenderer` and `OvenRenderer` (the cooking item; both block entities now send their stack to clients), `storage/client/StorageRenderer` (stacks above an open wicker basket or bark box). Compiled only, never seen in a client.
- Classified with proof: Bandage, DoorItem, DoorItemWood and StubItem are never instantiated in BTW CE (`skip`); the lang entry `fcBlockClay` has no block (`skip`); CanvasArt is `CanvasRegistry`; moving anchor and lifted block renderers are `MovingPlatformRenderer`.
- Still missing (5): `PlayerModel` and `PlayerArmorModel` (fat body scale), `ModernBatModel`, `ArcaneVesselXPTexture`, `ShovelItemStone` (BTW stone shovel harvests only clay while `DoesStoneShovelDropPiles` is on; our pile drops do not look at the tool). 
- Puddle flake: `puddleDriesUpInTwoSteps` rewritten to watch every tick and say at which tick the puddle vanished without showing decay 1.
