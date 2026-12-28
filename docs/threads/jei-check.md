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
- (unknown) In the trial run two elemental dragons were at height 9, well under the island's surface, about 30 s in. Not
  looked into: whether a player can reach them there.
- "Uses" of spruce, birch or jungle planks no longer lists the oak gate, trapdoor and boat. Mixed woods still make them.
- Looked at means screenshots from a software-drawn client.

## Follow-up: the donkey egg with the End trial on (2026-12-28)

Production client, JEI and the four big mods, Nightmare world, `elemental-trial` and `emperor-rules` on
(`prod.py --trial`).

**Release blocker found and fixed: the game crashed as soon as the trial began.** `NoSuchMethodError:
DriedCrystal.is`. Making the release jar renamed that static helper to the SRG name of `Entity.is` (a mixin puts its
interface on an Entity) but left two callers on the old name: the trial's crystal healing, and the emperor rules'
"you broke a crystal" punishment. In every build since 2026-12-25 (b2901d09). Development runs do not rename, so no
GameTest could see it. The helper is now `isDried`.

- (ran) `tools/check_jar_links.py` (new, part of `./gradlew build` as `verifyJarLinks`) reads the renamed jar against
  the unrenamed one. It named the three broken callers before the fix (the third was a GameTest) and none after.
- (ran) One-off scan of the fixed jar against the game, Forge and mod jars: no other call to something missing (46,670
  uses, 489 could not be proven either way). OAT's jar: same result.
- (ran) After the fix: trial begins, the three elemental dragons die (`/kill`), 200 tick gap, the Ender Dragon
  arrives, dies (`/damage` as the player). No dragon egg before its death; after it exactly 2, stacked at y 64 and 65.
- (ran) Hitting an End crystal by hand under emperor rules now gives the lightning debuffs instead of a crash.
- (ran) `./gradlew build`, the four `--check` tools, GameTests 1319 passed alone and with the real mods, client start
  check.
- (unknown) Dragons killed in a real fight rather than by command; a second world; multiplayer.

