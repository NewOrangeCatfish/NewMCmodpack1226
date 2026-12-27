#!/bin/bash
# Builds the one-click Windows playtest pack: build/modpack/btcf-playtest-<version>.zip
#
#   tools/modpack/build_modpack_zip.sh             (zip name carries the git short hash) builds btcf and OAT first (./gradlew assemble) if a jar is missing
#   tools/modpack/build_modpack_zip.sh --no-build  use the jars already in build/libs and oat/build/libs
#
# The zip holds: Install-BetterThanCatfish.bat (the one click), install.ps1 (does the work), README.txt,
# defaultconfigs/btcf-server.toml (Nightmare Mode on for new worlds), mods/btcf-<version>.jar and mods/oat-<version>.jar (our own two jars).
# It holds NO Minecraft, Forge or JEI file: install.ps1 downloads Forge from
# maven.minecraftforge.net and JEI from Modrinth on the player's machine, and the official launcher downloads Minecraft.
# It never accepts the Minecraft EULA (the launcher shows it when the player logs in).
set -euo pipefail
cd "$(dirname "$0")/../.."

prop() { grep -E "^$1=" gradle.properties | head -1 | cut -d= -f2-; }
MC=$(prop minecraft_version); FORGE=$(prop forge_version); VER=$(prop mod_version); ID=$(prop mod_id)
JAR="build/libs/${ID}-${VER}.jar"
# OAT, the optimization mod: its own Gradle build and version in oat/.
oatprop() { grep -E "^$1=" oat/gradle.properties | head -1 | cut -d= -f2-; }
OAT_VER=$(oatprop mod_version); OAT_ID=$(oatprop mod_id)
OAT_JAR="oat/build/libs/${OAT_ID}-${OAT_VER}.jar"

if [ "${1:-}" != "--no-build" ]; then
  [ -f "$JAR" ] || ./gradlew assemble --no-daemon
  [ -f "$OAT_JAR" ] || ./gradlew -p oat assemble --no-daemon
fi
[ -f "$JAR" ] || { echo "missing $JAR (build the mod first)"; exit 1; }
[ -f "$OAT_JAR" ] || { echo "missing $OAT_JAR (./gradlew -p oat assemble)"; exit 1; }
# The renamed production jars must be the ones with the SRG refmap, not the -unobfuscated dev jars.
unzip -p "$JAR" "${ID}.refmap.json" >/dev/null 2>&1 || { echo "$JAR has no ${ID}.refmap.json: not the production jar"; exit 1; }
unzip -p "$OAT_JAR" "${OAT_ID}.refmap.json" >/dev/null 2>&1 || { echo "$OAT_JAR has no ${OAT_ID}.refmap.json: not the production jar"; exit 1; }

NAME="btcf-playtest-${VER}-$(git rev-parse --short HEAD)"
OUT="build/modpack/${NAME}"
rm -rf build/modpack
mkdir -p "$OUT/mods" "$OUT/defaultconfigs"
cp tools/modpack/btcf-server.toml "$OUT/defaultconfigs/"
cp "$JAR" "$OAT_JAR" "$OUT/mods/"
# Windows wants CRLF in .bat and .ps1; sources in the repo stay LF.
sed 's/$/\r/' tools/modpack/Install-BetterThanCatfish.bat > "$OUT/Install-BetterThanCatfish.bat"
sed 's/$/\r/' tools/modpack/Install-BetterThanCatfish-WithIceAndFire.bat > "$OUT/Install-BetterThanCatfish-WithIceAndFire.bat"
sed "s/\r\$//; s/\$/\r/" tools/modpack/install.ps1 > "$OUT/install.ps1"
grep -P '[^\x00-\x7F]' "$OUT/install.ps1" && { echo "install.ps1 must be ASCII (Windows PowerShell 5.1 reads BOM-less files as ANSI)"; exit 1; } || true

SHA=$(sha256sum "$OUT/mods/$(basename "$JAR")" | cut -d' ' -f1)
OAT_SHA=$(sha256sum "$OUT/mods/$(basename "$OAT_JAR")" | cut -d' ' -f1)
sed "s/@VER@/${VER}/g; s/@MC@/${MC}/g; s/@FORGE@/${FORGE}/g; s/@SHA@/${SHA}/g; s/@OATVER@/${OAT_VER}/g; s/@OATSHA@/${OAT_SHA}/g" tools/modpack/README.txt.in | sed 's/$/\r/' > "$OUT/README.txt"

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
