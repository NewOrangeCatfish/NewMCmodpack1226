#!/usr/bin/env bash
# Regenerate data/power.json (E9).
# Needs: JDK 17, python3 (standard library only). Runs tools/decompile_btw.sh first if work/src is missing.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
W="$ROOT/work"
JAVA="${JAVA17:-/usr/lib/jvm/java-17-openjdk-amd64/bin/java}"
[ -d "$W/src" ] || bash "$ROOT/tools/decompile_btw.sh"
# api.* classes (MechanicalBlock, MechPowerUtils, power source base classes) are not in btw/**.
if [ ! -d "$W/src-api" ] || [ -z "$(ls -A "$W/src-api" 2>/dev/null)" ]; then
  mkdir -p "$W/src-api"
  "$JAVA" -jar "$W/dl/vineflower-1.12.0.jar" -e="$W/jar" "$W/jar/api" "$W/src-api" > "$W/decompile-api.log" 2>&1
fi
python3 -I "$ROOT/tools/extract_power.py" "$@"
python3 -I "$ROOT/tools/check_power.py"
