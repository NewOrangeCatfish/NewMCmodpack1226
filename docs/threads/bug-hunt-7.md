# Bug hunt 7: PR 37 to 40 (2026-12-28)

Looked first at where the four merges overlap: the campfire, the packet protocol and the eclipse looks.

## Fixed

1. **A respawned player could keep a squid on the screen's head for good.** (read, test) PR 37 remembered the riders
   told to each player by the player object. A respawned body has the old body's entity id, and entities with the same
   id are equal, so the two were mixed up: once the old body was cleaned from memory, a squid leaving the new one was
   never told. It is kept by account now and cleared on respawn and logout. Test
   `aRespawnedPlayerStartsWithNoPassengersToForget` (fails on the old code).
2. **Black eclipse sky and eclipsed mobs carried into the next world** for up to 5 seconds. (read, test) The client
   reset now clears it. Test `ClientStateResetTest`.
3. **A squid's tentacle kept its plain colour in an eclipse** while the body changed. (read) It takes the same skin now.
   Not looked at on screen: the tentacle attack is random.
4. **Food taken off a campfire could stay drawn** if the world was loaded while time was frozen. (read) Older than
   tonight. Every change by hand is sent now. No test.

## Two real players (ran)

Host with OAT, guest without it, Nightmare on, one LAN world.

| What | Seen |
|---|---|
| Fear: hurt guest, Wither on guest | Only the guest's fear rises; 0 again after healing and after a respawn |
| Squid on the guest | Guest's view stays first person, also after F5; free again when the squid leaves |
| Squid again after a respawn | Same |
| Campfire: stick on, beef on, beef off, stick off | Both players see each step |
| Eclipse and its end | Both players get both |
| Packet protocol | 8, both sides joined |

## Seen, not changed

- A squid on a player's head walks them along: each bite knocks back, and under Nightmare the bites come fast (about
  2 blocks a second, measured). With knockback resistance 1 it stops. BTW 3.1.1 also bites with a damage source that
  knocks back (read), so it was left.

## Tests (ran)

- `./gradlew build`, the four `--check` tools, `boot_check.py` with both jars.
- `tools/run_gametests.sh`: 1306 passed. `WITH_OAT=1 REAL_MODS=all`: 1306 passed.
- OAT itself was not changed.

## Not tested

A dedicated server, real network lag, three or more players, a real PC. Not tried with two players: the Wither's skull
fear, the portal fear, the rift blink, the hunger bar twitch, a moving platform.
