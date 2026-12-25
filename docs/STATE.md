# STATE

Current state only. Last updated 2026-12-25 (final docs pass of the finish-everything order). History lives in `docs/STATE_LOG.md`. Tags: (ran) tested, (read) read from a file, (inferred) reasoning, (unknown) not checked.

## What this is

**Better Than Catfish** (`btcf`): Better Than Wolves re-made as new code for Minecraft 1.20.1 Forge 47.4.29, Java 17, so ordinary 1.20.1 mods run next to it. No compatibility bridge. Fabric comes later (not now). BTW CE 3.1.1 (CC BY 4.0) is the specification. Our code is MIT. Goal: a playable BTW Nightmare Mode (plus the M.E.A. add-on) pack with new tech paths (Tinkers, Create, Mekanism, Ice and Fire), then the owner shares it with the BTW community.

## Branches and rules in force

- `dev` is the integration branch. `main` stays at the old start state until the one-time `dev` to `main` merge of the 2026-12-25 finish order (item 8); after that, only after a playtest passes or when the owner says so. Only the coordinator merges `main`.
- The repo is **public** (since 2026-12-19; it stays public). Rules: `CLAUDE.md` (agents) and `docs/DECISIONS.md` Decision 6 (owner decisions after day 1).
- Threads branch from `dev`, merge into `dev` after build + GameTests + the `--check` tools pass, keep pushes few and big. Playtest zips only when the owner asks.
- Never: releases, Modrinth or CurseForge uploads, force-push, branch deletes, accepting the Minecraft EULA, other repos, contacting anyone, committing Minecraft, BTW or other mods' jars, Mojang assets or decompiled code.

## Where the code stands (ran unless noted)

- Tests on `dev`: `./gradlew build` 608 JUnit, `tools/run_gametests.sh` 1177 GameTests, four `--check` tools, all green.
- CI (`.github/workflows/build.yml`) runs on `dev`, `main`, `claude/**` and pull requests: `--check` tools, build, GameTests, then starts a real client with the built jar up to the title screen.
- Real mods: `REAL_MODS=all` (or `create`, `tinkers`, `mekanism`, `iaf`) loads Create 6.0.8, Mekanism, Tinkers' Construct and Ice and Fire CE 1.2.7 next to our mod in the headless server (`docs/threads/real-mods.md`). CI runs our mod alone.
- A production-style client (built jar, Forge 47.4.29, Linux virtual screen) reached a new world alone and with all four mods plus JEI (`docs/threads/client-look.md`, at dev `63f7c782`).
- Obtainability: `tools/check_obtainable.py` walks from an empty inventory and fails a full test run when a stage or an item loses its source (`docs/threads/obtainable.md`).
- Feature audit (`python3 -I tools/audit_features.py --check`): 2447 rows: 1930 done, 47 needs-playtest (looks and screens; `docs/PLAYTEST_CHECKS.md` also lists the Nightmare ones), 408 ported-differently, 62 skip, 0 wip, 0 missing. See `docs/GAPS.md`.
- Nightmare and M.E.A. (`docs/features/nightmare.tsv`, 130 rows): 113 done, 13 needs-playtest, 3 wip (nm013, nm084, nm116), 1 skip, 0 missing.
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
- Tech tree: Tinkers start to finish, no vanilla tools; Create replaces the BTW saw, mill, hopper, turntable and pulley power; Mekanism after the Wither; Ice and Fire dragons only after the Ender Dragon dies. Changes to tech tree balance or gates need the owner's OK; fixing something broken does not.
- Nightmare Mode and M.E.A. are both in scope and ship on in the pack (mod defaults stay off). Twins boss dropped. Glitch Creeper never kicks. M.E.A.: MIT per its `fabric.mod.json`, no LICENSE file, source read after the owner's OK, new code. The owner asked Pot_Tx for permission (GitHub issue, 2026-12-25); no public release of the pack until they answer.
- Playtest zips are built only when the owner asks. The owner cannot download `.jar` from chat; zips only.

## Finish-everything order (owner, 2026-12-25)

Items 1 to 6 are done (real mods, Nightmare and M.E.A. rows, Nightmare-only recipes, flaky tests and CI, bug hunt, docs). Item 7 (public history check) found no secrets or mod jars; copied Mojang textures and sounds were removed from `dev`, and git history was not rewritten. Item 8 (`dev` to `main`) and item 9 (playtest zip and change list) follow.

## Open

- Waiting on the owner (current default in brackets): M.E.A. dried End crystals (off); beds in the End as in Nightmare (no); zombie villager golden apple cure besides the soul urn (keep); invisible shadow blazes and splitting eclipsed slimes (keep); remove Tinkers' Eye of Ender cast (remove, not done: tech tree change); natural stone drops BTW rough stone, not only ores (after the next playtest); abandoned structures near spawn (later); hunger numbers where the wiki and the BTW CE source differ (source).
- Not ported: the `wip` rows of `nightmare.tsv`; Nightmare's Underworld (honey ball); the gaps in `docs/threads/obtainable.md`; vessel XP texture, fat player model and armor, modern bat model (`docs/GAPS.md`).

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
