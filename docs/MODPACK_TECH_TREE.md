# MODPACK_TECH_TREE: Create, Tinkers' Construct, Mekanism and Ice and Fire inside the BTW ladder

Owner ask (2026-12-19): weave Tinkers' Construct, Create, Mekanism and Ice and Fire dragons into the Better Than Wolves / Nightmare progression, with stage gates, recipe changes and advancements, keeping the existing Nightmare advancements. Tags: (ran) measured here, (read) read from a file, (inferred) reasoning, (unknown) not checked.

## What was built

- A data pack, no code logic: `techtree/pack/btcf_techtree` (generated from `techtree/spec/*.json` by `tools/gen_techtree.py`). 21 recipe changes (17 replaced, 2 switched off, 2 added), 65 advancements, 3 item tags, 6 era key tags. Gate table: `techtree/GATES.md`. (ran)
- `techtree/pack/btcf_techtree` is copied into the btcf jar and registered by `techtree.TechTreePack` as a required built-in data pack on top of every other mod's data. Every recipe and advancement in it has a `forge:mod_loaded` condition, so **btcf alone loads none of it**. (ran: GameTest `packLoadsExactlyWhenItsModIsInstalled` checks all 97 files against the loaded recipes and advancements with none of the four mods present; JUnit `TechTreePackTest`)
- No jars, assets or code of the other mods are committed. `techtree/ids/<mod>.txt` holds item and block names only (counts: Create 740, Tinkers 905, Mekanism 397, Ice and Fire 554).
- Versions the ids and recipes were read from (jars from Modrinth, kept in gitignored `work/`): Create 6.0.8 (mc1.20.1), Tinkers' Construct 3.12.1.231 with Mantle 1.11.128, Mekanism 10.4.16.80, Ice and Fire 2.1.13-1.20.1-beta-5 with Citadel 2.6.3. (ran)

## What a data pack can and cannot do

