# Can the End trial's dragons be reached? (2026-12-28)

Tags: (ran) measured, (read) read in code, (inferred), (unknown).

## Answer

No, not always, before this change: the fight could get stuck. Fixed.

## What happened (ran: production client, Ice and Fire CE 1.2.7, player on the arrival platform)

- A dragon that appears over the void without flying falls below the island. Ice and Fire lets it take off again only
  from the ground, from water, or from under the world's floor, so it came to life under the island and pressed against
  the underside: more than 80 seconds at height 6 under 47 blocks, flying, targeting the player. It did not come back.
- A second way down (read in the Ice and Fire jar, then ran): a dragon that stops flying with its flight time still
  counted "wants to land" and pushes itself down until it touches ground. Over the void there is none. In a GameTest
  without the fix one reached height -1403.

## Fix (`endfight/DragonReturn`)

- A dragon falling with nothing under it, below height 40, is sent flying again (looked at every 5 ticks).
- A dragon that no player can see and that is under the island (or below height 30) for 6 seconds is brought back to the
  ring round the players. Below height -16 it is brought back at once, before void damage (-64).
- Dragons that appear over the void appear flying.
- Health, damage and attacks are unchanged. A dragon a player can see is never moved by this. The three Ice and Fire
  names used (`setFlying`, `setHovering`, `flyTicks`) are read by reflection.
- Numbers 40, 30, -16, 6 seconds: our own (inferred), not from any source.

## Checked

- (ran) GameTests with the real Ice and Fire: a real dragon put under the island comes back; one that "wants to land"
  over the void never leaves the world. Both fail with the fix switched off. Stand-in tests cover the two rules in CI.
- (ran) Production client with the built jar: trial started by walking into an End portal, over 100 seconds on the
  arrival platform with no dragon under height 20; then from the island all three dragons and the Ender Dragon were
  killed by real arrows while they moved and attacked; saved, quit to the title and reloaded with one dragon left
  (kills kept, the dragon still tracked). No errors from btcf.
- How the fight was played (`tools/client_shots/java/btcfshots/TrialShots.java`, never shipped): the player had
  Resistance V and Fire Resistance, and a script shot one arrow a second (about 36 damage) at each boss in clear sight.
  So it shows the fight can be finished, not how hard it is.
- The start crash of PR 52 (a renamed method) is caught by `verifyJarLinks`, part of `./gradlew build`, which CI runs.
  No new test was needed.

## Not tested (unknown)

- A human playing it, multiplayer, Create, Tinkers and Mekanism in the same client run.
- A world already saved with a dragon stuck under the island: the second rule should bring it back (inferred).
