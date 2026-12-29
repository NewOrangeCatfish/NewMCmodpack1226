# STATE

Current state only. Last updated 2026-12-29 (after PR 55 of this repo). History lives in `docs/STATE_LOG.md`. Tags: (ran) tested, (read) read from a file, (inferred) reasoning, (unknown) not checked.

## What this is

**Better Than Catfish** (`btcf`): Better Than Wolves re-made as new code for Minecraft 1.20.1 Forge 47.4.29, Java 17, so ordinary 1.20.1 mods run next to it. No compatibility bridge. Fabric comes later (not now). BTW CE 3.1.1 (CC BY 4.0) is the specification. Our code is MIT. Goal: a playable BTW Nightmare Mode (plus the M.E.A. add-on) pack with new tech paths (Tinkers, Create, Mekanism, Ice and Fire), then the owner shares it with the BTW community.

The repository also holds **OAT** (Optimizing All Things, `oat/`), a separate optimization mod of our own. It builds on its own and does not need btcf.

## Repository

- Since 2026-12-25 the project lives in `NewOrangeCatfish/NewMCmodpack1226` (public). It was made from `main` and `dev` of the old repository with the Mojang files and a private email address left out of the history. Every file on both branches was carried over, except four edited Minecraft textures that are our own drawings now (`tools/gen_own_art.py`).
- The old repository is `NewMCmodpack1218-old`, private, a backup: never push to it, and never push anything from a clone of it.
- **Old and new PR numbers overlap.** Numbers above 30 in older notes mean the old private repository. Numbers in notes written before 2026-12-25 mean the old one too.
- Commit ids in the docs were mapped to the new history. Playtest zip names (for example `9adc1278`, `e3aa8b48`) keep the old id they were built from.

## Branches and rules in force

- `dev` is the integration branch. `main` got the one-time merge of the 2026-12-25 finish order (PR 313, `3c4cdc0d`); from now on it moves only after a playtest passes or when the owner says so. Only the coordinator merges `main`.
- The repo is **public** (since 2026-12-19; it stays public). Rules: `CLAUDE.md` (agents) and `docs/DECISIONS.md` Decisions 6 and 8 (owner decisions after day 1).
- **At most 4 threads at once** for now (owner, 2026-12-27), and keep working.
- Threads branch from `dev`, merge into `dev` after build + GameTests + the `--check` tools pass, keep pushes few and big. Playtest zips only when the owner asks, and do not ask the owner about one.
- Never: releases, Modrinth or CurseForge uploads, force-push, branch deletes, accepting the Minecraft EULA, other repos, contacting anyone, committing Minecraft, BTW or other mods' jars, Mojang assets or decompiled code.

## Where the code stands (ran unless noted)

