# What differs from BTW CE 3.1.1 on 1.20.1

Tags: (ran) (read) (inferred) (unknown). Source for every row is named; the BTW CE 3.1.1 numbers come from `data/*.json` extracted from the decompiled mod (names, numbers, rules only; no code is committed).

## 1. Ids and names

| Topic | Rule | Evidence |
|---|---|---|
| Namespace | Everything is `btcf:`. Entities are `btcf:dire_wolf`, `btcf:jungle_spider`, `btcf:windmill`, `btcf:water_wheel`, `btcf:soul_urn`, and so on. | (read) `lang/en_us.json` entity keys |
| Case | BTW camelCase names become `snake_case`: `gearBox` is `btcf:gear_box`, `sawDust` is `btcf:saw_dust`, `handCrank` is `btcf:hand_crank`. | (read) CREDITS.md rows, `docs/recipes.md` |
| Block and item with the same BTW name | The item keeps the plain name, the block gets `_block` (11 cases, for example `btcf:wicker_pane_block`). | (read) `docs/recipes.md` "Id mapping" |
| Metadata variants | BTW stored variants in block metadata. Here each variant is its own id: colours (`btcf:<colour>_wool_piece`, `_knit_wool`, `_wool_slab`, `_candle`, `_vase`), wood types (`btcf:oak_bark_box`, `btcf:birch_chewed_log`), shapes (`btcf:<material>_siding`, `_corner`, `_moulding`, `_column`, `_pedestal`, `_table`), planters, strata variants (`mid_strata_`, `deep_strata_`). | (read) `docs/recipes.md`; (ran) every registered block and item has a lang entry, model and blockstate (GameTest `WiringGameTests`) |
| Tuning fork | One item `btcf:tuning_fork` with NBT `{Note:n}`. | (read) `docs/recipes.md` |
| Tags | BTW tag ids become `btcf:<loc id>` item tags (276 tags, 1,019 entries), so other mods can use them. | (read) `docs/recipes.md` |
| Counts | About 440 generated blocks and 236 items in the spec, plus the machines, mobs and entities registered in Java. | (read) `src/main/resources/btcf_registry/`, `docs/REVIEW.md` |
| Find an id | `/give @s btcf:` and tab-complete, or the creative tabs "BTCF ...". JEI (optional) lists them too. | (read) |

Yarn 1.6.4 names that were misleading in BTW's data (`stone_bricks` is cobblestone, `stone_brick` is stone bricks) are mapped to the right 1.20.1 blocks by the recipe id table `tools/recipes/idmap.py` (read).

## 2. Stone strata and the world

BTW has three stone layers. Decision 4 (owner, 2026-12-19): keep vanilla deepslate for the middle one.

