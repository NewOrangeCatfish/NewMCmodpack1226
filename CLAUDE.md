# CLAUDE.md: NewMCmodpack1218

Goal: re-make Better Than Wolves (BTW) natively for Minecraft 1.20.1 Forge as new code, so ordinary 1.20.1 mods run next to it. No compatibility bridge or shim. Fabric comes later.

## Start here
1. Read `docs/STATE.md` (current state, next steps), then `docs/DECISIONS.md`, `docs/FEATURES.md`, `docs/DATA_EXTRACTION.md`.
2. Update `docs/STATE.md` at the end of every thread (what changed, what is next, evidence tags).

## Rules (owner's, not negotiable)
- Work only in this repo. Never read or touch any other repo or any folder outside it.
- Branch per thread, DRAFT pull requests, never merge, never push to `main`, never force-push, never delete branches.
- No public actions: no releases, no Modrinth or CurseForge uploads, never make the repo public.
- Never commit Minecraft or BTW jars, textures, sounds, patches, or decompiled code (`work/` is gitignored). Commit names, counts, data we extracted in our own format, and our own code.
- Do not accept the Minecraft EULA. If a test needs it, stop and ask in the thread.
- No secrets in chat or repo.
- A feature row flips to `done` only after a headless test or server boot passed. A test run that ran 0 tests counts as failed. Features that need a human playtest become `needs-playtest`.
- Report with evidence tags: (ran) measured, (read) read from a file, (inferred) reasoning, (unknown) not checked.
- Decision 2: write new code from the ideas. BTW CE (CC BY 4.0) is the specification and may be read. Translate only small self-contained pure-logic pieces, with credit.

## Toolchain (verified in the cloud workspace)
- Forge 1.20.1-47.4.29, ForgeGradle 7, Gradle 9.8.2, Java 17 toolchain. ForgeGradle also needs a JDK 8 and a JDK 25 installed (ForgeGradle 7.0.42 runs its Mavenizer tool on 25; setup script does it; `api.foojay.io` is blocked).
- Build: `JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 PATH=/usr/lib/jvm/java-17-openjdk-amd64/bin:$PATH ./gradlew build --no-daemon` (about 6 minutes on 2 cores).
- Data extraction: `tools/decompile_btw.sh` (see `docs/DATA_EXTRACTION.md`).

## Owner style
Short, blunt, simple. Anything to copy goes in one fenced code block. Say plainly which option won and move on. Be honest about what is untested.
