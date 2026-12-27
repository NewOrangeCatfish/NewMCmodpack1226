# OAT combined: all parts together (2026-12-27)

Measured commit `dc156672` (all parts merged, before the bug hunt fixes of PR 21), plus a far-away-mobs scene added to the
measuring code. Tags: (ran) measured, (read), (inferred), (unknown).

## Tests with everything on (ran)

`./gradlew build`; OAT's 31 JUnit and 19 GameTests; all 1282 btcf GameTests with OAT and every pack mod; the four `--check`
tools; client start to the title screen; `hiding_check.py` walls (350 pictures, 0 differ) and machines (221, 0 differ).

## Everything on against everything off (ran)

4-core cloud machine, no graphics card, full pack, Nightmare on, view distance 12, 1200 warm-up and 2400 measured ticks,
3 runs each, taking turns. "Tick" is milliseconds per server tick (50 is the limit). Every tick and memory difference shown
is one where the runs do not overlap, except the Create tick.

| Scene | Tick, average (off → on) | Slowest 1% | Memory in use, MB |
|---|---|---|---|
| normal (one player, night) | 9.98 → 7.15 (-28%) | 13.7 → 9.6 | 1282 → 961 |
| travel (flying, new chunks) | 23.9 → 18.7 (-21%) | 58.2 → 49.2 | 1495 → 1188 |
| create (100 blocks of machines) | 8.47 → 8.38 (no change) | 13.7 → 13.4 | 1180 → 858 |
| mobs (240 penned around the player) | 13.7 → 12.4 (-10%) | 19.0 → 17.0 | 1188 → 867 |
| farmobs (240 in pens 72 blocks out) | 9.47 → 8.50 (-10%) | 12.4 → 11.1 | 1170 → 843 |

Title screen: memory 849 → 525 MB, start 34.1 → 29.3 s (5 runs each).

**Read the `normal` and `travel` gains with care:** most of them come from the smaller spawn circle (`world.spawnrange`),
which changes play. Mobs loaded in `normal`: 228 → 143.

## Each part off, the rest on (ran, 3 runs each; start time 5)

| Part | What it gives |
|---|---|
| world | tick -25% in normal (9.62 → 7.24), -20% in travel (22.95 → 18.33). This is the spawn circle. |
| mobs | tick -8% with penned mobs (13.93 → 12.77), -7% with far mobs (9.36 → 8.72). The slowest ticks of the penned scene overlap. |
| mobs.farthink alone | tick -5% with far mobs (9.19 → 8.72) |
| memory | memory -322 MB in the world, -325 MB at the title screen, start -3.1 s, tick unchanged |
| startup | start -1.8 s (31.1 → 29.3) |
| hiding | software graphics only: frame behind a wall with 300 things hidden about 41 → 26 ms; all in view +0.3 to 0.8 ms |
| drawing | not measured here; needs a PC with a graphics card (see `oat-drawing.md`) |

## Not built, and whether it is worth it

Shares are of busy server-thread samples inside the measured ticks, one profiled run per scene, everything on. Shares below
method level are unreliable (the sampler charges memory waits to nearby code), so only whole jobs are used.

| Idea | What was measured | Verdict |
|---|---|---|
| Remember what blocks mean for path finding | 20% in the penned crowd, under 1% in normal play and flying | **Maybe.** The clearest candidate for crowded farms. Pens make mobs retry, so measure an open field first. |
| Move chunk saving off the server thread (new, not in the plan) | unloading and saving 21% while flying, 1 to 2% otherwise | **Maybe.** The biggest cost while exploring, but risky with mods that keep data on chunks. |
| Let idle machines sleep | block entities 27% in the Create base, but those machines are working (Create 15%, hoppers 6%); 300 idle furnaces 0.5% | **No** for now |
| Skip water updates in new chunks | water and lava 6% while flying, about 1% otherwise | Low: only part of it can be skipped (inferred) |
| Faster recipe and tag checks | recipes at most 0.2% | No. The tag samples point at btcf's leaves check, which a counter showed almost never asks (`slow-spots.md`). |
| No needless copies in spawning | at most 1.4% | No |
| Biome from the loaded chunk | at most 2.4% | No |
| Remember capability lookups | at most 1.3% | No |
| Cheaper sending of mob changes | 1 to 3% | No |
| Faster explosions | at most 0.8% | No |
| Re-path only moving mobs on block change; faster village and portal search | the scenes do not build, trade or use portals | (unknown) |
| Faster surface rules when exploring | terrain generation runs on other threads, not measured | (unknown) |
| Block shapes on several threads at load | about 1.8 s of start time (`oat-startup.md`) | No: start time matters least, and it could break loading |
| File index for mod files | under 0.5 s (`oat-startup.md`) | No |
| Trim unbaked models (26 MB) and jar file indexes (68 MB) | of 525 MB | No |

## Not checked

- Frame rate and stutter on a real PC.
- PR 21's changes (fish keep their normal limit, far mobs pause less, hidden-part textures) are not in these numbers.
- A dedicated server, several players, the Nether and End, a base a person built.
