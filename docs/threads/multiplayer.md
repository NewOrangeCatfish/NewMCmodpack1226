# Multiplayer with two real clients (2026-12-27)

First run of the pack with two real game clients in one world: a host that opens its world to LAN and a guest that joins it.
Dev clients under a virtual display, offline users "Dev" and "Guest". No EULA, no Minecraft account.

## Result

One bug found and fixed. Everything else listed under "Passed" reached the other player.

**Fixed: the campfire kept showing food that had been taken off.** (ran) The server had no item; both clients still drew it.
Its update tag was empty when nothing was on it, and the game drops an empty update packet. It also did this in
singleplayer. Test: `campfireTellsClientsThatTheFoodIsGone`; checked again on both clients.

## Passed (ran)

First run btcf alone. Second run with OAT, Create, Mekanism, Tinkers and Ice and Fire on both sides.

| What | Seen |
|---|---|
| Join, leave, rejoin | Guest can leave and come back, also while dead: death screen with "Respawn Randomly" |
| Told to a late joiner | Starving sheep skin, milk udder |
| Status words, hunger, health | Guest's own words and effects show; kept after the Nether |
| Fat torso | The other player sees it, also after a rejoin and after dimension travel |
| Death | Both killed in the same tick: both respawn, at different places. A bed respawn works |
| Sleep | The other sees the sleeping pose; night skips only when both sleep |
| Blood Moon | Date block and sky on the guest; limit 130 |
| Mob limit, players together | 100 (131 counted on a Blood Moon, limit 130) |
| Mob limit, 3000 blocks apart | About 200 (260 on a Blood Moon): each player's circle has the full limit |
| World speed | `/tick rate` and `/tick freeze` reach the guest; joining a frozen world works |
| Screens | Millstone and Mekanism machine open on both; an item moved by one shows on the other |
| Blocks and sounds | Campfire food, Create shaft speed and BTW hopper data on the guest; sounds sent to the guest |
| OAT | A player behind a wall shows again when the wall goes. A guest without OAT can join a host with OAT |

## Not tested

- A dedicated server (needs the EULA), real networks and lag, more than two players, a host without OAT and a guest with it.
- Sound output and particles (no sound device; particles not looked at).
- The fear meter, the hunger bar twitch and the squid view lock that reached `dev` during this run.
- Skeleton variant skins for a late joiner (a summoned skeleton rolls its own variant, so the check showed nothing).
- A real PC.

## Seen, not changed

- A Nightmare death blows a crater where the player died (designed). Respawn and rejoin handle it.
- With no Tinkers installed the log has "Failed to load model" for the btcf shovel models (harmless log lines).

## How to run it again

```
./gradlew build && ./gradlew -p oat build && tools/run_gametests.sh      # once, writes the mapping file
WITH_OAT=1 REAL_MODS=all tools/client_shots/multiplayer.sh               # host, then guest
echo 'world mp flat 1' >> run/client-shots/shots.cmds                    # then: ingame, lan 25599
echo 'join 25599' >> run/client-guest/shots.cmds
```

Commands are listed in `ClientShots.java` and `MultiplayerShots.java`. `GUEST_WITHOUT=oat` starts the guest without OAT.
