# Thread E6: BTW world generation data

Date: 2026-12-18. Branch `claude/project-thread-nked4b`. Tags: (ran) measured, (read) read from a file, (inferred) reasoning, (unknown) not checked.
Source: BTW CE 3.1.1 (CC BY 4.0). No game run, no EULA step, nothing from `work/` committed.

## What changed

- `data/worldgen.json` (new, 76 KB): ores (12 rows), decorator defaults, all 23 biomes with their BTW constructor changes and spawn lists, spawn caps and the spawn engine, overworld terrain and strata, lakes, springs, carvers, dungeons, Nether (lava sea, surface, quartz, fortress and its spawn list), End, per-feature rules for all 26 patched feature classes, structures (village, temples, witch hut, stronghold, mineshaft), the world spawn search and bonus basket, BTW sapling growers, 10 loot tables, and BTW block use per structure piece. (read)
- `tools/extract_worldgen_dump.py`: turns every method BTW patches or adds in vanilla world, structure, entity and server-world classes into readable Java with Yarn 1.6.4 names, in `work/wg/dump/` (gitignored). 3,985 methods in 208 classes decompiled, 0 failures. (ran)
- `tools/extract_worldgen.py`: builds the JSON. Tables (ores, biomes, spawn caps, loot, growers) are parsed. Rule text is ours, and every hand-written number has a `witness`, a regex that must match the dump or the script stops. (ran: 109 of 109 pass)
- `tools/extract_worldgen.sh`: runs the whole chain. `python3 -I tools/extract_worldgen.py --check` says whether the JSON is up to date. (ran: up to date)

## What BTW does to world generation (short)

- **Strata:** after a chunk is decorated, overworld stone gets metadata 2 up to y=24+rand(2) and metadata 1 up to y=48+rand(2). Ore veins and hill emeralds set the same level themselves. (read)
- **Ores:** vanilla 1.6.4 table (dirt 20, gravel 10, coal 20, iron 20 below 64, gold 2 below 32, redstone 8 below 16, diamond 1 below 16, lapis 1 triangular around 15) plus a second diamond vein per chunk at y 10 to 13 that only places blocks touching air (`airExposureRatio` 1.0), run on its own forked random. Hills get 3 to 8 emeralds per chunk at y 4 to 31 and 7 silverfish vein attempts per chunk using the strata variant of infested stone. (read; vanilla equality of the table is (inferred))
- **Surface:** sugar cane and pumpkins only in biomes BTW registers (swamp, jungle, jungle hills; plains), using BTW cane roots and fresh or carved pumpkin blocks. Desert wells (1 in 1000) hold 0 to 2 baskets. Extra brown mushrooms below y=25. (read)
- **Biomes:** BTW changed constructors of desert, hills, swamp, river, ice, mushroom, beach, jungle, End and the base biome. Notable: no passive animals in desert, beach, river and mushroom biomes (mushroom has only mooshrooms), jungle spawns ocelots and BTW jungle spiders in the monster list, swamp adds slime 1 and witch 1, hills and ice get horses, squids are BTW's own squid, bats unchanged. (read)
- **Spawning:** caps per 256 active chunks are monster 90, creature 10, ambient 15, water 10. Water 5 and monster 70 were the vanilla values as I remember them (inferred). The ticking spawner uses BTW's active-chunk list. (read)
- **Structures:** BTW swaps blocks (doors, torches, ladders, farmland, crops, webs, hampers instead of chests) and adds BTW loot, damaged items, abandoned villages near the world spawn, 2 extra witches per hut (3 until one has spawned), a soulforge in the fortress lava hall. Placement spacing for villages and scattered features is 32 chunks, minimum 8. (read)
- **Nether:** lava sea at y 32, soul sand and gravel patches, quartz 16 attempts of 13 blocks at y 10 to 117, two lava spring batches, fortress 1 in 3 per 16x16 cell with blaze, pigman, skeleton and magma cube spawns. (read)
- **Trees:** worldgen uses vanilla tree classes. BTW's own growers (stump base, wood types, weights 9 to 1 oak to big oak, 10 to 10 spruce to pine) are for saplings only. (read)

