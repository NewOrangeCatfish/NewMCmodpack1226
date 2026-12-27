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

## Measured

Numbers to come.

## Tested

To come.

## Not tested

- A real PC, a dedicated server, Canary and Radium.
- Far mobs in an actual game by a person.
