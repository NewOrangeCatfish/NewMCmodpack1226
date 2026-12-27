#!/bin/bash
# Runs the Forge GameTest server headless and fails unless at least one test ran and all passed.
# Project rule: a run that executes 0 tests counts as failed. GameTest needs no EULA.
# Usage (from repo root): tools/run_gametests.sh
#
# Optional real-mod runs (docs/threads/real-mods.md): REAL_MODS=tinkers|create|mekanism|iaf|all, comma separated, puts the real mods on the
# dev runtime classpath (Modrinth jars, renamed to dev names by Gradle, never committed) and tells Mixin to remap their refmaps.
#   REAL_MODS=all tools/run_gametests.sh          # Tinkers + Create + Mekanism + Ice and Fire together
#   REAL_MODS=create tools/run_gametests.sh       # one mod alone
# The old way still works: GRADLE_EXTRA="-PwithIaf -PsrgMcp=<srg-mcp.srg>" tools/run_gametests.sh
# A run with REAL_MODS also fails unless the log proves each requested mod was loaded and its GameTests ran with it.
set -uo pipefail
mkdir -p build
# WITH_OAT=1 also loads our optimization mod (build it first: ./gradlew -p oat build), to show that it changes no behaviour.
if [ -n "${REAL_MODS:-}${WITH_OAT:-}" ]; then
  SRG=$(find "${GRADLE_USER_HOME:-$HOME/.gradle}/caches/minecraftforge" -name srg-mcp.srg 2>/dev/null | head -1)
  if [ -z "$SRG" ]; then
    echo "REAL_MODS: srg-mcp.srg not found yet; running the plain GameTests once first to make ForgeGradle write it"
    ./gradlew runGameTestServer --no-daemon > build/gametest-warmup.log 2>&1 || true
    SRG=$(find "${GRADLE_USER_HOME:-$HOME/.gradle}/caches/minecraftforge" -name srg-mcp.srg 2>/dev/null | head -1)
  fi
  [ -n "$SRG" ] || { echo "GameTest: FAILED (REAL_MODS needs srg-mcp.srg, not found)"; exit 1; }
  GRADLE_EXTRA="${GRADLE_EXTRA:-} -PsrgMcp=${SRG}"
  [ -z "${REAL_MODS:-}" ] || GRADLE_EXTRA="$GRADLE_EXTRA -PrealMods=${REAL_MODS}"
  if [ -n "${WITH_OAT:-}" ]; then
    rm -rf build/oatdev && mkdir -p build/oatdev
    cp oat/build/libs/oat-"$(grep '^mod_version=' oat/gradle.properties | cut -d= -f2)".jar build/oatdev/ \
      || { echo "GameTest: FAILED (WITH_OAT: build OAT first, ./gradlew -p oat build)"; exit 1; }
    GRADLE_EXTRA="$GRADLE_EXTRA -PwithOat"
  fi
fi
# A world left over from an earlier run changes weather, time and loaded entities and made 3 power tests fail (ran). Start clean.
rm -rf run/world
# Flat world, fixed seed: without this the server makes a normal world with a new random seed each run, so hills, water
# and bedrock sat in different test arenas every time and tests failed at random (ran).
mkdir -p run
printf 'level-seed=1218\nlevel-type=minecraft\\:flat\ngenerate-structures=false\n' > run/server.properties
LOG=build/gametest.log
./gradlew runGameTestServer --no-daemon ${GRADLE_EXTRA:-} 2>&1 | tee "$LOG"
STATUS=${PIPESTATUS[0]}
if [ "$STATUS" -ne 0 ]; then echo "GameTest: FAILED (gradle exit $STATUS)"; exit "$STATUS"; fi
N=$(grep -oE 'All [0-9]+ required tests passed' "$LOG" | grep -oE '[0-9]+' | tail -1)
if [ -z "${N:-}" ]; then echo "GameTest: FAILED (no 'All N required tests passed' line found)"; exit 1; fi
if [ "$N" -lt 1 ]; then echo "GameTest: FAILED (0 tests ran)"; exit 1; fi
# A recipe, tag, loot table or advancement that fails to parse is only a log line to the game. It is a failure here.
# Known and not ours: Ice and Fire CE ships Farmer's Delight recipes without a mod condition (iceandfire:delight/*).
if grep -nE "Parsing error loading (recipe|custom advancement)|Couldn't (parse|load) (data file|loot table|tag|advancement)|Couldn't parse element|Failed to parse recipe" "$LOG" | grep -vE "Parsing error loading recipe iceandfire:delight/"; then
  echo "GameTest: FAILED (data failed to load, see the lines above)"; exit 1
fi
if [ -n "${WITH_OAT:-}" ] && ! grep -q "OAT loaded" "$LOG"; then echo "GameTest: FAILED (WITH_OAT was set but OAT did not load)"; exit 1; fi
# Real-mod runs: the log must say each requested mod really loaded (RealModsGameTests logs "REALMODS RAN WITH <modid>").
if [ -n "${REAL_MODS:-}" ]; then
  WANT=$(echo "${REAL_MODS}" | tr ',' '\n' | sed 's/^all$/tinkers\ncreate\nmekanism\niaf/')
  for m in $WANT; do
    case "$m" in tinkers) id=tconstruct;; iaf) id=iceandfire;; *) id=$m;; esac
    if ! grep -q "REALMODS RAN WITH $id" "$LOG"; then echo "GameTest: FAILED (real mod $id was requested but its GameTests did not run with it)"; exit 1; fi
  done
  echo "GameTest: real mods verified in the log: $(echo $WANT | tr '\n' ' ')"
fi
# Obtainability (docs/threads/obtainable.md), on a full run: a second server of its own dumps what it can give (the dump moves
# the world on, so no other test may share it), then the check fails on an item or stage that lost its source. Only for the
# mod alone or with all four mods, the two cases the lists of known gaps cover.
if [ -z "${BTCF_GAMETEST_FILTER:-}" ] && { [ -z "${REAL_MODS:-}" ] || [ "${REAL_MODS}" = all ]; }; then
  rm -rf run/world build/obtainable/dump.json
  BTCF_OBTAIN_DUMP=1 BTCF_GAMETEST_FILTER=obtainDump ./gradlew runGameTestServer --no-daemon ${GRADLE_EXTRA:-} > build/obtain-dump.log 2>&1
  if [ $? -ne 0 ] || [ ! -f build/obtainable/dump.json ]; then tail -60 build/obtain-dump.log; echo "GameTest: FAILED (obtainability dump)"; exit 1; fi
  if ! python3 -I tools/check_obtainable.py; then echo "GameTest: FAILED (obtainability check, see above)"; exit 1; fi
fi
echo "GameTest: $N tests passed"
