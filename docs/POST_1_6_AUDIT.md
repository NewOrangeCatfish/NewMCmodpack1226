# Post-1.6 additions audit (thread "Make 1.20 blocks follow BTW rules", 2026-12-20)

Owner ask: BTW is 1.6.4, we run 1.20.1. Everything added in between must not skip a BTW progression step. Tags: (ran) tested, (read) read from a file, (inferred) reasoning, (unknown) not checked.

## What was wrong (owner playtest 2)

- Acacia (and dark oak, mangrove, cherry, crimson, warped, bamboo) had no BTW rule: a log dropped whole by hand and a log became planks in the crafting grid. Cause (read): `tools/gen_vanilla_block_rules.py` only ruled the four BTW woods, and only four `<wood>_planks` recipes were switched off.
- The river clay was the vanilla grey-blue clay block. BTW draws its clay block with `btw:clay_ore` (dirt with clay spots; read from the BTW CE jar, constant pool of the patched Block class: field `fcBlockClay` -> `btw:clay_ore`). We never used that texture.
- A pumpkin broke by hand and became a carved pumpkin in the grid (two generated recipes, `0202` and `0360`).
- "Oak shows the spruce texture": (unknown) cause not reproduced. Every committed chewed log, stump and spike model of the four BTW woods already points at its own wood (ran: `WoodTexturesTest`). The most likely cause is that the broken tree was dark oak, acacia, mangrove or cherry (none had a chewing system, so they showed vanilla or the neighbour's look). Now every wood has its own.

## Fixed in this thread

| Area | Rule now | Where |
| --- | --- | --- |
| Acacia, dark oak, mangrove, cherry | Same as oak: an axe fells the log, anything else chews it (chewed log, spike, stump base, own bark item with own texture), planks only by saw or axe chopping | `log/LogChewing`, `log/LogRegistry`, `tools/gen_modern_woods.py` |
| Crimson, warped, bamboo | Planks only by saw or axe; stems and bamboo blocks give saw dust by hand (no bark, no chewing) | `tools/gen_vanilla_block_rules.py`, `tools/gen_modern_woods.py` |
| Textures | Eight distinct sets (stump, stump top, chipped log, bark item), the four new ones are our own recolours of the BTW oak art (CC BY 4.0, CREDITS.md) | `assets/btcf/textures` |
| Clay | The vanilla clay block uses `btcf:block/clay_ore` (BTW dirty clay), so rivers show dirt with clay spots | `assets/minecraft/models/block/clay.json` |
| Pumpkins | `minecraft:pumpkin`, `btcf:fresh_pumpkin`, carved pumpkin, jack o'lantern drop only to an axe; shears carve a fresh pumpkin into a carved pumpkin plus 4 seeds (vanilla pumpkins already do that); no grid carving | `farm/FreshPumpkinBlock`, `gen_vanilla_block_rules.py`, `generate_recipes.py` (NO_HAND_CARVING) |
| Dirt kinds | Podzol, coarse dirt, rooted dirt and dirt paths give loose dirt with a shovel and 6 dirt piles otherwise (was a whole dirt block by hand); red sand like sand | `gen_vanilla_block_rules.py` |
| Recipes switched off (12) | barrel, campfire, soul campfire, soul torch, soul lantern, candle, blast furnace, smoker, stonecutter, loom, leather (rabbit hide), stick from bamboo | `tools/gen_post16_gates.py` |

## Checked and left alone (inferred reasoning)

- Ores and tools of 1.20 (copper, netherite, amethyst): need the Nether, caves or copper smelting; no vanilla furnace exists, so ingots come from BTW's kiln and crucible. Copper has no tools.
- Stone kinds (granite, diorite, andesite, tuff, calcite, blackstone, basalt, deepslate): vanilla needs a pickaxe to drop them, so a stick or a hand gives nothing.
- Storage and utility blocks that need iron or the End (ender chest, shulker box, lodestone, respawn anchor, beacon): endgame, gated by the End fight.

## Open (not done, owner or a later thread decides)

- Food: sweet berries, glow berries, honey bottle, beetroot, dried kelp and the other post-1.6 foods are not in the BTW food table; they keep vanilla food values (unknown how `BtcfFoodData` treats them; needs a test).
- Wooden items of the new woods (doors, fences, gates, stairs, slabs, boats) still use the vanilla recipes from sawn planks; BTW's replacements (sidings, mouldings, corners, benches) exist for the four BTW woods only. The oak fence, button, boat, trapdoor, stairs recipes are off, the new woods' are not.
- Smouldering logs, work stumps (chisel) and charred stumps exist for the four BTW woods only; a modern stump hit with a chisel just chews.
- Mobs and drops added after 1.6 (drowned, phantom, piglin, bee, axolotl, villager professions) belong to the mob threads.
- Bamboo plants, sugar-cane-like growth, kelp, sweet berry bushes, cave vines are hand-harvestable; (unknown) whether BTW has an equivalent rule.
- Every texture of the new woods is procedural, never seen in a real client: owner playtest.