- Can: change what a recipe needs, switch recipes off, add recipes (also BTW's own types, here `btcf:stoked_crucible`), merge item tags, add advancements.
- Cannot: lock a recipe behind an advancement or a world stage (a recipe is either there or not), connect Create's stress network or Mekanism's energy to BTW's axles (that takes code; see the Java parts below), change the mods' ore generation or dragon spawn rates (those are mod configs, see "Open").
- So the gate is **item based**: the first recipe of each system asks for a BTW item that can only be had at that era. That is how BTW itself gates things. (inferred)

## The ladder

Era entry is the existing btcf advancement that opens it; Nightmare stage is `NightmareStage` in `core/nightmare` (dragon killed = 3, wither summoned or End reached = 2, Nether reached = 1). Order was read from the achievement tree: soulforge comes after the Wither, steel comes after the Dragon. (read: `advancements/automation/convert_soulforge.json`, `end_game/craft_steel.json`)

| Era | Name | Opens with | NM stage | Create | Tinkers' Construct | Mekanism | Ice and Fire |
| --- | --- | --- | --- | --- | --- | --- | --- |
| T0 | Stone Age | `getting_started/root` | 0 | nothing | nothing | nothing | bestiary, troll and hippogryph hides are natural drops only |
| T1 | Iron Age | `iron_age/craft_crucible` | 0 | andesite alloy (needs a BTW gear), shafts, cogs, press, millstone, mixer | pattern, stations, part builder, tools of wood and stone; seared bricks cook in the brick oven or stoked crucible, melter | none | silver, bestiary |
| T2 | Nether Age | `iron_age/enter_nether` | 1 | blaze burner, brass, brass casing; electron tube needs hellfire dust; steam engine needs a hibachi | scorched bricks in the stoked crucible, foundry, cobalt, manyullyn, slime metals | none | dragon skeletons give dragonbone, dragonbone sword needs wither bones |
| T3 | Wither Age | `automation/killed_wither` | 2 | precision mechanism, trains | hepatizon, excavator | **opens**: metallurgic infuser needs a nether star; steel, casing, enrichment, crusher, jetpack | dragon blood, dragonforge bricks, flute |
| T4 | End Age | `automation/enter_end` | 2 | stock ticker needs an eye of ender | none new | elite installer, teleportation core and teleporter, digital miner, disassembler (eye of ender) | none new |
| T5 | Dragon Age | `end_game/killed_dragon` | 3 | mechanical arm needs soulforged steel | BTW steel melts and casts into Tinkers steel | ultimate circuit and installer need dragon breath (Meka suit, QIO) | dragonsteel needs soulforged steel plus blood; summoning crystals need dragon breath |

Why this order (decision, no vote needed): Tinkers first because its smeltery is the natural partner of the BTW crucible and its Nether metals are Nether gated by the world; Create second because it is cheap and visual, and BTW already teaches rotation; Mekanism after the Wither because it is the biggest power jump; dragons last because a Nightmare dragon fight is the End game. (inferred)

## Per mod

### Create (6.0.8)
- Gates (6): andesite alloy x2 (+ BTW gear, yields 2), electron tube (+ hellfire dust), steam engine (+ hibachi), stock ticker (+ eye of ender), mechanical arm (+ soulforged steel).
- Left alone on purpose: the basin mixing recipe for andesite alloy (it needs a mixer, which needs alloy, so it cannot be a first step), brass (needs a blaze burner, so Nether by nature), all casings (in-world applications).
- Create shafts also drive BTW machines, which count towards Create's stress (see "Changes of 2026-12-25").

### Tinkers' Construct (3.12.1.231)
- Gates (2 plus 2 off): seared and scorched brick are not furnace recipes. Seared brick cooks in the BTW brick oven or stoked crucible, scorched brick in the stoked crucible.
- BTW steel is added to `forge:ingots/steel`, `forge:nuggets/steel`, `forge:storage_blocks/steel`, so the smeltery melts it into molten steel and Tinkers steel can be cast from it. There is no steel alloy recipe in Tinkers, so this is the only way to Tinkers steel. (read)
- Nether metals (cobalt, scorched, manyullyn) are gated by the Nether itself; no recipe change needed.

### Mekanism (10.4.16.80)
- Gates (6): infuser (nether star), elite installer and teleportation core (eye of ender), ultimate installer and ultimate circuit (dragon breath).
- The infuser makes iron plus carbon steel, so Mekanism does not need BTW steel to run. BTW steel still counts as steel in its recipes through the tag. (read: infuser recipe has no steel)
- Mekanism energy and BTW power stay separate, except for the kinetic dynamo (SU to electricity). Mekanism Generators is in the pack with the easy generators off.

### Ice and Fire (2.1.13)
- Gates (6): the three dragonsteel forge recipes take soulforged steel instead of iron; the three summoning crystals need dragon breath.
- Dragon armor, horns, flutes and the dread land are left as the mod has them.

## Advancements

65 advancements in `btcf_techtree:<mod>/<name>` (Create 17, Tinkers 18, Mekanism 17, Ice and Fire 13). They hang under the **existing** btcf advancements, so the Nightmare tabs grow new branches (Iron Age, Automation, End Game, Getting Started) and nothing existing is changed or removed. Each one uses the btcf trigger `btcf:item_obtained` with BTW's prerequisite rule (`requires`), so a late item cannot be earned early. Titles are plain text, English only (the pack is data only; lang files would have to live in btcf's own assets). (ran: JUnit checks every parent and `requires` id exists)

## Open (needs a playtest or the owner)

1. The four mods load next to btcf in the headless server (`REAL_MODS=all`, `docs/threads/real-mods.md`) and a client with all four reaches a world. Playing through the ladder by hand is mostly untested (`needs-playtest`).
2. Numbers are not balanced. Costs, stress impacts, dragon blade stats and trial dragon XP are first picks.
3. Licences: Create's licence is custom (not on the SPDX list), Tinkers and Mekanism are MIT, Ice and Fire is LGPL-3.0 (read: Modrinth). We ship only names and our own recipe files, no mod assets or code. A modpack that includes the mod jars must follow each licence; check Create's before publishing.
4. Config recommendations for the mods (spawn rates, griefing) are not shipped.
5. Create's saw also cuts stone like a stonecutter, which BTW's saw cannot (kept until the owner says otherwise).