| Layer | Block | Where |
|---|---|---|
| Upper | vanilla stone (BTW-only variants exist as `btcf:upper_strata_*`, for example rough and placed stone) | from the surface down |
| Middle | **vanilla deepslate** | vanilla 1.20.1 deepslate zone, down to the deep line |
| Deep | `btcf:deep_strata_stone` and eight `btcf:deep_strata_<ore>_ore` blocks | the lowest layers above bedrock: from y -64 up to about **y -40** (BTW's "24 + rand(2)" above the world bottom, which is -64 here) |

- Where `btcf:mid_strata_*` appears in BTW data, we use deepslate: stone is `deepslate`, the cobblestone family is `cobbled_deepslate*`, slab/stairs/wall are `polished_deepslate_*`, bricks are `deepslate_bricks`. Variants vanilla lacks are `btcf:deepslate_*` blocks. (read: `docs/recipes.md`)
- The deep layer is a post-pass placed feature added to every overworld biome. It swaps only vanilla base stone blocks in a chunk, keeps ores, air, water and bedrock, and swaps the stone and deepslate version of an ore for its deep variant (coal, copper, iron, gold, redstone, lapis, diamond, emerald). Copper is new for 1.20.1 (BTW 1.6.4 has none); its deep texture is a recolour of iron. (ran: JUnit `StrataLayersTest`, GameTests on a flat test world; **unknown** in a generated world)
- Ores from other mods that generate after the post-pass do not see the deep layer. (read: `docs/threads/port-worldgen.md`)
- Vanilla 1.20.1 ore tables are kept (different heights and more ore than 1.6.4). Only one BTW addition is made: an exposed diamond vein (1 try per chunk at y -54 to -51, only blocks touching air become ore). Deep brown mushroom patches and BTW's spawn rules (no passive animals in desert, beach and river; no sheep or cows in swamp and jungle; horses in hills; swamp witch weight 1; fortress skeleton weight 10; monster cap 90) are in. (read, ran for the pure rules)
- Not done in worldgen: structure loot and block swaps (hampers for chests, soulforge in the fortress lava hall, baskets in witch huts), BTW sugar cane roots, pumpkins and desert wells (listed in `data/worldgen.json` `structure_block_usage`). Tree growers are vanilla. (read: `docs/threads/port-worldgen.md`, `docs/GAPS.md`)
- Nether and End are vanilla 1.20.1: it already has the lava sea at y 32 and quartz. (inferred)

## 3. What stayed the BTW way (all tested headless, none seen in a client)

From `docs/REVIEW.md` section 2 (read):

- **Core rules (M1):** difficulty modes, hunger, fat and health ladders, gloom, hardcore spawn, `/loc`, `/global`.
- **Getting started (M2):** BTW blocks and items with art, drops, farming (daily crop growth, weeds, planters, grazing), saplings, finite torches, snow rework, chewed logs and stumps, placed tools (sneak and right click a tool on a face), hold-to-craft items (bone carving, web untangling, sinew, wicker weaving, knitting).
- **Cooking (M3):** hibachi, bellows, campfire, kiln, oven, cauldron, crucible, soulforge, BTW food values, cake, tool tiers, fuel values.
- **Brick oven and mill stone:** no screens, as in BTW. Click the upper half of the oven front to put one thing in or take it out, the lower half to add fuel; hoppers cannot feed it. Click the mill stone to put one item on, click again to take it back.
- **Automation (M4):** axles, hand crank, windmills, water wheel, gear box, clutch, pulley and platform, mill stone, saw, turntable, hopper filters, block dispenser, detector, lens, piston packing, loom, screw pump, wicker and bark storage.
- **End game (M5):** 13 beacon effects and respawn, infernal enchanter, arcane vessel, soul urn builds, possession, blight, dynamite, infused skull.
- **Mobs and trades (M6):** dire wolf, squid, jungle spider, villager trades, mob drops.
- **Polish (M7):** 74 BTW effect ids with client code, 92 BTW CE sounds, particles, hopper, hamper, anvil and dispenser screens in BTW art, create-world difficulty button, BTW menu text.
- **Recipes:** 16 custom recipe types, 870 crafting and furnace recipes load. 203 vanilla recipe files are switched off with a `forge:false` condition the same way BTW removes them. JEI plugin (optional). (ran: counts from the generator `--check`; read for the 203)
- **Advancements:** 155 advancements in five tabs, with custom triggers. All 37 trigger events are hooked in code (read: `docs/advancement-events.md`, generated by `tools/gen_advancements.py`). Hooked means a GameTest or the code path exists; each hook still needs a human to see it fire in a client. (unknown)

## 4. Where we deliberately do it differently

These are the "ported-differently" rows (371 of 2,447 in the audit, `docs/GAPS.md`). The main reasons:

| Area | BTW CE | Here |
|---|---|---|
| Metadata blocks and items | one block id, subtype in metadata | one id per subtype (section 1) |
| Torches, ladders, pillar logs, buttons, plates, signs, bars | BTW classes with metadata orientation | vanilla blocks with block states; BTW numbers (hardness, drops, "wooden plate drops sawdust with the wrong tool") are applied by loot tables and tags |
| Water and lava | BTW classes change mob path weights | vanilla fluids; a mixin only makes lava light unlit torches. Vanilla path-finding already avoids water for land mobs. (read: PORTED_AS notes) |
| Bedrock | BTW class | vanilla bedrock; nothing spawns on it |
| Potato, carrot, saplings, farmland | metadata growth stages | `btcf:potato_crop`, `carrot_crop`, per-wood sapling blocks (`btcf:oak_sapling`, `btcf:blood_wood_sapling`, ...) and `btcf:farmland` / `btcf:fertilized_farmland` with a `weeds` state; planters are separate blocks |
| Fluids: milk | flowing block 1/16 high | `btcf:milk_fluid` puddle block that dries in two steps of 40 ticks; no flowing milk |
| Buckets | BTW places buckets as blocks | **sneak + right click** places it as a block; a plain right click still scoops and pours like vanilla (vanilla water, milk and empty buckets are not taken over). (read: `docs/REVIEW.md` known issues) |
| Food | BTW hunger scale 0 to 60, BTW values | same: vanilla shanks times 3. 43 BTW foods and 25 changed vanilla foods use the BTW table; any food from another mod is nutrition times 3 points with its own saturation (inferred: BTW has no rule for them) |
| Snow | custom snow cover block with 8 heights | vanilla snow layers with a mixin: piling, one-layer-at-a-time melt, shovel peels a layer. (read) |
| Mid strata | stone variant `mid_strata_*` | vanilla deepslate (section 2) |
| Clay | stone shovel is the only tool that digs clay well | any shovel, stone included, gives 4 clay balls (fortune applies, silk touch keeps the block); a bare hand or another wrong tool gives 1 clay pile plus 4 dirt piles (owner decision 2026-12-19). BTW's "stone shovel digs only clay" rule is not ported. (read: `docs/threads/port-last-five.md`) |
| Anvil | BTW 3 by 3 crafting grid | same grid and BTW art; a block with a large solid top above keeps it shut |
| Vanilla armor | | iron, chain, diamond and gold weigh too (iron set 24); weight over 10 sinks you in water; plate armor costs twice the hunger. (read: `docs/REVIEW.md` item 9) |
| Villagers | BTW professions | `btcf:villager` with farmer, librarian, priest, butcher, blacksmith; the trading screen is vanilla's, with xp scaled so the bar fills at BTW's thresholds |

## 5. Skipped on purpose (64 rows)

(read: `docs/features/*.tsv`, status `skip`)

- Legacy "Old ..." blocks and items (old oak fence, old carved pumpkin, old torch, old saplings, old wheat, old bed, old column/pedestal/table, old grass slab and the `legacy` package classes). A new mod has no old saves, so they are not built. Flip the row to `todo` in the table and re-run the audit if you want one. (inferred)
- Some BTW-internal classes with nothing to port (debug packet, stub item, render helpers, infinite arrow classes).
- Nine achievement rows are marked `skip` in the audit table. They still exist as advancements in the registry rows (155 of 155 done in `registry-achievements`). Reason for the skip mark: (unknown, check `tools/audit_features.py`).
- Two `/time` command strings.

## 6. Differences that come from Minecraft 1.20.1 itself

- Deepslate, copper, amethyst, goats and the rest of 1.20.1 content exist. BTW rules apply to them only where listed above or in `docs/vanilla-changes/`; for the rest, vanilla behaviour holds. (inferred)
- Vanilla `/difficulty peaceful|easy|normal|hard` still sets the world difficulty. (read: M1 report)
