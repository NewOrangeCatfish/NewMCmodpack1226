# Claude Code Project setup (copy-paste values)

> **Historical (2026-12-18).** The project instructions in section 3 are the day 1 values. Several rules changed later (repo public, merging into `dev`, assets, zips). Current rules: `CLAUDE.md` and `docs/DECISIONS.md` Decision 6. Do not copy section 3 back into the project settings.

Written 2026-12-18 from the Claude Code docs (Projects beta, cloud environments). Owner decision: no scheduled tasks; use a Code-tab Project (coordinator chat plus cloud threads) instead.

Facts from the docs (read, not run):
- A project has one coordinator chat. It starts threads. Each thread is a cloud session on its own branch, started from the repo's default branch, and opens pull requests.
- Cloud threads keep running after the owner closes the laptop. The owner can steer from the phone.
- Threads read `CLAUDE.md` from the repo. They do NOT read `.claude/settings.json` (permission rules, hooks, env). So a folder fence there does nothing for cloud threads; the real fence is that threads only see the repos added to the project.
- Threads use the project's environment (Project settings > Environment): network level, allowed domains, setup script. Ubuntu 24.04, 4 vCPU, 16 GB RAM, 30 GB disk, OpenJDK 21 with Gradle pre-installed. Setup script runs as root, apt works, and is cached only if it finishes within about 5 minutes. Foreground commands wait 2 minutes by default, up to 10.
- A project uses the plan faster than one session. A thread that hits the usage limit waits and, by default, continues when the limit resets.
- The Claude GitHub App must be installed on the repo (the New project dialog names the missing step).

## 1. New project dialog

Name: `NewMCmodpack1218`

Context: add only `NewOrangeCatfish/NewMCmodpack1218`.

Goal line:
```
Re-make Better Than Wolves natively for Minecraft 1.20.1 Forge as new code, following docs/FEATURES.md, so ordinary 1.20.1 mods run next to it.
```

## 2. Project settings > Environment

Network access: Limited, Allow package managers checked, Allowed domains (one per line):
```
maven.minecraftforge.net
maven.fabricmc.net
piston-meta.mojang.com
piston-data.mojang.com
launchermeta.mojang.com
libraries.minecraft.net
resources.download.minecraft.net
services.gradle.org
plugins.gradle.org
repo.maven.apache.org
cdn.modrinth.com
api.modrinth.com
repo.legacyfabric.net
maven.legacyfabric.net
```

Environment variables:
```
BASH_DEFAULT_TIMEOUT_MS=600000
BASH_MAX_TIMEOUT_MS=600000
```

Setup script (same as tools/setup-cloud-env.sh):
```
#!/bin/bash
set -e
apt-get update -qq
apt-get install -y -qq openjdk-8-jdk-headless openjdk-17-jdk-headless openjdk-25-jdk-headless
mkdir -p "$HOME/.gradle"
cat > "$HOME/.gradle/gradle.properties" <<'EOF'
org.gradle.java.installations.paths=/usr/lib/jvm/java-8-openjdk-amd64,/usr/lib/jvm/java-17-openjdk-amd64,/usr/lib/jvm/java-25-openjdk-amd64
org.gradle.java.installations.auto-download=false
EOF
```

## 3. Project settings > Instructions

```
Repo: NewOrangeCatfish/NewMCmodpack1218 only. Never touch any other repo or folder.
Read first: docs/STATE.md, docs/DECISIONS.md, docs/FEATURES.md, docs/features/*.tsv. Update docs/STATE.md at the end of every thread.
Goal: Better Than Wolves re-made natively for Minecraft 1.20.1 Forge (Forge 47.4.x, Java 17). New code written from the ideas; BTW CE (CC BY 4.0) is the specification and may be read. No compatibility bridge or shim. Fabric comes later.
Order: run the first wave listed in docs/STATE.md (up to 4 threads). Data extraction (docs/DATA_EXTRACTION.md) comes before porting each system. Then milestones M0 to M7 in docs/FEATURES.md.
Git: branch per thread from the base branch, open DRAFT pull requests, never merge, never push to main, never force-push, never delete branches.
No public actions: no releases, no uploads to Modrinth or CurseForge, never make the repo public.
Never commit Minecraft or BTW jars, textures, sounds, or decompiled Mojang code. Names, counts and our own code only.
A feature row flips to done only when a headless test or server boot passed. A test run that ran 0 tests counts as failed. Features that need a human playtest stay `needs-playtest`.
Do not accept the Minecraft EULA; if a test needs it, stop and ask in the thread.
Secrets: none in chat or repo.
Run up to 4 threads at once. Each thread owns different files; no two threads edit the same file. Start without asking me; ask only for decisions that cannot be undone.
If ForgeGradle cannot find Java 8 or Java 25, put org.gradle.java.installations.paths in the repo's gradle.properties.
Report with evidence tags: (ran), (read), (inferred), (unknown).
```

## JDK 25 note (2026-12-18)

ForgeGradle 7.0.42 needs a JDK 25 next to JDK 8 (thread A, PR 2: the first build failed with `Cannot find a Java installation ... languageVersion=25`; installing `openjdk-25-jdk-headless` fixed it, (ran)). The updated setup script above is unproven until a fresh session starts with it (unknown). GitHub Actions already installs 8, 17 and 25 via `actions/setup-java` (ran, PR 2).
