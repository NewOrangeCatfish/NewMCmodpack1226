# Respawn: world spawn fallback and freeze (2026-12-27)

The two open points from the long stress test (`soak.md`), checked again on current dev.

## World spawn fallback: the test setup (ran)

The stress test's stand-in players never confirm a teleport, as a client does, and the server moved only the old body
during a respawn. So the log showed the world spawn. 24 deaths on normal terrain with a confirming stand-in: 24 random
places. A real game client: 3 deaths, 3 random places.

`HardcoreSpawn` and the beacon respawn now put the new body at the place at once, so the server is right before the client
confirms (and if the client leaves before it does).

## A real world spawn fallback found on the way: superflat (ran)

The mod asked for ground at or above `Level.getSeaLevel()`, which is 63 in every world. Superflat ground is near -60, so
every respawn there went to the world spawn. It now uses the generator's sea level (63 in normal worlds, no change there).

## Respawn freeze: was still there for a quick click, fixed (ran)

The chunks of the new place are made from the moment of death and take a few seconds. A click before that made the server
thread wait for them. Now the respawn is held: the player stays on the death screen, the game keeps running, and the
respawn happens when a place is ready (20 seconds at most). `HardcoreSpawn.holdRespawn`, `RespawnWaitMixin`.

Normal terrain, seed 1218, 4 cores, 8 chunk view distance, 12 deaths for each row, temporary test not kept:

| Click Respawn after | Before: game frozen | Now: death screen after the click | Now: longest server stop |
|---|---|---|---|
| 1 second | 0.3 to 2.3 s | 0 to 2.5 s | 0.11 to 0.22 s |
| 5 seconds | 0.07 to 0.1 s | none | 0.07 to 0.12 s |

"Longest server stop" is the longest gap between two server ticks in the 5 seconds after the click (normal gap 0.05 s).

Test: `anEarlyRespawnClickWaitsForTheNewPlace`.

## Not covered

- A player's own machine, multiplayer, and the client's own loading of the new terrain (not timed).
- A player who spawns next to other players (before the Nether) is not held; those chunks are near a player already.
