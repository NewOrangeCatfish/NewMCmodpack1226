#!/bin/bash
# Builds the one-click Windows playtest pack: build/modpack/btcf-playtest-<version>.zip
#
#   tools/modpack/build_modpack_zip.sh             (zip name carries the git short hash) builds the mod first (./gradlew assemble) unless build/libs has the jar
#   tools/modpack/build_modpack_zip.sh --no-build  use the jar already in build/libs
#
# The zip holds: Install-BetterThanCatfish.bat (the one click), install.ps1 (does the work), README.txt,
# defaultconfigs/btcf-server.toml (Nightmare Mode on for new worlds) and mods/btcf-<version>.jar (our own jar). It holds NO Minecraft, Forge or JEI file: install.ps1 downloads Forge from
# maven.minecraftforge.net and JEI from Modrinth on the player's machine, and the official launcher downloads Minecraft.
# It never accepts the Minecraft EULA (the launcher shows it when the player logs in).
set -euo pipefail
cd "$(dirname "$0")/../.."

prop() { grep -E "^$1=" gradle.properties | head -1 | cut -d= -f2-; }
MC=$(prop minecraft_version); FORGE=$(prop forge_version); VER=$(prop mod_version); ID=$(prop mod_id)
JAR="build/libs/${ID}-${VER}.jar"

if [ "${1:-}" != "--no-build" ] && [ ! -f "$JAR" ]; then
  ./gradlew assemble --no-daemon
fi
[ -f "$JAR" ] || { echo "missing $JAR (build the mod first)"; exit 1; }
# The renamed production jar must be the one with the SRG refmap, not the -unobfuscated dev jar.
unzip -p "$JAR" btcf.refmap.json >/dev/null 2>&1 || { echo "$JAR has no btcf.refmap.json: not the production jar"; exit 1; }

NAME="btcf-playtest-${VER}-$(git rev-parse --short HEAD)"
OUT="build/modpack/${NAME}"
rm -rf build/modpack
mkdir -p "$OUT/mods" "$OUT/defaultconfigs"
cp tools/modpack/btcf-server.toml "$OUT/defaultconfigs/"
cp "$JAR" "$OUT/mods/"
# Windows wants CRLF in .bat and .ps1; sources in the repo stay LF.
sed 's/$/\r/' tools/modpack/Install-BetterThanCatfish.bat > "$OUT/Install-BetterThanCatfish.bat"
sed 's/$/\r/' tools/modpack/Install-BetterThanCatfish-WithIceAndFire.bat > "$OUT/Install-BetterThanCatfish-WithIceAndFire.bat"
sed "s/\r\$//; s/\$/\r/" tools/modpack/install.ps1 > "$OUT/install.ps1"
grep -P '[^\x00-\x7F]' "$OUT/install.ps1" && { echo "install.ps1 must be ASCII (Windows PowerShell 5.1 reads BOM-less files as ANSI)"; exit 1; } || true

SHA=$(sha256sum "$OUT/mods/$(basename "$JAR")" | cut -d' ' -f1)
sed "s/@VER@/${VER}/g; s/@MC@/${MC}/g; s/@FORGE@/${FORGE}/g; s/@SHA@/${SHA}/g" tools/modpack/README.txt.in | sed 's/$/\r/' > "$OUT/README.txt"

cd build/modpack
python3 -I - "$NAME" <<'PY'
import sys, zipfile, os
name = sys.argv[1]
with zipfile.ZipFile(name + ".zip", "w", zipfile.ZIP_DEFLATED) as z:
    for root, _, files in os.walk(name):
        for f in sorted(files):
            p = os.path.join(root, f)
            info = zipfile.ZipInfo.from_file(p, p)
            info.compress_type = zipfile.ZIP_DEFLATED
            with open(p, "rb") as fh:
                z.writestr(info, fh.read())
print("wrote build/modpack/" + name + ".zip")
PY
ls -l "${NAME}.zip"
