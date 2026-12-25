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

Playtest checks (third round):
- Hungry animals never looked hungry and skeleton variants never showed their skins: three nested classes called `Register` (and four called `Cleanup`) in one package shared one generated event handler, so only one of each ran. Renamed; `EventHandlerNameTest` guards the whole mod.
- A mining charge never flashed (the client's fuse stayed frozen between syncs).
- The crafting table's green "+" (recipe hands something else back) never appeared.
- The pulley screen showed five hopper slots for four. It now has BTW's layout with the power gear.
- A pulley given rope more than a second after its screen opened never moved.
- A turning mill stone puffed once per item instead of all the time.
- Water poured in the Nether from a vanilla bucket made black smoke instead of white clouds.
- A moving pulley platform had a gap between its anchor and the rope.
- All four bark boxes looked the same; each now uses its wood's bark (the game's own texture, nothing copied).

Fourth round, built game with all four mods and JEI (the dev client has no Create, so these had never been seen):
- With Create, the BTW hopper, turntable and pulley drew a magenta and black cube: the shaft stub model was made after model baking. Fixed; the stub now also reaches the hopper's neck.
- The mod's JEI pages used vanilla stand-in icons (a jukebox for the turntable) and had no slot boxes, and "uses" on a BTW machine showed no recipes. Fixed.
- Looked right: Create-style hand cranks, kinetic dynamo, BTW hopper screen, Tinkers shovel heads, shovels, casts and dragon bone club.

Tests added: `ModelTextureTest` (every model picture exists, no face cut from empty pixels), `KeyDefaultsTest`, `MixinTargetGuardTest`, `EventHandlerNameTest`, and GameTests for the Nether water clouds and the late rope.

## What was run
- Production-style client (the built, remapped jar in an installed Forge 47.4.29), at dev 63f7c782: title screen, new Nightmare world, minutes in it, alone and with Create 6.0.8, Mekanism, Tinkers, Ice and Fire CE and JEI. No crash.
- Dev client for every picture in the second round.

## Not checked
- The second and third rounds' fixes in the production-style client, apart from the client start check (planned on the frozen commit before the merge to main).
- Anything that needs hands: movement feel, sounds (no audio device), shaders, multiplayer.
- Ghast translucency, beacon beam tint.
- The squid's tentacle (no attack happened while filming).
- Of the 47 visual checks: 35 looked right, 9 were wrong and are fixed, 3 cannot be judged here (sounds, the squid's two tentacle checks).
- The status words on the HUD while hurt or hungry (checked separately if listed in a later note).

## First hour in survival (built client, all four mods and JEI)
- A plain right-click on a cold campfire with the fire plough or bow drill burned the tool as fuel; a loaded brick oven opened its screen instead of lighting. Zip 9adc1278 has this (sneaking first works around it). Fixed: a campfire takes fuel only while burning or smouldering, as in BTW, and a fire starter on a loaded cold oven is used. GameTest `rightClickWithAFireStarterLightsInsteadOfFeeding`.
- A freshly placed campfire looked burned out. It now shows wood until it has been lit.
- The guide book said the beginner tools need one stick; they need two or three.
- Worked: chewing logs, patterns, part builder, the 2 by 2 flint pickaxe and hand axe, lighting with the fire plough (100 uses before it can catch, BTW numbers), food on the campfire.
- Not done: shelter, a full night, hemp, the first Create step.

## Past the first hour (built client, all four mods and JEI)
- A new world could start the player inside powder snow, where they froze to death: the height map looks through it. Fixed, and a first join that is already inside it is moved out. GameTest `noSpawnInsidePowderSnow`. (ran)
- The iron chisel dug stumps and logs as slowly as a bare hand (about 400 ticks a hit instead of 60). Fixed. GameTest `ironChiselDigsStumpsAsATool`. (ran)
- BTW's iron nugget (from smelting ore chunks) was not in `forge:nuggets/iron`, so Create's andesite alloy gave nothing with it. Fixed: it is in the tag, and btcf recipes take either nugget. GameTest `bothIronNuggetsMakeAChisel`. (ran)
- Worked: finished work stump as a 3 by 3 table, Tinkers tool station and pickaxe, hemp (mattock, loose dirt, farmland, growth, harvest), abandoned village and looted desert temple in a Hostile world. (ran)
- Hemp needs a Tinkers mattock, which needs iron. The owner chose to leave it so; the guide book now lists hemp under the Iron age.
- First night (Nightmare on, Hostile): no monsters until the Nightmare grace period ends, then they spawn. Standing in the open the player was not attacked for about a minute, so combat was not tested. (ran)
- Not tested: fighting and sheltering through a night, Create past andesite alloy, anything with sound.

## Create, Nether and villager route (built client, all four mods and JEI)
- Worked by hand: BTW gear, andesite alloy, casing (log stripped with a Tinkers hatchet), shaft, press with an andesite hand crank, saw, turntable (clay to urn), stoked fire and kiln forming, powered hopper with soul sand (ground netherrack to hellfire dust, urn to soul urn). (ran)
- The Create saw cycled through recipes Create writes for every wood: stripped log, then six planks from it, or a door, stair, trapdoor and so on from one plank. Removed for vanilla and btcf woods. GameTest `createSawCutsWoodTheBtwWay` (needs `REAL_MODS`). (ran)
- With Create, the 1.20 woods (acacia to warped) had no saw recipe at all. Added. (ran)
- The turntable keeps turning a finished urn into a crude brick and then a clay ball, as BTW: stop it at the pot you want.
- The kiln ignored each recipe's cook time: every cooking step booked a new, faster tick, so pots fired 4 times too fast. Fixed: an urn now takes about 8.5 minutes over one fire with no ring of kilns, so the bellows must keep pumping. GameTest `kilnKeepsTheRecipesPace`. (ran)
- A zombie villager with a vanilla job (natural spawns) cured into a villager with no trades and a raw name. It now takes the matching BTW job. GameTest `aCuredVanillaProfessionBecomesABtwOne`. (ran)
- Also by hand: a thrown soul urn cured a zombie villager, the librarian traded and reached level 2, and a top-level librarian sold an Eye of Ender. (ran)
- Storm Capacitor and Spark Dragon Blade crafted in the grid, two lightning strikes on the rod gave two charges, and the Ember Charge recipe shows in JEI. (ran)
- Flint and steel lit a portal (1 try in 4 works, as BTW), the countdown message showed, and the player arrived in the Nether. (ran)
- With the saw's log-to-stripped-log recipes gone, stripped logs and stems come from an axe (Tinkers hatchet or an axe). The obtainability rules now say that for crimson, warped and bamboo too. (ran)
- Not tried: bellows pumped by its own drive (the motor was switched by command), the Reaction Chamber actually running, sound. (unknown)
