# Create and Mekanism Java (thread "Build Create and Mekanism Java")

Branch `claude/create-mekanism-java`, from `claude/modpack-tech-tree` (draft PR 199). Brief: `docs/handoff/techtree-java.md`, part 2. Tags: (ran) measured, (read) read from a file, (inferred) reasoning, (unknown) not checked.

## What was built

All Create code is in `io.github.neworangecatfish.btcf.create` (`kinetic` and `client`). btcf alone never loads it. (ran) JUnit `onlyTheCreatePackageImportsCreate` and `outsideCodeReachesCreateOnlyThroughTheTwoEntryClasses` fail if code outside `create/` names a Create class; GameTest `createSideIsInvisibleWithoutCreate` checks the plain BTW classes, no Create blocks, no Create pack.

| Piece | Where | Behaviour |
| --- | --- | --- |
| Stone Hand Crank `btcf:stone_hand_crank` | `BtcfCrankBlock` (a Create `HandCrankBlock`), `BtcfCrankBlockEntity` | 16 RPM, capacity 4 per RPM (64 SU), food exhaustion 0.5 (BTW wiki). Recipe is the BTW hand crank recipe (2 sticks, gear, 2 stone bricks). |
| Andesite Hand Crank `btcf:andesite_hand_crank` | same classes | 32 RPM, capacity 8 per RPM (256 SU), Create's hunger cost. Recipe is Create's (3 planks, andesite alloy). |
| Kinetic Dynamo `btcf:kinetic_dynamo` | `KineticDynamoBlock`, `KineticDynamoBlockEntity` | Encased-shaft style block, impact 4 per RPM. Forge Energy out = SU x efficiency x 0.4. Default 20 percent, config `btcf-create.toml` `dynamo-efficiency-percent` 5 to 50. 64 RPM = 256 SU = 20.5 FE a tick = one basic Mekanism machine (0.4 is Mekanism's J to FE). Buffer 4000 FE, pushes to all 6 neighbours, output only. Recipe: brass casing, shaft, electron tube and a second `btcf:energy_core_blueprint` (needs Mekanism too, the blueprint recipe is Mekanism gated). |
| BTW hopper, turntable, pulley on Create | `KineticHopperBlock`, `KineticTurntableBlock`, `KineticPulleyBlock`, hosts `HopperHost`, `TurntableHost`, `PulleyHost` | Same ids and recipes. Registries (`MachineRegistry`, `PowerRegistry`) build the Create variant when Create is loaded. Turntable takes a shaft from below. Hopper and pulley take a shaft through either horizontal pair (new `axis` state, set when placed). On at 4 RPM or more, off when stopped or overstressed. Impact per RPM: turntable 1, hopper 2, pulley 4. BTW axles and BTW hand cranks no longer drive these three. |
| BTW saw out | `btcf_techtree_create` pack | Recipe `btcf:crafting/shaped/0173_saw` off, saw hidden from the creative tab. Advancement `btcf:iron_age/craft_saw` now watches `create:mechanical_saw` (children keep their `requires`). The block and item stay registered (placed saws, the stoked crucible melting a saw). |
| BTW hand crank recipe off | same pack | The stone hand crank has that recipe now. `btcf:hand_crank` stays registered for old worlds and still powers BTW bellows and vessels. Advancement `craft_hand_crank` accepts either crank. Create's own hand crank recipe is off (the andesite crank replaces it). |

## How the hosted machines work (read before touching them)

The BTW machines keep their tested block entities (`TurntableBlockEntity`, `MechanicalHopperBlockEntity`, `PulleyBlockEntity`). Create needs a block entity that extends its `KineticBlockEntity`, so `KineticHostBlockEntity` extends that and carries the BTW entity as `inner`: it forwards level, block state, the server tick, save and load (the inner tag is merged into the host tag, so a world moves between "with Create" and "without Create" with its contents) and capabilities. The inner entity is never added to the level. Code that looked for the BTW entity at a position now goes through `BlockEntityHost.unwrap` (hopper block, pulley block, moving platform, hopper chaining). Power: `power.ExternalPowered` is a new interface, `power.MechPower.isPowered` asks it first, so the existing POWERED state, scheduled ticks and `PoweredEntityBlock` need no change. The host asks the block to re-read power in `onSpeedChanged`. The BE type registry ids (`btcf:turntable`, `btcf:hopper`, `btcf:pulley`) are the same with and without Create, only the factory differs.

## Build

`build.gradle`: Create 6.0.6-205 from modmaven.dev, `compileOnly` through the renamer (the jar is SRG named), plus the libraries inside its jar (Flywheel, Ponder, Registrate) unpacked by the `extractCreateLibs` task. The pack uses Create 6.0.8 (Modrinth), modmaven's newest 1.20.1 build is 6.0.6, so the code was compiled against 6.0.6 and the Kinetic API is unchanged between patch releases (unknown, not diffed). `mods.toml` has an optional dependency `create [6.0,7)`, ordered after Create. Create's licence is custom, so it is never bundled.

## Evidence

- (ran) `./gradlew build` green with 384 JUnit tests (23 new in `CreateNumbersTest`, `CreatePackTest`), `verifyMixinJar` ok, `tools/run_gametests.sh` "All 749 required tests passed" (no Create on the runtime classpath).
- (ran) The Create classes compile against the real Create 6.0.6 classes (every override and the Flywheel visual calls resolve).
- (unknown) **Nothing ran with Create loaded.** Create's mixins fail in our dev runtime (ran earlier), so class loading, registration with Create present, the host save format, shaft connections, rendering, stress numbers and the recipes are untested. Everything here is `needs-playtest`.

## Owner playtest list (Forge 1.20.1, btcf jar plus Create 6.0.8, optionally Mekanism)

1. The game starts and btcf shows no errors in `latest.log` (class loading of the Kinetic classes, the three registry swaps).
2. Craft and place a stone hand crank (BTW recipe) next to a shaft. Click it: network turns at 16 RPM. Hunger drops by 0.5 per click. Look at the handle and shaft rendering.
3. Andesite hand crank: 32 RPM, Create's hunger.
4. Turntable on top of a shaft end (shaft pointing up into it): spins at 4 RPM or more, turns a block above, switch still cycles on a right click, clay turntable recipe still works. Hopper: place with a shaft on a side, filter slot menu opens, items fall out while turning, vanilla hopper above and below still hands items on. Pulley: rope slots open, platform rises when turning and sinks when stopped.
5. Overstress: put a pulley (impact 4) on a stone crank (capacity 4) with a hopper: the network overstresses and the machines stop.
6. Dynamo: goggles show FE rate and buffer, a Mekanism machine next to it runs at 64 RPM. Change the config efficiency and check the rate.
7. Craft the saw advancement with `create:mechanical_saw`; the BTW saw recipe is gone and the saw is missing from the creative tab; the saw advancement children (chest, hopper, turntable) still unlock.
8. Remove Create and load the same world: hoppers, turntables and pulleys come back as plain BTW machines with their contents.

## Round 2 (owner answers 2026-12-20: replace BTW axles, hemp rope in gearboxes, drawn shafts)

- **BTW axle network off with Create:** recipes `0137_axle`, `0138_gear_box`, `0139_redstone_clutch`, `0197_water_wheel`, `0199_windmill`, `0218_vertical_windmill` are switched off by the Create pack, and axle, gear box, clutch, hand crank, windmills and water wheel are hidden from the creative tabs (`PowerRegistry`). The blocks stay registered so old worlds load. Sail recipes stay (sails are boat parts). Advancements `craft_windmill` (Create windmill bearing) and `craft_water_wheel` (Create water wheel) watch the Create items, parents untouched. The farmer buys the Create water wheel.
- **Hemp rope in Create gearboxes:** Create's `gearbox` (`" C ","CBC","RCR"`) and `vertical_gearbox` (`"C C","RBR","C C"`) now need two `btcf:rope` (R); B is the andesite casing, C a cogwheel. Create's own 1 to 1 conversion recipes (gearbox to vertical gearbox and back) are untouched, so the swap works.
- **Create shafts power the other BTW machines** (bellows, vessel, loom, screw pump, arcane vessel, legacy mill stone and saw): `power.MechPower.shaftSource` is a hook (null without Create), `create.kinetic.CreateShafts` installs it. A running Create shaft that points at the machine (any `IRotate` with `hasShaftTowards`, speed 4 RPM or more, not overstressed) powers it. Create does not tell neighbours about speed changes, so such machines go on a watch list and are nudged every 10 ticks when the answer changes. These machines add no stress to the network.
- **Drawn shafts:** hosted hopper, turntable and pulley draw a 4 pixel spinning Create shaft stub out of every shaft side (`HostShaftRenderer`, `HostShaftVisual`, model `btcf:block/shaft_stub` using Create's own shaft textures by name, nothing copied). Their BTW models are solid, so a shaft inside would never show; the stub sticks out of the face (it overlaps a neighbouring Create shaft, same texture).
- (ran) `./gradlew build` green, 418 JUnit tests (4 new in `CreatePackTest`). New GameTest `extraShaftSourcePowersAConsumer` (fake shaft source turns an indicator on and off).
- (unknown) With Create loaded: the Create recipe override of `create:gearbox`, the stub rendering, and the shaft source against a real Create shaft. Playtest: craft a gearbox (rope needed), put a stone crank next to a bellows or loom and click, look at the three machines for the stubs, check the old BTW axle items are gone from the creative tab.

## Not done, and choices to confirm

- No wrench rotation support for the hopper and pulley axis, no Create goggle stats for them beyond Create's default.
- Hand crank sound is off for our cranks. Mineable tags for the new blocks are not added (they break by hand).
- The BTW machines on a Create shaft now use stress (owner, 2026-12-25; replaces "they run for free"). See "BTW machine stress" below.
- The butcher bought a BTW saw for 2 emeralds (he buys, he does not sell). With Create he buys `create:mechanical_saw` instead (pack file `btcf_trades/butcher.json`). Placed BTW saws still work.
- Mekanism: no Java needed beyond the dynamo (FE is Mekanism's native input). The blueprint gate, infuser recipe and advancements are the tech tree pack from before.

## BTW machine stress (owner decision, 2026-12-25)

Impact per RPM, so stress = impact x speed. A stone hand crank gives 64 at 16 RPM, an andesite one 256 at 32 RPM, a Create water wheel about 256. The plain machines' numbers are first picks.

| Machine | Impact |
| --- | --- |
| Turntable (hosted) | 1 |
| Hopper (hosted) | 2 |
| Pulley (hosted) | 4 |
| Bellows | 2 |
| Mill stone | 4 |
| Saw (only old placed ones) | 4 |
| Screw pump | 4 |
| Loom | 2 |
| Arcane vessel | 2 |
| Cauldron or crucible next to a shaft end (it tips) | 1 |

- How: `create/kinetic/ShaftLoad` adds the machines around a Create block to that block's impact; `create/mixin` puts it into Create's `calculateStressApplied` (`btcf.create.mixins.json`, applies only with Create). `CreateShafts` tells the network within 10 ticks when a machine is placed or broken.
- A machine is charged on one shaft only, and it counts whether or not it is working, like Create's own machines.
- Gear box and clutch listen to BTW axles only, so they add nothing.
- (ran) GameTest `btwMachinesUseCreateStress`: stone crank carries a mill stone (64), a bellows on top overloads it (96) and stops it, removing the bellows starts it again.
- (unknown) Not played. Belt pulley as the driver is covered by code but only tested for loading; the goggle numbers on screen are unseen; a save and reload of an overloaded network is untested.

