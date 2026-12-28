# Crafting grids with two answers (2026-12-28)

Tags: (ran) measured, (read) read in code, (inferred), (unknown).

## Result

(ran) No two recipes share a crafting or Soulforge grid with different results any more: btcf alone; with Create, Tinkers,
Mekanism, Ice and Fire each alone; with all four; and with Create + Ice and Fire, Tinkers + Ice and Fire, Create + Tinkers.
Each with Nightmare off and on and every difficulty. One pair is left alone on purpose: vanilla's two 1 gunpowder + 1 paper
rocket recipes give the same rocket.

The one exception to "BTW's pattern stays": BTW itself gave three nether brick mouldings to both its own nether brick
fence (here `btcf:nether_brick_wall`) and the vanilla nether brick fence.

## The check

`gametest/CraftingClashGameTests` (batches `craftingClashes`, `craftingClashGrids`). It lays out every loaded recipe with
the items it accepts (all combinations, or 600 samples of a big one, plus mixed fills) and asks every other recipe. A new
clash fails the run and is printed as a `[clash]` line with the grid. CI runs it without the other mods: after a change to
mod recipes also run `REAL_MODS=all`. Under a minute on its own: `BTCF_GAMETEST_FILTER=craftingClashes`.

## What moved

| Grid | Keeps it | The other one now |
| --- | --- | --- |
| 6 spruce, birch or jungle planks | BTW wall | that wood's trapdoor: BTW's trapdoor shape (2 sticks + 4 planks, 1 trapdoor; was 2 for 6 planks) |
| 1 spruce, birch or jungle plank | 2 sticks | that wood's button: BTW's shape (that wood's corner over redstone) |
| Planks of one of those woods in BTW's gate and boat shapes | that wood's gate and boat (vanilla) | oak gate and boat from oak, blood wood or mixed woods |
| Planks of one of those woods in BTW's trapdoor shape | that wood's trapdoor | oak trapdoor from oak, blood wood or mixed woods |
| 6 stone, stone bricks, nether bricks, bricks, sandstone in stair or wall shapes; 1 iron ingot | BTW's stairs, walls, nugget | the vanilla twin: 1 to 1 from BTW's, and back |
| 3 nether brick mouldings | `btcf:nether_brick_wall` | nether brick fence: 6 mouldings give 4 |
| 2 slabs | BTW's full block back | chiseled stone bricks, nether bricks, deepslate: 4 slabs in a square give 2 |
| 4 bricks | BTW's loose brick slab | plain decorated pot: 5 bricks (boat shape). Pots with sherds are unchanged |
| 2 pointed sticks | knitting needles | no grid repair of pointed sticks |
| 1 cocoa bean | vanilla brown dye | `btcf:cocoa_beans`: 2 beans give 2 |
| 1 wither skull + soul urn + soul flux | Infused Skull | the dragon head copy is gone (BTW's "skull 5" is the Infused Skull) |
| 6 white cobblestone, stairs shape | white cobble stairs | the legacy twin recipe is gone (white stone stairs still come from white stone) |
| Wicker block, wicker slab alone | wicker panes | the recipes that turned them into themselves are gone |
| Glass, nether star, obsidian (Tinkers) | BTW beacon | Tinkers' copy of the vanilla beacon recipe is off (the mod already removes vanilla's) |
| 1 sand (Tinkers) | BTW sand piles | blank sand casts: 3 sand give 12 |
| 1 soulforged or Tinkers steel ingot, steel block (Mekanism) | that steel's own nuggets or ingots | Mekanism's two recipes take only Mekanism steel |
| 1 copper ingot (Create, Tinkers, Ice and Fire) | Create's nuggets | Tinkers: 2 ingots give 18 (only with Create). Ice and Fire: 6 give 54 (only with Create or Tinkers) |

Same ratios as before unless a number says otherwise.

## Also found and fixed

(read) `0184_rope` made **9 rope from 1 rope** and `piston_packing/0045_rope` packed 9 rope into 1. BTW's rope coil block
is not in the mod, and rope stood in for it. Both recipes are gone.

(read) The achievement "Bring Home the Beacon" asked for the vanilla beacon, which the mod does not let you craft. It could
only be earned through Tinkers' copy. It now asks for `btcf:beacon`, so "beacon_all" behind it can be earned too.

## Tests

(ran) 645 JUnit, the `--check` tools, 1319 GameTests with btcf alone and 1319 with all four mods, both with the
obtainability check. The vanilla beacon is now listed as not obtainable with mods too (`known_with_mods.txt`), as it
already was without them.

## Where

- BTW rows: `tools/generate_recipes.py` (`port_skip`, `OWN_WOOD_PLANKS`). Hand-written: `data/recipes_extra/`.
- Mod recipes: `shared_grids()` in `tools/gen_techtree.py` (no `work/scan` needed for those files).
- `btcf:conditional` takes `unless_only`; new type `btcf:sherd_pot`.

## Not done, not tested

- BTW's rope coil block does not exist (a missing block, not added here).
- Seen, not changed: Tinkers also adds its own vanilla daylight detector recipe, though the mod removes vanilla's. No
  grid is shared, so it is a second way to get one.
- (unknown) JEI and the recipe book were not looked at in a client. The pictures of the oak gate, trapdoor and boat still
  cycle through all planks, because mixed woods do make them.
- No new numbers are from BTW: the 3 sand, 6 ingots, 5 bricks, 4 slabs and 6 mouldings were picked because the grid was free.
