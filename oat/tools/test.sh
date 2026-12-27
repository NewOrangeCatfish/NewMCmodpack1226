#!/bin/bash
# Builds OAT, runs its JUnit tests and its GameTests headless; a run with 0 tests counts as failed. No EULA needed.
# Usage (from the repository root): oat/tools/test.sh
# The other half of the check is btcf's whole suite with OAT loaded: WITH_OAT=1 tools/run_gametests.sh
set -uo pipefail
mkdir -p oat/build oat/run
./gradlew -p oat build --no-daemon || { echo "OAT: FAILED (build)"; exit 1; }
rm -rf oat/run/world oat/run/config/oat.properties
printf 'level-seed=1226\nlevel-type=minecraft\\:flat\ngenerate-structures=false\n' > oat/run/server.properties
LOG=oat/build/gametest.log
./gradlew -p oat runGameTestServer --no-daemon 2>&1 | tee "$LOG"
[ "${PIPESTATUS[0]}" -eq 0 ] || { echo "OAT: FAILED (GameTest run)"; exit 1; }
N=$(grep -oE 'All [0-9]+ required tests passed' "$LOG" | grep -oE '[0-9]+' | tail -1)
[ -n "${N:-}" ] && [ "$N" -ge 1 ] || { echo "OAT: FAILED (no GameTest passed)"; exit 1; }
echo "OAT: JUnit and $N GameTests passed"
