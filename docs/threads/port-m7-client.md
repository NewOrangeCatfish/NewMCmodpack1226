# M7 client polish: milk puddle, effects, sounds, particles, dispenser screen

Thread `port-mobs` (reused), branch `claude/m7-client-polish`, PR into `dev`. Evidence tags: (ran) (read) (inferred) (unknown).

## What changed
- **Milk puddle** (ran): BTW's `MilkBlock` is a falling block 1/16 high that dries in two steps of 40 ticks (read). It is the spec blocks `btcf:milk_fluid` and `btcf:chocolate_milk_fluid` built as `mob/MilkPuddleBlock` (hooks in `fluid/BtcfFluids`). A short-lived first version used the ids `milk_puddle`; part 2 of M7 (coordinator decision: follow BTW) removed the flowing milk fluid again, the chocolate milk bucket pours the puddle, nothing drops. A hurt cow, or a cow pushed down by a piston, leaves a puddle at its feet, or turns a placed empty bucket into a placed milk bucket.
- **Effect system** (`fx/BtcfFx`, `fx/client/FxClient`) (ran for the server side and compile, unknown for visuals): BTW's numbered world effects (2222 to 2295) as one network channel `btcf:fx`. 45 effects have client code (particles and sounds translated from 1.6.4 names). Wired in: cow regrow and milking, cow to mooshroom, wolf howl, wolf to dire wolf, squid tentacle fling, gloom bites. Other threads call `BtcfFx.play(level, id, x, y, z, data)`.
- **Sounds** (ran: JUnit checks every event has its files): 92 BTW CE files in the resource namespace `btcf_fx` (gloom bite, soul, chisel, hoe, loom, doors, trapdoor, chest, item frame, painting, enderman). Doors, trapdoors, chests, item frames and paintings use them in place of the vanilla sounds (`fx/FxSounds`).
- **Particles** (ran: registered and loaded in the game test server; unknown: how they look): `btcf:cinders`, `small_flame`, `white_smoke`, `white_cloud` with BTW's motion and lifetime. Sprites are vanilla ones named by resource (flame and generic_0..7), which is inferred. Used by kiln and cooking vessel smoke (`animateTick`), smoldering log explosion and water evaporation effects.
- **Block dispenser screen** (ran: JUnit for slot layout; unknown: looks): BTW CE background and its 4 by 4 slot layout.

## Not done (still open)
- Hopper, millstone: BTW hopper art is 3 by 3 plus a filter slot, ours holds 18 plus a filter, so the vanilla chest background stays. Hamper, loom, anvil, workbench, trading, lock and rename screens do not exist as menus yet (the loom block came from the automation thread, no screen).
- About 25 effect ids have no client code yet (enderman block effects, golem creation, urn effects, possession transformations).
- Candle small flame, millstone grind particles and the unfired brick smoke are not wired (blocks owned by other threads).
- Nothing was run with a real client: all visuals and sounds need a playtest.
