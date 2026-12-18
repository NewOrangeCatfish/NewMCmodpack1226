# Port blocks, items and art (thread `port-blocks-items`)

Branch `claude/project-thread-9f98zp`, PRs into `dev`. Mod id `btcf`. Evidence tags: (ran) (read) (inferred) (unknown).

## What it does

- One generator, `tools/gen_registry.py`, reads `data/blocks.json`, `data/items.json` and the unpacked BTW CE 3.1.1 jar (`work/jar`, made by `tools/decompile_btw.sh`, never committed) and writes everything the game needs. Re-run it after changing the tables in the script. `python3 -I tools/gen_registry.py --check` compares the committed spec with the data without needing the jar. (ran)
- Output (committed, our own format): spec JSON in `src/main/resources/btcf_registry/` (`blocks.json`, `items.json`, `sounds.json`, `external.json`, `generated_files.txt`), blockstates, models, `lang/en_us.json`, `sounds.json`, textures and sounds under `assets/btcf`, loot tables under `data/btcf/loot_tables/blocks`, mining and tool-level tags, and `docs/assets-register.tsv` (one row per reused BTW CE file, with licence and source path).
- The generator never wipes shared folders. It deletes only files it wrote in an earlier run (`generated_files.txt`), never a file named after an id another thread owns, and it merges `lang/en_us.json` and tag files instead of overwriting them.
- Java side, package `registry`: `BtcfRegistries` (the central holder: `BLOCKS`, `ITEMS`, `SOUND_EVENTS`, `CREATIVE_TABS`; one line in `BtcfMod`), `BtcfBlocks`, `BtcfItems`, `BtcfSounds`, `BtcfTiers`, `BtcfArmorMaterials`, `BtcfCreativeTabs`, `BtcfTags`, `BtcfFlammability`, `spec/RegistrySpec`. Blocks `block/MachineBlock` (placeholder), `UnlitTorchBlock`, `UnlitWallTorchBlock`; item `item/ChiselItem`.

## How other threads plug in

- To give a spec block real behaviour: call `BtcfBlocks.overrideFactory("kiln_like_name", props -> new MyBlock(props))` in the mod constructor, before the registry event. `MachineBlock` is the placeholder, its javadoc marks the TODO hook.
- A block or item with its own registry class: register it yourself in your package (as power, heat and worldgen do) and add its BTW name to `EXTERNAL_BLOCKS` or `EXTERNAL_ITEMS` at the top of the generator, then re-run it. The block disappears from the spec and nothing is generated for it, so no duplicate id. `BtcfBlocks.get(name)` also finds external blocks in the `btcf` namespace.
- Currently external (`external.json`): blocks axle, powered axle (`axlePowerSource`), gear box, redstone clutch, hand crank, pulley, anchor, platform, rope (`ropeBlock`) from power; hibachi, bellows, stoked fire, loose brick, kiln, cauldron, crucible, soulforge, campfire (4 records) and oven (4 records) from heat. Items gear, water wheel, wind mill, vertical wind mill, wind mill blade, rope, hemp fibers, saw dust from power. A GameTest fails if an external id is also in the spec. (ran)

## Numbers (ran)

- BTW records: 300 blocks, 206 items. Blocks: 266 registered here, 25 external, 4 skipped as vanilla (workbench, chest, web, wooden door; vanilla changes belong to the vanilla thread), 5 double-slab records folded into their single slab (1.20.1 slabs have a double state). Items: 198 registered here, 8 external.
- Kinds (blocks): full 117, machine 34, slab 26, falling 23, stairs 21, small 18, plant 13, torch 4, pane 3, log 2, ladder 2, wall, leaves, pressure plate 1 each. Items: plain 115, food 43, armor 21, tool 11, block item 3, arrow 2, bow, fishing rod, shears 1 each.
- Stats read from the data: hardness, resistance, light, opacity, step and break sounds (17 BTW sound folders, 3 events each), flammability (applied to `FireBlock` by reflection), mining tool and harvest level (tags, steel needs level 4, level 1000 = unbreakable by tools), food values and effects, tool tiers (soulforged steel, 2250 uses), chisels, six armour families with BTW durability and points, arrows, bow, fishing rod, shears, fuel burn times (`FurnaceFuelBurnTimeEvent`).
- Id convention: snake case of the BTW name, identical to `tools/recipes/idmap.py` (a block that shares its BTW name with an item gets `_block`, for example `stake_block` and item `stake`).
- Textures and sounds: 187 block textures, 196 item textures, 17 sound folders, armour layer textures, copied from BTW CE (CC BY 4.0; 129 files carry per-file MIT notices that `docs/assets-register.tsv` records). Vanilla Minecraft textures are referenced by name only. Two blocks (`legacy_stone_and_oak_corner`, `legacy_stone_and_oak_siding`) have no BTW texture and use a generated placeholder PNG.

## Tests (ran, merged tree)

- `./gradlew test`: 101 JUnit tests passed, 0 failed (13 are ours in `RegistrySpecTest`: record counts, unique valid names, every blockstate, model, item model, loot table and lang entry exists, every texture and parent reference resolves, sound files exist, known stats).
- `tools/run_gametests.sh`: 98 GameTests passed (7 ours in `RegistryGameTests`: everything registered and no external id in the spec, block stats equal the spec, every block can be placed, loot tables and tags load, item stats, steel pickaxe numbers, fuel and fire chances).
- One change outside my package: `HeatGameTests.campfireWarmsUpThenCooksFood` now drops to a medium fire before putting the beef on, because `btcf:burned_meat` exists now and the heat code burns food on a large fire when that item exists. The heat thread should confirm that is what it intends.

## Not done or not verified

- (unknown) Nothing was looked at in a client: models, UV mapping, texture to block matching (it is a heuristic: explicit alias table, then the BTW file with the block's snake name), item tint and animation `.mcmeta` use need a playtest. Rows that need it stay `needs-playtest`.
- (unknown) Flammability uses reflection with the SRG name `m_53444_` and a fallback to the Mojang name; it was run only in dev (the 64 blocks got fire chances, GameTest checks one), not in a production jar.
- Drops: 170 blocks have BTW drop rules not ported (`drops_todo`); they drop themselves, slabs drop 2 when double. 54 blocks have metadata subtypes in the BTW lang (`variants_todo`); the next PR expands the ones the recipes use.
- Shapes of aesthetic blocks, machines, torches on walls and panes follow vanilla patterns; BTW-specific collision boxes are not ported.
- Machine blocks that no other thread owns (millstone, saw, turntable, hopper, screw pump, block dispenser and so on) are `MachineBlock` placeholders: a plain full block. Their owners replace them with `overrideFactory`.
- Decision 4 says the middle layer is vanilla deepslate. The recipes still use `mid_strata_*` ids; see the variants PR.
