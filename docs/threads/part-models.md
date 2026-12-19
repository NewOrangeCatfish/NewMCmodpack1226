# Thread: BTW sub-block models (siding, moulding, corner, bench, decorative wall, column, pedestal, table)

Owner playtest (2026-12-19): the wood parts looked bad in game and in JEI next to BTW. What was wrong and what changed.

## Causes (read from the code and BTW CE source, ran: nothing rendered, no client here)
1. (read) Block models had elements but no parent. An item model that points at such a model gets no display transforms
   (inventory, hand, ground), so the part is drawn flat, huge and unrotated. 346 block models had this, not only parts
   (kiln, candles, saw, chewed logs, axle ...). Fix: `tools/fix_block_display.py` gives them the parent
   `minecraft:block/block`. `gen_registry.py` calls it at the end; JUnit `BlockModelDisplayTest` fails on any regression.
   Other generators (gen_heat_assets and so on) that write parent-less models need the same one-line parent or this test fails.
2. (read) Shapes were invented, not BTW's. Now (pixels, from `SidingAndCornerBlock`, `MouldingAndDecorativeBlock`,
   `SidingAndCornerAndDecorativeBlock`, the Wall variants and `MouldingBlock` in BTW CE 3.1.1):
   - siding bottom half slab; corner 8 px cube; moulding 16x8x8 bar on any of **12** edges (was 8, the 4 vertical ones were missing).
   - bench: top y 6..8, one centre leg (wood 4 px wide, stone 8 px wide) 6 px tall (was two edge legs, facing state removed).
   - decorative wall: wood = fence (post 4 px, two rails), stone = cobblestone-wall style (post 8 px, arm 6 px wide, 13 px high);
     arms appear toward connected sides (fences, gates, walls, other decorative walls, any sturdy face); collision 1.5 high.
     Was a flat 16x16x8 slab.
   - column 10 px square (was 8); pedestal = 12 px base + 2 px step (14 wide) + 2 px cap (12 wide), standing or hanging
     (property `half`, hanging when the click is on a bottom face or the upper half of a side); table top 2 px (was 4) with a 14 px leg.
3. (read) Column sides use BTW's own column pictures (`*_column.png`, copied with credit, `docs/assets-register.tsv`); everything
   else keeps the vanilla look of the material. Sandstone parts use the sandstone top picture on every face like BTW.
4. Item shapes follow BTW's inventory render: siding standing half block, corner small centred cube, moulding centred bar,
   decorative wall a post with two arms.

## Not ported (inferred gaps)
- BTW shows a bench or table leg only when a fence or neighbour supports it; we always draw the leg (collision includes it).
- Bench no longer rotates (BTW has none). Waterlogging and merging two parts into one block are not ported.
- Wood parts use the vanilla plank picture, not BTW's 1.6.4 plank picture (the plank blocks are vanilla).
- Looks have not been seen on a screen (no client here): needs owner playtest, in JEI and placed.

## Evidence
See STATE.md entry; JUnit `PartBlocksTest` (shapes, model resolution), `BlockModelDisplayTest`, GameTest `partDecor` (batch part_decor).
