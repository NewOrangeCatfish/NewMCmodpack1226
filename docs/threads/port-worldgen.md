# Thread: port BTW worldgen and strata (branch `claude/project-thread-jv247z`, base `dev`)

Tags: (ran) measured, (read) read from a file, (inferred) reasoning, (unknown) not checked. Source of the numbers: `data/worldgen.json` (BTW CE 3.1.1, CC BY 4.0). New code; nothing copied.

## What is in the mod now

All of it lives in `io.github.neworangecatfish.btcf.worldgen` plus data under `data/btcf/`. No shared file was edited (registration listens to `RegisterEvent` itself, `BtcfMod` is untouched).

| Piece | How | Evidence |
| --- | --- | --- |
| Third strata block `btcf:deep_strata_stone` | Block, item, blockstate, model, own 16x16 placeholder texture (generated noise, not a BTW asset), loot (drops itself), tags (pickaxe, needs stone tool, `deepslate_ore_replaceables`, `base_stone_overworld`), lang, creative tab entry. Hardness 5.0, resistance 8.0 are guesses (inferred). | (ran) registered in the GameTest server |
| Strata layers | Stone on top, vanilla deepslate in the middle (untouched), third block at the bottom. The line keeps BTW's distance from the world bottom: `-64 + 24 = -40`, plus 0 or 1 per column (BTW "24 + rand(2)"). `StrataFeature` is a placed feature added to all overworld biomes by a Forge biome modifier in the last decoration step (`top_layer_modification`), so it runs after caves, ores and structures like BTW's post pass. It swaps only blocks of `#minecraft:base_stone_overworld` in the chunk's own 16x16 columns; ores, air, water, bedrock stay. | (ran) JUnit `StrataLayersTest`; GameTests `strataColumnReplacesOnlyBaseStoneBelowTheLine`, `strataFeatureSwapsStoneBelowMinus40AndKeepsTheRest` (full feature with data-pack config on a real chunk) |
| Exposed diamond vein | Custom `btcf:exposed_ore` feature: a vein of size 7, only blocks touching air become ore (BTW `airExposureRatio` 1.0; vanilla can only discard exposed blocks, never require them). 1 try per chunk at y -54 to -51 (BTW y 10 to 13 above the bottom, shifted by the 1.20.1 bottom), step `underground_ores`. | (ran) GameTest `exposedOreOnlyPlacesBlocksThatTouchAir` (sealed stone gets 0 ore, a cave wall gets ore, every ore touches air); JUnit `VeinShapeTest`, `WorldgenDataTest` |
| Deep brown mushrooms | BTW's extra brown mushroom patch (1 in 4 chunks, y rand(25) above the bottom) is data only: `random_patch` of brown mushrooms, y -64 to -40, rarity 4. | (ran) feature loads and is in the biome list; placement not measured in a generated world |
| Spawn rules (biome modifiers) | No passive animals in desert, beach, snowy beach, river, frozen river (BTW clears the creature list); no sheep or cows in swamp and jungles (BTW keeps chicken and pig); horses (weight 5, group 2 to 6) in windswept and snowy mountain biomes. | (ran) GameTest `spawnRulesFollowBtw` |

Test totals on this branch: JUnit 16 passed, GameTests 8 passed (2 skeleton + 6 worldgen) (ran: `./gradlew build`, `tools/run_gametests.sh`).

## Decisions made here

- **Strata method: post-pass placed feature, not a surface rule.** A noise-settings surface rule would mean replacing vanilla `overworld.json` noise settings, which other mods also touch. The feature is additive and lives behind a biome modifier. Cost: ore veins that other mods place after `top_layer_modification` do not see the third block. (inferred)
- **Ores in the deep layer stay vanilla deepslate ores**; BTW's per-strata ore variants (ore block per level) are not ported (they would be three blocks per ore). The third block is therefore plain stone with no ore variants, and ore that vanilla generates there is kept as is. (inferred)
- **Mid strata line (BTW 48) is not a separate block**: vanilla deepslate plays that role (owner decision 6).
- **Vanilla 1.20.1 ore tables are kept** (more ores and different heights than 1.6.4). Only the exposed diamond vein is added. BTW's hill emeralds and silverfish veins already have vanilla equivalents in windswept biomes. (inferred)

## Not done, and why

