# Thread A: Forge 1.20.1 skeleton (milestone M0)

Branch `claude/project-thread-vtghjc`, draft PR. Date 2026-12-18. Tags: (ran) measured, (read) read from a file, (inferred) reasoning, (unknown) not checked.

## What changed
- Forge 1.20.1-47.4.29 project from the MDK: `build.gradle`, `settings.gradle`, `gradle.properties`, Gradle wrapper 9.8.2 (the wrapper jar is the one jar committed; `.gitignore` has an exception), ForgeGradle 7.0.42 (resolved from `[7.0,8)`), Java 17 toolchain. (ran)
- Placeholder mod id `nbtw`, package `io.github.neworangecatfish.nbtw`, recorded as Decision 3 in `docs/DECISIONS.md`. (read)
- Empty mod class `NbtwMod`, pure constants `NbtwInfo`. No BTW feature ported.
- Tests: 4 JUnit tests (`NbtwInfoTest`) and 2 GameTests (`SkeletonGameTests`, template `nbtw:empty` from `data/nbtw/structures/empty.nbt`, made by `tools/make_empty_structure.py`).
- `tools/run_gametests.sh` runs `runGameTestServer` and fails unless at least 1 test ran and all passed. The build fails if JUnit runs 0 tests.
- `.github/workflows/build.yml`: builds, runs JUnit and GameTests, uploads the jar (artifact `nbtw-jar`) and test reports. Triggers: pull_request, push to `claude/**`, manual. No release, no secrets. **The workflow ran on GitHub for this PR: both runs (push, pull_request) succeeded in about 7 to 8 minutes, JUnit and GameTest steps passed, artifacts `nbtw-jar` (5.4 KB) and `test-reports` uploaded.** (ran)
- `settings.gradle`: the MDK's foojay resolver plugin is removed (api.foojay.io is blocked).

## Results (ran)
- `./gradlew build --no-daemon`: BUILD SUCCESSFUL in 3m 12s on 4 cores, 15 GB RAM, including first-time downloads of Gradle, Forge and Minecraft. JUnit: 4 tests, 4 passed.
- `tools/run_gametests.sh`: `All 2 required tests passed`, output `GameTest: 2 tests passed`. About 30 s warm, 58 s cold. No EULA was needed and no `eula.txt` was created.
- The 0-test guard parses "All N required tests passed"; with N=0 it fails (checked on a fake log, not on a real zero-test server run). The vanilla server itself exits 0 with 0 tests.

## Environment facts (ran)
- Java present after the setup script: 8, 17, 21 (default `java`, 21.0.13) and, after I installed it by hand, 25.
- **ForgeGradle 7.0.42 now needs a JDK 25** for its Mavenizer tool, besides JDK 8. The old setup script had no 25, so the first build failed with "Cannot find a Java installation ... languageVersion=25". Fixed with `apt-get install openjdk-25-jdk-headless` and adding it to `~/.gradle/gradle.properties`. The environment's setup script was updated to include it; that is unproven until a fresh session starts. (ran for the apt install, unknown for the new script)
- `JAVA_HOME` should be forced to 17 for the build (CLAUDE.md command); the default `java` is 21. I used the forced command for every run. Not tested without it. (inferred)
- I did not put `org.gradle.java.installations.paths` in the repo `gradle.properties`: the home-folder file works, and a repo path would break other machines and CI.
- Hosts: the session's network first blocked `maven.minecraftforge.net`; the owner approved adding it plus piston-meta, piston-data, launchermeta, libraries.minecraft.net, resources.download.minecraft.net to the Default environment. After that: maven.minecraftforge.net 200, repo.maven.apache.org 200, plugins.gradle.org 200, services.gradle.org 200. Still blocked: files.minecraftforge.net (403, one failed connection during the server boot, harmless), api.foojay.io, maven.neoforged.net, maven.fabricmc.net, cdn.modrinth.com, api.modrinth.com. The root URLs of piston-meta and libraries.minecraft.net returned 404, which means reachable. (ran)
- Setup script cached: (unknown) this session did not show whether it came from a cache; the JDK 8 and 17 were already present at start.

## Next
- CI proven: setup-java installs 8, 17, 25 and passes them to Gradle via `-Dorg.gradle.java.installations.fromEnv`. (ran)
- Update `tools/setup-cloud-env.sh`, `docs/CODE_PROJECT_SETUP.md` and `CLAUDE.md` toolchain line to mention JDK 25 (not my files).
- Features can now add GameTests in `src/main/java/.../gametest/` and flip rows to `done` only after `tools/run_gametests.sh` passes.
- `mod_license` is "All Rights Reserved" (MDK default), owner to choose. (unknown)
