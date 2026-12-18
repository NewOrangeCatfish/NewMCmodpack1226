# STATE

Current state only. Last updated 2026-12-18, evening (day 1). Tags: (ran) tested today, (read) read from a doc or page, (inferred) reasoning, (unknown) not checked.

## Where we are

- Steps 1 to 3 of MODPACK_Claude_Capabilities section 9 are done (decision, smoke build, environment report).
- Owner decided: **1.20.1 Forge first**, Fabric or other versions later (stated in chat).
- Forge 1.20.1 builds in the cloud (ran, details below). The owner allowed `maven.minecraftforge.net` and it returns 200 (ran).
- Feature inventory of BTW CE 3.1.1 exists: `docs/FEATURES.md` and `docs/features/*.tsv`.
- Not started: CLAUDE.md, `.claude/settings.json` fence, pack, any mod code, any agent wave. No public action taken. Nothing outside this repo was touched.

## Environment (claude.ai Project chat workspace)

Not yet checked in a Claude Code on the web session; repeat there.

| Item | Result | Tag |
|---|---|---|
| Tools | java, javac, gradle, git, gh, node, python3, go, xvfb-run all present | (ran) |
| Hardware | 2 cores, 8 GB RAM, 61 GB free | (ran) |
| Java installed this session | 8 (1.8.0_514), 17 (17.0.21.1), 25 (25.0.5.1), plus preinstalled 21, all from apt | (ran) |
| Reachable | maven.fabricmc.net, maven.minecraftforge.net, piston-meta.mojang.com, libraries.minecraft.net, api.modrinth.com, cdn.modrinth.com, repo.maven.apache.org, plugins.gradle.org, services.gradle.org, github.com (public clone) | (ran) |
| Blocked (403 from agent proxy) | api.foojay.io (seen in the Forge build log), maven.neoforged.net, files.minecraftforge.net, api.curseforge.com | (ran) |
| Not fetchable | wiki.btwce.com (WebFetch reported a site error; not retried) | (ran) |

## Smoke builds

1. **Fabric example mod, Minecraft 26.4, Java 25, Gradle 9.8.2, Loom 1.19.7:** BUILD SUCCESSFUL in 1m 7s, `modid-1.0.0.jar`, class major 69, no proxy 403s. (ran)
2. **Forge 1.20.1-47.4.29 MDK, Java 17 toolchain, ForgeGradle 7, Gradle 9.8.2:**
   - MDK taken from `maven.minecraftforge.net`; sha1 and sha256 match the published files. (ran)
   - First run failed: ForgeGradle needs a Java 8 for the 1.20.1 mappings and tried to download it from `api.foojay.io` (403). (ran)
   - Fix: Java 8 and 17 from apt plus `org.gradle.java.installations.paths` in `~/.gradle/gradle.properties` (`tools/setup-cloud-env.sh`). (ran)
   - Second run: **BUILD SUCCESSFUL in 5m 39s**; `examplemod-1.0.jar` (10,676 bytes) and an unobfuscated jar; class major 61 = Java 17; no proxy 403s. (ran)
   - Zero tests exist in the MDK, so no test claim. (ran)
   - Not yet tried: `runServer` headless boot, `runClient`, Gradle GameTest; a Claude Code on the web session. (unknown)
   - Whether the project-level `gradle.properties` could replace the home-folder file: (unknown).

## Feature inventory (done today)

- Source: BTW CE 3.1.1 jar from Modrinth, hash matches the API. Tables hold names and counts only. (ran)
- 513 block names, 230 item names, 154 achievements (tab split uncertain: 42/51/30/15/16 by one count, 46/43/30/10/16 plus 9 unplaced by another; verify before using), 118 system strings, 14 crafting-manager systems, 734 own classes. (ran)
- Gaps: recipes, numbers, world generation and vanilla patches are not in the tables. Needs decompiling BTW's own classes next. (unknown size)

## Open items

1. Decision 2 CONFIRMED by owner 2026-12-18 (new code from the ideas, old code as the specification). Overnight schedule NOT wanted; owner is trying a Claude Code Project (coordinator plus cloud threads) instead.
1b. Owner is reviewing the readable feature list (Claude doc "Better Than Wolves feature list (to confirm)"). Default is: port everything; he will name what to skip.
1a. Owner confirmed the feature list as written (everything is in scope). Owner is on the Max 5x plan and allows heavy parallel use. Data extraction works (tools/decompile_btw.sh: 734 BTW classes, 84,058 lines, 24 s, ran).
1c. TODO: build a list of ideas from BTWR, Better Than Ocelots and the Forge 1.20.1 port for the owner to review (study only, no code copied).
2. Owner: Claude Code on the web needs the repo connected and the setup script (`tools/setup-cloud-env.sh`) in its environment, plus the Forge host allowed there too. Not verified. (unknown)
3. Owner: decide overnight mode (see the chat reply). No scheduled task exists.
4. Owner: PC playtest folder and Java 17 JDK, only when he wants to run the game.
5. Unknown: how much code the BTW CE own classes contain once decompiled.

## Next (waiting for the owner's go)

- Step 4: repo skeleton, CLAUDE.md, `.claude/settings.json` fence (a text file, not a folder), `docs/LICENSES.md`, BTW credit notice.
- M0: turn the 1.20.1 MDK into the real project (mod id, package, CI); add a headless server boot test.
- Decompile BTW's own classes into a scratch folder to extract recipes and numbers, then extend the tables.
- Any agent wave: state count and models in one line first and wait for the owner's yes.

## Suggested first wave (coordinator may change it)
- Thread A: repo skeleton and M0 (Forge 1.20.1 project, placeholder mod id in DECISIONS.md).
- Thread B: E0 then E1 (remap step, then all recipe systems).
- Thread C: E3 and E4 (blocks and items numbers).
- Thread D: E8 (vanilla patches in own words) and E10 (achievements).
Then E2, E5, E6, E7, E9. Up to 4 threads at once, each owning different files.
