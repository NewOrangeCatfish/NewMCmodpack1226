# Bugs found through the original mods' patch notes (2027-01-02)

Idea: read what Better Than Wolves, Nightmare Mode, M.E.A. and MITE fixed, and check whether this mod has the same bug.

## Sources
- BTW CE: the full change log inside the BTW jar, 1.0.0 to 3.1.1 (also on Modrinth).
- Nightmare Mode: Modrinth changelogs. Newest is 1.1.7 (2026-12-25); this mod ports 1.1.6.
- MITE: https://avernite.ca/MITE/change_log.txt, R117 to R196. Read only. MITE has no licence, so nothing was copied or decompiled.
- M.E.A.: no usable patch notes. The repository has 14 short commit messages; the releases page could not be read.

Only the entries that looked like they could apply were checked. This was not a line by line audit of every entry.

## Fixed (ran: each test in `PatchNoteGameTests` failed before its fix, except the bed test and the "ring runs while the mill runs" control)
1. BTW 3.1.0/3.1.1: a ring of gear boxes kept itself powered after the mill stopped. A gear box now follows its input back and runs only if it reaches a source axle.
   BTW's own way (force one box off when a mill stops) was tried first: in this port the off and on pulses then circled the ring for ever (ran).
2. Block dispenser taking blocks back:
   - a chewed log came back as a new log (endless sticks and saw dust); it now keeps its damage;
   - a bitten cake came back whole; powder snow came out with a free bucket; budding amethyst, reinforced deepslate and frogspawn could be collected;
   - double slabs, candles, sea pickles, turtle eggs, snow layers and pink petals gave back only one;
   - unripe mod crops could be taken (BTW refuses them).
3. BTW 3.1.0: a carried burning crude torch never ran out and water did not put it out. Same for dropped torches. A lasting torch under water now becomes unlit.
4. BTW 3.0.0: comparators could not read the millstone, cauldron, crucible, pulley and brick oven.
5. Nightmare Mode: magic arrows could be multiplied (an Infinity shot paid back if the bow was put away; a piercing arrow paid on every mob and could still be picked up). It now comes back once at most.

Also tested and fine: the block dispenser places beds (BTW 3.1.1 fix).

## Looked at and left alone
- BTW 3.0.1: dying out of a beacon's range unbinds you. Here the binding stays. Not changed: it is a rules difference, and BTW's own code for it was not found in the sources read here.
- A spent crude torch placed by a dispenser gets a new full day. BTW's code does the same (read).
- Nightmare Mode 1.1.7 gives the water bottle back when making bread dough. BTW and this mod use up the bottle.
- Nightmare Mode 1.1.7 "cauldron has only 9 slots": BTW 3.1.1 also uses 9 for pickup and output (read), so this mod matches BTW.
- Eclipse drops and the eclipse zombie burst already need a player kill (read).

## Test runs (ran)
- Build with 649 unit tests, the four `--check` tools, and 1357 GameTests with the obtainability check: all passed.
- `REAL_MODS=all` GameTests: the first run had one failure, `iafDragonThatWantsToLandOverTheVoidFliesOn` (dragon at y=19 outside the island). Cause (ran): the test read the height at one instant while the dragon flies to random targets; a traced run alone also failed (y=28.8) with the dragon flying normally. The ladder shortcuts work fixed it the same way in dev at the same time (highest height after tick 300, above 30); that version is kept here. My version of the fix still failed with the catch code switched off, and with it 1357 tests and the obtainability check with all four mods passed (ran).

## Not tested
- Nobody has played with any of these changes. The torch changes are the ones a player will notice.
- No client code changed, so the client boot check was not run.

## Cloud build trap met on the way
Forge's maven returned 404 or "429" pages for several build jars. Fix used, outside the repo: a Gradle init script that points `maven.minecraftforge.net` at `/releases/` and Maven Central at Google's mirror, plus fetching the missing jars with curl into the Mavenizer cache.

## Second pass (2027-01-02): the rest of the entries

Fixed, each with a GameTest that failed before the fix (ran), unless said:
- Silk touch gave the loose or broken drop: stone, cobblestone, cobbled deepslate, bricks, nether bricks, grass block, mycelium, podzol, gravel, bookshelf, deep strata cobblestone, sparse mycelium (BTW 3.0.0). Three of these leave `tools/obtainable/known_alone.txt`.
- A respawn beacon that is out of range, in another dimension or broken now unbinds the player and says so (BTW 3.0.1, read in the 3.1.1 code). Drops still count the player as bound while the beacon stands. The severed message itself is not tested.
- Nightmare bread dough gives the glass bottle back (NM 1.1.7), recipe type `btcf:bottle_return`.
- Blood, Stone and Shadow Zombies spawn without tools or armour (NM 1.1.7).
- No bat or creeper scrolls in Nightmare (NM 1.1.2 for bats; the creeper half is from NM's code).
- Eclipsed Endermen drop Eyes of Ender only after the dragon (NM 1.1.6).
- A jungle repellent beacon also stops the spider to jungle spider swap (NM 1.1.0).
- A mob that suffocates drops nothing (BTW 3.0.0). It still drops if it carries a saddle, chest, horse armour, an inventory or picked up gear, so a player's items are never lost (our choice).
- Chopping blocks do not suffocate (BTW 3.0.0).

The two differences listed above as left alone are now fixed (beacon, bread bottle).

Not ported, so no fix applies: animals panicking when pushed, neutral mobs angering on suffocation, netherrack scaring animals, wild wolves turning hunter, crude obsidian, brick oven overcooking.

Handed to the BTW feature check: no monster spawns on wood, wool or wicker (BTW 3.0.0).

Checks: `tools/run_gametests.sh` 1389 tests passed (ran), four `--check` tools pass. `REAL_MODS=all` not run for this pass.

MITE: entries were read, none was found to apply to our MITE mobs (inferred, not tested in game).


## Third pass: the 1.x and 2.x entries

The "Fixed" lines of the BTW 1.x and 2.x notes that touch gameplay were gone through against our code (read). Three gaps were fixed, each with a GameTest (batch `patchNoteOldRules`):

1. Animals could not eat our grass slab, mycelium slab, loose sparse grass (block and slab) or sparse mycelium. The slabs are eaten like the full blocks, the sparse soils only by a starving animal. A cow that eats mycelium in any of these forms becomes a mooshroom (inferred: the full block already did this).
2. BTW 1.0.0: a hungry baby animal walked after its mother instead of eating, and could starve if it could not reach her. Vanilla's follow goal now waits while a graze goal runs (`EatFirstGoal`). The test fails without it.
3. BTW 2.0.0: Endermen and silverfish from the ender antenna beacon ignored the spawning rules. They no longer appear on bedrock, wood, wool or wicker.

Checks (ran): 1446 GameTests, the four `--check` tools. Not run: `REAL_MODS=all`, a real client.

Not ported, so the old fix does not apply yet: saplings in planters and vases (BTW 1.2.1), combining different slab kinds (BTW 1.3.0).
