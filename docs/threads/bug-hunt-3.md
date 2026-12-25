# Bug hunt, second pass (night of 2026-12-25)

Scope: what merged into dev that night (PR 268, 270, 273 to 286, BTW parity), plus the open PR 288 and 289. Crashes, duplication, desync and lag first. Mostly read; the tests named below ran.

## Fixed here (tests: BugHunt3GameTests)
- Building, digging or flint and steel near a llama made it spit at the player (a llama counts as a horse in the code). Flint and steel also set off bees. Now both leave them alone. Wild wolves still turn on the builder: BTW 3.1.1 does that too (read).
- A hoe on a dirt path made vanilla farmland. It now makes BTW loose dirt.
- Four test log files were committed to dev by mistake. Removed from the tree.
- New test `everyServerMixinApplies` loads every class a server mixin targets, including ones no other test touches. It does not cover client mixins or the built jar's names.

## Sent to the owning threads
- Nightmare mobs: the Bloodwither "fight is on" flag can stay set after the boss unloads, so every dropped item burns (fix in their third batch).
- Nightmare mobs: PR 288's Blood Moon removal also deletes shulkers and other mobs vanilla never despawns.
- Items and M.E.A.: a zombie burning into a skeleton loses picked-up gear and its name; stack sizes are not applied when Nightmare is switched on mid-run (both going into PR 287).

## Looked at, no fault found
- Runtime recipe swap (join, reload, config change), packet protocol bump, hunger and movement costs, sugar cane, farmland, weeds, death item lifetime, new drops, Random Events, witches, skeleton and spider attacks, achievement hooks, Tinkers tool checks.

## Small, left alone
- A client learns the difficulty mode every 5 seconds, so digging speed can lag that long after a mode change.
- Create drills can mine Nightmare steel ore before the Wither (inferred). That is a gate question for the owner.
- A very large number of separate dropped blasting oil stacks would explode all in one tick (PR 289, inferred).
