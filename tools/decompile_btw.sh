#!/usr/bin/env bash
# Fetch BTW CE 3.1.1 (CC BY 4.0), verify its hash, unpack it and decompile ONLY btw/** into work/ (gitignored).
# Needs: JDK 17+, python3, curl, unzip. Hosts: api.modrinth.com, cdn.modrinth.com, repo.maven.apache.org.
# Output is for reading only. Never commit anything under work/.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
W="$ROOT/work"
BTW_VER="${BTW_VER:-3.1.1}"
VF_VER=1.12.0
VF_SHA1=85570609a0a5941a7d2918b6260b209de810f66f
JAVA="${JAVA17:-/usr/lib/jvm/java-17-openjdk-amd64/bin/java}"
mkdir -p "$W/dl" "$W/jar" "$W/src"

JAR="$W/dl/btwce-$BTW_VER.jar"
if [ ! -f "$JAR" ]; then
  read -r URL SHA512 < <(python3 -I - "$BTW_VER" <<'PY'
import json, sys, urllib.request
v = sys.argv[1]
req = urllib.request.Request("https://api.modrinth.com/v2/project/btwce/version",
                             headers={"User-Agent": "NewMCmodpack1218-extract/1"})
d = json.load(urllib.request.urlopen(req))
f = [x for x in d if x["version_number"].startswith(v)][0]["files"][0]
print(f["url"], f["hashes"]["sha512"])
PY
)
  curl -fsSL -o "$JAR" "$URL"
  echo "$SHA512  $JAR" | sha512sum -c -
fi

VF="$W/dl/vineflower-$VF_VER.jar"
if [ ! -f "$VF" ]; then
  curl -fsSL -o "$VF" "https://repo.maven.apache.org/maven2/org/vineflower/vineflower/$VF_VER/vineflower-$VF_VER.jar"
  echo "$VF_SHA1  $VF" | sha1sum -c -
fi

rm -rf "$W/jar" "$W/src"; mkdir -p "$W/jar" "$W/src"
unzip -q -o "$JAR" -d "$W/jar"
"$JAVA" -jar "$VF" -e="$W/jar" "$W/jar/btw" "$W/src" > "$W/decompile.log" 2>&1
echo "classes decompiled: $(find "$W/src" -name '*.java' | wc -l)"
echo "lines: $(find "$W/src" -name '*.java' -print0 | xargs -0 cat | wc -l)"
echo "vanilla patches (read only): $(ls "$W/jar"/output-*-release.patch)"
