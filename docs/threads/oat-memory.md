# OAT part 4: memory

Six fixes in `oat/`, switches under `memory.` in `config/oat.properties`. All new code; the ideas are the known ones, no
code copied. Tags: (ran) measured, (read) read in code, (inferred), (unknown).

## What each fix does

| Switch | What it does | Saved at the title screen, alone |
|---|---|---|
| `state_tables` | One table of variants per block instead of one per variant. A property change is one addition. | 117 MB |
| `multipart_models` | One baked model per multipart definition (walls, fences, pipes) instead of one per variant. | 108 MB |
| `property_maps` | Variants with the same property values share one list of them. | 38 MB |
| `model_names` | The variant part of model names is kept once per spelling. | 34 MB |
| `shared_shapes` | Equal block shapes and solid-side flags are kept once. | 25 MB |
| `shared_quads` | Equal model faces share their corner data; face lists are cut to size. | 20 MB |

## Measured

(ran) Production client, full pack (Tinkers, Create, Mekanism, Ice and Fire, JEI), 4-core cloud machine, no graphics card,
memory after a full clean-up, 2 runs each.

| | memory part off | memory part on |
|---|---|---|
| Title screen | 866 MB, 866 MB | 525 MB, 525 MB |

In a world (`oat/tools/bench.py`, scene `normal`, two runs each, with the other OAT parts as they were then, meter only):

| | memory part off | memory part on |
|---|---|---|
| Memory at the end of the run | 1284 MB, 1305 MB | 954 MB, 967 MB |
| Server tick, average | 12.2 ms, 13.3 ms | 12.9 ms, 13.5 ms |

The tick difference is inside the difference between two runs of the same setup. One `create` run with the world drawn
(`--look`) showed the machines turning and drawn.

Server side: the first three of `state_tables`, `property_maps` and `shared_shapes` also apply on a server. A property
change takes 14 to 28 ns with `state_tables` on and 23 ns with it off (ran, GameTest timing, two runs each, noisy), so it is
about the same speed or a little faster.

After merging with the startup, drawing and btcf slow-spot work (ran, one run each, every other part on): 868 MB with the
memory part off, 526 MB with it on, and the block variant comparison below still came out identical.

## Tested

- (ran) OAT: 16 JUnit and 6 GameTests (all parts merged so far). They change every property of every vanilla block and fluid variant and compare
  with the expected variant, and compare kept shapes and solid sides with what each block says.
- (ran) btcf suite with OAT loaded: 1279 passed, alone and with `REAL_MODS=all`; 1282 with `REAL_MODS=all` after the merge. The
  obtainability check and the four `--check` tools passed.
- (ran) Production client with the full pack, memory part on and off: for all 121,513 block variants of all mods, the
  property changes, collision and side shapes, solid sides, model faces and particle texture are identical. 38 variants
  whose model cannot be asked without extra data failed the same way in both. The check is
  `-Doat.memory.dump=<file>` (`memory/BlockDump.java`).
- Not tested: a real PC, frame rate, a dedicated server (needs the EULA), joining a server,
  and the mods that switch a fix off (FerriteCore, Canary, Radium, Hydrogen).

## Reloading resources (F3+T)

(ran) Production client, full pack, three reloads in a row, started by `-Doat.memory.reload=3` (`memory/ReloadCheck.java`,
which calls what F3+T calls). Memory after a full clean-up, before the first reload and after the third:

| | memory part off | memory part on |
|---|---|---|
| Title screen | 891 MB, 891 MB | 549 MB, 550 MB |
| In a world | 1349 MB, 1351 MB | 1000 MB, 1003 MB |

- Nothing grows from reload to reload.
- After each reload, all 121,513 block variants are identical with the part on and off. (72 Create table cloth lines differ
  between the first load and a reload, the same way with the part off.)
- In a world with a row of walls, panes, bars, fences and cables in front of the player, the screenshots after each reload
  are pixel for pixel the same as before it (below the sky), and on and off match apart from moving clouds.
- Not tried: a real key press (the check calls the same method), a resource pack change, joining a server.

## Risks (inferred)

- A mod that edits the corner data of a finished block face while the game runs would change every face sharing it.
  Turn off `memory.shared_quads` if faces look wrong.
- A mod that reads vanilla's private per-variant table gets a stand-in that still answers correctly, built on demand.

## Left alone

- About 26 MB of unbaked models that Forge keeps through `ModelManager.getModelBakery()`: a mod may ask for them later.
- About 68 MB of file indexes of the mod jars: file lookup belongs to the start time part.
