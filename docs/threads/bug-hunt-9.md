# Bug hunt 9: PR 49 to 53 and the End trial with two players (2026-12-29)

Tags: (ran) measured, (read) read in code, (inferred), (unknown).

## Setup

(ran) Two production clients (the built jar, Forge 47.4.29, Ice and Fire CE 1.2.7 and its libraries), one hosting to LAN,
one joining, Nightmare world, `elemental-trial` and `emperor-rules` on. `tools/client_shots/prod.py --trial` twice, the
second with `--name Guest`. Bosses were killed with `/damage` credited to a player.

## Fixed

1. **Boss bars were lost in the dark End.** With Nightmare Mode, without Night Vision, only the first boss bar was drawn
   and it had no name: three dragons showed as one unnamed bar, and the Ender Dragon's name was missing. The black cover
   over the world wrote depth, and the bar names and later bars were drawn behind it. It now writes colour only
   (`EndDarknessClient`). The Blood Moon tint used the same fill and is fixed the same way. (ran) Screen pictures before
   and after. (inferred) The Blood Moon case would have hidden a Wither's bar name; not looked at.
2. An attack still being announced when the world was closed stayed queued and could go off in the next world opened in
   the same game. (read) Found in code; GameTest `closingTheWorldDropsAttacksStillBeingAnnounced`.

## Two players, all as meant

(ran)
- Both entering at once: three dragons at 750 health (one player: 500).
- A player killed mid-fight: no bars while dead, bars back on return, the dragons stay with their kills.
- Save, quit and reload mid-trial and during the Ender Dragon: the same dragons, one Ender Dragon.
- Both left the End for 90 s during the Ender Dragon and came back: still one.
- XP: a dead player gets no share (the other got all 1000); two alive got 500 each.
- A donkey brought in before the Ender Dragon died: two eggs on the exit portal.
- "Free the End" needs the advancements before it (BTW's rule), which this command-made world did not have, so
  neither player earned it. (read) The event is sent to every player in the End.
- No link errors (`NoSuchMethodError` and the like) in either log.

## Seen, not changed (choices, not breakage)

- Dragon health is set when they appear. A player who joins later fights one-player dragons.
- "All three elemental dragons" has an event (`elemental_trio_slain`) but no advancement listens to it.
- XP goes to the players alive in the End at the moment of the death. If nobody is, that dragon's XP is lost.

## PR 49, 51, 52, 53

(read) Looked through the new recipe types, the JEI changes, the renamed helper and `DragonReturn`; nothing else found.
(ran) `./gradlew build` (with `verifyJarLinks`) and the clash GameTests pass.

## Not tested (unknown)

- A human playing it, arrows and melee against the dragons, lag, a dedicated server, three or more players.
- Create, Tinkers and Mekanism in the same client run. JEI was not opened again.
