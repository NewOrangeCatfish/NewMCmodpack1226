#!/bin/bash
# Generates real terrain headless and dumps it for analyze.py. Needs no EULA. Usage, from the repo root:
#   tools/ore_probe/run.sh base|ladder [all]      # "all" also loads Tinkers, Create, Mekanism and Ice and Fire
set -uo pipefail
MODE=${1:?base or ladder}
MODS=${2:-}
OUT="$PWD/build/ore_probe/${MODE}"
python3 -I tools/ore_probe/gen_markers.py
EXTRA="-PoreProbe=${MODE} --no-configuration-cache"
if [ -n "$MODS" ]; then
  SRG=$(find "${GRADLE_USER_HOME:-$HOME/.gradle}/caches/minecraftforge" -name srg-mcp.srg 2>/dev/null | head -1)
  if [ -z "$SRG" ]; then
    ./gradlew runGameTestServer --no-daemon > build/gametest-warmup.log 2>&1 || true
    SRG=$(find "${GRADLE_USER_HOME:-$HOME/.gradle}/caches/minecraftforge" -name srg-mcp.srg 2>/dev/null | head -1)
  fi
  [ -n "$SRG" ] || { echo "srg-mcp.srg not found"; exit 1; }
  EXTRA="$EXTRA -PsrgMcp=$SRG -PrealMods=$MODS"
fi
mkdir -p run build/ore_probe
rm -rf run/world
printf 'level-seed=%s\nlevel-type=minecraft\\:flat\ngenerate-structures=false\n' "${SEED:-1218}" > run/server.properties
BTCF_ORE_PROBE="$OUT" BTCF_GAMETEST_FILTER=oreprobe ./gradlew runGameTestServer --no-daemon $EXTRA > "build/ore_probe/${MODE}.log" 2>&1
STATUS=$?
grep -E "ore-probe|gametest-filter|required tests|REALMODS|FAIL|BUILD|What went wrong" "build/ore_probe/${MODE}.log" | tail -40
[ $STATUS -eq 0 ] && [ -f "$OUT.overworld.bin.gz" ] && [ -f "$OUT.nether.bin.gz" ] || { echo "ore probe FAILED"; exit 1; }
