# Pickaxe ladder: how players find out

Owner approved the ladder on 2027-01-02. This part shows which pickaxe an ore needs.

## What was built
- Ore tooltip "Needs a bronze pickaxe" (and so on), gold text, in the inventory and JEI (`btcf/ladderhint/client/LadderTooltips`).
- The same words on the first swing with a too-weak pickaxe or a bare hand. A too-weak pickaxe leaves the ore in place (`btcf/ladderhint/LadderHints`).
  Chisels, other tools, bare hands and creative break blocks as before.
- Only blocks in the block tag `btcf:ladder_gated` (filled by the ladder build). The pickaxe named is the lowest tool tier that gets the drops.
- One advancement per pickaxe, each naming the next ore (`tools/gen_ladder_hints.py`, pack `btcf_techtree_tinkers_ladder`, only with Tinkers).
  Stone and iron keep their ids; "diamond pickaxe" is now the steel pickaxe.
- Guide book chapter "The pickaxe ladder"; three old guide lines corrected (bronze nuggets for the chisel, melter without iron ingot).
- Fixed: the inventory scan looked at one stack per item, so an old flint pickaxe could hide a better one from the advancements.

## With the ladder merged
- Only ores stay under a too-weak pickaxe. Deepslate, the deep strata stone, obsidian and Underworld cobble name their
  pickaxe too but still break (and drop nothing), so nobody is shut in a hole they cannot dig out of.
- The older gold ore test expects the ore to be kept while the ladder is on.

## Look-at box (Jade, owner's ask 2027-01-02)
- Optional mod, Jade 11.13.4 by Snownee (CC BY-NC-SA 4.0), downloaded by the installer (`-NoJade` skips it). Never in the repo.
- `ladderhint/client/jade/LadderJadePlugin`: on a block that needs a pickaxe, that pickaxe's head top right (the Tinkers pick
  head; rung 12 shows BTW's whole soulforged pickaxe, it has no head) and one line "Harvest Level: Bronze". Nothing on any
  other block, shovel and axe blocks included (owner's ask 2027-01-02). Jade's own harvest tool icons are removed everywhere,
  also without Tinkers. GameTest `lookAtBoxShowsOnlyPickaxes` goes through every registered block.

## Looked at in the real client (2027-01-02, Tinkers and Jade installed)
- Jade box, ore tooltip, weak-hit message, ladder advancements, guide chapter, ores, ingots and pick heads: all render.
- Fixed: the guide's tenth chapter fell off the contents page, so the contents now run onto a second page.

## Tests (ran)
1367 GameTests pass with real Tinkers and without; the generator `--check` tools pass; the built jar reaches the title
screen alone and with Tinkers and Jade.
