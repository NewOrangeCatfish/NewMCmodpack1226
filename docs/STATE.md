# STATE

Current state only. Last updated 2026-12-18, 23:30 local (day 1). Tags: (ran) tested, (read) read from a doc or page, (inferred) reasoning, (unknown) not checked.

## Where we are

- Owner decisions (all confirmed in chat): Minecraft 1.20.1 on Forge first, Fabric and other versions later; new code written from the ideas, BTW CE 3.1.1 (CC BY 4.0) is the specification (decision 2); the feature list in `docs/FEATURES.md` is correct as written, everything is in scope.
- Run mode: a Claude Code Project (coordinator chat plus cloud threads), configured by the owner: environment with Limited network, allowed domains and a setup script (JDK 8 and 17), project instructions, project memory. No scheduled tasks. Owner is on the Max 5x plan and allows up to 4 threads at once. Owner will send the kickoff message.
- Done: decision and environment report; Forge 1.20.1 smoke build; BTW CE feature inventory (names and counts); extraction pipeline (`tools/decompile_btw.sh`); `CLAUDE.md`; `docs/LICENSES.md`; `docs/DATA_EXTRACTION.md`; `docs/CODE_PROJECT_SETUP.md`.
- Not started: mod code, the Forge project skeleton, any extraction data, any test.
- No public action taken. Nothing outside this repo was touched. `main` was fast-forwarded to the day-1 branch at the owner's request (2026-12-18); all later work goes through draft pull requests.

## Environments

Chat workspace (where day 1 was measured): 2 cores, 8 GB RAM, Ubuntu 24.04, Java 8, 17, 21 from apt. (ran)

Code Project cloud environment (per the Claude Code docs, not yet measured in a thread): Ubuntu 24.04, 4 vCPU, 16 GB RAM, 30 GB disk, OpenJDK 21 and Gradle preinstalled, setup script runs as root and is cached only if it finishes within about 5 minutes, foreground commands wait 2 minutes by default and up to 10. (read)

**First thread must verify and record here:** java versions present after the setup script, whether `JAVA_HOME` for Gradle needs forcing to 17 (use the build command in `CLAUDE.md`), reachability of every allowed host, whether the setup script was cached, build time on 4 vCPU. (unknown)

Hosts reachable from the chat workspace (ran): maven.fabricmc.net, maven.minecraftforge.net, piston-meta.mojang.com, libraries.minecraft.net, api.modrinth.com, cdn.modrinth.com, repo.maven.apache.org, plugins.gradle.org, services.gradle.org, repo.legacyfabric.net, meta.legacyfabric.net, github.com. Blocked there (403): api.foojay.io, maven.neoforged.net, files.minecraftforge.net, api.curseforge.com. wiki.btwce.com was not fetchable. (ran)

## Smoke builds (chat workspace)

1. Fabric example mod, Minecraft 26.4, Java 25, Gradle 9.8.2, Loom 1.19.7: BUILD SUCCESSFUL in 1m 7s. (ran)
2. Forge 1.20.1-47.4.29 MDK, Java 17 toolchain, ForgeGradle 7, Gradle 9.8.2: MDK checksums match the published files (ran). First run failed because ForgeGradle needs a Java 8 and tried `api.foojay.io` (403). Fix: JDK 8 and 17 from apt plus `org.gradle.java.installations.paths` in `~/.gradle/gradle.properties` (`tools/setup-cloud-env.sh`). Second run: BUILD SUCCESSFUL in 5m 39s, class major 61. Zero tests exist in the MDK. (ran)
3. Not tried: `runServer`, `runClient`, GameTest, project-level `gradle.properties` instead of the home-folder file. (unknown)

## Data we have

- Names and counts from BTW CE 3.1.1: 513 block names, 230 item names, 154 achievements, 118 system strings, 14 crafting systems, 734 own classes (`docs/features/*.tsv`). (ran)
- Achievement tab split is uncertain: 42/51/30/15/16 by one count, 46/43/30/10/16 plus 9 unplaced by another. Package E10 settles it. (ran)
- Extraction pipeline tested: 734 classes decompile to 84,058 lines in 24 s with no errors; recipes are readable calls such as `addMillStoneRecipe(...)`; two vanilla patch files (6.2 MB, 6.0 MB) hold BTW's changes to vanilla. (ran)
- Vanilla names appear as intermediary names; the Yarn remap (Legacy Fabric Yarn 1.6.4+build.604) is planned and not run. (unknown)
- Still missing: recipes, numbers, world generation, vanilla changes as data. See `docs/DATA_EXTRACTION.md`.

## Open items

1. Package I1: list of ideas from BTWR, Better Than Ocelots and the Forge 1.20.1 port ("Better Than Wolves [MODERN PORT]"), study only, no code copied, for the owner to review. Write it to `docs/IDEAS.md`.
2. Placeholder mod id: pick one, record it in `docs/DECISIONS.md`; the owner may rename it.
3. Check the exact Forge licence before any release (unknown). No release is planned.
4. Headless test approach for Forge 1.20.1 (GameTest or server boot). A server boot needs the EULA, which automation must not accept, so start with GameTest. (unknown)
5. Playtests need the owner's PC and a built jar. Features stay `needs-playtest` until then. A thread can propose a GitHub Actions workflow that builds the jar as a downloadable artifact; do not commit jars.

## Next: first wave (coordinator may change it)

- Thread A: repo skeleton and M0 (Forge 1.20.1 project from the MDK, placeholder mod id, a headless test that really runs at least one test).
- Thread B: E0 then E1 (remap step, then all recipe systems).
- Thread C: E3 and E4 (block and item numbers).
- Thread D: E8 (vanilla patches in own words) and E10 (achievements), then I1.
- Then E2, E5, E6, E7, E9. Up to 4 threads at once, each owning different files. After extraction for a system lands, port it in milestone order (`docs/FEATURES.md`).
