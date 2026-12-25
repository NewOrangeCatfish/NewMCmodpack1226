# Bug hunt, second pass (night of 2026-12-25)

Scope: what merged into dev that night (PR 268, 270, 273 to 286, BTW parity), plus the open PR 288 and 289. Crashes, duplication, desync and lag first. Mostly read; the tests named below ran.

## Fixed here (tests: BugHunt3GameTests)
- Building, digging or flint and steel near a llama made it spit at the player (a llama counts as a horse in the code). Flint and steel also set off bees. Now both leave them alone. Wild wolves still turn on the builder: BTW 3.1.1 does that too (read).
- A hoe on a dirt path made vanilla farmland. It now makes BTW loose dirt.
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

## Last check: PR 287, 288, 289, 293
Fixed, each with a test in `BugHunt3GameTests`:
- Server crash (ran: the test run died without the fix): an eclipsed enderman holding TNT set it off again from inside its own blast, without end. The block is now cleared before the blast.
- An eclipsed zombified piglin that took the held item could despawn with it. It is now persistent.
- A player killed by a blast set off inside the hit died twice: two death messages, deaths counted twice (ran: the stat read 2). `death/OneDeathPerLife` cancels the second death in the same tick.

Noted: a listener that throws inside a Forge event shows up in the dev GameTest server only as a log4j `LinkageError`; the real exception is lost.

## Check of PR 295 and 296
Fixed, with a test in `BugHunt3GameTests`:
- Sleeping in the Nether (PR 295) never worked for a player: `bed/BedRules` still cancelled the click there (ran: the test failed before the fix). It now lets the click through in the Nether while Nightmare is on.

Read with no fault found: Blood Chest and Steel Locker (contents empty out on break, no copy path; the screen uses only the game's own container packets), Hellforge, the BTW hopper into the Hellforge, rifle, rocket launcher, locators, iron rod, ladders, skybase score. PR 296 is client drawing only; not checked in a client.

Small, not changed: with Infinity the Eclipse Bow shoots Magic Arrows for free (the game keeps special arrows; what the Nightmare source does is unchecked). Rifle and rocket launcher have no cooldown.

## Last pass before main: PR 298, 301, 304, 303, 305
No item loss, crash or progress block found in 298, 301, 304 or 305 (read). Sent to its thread: in PR 303, Cancer Mode switches off the Blood Wither's AI whenever no player is within 6 blocks, which freezes the fight in its intro. Fixed here: `techtree_hints.json` was stale (PR 308).

For after the playtest (inferred, unchecked in game):
- Cancer Mode (PR 303): a Wither with no player within 6 blocks hangs still and can be shot safely. Compare with the Nightmare source.
- A Steel Locker full of written books or filled shulker boxes may be too big to open (network packet limit).

## Pass over PR 314 to 325
Sent to the Underworld thread and fixed by it (PR 326): a rift could gain a twin on every round trip to an unloaded end; a ritual could finish before its mobs loaded. PR 323 and 324: no crash or item loss found (read).

Fixed, with tests in `BugHunt4GameTests` (they failed before the fix, ran with `REAL_MODS=tinkers`):
- Endless metal with Tinkers. BTW crafts a bucket, compass, clock, rails, chain armour, anvil, horse armour and flint and steel from far less metal than Tinkers melts them back into (anvil: 7 ingots in, 31 out; compass: 4 nuggets in, 4 ingots out). Each now melts for what the BTW crucible gives back (flint and steel: its one nugget), in `data/tconstruct/`. Found and looted ones melt for the same, so they give less than before. Chain armour no longer gives steel as a by-product, and detector and powered rails follow the crucible's iron.

For the owner (from the BTW numbers, not changed): the crucible gives a gold nugget for three detector rails, though the recipe takes no gold.

## Pass over the finished Underworld, PR 328 to 339 (2026-12-25)

(ran) 1269 GameTests pass with and without Create, Mekanism, Tinkers and Ice and Fire. This is the first run of the Underworld with the four mods.

Fixed here:
- (read) A second rift from the same altar rebuilds its landing on the same spot and cleared whatever stood there, chests and shulker boxes included. The landing now leaves blocks that hold something (`BugHunt5GameTests`).
- `fastVillagersRestockFourTimesADay` failed once in dev CI. (ran) The villager ticks a steady 3 times per step, and logging clock jumps over a full run showed none. (inferred) Something moved the shared world clock during the test's 12 ticks; which writer was not identified. The test now hands the villager the times itself (`BtcfVillager.restockAt`) and no longer moves the clock.

Left as they are, small (read):
- A Flower Zombie killed while calling its babies leaves them to fall through the ground. A burrowing flower mob saved underground is stuck or suffocates on reload.
- The Awakened Wither's second phase drains maximum health from every player in the Underworld, however far. (unknown) whether the source does the same.
- The Awakened Wither breaks blocks without drops; chests still spill their contents, shulker boxes are lost.
- `tools/modpack/install.ps1` with Mekanism Generators is not run on Windows.
