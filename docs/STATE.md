# STATE

Current state only. Last updated 2026-12-25 (move to the clean repository). History lives in `docs/STATE_LOG.md`. Tags: (ran) tested, (read) read from a file, (inferred) reasoning, (unknown) not checked.

## What this is

**Better Than Catfish** (`btcf`): Better Than Wolves re-made as new code for Minecraft 1.20.1 Forge 47.4.29, Java 17, so ordinary 1.20.1 mods run next to it. No compatibility bridge. Fabric comes later (not now). BTW CE 3.1.1 (CC BY 4.0) is the specification. Our code is MIT. Goal: a playable BTW Nightmare Mode (plus the M.E.A. add-on) pack with new tech paths (Tinkers, Create, Mekanism, Ice and Fire), then the owner shares it with the BTW community.

## Repository

- Since 2026-12-25 the project lives in `NewOrangeCatfish/NewMCmodpack1226` (public). It was made from `main` and `dev` of the old repository with the Mojang files and a private email address left out of the history. Every file on both branches was carried over, except four edited Minecraft textures that are our own drawings now (`tools/gen_own_art.py`).
- The old repository is `NewMCmodpack1218-old`, private, a backup: never push to it, and never push anything from a clone of it.
- **PR numbers in these docs up to 342 mean pull requests in the old private repository.** Numbering starts again at 1 here.
- Commit ids in the docs were mapped to the new history. Playtest zip names (for example `9adc1278`, `e3aa8b48`) keep the old id they were built from.

## Branches and rules in force

- `dev` is the integration branch. `main` got the one-time merge of the 2026-12-25 finish order (PR 313, `3c4cdc0d`); from now on it moves only after a playtest passes or when the owner says so. Only the coordinator merges `main`.
- The repo is **public** (since 2026-12-19; it stays public). Rules: `CLAUDE.md` (agents) and `docs/DECISIONS.md` Decision 6 (owner decisions after day 1).
- Threads branch from `dev`, merge into `dev` after build + GameTests + the `--check` tools pass, keep pushes few and big. Playtest zips only when the owner asks.
- Never: releases, Modrinth or CurseForge uploads, force-push, branch deletes, accepting the Minecraft EULA, other repos, contacting anyone, committing Minecraft, BTW or other mods' jars, Mojang assets or decompiled code.

## Where the code stands (ran unless noted)

- Tests on `dev`: `./gradlew build` 628 JUnit, `tools/run_gametests.sh` 1272 GameTests, the `--check` tools, all green.
- CI (`.github/workflows/build.yml`) runs on `dev`, `main`, `claude/**` and pull requests: `--check` tools, build, GameTests, then starts a real client with the built jar up to the title screen.
- Real mods: `REAL_MODS=all` (or `create`, `tinkers`, `mekanism`, `iaf`) loads Create 6.0.8, Mekanism (with Generators), Tinkers' Construct and Ice and Fire CE 1.2.7 next to our mod in the headless server (`docs/threads/real-mods.md`). CI runs our mod alone.
- A production-style client (built jar, Forge 47.4.29, Linux virtual screen) reached a new world alone and with all four mods plus JEI (`docs/threads/client-look.md`, at dev `d02b52fe`).
- Obtainability: `tools/check_obtainable.py` walks from an empty inventory and fails a full test run when a stage or an item loses its source (`docs/threads/obtainable.md`).
- Feature audit (`python3 -I tools/audit_features.py --check`): 2447 rows: 1930 done, 47 needs-playtest (looks and screens; `docs/PLAYTEST_CHECKS.md` also lists the Nightmare ones), 408 ported-differently, 62 skip, 0 wip, 0 missing. See `docs/GAPS.md`. With Nightmare's table: 2577 rows, 2043 done, 62 needs-playtest, 408 ported-differently, 63 skip, 1 wip, 0 missing.
- Nightmare and M.E.A. (`docs/features/nightmare.tsv`, 130 rows): 113 done, 15 needs-playtest, 1 wip (nm116), 1 skip, 0 missing.
- Beyond the tables, since PR 313: Nightmare's unreleased Underworld (dimension, biomes, structures, mobs, Void Squid, Awakened Wither, ores, sanity; `docs/threads/underworld.md`; only with Nightmare on, not played), BTW's abandoned structures and village fields, zombie villages, dragon bone blades, Create stress on BTW machines, Mekanism Generators, seared bricks in the brick oven.
- Advancements: 150 BTW achievements in 5 tabs, 109 Nightmare advancements (`btcf_nightmare`), tech tree tab entries.
- Not played by a person since the owner's test of 2026-12-20. Feel, sounds, multiplayer, Windows installer and most looks are unchecked (unknown).

## Map of the code

