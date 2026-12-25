# Handoff: Java for the modpack tech tree (two threads)

**Historical.** The tech tree Java is merged into `dev` (see `docs/STATE.md`). Original note: start from branch `claude/modpack-tech-tree` (draft PR 199). Read `docs/MODPACK_TECH_TREE.md` ("Version 2") first. The owner said "go crazy, write the Java", but wants no merge of tech tree work without their approval. Everything here ends as `needs-playtest`: the real mods crash in our dev runtime (Citadel and Create mixin refmap errors, ran twice).

Dependencies: modmaven.dev serves Mantle, TConstruct, Mekanism and Create for 1.20.1 (HTTP 200 on `maven-metadata.xml`, checked 2026-12-19). Use `compileOnly`, never bundle. Jars in `work/mods` are the exact versions: Mantle 1.11.128, TConstruct 3.12.1.231, Mekanism 10.4.16.80, Create 6.0.8. btcf must still boot alone, so every class that touches a mod loads only behind `ModList.isLoaded`.

## Thread 1: Tinkers

1. **Shovel head and a Tinkers shovel** (owner: not the mattock). Parts like the pickaxe: shovel head, tool binding, tool rod. Pickaxe parts today are `pick_head`, `tool_handle`, `tool_binding`. Tool definitions are JSON under `tinkering/tool_definitions`; the part item, the tool item and the part builder pattern recipe are code. Add the beginner shovel to the 2x2 recipes in `tools/techtree_v2.py` once it exists.
2. **Blood material** from the Nightmare thread: ingot `btcf:nm_blood_ingot`, orb `btcf:nm_blood_orb`, star `btcf:nm_star_of_the_blood_god`. Tier numbers to match the old blood tools: 1200 uses, speed 8, damage bonus 3, level 3, enchantability 10, repair item the blood ingot. A Tinkers material is data (`tinkering/materials/definition`, `stats`, `traits`, a `tconstruct:material` recipe). Blood tools `btcf:nm_blood_pickaxe/axe/shovel/hoe/sword` have no recipe on purpose. Keep the id, or edit `StoneZombie.TOOLS` (Nightmare port) if it changes. Blood armour keeps its recipes.
3. **Dragon bone club**: a club (like `btcf:wooden_club` and `btcf:bone_club`) with slightly better stats and durability, craftable from dragon bones. Owner: before the Ender Dragon dies, dragon bones only make this club and a bone-style Tinkers modifier. Nobody makes dragonbone pickaxes (their recipes are already removed).
4. **Pig iron**: owner wants to decide the metals later. Do not add it.

Facts already found: stone is `tconstruct:rock#stone` (variants use `#`), flint `tconstruct:flint`, wood `tconstruct:wood`. Beginner tool recipes write `tic_materials` into the result NBT, which is a guess: check it against `ToolStack`, and if it fails write a small recipe type that calls the tool builder.

## Thread 2: Create and Mekanism

Done on branch `claude/create-mekanism-java` (items 1 to 3 and the saw part of 2; `docs/threads/create-mekanism-java.md`). Playtest pending.

1. **Hand cranks**: two items, "Stone Hand Crank" (BTW recipe, the existing `btcf:hand_crank` recipe) and "Andesite Hand Crank" (Create's). Different RPM and stress units. A Create kinetic block entity. The owner dropped the BTW-wind-to-SU coupler: Create's own windmill and water wheel are the power, with the BTW-themed recipes already in the pack (water wheel with rope, windmill bearing with a BTW gear, belt and sail with hemp).
2. **Move BTW machines onto Create** (owner answered yes): hopper, turntable and pulley. The saw and mill stone recipes are already mirrored to `create:cutting` and `create:milling` (55 and 19 files). The BTW saw is removed when Create is loaded only after the BTW achievement `CRAFT_SAW` (it unlocks planks) is rewired to the Create saw.
3. **Kinetic dynamo**: SU in, Forge Energy out, default efficiency 20 percent (config 5 to 50). One water wheel (about 256 SU) should run one basic Mekanism machine (about 20 FE per tick). The Energy Core Blueprint (`btcf:energy_core_blueprint`, already registered, recipe in the pack) is consumed by the metallurgic infuser recipe. The owner wants a second blueprint in the dynamo recipe, and Mekanism ores left as they are.
4. Mekanism Generators (solar panels) is not installed in our set, so the solar gate is not needed unless it is added.

## Owner answers that apply to both
- Tinkers is the only tool line. Found tools still work and melt. Gold casts stay. Copper is not craftable but castable. Cactus is gone.
- Ice and Fire dragon roosts and caves wait for the Ender Dragon (structure placement type `btcf:dragon_defeated_spread` on the CE structure sets, done).
- Anything with the real mods must be tested by the owner in the game; say so in the PR.
