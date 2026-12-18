# STATE

Current state only. Last updated 2026-12-19, 00:30 local (integration thread: PRs merged into `dev`, renamed to `btcf`). Tags: (ran) tested, (read) read from a doc or page, (inferred) reasoning, (unknown) not checked.

## Where we are

- Owner decisions (all confirmed in chat): Minecraft 1.20.1 on Forge first, Fabric and other versions later; new code written from the ideas, BTW CE 3.1.1 (CC BY 4.0) is the specification (decision 2); the feature list in `docs/FEATURES.md` is correct as written, everything is in scope. Standing order from the owner (2026-12-18): run waves without asking, review PRs, keep going until told to stop, ask only about irreversible decisions.
- Run mode: a Claude Code Project (coordinator chat plus cloud threads), configured by the owner: environment with Limited network, allowed domains, setup script, project instructions, project memory. Owner is on the Max 5x plan. Each thread writes `docs/threads/<id>.md` on its own branch; this file is updated by one fold-in thread.
- **Integration branch `dev` exists** (created from `main`). All ten wave PRs (1 to 10) are merged into `dev`, none into `main` (`main` is still `fe2bfb3`) (ran). New work branches from `dev`. Merges into `main` are not confirmed by the owner, so none are done. No public action taken. Nothing outside this repo was touched.
- Mod is now **Better Than Catfish**, id `btcf`, package `io.github.neworangecatfish.btcf`, licence MIT (code) plus CC BY 4.0 for reused BTW CE assets (`CREDITS.md`). Owner answers are in `docs/DECISIONS.md` Decision 4.
- M1 core rules is in progress (separate thread). All E data items (E0 to E10) are done and on `dev`.
- Not started: most BTW features in mod code, any feature row flipped to `done`. Feature rows are `todo` or `wip` (achievements); no feature row is `done` yet.

## Wave 1 to 3 results (all merged into `dev`, see the merge log)

