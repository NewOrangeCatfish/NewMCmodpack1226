#!/usr/bin/env bash
# Regenerate data/trades.json and data/mobs.json (E5).
# Needs: tools/decompile_btw.sh already run (work/src, work/jar, work/dl/vineflower), JDK 17, python3, curl.
# Hosts: maven.legacyfabric.net (Yarn mapping), api.modrinth.com + cdn.modrinth.com (via decompile_btw.sh).
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
W="$ROOT/work"
JAVA="${JAVA17:-/usr/lib/jvm/java-17-openjdk-amd64/bin/java}"
[ -d "$W/src" ] || bash "$ROOT/tools/decompile_btw.sh"
# BTW api.* classes (TradeProvider, Color ...)
if [ ! -d "$W/src-api/entity" ]; then
  mkdir -p "$W/src-api"
  "$JAVA" -jar "$W/dl/vineflower-1.12.0.jar" -e="$W/jar" "$W/jar/api" "$W/src-api" > "$W/decompile-api.log" 2>&1
fi
# Legacy Fabric Yarn 1.6.4 mapping (intermediary -> named), used only to read names
if [ ! -f "$W/yarn/mappings/mappings.tiny" ]; then
  mkdir -p "$W/yarn"
  curl -fsSL -o "$W/dl/yarn.jar" "https://maven.legacyfabric.net/net/legacyfabric/yarn/1.6.4+build.604/yarn-1.6.4+build.604-mergedv2.jar"
  unzip -q -o "$W/dl/yarn.jar" 'mappings/mappings.tiny' -d "$W/yarn"
fi
# vanilla mob classes BTW changes, decompiled from the patch, one stub per method (reference only)
python3 -I "$ROOT/tools/extract_mobs_patch_decompile.py" server "$W/pdec" \
  class_969 class_978 class_982 class_976 class_980 class_968 class_979 class_974 class_972 class_967 class_970 class_977 \
  class_1414 class_1410 class_959 class_973 class_943 class_944 class_948 class_949 class_1712 class_947 class_954 class_946 \
  class_1402 class_952 class_950 class_985 class_942 class_862 class_880 class_975 class_871 class_1699 class_877 class_867 \
  class_1162 class_1169 class_1170 class_1176 class_1177 class_1181 class_1182 class_1183 class_1187 class_1188 class_1190
python3 -I "$ROOT/tools/extract_mobs_trades.py"
python3 -I "$ROOT/tools/extract_mobs_data.py"
