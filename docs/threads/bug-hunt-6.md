# Bug hunt 6: Create machines (PR 33) and the respawn wait (PR 34)

## Result

One gap found and fixed, in the respawn wait. Nothing found in the Create part.

## Respawn

- Fixed (ran): a player who left on the death screen and came back after the server had been restarted (quitting to
  the title in singleplayer does that) had no new place being made, so the click could freeze the game as before PR 34.
  A player who joins dead now gets the columns drawn again, and the button label sent again.
- Two players dying in the same tick and clicking at once: both wait, both get up (ran).
- Leaving while the respawn is held back: not respawned behind their back, comes back dead, gets up after a click (ran).
- (read) Not changed: a player whose bed was broken before the death is not waited for, so that respawn can still
  stall while chunks are made, as before PR 34.

## Create

- (read) `create.behaviours`: every place where Create 6.0.8 changes a machine's parts (constructor, initialize, read,
  attach late, remove) makes the tick list again. Create swaps parts in the redstone link, brass tunnel, mechanical
  crafter and factory panel.
- (ran) Turned mechanical crafter finds its chest with OAT on. With the two "swap" hooks taken out of OAT, the same
  test fails.
- (read) The btcf recipe lookup keeps no "this machine has nothing to do" state: an empty machine is checked again on
  every call, and the sorted list is made again when the recipe objects change.

## Checks (ran)

- `./gradlew build`, JUnit 634 passed; four `--check` tools.
- `tools/run_gametests.sh`: 1296 passed, no new unreachable item.
- `REAL_MODS=all WITH_OAT=1 tools/run_gametests.sh`: 1296 passed, no new unreachable item.

## Not tested

A real client, two real clients, a real server restart (the test makes the server forget the drawn columns instead).
