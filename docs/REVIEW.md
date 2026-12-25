# REVIEW: what `dev` adds over `main` (morning review)

> **Historical (2026-12-19).** This was the first morning review. Its counts, "nobody has opened a client" and "GitHub Actions never start" are out of date. Current state: `docs/STATE.md`. Overnight 2 summary: `docs/OVERNIGHT_SUMMARY.md`.

Short version for the owner. `main` is still `fe2bfb3` (untouched). `dev` is about 500 commits ahead: 91 pull requests merged, nothing merged into `main`. Evidence tags: (ran) measured, (read) read from a file, (inferred) reasoning, (unknown) not checked.

## 1. Health on `dev` (ran, 2026-12-19)

- `./gradlew build`: 317 JUnit tests passed. `tools/run_gametests.sh`: 645 GameTests passed. (ran)
- Generators are current: `tools/gen_registry.py --check` (441 blocks, 236 items), `generate_recipes.py --check` (1,905 files), `gen_advancements.py --check` (160 files), `audit_features.py --check`. (ran)
- GitHub Actions: the `build` job never starts a step (red on every PR and on `dev`). Cause is the account billing, not code. Local build plus tests gated every merge. Fix the billing and CI turns green again. (inferred)
- Nobody has opened a real client yet. Everything below is tested headless only. (unknown: looks, sounds, feel)

## 2. What dev adds, by milestone

| Milestone | In `dev` | Main thread doc |
|---|---|---|
| M0 skeleton | Forge 1.20.1 mod `btcf` (Better Than Catfish), MIT, mixins, GameTest harness, CREDITS for reused BTW CE art (CC BY 4.0) | `docs/MIXINS.md`, `CREDITS.md` |
| M1 core rules | difficulty modes (Standard, Relaxed, Hostile, Classic) with `/difficulty`, hunger/fat/health ladders, gloom, hardcore spawn, `/loc`, `/global` | `docs/threads/M1-core.md` |
| M2 Getting Started | 441 blocks and 236 items from BTW names with art, drops, farming (crops, weeds, planters, grazing), saplings, torches, snow, chewed logs, placed tools | `port-blocks-items.md` |
| M3 Iron Age and cooking | hibachi, bellows, campfire, kiln, oven, cauldron, crucible, soulforge, food values, cake, vanilla tool tiers and fuel changes | `port-cooking.md` |
| M4 Automation | axles, hand crank, windmill, water wheel, gear box, clutch, pulley and platform, mill stone, saw, turntable, hopper filters, block dispenser, detector, lens, piston packing, loom, screw pump | `port-power.md`, `port-machines.md`, `gaps-m4.md` |
| M5 End Game | 13 beacons and respawn, infernal enchanter, arcane vessel, soul urn builds, possession, blight, dynamite, infused skull | `port-endgame.md` |
| M6 Extras, mobs, world | mobs and villager trades, dire wolf, squid, jungle spider, worldgen with three strata layers (stone, vanilla deepslate, `btcf:deep_strata_stone`), cement and buckets | `port-mobs.md`, `port-worldgen.md`, `port-recipes.md` |
| M7 polish | effect system, 92 sounds, particles, BTW art screens, create-world difficulty button, Borderless Fullscreen button, BTW Mode menu text | `port-m7-client.md` |
| Recipes | 16 custom recipe types, 870 crafting and furnace recipes load, JEI plugin (optional) | `docs/recipes.md` |
| Advancements | 155 advancements in 5 tabs, 14 config options | `docs/advancement-events.md` |

## 3. Audit totals (`docs/GAPS.md`)

Over 2,447 feature rows: done 1,495, needs-playtest 330, wip 187, missing 0, ported-differently 371, skip 64. Missing rows are listed with a suggested owner in [GAPS.md](GAPS.md). `done` means a passing headless test, so none of it has been seen in a client. (ran)

Left missing (5): the fat player body model and its armor model, the modern bat model, the arcane vessel XP texture, and the stone shovel pile rule. Everything else in the class table has a counterpart or a reason (see the status notes in GAPS.md).

## 4. How to build and run

Needs Java 17, and for ForgeGradle also a JDK 8 and a JDK 25 (setup script: `tools/setup-cloud-env.sh`). Never commit jars.

```
JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 PATH=/usr/lib/jvm/java-17-openjdk-amd64/bin:$PATH ./gradlew build --no-daemon
ls build/libs
```

- Easiest: build the one-click Windows pack with `tools/modpack/build_modpack_zip.sh` (see STATE.md, playtest pack). By hand: drop `build/libs/btcf-0.0.1.jar` into a Forge 1.20.1 (47.4.x) client's `mods` folder. JEI 15.x is optional, it adds a category per custom recipe type. Which of the two jars loads in the launcher is untested, try `btcf-0.0.1.jar` first. (unknown)
- Dev client: `./gradlew runClient` (not run yet, unknown). The first launch makes you accept the Minecraft EULA yourself; automation never accepts it.
- Headless: `tools/run_gametests.sh` (about 3 minutes). Server pack: `tools/build_server_pack.sh` (stops at the EULA).
- Items and blocks are in the `BTCF ...` creative tabs. Everything also works with `/give @s btcf:<id>`.

## 5. Playtest checklist, most valuable first

Make a new world first: on the create-world screen there is a **Difficulty** button at the bottom left (Standard, Relaxed, Hostile, Classic) with its description as a tooltip. Hover and click it. If the button is missing or overlaps, tell us the window size. (unknown, only built and unit tested)