## Completeness (ran, asserted by the script)

| Check | Result |
| --- | --- |
| Patched vanilla classes under `world/`, `structure/`, `server/world/` | 105; 105 assigned to exactly one section or to an out-of-scope owner, 0 unassigned, 0 twice |
| Feature classes in the patch versus rows in `feature_table` | 26 and 26 |
| Biomes in the clinit versus rows | 23 and 23 |
| `new SpawnEntry` calls in the patched biome classes versus rows parsed | 25 and 25 |
| Ore calls in `generateOres` versus rows parsed | 9 and 9 |
| BTW's own `btw.world.*` files | 18 files, all assigned (tree growers and helpers 12, fortress map generator 1, bonus basket 1, E7 4) |
| Witnesses | 109 pass, 0 fail |

Out of scope, with owner: save handlers, level data and game rules (E7); `World`, `Chunk`, dimensions fog and clouds, explosions, structure plumbing (E8); flat world. Listed in the JSON under `meta.completeness.out_of_scope`.

## Gaps (what is not in the file, and why)

1. **Vanilla equality is inferred.** BTW's patch replaces whole methods, so I could read BTW's numbers but had no vanilla source to diff. Terrain noise, carvers, tree features and most surface features look like the vanilla 1.6.4 shapes with 16-bit block ids; the file says so each time. (inferred)
2. **Unpatched biome classes** (plains, forest, taiga, ocean, Nether biome) keep vanilla constructors, so their decorator and spawn numbers are not in the patch. Use vanilla. (unknown here)
3. **World spawn biome list** is initialised outside the patched constructor. Vanilla is forest, plains, taiga, taiga hills, forest hills, jungle, jungle hills. (inferred)
4. **Structure geometry** (piece layouts) is code, not data, and is not tabled. The file records which BTW blocks each piece uses, loot, spawn lists and spacing. For the port: use vanilla 1.20.1 structures and apply a `StructureProcessor` with the swaps. Class labels for village and stronghold pieces are inferred from block palettes. (inferred)
5. **Big oak and 2x2 jungle grower shapes** are only summarised. (unknown details)
6. **Entity spawn checks** (light level, per-mob conditions) are in each entity's `canSpawn`: E5.
7. **Village abandonment radii, secondary crop chance, hardcore spawn radii, gloom in the Nether, wither skeletons outside the Nether** are difficulty or hardcore-spawn parameters: E7. The file names the parameters.
8. **Lightning-rod strike targeting** in `ServerWorld` (numbers not read).
9. **Yarn 1.6.4 names a few classes against their code** (`OakTreeFeature` is a swamp tree, `STONE_BRICKS` is cobblestone, the `hostile` flag in `EntityCategory` is the peaceful flag). Roles come from the code; the file records this in `meta.yarn_caveat`.

## For the port (inferred)

- Ores, springs, lakes, disks: data pack `configured_feature`, `placed_feature` and `biome_modifier` JSON. The air-exposed diamond vein is the opposite of vanilla's `discard_chance_on_air_exposure` (BTW keeps only blocks that touch air), so it needs a small custom `Feature`.
- Strata: needs a block-per-depth rule. Options are noise-router `surface_rule` conditions on y in the stone layer, or a post-generation pass. Decision for the world-gen port thread. Ores must pick the strata variant by the same 24 or 48 line.
- Biome spawns: `biome_modifier` JSON per the `biomes.list[].constructor_ops` and `spawn.categories`. Mob caps are per-category `MobCategory` values in code.
- Sapling growers and the stump base are a block and block-entity feature, not worldgen.

## Next

- Port thread for terrain and ores (after M0 and E3 data land). Needs a decision on strata (one line in `docs/DECISIONS.md`).
- E5 should cover `canSpawn` rules; E7 the difficulty-driven parameters named above.
- When E0 (Yarn remap) lands, nothing here changes: this thread already applies Yarn 1.6.4 names itself.
