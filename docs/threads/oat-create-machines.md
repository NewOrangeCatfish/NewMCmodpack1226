# OAT: Create's machines, server side

Tags: (ran) measured, (read) read in code, (inferred), (unknown).

## Result

- **`create.behaviours` (new OAT switch):** a Create machine now ticks only those of its behaviours that do something when
  ticked. In the factory scene, time spent ticking block entities fell by about 10% (0.80 ms of 8.29 ms per server tick).
- **btcf recipe lookup:** our own machines sorted their recipe list again at every lookup, and empty ones looked every tick.
  The sorted list is now kept and an empty machine does not look. About 8% less memory churn per tick in the same scene.
  This is a fix in btcf itself, so it has no OAT switch.
- **A cache for "may this chunk's machines tick?"** was built, measured, showed no gain and was removed.
- Compared as whole separate runs, server tick time is **not** clearly different: the gain is smaller than the run-to-run noise.

## The scene

`bench.py --scenario factory` (`FactoryBase.java`): 25 copies of a 30x30 module, about 8750 block entities, 5100 turning Create
blocks, 50 contraptions; presses, saws, deployers, fans, mixers, millstones, crushing wheels, crafters, arms, fluids, item
lines, contraptions, btcf machines, and idle machines and belts. A run fails if a station stops working.
New report line `block_entity_ms`: server time per tick spent ticking block entities.

(ran) Full pack, view distance 12, 4-core cloud machine: about 15 to 18 ms per server tick (a tick may take 50 ms).

## Where the time goes

(ran) Flight recording of the first version of the scene, before any fix. Block entities were about 61% of the server thread.
Of the block entity time:

| Part | Share |
|---|---|
| Visiting each block entity (removed? in range?) | 26% |
| Create's behaviour loop, including the behaviours' own work | 23% |
| Belts | 20% |
| Vanilla hoppers (since replaced by chutes: the pack has no hopper recipe) | 11% |
| btcf looms, all idle | 3% |
| Funnels, basins, crafters, fluids, chutes, saws | 2.5 to 3% each |

Outside block entities, loose items lying or falling were about 16% of the server thread and contraption collision about 3%.

## Measurements

(ran) Separate runs, 5 rounds, before (`create` off, old btcf jar) against after (which then still had the range cache):

| Per server tick | Before | After |
|---|---|---|
| tick time, ms | 18.12 | 17.95 (no clear difference) |
| block entity time, ms | 9.06 | 8.46 (lower in all 5 rounds, ranges overlap) |
| memory allocated, kB | 3344 | 3061 (-8.5%, clear) |

Separate runs drift by 2 to 3 ms, so each fix was then switched on and off inside one running game, in blocks of 50 ticks
(temporary code, not committed). This removes the drift between starts.

(ran) `create.behaviours`, on and off in the order off-on-on-off, 14400 ticks: block entity time 7.49 ms on, 8.29 ms off.
Difference 0.80 ms, 95% range 0.70 to 0.90.

(ran) Four states in random blocks, about 3000 to 4000 ticks each, noise about 0.3 ms:

| State | Block entity ms | kB per tick |
|---|---|---|
| all on | 7.24 | 2818 |
| behaviours off | 7.63 | 2822 |
| range cache off | 6.97 | 2875 |
| old btcf lookup | 7.56 | 3067 |

The range cache made nothing faster here (also 8.39 ms without it against 8.46 ms with it in the separate runs).

## How `create.behaviours` keeps machines the same

(read) Create's `SmartBlockEntity.tick` calls `tick()` on every behaviour. Many behaviours (filters, links, value boxes) do not
override `tick` or `lazyTick`, so the call does nothing. The list of the others is made at the first tick and made again after
`initialize`, `read`, `attachBehaviourLate` and `removeBehaviour`. A class counts as having work if it overrides either method
anywhere above Create's base class, or if that cannot be told, so a behaviour from another mod is not skipped.
Machines do the same work in the same order, at the same speed.

(ran) Build, OAT tests, all GameTests with Create, Mekanism, Tinkers, Ice and Fire and OAT loaded, and the four `--check`
tools passed. Every station of the factory scene worked with the fixes on.

## Not made faster, and why

- Belts, funnels, chutes, arms: the item-moving thread's part.
- Contraption collision: real movement physics, no safe shortcut found.
- Loose items: ordinary Minecraft item entities, not Create's machines.
- Recipe search by deployers (every tick on a belt) and crafters (once per craft): about 2 to 3% of block entity time. A cache
  would have to know everything another mod's recipe looks at, so it was left alone.

## Not checked

(unknown) A real player's base, a slow PC, and frame rate. Nothing was tried outside the cloud machine.
