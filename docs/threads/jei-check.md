# Today's recipes in JEI and the crafting table (2026-12-28)

Tags: (ran) measured, (read) read in code, (inferred), (unknown).

## Setup

(ran) Production client (the built jar, Forge 47.4.29) with JEI 15.75.0.244, Create 6.0.8, Tinkers 3.12.1.231, Mekanism
10.4.16.80 and Ice and Fire CE 1.2.7, in a Nightmare world. `tools/client_shots/prod.py`, commands in `ClientShots.java` and
`JeiShots.java`.

## Result

- (ran) JEI shows the recipes of PR 46 and PR 49. None of the 75 Nightmare-hidden, 6 removed or 238 switched-off recipes
  showed up among the recipes listed for the changed items.
- (ran) Every recipe JEI shows for the changed items gives that item and count in a real crafting table (110 recipes).
- (ran) Netherrack grinding is on Create's millstone page (the mill stone page is replaced with Create installed). Diamond
  gear melting is on the Stoked Crucible page. Eye of Ender has no recipe; the level 5 librarian sells it for a corpse eye
  and 4 Blood Orbs (the trade screen was looked at).
- (ran) With Tinkers there is no diamond axe, pickaxe, shovel or sword recipe, as before.
- (ran) A donkey walked through an End portal; after the dragon died two dragon eggs stood on the exit portal, one on the
  other. Both were collected in survival with a piston. The dragon was killed by command and Ice and Fire's End trial was
  off (the default).
- (ran) Every crafting recipe JEI lists (3272 after the fixes) was laid out as drawn, through every picture of its cycling
  slots, and the result taken. 11 differ, all Tinkers' own display-only entries (repair, overslime, bacon).

## Found and fixed

1. The oak fence gate, trapdoor and boat pictures also cycled through spruce, birch and jungle planks, which give their own
   wood's item (PR 49).
2. The deepslate brick stairs and cobbled deepslate stairs grids had two answers: BTW's 6 and vanilla's 4. The clash test
   compared items but not counts. It does now, and vanilla's two recipes are off.
3. JEI showed difficulty recipes the world has switched off (the infinite torch from coal). Older than today.
4. The wool block recipe showed white wool for every wool colour. The result now turns with the pieces. Older.
5. Wool pieces, knitted wool and wool clothes were all drawn grey: the colour was never registered. Older.

## Not done, not tested

- (unknown) On a joined server JEI assumes the default difficulty for fix 3; the server does not send its own.
- (unknown) The donkey egg with Ice and Fire's End trial switched on.
- "Uses" of spruce, birch or jungle planks no longer lists the oak gate, trapdoor and boat. Mixed woods still make them.
- Looked at means screenshots from a software-drawn client.
