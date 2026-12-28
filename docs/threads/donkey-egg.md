# Donkey egg

Owner request (2026-12-28): if a donkey enters the End, there are 2 dragon eggs. The eggs appear after the dragon fight only.

## What it does

- A donkey that reaches the End (portal, command or spawn) is remembered in the world's data (`btcf_progress`). Mules do not count.
- The next Ender Dragon kill lays one extra egg on the exit portal. On a first kill that makes 2 eggs, one on top of the other.
- Once per world. More donkeys or more dragons give no more eggs.
- A donkey that arrives after the first kill: the next respawned dragon leaves 1 egg (vanilla leaves none), so the world still ends with 2.
- The donkey does not have to live until the kill. (coordinator's pick, owner told)
- As in vanilla, `/kill` on the dragon lays no egg.

## Code

- `endfight/DonkeyEgg`, one inject in `mixin/EndDragonFightMixin` (`setDragonKilled`), two flags in `spawn/WorldProgressData`.
- Tests: `gametest/DonkeyEggGameTests` (real donkey through `changeDimension`, vanilla's own dragon-killed code, the flags after save and load).

## Not tested

- A real client: walking a donkey through a portal, and seeing the two eggs.
