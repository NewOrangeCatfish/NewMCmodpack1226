#!/usr/bin/env bash
# Regenerate data/player-systems.json (E7). Prepares work/ if needed, then runs the extractor and the checker.
# Needs: JDK 17, python3, curl, unzip; hosts api.modrinth.com, cdn.modrinth.com, repo.maven.apache.org, repo.legacyfabric.net.
# Everything under work/ is gitignored reading material (decompiled code, patches): never commit it.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
W="$ROOT/work"
JAVA="${JAVA17:-/usr/lib/jvm/java-17-openjdk-amd64/bin/java}"
[ -d "$W/src" ] || bash "$ROOT/tools/decompile_btw.sh"
if [ -z "$(ls -A "$W/src-api" 2>/dev/null)" ]; then
  mkdir -p "$W/src-api"
  "$JAVA" -jar "$W/dl/vineflower-1.12.0.jar" -e="$W/jar" "$W/jar/api" "$W/src-api" > "$W/decompile-api.log" 2>&1
fi
if [ ! -f "$W/yarn/mappings/mappings.tiny" ]; then
  mkdir -p "$W/yarn"
  curl -fsSL -o "$W/yarn.jar" "https://repo.legacyfabric.net/legacyfabric/net/legacyfabric/yarn/1.6.4+build.604/yarn-1.6.4+build.604-v2.jar"
  unzip -o -q "$W/yarn.jar" -d "$W/yarn"
fi
python3 -I "$ROOT/tools/extract_player_systems.py" "$@"
python3 -I "$ROOT/tools/check_player_systems.py"
