# Thread: port BTW powered machines

Branch `claude/project-thread-jpacrm`, from `dev`, PR into `dev`. Evidence tags: (ran) measured, (read) read from a file, (inferred) reasoning, (unknown) not checked.

## Result

Nine mechanically powered machine blocks exist as native 1.20.1 Forge code, plus piston packing. After merging `dev` as of 2026-12-19 00:40 UTC (power, recipes, heat, mobs, blocks and art): `./gradlew build` 187 JUnit tests passed, 0 failed; `tools/run_gametests.sh` "All 219 required tests passed" (55 of them are new, in `MachineGameTests`; 4 new JUnit tests in `MachineResourcesTest`). (ran)

All code is under `io.github.neworangecatfish.btcf.machine`. Numbers come from `data/machines.json` and `data/blocks.json`; behaviour was read from the BTW CE 3.1.1 source (decompiled into `work/`, not committed) (read).

| Machine | Code | What is done | Status |
| --- | --- | --- | --- |
| Mill stone | `block/MillstoneBlock`, `entity/MillstoneBlockEntity` | 1 slot (limit 1), 200 ticks to grind, output thrown from a random side with a 10 tick pickup delay, states empty, grinding, jammed (no recipe), netherrack (nausea every 40 ticks for 120 ticks within 10 blocks, never creative or spectator), menu and screen. Recipes: `btcf:mill_stone` | `needs-playtest` |
| Saw | `block/SawBlock` | 6 facings, powered from every side but the blade side, saws the block in front every 20 to 23 ticks by `btcf:saw` recipes, blade deals 4 damage (damage type `btcf:saw`); facing a chopping block it deals 12 with the `btcf:chopping_block` damage type and turns the clean block dirty, breaks into its parts on overpower | `needs-playtest` |
| Turntable | `block/TurntableBlock`, `entity/TurntableBlockEntity` | 4 speeds (10, 20, 40, 80 ticks per turn, cycled by an empty hand), rotates the 2 blocks above, redstone reverses, `btcf:turntable` recipes need N turns | `needs-playtest` |
| Hopper | `block/MechanicalHopperBlock`, `entity/MechanicalHopperBlockEntity` | 19 slots (0 to 8 input, slot 18 is the filter, limit 1), ejects up to 8 items per 3 ticks, filter recipes `btcf:hopper_filtering` (hopper output stays, filtered output falls), soul sand filter: items become their soul form and add a soul, 8 souls break the hopper, swallows xp (cap 100), comparator reads slots 0 to 7 | `needs-playtest` |
| Block dispenser | `block/BlockDispenserBlock`, `entity/BlockDispenserBlockEntity` | 16 slots, places one block on a rising redstone edge, collects item entities or a collectable block on the falling edge | `needs-playtest` |
| Detector block and detector logic | `block/DetectorBlock`, `block/DetectorLogicBlock` | detector senses a block change in front and drives the logic blocks around it; the logic block is lit while the sensor is on | `done` |
| Lens | `block/LensBlock` | beam up to 128 blocks, a lens that faces a detector acts as a light sensor (light >= 8) | `needs-playtest` |
| Buddy block | `block/BuddyBlock` | 5 tick redstone pulse out of its front face when the block it watches changes | `done` |
| Light block | `block/LightBlock` | follows redstone with a 2 tick delay (one block with a `lit` property replaces BTW's off and on blocks) | `done` |
| Piston packing | `PistonPacking` | on `PistonEvent.Post` (extend): the cell beyond the head is the pocket, it must be air and its other five neighbours must have a sturdy face; loose items in it are matched against `btcf:piston_packing` and become the output block, secondary outputs drop | `needs-playtest` |

`done` rows in `docs/features/blocks.tsv`: Detector Block, Detector Logic, Glowing Detector Logic, Buddy Block, Light Block (a headless GameTest passed). `needs-playtest`: Millstone, Saw, Turntable, Hopper, Block Dispenser, Lens (logic tested, GUI, models and look not seen in a client).

## Seams to the other threads

1. **Power (wired).** Machines implement `power.MechanicalConsumer` (`acceptsAxleFrom`, `onOverpower`) and use the shared `POWERED` property. The saw extends `MechanicalConsumerBlock`; the three block entity machines extend `machine/block/PoweredEntityBlock`, a `BaseEntityBlock` twin of it (the power base class extends plain `Block`). Power is read through `heat.MechPower.isPowered`, which asks the real network and lets tests pin an answer. One test uses a real source axle (`machineRunsOnAxlePower`). Accepted faces: mill stone up and down, turntable down, hopper the four horizontal sides, saw every side but its blade, as in `data/power.json`. (ran)
2. **Recipes (wired).** Lookups go through `recipe.BtcfRecipes` (`findBulk` mill stone, `findSaw`, `findTurntable`, `findHopperFiltering`, `findPistonPacking`). I wrote my own recipe system first and dropped it when `dev` landed the recipe thread's. The hopper filter slot holds a block item; the recipe's filter is that item's block. Tests inject recipes with order -100 and remove them again, in their own GameTest batch (`btcf_machine_recipes`), because a batch runs its tests at the same time and the recipe manager is shared. (ran)
3. **Blocks and art (wired).** The blocks thread registered placeholder `MachineBlock`s with the same ids. I added the 12 BTW names (`millstone`, `saw`, `turntable`, `hopper`, `blockDispenser`, `detectorBlock`, `detectorLogic`, `glowingDetectorLogic`, `lens`, `buddyBlock`, `lightBlockOff`, `lightBlockOn`) to `EXTERNAL_BLOCKS` in `tools/gen_registry.py` and re-ran it, so it no longer registers or generates them. My assets come from `tools/gen_machine_assets.py`, which now merges `lang/en_us.json` and the mineable tags instead of overwriting them. `RegistrySpecTest` checks `>= 37` external blocks and uses `screw_pump` as its machine example. (ran)
4. **Textures.** 38 BTW CE block textures (4 with `.mcmeta`), copied unchanged, registered in `CREDITS.md`. (read)
5. **Light block ids.** BTW has `lightBlockOff` and `lightBlockOn`; we have one `btcf:light_block` with a `lit` property. `tools/recipes/idmap.py` now maps both to it (recipes regenerated, `0169_light_block.json`), and the farmer trade uses `btcf:light_block`. (ran: `recipeManifestIdsAreRegistered`)

## Not done or not verified

- The turntable swinging attached blocks around, the companion cube on the mill stone, the block dispenser's special dispense behaviours (BTW has many per item): not ported. (read)
- Hopper filter tag lists were not extracted, so "the recipes decide": with a filter in slot 18 an item without a matching recipe is refused (inferred from BTW's per filter lists). Souls call the end game port's `Possession.attemptAroundBlock` through `HopperSouls` (spent souls: source `btcf:hopper_filtering`, overload: `btcf:hopper_explosion`, 4 creatures within 16 blocks), and regular xp goes into an arcane vessel below through `insertRegularXp` (20 points a step, nothing while the vessel is powered). (ran: `hopperOverloadCallsThePossessionRule`, `hopperPushesXpIntoAnArcaneVesselBelow`)
- Saw timing: the first cut comes one saw interval (20 to 23 ticks) after power arrives (ran), later cuts every interval. When the saw breaks it drops BTW's parts (gear, 2 sticks, 3 saw dust, 2 iron ingots, 4 iron nuggets, 3 leather straps; items that are not registered yet are skipped). (read)
- Detector and lens beams are simplified: lens range 128 and the light sensor rule are from the source, the exact update order is not. (inferred)
- Piston packing timing is inferred: BTW packs when the moving head reaches its final position, we pack when the piston starts to extend. The "can contain packing" test is a sturdy face, BTW asks each block. (inferred)
- Nausea is tested through the public static method, not through the tick path. (ran for the method, unknown for the tick path)
- Screw pump, loom, bellows (heat thread) and pulley, platform (power thread) are not mine.
- GameTests run headless, so models, UV mapping, screens and sounds were not looked at.

## How to re-run

```
JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 PATH=/usr/lib/jvm/java-17-openjdk-amd64/bin:$PATH ./gradlew build --no-daemon
rm -rf run && tools/run_gametests.sh
python3 -I tools/gen_machine_assets.py   # needs work/jar, rewrites only our own files and merges the shared ones
```

Pure helper tooling: `tools/make_machine_templates.py` writes the two GameTest templates (`machine_room`, `machine_hall`).
