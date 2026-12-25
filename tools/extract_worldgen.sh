#!/usr/bin/env bash
# Regenerate data/worldgen.json (E6). Needs JDK 17, python3, curl, unzip. Hosts: api.modrinth.com, cdn.modrinth.com,
# repo.maven.apache.org, repo.legacyfabric.net. Everything under work/ is gitignored reading material.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
W="$ROOT/work"
# 1. BTW CE jar, Vineflower, decompiled btw/** (skipped when already done)
[ -d "$W/src" ] && [ -d "$W/jar" ] || bash "$ROOT/tools/decompile_btw.sh"
# 2. Legacy Fabric Yarn 1.6.4 mapping (names for vanilla classes and methods)
if [ ! -f "$W/yarn/mappings/mappings.tiny" ]; then
  mkdir -p "$W/yarn"
  curl -fsSL -o "$W/yarn.jar" "https://repo.legacyfabric.net/legacyfabric/net/legacyfabric/yarn/1.6.4+build.604/yarn-1.6.4+build.604-v2.jar"
  unzip -o -q "$W/yarn.jar" -d "$W/yarn"
fi
# 3. BTW's patched vanilla methods as readable Java in work/wg/dump
python3 -I "$ROOT/tools/extract_worldgen_dump.py"
# 4. data/worldgen.json (stops on any failed witness or completeness check)
python3 -I "$ROOT/tools/extract_worldgen.py" "$@"