## Changes of 2026-12-25 (owner answers)

Where this section differs from the older ones, this section wins. Details: `docs/threads/obtainable.md`, `docs/threads/dragon-blades.md`.

| Change | What it is |
| --- | --- |
| Iron pickaxe before the Nether | The brick oven cooks Tinkers grout into seared bricks. 4 grout press into a Grout Block that cooks into a block of seared bricks. The melter takes that block instead of a gauge (a gauge needs glass, which needs the Nether). The big smeltery stays after the Nether |
| Village blacksmith | Villages start with zombie villagers that only a soul urn cures, so there is no early bought pickaxe |
| Eye of Ender | No cast from molten ender; it comes from the BTW librarian |
| Create stress | BTW machines on a Create shaft use stress and stop when the network is overloaded. Impact per RPM: bellows 2, mill stone 4, saw 4, screw pump 4, loom 2, arcane vessel 2, tipped cauldron or crucible 1. A stone hand crank gives 64 |
| Create stone hand crank | Costs the same hunger per turn as the BTW crank |
| Create saw | Takes 3 iron ingots, not 3 iron sheets (without this the tree was a loop). Create's own load-time wood recipes for vanilla and btcf woods are dropped |
| Mekanism Generators | In the pack. Off: heat, solar, advanced solar, wind, bio and gas-burning generators, and the geothermal and solar recharging modules. Fission, turbine and fusion stay. It makes the MekaSuit, Meka-Tool, QIO and antimatter reachable |
| Dragon bone blades | Optional, needs Mekanism and Ice and Fire. Charges: Spark from a Storm Capacitor under a lightning rod, Ember and Rime from Mekanism's reaction chamber. +50 percent damage: Rime against the fire dragon, Ember against ice and lightning, Spark against the Ender Dragon |
| Trial dragons | 1000 XP each, shared by the players in the End, and the advancement "The Elements Fall" for all three |
| Tinkers melting | Cheap BTW items melt for what the BTW crucible gives back |

## Version 2 (owner answers of 2026-12-19, evening)

Rules from the owner, and where each one lives. Generated by `tools/techtree_v2.py` from the mod jars in `work/scan`; without `work/scan` the generator keeps the committed files and only compares the rest.

