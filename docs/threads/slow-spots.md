# Optimization part 1: btcf's own slow spots

Same behaviour, cheaper code. No switches: these are plain fixes in btcf, not OAT features.
Measured on a 4-core cloud machine, "before" = `b34bb170`. Tags: (ran) measured, (inferred) reasoning.

## What changed

| Slow spot | Fix |
|---|---|
| Passable leaves asked the leaves tag on every collision lookup | Each block state keeps the answer until tags are reloaded |
| Snow slowdown: a block lookup per living entity per tick | Finds the loaded chunk without adding a chunk ticket, which vanilla then reuses |
| Brick ageing patched "does this block tick?", asked on every random pick | The four bricks get the game's own random-tick flag once at setup; nothing is patched there |
| Brick ageing read the world on every random tick of every block | Reads it only for a brick |
| Torch blocks looked up by name on every check | Looked up once |
| M.E.A. torch search asked every block's name | Skips air, remembers which blocks are torches |
| Idle BTW hopper searching for items 10 times a second | Left alone, see below |

## Direct timings (GameTest server, before → after) (ran)

| What | Before | After |
|---|---|---|
| Cost of the leaves check, common blocks (with check minus without) | 20 to 22 ns | 0.4 ns |
| Same, 16,384 mixed block states (cold memory, noisy) | 78 to 86 ns | 14 to 42 ns |
| Random tick of a block that is not a brick (btcf's part and the call) | 35 ns | 4 to 8 ns |
| "Is this an unlit torch?" | 37 ns | 2 to 3 ns |
| Lava lighting torches beside it | 63 ns | 30 to 37 ns |
| Snow check, 48 mobs in 48 chunks | 187 ns | 112 to 116 ns |
| Same, as added on top of the game's own lookup of that chunk | about 40 ns | about 0 |
| One M.E.A. torch search around a mob | 407 to 441 us | 266 to 281 us |

## Long test world (ran)

`tools/run_soak.sh 1 fresh` with `REAL_MODS=all`, Nightmare and M.E.A., same seed, one in-game day, one run each.
"Middle" is a run with only the first half of the fixes (no brick flag, no torch search change).

| | Before | Middle | After |
|---|---|---|---|
| Average ms per tick at day 1.0 | 36.1 | 34.1 | 32.7 |
| Busy samples on the server thread | 59.5k | 56.1k | 49.8k |
| Server thread memory allocated | 136 GB | 128 GB | 126 GB |
| Total memory clean-up pause | 11.2 s | 9.4 s | 7.7 s |

One run each, and mob numbers differ from run to run. Do not read the tick time as proof of a gain.
The brick ageing hook was 5.6% of the server thread's allocations before and is gone after.

**Leaves in the sampler:** the sampler still charges about 6% to the leaves hook (6.2% before). The tag itself is no longer
asked: a counter showed 122,000 lookups over 24,000 ticks, nearly all at the start, then under 10 a second. The direct
timing above shows the cost fell to 0.4 ns. (inferred) The samples that remain are the first read of the block from memory,
which the game does right after anyway. The plan's target, "under 1% by sampling", is therefore not met as the sampler reads it.

## Looked at and not done

- **Idle hopper:** one search costs 55 to 80 ns. 1,000 idle hoppers are about 0.04 ms of a 50 ms tick. A cheaper search
  would need to track item movement and could miss items, so it stays.
- **Snow by biome:** a biome lookup costs about 300 ns against 27 ns for the block, and snow can be placed anywhere.
- **Snow from the block's own "entity inside" call:** it runs later in the tick and for every block the mob's box touches,
  so it would not behave the same, and the check no longer costs anything worth saving.

## Tests

- New `SlowSpotGameTests`: leaves follow a tag reload; bricks age through the state's random tick; all eight snow heights
  slow by the same factor. The jungle spider rule is covered by `WorldRulesGameTests`.
- (ran) Build, all GameTests, the four `--check` tools, client boot to the title screen.
- Not tested: a real PC, frame rate, a dedicated server (needs the EULA), `oat/tools/bench.py` scenes.
