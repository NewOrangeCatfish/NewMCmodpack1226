# STATE

Current state only. Last updated 2026-12-18 (day 1). Tags: (ran) tested today, (read) read from a doc or page, (inferred) reasoning, (unknown) not checked.

## Where we are

- Steps 1 to 3 of MODPACK_Claude_Capabilities section 9 are done: decision written (docs/DECISIONS.md), smoke build run, environment checked.
- Nothing else exists in the repo yet: no CLAUDE.md, no .claude/settings.json fence, no pack, no mod code (steps 4 and later are not started).
- No agent wave started. No public action taken. Nothing outside this repo was touched.
- Waiting for the owner: answer to the one question in DECISIONS.md (allow `maven.minecraftforge.net`), and a go for step 4.

## Environment report (claude.ai Project chat workspace, 2026-12-18)

Not yet checked in a Claude Code on the web session; repeat there (the doc expects a similar but not identical allow-list).

| Item | Result | Tag |
|---|---|---|
| Tools present | java, javac, gradle, git, gh, node, python3, go, xvfb-run: all yes | (ran) |
| Default Java | OpenJDK 21.0.13.1 | (ran) |
| Java 25 | Installed with `apt-get install -y -qq openjdk-25-jdk-headless`: 25.0.5.1. Not preinstalled; it must go in the environment setup script. | (ran) |
| Java 17 | `openjdk-17-jdk-headless` candidate 17.0.21.1 in apt; not installed yet | (read: apt-cache) |
| CPU / RAM / disk | 2 cores; 8023 MB RAM (7694 MB free at start); 61 GB available on / | (ran) |

Hosts (HTTP status from curl, the doc's script):

| Status | Host |
|---|---|
| 200 | maven.fabricmc.net |
| 200 | piston-meta.mojang.com (version manifest) |
| 404 (normal for a root page) | libraries.minecraft.net, api.modrinth.com/v2/ |
| 200 | repo.maven.apache.org, plugins.gradle.org, services.gradle.org |
| 403 from agent proxy (blocked) | maven.neoforged.net, maven.minecraftforge.net, api.curseforge.com |

Hosts to ask the owner to allow, by need: `maven.minecraftforge.net` (Forge side of the 1.20.1 target). `maven.neoforged.net` and `api.curseforge.com` only if NeoForge or CurseForge downloads become necessary.

Modrinth API queries work from the workspace with a User-Agent and URL-encoded parameters (ran).

## Smoke build result

- Project: FabricMC/fabric-example-mod, shallow clone into an empty scratch folder outside this repo.
- Config read from the clone: Minecraft 26.4, Fabric Loader 0.20.1, Loom 1.19-SNAPSHOT (log: Loom 1.19.7), Gradle wrapper 9.8.2 from services.gradle.org.
- Command: as in the doc, `JAVA_HOME=/usr/lib/jvm/java-25-openjdk-amd64`, `gradlew build --no-daemon --console=plain`, run in the background.
- Result: **BUILD SUCCESSFUL in 1m 7s**, exit 0. (ran)
- Output: `build/libs/modid-1.0.0.jar` (8295 bytes) and a sources jar. The jar holds a valid `fabric.mod.json`; class files are major version 69 = Java 25. (ran)
- No `[agent-proxy]` 403 lines in the log, so no blocked host on this chain. (ran)
- Tests: `:test` was NO-SOURCE, so zero tests ran. No test claim is made. (ran)
- Limit: this proves the 26.4 Fabric chain on Java 25 only. It does not prove 1.20.1 (Java 17, older Loom) and does not prove Forge. (inferred)

## Open items

1. Owner: allow `maven.minecraftforge.net` (the one question).
2. Owner: Claude Code on the web environment setup script for Java 25 (and Java 17 for 1.20.1) per capabilities doc 5.3; the apt installs here do not persist to other sessions. (inferred)
3. Owner: message BTW authors before any of their code is copied (see licences in DECISIONS.md).
4. Unknown: size of BTW CE source in lines of code.

## Next (not started, waiting for the owner's go)

- Step 1 of the next round: 1.20.1 Fabric smoke build with Java 17, to confirm the online chain for the recommended target.
- Step 4: repo skeleton, CLAUDE.md, `.claude/settings.json` fence from section 8, docs/LICENSES.md.
- Then measure BTW CE source and split it into features before any agent wave; state the wave size and models in one line and wait for the owner's okay.