1. **Boot and menus.** The game starts with no crash, the creative tabs show icons, the create-world difficulty button works, `/difficulty` shows and sets the mode.
2. **First minutes.** Walk around: hunger bar skins, hunger drains by what you do, new worlds spawn you "cast to the winds" on death (hardcore spawn). Check the `/loc` command and that normal vanilla things (crafting table, furnace, torches) still work next to the BTW ones.
3. **Primitive tools.** Sneak + right click with a tool on a block face to stick it there (placed tool). Try the hold-to-craft items (bone carving, web untangling, sinew extracting, wicker weaving, knitting): hold use, watch the item wear down and turn into its result. Check the progress feel and the sounds (vanilla stand-ins).
4. **Cooking chain.** `/give` a campfire, hibachi, kiln, loose oven, cauldron, crucible. Light the campfire with a fire starter, cook, stoke with a bellows. Check models and particle effects, whether fire levels change the light.
5. **Mechanical power.** `/give` hand crank, axle, mill stone, saw. Crank 48 ticks, power an axle line, put a mill stone at the end and a saw. Windmill: use the windmill item on a horizontal axle. A thunderstorm should break the first machine after 600 ticks.
6. **Buckets and cement.** Sneak + right click with an empty or water bucket places it as a block. Cement bucket on a floor spreads and dries to stone, look at the lowered surface and the drying texture.
7. **Farming.** Hoe dirt, plant wheat or carrots, wait for the daily growth, look for weeds, try a planter and bone meal.
8. **Worldgen.** Dig down: stone, deepslate, then a third layer below y -40. Check ore looks and cave lighting. Mobs: no sheep or cows in swamps and jungles.
9. **Armor and hunger.** Vanilla chain, iron, diamond and gold armor now weigh too (iron set 24, so it costs 54 percent more hunger and, above weight 10, sinks you in water). Wear the plate armor (`/give @s btcf:plate_helmet` and friends): hover for the Hunger Cost and Armor Weight lines, hunger should drain twice as fast in the full suit, and you should sink in water (walk along the bottom) once the armor weighs more than 10. Die in a Standard world: the respawn button says "Respawn Randomly" (or "Respawn Nearby" within 10800 ticks of your last spawn assignment, a soft respawn). Right click an enchanted book: chat says the language is unfamiliar. Beds in the Nether say "You are too troubled to rest here" instead of exploding. Hunger effect shows as Food Poisoning. A hungry player at a hand crank gets a chat line.
10. **Cooking and storage visuals.** Put food on a campfire spit and in an oven: the item should show on the spit and in the oven opening. Open a wicker basket or bark box: the stored items show above it. Bones stack to 16.
10b. **Corpse eye and items.** `/give @s btcf:corpse_eye`, right click: a flying eye heads for where you last died, drops again after 80 ticks with more damage (10 throws). Blood wood sapling items planted by dropping them on soul sand, and dynamite-fished fish should float. **Mobs.** Cow milk puddle, squid tentacles at night, dire wolf ("The Beast"), jungle spider, villager trades.
11. **End Game.** Soulforge 4x4 grid, a beacon pyramid, infernal enchanter, soul urn with a snow golem. The infused skull and wither build.
12. **Screens.** Hopper, mill stone, hamper, anvil grid and dispenser screens use BTW art. Check slot layouts and that items can be moved.
13. **Advancements.** Open the advancement screen: five BTW tabs.

## 6. Known issues and flaky tests

- Flaky GameTests (they pass on a rerun): `skeletonwalkstoaspiderandmountsit`, `blockdispensercollectsitemsandblockswhenpowerdrops`, `lensbeamlightsdetectoratadistance`, `puddledriesupintwosteps` (the milk puddle drying test; rewritten to watch each tick and report the tick it vanished, so the next flake names its cause), `bricksbreakwithoutflooranddrop` (failed once on the first run, passed on rerun, no change), and the three power timing tests named in `docs/threads/port-cooking.md`. A test that spawns animals within 16 blocks of the mob squid test breaks it, so those tests run in their own batch (`fluids`, `items`, `endgame2`). (ran)
- Vanilla water, milk and empty buckets are not taken over: sneak + right click places them, a plain click scoops and pours as in vanilla. (decision, `docs/threads/port-recipes.md`)
- Legacy "Old ..." BTW blocks and legacy classes are marked `skip`: a new mod has no old saves. Flip a row in `docs/features/*.tsv` and re-run the audit if you want one built. (inferred)
- Textures, sounds and particles reuse BTW CE assets with credit; a few particle sprites are vanilla stand-ins. (read)
- JEI is compile-only. It is not in the dev runtime because JEI 15.75 needs a second mod. (read)
- Merge traps: `docs/STATE.md`, `docs/GAPS.md`, `docs/features/*.tsv` and `src/main/resources/assets/btcf/lang/en_us.json` conflict on nearly every merge. Regenerate generated files instead of editing them (`python3 -I tools/audit_features.py`, `tools/gen_registry.py`). Check `git grep -n "^<<<<<<<"` before committing a merge. (ran: PR 80 once shipped markers, fixed by PR 81)

## 7. Decisions waiting for you

1. Merge `dev` into `main`? Nothing was merged into `main`. (yours)
2. Licence: MIT for our code was picked on your "every permission"; check Forge's licence before any release. No release is planned.
3. Fix the GitHub billing so CI runs.
4. Everything marked `needs-playtest` needs your eyes in a client; `docs/features/*.tsv` has the rows.