| Rule | Where | Test |
| --- | --- | --- |
| Tinkers is the only tool line: vanilla tool recipes, their BTW copies and netherite smithing go (found tools still work and melt). Steel tools, mattock, battle axe and placed tools stay | pack `btcf_techtree_tinkers`, only selected when Tinkers is loaded, so btcf alone keeps its tools | JUnit (`TechTreePackTest`), GameTest (pack absent without Tinkers) |
| Ice and Fire tool recipes (47) go | main pack, `forge:false` | JUnit lists |
| The seared smeltery can be built (controller is cast in a basin from seared bricks and 360 mB molten copper, tanks from bricks and glass), but lava fuel is slow and costly: rate 6 (was 10), 50 ticks per 50 mB (was 100) = about 1.7x slower and 3.3x the lava per ingot. Foundry controller and scorched tanks stay disabled (blocks registered); the foundry needs 1000 mB molten obsidian anyway. Melter, heater, gauges, alloyer, anvil, tool forge keep their recipes | main pack (`smeltery/melting/fuel/lava`, foundry `forge:false`) | JUnit (`TechTreePackTest`), headless load with real Tinkers, playtest for feel |
| Melter needs one iron ingot (same key as the iron pick) | `tconstruct:smeltery/seared/melter` | file check, playtest |
| Patterns from two flint and two sticks, 2x2, 3 per craft. Logs count as planks for the tables (`tconstruct:planklike`), so the part builder (2x2) works in the inventory and the tinker station (3x3) needs the stump bench | pattern recipe and tags | playtest |
| No wooden heads (wood has no head stats). Copper cannot be crafted into parts but can still be cast. Cactus is gone entirely (hidden, not craftable). The part builder takes loose cobblestone, sharp stone (1 each) and stone pieces (2) as stone | material data and recipes | JUnit |
| Beginner flint and stone pickaxe and hand axe in the 2x2 grid, result carries its material list | `btcf_techtree:tconstruct/beginner_*` | NOT tested: the NBT form is a guess, needs a playtest |
| Ore melting like BTW: 1 chunk or ore = 1 nugget (10 mB), dense ore = 30 mB, raw block 90 mB, no byproducts; chunk and chunk storage melt too | `smeltery/melting/metal/{iron,gold}/*` | JUnit |
| Diamond upgrade = 3 diamonds, 3 iron ingots, 3 creeper oysters; emerald = 3 emeralds | `tools/modifiers/upgrade/{diamond,emerald}` | JUnit |
| Iron ore: stone or flint tool 1 chunk; iron tier or better 2, 25 percent chance of 3; fortune adds 0 to 2 per level, so fortune III reaches 9. Same rule for gold and coal. Diamond, emerald, lapis and copper keep their normal drops (owner, 2026-12-19). Redstone gives 3 to 6, fortune III up to 18 | loot (`tools/gen_strata_data.py`), new condition `btcf:tool_can_harvest` (works for any mod's tools) | GameTest, 1500 to 2000 rolls |
| Gravel broken with a sharp stone: 25 percent chance of flint on top of the gravel piles. 3 gravel craft 1 flint | gravel loot, `btcf_techtree:gravel_to_flint` | GameTest |
| No dragon roosts or caves until the Ender Dragon is dead; dragon skeletons still generate | structure set override (Ice and Fire CE has lairs as structures, sets `dragon_cave` and `dragon_roost`) with placement type `btcf:dragon_defeated_spread` | GameTest (placement decodes and follows the kill), playtest (generation) |
| Mekanism opens with the energy core blueprint (new item `btcf:energy_core_blueprint`) as an ingredient of the metallurgic infuser | gate and blueprint recipe | JUnit |
| Create saw takes the BTW saw (55) recipes; the 19 mill stone recipes are in the Create pack (`create/millstone`) | `btcf_techtree:create/cutting` | file check |
| Create recipes in BTW theme: water wheel with rope, windmill bearing with a BTW gear, belt and sail with hemp fibers | `create:crafting/kinetics/*` | playtest |

### Not built yet (and why)

- **Shovel head and a Tinkers shovel**: built, see `docs/TINKERS_JAVA.md` (Tinkers 3.12.1 and Mantle do run headless with the renamed jars in `run/mods`; only Create and Citadel fail on Mixins).
- **Stone and Andesite hand crank, Create power for BTW machines, SU to electricity converter**: built (`docs/threads/create-mekanism-java.md`), run headless with Create 6.0.8; feel is `needs-playtest`.
- **Dragon bone club, blood tools as a Tinkers material**: built (`btcf:nm_blood`, `btcf:dragon_bone`, `btcf:dragon_bone_club`), see `docs/TINKERS_JAVA.md`.
- **Removing the BTW saw when Create is loaded**: done as far as recipe and creative tab (the block and item stay registered for old worlds), `CRAFT_SAW` now watches `create:mechanical_saw` (pack `btcf_techtree_create`).
- **Iron age timing for part builder wood**: logs only; sawn planks are not needed anywhere in stage 0.

## How to change it

Edit `techtree/spec/gates.json`, `advancements.json`, `eras.json` or `tags.json`, then run `python3 -I tools/gen_techtree.py`. `--check` fails on stale output or an unknown id, and (when the jars are unpacked in `work/scan`) compares each replaced recipe with the original. `--snapshot` rebuilds `techtree/ids/`. The build copies the pack into the jar.
