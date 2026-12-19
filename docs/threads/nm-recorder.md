# Thread: Nightmare stat recorder (tools/nm-recorder)

Goal: let the owner record Nightmare Mode numbers in their own BTW Nightmare install, to answer the open questions in `docs/NIGHTMARE.md` (eclipse mob modifiers, Day of Reckoning, Twins and Bloodwither numbers, achievement triggers, mob regen side).

## Result
- New standalone Gradle project `tools/nm-recorder/` (not part of the root build). Output: `nm-recorder-0.1.0.jar` (30 KB, own code, MIT), README for the owner. Jar and README are in the project files under `nm-recorder/`; the jar is not committed (`*.jar` is gitignored).
- It is a BTW CE 3.1.1 add-on (Legacy Fabric, MC 1.6.4, `btw:addon` entrypoint), the same kind as Nightmare Mode v1.1.6. It only logs: `events.jsonl`, `mobs.csv`, `entities.json` in `<game dir>/nm-recorder/<time>/`.
- Hooks (mixins, all optional): server tick (mob scan, state, bosses), `EntityLivingBase.heal` (mob regen with side and caller), `EntityLivingBase.damageEntity` (real damage landed), BTW `AchievementHandler.triggerAchievement` plus `AchievementEventDispatcher.handleEvent` (what triggered an unlock).
- Command `/nmrec summon|list|note|snap|damage|status` so the owner can summon a boss by registered name.
- Nightmare Mode state is read by reflection (`NightmareMode` public statics, `NMEvents.SimpleEvent.isActive`, `NMUtils.getDayCountFromWorld`), so there is no compile link to it.

## Evidence
- (ran) `tools/nm-recorder/build.sh` builds: BUILD SUCCESSFUL, jar 30,903 bytes, refmap maps `heal`, `damageEntity`, `MinecraftServer.tick` to Legacy Fabric intermediary ids. Those three ids exist in the intermediary 1.6.4 jar (javap).
- (ran) `Js` JSON builder and `NmState` (without Nightmare Mode present) run standalone.
- (read) the two BTW API mixin targets (`AchievementHandler.triggerAchievement`, `AchievementEventDispatcher.handleEvent`) exist with the used signatures in BTW CE 3.1.1.
- (unknown) never run in a game: running Minecraft needs the EULA, not accepted. First owner run is the test; heartbeats carry a `hooks` counter to show which hooks fired.
- (read) the NM source clone (v1.1.6) has no Twins and no "Reckoning": the owner's install may be newer. Only `EntityBloodWither` (`NmBloodWither`) exists there.

## Build facts worth keeping
- Loom 1.4 fails on the BTW jar (`Fabric-Loom-Mixin-Remap-Type: mixin`); Loom 1.6-SNAPSHOT (1.6.12) with Gradle 8.6 works. Mappings `btw.community:mappings:1.0.3` (MCP-style `net.minecraft.src.*` names) come from a local maven dir copied from the NM repo clone (its pages host is blocked); BTW itself comes from the Modrinth maven.
- `launcher.mojang.com` is blocked; `build.sh` pre-downloads the 1.6.4 jars from `piston-data.mojang.com` (hash checked) into the Gradle cache.
- JDK 17 only. Gradle 9 and JDK 25 do not work for this project.

## Next
- Owner runs it, sends `events.jsonl`. Then fill the numbers into `core/nightmare` and `docs/features/nightmare.tsv`.
- If a hook count stays 0, the mixin target name differs in the owner's build: check `nm-recorder.mixins.json` against the game log.

## Update 2026-12-19 (first owner run)
- (ran) The owner's log (806 lines, 3 min) shows all hooks attach and the recorder works in game with BTW CE 3.1.1 + Nightmare Mode 1.1.6 + Less Grind + Master Of Time. Findings: `docs/NIGHTMARE_DATA.md`.
- The earlier note that the NM source lacks the Twins and Reckoning was wrong: Twins = the two Ender Dragons (chat line `bosses.dragons.journeyEnd`), Day of Reckoning = the achievement for surviving the Hell event (lang file, not code). My grep missed them because they are in the lang file.
