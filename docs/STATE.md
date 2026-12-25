# STATE

Current state only. Last updated 2026-12-25 (docs clean-up thread). History lives in `docs/STATE_LOG.md`. Tags: (ran) tested, (read) read from a file, (inferred) reasoning, (unknown) not checked.

Numbers marked "last measured" were taken by threads on 2026-12-20 and are refreshed in the final docs pass of each wave.

## What this is

**Better Than Catfish** (`btcf`): Better Than Wolves re-made as new code for Minecraft 1.20.1 Forge 47.4.29, Java 17, so ordinary 1.20.1 mods run next to it. No compatibility bridge. Fabric comes later (not now). BTW CE 3.1.1 (CC BY 4.0) is the specification. Our code is MIT. Goal: a playable BTW Nightmare Mode (plus the M.E.A. add-on) pack with new tech paths (Tinkers, Create, Mekanism, Ice and Fire), then the owner shares it with the BTW community.

## Branches and rules in force

- `main` was `fe2bfb3` for the whole build-out. `dev` is the integration branch: about 1,000 commits ahead of it, pull requests 1 to 266 merged into it (ran, `git log`). The one-time `dev` to `main` merge is item 8 of the owner's 2026-12-25 finish order; it only happens when the other items are green.
- The repo is **public** (owner made it public on 2026-12-19; it stays public). GitHub Actions are free again. Rules: `CLAUDE.md` (agents) and `docs/DECISIONS.md` Decision 6 (owner decisions after day 1).
- Threads branch from `dev`, merge into `dev` after build + GameTests + the `--check` tools pass, keep pushes few and big. The coordinator merges `dev` into `main` only after a playtest passes (and once now). Playtest zips only when the owner asks.
- Never: releases, Modrinth or CurseForge uploads, force-push, branch deletes, accepting the Minecraft EULA, other repos, contacting anyone, committing Minecraft, BTW or other mods' jars, Mojang assets or decompiled code.

## Where the code stands (ran unless noted)

- Last measured on `dev` (2026-12-20, Slow Tinkers smeltery thread): `./gradlew build` 542 JUnit, `tools/run_gametests.sh` 916 GameTests, all green on a rerun. A few timing tests flake on the first run; causes and fixes are in `docs/OVERNIGHT_SUMMARY.md` section 5. The flaky-test thread is working on them.
- Feature audit (`python3 -I tools/audit_features.py --check` passes): 2447 rows over all tables: 1629 done, 347 needs-playtest, 0 wip, 0 missing, 407 ported-differently, 64 skip. See `docs/GAPS.md`.
- Nightmare and M.E.A. (`docs/features/nightmare.tsv`, 130 rows, last counted 2026-12-25 before the mob-rows thread): 2 done, 4 needs-playtest, 106 wip, 17 missing, 1 skip. This table is not part of the audit above; the mob-rows thread is working it.
- Advancements: 150 BTW achievements in 5 tabs, 109 Nightmare advancements (`btcf_nightmare`), tech tree tab entries. Generators: `tools/gen_advancements.py`, `tools/gen_nightmare_advancements.py`.
- Headless tests only. Two playtests by the owner happened (2026-12-19 and 2026-12-20); their bugs are fixed (`docs/STATE_LOG.md`, "Playtest 1 fixes", "Mob fixes from owner playtest 2", "World rules from playtest 2"). Everything newer than the last zip the owner played (`btcf-playtest-0.0.1-9aec4443` and later builds in the project files) has not been seen in a client (unknown).
- Real third-party mods have been loaded headless only for Ice and Fire CE 1.2.7 (`-PwithIaf`). Create 6.0.x, Tinkers' Construct and Mekanism code is written against compileOnly jars and was never loaded together with our mod (unknown); the owner's finish order item 1 covers it.
- CI: `.github/workflows/build.yml` runs on pull requests and `claude/**` pushes. Runs stopped in the private phase (billing); public repo runs again. Status on `dev` itself is (unknown) until the CI thread reports.

## Map of the code

- Mod code `src/main/java/io/github/neworangecatfish/btcf/`; pure rules in `core/` with JUnit tests; GameTests in `gametest/`; data in `src/main/resources/data/btcf/`; extracted BTW facts in `data/*.json` (names, numbers, rules, no code).
- Generators (never edit their output by hand; each has `--check`): `tools/generate_recipes.py`, `tools/gen_registry.py`, `tools/gen_advancements.py`, `tools/gen_nightmare_advancements.py`, `tools/audit_features.py`. Hand-written recipes go in `data/recipes_extra/btcf/`.
- Systems by doc: power `docs/power-rules.md`; recipes `docs/recipes.md`; mixins `docs/MIXINS.md`; End fight `docs/END_FIGHT.md`; Nightmare `docs/NIGHTMARE.md`, `docs/NIGHTMARE_DATA.md`, `docs/nightmare-advancements.md`; tech tree `docs/MODPACK_TECH_TREE.md`, `docs/TINKERS_JAVA.md`, `docs/handoff/techtree-java.md`; wood and 1.20 block rules `docs/POST_1_6_AUDIT.md`; advancement events `docs/advancement-events.md`; player guide `docs/guide/`; credits `CREDITS.md`, `docs/LICENSES.md`, `docs/assets-register.tsv`.
- Per-thread reports: `docs/threads/<id>.md`. Full history and every section ever written: `docs/STATE_LOG.md`.

