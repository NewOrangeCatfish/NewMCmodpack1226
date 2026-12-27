# CLAUDE.md: NewMCmodpack1226

Goal: re-make Better Than Wolves (BTW) natively for Minecraft 1.20.1 Forge as new code, so ordinary 1.20.1 mods run next to it. No compatibility bridge or shim. Fabric comes later (not now). Mod name Better Than Catfish, id `btcf`.

`oat/` is a second mod of our own, OAT (Optimizing All Things), with its own build. Read `oat/README.md` before touching it.

## Start here
1. Read `docs/STATE.md` (current state, open work), then `docs/DECISIONS.md` (owner decisions, Decisions 6 and 8 have the standing rules), `docs/FEATURES.md`, `docs/DATA_EXTRACTION.md`.
2. At most 4 threads run at once for now (owner, 2026-12-27). Each writes its report to `docs/threads/<id>.md`. Only the docs thread edits `docs/STATE.md`, `README.md` and this file.

## Rules (owner's, not negotiable)
- This repo is `NewOrangeCatfish/NewMCmodpack1226`. The older `NewMCmodpack1218-old` is a private backup: never push to it, and never push anything from a clone of it (that would bring removed files back).
- Work only in this repo. Never read or touch any other repo or any folder outside it. Reading the BTW CE, Nightmare Mode and M.E.A. sources is fine (Ice and Fire CE too); writing to them is not.
- The repo is public and stays public. Secrets, tokens, private notes, private chat, names, email addresses and personal details (location, user folder paths, device or player names) never go in it. The public GitHub name and the credits stay.
- Git identity: never commit with a personal email address, and never write one into a file. The owner has GitHub's email privacy on and blocks pushes that expose it. Check `git config user.email` before the first commit; if it is a personal address, set it for this repo only: `git config user.email 294080427+NewOrangeCatfish@users.noreply.github.com` (a tool's own noreply address, such as `noreply@anthropic.com`, is fine).
- Branches: one branch per thread, started from `dev`. Merge into `dev` freely once the build, the GameTests and the `--check` tools pass locally (the owner allowed it). Keep pushes few and big. `main` is merged only by the coordinator: after a playtest passes, and the one-time merge the owner approved on 2026-12-25. Never push to `main` yourself.
- Never force-push. Never delete branches. Never rewrite history.
- No releases, no Modrinth or CurseForge uploads, no contacting anyone. Playtest zips are built only when the owner asks for one; do not ask the owner about one.
- Never commit Minecraft jars or assets, BTW jars, other mods' jars, patches, or decompiled code (`work/` is gitignored). Allowed: names, counts, data we extracted in our own format, our own code, and BTW CE art, textures and sounds reused with credit (CC BY 4.0, listed in `CREDITS.md` and `docs/assets-register.tsv`). Mojang files are never committed.
- Never accept the Minecraft EULA. If a test needs it, skip that test and report it.
- A feature row flips to `done` only after a headless test or server boot passed. A test run that ran 0 tests counts as failed. Features that need a human playtest become `needs-playtest`.
- Changes to tech tree balance or gates (Tinkers, Create, Mekanism, Ice and Fire) need the owner's OK. Fixing something broken does not.
- If a number is not in the source (BTW CE, Nightmare Mode, M.E.A.), do not invent it. Use a marked guess `(inferred)` and put it on the owner's question list.
- Fix flaky tests at the cause, not with reruns.
- OAT fixes change nothing about how the game plays, except what the owner asked for (the 6 chunk spawn circle, slower thinking for far mobs), and each has a switch. A change to OAT, or to code it patches, also needs `oat/tools/test.sh` and `WITH_OAT=1 REAL_MODS=all tools/run_gametests.sh`. A speed gain counts only when it is measured with `oat/tools/bench.py` on against off.
- Never use `@ModifyArgs`: Forge cannot run it and the client dies at startup. Use `@ModifyArg` or another injector.
- GameTests never load client mixins or client code. A client change counts as tested only after `tools/client_shots/boot_check.py` passes (after `./gradlew build`; it starts a real client with the built jar up to the title screen).
- Every new GameTest sets its own `batch`. Run `tools/run_gametests.sh` as its own command (see `docs/STATE.md`, "GameTest rules").
- Report with evidence tags: (ran) measured, (read) read from a file, (inferred) reasoning, (unknown) not checked.
- Decision 2: write new code from the ideas. BTW CE (CC BY 4.0) is the specification and may be read. Translate only small self-contained pure-logic pieces, with credit.

## Toolchain (verified in the cloud workspace)
- Forge 1.20.1-47.4.29, ForgeGradle 7, Gradle 9.8.2, Java 17 toolchain. ForgeGradle also needs a JDK 8 and a JDK 25 installed (ForgeGradle 7.0.42 runs its Mavenizer tool on 25; setup script does it; `api.foojay.io` is blocked).
- Build: `JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 PATH=/usr/lib/jvm/java-17-openjdk-amd64/bin:$PATH ./gradlew build --no-daemon` (about 6 minutes on 2 cores).
- Headless GameTests: `tools/run_gametests.sh`. Generator checks: `python3 -I tools/audit_features.py --check`, `generate_recipes.py --check`, `gen_advancements.py --check`, `gen_nightmare_advancements.py --check`.
- Data extraction: `tools/decompile_btw.sh` (see `docs/DATA_EXTRACTION.md`).

## Owner style
Short, blunt, simple. Anything to copy goes in one fenced code block. Say plainly which option won and move on. Be honest about what is untested.
