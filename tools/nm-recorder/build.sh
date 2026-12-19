#!/usr/bin/env bash
# Build the nm-recorder jar. Needs JDK 17, python3, curl.
# Two things are fetched outside Gradle because of the cloud network allowlist and licensing:
#  1. The BTW mapping jar (MIT, from the Nightmare Mode repo) is copied from a local clone into ./repo:
#       NM_SRC=/path/to/Nightmare-Mode-CE-3.x ./build.sh
#  2. The Minecraft 1.6.4 client and server jars are pre-downloaded from piston-data.mojang.com (hash checked)
#     into Loom's cache, because Loom asks launcher.mojang.com, which some networks block. They stay in
#     ~/.gradle, never in this repo. This does not accept the Minecraft EULA; it only compiles against the jars.
set -euo pipefail
cd "$(dirname "$0")"
NM_SRC="${NM_SRC:-../../work/nm-src}"
MAP="$NM_SRC/mavenRepo/btw/community/mappings/1.0.3"
[ -f "$MAP/mappings-1.0.3.jar" ] || { echo "missing $MAP (set NM_SRC to a clone of elmi2305/Nightmare-Mode-CE-3.x)"; exit 1; }
mkdir -p repo/btw/community/mappings/1.0.3
cp "$MAP"/mappings-1.0.3.* repo/btw/community/mappings/1.0.3/

CACHE="${GRADLE_USER_HOME:-$HOME/.gradle}/caches/fabric-loom/1.6.4"
if [ ! -f "$CACHE/minecraft-client.jar" ] || [ ! -f "$CACHE/minecraft-server.jar" ]; then
  mkdir -p "$CACHE"
  python3 -I - "$CACHE" <<'PY'
import hashlib, json, sys, urllib.request
cache = sys.argv[1]
def get(u):
    return urllib.request.urlopen(urllib.request.Request(u, headers={"User-Agent": "nm-recorder-build/1"})).read()
manifest = json.loads(get("https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"))
url = [v["url"] for v in manifest["versions"] if v["id"] == "1.6.4"][0]
dl = json.loads(get(url))["downloads"]
for side in ("client", "server"):
    sha = dl[side]["sha1"]
    data = get("https://piston-data.mojang.com/v1/objects/%s/%s.jar" % (sha, side))
    assert hashlib.sha1(data).hexdigest() == sha, side + " jar hash mismatch"
    open("%s/minecraft-%s.jar" % (cache, side), "wb").write(data)
    print("fetched", side, sha)
PY
fi

export JAVA_HOME="${JAVA17_HOME:-/usr/lib/jvm/java-17-openjdk-amd64}"
export PATH="$JAVA_HOME/bin:$PATH"
./gradlew --no-daemon build "$@"
ls -l build/libs
