# Long stress test, second run (2026-12-27/28)

Repeat of `soak.md` on dev `1e47c164` (OAT, the End lag fixes, the 100/130 mob limit in a 6 chunk circle, the new
respawn). Create, Mekanism, Tinkers and Ice and Fire loaded, Nightmare and M.E.A. on, OAT on with all switches.
Tags: (ran) measured, (read), (inferred), (unknown).

## Result (ran)

No crash, no btcf exception and no sign of a leak. No fault of ours was found, so no game code changed.

- 15 in-game days with a save and reload in the middle: hardmode, Blood Moons, Bloodwither, the whole dragon fight,
  Underworld, the Hell night.
- One player at 20 ticks a second, fixed phases, then 40 deaths.

## One player, ms per server tick (50 is the limit) (ran)

| What was going on | Average | 99th percentile | Monsters within 64 blocks |
|---|---|---|---|
| Day | 11.0 | 40 | 27 |
| Night | 9.9 | 14 | 44 |
| Blood Moon | 11.6 | 19 | 51 |
| Dragon fight, three dragons alive | 21 to 22 | 48 to 52 | 89 to 98 |
| End after the fight | 13.0 | 20 | |
| Night after the dragons | 10.7 | 16 | |
| Blood Moon after the dragons | 12.7 | 19 | |
| Eclipse | 13.7 | 24 | |
| Nether | 21.1 | 32 | |

The day, night, Blood Moon and dragon rows are from a first run of the same code (its dragons were never hurt, a harness
fault), so their 99th percentile includes the 30 seconds of settling. The other rows come from the second run.

## Five or six players in up to six places (ran)

The long run keeps far more loaded than one player does. Two segments of the same world.

| What was going on | Average | 99th percentile |
|---|---|---|
| Before hardmode, day and night | 19 to 20 | 39 to 42 |
| Hardmode, day and night | 28 to 29 | 48 to 51 |
| First Blood Moon | 34 | 60 |
| Dragon fight | 41 to 43 | 80 to 81 |
| After the dragons, day and night | 37 to 41 | 60 to 84 |
| After the dragons, Blood Moon or Hell night | 49 | 73 to 83 |
| After the dragons, eclipse | 51 | 106 |

Do not compare these with `soak.md` one to one. Monsters ignored its stand-ins (they were marked invulnerable); now they
chase and attack them, so there is path finding and combat that the first run did not have.

A profile of 25 minutes after the dragons (ran): mob AI 20 %, mob spawning 16 %, movement and collision 11 %, sending
entity changes 9 %, random ticks 9 %. Shadow Zombies are the largest group of mobs there; the time under them is the
game's own zombie code. btcf's own checks are each about 1 % or less. OAT 1.4 %.

## Memory and leaks (ran)

Heap after a full clean-up: 657 MB on day 1, 938 MB on day 9.5, 735 MB after the reload, 934 MB on day 15. It follows the
number of loaded chunks (4,010 chunk holders on day 1, 10,989 on day 15, as more players in more places were added).
Player bodies alive always equalled players online, after 45 respawns. Five worlds, never more.

## Respawning (ran)

- 45 respawns in the long run and 40 one-player respawns: all at a random place, none at the world spawn.
- The Respawn click itself takes 0 to 57 ms. A click right after death is held a moment (up to 6 s) on the death screen.
- After a click within a second of dying, the longest gap between two ticks on the test server was 1 to 2 s. After 5 s or
  more on the death screen it was about 30 ms.
- That gap is chunk loading that the GameTest server does all at once between two ticks (split measured: between ticks up
  to 2.2 s, inside a tick up to 0.1 s; inside a tick 0.3 to 0.5 s now and then while the old area is saved). A real server
  only does such work in the spare time of a tick (read), so it should not freeze like this (inferred). Not proven: a real
  server needs the EULA, and a real client was not timed.

The same with OAT on and off, 16 to 17 deaths each, clicks within a second of dying (9 each): longest gap median 1.3 s
with OAT and 1.0 s without, longest 2.3 and 1.7 s; inside a tick at most 0.44 and 0.14 s. Both have the gap, so OAT does
not cause it. So few deaths, each at another random place, cannot say whether the smaller differences are real. The
stalls inside a tick are the game saving the old area's chunks while unloading them, with and without OAT.

## Explained from the first run

- "UUID of added entity already exists" for a mob head: a Tinkers' Construct fault. Its charged creeper head drop puts the
  head into the world and also into the drop list (read in `WorldEvents.creeperKill`). The game refuses the second copy,
  so one head drops. Harmless, not ours, left alone.
- Fireballs that stay: fire creeper and ghast-type fireballs that fly past the ticking area stop there, as in the unchanged
  game (read). Up to 141 during a Blood Moon; they cost nothing while frozen.

## Seen once, not explained

- A 5 s gap between ticks right after the reload, around the first respawn (all four cores busy with world loading and
  compiling). Not seen again.
- A single tick of 1.7 s on day 10 with mixed chunk work. The 25 s tick of the first run did not come back.

## The test itself (changed)

`SoakGameTests` and `tools/run_soak.sh`:

- Stand-ins confirm teleports and press Respawn as a client does, and monsters can see them (the damage is thrown away).
- Tick times are summed by what was going on. Every day the live players, worlds and chunks are counted.
- `BTCF_SOAK_SOLO=1`: one stand-in, 20 ticks a second, fixed phases, then deaths. `WITH_OAT=1` loads OAT.
- A Blood Moon before and after the dragons is forced.

## Not covered

A real client (frame rate, its own memory), a real player's building and fighting, farms or walled bases, the Underworld
boss, anything after day 101, a dedicated server.
