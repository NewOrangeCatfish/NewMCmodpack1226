# OAT part 2: mobs

Makes the server spend less time on mobs. Code in `oat/.../oat/mobs/` and `oat/.../oat/mixin/mobs/`. Ideas only, no code
from other mods.

## What was expensive (ran, `mobs` scene, full pack, Java Flight Recorder)

240 mobs in a walled field. Shares of server thread samples, overlapping:

| Work | Share |
|---|---|
| Mob thinking | 30% |
| … of which "is there anyone I should run from?" (`AvoidEntityGoal.canUse`) | 12% |
| Looking for nearby entities | 19% |
| Movement and collision | 19% |
| Path finding | 6% |

Ice and Fire gives every farm animal a goal that looks through all living things near it for something scary. The game asks
each candidate "are you alive" (which takes a lock) before asking the goal's own cheap question.

## The fixes

| Switch | What it does | What changes in play |
|---|---|---|
| `mobs.search` | Target and run-away searches skip candidates that are not nearer than the best so far, and ask the goal's own filter first | Nothing: the same mob is picked (compared with vanilla's answer in a GameTest) |
| `mobs.collide` | A moving mob only asks "what can I bump into?" when an entity section nearby holds something solid (boat, shulker, or another mod's solid class) | Nothing |
| `mobs.farthink` | A calm mob far from every player starts a target or run-away search every 8 ticks instead of every 2 | Far mobs notice other mobs a little later (about 2 s on average for a target instead of 0.5 s, worked out from the numbers, not timed) |

`mobs.collide` and `mobs.farthink` turn themselves off when Canary or Radium is installed.

### "Far" in `mobs.farthink`

The owner's rule: full brain within about 48 blocks of a player, slower beyond; bosses and hunting mobs always full.
Picks made while the owner was asleep:

1. Far means more than 48 blocks **and** more than the mob's own follow range plus 4, so a Nightmare hunter that sees 120
   blocks still notices a player at once.
2. Only searches for someone slow down. Wandering, grazing, breeding, looking around and whatever a mob is already doing go
   on at full speed, because slowing them would slow far farms (BTW's grazing counts how often it is asked).
3. Always full: a mob with a target, hurt in the last 5 seconds, burning, leashed, ridden or riding, a raider in a raid, a
   mob with 100 health or more, bosses (tag `oat:full_brain`), mobs of other mods (only `minecraft` and `btcf` slow down),
   and every mob in its first 2 seconds.
4. Villager brains are not slowed: their sensors drive iron farms and schedules.

## Left alone

- Path finding (6%): the part that could be saved looks like about 1% (inferred).
- A faster way to find entity sections: its own time was under 1% in this scene.
- The lock on entity data: removing it trades safety for speed and is not in this part's list.

## Measured (ran)

`mobs` scene (240 penned mobs around the player), full pack, on against off taking turns, 4-core cloud machine, commit
`a4a6540d`. `off` means `--off mobs`.

| Number (mean of 6 runs each) | On | Off |
|---|---|---|
| Tick, average ms | 12.69 | 13.70 |
| Tick, slowest 5% ms | 16.24 | 17.96 |
| Tick, slowest 1% ms | 19.25 | 21.32 |
| New KB per tick | 2050 | 2085 |

- About 7% faster on average. The runs overlap, so bench.py does not mark it `apart`. Pairs (on / off): 12.82/12.57,
  11.54/12.68, 10.87/12.66, 13.54/15.04, 12.39/14.40, 15.00/14.83.
- The plan's target was 10% on a crowded farm. It was not reached.
- Profile, one run each: looking for nearby entities 23.5% to 11.3%, "who do I run from" 13.7% to 9.2%, movement and
  collision 21.7% to 18.5% (shares of each run's own samples).

Far mobs (240 mobs in four pens 72 blocks out), 3 runs each, `mobs.farthink` on against off, the other fixes on:

| Number | On | Off |
|---|---|---|
| Tick, average ms | 7.34 | 7.21 |
| New KB per tick | 1588 | 1672 |

No clear change in time (the runs differ by more than that). About 5% less new memory. So `mobs.farthink` is worth little
once `mobs.search` is on. It stays on because the owner asked for it.

The far scene is a local change to `bench/Scenario.java` that was not committed: the bench has no far-away scene.

## Tested (ran)

On `dev` at `96215e07` (with the world, memory and hiding parts in) plus this work:

- `./gradlew build`: passed.
- `oat/tools/test.sh`: JUnit and 19 OAT GameTests passed.
- `WITH_OAT=1 REAL_MODS=all tools/run_gametests.sh`: all 1282 passed, Tinkers, Create, Mekanism and Ice and Fire verified.
- The four `--check` tools: passed.

The numbers above are from before the world part was merged. They were not taken again.

## Not tested

- A real PC, a dedicated server, Canary and Radium.
- Far mobs in an actual game by a person.
- Each fix's own share in repeat runs: only the three together, and `mobs.farthink` in the far scene.

## Seen on the way, not changed

- btcf's `EclipseEvents.onTick` took 1.2% of server samples in the first profile, mostly asking each mob for its maximum health.
- Animals still spend time on Ice and Fire's "something scary?" goal: the search itself and Ice and Fire's own filter.