## Owner decisions that shape the work (full list in `docs/DECISIONS.md`)

- Names: mod "Better Than Catfish", id `btcf`. Licence MIT, BTW CE assets reused with credit.
- Strata: stone, vanilla deepslate, custom third block. Hand-dug clay = 1 clay + 4 dirt piles. Speed-ups over BTW are on purpose (growth, furnace, trades, brick; `docs/STATE_LOG.md`, "Grind cut and Create balance").
- Tech tree: Tinkers start to finish, no vanilla tools; Create replaces the BTW saw, mill, hopper, turntable and pulley power; Mekanism after the Wither; Ice and Fire dragons only after the Ender Dragon dies. Changes to tech tree balance or gates need the owner's OK; fixing something broken does not.
- Nightmare Mode and M.E.A. are both in scope and ship on in the pack (mod defaults stay off). Twins boss dropped. Glitch Creeper never kicks. M.E.A.: MIT per its `fabric.mod.json`, no LICENSE file, source read after the owner's OK, new code. The owner asked Pot_Tx for permission (GitHub issue, 2026-12-25); no public release of the pack until they answer.
- Playtest zips are built only when the owner asks. Owner can't download `.jar` from chat; zips only.

## Open work (owner's finish order, 2026-12-25)

Eight threads were started on this list. Each writes `docs/threads/<id>.md`; only the mob-rows thread edits `docs/features/nightmare.tsv`; only the docs thread edits this file, `README.md`, `CLAUDE.md`.

1. Test with real Create, Mekanism, Tinkers, and all together plus Ice and Fire (optional headless run, jars never committed).
2. Finish Nightmare Mode and M.E.A. rows (17 missing, 106 wip); invented numbers go on the owner's question list.
3. Nightmare-only recipe swaps (rows nm071, nm074): recipes must change only when Nightmare is on.
4. Flaky tests fixed at the cause; CI runs on `dev` and is green.
5. Bug hunt on code merged since the last playtest zip.
6. Docs clean-up (this thread): done in the first pass; test and row counts refreshed in the final pass.
7. Public history check (Mojang files, mod jars, secrets, uncredited assets). Report only, no history rewrite.
8. When 1 to 7 are green: PR `dev` to `main`, merge once.
9. New playtest zip from that commit with Nightmare on, plus a change list since the last zip the owner played (this one time overrides "no zip").

Known gaps that stay open (not owned by those threads): vessel XP texture, fat player model and armor, modern bat model, stone shovel clay rule (`docs/GAPS.md`, `docs/OVERNIGHT_SUMMARY.md` section 6), dragon XP and advancements for the three trial dragons, Blood Bones recipe or trade.

## Toolchain (verified in the cloud workspace)

- Forge 1.20.1-47.4.29, ForgeGradle 7.0.42, Gradle 9.8.2, Java 17 toolchain. ForgeGradle also needs a JDK 8 and a JDK 25 (it runs its Mavenizer tool on 25); `tools/setup-cloud-env.sh` installs them (`api.foojay.io` is blocked). If it cannot find them, put `org.gradle.java.installations.paths` in `gradle.properties`.
- Build: `JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 PATH=/usr/lib/jvm/java-17-openjdk-amd64/bin:$PATH ./gradlew build --no-daemon`. Headless GameTests: `tools/run_gametests.sh` (fails on 0 tests, needs no EULA; it clears `run/world`, plain `runGameTestServer` on an old world gives bogus failures). Ice and Fire run: `GRADLE_EXTRA="-PwithIaf -PsrgMcp=<srg-mcp.srg>" tools/run_gametests.sh`.
- Merge routine: `git fetch origin dev && git merge origin/dev`, build, GameTests, the four `--check` tools (`audit_features.py`, `generate_recipes.py`, `gen_advancements.py`, `gen_nightmare_advancements.py`), push once, PR into `dev`.
- Allowed hosts include Forge, Mojang, Modrinth, Fabric and Maven hosts, `modmaven.dev`, `maven.blamejared.com`, `wiki.btwce.com` and `forum.btwce.com` (the wiki answered 403 earlier; not retried, unknown).
- BTW data: `tools/decompile_btw.sh`, see `docs/DATA_EXTRACTION.md`. `work/` is gitignored and never committed.

## GameTest rules (cost the project many flaky runs)

- Every new GameTest sets its own `batch`; the default batch of about 100 tests shifts timing for others.
- Tests in one batch share `NightmareState.force*` and `MeaState.force*`: one forcing test per batch, use `NightmareToggles.forceModes`, never force `NightmareState` globally.
- Mock players (`makeMockPlayer`) are creative and not in `level.players()`; pass them to helpers directly. `floor(entity.getY())` of a resting mob can be 0.99999. Filter entity counts to what the test added. Run `tools/run_gametests.sh` as its own command.

## Evidence-tag rule

A feature row flips to `done` only after a headless test or server boot passed. A run that ran 0 tests is failed. Anything that needs a human in a client is `needs-playtest`.
