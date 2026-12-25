# Bug hunt 2: code merged since playtest zip abb9683b / e3aa8b48 (2026-12-25)

Item 5 of the owner's finish-everything order. Covered: Gloom Lamp, zombie variants and Inferno, water wheel and dynamo caps, locked-recipe tooltips, guide book and slot, Master of Time, Hell events, hardmode countdown, and a read of the Nightmare recipe swap (PR 268). Mostly by reading the code; nothing ran in a real client.

## Fixed
- **Packet protocol never bumped.** The `main` channel stayed at version "1" while the HUD packet grew two fields and two Master of Time packets were added. A client on an older zip would pass the handshake and then fail while decoding. Now "2". `NetworkWireFormatTest` pins packet sizes and the version together: change a packet, bump the version. (ran) JUnit.
- **Water wheel cap queue leak.** `WaterWheelLimit` kept a static list holding the level and player; it was never emptied on level unload or server stop. Now `create/DelayedChecks`, emptied on both. (ran) JUnit `DelayedChecksTest`. (unknown) the Create wiring never ran here (no Create in the dev run).
- **Client state after leaving a world.** Hell sky, Cancer Mode rainbow, Nightmare HUD and hardmode countdown stayed for a few seconds in the next world. `client/ClientStateReset` clears them on logout. (ran) JUnit for the HUD part; the Cancer flag and the logout event are (read) only.
- **Hell ghast inside rock.** A Hell ghast is born 60 blocks above the spawn spot with no room check, so it often suffocated. The swap is now refused when the spot collides and the original mob stays. (ran) GameTest `hellGhastIsNotBornInsideRock`.

Also added two guard GameTests for the Gloom Lamp (save and load, no ghost ward after unload). They pass; no lamp bug was found.

## Found, not fixed
- (read) A zombie that turns into a drowned or melted skeleton passes its gear on with an 8.5 percent drop chance, also gear that had drop chance 0 on the variant (diamond armour, crystalhead wool). Small loot leak. Belongs to the Nightmare mobs thread.
- (ran) `tools/gen_nightmare_advancements.py --check` reports `en_us.json` stale (noted on dev before this thread).

## Build trap (cloud workspace, 2026-12-25)
Maven Central answered 404 for netty 4.1.82 and JUnit 5.10.3 jars. A local `~/.gradle/init.d` script that adds `libraries.minecraft.net` (io.netty) and `maven-central.storage-download.googleapis.com` ahead of Central fixes it. Not committed.
