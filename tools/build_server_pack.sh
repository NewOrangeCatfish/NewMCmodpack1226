#!/bin/bash
# Builds a dedicated-server pack for Better Than Catfish: build/server-pack/btcf-server-<version>.zip
#
#   tools/build_server_pack.sh            builds the mod first (./gradlew jar) unless build/libs already has the jar
#   tools/build_server_pack.sh --no-build use the jar that is already in build/libs
#
# The pack holds: the mod jar, install/start scripts (Linux/macOS and Windows), user_jvm_args.txt and a README.
# It does NOT hold Forge, Minecraft or any other jar: install-forge downloads the Forge installer from
# maven.minecraftforge.net on the user's machine. It never creates eula.txt: accepting the Minecraft EULA is the
# server owner's own decision (https://aka.ms/MinecraftEULA).
set -euo pipefail
cd "$(dirname "$0")/.."

prop() { grep -E "^$1=" gradle.properties | head -1 | cut -d= -f2-; }
MC=$(prop minecraft_version); FORGE=$(prop forge_version); VER=$(prop mod_version); ID=$(prop mod_id)

if [ "${1:-}" != "--no-build" ] && ! ls build/libs/${ID}-${VER}.jar >/dev/null 2>&1; then
  ./gradlew jar renameJar --no-daemon
fi
JAR="build/libs/${ID}-${VER}.jar"
[ -f "$JAR" ] || { echo "missing $JAR (build the mod first)"; exit 1; }

NAME="${ID}-server-${VER}"
OUT="build/server-pack/${NAME}"
rm -rf "build/server-pack"
mkdir -p "$OUT/mods"
cp "$JAR" "$OUT/mods/"

cat > "$OUT/user_jvm_args.txt" <<JVM
# JVM arguments for the server. Raise -Xmx for bigger worlds or more players.
-Xms2G
-Xmx4G
JVM

cat > "$OUT/install-forge.sh" <<SH
#!/bin/bash
# Downloads the Forge ${MC}-${FORGE} installer and installs the server files here. Needs Java 17 and internet.
set -euo pipefail
cd "\$(dirname "\$0")"
URL="https://maven.minecraftforge.net/net/minecraftforge/forge/${MC}-${FORGE}/forge-${MC}-${FORGE}-installer.jar"
curl -fL -o forge-installer.jar "\$URL"
java -jar forge-installer.jar --installServer
rm -f forge-installer.jar forge-installer.jar.log
echo "Forge installed. Read README.txt (EULA), then run ./start.sh"
SH

cat > "$OUT/start.sh" <<'SH'
#!/bin/bash
# Starts the server (after install-forge.sh). Forge's installer writes run.sh; this just calls it.
cd "$(dirname "$0")"
if [ ! -f run.sh ]; then echo "Run ./install-forge.sh first."; exit 1; fi
if [ ! -f eula.txt ] || ! grep -q '^eula=true' eula.txt; then
  echo "The server will not start until YOU accept the Minecraft EULA: read https://aka.ms/MinecraftEULA"
  echo "then write eula=true into eula.txt yourself. This pack never does it for you."
fi
exec bash run.sh nogui
SH

cat > "$OUT/install-forge.bat" <<BAT
@echo off
rem Downloads the Forge ${MC}-${FORGE} installer and installs the server files here. Needs Java 17.
cd /d "%~dp0"
curl -fL -o forge-installer.jar "https://maven.minecraftforge.net/net/minecraftforge/forge/${MC}-${FORGE}/forge-${MC}-${FORGE}-installer.jar"
java -jar forge-installer.jar --installServer
del forge-installer.jar forge-installer.jar.log
echo Forge installed. Read README.txt (EULA), then run start.bat
BAT

cat > "$OUT/start.bat" <<'BAT'
@echo off
cd /d "%~dp0"
if not exist run.bat (echo Run install-forge.bat first. & exit /b 1)
echo The server will not start until YOU accept the Minecraft EULA: https://aka.ms/MinecraftEULA
echo Write eula=true into eula.txt yourself. This pack never does it for you.
call run.bat nogui
BAT
chmod +x "$OUT/install-forge.sh" "$OUT/start.sh"

SHA=$(sha256sum "$OUT/mods/$(basename "$JAR")" | cut -d' ' -f1)
cat > "$OUT/README.txt" <<TXT
Better Than Catfish ${VER} - dedicated server pack
Minecraft ${MC}, Forge ${FORGE}, Java 17.
Better Than Wolves re-made natively for Forge. Work in progress: see the project README for what exists.

1. Install Java 17 (a JDK or JRE).
2. Linux/macOS: ./install-forge.sh      Windows: install-forge.bat
   (downloads the Forge installer from maven.minecraftforge.net and installs the server files into this folder)
3. Minecraft EULA: read https://aka.ms/MinecraftEULA. If you agree, start the server once so Forge writes eula.txt,
   then set eula=true in it yourself. This pack never accepts the EULA for you.
4. Linux/macOS: ./start.sh               Windows: start.bat
5. Settings: world options are in server.properties. Mod options (BTW's 14 options) are in
   <world>/serverconfig/btcf-server.toml (per world) and config/btcf-common.toml. Players have btcf-client.toml.
6. Optional: JEI (Just Enough Items) is supported but not required.

Players need the same mod jar (mods/btcf-${VER}.jar, sha256 ${SHA}).
Credits and licences: the mod is MIT; BTW CE art, sounds and ideas are CC BY 4.0 (see CREDITS.md in the project).
TXT

cd build/server-pack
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
print("wrote build/server-pack/" + name + ".zip")
PY