- Mod code `src/main/java/io/github/neworangecatfish/btcf/`; pure rules in `core/` with JUnit tests; GameTests in `gametest/`; data in `src/main/resources/data/btcf/`; extracted BTW facts in `data/*.json` (names, numbers, rules, no code).
- Generators (never edit their output by hand; each has `--check`): `tools/generate_recipes.py`, `tools/gen_registry.py`, `tools/gen_advancements.py`, `tools/gen_nightmare_advancements.py`, `tools/audit_features.py`. Hand-written recipes go in `data/recipes_extra/btcf/`.
- Client checks: `tools/client_shots/boot_check.py` (start check), `tools/client_shots/run.sh` (screenshots).
- Systems by doc: power `docs/power-rules.md`; recipes `docs/recipes.md`; mixins `docs/MIXINS.md`; End fight `docs/END_FIGHT.md`; Nightmare `docs/NIGHTMARE.md`, `docs/NIGHTMARE_DATA.md`, `docs/nightmare-advancements.md`; tech tree `docs/MODPACK_TECH_TREE.md`, `docs/TINKERS_JAVA.md`; wood and 1.20 block rules `docs/POST_1_6_AUDIT.md`; advancement events `docs/advancement-events.md`; player guide `docs/guide/`; credits `CREDITS.md`, `docs/LICENSES.md`, `docs/assets-register.tsv`.
- Per-thread reports: `docs/threads/<id>.md`. Full history: `docs/STATE_LOG.md`.

## Owner decisions that shape the work (full list in `docs/DECISIONS.md`)

- Names: mod "Better Than Catfish", id `btcf`. Licence MIT, BTW CE assets reused with credit.
- Strata: stone, vanilla deepslate, custom third block. Hand-dug clay = 1 clay + 4 dirt piles. Speed-ups over BTW are on purpose (growth, furnace, trades, brick).
- Tech tree: Tinkers start to finish, no vanilla tools; with Create the BTW saw and mill stone recipes are off, and Create shafts drive BTW machines, which use Create's stress; Mekanism after the Wither, with Generators and the easy generators off; Ice and Fire dragons only after the Ender Dragon dies; an iron pickaxe before the Nether through the Tinkers melter. Changes to tech tree balance or gates need the owner's OK; fixing something broken does not.
- Nightmare Mode and M.E.A. are both in scope and ship on in the pack (mod defaults stay off). Twins boss dropped. Glitch Creeper never kicks. M.E.A.: MIT per its `fabric.mod.json`, no LICENSE file, source read after the owner's OK, new code. Pot_Tx agreed on 2026-12-25 ([issue 17](https://github.com/BTW-Community/Mobs-Enhancement-Addon/issues/17)) to public sharing with credit and a link to [M.E.A.](https://github.com/BTW-Community/Mobs-Enhancement-Addon), and said a LICENSE file (MIT) is coming. A release still needs the owner to ask.
- Playtest zips are built only when the owner asks. The owner cannot download `.jar` from chat; zips only.

## Finish-everything order (owner, 2026-12-25)

All nine items are done: real mods, Nightmare and M.E.A. rows, Nightmare-only recipes, flaky tests and CI, bug hunt, docs, public history check, `dev` to `main`, and the playtest zip from that merge (named `9adc1278`). Everything after that commit is on `dev` only and is in no zip.

## Open

- Waiting on the owner (default in brackets): Create's saw also cutting stone (keep).
- First picks nobody has played: stress impacts, dragon blade stats, trial dragon XP.
- Not ported: nm116 (`nightmare.tsv`); Underworld titanium and tungsten gear (the source cannot make it either), its advancements and fear meter; the honey ball; the gaps in `docs/threads/obtainable.md`; vessel XP texture, fat player model and armor, modern bat model (`docs/GAPS.md`).
- Stress test (11.5 in-game days, all four mods, `docs/threads/soak.md`): no crash; three faults fixed. Still noticeable: a respawn freeze of up to 2.6 s; the server tick is at its 50 ms limit after the dragons (the End fix was not re-measured); every respawn in that test world fell back to the world spawn (cause not checked).

## Toolchain (verified in the cloud workspace)

- Forge 1.20.1-47.4.29, ForgeGradle 7.0.42, Gradle 9.8.2, Java 17 toolchain. ForgeGradle also needs a JDK 8 and a JDK 25 (it runs its Mavenizer tool on 25); `tools/setup-cloud-env.sh` installs them (`api.foojay.io` is blocked). If it cannot find them, put `org.gradle.java.installations.paths` in `gradle.properties`.
- Build: `JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 PATH=/usr/lib/jvm/java-17-openjdk-amd64/bin:$PATH ./gradlew build --no-daemon`. Headless GameTests: `tools/run_gametests.sh` (fails on 0 tests, needs no EULA; it clears `run/world`, plain `runGameTestServer` on an old world gives bogus failures).
- Merge routine: `git fetch origin dev && git merge origin/dev`, build, GameTests, the four `--check` tools (`audit_features.py`, `generate_recipes.py`, `gen_advancements.py`, `gen_nightmare_advancements.py`), push once, PR into `dev`.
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
