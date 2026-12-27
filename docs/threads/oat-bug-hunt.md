# OAT bug hunt (2026-12-27)

Looked for changed behaviour in the optimization mod after its eight parts were merged (`dev` at `dc156672`). Tags: (ran)
measured or run, (read) read in code, (inferred).

## Fixed

| What was wrong | Part | Fix |
|---|---|---|
| Debug lines ("OAT textures", "OAT rebuilds") stayed on the screen in normal play, without F3 (ran, seen in a screenshot of the built jars) | drawing | Shown with F3 only. |
| Fish spawned about 60 % less. Fish vanish at 64 blocks with or without the smaller spawn circle, but their limit was cut from 20 to 8 (read) | world | A limit is scaled only when the circle really shortens the distance at which those mobs vanish. Monsters, bats and squid as before. |
| Far from players, every goal in a mob's target list waited, also ones that count how often they are asked. A phantom 48 to 64 blocks away looked for players every 12 s instead of 3 s (read) | mobs | Only searches wait: target searches and running away. |
| A block a piston was pushing could be left undrawn when it stuck out from behind a wall (inferred) | hiding | A wider box for moving pistons. |
| Looking for walls marked the textures of full blocks as "in use", so they kept animating for good (read) | hiding with drawing | OAT's own look at a model does not count. |
| A line OAT adds to `config/oat.properties` joined the last line when the file had no final line break; a `false` there then read as on (read) | base | Added on a line of its own. |

## Checked

- (ran) OAT: JUnit and 19 GameTests passed.
- (ran) btcf suite with OAT and Tinkers, Create, Mekanism and Ice and Fire: 1282 passed.
- (ran) Production client, built jars, full pack, all four bench scenes with the world drawn: no mixin errors, no crash.
- (ran) Development client, full pack with OAT, by hand: magma, sea lantern and prismarine rest when out of view; a chest,
  a pig and a zombie were still there after flying 3000 blocks away, coming back, saving and reloading.
- (read) Nothing in the four pack mods hooks entity collision, despawn distance or mob limits, so those fixes do not go
  around them.

## Not tested

A real PC, a dedicated server (needs the EULA), several players. The hiding pictures were not all taken again
(`hiding_check.py`).

## Seen, not ours

One error in one client start: Jupiter (a library Ice and Fire needs) failed to read Flywheel's settings file while Forge
was rewriting it. No crash.
