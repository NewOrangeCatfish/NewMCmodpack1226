# Respawn freeze in the real client (2026-12-28)

The open point of `soak-2.md`: does a quick Respawn click freeze a real game? Tags: (ran) measured, (read), (inferred),
(unknown).

## Result (ran)

**Yes, it did: the world stopped for 1 to 5 s after nearly every quick click. Fixed.** After the fix the longest stop is
0.15 s in 48 deaths.

The fix from PR 34 (`respawn.md`) did not work in a real game. Its GameTest stand-ins are not ticked, so their dead body
was never removed.

## Numbers (ran)

Seconds after the Respawn click, median / worst. "Server stop" is the longest time between the starts of two server ticks
(normal: 0.06). The click is made as soon as the button allows it, 1 s after death.

| | old, OAT on | old, OAT off | fixed, OAT on | fixed, OAT off |
|---|---|---|---|---|
| Deaths | 12 | 12 | 24 | 24 |
| Server stop | 2.35 / 4.59 | 1.91 / 3.05 | 0.10 / 0.15 | 0.10 / 0.14 |
| Longest server tick | 1.65 / 3.02 | 1.75 / 3.00 | 0.08 / 0.14 | 0.08 / 0.14 |
| Longest client frame gap | 0.14 / 0.19 | 0.17 / 0.25 | 0.14 / 0.22 | 0.18 / 0.33 |
| Click until in the world | 0.14 / 0.17 | 0.19 / 0.46 | 2.9 / 5.0 | 3.1 / 4.6 |

- Old code is dev `13b945a2`. On the death screen, fixed code, the longest server stop was 0.17 s.
- The screen kept drawing in the old code. The player was let in at once and the world then stood still (inferred from
  these times: the client is told it is alive before the tick that makes the chunks).
- Now the wait is on the death screen instead, about 3 s. It is 1 s or so longer than the old wait and freeze together.
- OAT makes no difference that these runs can show.

Setup: the production client with the built jars, the pack's Create, Mekanism, Tinkers, Ice and Fire and JEI, Nightmare and
M.E.A. on, survival, seed 1218, view and simulation distance 8, 4 cores, frames drawn by the processor (no graphics card).
A made-up stop of 0.7 s before each run showed up as 0.70 to 0.73 s, so the timing sees what it should.

## Causes (ran)

1. A second after the death the game removes the dead body, and btcf's player data with it. `HardcoreSpawn` asked for that
   data while holding the respawn, got nothing and let the click through. The respawn then made the chunks on the server
   thread. The button unlocks at that same moment, so a real click always came too late to be held.
2. The Nightmare sky base look reads four places about 5 blocks away, first on a new player's first tick. Just after a
   respawn those chunks are not made yet, and reading them made the server wait (1 to 2 s more).

## Changed

- The wait keeps the dead player's data from the moment of death (`HardcoreSpawn.Plan`).
- It waits for the 3 by 3 chunks around the new place, not only the middle one.
- If none of the drawn places is fit to stand on, it draws more (12 at most) instead of making chunks at the click. Found
  by reading; not seen in the game.
- The sky base look gives up when a chunk it needs is not there.
- Tests that fail without the fix: `aClickAfterTheBodyIsGoneStillWaits`, `unfitPlacesAreDrawnAgain`,
  `theSkyBaseLookNeverWaitsForAChunk`.
- `leavingWhileWaitingThenRejoining` failed in CI on a docs-only pull request and once here in the full run ("respawned
  before the chunks were made"). The drawn places are random; where one is already loaded, the click is rightly not held
  (inferred: chunks or players other tests left behind). The respawn tests now put their places far outside the ring,
  where nothing is loaded, and clear every online player's last spawn time so that none counts as "just cast out".

The 1 to 2 s gaps of the stress test's stand-ins were most likely this same fault, not the test server (inferred: the soak
run was not repeated).

## Timing it again

`tools/client_shots/respawn_timing.py` (usage at its top). Its driver is `RespawnTiming.java`, built into a jar only with
`shots.gradle`, never into a normal build.

## Not covered

- A real PC with a graphics card, a slower PC, a dedicated server, multiplayer.
- A respawn next to a player who was just cast out is not held (those chunks are normally there already).
- A bed or anchor respawn is not held, as before.
- How much of the 3 s the eight extra chunks cost.
