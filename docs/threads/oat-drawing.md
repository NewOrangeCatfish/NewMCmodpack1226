# OAT part 6: drawing extras

Client only. New code written from the ideas in the research notes; no code copied from Embeddium or OptiFine. Minecraft's
block renderer stays.

## What it does

| Switch (`config/oat.properties`) | What it does | Off by itself when |
|---|---|---|
| `drawing.textures` | Animates only the block textures somebody can see | Embeddium, Rubidium, OptiFine |
| `drawing.rebuild` | A time limit per frame on rebuilding chunks | Embeddium, Rubidium, OptiFine |
| `drawing.frames` | The processor may run only a few frames ahead of the graphics card | Embeddium, Rubidium |
| `drawing.options` | The off switches below | never |

Numbers and off switches are in `config/oat-drawing.toml` and take effect when the file is saved:
`rebuildMillisPerFrame` (5), `framesAhead` (3), and `[draw]` `rainAndSnow`, `particles`, `sky`, `clouds` (all `true`,
so the game looks as before until one is changed). F3 shows two OAT lines on the right.

**The texture rule, so that nothing freezes:** a texture stops moving only while nothing but the terrain has ever used it,
and no section holding it is in view. Once anything else reads it (an item, a particle, a tank renderer, a screen, a
Create contraption) it keeps moving until the game restarts.

**The rebuild rule:** held-back sections stay marked and are done in a later frame. Sections the player changed and
sections right around the camera are never held back, and every frame does at least a few.

## Tested

Cloud machine, software graphics (no graphics card), production Forge 47.4.29 client with the built jars.

- (ran) 6 JUnit tests for the three pure rules.
- (ran) btcf and OAT alone: water, lava, fire, portal, magma, prismarine and sea lantern move; 60 of 69 animated textures
  rest. With rain, particles, sky and clouds switched off, the screenshots show exactly those missing. Night ground is
  as dark with the sky off as with it on.
- (ran) Full pack with Create, Mekanism, Tinkers, Ice and Fire and JEI: all mixins apply; 421 animated textures, 4 to 10
  moving in the test scenes; a spinning Create contraption keeps its textures moving, also after teleporting away; opening
  the inventory with JEI's first page woke none.
- (ran) Rebuild limit at 1 ms, view distance 12: work was held back after a teleport, and the finished view looks the same
  as without the limit (749 sections drawn against 753 and 761 in two unlimited visits).
- (ran) One animation step for all 421 textures takes 2.8 ms here; with only the visible ones it takes 0.007 ms. These are
  software-graphics figures: a real graphics card takes these pictures differently, so the gain there will differ.

## Not tested, needs a real PC

- Frame rate and stutter for any of the four. The cloud client is capped and drawn by the processor.
- Whether `framesAhead` changes how the mouse feels, on a real driver.
- Embeddium or OptiFine installed (the switches turn off by mod id; OptiFine is probably not seen that way).
- Shaders, and a resource pack with many more animated textures.
