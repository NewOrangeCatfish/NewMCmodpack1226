# OAT part 7: hiding the unseen

Mobs, dropped items, chests, signs and machines that are completely behind solid blocks are not drawn. They still move,
tick and make sound: only the drawing is skipped. All new code; no code copied. Tags: (ran) measured, (read) read in code,
(inferred), (unknown).

## Switches (`config/oat.properties`)

| Switch | What it does |
|---|---|
| `hiding.entities` | Mobs and dropped items behind walls are not drawn. |
| `hiding.blockentities` | Chests, signs, banners and other block entities. |
| `hiding.machines` | Also the big ones that ask to be drawn anyway: Create presses, mixers, arms, belts, tanks and flap displays, the Tinkers smeltery, Mekanism multiblocks. |
| `hiding.dragons` | Also Ice and Fire dragons, tested with a box far bigger than the body. |
| `hiding.watch` | Brings things back the moment a block is removed. The first two need it. |

The first two turn themselves off when Entity Culling, Oculus (shaders) or Immersive Portals is installed.
`/oathiding` in game shows how much is being skipped right now.

## How it stays safe

- Something is hidden only when every straight line from the eye to its box runs into a solid block. The eye has some slack
  around it, so a small move cannot show something before the next look. (ran) JUnit checks 6000 random worlds against
  3000 straight lines for every "hidden" answer.
- Only full, opaque blocks count as cover: no glass, leaves, slabs, stairs or textures with holes.
- A removed block cancels the answers behind it at once. A mob that left the box it was tested with is drawn.
- A kind of mob whose drawn size was not measured is never hidden. 152 kinds are in the table
  (`oat/src/main/resources/oat/hiding/reach.properties`, written by `oat/tools/write_reach.py`).
- Always drawn: players, your mount, glowing or named things, leashed mobs, projectiles, fishing hooks, and anything in
  the tags `oat:always_drawn` (entity types and block entity types).

## Checked in a real client

`python3 -I oat/tools/hiding_check.py --scene walls|machines|zoo|speed` (production client, btcf, OAT and the pack mods).
The pictures are taken with the hiding on and off while the game is paused and compared pixel by pixel.

| Scene | Result (ran) |
|---|---|
| `walls` | 350 pictures, standing and moving, and two walls opened by a block: 0 differ. |
| `machines` | A Create base, Create tank, Tinkers smeltery and Mekanism tank: 221 pictures, 0 differ. |
| `machines --flywheel-off` | Same with Create drawing everything itself: 221 pictures, 0 differ. |
| `zoo` (mobs) | 152 kinds, 0 draw outside their box. |
| `zoo --only blocks --flywheel-off` | 2106 block states, 329 kinds drew something, 0 outside their box. |

With the other OAT parts merged in (ran): btcf build with 634 JUnit tests, OAT's 28 JUnit tests and 6 GameTests, all
1282 btcf GameTests with OAT and every pack mod, the four `--check` tools, and `walls` and `machines` again. All passed.

## Speed

(ran) 240 mobs and 64 chests, 4-core cloud machine with **no graphics card**, two rounds.

| Frame time, median | hiding on | hiding off |
|---|---|---|
| All behind a wall (300 not drawn) | 30.4 and 29.7 ms | 45.7 and 44.5 ms |
| All in view (6 not drawn) | 44.2 and 43.6 ms | 44.8 and 43.4 ms |

With everything in view the cost is about 0.3 ms more per tick on the game thread and about 5 ms per tick on a separate
thread; frame time did not change beyond the difference between rounds.

## Not covered

- **The gain on a real graphics card is unknown.** The owner's PC has to say what it is worth.
- **Create's moving parts** (shafts, cogs and the like) are drawn by Flywheel when it is active, not by the code this part
  patches, so they stay drawn. The gain for a Create base was not timed.
- **Never hidden**, because they draw far from their block: Create rope, hose and elevator pulleys, chain conveyor, track
  station, schematicannon, weighted ejector, beacons, end portals and gateways, structure blocks and a few more.
- **Moving mobs** are not in the pictures (a paused game holds them still); walking pictures move the eye.
- Not tested: shaders, Embeddium, Sodium-like renderers, other players, mods outside the pack.
- The check code ships inside the jar. It does nothing unless the game is started with `-Doat.hiding.check`.
