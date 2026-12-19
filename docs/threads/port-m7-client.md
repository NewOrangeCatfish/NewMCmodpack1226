# M7 client polish: milk puddle, effects, sounds, particles, dispenser screen

Thread `port-mobs` (reused), branch `claude/m7-client-polish`, PR into `dev`. Evidence tags: (ran) (read) (inferred) (unknown).

## What changed
- **Milk puddle** (ran): BTW's `MilkBlock` is a falling block 1/16 high that dries in two steps of 40 ticks (read). It is the spec blocks `btcf:milk_fluid` and `btcf:chocolate_milk_fluid` built as `mob/MilkPuddleBlock` (hooks in `fluid/BtcfFluids`). A short-lived first version used the ids `milk_puddle`; part 2 of M7 (coordinator decision: follow BTW) removed the flowing milk fluid again, the chocolate milk bucket pours the puddle, nothing drops. A hurt cow, or a cow pushed down by a piston, leaves a puddle at its feet, or turns a placed empty bucket into a placed milk bucket.
- **Effect system** (`fx/BtcfFx`, `fx/client/FxClient`) (ran for the server side and compile, unknown for visuals): BTW's numbered world effects (2222 to 2295) as one network channel `btcf:fx`. 45 effects have client code (particles and sounds translated from 1.6.4 names). Wired in: cow regrow and milking, cow to mooshroom, wolf howl, wolf to dire wolf, squid tentacle fling, gloom bites. Other threads call `BtcfFx.play(level, id, x, y, z, data)`.
- **Sounds** (ran: JUnit checks every event has its files): 92 BTW CE files in the resource namespace `btcf_fx` (gloom bite, soul, chisel, hoe, loom, doors, trapdoor, chest, item frame, painting, enderman). Doors, trapdoors, chests, item frames and paintings use them in place of the vanilla sounds (`fx/FxSounds`).
- **Particles** (ran: registered and loaded in the game test server; unknown: how they look): `btcf:cinders`, `small_flame`, `white_smoke`, `white_cloud` with BTW's motion and lifetime. Sprites are vanilla ones named by resource (flame and generic_0..7), which is inferred. Used by kiln and cooking vessel smoke (`animateTick`), smoldering log explosion and water evaporation effects.
- **Block dispenser screen** (ran: JUnit for slot layout; unknown: looks): BTW CE background and its 4 by 4 slot layout.

## Part 2 (coordinator: follow BTW, continue M7)
- **Milk:** see above, the flowing fluid is gone; the chocolate milk bucket pours the puddle (ran).
- **Effects:** all 74 BTW effect ids now have client code (3 new ones are ours: `MILLSTONE_GRIND` 2296). A JUnit reads both source files and fails on an id without client code (ran). Visuals unknown.
- **Candle flames:** `extras/CandleBlock` puts three small flame particles over every candle block (`animateTick`); the flame height is a guess where the model is a full block (unknown).
- **Millstone:** a grind start sends effect 2296 (sound and smoke, white smoke for grinding, large smoke for netherrack, which is inferred).
- **Screens, BTW art** (menus ran in GameTests, looks unknown): hopper (3 by 3 and filter slot, BTW shows only slots 0 to 8 and 18), millstone (derived picture), block dispenser (part 1), hamper (3 by 3 `HamperMenu`, replaces the chest menu), anvil (right click on an anvil opens the 3 by 3 crafting grid with BTW's anvil picture instead of the repair screen; sneak places blocks as before), rename (name tag used on nothing opens `RenameMenu`: item in slot 0, tag in slot 1, no XP, result uses up both; the name goes to the server over the channel `btcf:gui`).
- **Anvil recipes:** the grid uses the normal crafting recipes. BTW has no separate anvil recipe type in our data (read), so steel anvil recipes are whatever the recipes thread generated (unknown).

## Not done (still open)
- Workbench secondary output indicator, trading screen, lock difficulty screen (vanilla's lock button covers the vanilla difficulty, BTW's own mode lock is not ported), loom and cooking screens of other threads.
- The unfired brick smoke is not wired (block owned by another thread). Nothing calls the new effect ids yet (golem creation, possession, urn, melon) because those features are owned by other threads: they call `BtcfFx.play`.
- Nothing was run with a real client: all visuals and sounds need a playtest.