- Tests on `dev`: `./gradlew build` 645 JUnit, `tools/run_gametests.sh` 1324 GameTests, the `--check` tools, all green (CI on `638e5d2d`, the merge of PR 55). OAT has its own: `oat/tools/test.sh` (37 JUnit, 19 GameTests).
- `./gradlew build` also checks the release jar (`verifyJarLinks`, `tools/check_jar_links.py`): the jar renamer can rename one of our own methods and leave a caller behind, which only the real jar shows.
- CI (`.github/workflows/build.yml`) runs on `dev`, `main`, `claude/**` and pull requests: `--check` tools, btcf build and GameTests, OAT build and tests, then starts a real client with both built jars up to the title screen.
- Real mods: `REAL_MODS=all` (or `create`, `tinkers`, `mekanism`, `iaf`) loads Create 6.0.8, Mekanism (with Generators), Tinkers' Construct and Ice and Fire CE 1.2.7 next to our mod in the headless server (`docs/threads/real-mods.md`). `WITH_OAT=1` adds OAT. CI runs without the other mods.
- A production-style client (built jar, Forge 47.4.29, Linux virtual screen) reached a new world alone and with all four mods plus JEI (`docs/threads/client-look.md`, at dev `d02b52fe`; again with the recipes and the End trial on 2026-12-28, `jei-check.md`, `end-dragons.md`; `tools/client_shots/prod.py`).
- Two real clients in one world (one opens to LAN, one joins) work, alone and with OAT and the four mods (`docs/threads/multiplayer.md`, `bug-hunt-7.md`, `bug-hunt-9.md`; `tools/client_shots/multiplayer.sh`). A dedicated server, real network lag and three or more players are untested.
- Obtainability: `tools/check_obtainable.py` walks from an empty inventory and fails a full test run when a stage or an item loses its source (`docs/threads/obtainable.md`).
- Feature audit (`python3 -I tools/audit_features.py --check`): 2447 rows: 1977 done, 0 needs-playtest, 408 ported-differently, 62 skip, 0 wip, 0 missing. See `docs/GAPS.md`. With Nightmare's table: 2577 rows, 2105 done, 1 needs-playtest, 408 ported-differently, 63 skip, 0 wip, 0 missing. A `done` row for a look can rest on a screenshot from the cloud client, which says nothing about sound, feel or frame rate. `docs/PLAYTEST_CHECKS.md` lists what a person still has to check: nm116, four feel checks on `done` rows, sound and movement, and the real-PC list.
- Nightmare and M.E.A. (`docs/features/nightmare.tsv`, 130 rows): 128 done, 1 needs-playtest (nm116), 1 skip (nm042, the Twins), 0 wip, 0 missing.
- Beyond the tables: Nightmare's unreleased Underworld (dimension, biomes, structures, mobs, Void Squid, Awakened Wither, ores, sanity, fear meter, 7 advancements; `docs/threads/underworld.md`, `port-last-features.md`; only with Nightmare on, not played), BTW's abandoned structures and village fields, zombie villages, dragon bone blades, Create stress on BTW machines, Mekanism Generators, seared bricks in the brick oven.
- Advancements: 150 BTW achievements in 5 tabs, 116 Nightmare advancements (`btcf_nightmare`, 7 of them the Underworld's), tech tree tab entries.
- Not played by a person since the owner's test of 2026-12-20. Feel, sounds, the Windows installer and frame rate are unchecked (unknown). Looks and two-player play were checked only on the cloud machine.

## New since 2026-12-25 (PRs 1 to 55, all on `dev`, in no playtest zip)

- **Mob limit (PR 26).** Nightmare: 100 hostile mobs, 130 while a Blood Moon or a solar eclipse is on. It no longer rises by world stage. Without Nightmare: 90. Monsters now really can stand on glass, leaves and slabs and in bright places during those two events.
- **Freezes and crashes** (`docs/threads/lag-freezes.md`): the silverfish split no longer multiplies without end (it crashed the server); diamond and emerald piles no longer freeze the game (temples are searched to about 2,000 blocks); random respawn chunks are made in the background.
- **Play fixes** (`docs/threads/bug-hunt-4.md`, `fat-hunger-bar.md`): boss drops survive blasts, mill stone and brick oven keep their progress, statuses stay after a portal, the hunger bar shows body fat in BTW's finer steps, and the fat levels limit swimming and climbing.
- **btcf's own slow spots** made cheaper with the same behaviour (`docs/threads/slow-spots.md`).
- **Respawns** (PRs 34, 35, 44, 47, 48): a click on Respawn before the new place is ready waits on the death screen (20 seconds at most) instead of freezing the game, and superflat worlds no longer always respawn at the world spawn. PR 34's wait never worked in a real game: the dead body, and our data with it, is removed just as the button unlocks, so nearly every quick click froze the world for 1 to 5 s. Fixed in PR 44 (`docs/threads/respawn-client.md`). PR 47 gave the same wait to a player who respawns beside one who was just cast out (that froze both for 2 to 7 s; `untested-checks.md`). PR 48 makes only one place at death (`bug-hunt-8.md`). On the cloud machine now, one player is in the world 0.6 s after the click (median, 2.2 worst), and two who die at once are on the death screen about 5 s (6 rounds). The longest stops measured are 0.1 to 0.2 s. A real PC is untested. The world spawn respawns of the long stress test were the test's own stand-in players.
- **Guide book:** a "Mobs and farms" tab.
- **Mekanism multiblocks** are all tested in GameTests (`docs/threads/bug-hunt-5.md`).
- **Playtest pack:** it now holds OAT next to btcf (PR 32).
- **Last missing Nightmare features** (PR 37, `docs/threads/port-last-features.md`; all only with Nightmare on unless said): the remaining recipe and villager trade changes, fear meter, hunger bar twitch, the Underworld advancements, the squid-on-head view lock, plate armour durability, locator waits. As in the source, the diamond pile, loom and wool helmet, chestplate and leggings can no longer be crafted. In every world, a player is now told their own passengers (so a squid on the head is drawn), and the farmer and librarian no longer buy each other's goods.
- **Five Nightmare gate changes** (PR 46, the owner's yes, Decision 9; only with Nightmare on): diamond armour is made only from refined diamonds (tools also get that recipe and keep the plain one); four sticks around any planks give 2 gears; a mined obsidian block can be crafted into 4 shards; the mill stone or Create's millstone turns netherrack into 8 ground netherrack, and 8 craft back; the librarian sells the Eye of Ender for a corpse eye and Blood Orbs. `check_obtainable` still reaches every milestone with and without the other mods.
- **Donkey egg** (PR 45, `docs/threads/donkey-egg.md`): once a donkey has been in the End, the next Ender Dragon kill lays one extra dragon egg (2 on a first kill). Once per world.
- **One answer per crafting grid** (PR 49, `docs/threads/recipe-clashes.md`): no two crafting or Soulforge recipes share a grid with different results, with or without the other mods; a GameTest fails on a new clash. BTW's pattern stays and the other recipe moves (spruce, birch and jungle trapdoors and buttons, some vanilla stairs, walls and chiseled blocks, a few mod nuggets and casts; the table is in the report). Also removed: a recipe that turned 1 rope into 9. "Bring Home the Beacon" now asks for BTW's beacon.
- **Multiplayer** (PR 38): food taken off a campfire no longer stays drawn.
- **Looks checked in the real client** (PR 39, `docs/threads/looks-check.md`): 60 rows are now `done`. Fixed what differed from BTW: platforms dropping riders, a water wheel turning backwards on one axle, the windmill frame, the campfire spit (food now needs a pointed stick as a spit first), placed tools and basket contents, the anchor, missing candle, mill stone, saw and mining charge effects, the eclipse and Blood Moon sky, thunder in Dark Stormy Night, and the real time clock. Packet protocol is now 8.
- **Eclipse mob skins** (PR 40): made at run time by recolouring the game's own textures, so no Mojang art is stored. Zombie villagers keep their normal skin. The fat player model was seen in the client.
- **Bug hunt 7** (PR 41, `docs/threads/bug-hunt-7.md`): a squid or view lock left over after a respawn, the eclipse sky carried into the next world, the squid tentacle's skin, the campfire again.
- **Second long stress test** (PR 42, `docs/threads/soak-2.md`): 15 in-game days with all mods and OAT, no crash, leak or fault of ours. One player: 10 to 14 ms a tick on the surface, 21 to 22 in the dragon fight and in the Nether. Five or six stand-ins spread out: up to 51 ms on average (a tick has 50). No game code changed.
- **Recipes in JEI and the crafting table** (PR 51, `docs/threads/jei-check.md`): in the real client with all four mods, every crafting recipe JEI lists was laid out as drawn; only 11 of Tinkers' display-only entries differ. The new Nightmare recipes show, and the librarian's Eye of Ender trade screen was looked at. Fixed: oak gate, trapdoor and boat pictures that cycled through other woods; BTW's and vanilla's deepslate stairs on one grid (vanilla's two are off, and the clash test compares counts now); wool blocks all shown white; wool pieces and clothes drawn grey; switched-off difficulty recipes shown.
- **End trial start crash** (PR 52): every release jar built since 2026-12-25 crashes (`NoSuchMethodError: DriedCrystal.is`) when the End trial begins, and when an End crystal is hit under emperor rules. That includes playtest zip `9adc1278` and `main` (checked: the zip's jar has the broken call). Fixed on `dev`; `verifyJarLinks` now fails the build on this kind of break.
- **End trial dragons** (PR 53, `docs/threads/end-dragons.md`): Ice and Fire dropped them over the void under the island, where they stayed and the fight could not be finished. A falling dragon now flies again, and one nobody can see under the island is brought back (heights and the 6 s wait are our own, inferred). The real client has played the trial through to the Ender Dragon's death with a script and protective effects; no person has.
- **End trial with two players** (PR 55, `docs/threads/bug-hunt-9.md`): two real clients with Ice and Fire played it with a script (deaths, reload, both leaving, XP shares, donkey egg); bosses were killed by `/damage`. Fixed: in the dark End (Nightmare, no Night Vision) only the first boss bar was drawn, with no name (the Blood Moon tint had the same fault), and a dragon attack still being announced at world close could go off in the next world opened.
- **OAT**, below.

## OAT: our optimization mod

Approved by the owner on 2026-12-27 as a mod of its own. New code from ideas, no code copied from other mods. How to build, test, measure and add a fix: `oat/README.md`. Every fix has a switch in `config/oat.properties` and turns off when a mod that already does its job is installed. F8 shows a meter, Shift+F8 records a minute, `/oat tick`, `/oat switches`, `/oathiding`.

It changes nothing about play except `world.spawnrange` (and `mobs.farthink`: far, calm mobs notice other mobs a little later).

Measured on a 4-core cloud machine with no graphics card, full pack, Nightmare on, view distance 12. A tick has 50 ms. Each part's report is `docs/threads/oat-<part>.md`.

| Part | Switches | Result (ran) |
|---|---|---|
| Base | `base.meter` | meter, `/oat` commands, measuring runs (`oat/tools/bench.py`) |
| Mobs | `mobs.search`, `mobs.collide`, `mobs.farthink` | server tick about 7 to 8% shorter with 240 mobs loaded; some runs overlap |
| World | `world.spawnrange`, `world.unload`, `world.savescan` | see "Spawn circle" below; `unload` and `savescan` show no difference alone |
| Memory | `memory.*` (6) | title screen 866 → 525 MB, about 300 MB less in a world, start about 3 s sooner |
| Start time | `startup.models`, `startup.stitcher` | start 1.3 s sooner (about 6%); the plan's 3 s was not reached |
| Drawing | `drawing.textures`, `rebuild`, `frames`, `options`, `itemquads`, `itemsort` | frame rate **not measured**. In a Create test base, 29 to 44% fewer samples writing items and 55 to 75% fewer sorting them |
| Hiding | `hiding.entities`, `blockentities`, `machines`, `dragons`, `watch` | software graphics only: a frame with 300 things behind a wall 45 → 30 ms; pictures on and off are identical |
| Create items | `create.vaultsearch` | only filtered funnels and chutes searching big storage: their tick time about a third less; the whole tick unchanged |
| Create machines | `create.behaviours` | in a factory test base, machine (block entity) ticking about 10% shorter (0.80 of 8.29 ms); the whole tick not clearly different |
| Mekanism | `mekanism.sleepwalls` | tick in a Mekanism test base 23 to 24% shorter |
| Tinkers | none | nothing built: 16 working smelteries cost about 0.7 ms a tick |

The same work also made btcf's own machines cheaper, with no switch: the sorted recipe list is kept and an empty machine does not search (about 8% less new memory per tick in that scene; `docs/threads/oat-create-machines.md`).

**Spawn circle.** `world.spawnrange` spawns non-persistent mobs within 6 chunks of a player, not 8; they vanish at 96 blocks, not 128. The owner keeps the full mob limit (100, or 130) in the smaller circle, so about twice as many monsters are near the player. **That used up most of the speed gain:**

| Scene (tick, average ms) | 8 chunks | 6 chunks, full limit (in use) | Monsters within 64 blocks |
|---|---|---|---|
| Normal night, limit 100 (4 runs) | 11.4 | 10.4 (the ranges overlap) | 17 → 39 |
| Blood Moon, limit 130 (3 runs) | 12.0 | 13.0 (worst single tick 45) | 30 → 67 |
| Flying through new chunks | no difference shown | no difference shown | |

The first combined run (`docs/threads/oat-combined.md`: tick 28% shorter in normal play, 21% flying) was taken while the mob limit was still cut down to fit the circle. **Do not quote those two gains**; all parts together were not re-measured after PR 26 (unknown). A mob farm whose waiting spot is more than 96 blocks from the kill area stops working.

Not tested: a real PC, frame rate, a dedicated server (needs the EULA), more than two players, the Nether and End in a measuring scene, Embeddium, shaders, and the mods that switch a fix off.

## Map of the code

- Mod code `src/main/java/io/github/neworangecatfish/btcf/`; pure rules in `core/` with JUnit tests; GameTests in `gametest/`; data in `src/main/resources/data/btcf/`; extracted BTW facts in `data/*.json` (names, numbers, rules, no code).
- OAT: `oat/` (own Gradle build, `./gradlew -p oat build`; tools in `oat/tools/`).
- Generators (never edit their output by hand; each has `--check`): `tools/generate_recipes.py`, `tools/gen_registry.py`, `tools/gen_advancements.py`, `tools/gen_nightmare_advancements.py`, `tools/audit_features.py`. Hand-written recipes go in `data/recipes_extra/btcf/`. Hand-written real-PC checks go in `docs/playtest-real-pc.md`.
- Client checks: `tools/client_shots/boot_check.py` (start check), `tools/client_shots/run.sh` (screenshots), `tools/client_shots/multiplayer.sh` (two clients), `oat/tools/bench.py --look`, `hiding_check.py`, `items_check.py`.
- Systems by doc: power `docs/power-rules.md`; recipes `docs/recipes.md`; mixins `docs/MIXINS.md`; End fight `docs/END_FIGHT.md`; Nightmare `docs/NIGHTMARE.md`, `docs/NIGHTMARE_DATA.md`, `docs/nightmare-advancements.md`; tech tree `docs/MODPACK_TECH_TREE.md`, `docs/TINKERS_JAVA.md`; wood and 1.20 block rules `docs/POST_1_6_AUDIT.md`; advancement events `docs/advancement-events.md`; player guide `docs/guide/`; credits `CREDITS.md`, `docs/LICENSES.md`, `docs/assets-register.tsv`.
- Per-thread reports: `docs/threads/<id>.md`. Full history: `docs/STATE_LOG.md`.

## Owner decisions that shape the work (full list in `docs/DECISIONS.md`)

- Names: mod "Better Than Catfish", id `btcf`; the optimization mod is OAT, id `oat`. Licence MIT, BTW CE assets reused with credit.
- Strata: stone, vanilla deepslate, custom third block. Hand-dug clay = 1 clay + 4 dirt piles. Speed-ups over BTW are on purpose (growth, furnace, trades, brick).
- Tech tree: Tinkers start to finish, no vanilla tools; with Create the BTW saw and mill stone recipes are off, and Create shafts drive BTW machines, which use Create's stress; Mekanism after the Wither, with Generators and the easy generators off; Ice and Fire dragons only after the Ender Dragon dies; an iron pickaxe before the Nether through the Tinkers melter. Changes to tech tree balance or gates need the owner's OK; fixing something broken does not.
- Nightmare Mode and M.E.A. are both in scope and ship on in the pack (mod defaults stay off). Twins boss dropped. Glitch Creeper never kicks. M.E.A.: MIT per its `fabric.mod.json`, no LICENSE file, source read after the owner's OK, new code. Pot_Tx agreed on 2026-12-25 ([issue 17](https://github.com/BTW-Community/Mobs-Enhancement-Addon/issues/17)) to public sharing with credit and a link to [M.E.A.](https://github.com/BTW-Community/Mobs-Enhancement-Addon), and said a LICENSE file (MIT) is coming. A release still needs the owner to ask.
- Nightmare gates (2026-12-28): all five recipe changes that move mod gates are in (Decision 9).
- Speed work (2026-12-27): a better experience beats a few percent of speed, so 100 mobs and 130 in a Blood Moon or eclipse in the 6 chunk circle. Machines must not work faster, only cost less server time.
- Playtest zips are built only when the owner asks. The owner cannot download `.jar` from chat; zips only.

## Open

**Before the next playtest zip**
- Zip `9adc1278`, the newest one built, crashes when the End trial begins (PR 52). Do not use it for the dragon fight.
- `tools/modpack/build_modpack_zip.sh` now puts OAT in the pack next to btcf, and the installer replaces both on an update. (ran) The script, the installer under PowerShell 7 on Linux (Forge's own install step skipped) and a client start to the title screen with the installed mods; no zip was handed out. Not run on Windows.
- The real-PC checks in `docs/PLAYTEST_CHECKS.md`, including the F3 screenshot, wait until the owner is at the PC.

**Waiting on the owner (default in brackets)**
- Create's saw also cutting stone (keep).

**Not done**
- First picks nobody has played: stress impacts, dragon blade stats, trial dragon XP, and when a mob counts as far in `mobs.farthink` (`docs/threads/oat-mobs.md`).
- Underworld titanium and tungsten gear and the honey ball (the source cannot make them either); the gaps in `docs/threads/obtainable.md`.
- Not ported because the mod has no such block: custom wicker basket (so BTW's basket and bark box recipes stay), blood saw, crude obsidian, the server-only sign recipe.
- Nobody has looked at the hunger bar twitch or, apart from the Eye of Ender one, the changed trade screens in a client. The vanilla recipe book was not looked at. On a joined server JEI assumes the default difficulty (the server does not send its own).
- The End trial is unplayed by a person, so how hard it is is unknown. Three or more players and a dedicated server are untested.
- Seen in the two-player trial and left as choices: dragon health is set when they appear (a player who joins later fights one-player dragons); XP is shared by the players alive in the End at each death, and with nobody alive that dragon's XP is lost. `bug-hunt-9.md` also says no advancement listens to `elemental_trio_slain`: that is wrong, the tech tree pack's "The Elements Fall" does (`techtree/pack/btcf_techtree`, GameTest `eachDragonPaysXpOnceAndTheThirdEarnsTheAdvancement`).
- BTW's rope coil block is not in the mod. With Tinkers, its own vanilla daylight detector recipe is a second way to get one (no grid is shared).
- Optimization ideas looked at and not built: a path-finding cache (not worth it in an open scene; walled bases and farms unmeasured) and saving chunks off the server thread (21% of server samples while flying, risky for saves). The rest showed too little (`docs/threads/oat-combined.md`).
- Respawn waits not covered: a bed or anchor respawn is not held, and a second player who joins beside the first with `initialSpawnIsHardcore` on (off by default) is not waited for. Untested: a slower or real PC, a dedicated server, three or more players.
- Long test stalls: the first run's 25 s tick (`docs/threads/soak.md`) did not come back; the second saw one 5 s gap after a reload and one 1.7 s tick, both unexplained. The 1 to 2 s gap after a quick click (`soak-2.md`) was most likely the respawn fault fixed in PR 44 (inferred: the stress test was not run again).

## Toolchain (verified in the cloud workspace)

- Forge 1.20.1-47.4.29, ForgeGradle 7.0.42, Gradle 9.8.2, Java 17 toolchain. ForgeGradle also needs a JDK 8 and a JDK 25 (it runs its Mavenizer tool on 25); `tools/setup-cloud-env.sh` installs them (`api.foojay.io` is blocked). If it cannot find them, put `org.gradle.java.installations.paths` in `gradle.properties`.
- Build: `JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 PATH=/usr/lib/jvm/java-17-openjdk-amd64/bin:$PATH ./gradlew build --no-daemon`. Headless GameTests: `tools/run_gametests.sh` (fails on 0 tests, needs no EULA; it clears `run/world`, plain `runGameTestServer` on an old world gives bogus failures).
- Merge routine: `git fetch origin dev && git merge origin/dev`, build, GameTests, the four `--check` tools (`audit_features.py`, `generate_recipes.py`, `gen_advancements.py`, `gen_nightmare_advancements.py`), push once, PR into `dev`. When OAT or anything it patches changed: also `oat/tools/test.sh` and `WITH_OAT=1 REAL_MODS=all tools/run_gametests.sh`.
- If Maven Central answers 404 through the proxy, delete `~/.gradle/caches/modules-2/metadata-*` and retry, or point `mavenCentral` at `maven-central.storage-download.googleapis.com` in `~/.gradle/init.d`.
- BTW data: `tools/decompile_btw.sh`, see `docs/DATA_EXTRACTION.md`. `work/` is gitignored and never committed.

## GameTest rules (cost the project many flaky runs)

- Every new GameTest sets its own `batch`; the default batch of about 100 tests shifts timing for others.
- The test world is flat with a fixed seed. Lay your own floor and walls when a mob walks or jumps; load chunks before placing outside the test area.
- Tests in one batch share `NightmareState.force*` and `MeaState.force*`: one forcing test per batch, use `NightmareToggles.forceModes`, never force `NightmareState` globally.
- Never add a real Wither without restoring the world flag (`WitherFlag`); never leave a test player online.
- Mock players (`makeMockPlayer`) are creative and not in `level.players()`; pass them to helpers directly. `floor(entity.getY())` of a resting mob can be 0.99999. Filter entity counts to what the test added. Run `tools/run_gametests.sh` as its own command.

## Evidence-tag rule

A feature row flips to `done` only after a headless test or server boot passed. A run that ran 0 tests is failed. Anything that needs a human in a client is `needs-playtest`.