1. **Fortress spawn list (skeleton weight 10)**: Forge 47.4.29 has no data-driven `forge:add_spawns` / `forge:remove_spawns` structure modifier (the GameTest server failed to load the pack: "Unknown registry key in forge:structure_modifier_serializers"). Needs a code event or a custom structure modifier type. Deferred. (ran: the failure)
2. **Swamp witch weight 1 (vanilla 5)**: needs remove then add of the same entity in one biome; Forge applies biome modifiers in an order I cannot control by file name (ran: witch rows were 0 after remove+add). Deferred; needs a custom biome modifier type.
3. **Spawn caps (monster 90 per 256 chunks)**: `MobCategory` max is a final enum field in 1.20.1; changing it needs an access transformer or mixin. Not tried. (unknown)
4. **BTW jungle spiders and ocelots in the monster list**: mob does not exist yet (E5 data in `data/mobs.json`); `forge:add_spawns` puts an entity in its own category, so ocelots cannot go into the monster list data-only.
5. **Structure loot and block swaps (hampers for chests, BTW doors and torches, soulforge in the fortress lava hall, wicker baskets in witch huts, extra witches)**: need the BTW blocks and items from the M2 to M5 work first. The list is in `data/worldgen.json` `structure_block_usage`; a `StructureProcessor` per structure is the plan.
6. **BTW sugar cane roots, pumpkins, desert wells, hardcore-spawn-aware carved pumpkins**: need BTW blocks.
7. **Nether and End**: 1.20.1 already has the lava sea at y 32 and quartz; no BTW-specific change found that does not need BTW blocks. The End biome spawns (enderman 10, group 4) equal vanilla 1.20.1. (inferred)
8. **No generated-world check**: the GameTest world is flat. Real terrain with the strata line was only checked by running the feature over a chunk of the test world, not by generating overworld chunks. A server boot with a normal world needs the EULA, so it was not done. A human playtest should look at the strata colour change at y -40 and at the exposed diamonds. Status: `needs-playtest`.

## Notes for later threads

- Block ids and the registry: `WorldgenIds` holds the names (pure, usable in JUnit); `BtcfWorldgen` creates blocks and features inside `RegisterEvent` (a `Block` created in a static field at class load fails with "Registry is already frozen").
- The lang file `assets/btcf/lang/en_us.json` and the tags `data/minecraft/tags/blocks/*.json` are shared paths: other threads adding keys or tag values will get a trivial merge conflict, keep both sides.
- Ore blocks for the third layer, if wanted later: add targets for `btcf:deep_strata_stone` to the ore configured features and run strata before ores (step `local_modifications`) instead of after.

## Follow-up (second PR to `dev`)

Done after the coordinator's note (tags as above):

| Item | How | Evidence |
| --- | --- | --- |
| Third-layer ore variants | 8 blocks `btcf:deep_strata_<coal,copper,iron,gold,redstone,lapis,diamond,emerald>_ore` (copper is not in BTW 1.6.4, added for 1.20.1). `StrataConfig` now has an ordered rule list: the stone and deepslate version of each ore becomes its deep variant at or below the line, then base stone becomes the deep stone. Loot (silk touch, fortune), tags (pickaxe, tool tier, `forge:ores/*`), models, lang are generated by `tools/gen_strata_data.py`. Hardness 6.0 / 3.0 is a guess (inferred). | (ran) GameTests `deepStrataBlocksItemsAndLootAreLoaded`, `strataColumnReplacesOnlyRockAndOresBelowTheLine`, `strataFeatureSwapsStoneBelowMinus40AndKeepsTheRest`; JUnit `WorldgenDataTest` |
| Swamp witch weight 1, fortress skeleton weight 10 group 4 | `SpawnRules` rewrites the row on `LevelEvent.PotentialSpawns` (Forge has no data way for either). Wither skeletons stay in the fortress. | (ran) GameTest `swampWitchAndFortressSkeletonRowsAreRewritten` on the pure `apply` method. The real swamp and fortress detection (`getBiome(pos)`, `structureManager().getStructureWithPieceAt`) is not exercised: the GameTest world is flat and has no fortress. (unknown) |
| Spawn caps | `SpawnCaps` sets monster 90 and water creature 10 (BTW CE) on `MobCategory` by reflection at common setup, finding the private field by its vanilla value. | (ran) GameTest `mobCapsFollowBtw` |
| BTW textures | Deep stone and 7 ore textures are BTW CE `*_strata_3` files, copied with credit in `CREDITS.md`; copper is recoloured from iron. Strata 3 is the deepest level (metadata 2) in BTW. | (read) file names in the BTW jar; (ran) textures load in the GameTest server |

Still waiting for BTW blocks on `dev`: structure loot, block swaps (hampers, doors, torches), soulforge in the fortress lava hall, witch hut baskets, sugar cane roots, pumpkins, desert wells. Nothing was changed for them in this PR.

The "no fortress wither skeleton" reading of BTW's list was not applied on purpose: wither skeletons in BTW come from the difficulty rules (E7), and removing them here would block wither skulls in the meantime. (inferred)
