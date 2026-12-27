# Drawing a big Create base (2026-12-27)

Client side only. New code written from what the profile showed; no code copied. Tags: (ran) measured, (read) read in code,
(inferred), (unknown).

## Where the time went (ran)

A test base in the real client with the full pack: 25 modules of belts, depots, basins, presses, a fluid tank and an arm,
all loaded with items. Samples of the drawing thread (Java code only), over three viewpoints, before the change:

| Job | Share of the drawing thread's samples |
|---|---|
| Drawing block entities | 47 to 53% |
| of which writing item models (belts, depots, basins) | 23 to 32% |
| Sorting see-through faces each frame (flat items) | 8 to 12% |
| Flywheel (spinning shafts, cogs, presses) | about 1% |
| Client game tick (all of it, not only Create) | 25 to 29% |

- Create hands its spinning parts to Flywheel, which draws them on the graphics card. They cost the processor very little.
- Items on belts, depots and basins are written again by the processor every frame, one face at a time. That is the
  large part.

## What was built

| Switch (`config/oat.properties`) | What it does | Off by itself when |
|---|---|---|
| `drawing.itemquads` | Writes item models into the drawing buffer a shorter way. Items only; terrain and blocks are untouched | Embeddium, Rubidium, Oculus, OptiFine |
| `drawing.itemsort` | Sorts see-through faces by counting instead of comparing | Embeddium, Rubidium, Oculus, OptiFine |

Both give the game's own output byte for byte. Both help all item drawing, not only Create's (Mekanism and Tinkers items
included). A glint, an outline or another mod's own kind of buffer keeps the game's writing. Flywheel is not touched.

## Checked (ran)

`python3 -I oat/tools/items_check.py` (production client, btcf, OAT and the pack mods):

- 4317 items written both ways: 0 differ. 120 more draw themselves and are left alone.
- 4000 made-up faces (own colours, own light, own directions): 0 differ.
- 300 see-through sorts with many equally far faces: 0 differ.
- Four still pictures of the test base, fixes on and off: 0 pixels differ.
- JUnit: 2500 random sorts against the game's own order, with NaN, infinities and both zeros.

## Speed (ran, 4-core cloud machine, no graphics card)

| Measure | Game | OAT |
|---|---|---|
| Sorting 5000 faces | 346 to 376 µs | 62 to 66 µs |
| Writing 200 items, after warm-up | 655 to 740 µs | 566 to 600 µs |
| In the test base: samples spent writing items | | 29 to 44% fewer |
| In the test base: samples spent sorting | | 55 to 75% fewer |

Whole-frame time is **not** a clear number here. One run showed 7 to 10% less processor time per frame on the drawing
thread, the next was too noisy to show anything (the same setup varied by 30% between rounds). The software renderer is
most of a frame on this machine.

## Looked at and left alone

- **Flywheel and contraptions:** about 1% of the drawing thread. Nothing to gain without replacing Flywheel.
- **Client ticking of Create machines:** spread thin over Create's own behaviour code. Skipping any of it risks breaking
  machines.
- **Item drawing itself** (leaving out far items, flat stand-ins): changes what is seen.

## Not covered

- **The gain on the owner's PC is unknown.** F8 with `drawing.itemquads=false` and `drawing.itemsort=false`, then both
  true, standing in the same place in front of full belts, says what it is worth.
- A base with few items on show gains little or nothing.
- Shaders and Embeddium were not tested (both fixes turn off with them; OptiFine is probably not seen that way).
