#!/bin/bash
# Starts the real 1.20.1 Forge dev client on a virtual display (Xvfb + Mesa software rendering) with the screenshot driver.
# For a pass/fail start check of the built jar use tools/client_shots/boot_check.py instead.
# No Minecraft account and no EULA: it plays singleplayer as the offline "Dev" user.
# Usage (repo root): tools/client_shots/run.sh [gradle args]   then append commands to run/client-shots/shots.cmds (see ClientShots.java).
# It runs in its own game folder, run/client-shots/: a Nightmare config left in run/ would change the GameTest server's defaults.
# Screenshots land in run/client-shots/screenshots/. Stop it by appending "quit". Needs Xvfb and libgl1-mesa-dri.
set -euo pipefail
cd "$(dirname "$0")/../.."
G=run/client-shots
mkdir -p "$G/defaultconfigs"
cp tools/modpack/btcf-server.toml "$G/defaultconfigs/btcf-server.toml"
if [ ! -f "$G/options.txt" ]; then
  printf 'onboardAccessibility:false\nskipMultiplayerWarning:true\ntutorialStep:none\npauseOnLostFocus:false\nguiScale:2\nrenderDistance:6\nsimulationDistance:5\nmaxFps:20\nenableVsync:false\nsoundCategory_master:0.0\njoinedFirstServer:true\n' > "$G/options.txt"
fi
: > "$G/shots.cmds"
export BTCF_SHOTS="$PWD/$G/shots.cmds"
export LIBGL_ALWAYS_SOFTWARE=1
# a silent OpenAL device: the sound engine then loads, so the driver can log which sounds are played (`sounds on`)
export ALSOFT_DRIVERS=null
export JAVA_HOME="${JAVA_HOME:-/usr/lib/jvm/java-17-openjdk-amd64}"
export PATH="$JAVA_HOME/bin:$PATH"
exec xvfb-run -a -s "-screen 0 1280x720x24" ./gradlew -I tools/client_shots/shots.gradle runClient --no-daemon --no-configuration-cache "$@"
