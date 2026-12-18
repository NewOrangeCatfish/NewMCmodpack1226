# Thread: port BTW mechanical power (branch `claude/project-thread-2nrg7e`, base `dev`)

Tags: (ran) measured, (read) read from a file, (inferred) reasoning, (unknown) not checked. Rules and numbers: `docs/power-rules.md`, `data/power.json` (BTW CE 3.1.1, CC BY 4.0). All code is new; nothing copied. Textures are BTW CE art, credited in `CREDITS.md`.

## What is in the mod now

Package `io.github.neworangecatfish.btcf.power`. One line in `BtcfMod` calls `PowerRegistry.register(modBus)`.

| Piece | How it works | Evidence |
| --- | --- | --- |
| `PowerRules` (pure) | Constants and `resolveLine`: levels of a whole axle line in one go. A source offers 4, one less per axle, the 4th axle breaks, two flows meeting head on break the meeting cell. Also wind and water wheel speeds, crank timing (3+4+5+6+7+8+15 = 48). | (ran) 12 JUnit tests |
| `btcf:axle` and `btcf:powered_axle` | `AxleBlock`: axis plus level 0 to 3. A change schedules a 1 tick recompute of the whole line (window 10, writes 6 cells around the change), so the result never depends on update order and cannot leave stale levels. Empty hand right click cycles the axis. Overload break drops 4 hemp fibres and 2 saw dust (looked up by name, skipped until another thread registers them). | (ran) GameTests `chainLengthLimit`, `lineDrainsWhenSourceRemoved` |
| `btcf:gear_box`, `btcf:redstone_clutch` | `GearBoxBlock`: input face is FACING, on after 10 ticks, off after 9. On = fresh level 4 to axles on the other 5 faces. Clutch is forced off by redstone on itself or the block above. Right click with empty hand rotates it when no axle powers it. | (ran) `gearBoxRestartsTheChain`, `clutchCutsAndRestarts` |
| `btcf:hand_crank` | 7 stages, 48 ticks on, needs a solid block below, food above 18 on the BTW scale (food level x 3), 1.0 exhaustion. Powers only touching machines; with more than one touching machine a click breaks it (stick, gear, up to 12 stone at 75 percent). | (ran) `handCrankPowersAdjacentMachine`, `handCrankWithTwoMachinesBreaks` |
| Consumer interface | `MechanicalConsumer` (implement on a Block: `acceptsAxleFrom`, `acceptsHandCrankFrom`, `onOverpower`, `powerTickRate`), `MechPower` (query helpers: `isPowered`, `isPoweredByAxle`, `isPoweredByHandCrank`, `destroyHorizontallyAttachedAxles`), `MechanicalConsumerBlock` (base class with a POWERED property and `onPoweredChanged`). Test machine: `btcf:mechanical_indicator` (a lamp that lights when powered, takes axles on any side). | (ran) `consumerTurnsOnAndOff`, `axleMustPointAtMachine` |
| Mills (entities) | `MillEntity` base: every 20 ticks checks the free area and axle, computes speed, swaps the centre axle (all 7 for the vertical mill) to a source axle while |speed| > 0.01. `WindMillEntity` (13 x 13 disk, -0.12, storm -2.0, none in End, none in Nether), `VerticalWindMillEntity` (9 x 7 x 9, Nether -0.07), `WaterWheelEntity` (5 x 5, 0.25, water 2 below flowing or water 2 to each side). Storm overpower: after 30 full updates (600 ticks) every update calls `onOverpower` on the first non-axle block at each end of the axle line (gear box only when on). Hits add 5 x damage, 160 kills it, creative kills at once, lightning removes it. Items `btcf:windmill`, `btcf:vertical_windmill`, `btcf:water_wheel` are used on an axle. | (ran) `windMillGivesPower`, `stormOverpowerBreaksMachinesAtBothEnds`, `noOverpowerInClearWeather`, `waterWheelTurnsWithWater`, `verticalWindMillPowersItsColumn` |
| `btcf:pulley`, `btcf:anchor`, `btcf:platform`, `btcf:rope` | `PulleyBlock` is a `MechanicalConsumerBlock` (axles from the 4 sides, hand crank, redstone on it or the block above freezes it; power raises, neither power nor redstone lowers while it holds rope). Rope is stored in `PulleyBlockEntity` (up to 4 x 64; right click with the `btcf:rope` item adds it, shift right click with an empty hand takes it all out; the rope item is registered by another thread and found by name). `MovingPlatformEntity` carries the anchor, the platform blocks linked to the platform under it (6-neighbour BFS inside a 5 x 5 x 5 box) and a rail or redstone wire on top of a platform. It moves 1 block per 20 ticks, stops at blocks with collision (cobweb, rope and soft blocks are passable; soft blocks are broken and dropped), raising takes rope blocks back into the pulley, lowering places rope behind it (needs 2 rope in the pulley when the anchor hangs right under it, else 1), pushes entities up, destroys mills in the way. One entity class instead of BTW's three. Renderer draws the carried blocks. | (ran) `pulleyRaisesPlatformWithPower`, `pulleyLowersPlatformAndStopsOnSolid`, `redstoneFreezesPulley` |
| Client | `MillRenderer`: boxes (hub, arms, sails, paddles) with BTW wood and cloth textures, spin with the synced speed. Block models and blockstates use the BTW CE block textures. | (unknown) never rendered, no client run |

