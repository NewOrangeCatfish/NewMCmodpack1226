# Thread report: first look at the mod in a real client

Cloud machine, Xvfb (a virtual screen) with Mesa software rendering. No Minecraft account, no EULA: singleplayer as the offline "Dev" user. Screenshots are in the project files (`client-screenshots/`), not in the repo.

## How to run it
- Pictures: `tools/client_shots/run.sh`, then append commands to `run/client-shots/shots.cmds` (see `ClientShots.java`).
- Pass/fail start check of the built jar: `python3 -I tools/client_shots/boot_check.py`.

## Faults found and fixed
Crashes (PRs 283, 286, 292, already on dev):
- The client crashed at startup (a bad mixin), then a second time (`@ModifyArgs` does not work on Forge). The two newest playtest zips, abb9683b and e3aa8b48, carry the first fault; e3aa8b48 was confirmed failing.
- A skeleton breaking its M.E.A. bow crashed the server.

Looks (second round):
- Plants, grates, slats, ladders and saplings had black backgrounds.
- Candles, the axle and the infused skull were invisible or mostly invisible.
- Grass slabs and loose sparse grass showed a flat or see-through picture.
- Vases, baskets, hamper, infernal enchanter and mining charge were drawn as full cubes.
- Ovens, light block and platform let you see through the world.
- Villagers had no robe.
- The infernal enchanter screen had overlapping text and buttons over the inventory.
- The BTW difficulty button was hidden at normal screen sizes.
- One press of G opened the guide and also sped the world up. Speed-up is now B (nm130 in `docs/features/nightmare.tsv` still says G; that file belongs to another thread).
- A missing axle, skull and Tinkers shovel picture; "Mode::" on the Create World screen.

Tests added: `ModelTextureTest` (every model picture exists, no face cut from empty pixels), `KeyDefaultsTest`, `MixinTargetGuardTest`.

## What was run
- Production-style client (the built, remapped jar in an installed Forge 47.4.29), at dev 63f7c782: title screen, new Nightmare world, minutes in it, alone and with Create 6.0.8, Mekanism, Tinkers, Ice and Fire CE and JEI. No crash.
- Dev client for every picture in the second round.

## Not checked
- The second round's fixes in the production-style client (planned on the frozen commit before the merge to main).
- Anything that needs hands: movement feel, sounds (no audio device), shaders, multiplayer.
- Hungry animal skins, ghast translucency, beacon beam tint, moving windmills over time.
- The status words on the HUD while hurt or hungry (checked separately if listed in a later note).
