# Thread: check looks in the real client

Goal: look at the `needs-playtest` rows in the real client on the cloud machine, fix what differs from BTW, and leave the
owner a shorter checklist.

## Result

- 60 rows that were `needs-playtest` were looked at on screen and are now `done`. Their evidence in
  [`../playtest-evidence.tsv`](../playtest-evidence.tsv) names a scene file (`scene:<name>`, in
  `tools/client_shots/scenes/`). (ran)
- Left in [`../PLAYTEST_CHECKS.md`](../PLAYTEST_CHECKS.md): four "does it feel right" rows, a short sound and movement
  list, the OAT and respawn list for a real PC, and the two player model rows that another thread ports.
- "Looked at" means a screenshot from a software-drawn client at 854x480. It shows that a thing is drawn, where it is and
  roughly how it behaves. It says nothing about sound, feel or frame rate. (read)

## Fixed (found by looking)

1. A moving pulley platform could drop its riders through it. (ran: GameTest and client)
2. A water wheel on a west-east axle turned against the water. (ran: GameTest)
3. The vertical windmill's frame was drawn as white wool instead of wood.
4. The campfire had no spit. It now needs a pointed stick as a spit before food goes on, as in BTW. (ran: GameTest)
5. Placed tools lay flat; items in open baskets and bark boxes floated.
6. The anchor was drawn and collided as a full block; it is BTW's thin plate with a rope knob now.
7. Candles, the mill stone, the saw and the mining charge were missing their flames, sounds, smoke or flash.
8. Nightmare: an eclipse looked like a normal day (now black sky, eclipse sun, dim ground), the Blood Moon had a plain sky,
   and Dark Stormy Night's loud thunder was missing.
9. The real time clock on the HUD stayed at zero. (The client has no statistics; the play time is now sent with the HUD
   message, protocol 7.)
10. Two texts named the wrong default key.

The slime rain texture was a recolour of the Minecraft rain texture. It and the Blood Moon rain are now drawn by
`tools/gen_rain_art.py`. The old file is still in git history.

## Not ported

- Nightmare Mode gives eclipsed mobs other skins. They are recolours of Mojang art, so they are not copied and nothing
  replaces them yet.

## OAT drawing in the real client

OAT code was not changed.

- `oat/tools/hiding_check.py --scene walls`: passed, 350 pictures, none differ. (ran)
- `oat/tools/hiding_check.py --scene machines`: passed, 221 pictures, none differ. (ran)
- `oat/tools/items_check.py`: passed, 4317 items written the same, 4 pictures, none differ. (ran)
- With OAT in the client (scene `61-oat-animations`): water, lava, fire and a nether portal change between two frames,
  before and after flying 4000 blocks away, and the grass beside them does not. (ran) That took the moving-textures and
  hiding lines off the real PC list.
- Speed numbers from these runs come from software drawing and are not used.

## Checks

With `dev` merged in: build, 640 JUnit tests, all 1305 GameTests, the four `--check` tools and `boot_check.py` pass. (ran)
The merge needed packet protocol 8, because both sides had changed the messages under protocol 7.

## Traps for the next client run

- Editing a Forge config while the client runs has no effect here. Edit the client config before the start, the server
  config between `leave` and `open shots`.
- A client has no statistics of its own; anything from `Stats` must be sent by the server.
- The scenes reuse one world, so a `setblock` can answer "Could not set the block" when the block is already there.
