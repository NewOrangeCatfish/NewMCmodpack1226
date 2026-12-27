# OAT: Mekanism and Tinkers' Construct

Tags: (ran) measured, (read) read in code, (inferred), (unknown).

## Result

- **Mekanism:** one fix, `mekanism.sleepwalls`. In the test base the server tick fell by about a quarter.
- **Tinkers' Construct:** nothing built. It costs too little to be worth it.

## What was measured

Four new scenes in `oat/tools/bench.py` (only run when named with `--scenario`): `flat` (the empty flat world), `mekanism` and
`mekanismidle` (16 copies of a base: four ultimate factories fed by logistical transporters, pumps, pipes, electrolytic
separator, gas tanks, a 5x5x5 dynamic tank, a 3x4x3 induction matrix, universal cables; 3088 Mekanism block entities),
`tinkers` and `tinkersidle` (16 smelteries with faucet, casting basin, hopper, and a melter each). Full pack, view distance 12,
4-core cloud machine.

(ran) Before the fix, one run each, 2400 ticks after 2400 of warm-up, milliseconds per server tick:

| Empty | Mekanism working | Mekanism idle | Tinkers working | Tinkers idle |
|---|---|---|---|---|
| 2.27 | 7.19 | 4.91 | 2.95 | 2.69 |

So 16 working smelteries add about 0.7 ms of the 50 ms a tick may take. No change was built for Tinkers.

(ran) A temporary timer around every ticking block in the idle Mekanism base: the wall blocks of the dynamic tanks and
induction matrices took about 1.5 of Mekanism's 2.5 ms, at roughly 0.7 µs each. Their tick finds nothing to do.

## The fix: `mekanism.sleepwalls`

In a formed multiblock, a wall block, a pane of structural glass and a filler part inside (induction cell and provider,
turbine rotor and coils, fission assemblies and the like) is taken off the level's ticking list. It is put back when the shape
changes (broken, repaired, merged), when its glass changes, or when its comparator reading has to be looked at again. The
block that runs the shape, ports and valves are never put to sleep, nor is anything outside a formed multiblock. New code;
nothing copied from another mod. Server side only: the client ticks these blocks as before.

(ran) On against off, three runs each taking turns, 1800 ticks after 1800 of warm-up, every run of one side clear of the other:

| Scene | Tick average, off → on | Slowest 1% | Blocks asleep |
|---|---|---|---|
| mekanism (working) | 7.92 → 6.09 ms (-23%) | 12.95 → 10.91 | 2080 |
| mekanismidle | 5.44 → 4.11 ms (-24%) | 9.37 → 7.33 | 2080 |

Both sides made the same number of ingots and pumped the same amount. One `off` run of the working scene crashed at game start
(a Forge config NullPointerException, before the world) and was run again.

The gain goes with the number of such blocks: about 0.65 ms per 1000 (inferred from the table). One 5x5x5 tank saves next to
nothing; a full size 18x18x18 induction matrix filled with cells would be about 5800 blocks (inferred).

## Behaviour (ran)

`MekanismMultiblockGameTests` (btcf tree, so that it runs with the real mod) builds a dynamic tank with a glass window and an
induction matrix with two comparators, breaks and repairs walls, glass, a cell and puts a stone inside. With
`REAL_MODS=mekanism`, with and without `WITH_OAT=1`, every traced number (comparator signals, stored power and water after
each change) is the same, and with OAT the test also requires the blocks to have gone to sleep.

## Not checked (unknown)

- Boiler, turbine, fission and fusion reactor, SPS and evaporation plant: their classes are on the list after reading their
  code, but none was built in a test.
- A chunk with a sleeping multiblock unloading and loading again in play (a loaded block is new and awake).
- A real PC, a dedicated server (needs the EULA), other Mekanism versions than 10.4.16.80.
- Block entities of Mekanism machines, cables and pipes cost the rest of the time. No clear single waste was found there.
