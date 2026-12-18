#!/usr/bin/env bash
# Regenerate data/blocks.json and data/items.json (E3, E4).
# Needs: tools/decompile_btw.sh already run (work/src, work/jar), JDK 17, python3 with venv, pip access to PyPI.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
W="$ROOT/work"
JAVA="${JAVA17:-/usr/lib/jvm/java-17-openjdk-amd64/bin/java}"
[ -d "$W/src" ] || bash "$ROOT/tools/decompile_btw.sh"
# api.* classes (BTW's public API package) are needed to resolve constructors, enums and helper methods.
if [ ! -d "$W/src-api" ] || [ -z "$(ls -A "$W/src-api" 2>/dev/null)" ]; then
  mkdir -p "$W/src-api"
  "$JAVA" -jar "$W/dl/vineflower-1.12.0.jar" -e="$W/jar" "$W/jar/api" "$W/src-api" > "$W/decompile-api.log" 2>&1
fi
if [ ! -x "$W/venv/bin/python" ]; then
  python3 -m venv "$W/venv"
  "$W/venv/bin/pip" install -q tree-sitter tree-sitter-java
fi
"$W/venv/bin/python" -I "$ROOT/tools/extract_blocks_items.py" "$@"
