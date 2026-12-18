#!/usr/bin/env bash
# Remap the BTW CE jar from Fabric intermediary names (class_1069) to Legacy Fabric Yarn names.
# STATUS: written but NOT YET RUN (the session that wrote it could not reach the hosts below).
# Needs: JDK 17, curl, unzip. Hosts: maven.legacyfabric.net (or repo.legacyfabric.net), maven.fabricmc.net.
# Input:  work/dl/btwce-<ver>.jar   Output: work/btw-named.jar  (read-only reference, never commit)
# Exit code 0 only if the output jar exists and is non-empty. decompile_btw.sh falls back to intermediary names otherwise.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
W="$ROOT/work"
BTW_VER="${BTW_VER:-3.1.1}"
YARN_VER="${YARN_VER:-1.6.4+build.604}"
TR_VER="${TR_VER:-0.15.0}"
JAVA="${JAVA17:-/usr/lib/jvm/java-17-openjdk-amd64/bin/java}"
IN="$W/dl/btwce-$BTW_VER.jar"
OUT="$W/btw-named.jar"
[ -f "$IN" ] || { echo "missing $IN (run tools/decompile_btw.sh first to download it)" >&2; exit 2; }
mkdir -p "$W/dl" "$W/yarn"

# 1. tiny-remapper fat jar
TR="$W/dl/tiny-remapper-$TR_VER-fat.jar"
if [ ! -f "$TR" ]; then
  curl -fsSL -o "$TR" "https://maven.fabricmc.net/net/fabricmc/tiny-remapper/$TR_VER/tiny-remapper-$TR_VER-fat.jar"
fi

# 2. Legacy Fabric Yarn (v2 tiny, contains intermediary + named). Try the merged jar, then the plain v2 jar.
Y="$W/dl/yarn-$YARN_VER.jar"
if [ ! -f "$Y" ]; then
  ok=0
  for host in maven.legacyfabric.net repo.legacyfabric.net; do
    for cls in mergedv2 v2; do
      if curl -fsSL -o "$Y" "https://$host/net/legacyfabric/yarn/$YARN_VER/yarn-$YARN_VER-$cls.jar"; then ok=1; break 2; fi
    done
  done
  [ "$ok" = 1 ] || { echo "could not download yarn $YARN_VER" >&2; rm -f "$Y"; exit 3; }
fi
rm -rf "$W/yarn"; mkdir -p "$W/yarn"
unzip -q -o "$Y" 'mappings/mappings.tiny' -d "$W/yarn"

# 3. remap intermediary -> named. The BTW jar carries the vanilla classes, so it is its own classpath.
rm -f "$OUT"
"$JAVA" -jar "$TR" "$IN" "$OUT" "$W/yarn/mappings/mappings.tiny" intermediary named > "$W/remap.log" 2>&1
[ -s "$OUT" ] || { echo "remap produced no output, see $W/remap.log" >&2; exit 4; }
echo "remapped jar: $OUT ($(stat -c %s "$OUT") bytes)"
echo "remap log lines: $(wc -l < "$W/remap.log")"