Totals (first PR, merged into `dev` as 892312f): JUnit 26 passed, GameTests 21 passed (2 skeleton, 6 worldgen, 13 power). Second PR (pulley, anchor, platform), after merging `dev` at `3d04f0a`: JUnit 72 passed, GameTests 68 passed, 16 of them power (ran) (ran: `./gradlew build`, `tools/run_gametests.sh`). Feature rows flipped to `done`: axle, powered axle, gear box, redstone clutch, hand crank, pulley, anchor, platform, rope block. Rows set to `needs-playtest`: gear, sail, windmill, vertical windmill, water wheel (item use and rendering untested).

## Decisions made here

- **Whole-line recompute instead of per-axle local rules.** BTW's local rule can leave stale levels that need several ticks to drain; the recompute gives the same documented outcome (3, 2, 1, 4th breaks, head-on break) with no order dependence. A fourth axle breaks when it is placed. (inferred equivalent, ran for the cases in the tests)
- **Mill sky and storm checks use heightmap and biome precipitation**, not light. Tests fix them per mill (`forceWeatherForTests`) because the GameTest arena is generated deep underground (heightmap 93 above a test at y -53) (ran).
- **Water wheel sign convention is inferred**: water on the -h side adds, on the +h side subtracts, flow below pushes by sign (threshold 0.33). The extractor only says "adds or subtracts 0.25".
- **Vertical mill placement**: clicked axle is the end of the column, centre 3 away, up unless the player looks down (as in power.json, pitch sign inferred).
- Axles and machines have no tool requirement (no `mineable` tags written, to avoid a clash with other threads on shared tag files).

## Not done

1. **Pulley extras**: no 4-slot GUI (counter plus right click instead), no crush damage (1.0) and no pushing down, platform chunk range check (35) not ported, anchor entity size 0.98 x 1.98 not modelled (one entity box around all carried blocks), lowering when the pulley is removed mid-move places the blocks back where they are, lifted rails keep their state only (no re-shape). The moving platform has never been rendered (no client run).
2. **Real machines** (millstone, hopper, saw, loom, bellows, screw pump, turntable, vessels): the machine threads implement `MechanicalConsumer`. Turntable and bellows/saw rotation should call `MechPower.destroyHorizontallyAttachedAxles`.
3. **Recipes** for axle, gear, gear box, clutch, hand crank, sail, mills (data in `data/recipes`, M2/M3). Items exist but cannot be crafted yet.
4. **Mill dyeing** (blades coloured with dye or dung), mill entity sounds and particles, break effects, lightning attraction.
5. **Vertical mill rule**: dies when a column axle already carries power while the mill is off (not ported).
6. **Wind mill spider web handling**, pushed-by-piston destruction (mills never move; `push` is ignored) and platform crush: not ported.
7. **Hunger scale**: the crank uses food level x 3 against 18. If the M1 thread changes the food scale this constant (`PowerRules.CRANK_MIN_FOOD_BTW_SCALE`) is the one place to change.
8. **Playtest needed**: look at axle and gear box models (rotations are guesses), spinning mills, the crank model, use of mill items, JEI entries.

## Notes for later threads

- Machines: extend `MechanicalConsumerBlock`, implement `acceptsAxleFrom(state, side)` with the table in `data/power.json` `consumers[*].input`, call nothing else. For a machine with a facing, read the facing from your own state in `acceptsAxleFrom`.
- Duplicate registry names: if another thread registers `btcf:axle`, `gear`, `sail`, `windmill`... the later merge must keep this package's registration (they carry the behaviour).
- Shared files touched: `BtcfMod` (one line), `CREDITS.md` register rows, `assets/btcf/lang/en_us.json` (keys merged by hand with the worldgen thread's), feature tsv rows.
