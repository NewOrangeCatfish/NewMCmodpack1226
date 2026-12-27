# OAT part 5: start time

Two client-only fixes in OAT, each with a switch in `config/oat.properties`. Both turn themselves off when ModernFix is installed.

| Switch | What it does | Where |
|---|---|---|
| `startup.models` | Asks each block model object for its parent models once. Vanilla asks once per block state, so a fence or pipe model did the same search hundreds of times. | `ModelBakery` constructor |
| `startup.stitcher` | While packing textures, each space remembers how much room is left and refuses at once what cannot fit. Same layout as vanilla. | `Stitcher$Region.add` |

## Measured (ran)

Production client to the title screen, full pack, btcf at dev `77f8d8f1`, 4-core cloud machine, no graphics card, one sitting, 5 runs each, on and off taken in turns.

| Setup | Seconds (5 runs) | Average |
|---|---|---|
| both off | 21.6, 22.0, 23.0, 22.0, 22.4 | 22.2 |
| both on | 21.4, 20.4, 20.8, 20.8, 21.0 | 20.9 |
| only `models` | 21.2, 21.2, 21.2, 21.2, 21.4 | 21.2 |
| only `stitcher` | 22.0, 22.0, 22.2, 22.0, 22.5 | 22.1 |

- **Gain: 1.3 s, about 6%.** The plan's target was 3 s. Not reached.
- Packing the block textures alone went from 2046 ms to 69 ms (17,777 textures). It runs beside model loading, so it only counts once `models` is on.
- Same result with the fixes on and off: all 14 texture atlases have the same layout, all block state models give the same faces (121,513 states, 1,885,710 faces). Item models match too, except 92 Mekanism and Tinkers ones that already differ between two runs with the fixes off.

The layout and model comparison used throwaway logging mixins that are not in the repo. GameTests never load client mixins, so these fixes have no GameTest; `EachOnceTest` covers the small shared helper.

## Where the rest of the start time goes (read from a profile)

- **Looking up files costs well under half a second**, spread over several threads. The planned file index would gain almost nothing, so it was not built.
- About 8 s is Forge's own launch: finding mods and patching classes. Not touched.
- About 1.8 s is Forge recomputing the shape of every block state on one thread when loading ends. Doing that on several threads, or later on demand, would be the next gain. Not done: it runs other mods' code from new places and could break loading, and it overlaps the memory part (shared shapes).

## Not tested

- A real PC, a graphics card, a slow disk. Seconds there will differ.
- With ModernFix installed (the owner asked not to test the studied mods on the pack). The switch logic itself is covered by the base's tests.
