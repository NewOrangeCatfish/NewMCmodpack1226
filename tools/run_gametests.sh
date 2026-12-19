#!/bin/bash
# Runs the Forge GameTest server headless and fails unless at least one test ran and all passed.
# Project rule: a run that executes 0 tests counts as failed. GameTest needs no EULA.
# Usage (from repo root): tools/run_gametests.sh
set -uo pipefail
mkdir -p build
# A world left over from an earlier run changes weather, time and loaded entities and made 3 power tests fail (ran). Start clean.
rm -rf run/world
LOG=build/gametest.log
./gradlew runGameTestServer --no-daemon ${GRADLE_EXTRA:-} 2>&1 | tee "$LOG"
STATUS=${PIPESTATUS[0]}
if [ "$STATUS" -ne 0 ]; then echo "GameTest: FAILED (gradle exit $STATUS)"; exit "$STATUS"; fi
N=$(grep -oE 'All [0-9]+ required tests passed' "$LOG" | grep -oE '[0-9]+' | tail -1)
if [ -z "${N:-}" ]; then echo "GameTest: FAILED (no 'All N required tests passed' line found)"; exit 1; fi
if [ "$N" -lt 1 ]; then echo "GameTest: FAILED (0 tests ran)"; exit 1; fi
echo "GameTest: $N tests passed"