| PR | Thread | Branch | Delivers | Review verdict |
| --- | --- | --- | --- | --- |
| 1 | B: E0 remap, E1 recipes | `claude/project-thread-hxhtv8` | `tools/remap_btw.sh`, `tools/rename_members.py`, `tools/extract_recipes.py`, `data/recipes/*.json` (1,631 rows in 20 files plus README and `_completeness.json`), updated `tools/decompile_btw.sh` | ok. Row counts match the report (ran). Row format differs from the old doc example; `DATA_EXTRACTION.md` now matches |
| 2 | A: M0 skeleton | `claude/project-thread-vtghjc` | Forge 1.20.1 project, mod id `nbtw` (now `btcf`), 4 JUnit tests, 2 GameTests, `tools/run_gametests.sh` (fails on 0 tests), CI workflow (ran green on GitHub, per the report) | ok with notes: commits `gradle-wrapper.jar` (43 KB, the standard wrapper, not a Minecraft or BTW jar; checksum not compared with Gradle's published one, host blocked here (unknown)); `mod_license` is still All Rights Reserved (owner to choose); setup-script JDK 25 fix unproven until a fresh session |
| 3 | C: E3 blocks, E4 items | `claude/project-thread-5zpc71` | `data/blocks.json` (300 blocks, 15 materials, 30 sounds), `data/items.json` (206 items, tool and armor material tables), extractor and checker | ok. Counts match the report. Gaps listed in its report: 6 blocks with inferred hardness, 9 stairs derived from vanilla blocks, drops that depend on world state are not tabled |
| 4 | D: E8 vanilla, E10 achievements, I1 ideas | `claude/project-thread-l87xoq` | `docs/vanilla-changes/*.md` (647 patched vanilla classes in 8 areas), `data/achievements.json` (150 entries), `docs/IDEAS.md` | ok. Tab counts re-counted from the JSON: 47/45/31/11/16 (ran). Area prose rests on member lists for many classes; a second pass on the classes marked (unknown) is open |
| 5 | E2 machines | `claude/project-thread-zz6rg2` | `data/machines.json` (40 entries), extractor with completeness checks | ok. Numbers tied to source by named constants or regex. Gaps: power network rules (E9), moving platform limits, cement flow, infernal enchanting rules, hopper filter lists |
| 6 | E5 mobs and trades | `claude/project-thread-q9c6t3` | `data/mobs.json` (31 records, 82 registry ids, 40 spawn rows), `data/trades.json` (145 entries, 86 variants) | ok. Counts match. Gaps: AI behaviour numbers, default drop counts of unpatched mobs, trade sound and world-event effects |
| 7 | E6 worldgen | `claude/project-thread-nked4b` | `data/worldgen.json` (ores, 23 biomes, terrain, strata, Nether, End, structures, loot), dump tool, 109 witness checks | ok. Vanilla equality of terrain and carvers is inferred only; two vanilla spawn caps are from memory (inferred) |
| 9 | E7 player systems | `claude/project-thread-47jsmn` | `data/player-systems.json` (17 status effects in 4 ladders, hunger, gloom, 57 difficulty parameters and 5 modes, 5 commands, 13 beacon effects, hardcore spawn, 14 config options), extractor, `tools/check_player_systems.py` | ok. I ran the checker without `work/`: `CHECK OK: 158 checks passed` (ran). Death drops are partial; brightness table behind the gloom test, sleep rules and difficulty chooser not read |
| 10 | E9 power | `claude/project-thread-njjhe2` | `data/power.json`, `docs/power-rules.md`, extractor, `tools/check_power.py`. Findings: no power budget, a source feeds at most 3 axles in a line, no belts transmit power | ok. Checker ran without `work/` and passed (ran). Platform edge cases, vanilla redstone timing in the patch and hand crank on-time (arithmetic, 48 ticks) not verified |

Correction: PR 10 (E9) shows PR 5's `data/machines.json` is wrong where it says axle level 3 means overpowered. Level 3 is simply the axle next to a source (levels 0 to 3, source offers 4). Overpower is an event: a wind mill in a thunderstorm with rain waits 600 ticks and then breaks the first power machine at each end of its axle line. Port threads must use `data/power.json` for power rules; the machines.json axle and wind mill text (lines about `power_level_values`) is superseded and PR 5 should be amended. (read)

Review method: file lists and binary check per PR (only PR 2 has binaries: the wrapper jar and a 1-structure `empty.nbt` made by `tools/make_empty_structure.py`), search of the added docs and data for copied code (no code bodies found; achievement icons and unlock tests are short expression fragments kept as data (ran)), record counts in the JSON compared with each report (all match), scope check (every PR touches only its own files, PR 2 plus PR 1 are the only ones to touch shared build or script files). Not done: field-by-field value checks, running any extractor (needs `work/`, not present here). (ran, read)

Overlaps to settle in the port: biome spawn lists appear in both `mobs.json` (`spawn_lists`) and `worldgen.json` (`biomes`); they agree on the rows spot-checked (jungle, swamp, mushroom) (read). Pick `worldgen.json` as the source for biome spawns and `mobs.json` for mob stats. The furnace cook-time shift (2 bricks, 3 ore chunks, `400 << shift`) found by E2 is what the `extra_int` in `data/recipes/smelting.json` means (inferred, matches the report of both threads).

Cross-branch note: the E5 report points to `docs/vanilla-changes/mobs.md` on the PR 4 branch. Merge order does not matter for data, but reading all reports at once needs all branches fetched.

## Merge log (into `dev`, 2026-12-19, merge commits with `--no-ff`, no conflicts) (ran)

Each PR was retargeted to base `dev` first, so GitHub shows it as merged. Order, merge commit: PR 2 `61674c6`, PR 1 `6b3d1d9`, PR 3 `885aff9`, PR 4 `97221a1`, PR 5 `e5b66f1`, PR 6 `79a9e12`, PR 7 `0bf5651`, PR 9 `52a0aa8`, PR 10 `4ca46aa`, PR 8 `6399e9d` (PR 8's STATE.md and docs won). PR 10 already carried the `machines.json` axle correction, so the PR 5 amendment is done on `dev`. **`dev` build check (ran, 2026-12-18 22:3x UTC, JDK 17, 4 cores): `./gradlew build --no-daemon` BUILD SUCCESSFUL, 4 JUnit tests passed (`BtcfInfoTest`), `tools/run_gametests.sh` printed "All 2 required tests passed" (2 GameTests under `btcf`).** JEI is `compileOnly` (see Decision 4); a first try with JEI on the runtime classpath failed the GameTest run because JEI 15.75 needs `mezz_config`. Then the rename commit on `dev` (nbtw to btcf, MIT, CREDITS.md, JEI optional, DECISIONS.md Decision 4) and this file.

## Worldgen port (thread `port-worldgen`, branch `claude/project-thread-jv247z`)

Merged into `dev` as PR 12 (merge commit `40d6b7b`, 2026-12-18 22:5x UTC), after build, 16 JUnit and 8 GameTests passed on the branch (ran).

Done on the branch (ran: `./gradlew build` 16 JUnit tests, `tools/run_gametests.sh` 8 GameTests passed): third strata block `btcf:deep_strata_stone` below y -40 (post-pass placed feature, vanilla deepslate kept in the middle), exposed diamond vein (custom feature, y -54 to -51), deep brown mushroom patches, biome spawn rules (no passive animals in desert, beach, river; no sheep or cows in swamp and jungles; horses in hills and snow). Follow-up (second PR): third-layer ore variants (8), swamp witch and fortress skeleton weights in code, mob caps 90/10, BTW CE strata textures with credit (ran: 17 JUnit, 11 GameTests). Not done: structure loot and block swaps, BTW surface features (wait for BTW blocks on `dev`). Needs a playtest in a generated world. Details: `docs/threads/port-worldgen.md`. Feature rows stay `todo` (tsv rows are per BTW block).

## Power port (thread `port-power`, branch `claude/project-thread-2nrg7e`)

Done on the branch (ran: `./gradlew build` 26 JUnit tests, `tools/run_gametests.sh` 21 GameTests passed, after merging `dev` at `942cb34`): axles (levels 0 to 3, whole-line recompute, 4th axle breaks), powered axle, gear box and redstone clutch (on 10 ticks, off 9, restart at 4), hand crank (48 ticks, breaks with 2 machines), the consumer interface (`MechanicalConsumer`, `MechPower`, `MechanicalConsumerBlock`, test block `mechanical_indicator`), wind mill, vertical wind mill and water wheel as entities (storm overpower after 600 ticks breaks the first machine at each axle end), BTW CE textures with credit. Rows flipped to `done`: axle, powered axle, gear box, clutch, hand crank, pulley, anchor, platform, rope block. Merged into `dev`: PR 14 (`892312f`), PR 20 (`62fcafa`). Second PR adds pulley, anchor, platform and rope block with a moving platform entity (ran on merged `dev` 3d04f0a: 72 JUnit, 68 GameTests passed). Not done: recipes, mill dyeing, the real machines (they implement the interface), playtest of models and rendering. Details: `docs/threads/port-power.md`.

## Cooking and heat machines port (thread `port-cooking`, branch `claude/project-thread-bs0vfj`)

Done on the branch (ran: `./gradlew build` 41 JUnit tests, `tools/run_gametests.sh` 47 GameTests passed, after merging `dev` at `892312f`; 26 of the GameTests are new): hibachi, bellows, stoked fire, loose brick and kiln, cauldron, crucible (27 slot vessels, fire factor 5 to 29, stoked mode, explosions, tipping when powered), BTW campfire (levels 0 to 3), brick oven (fuel reserve lit by hand, burn x8, cook 400 << shift x4), soulforge 4x4 grid menu, furnace burn time x2 for every furnace type. Bellows and vessels implement `MechanicalConsumer` from the power port. Rows flipped to `needs-playtest` in `docs/features/blocks.tsv`: Kiln, Soulforge, Hibachi, Cauldron, Bellows, Crucible, Campfire, Brick Oven. Recipes are wired to `BtcfRecipes` (PR 18) through `heat/recipe/HeatRecipes`. Not done: BTW CE textures (models use vanilla textures as placeholders), vanilla furnace cook time `400 << shift` (needs a mixin), anvil mould mask, unfired brick and cement, item renderers. Registry ids the block thread must not duplicate: hibachi, bellows, stoked_fire, loose_brick, kiln, cauldron, crucible, campfire, oven, soulforge. Details: `docs/threads/port-cooking.md`.
## Advancements, config, server pack (thread `port-advancements`, branch `claude/project-thread-uja04z`)

Merged into `dev` after `dev` was merged into the branch and build, 29 JUnit tests and 11 GameTests (8 earlier + 3 new) passed (ran); then merged `dev` again (power PR 14): 39 JUnit tests and 24 GameTests passed (ran). Delivers: `tools/gen_advancements.py` generating 155 advancements (150 BTW achievements in tabs 47/45/31/11/16 plus 5 tab roots), lang keys (prefix `advancements.btcf.`, shared lang file is merged, not overwritten), 7 item tags and `docs/advancement-events.md`; custom triggers `btcf:item_obtained` and `btcf:event` with BTW's prerequisite rule; hook API `BtcfAdvancementApi.fire(player, event, facts, stack)` for feature threads; Forge hooks for 5 events (item_obtained, equip_armor, entity_killed, player_death, dimension_travel); `BtcfConfig` with the 14 BTW options; `tools/build_server_pack.sh` (pack builds, Forge installs from its own installer, stops at the EULA); README rewrite. 148 achievement rows in `docs/features/achievements.tsv` are `wip` (not `done`: 32 of 37 event names still need a hook, and most item ids are not registered yet). Not tested: layout in the real advancement screen, a server boot with the mod (needs the EULA). Details: `docs/threads/port-advancements.md`.

## Recipe systems port (thread `port-recipes`, PR 18, branch `claude/project-thread-zgzria`; a duplicate branch `claude/port-recipes` was pushed by mistake and holds the same commits)

Done on the branch (ran, after merging `dev` at `26ceb2e`): `./gradlew build` 57 JUnit tests passed, `tools/run_gametests.sh` "All 39 required tests passed" (12 of them new, in `RecipeGameTests`). Delivers 12 custom recipe types (cauldron, stoked cauldron, crucible, stoked crucible, mill stone, loom, kiln, saw, turntable, piston packing, hopper filtering, soulforge, log chopping) plus the `btcf:conditional` wrapper, the lookup facade `BtcfRecipes` (one finder per BTW system, first match in BTW order), `tools/generate_recipes.py` (1,629 rows of `data/recipes` to 1,421 recipe files plus 202 `forge:false` switch-offs of vanilla recipes, `--check` runs in CI), the id tables in `tools/recipes/idmap.py`, `recipe_manifest.json` (every btcf id and tag the recipes name: 571 ids, 40 tags) and an optional JEI plugin (compiles, never opened in a client (unknown)). Only 38 of 870 vanilla-typed recipes load today because the rest name btcf items nobody registered yet; they switch on by themselves (conditions). Open: tag contents, id conventions to reconcile with the blocks/items thread, KnittingRecipe and FishingRodBaitingRecipe, wool colour averaging. Details: `docs/recipes.md`, `docs/threads/port-recipes.md`.

## Mobs and villagers port (thread `port-mobs`, branch `claude/project-thread-sxda4d`)

Merged into `dev` as PR 19 (merge commit `3f08cb5`, 2026-12-18 23:3x UTC) after `dev` was merged into the branch and `./gradlew build` (92 JUnit tests) and `tools/run_gametests.sh` (86 GameTests, 18 of them new here) passed (ran). Done on the branch: dire wolf, jungle spider (jungle biome modifier, leaf spawn rule), wolf to dire wolf infection, 38 attribute values on 23 vanilla mobs, 33 data-driven drop rules, animal hunger (hand and loose feeding, grazing, starvation, slowdown, hunger scaled drops), BTW villager (5 professions, 145 trades, levels 1 to 5, level-up trades, mandatory trades, 8-offer cap), vanilla villagers replaced on join. Trades with BTW items (103 of 213 concrete offers) and drops with BTW items stay inactive until the items port registers ids named `btcf:<snake_case BTW name>`. Not done: most AI behaviours, head drops, BTW textures, spawn weights of vanilla mobs (worldgen port). Needs a playtest of rendering and behaviour. Rows in `docs/features/classes.tsv`: `wip` and `ported-differently`, none `done`. Details: `docs/threads/port-mobs.md`.


## Mobs part 2 (thread `port-mobs`, branch `claude/mobs-part2`)

Hunger numbers replaced with the ones read from BTW's source (speed -25/-50 percent, starve damage 5 adult / 1 baby per tick for babies, food values 6400/1600 times species multiplier, graze gain 200 x multiplier, wolf eating rules). New: zombie and dire wolf barricade breaking (`btcf:zombie_barricades`), skeleton mounts spiders, dire wolf howl and shade seeking, graze goals, head drops, arcane scrolls on any death, BTW CE textures for dire wolf, jungle spider and four villager professions (CREDITS.md). Not done: squid possession, witch (spawn rule only, worldgen), zombie secondary attack, wolf howl and hunger-targeting behaviours, hunger skins, sounds. Needs a playtest. Details and test evidence: `docs/threads/port-mobs-2.md`.

## Running or not started

- M1 core rules (hardcore spawn, hunger/health/fat/gloom ladders, difficulty modes, commands): running, reads `data/player-systems.json`. Its branch was stacked on PR 2, so rebase or merge it onto `dev` (the package is now `btcf`). (per coordinator)
- E0 follow-up: the remap renamed classes only; 8 class, 57 field and 178 method ids stay intermediary. Not blocking, since readers use the Yarn mapping as a lookup.
- Open follow-ups from the reports: tag member extraction (`BTWTags`), E8 second pass, AI behaviour numbers, infernal enchanting rules, hopper and bellows tag lists, moving platform rules, E7 leftovers (death drops, brightness table, sleep), food values and armor weight belong to E4 data, mapping of BTW 1.6.4 ids to 1.20.1 registry names (decision for `docs/DECISIONS.md`), strata approach for worldgen (decision needed: surface-rule on y, or post-generation pass).

## Environments

Chat workspace (where day 1 was measured): 2 cores, 8 GB RAM, Ubuntu 24.04, Java 8, 17, 21 from apt. (ran)

Code Project cloud environment (per the Claude Code docs, not yet measured in a thread): Ubuntu 24.04, 4 vCPU, 16 GB RAM, 30 GB disk, OpenJDK 21 and Gradle preinstalled, setup script runs as root and is cached only if it finishes within about 5 minutes, foreground commands wait 2 minutes by default and up to 10. (read)

Measured by thread A in a cloud thread (PR 2, ran): 4 cores, 15 GB RAM. Java 8, 17 and 21 present (default `java` is 21); JDK 25 was missing and had to be installed by hand, because **ForgeGradle 7.0.42 runs its Mavenizer tool on JDK 25** besides needing JDK 8. `tools/setup-cloud-env.sh` now installs 8, 17 and 25 (unproven until a fresh session uses it). Force `JAVA_HOME` to 17 with the command in `CLAUDE.md`. Full build 3m 12s on 4 cores including first downloads; `tools/run_gametests.sh` about 30 s warm. Not known: whether the setup script was served from cache. Hosts added by the owner during wave 1: maven.minecraftforge.net, piston-meta, piston-data, launchermeta, libraries.minecraft.net, resources.download.minecraft.net, api.modrinth.com, cdn.modrinth.com, repo.legacyfabric.net, maven.legacyfabric.net, maven.fabricmc.net, meta.legacyfabric.net. Still blocked: api.foojay.io, maven.neoforged.net, files.minecraftforge.net, downloads.gradle.org.

Hosts reachable from the chat workspace (ran): maven.fabricmc.net, maven.minecraftforge.net, piston-meta.mojang.com, libraries.minecraft.net, api.modrinth.com, cdn.modrinth.com, repo.maven.apache.org, plugins.gradle.org, services.gradle.org, repo.legacyfabric.net, meta.legacyfabric.net, github.com. Blocked there (403): api.foojay.io, maven.neoforged.net, files.minecraftforge.net, api.curseforge.com. wiki.btwce.com was not fetchable. (ran)

## Smoke builds (chat workspace)

1. Fabric example mod, Minecraft 26.4, Java 25, Gradle 9.8.2, Loom 1.19.7: BUILD SUCCESSFUL in 1m 7s. (ran)
2. Forge 1.20.1-47.4.29 MDK, Java 17 toolchain, ForgeGradle 7, Gradle 9.8.2: MDK checksums match the published files (ran). First run failed because ForgeGradle needs a Java 8 and tried `api.foojay.io` (403). Fix: JDK 8 and 17 from apt plus `org.gradle.java.installations.paths` in `~/.gradle/gradle.properties` (`tools/setup-cloud-env.sh`). Second run: BUILD SUCCESSFUL in 5m 39s, class major 61. Zero tests exist in the MDK. (ran)
3. Not tried: `runServer`, `runClient`, GameTest, project-level `gradle.properties` instead of the home-folder file. (unknown)

## Data we have

- Names and counts from BTW CE 3.1.1: 513 block names, 230 item names, 154 lang achievement keys (150 registered, 148 distinct), 118 system strings, 14 crafting systems, 734 own classes (`docs/features/*.tsv`). (ran)
- Extracted data on draft branches (see the PR table): recipes 1,631 rows, 300 blocks, 206 items, 150 achievements, 40 machine entries, 31 mob records and 145 trades, world generation, and prose for 647 patched vanilla classes. (ran)
- Extraction pipeline: 734 `btw` classes plus 176 `api` classes decompile in about 15 s on 4 cores with no errors; the two patch files (6.2 MB, 6.0 MB) are gzip JSON bytecode patches, not text diffs (`docs/DATA_EXTRACTION.md`). The Yarn 1.6.4 mapping works as a name lookup for all 647 patched classes. (ran)
- Player systems (17 effects, 57 difficulty parameters, 5 modes) and the power network rules are now in data too (PR 9, PR 10). Still missing: tag members, 1.20.1 id mapping.

## Open items

1. Licence is decided: MIT for our code (coordinator's pick on the owner's "every permission"). Check the Forge licence before any release (unknown). No release is planned.
2. Mod id is decided: `btcf` (Decision 3 and 4).
3. Decisions needed before port threads: 1.20.1 id mapping for BTW and vanilla 1.6.4 names. Strata layers are decided (stone, deepslate, custom third block); the method (surface rule or post-pass) is the worldgen port thread's choice.
4. Headless tests: GameTest works (PR 2, 2 tests ran). Server boot needs the EULA, which automation must not accept. A data test can load `data/recipes/*.json` and assert the counts in `_completeness.json`.
5. Playtests need the owner's PC and a built jar. The CI workflow in PR 2 uploads the jar as an artifact (`btcf-jar`); do not commit jars.
6. PR 1's report says it created an unused personal cloud environment `NewMCmodpack1218`; the owner can delete it.

## Next

- Finish M1 (running), then M2 onward. Port threads branch from `dev` and merge back into `dev` (never `main`).
- Port milestones in order from `docs/FEATURES.md`, each starting from its data files: M1 core rules (E7, running), M2 Getting Started (blocks, items, recipes), M3 Iron Age, M4 Automation (machines, power), M5 End Game, M6 Extras, villagers, mobs, worldgen and the long tail, M7 polish.
- Fold the M1 report into this file when it lands. Keep the merge log current.
