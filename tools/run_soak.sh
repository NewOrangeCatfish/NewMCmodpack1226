#!/bin/bash
# Long lag and crash run on the headless GameTest server (no EULA). See docs/threads/soak.md.
#   REAL_MODS=all tools/run_soak.sh <in-game days> [fresh]
# "fresh" starts a new world: normal terrain, Nightmare Mode, M.E.A. and the elemental trial on. Without it the run goes on
# with the world of the run before, which also tests saving and loading. The log is build/soak/segment-<n>.log.
# BTCF_SOAK_DAYTIME=<ticks> continues at that day time (2387000 is just before the first Hell night).
# A tick over 4 seconds prints where the server thread is ("stall:").
# BTCF_SOAK_SOLO=1 runs one stand-in through fixed phases at 20 ticks a second instead (<days> is then ignored, about an hour).
# BTCF_SOAK_SOLO_FROM=3 starts that run at its fourth phase, the dragon fight (9: only the respawns, BTCF_SOAK_SOLO_DEATHS of them).
# WITH_OAT=1 also loads OAT (build it first: ./gradlew -p oat build).
set -uo pipefail
DAYS=${1:?usage: tools/run_soak.sh <days> [fresh]}
if [ "${2:-}" = fresh ]; then
  rm -rf run/world run/soak build/soak
  mkdir -p run/world/serverconfig run/world/datapacks/soak/data/minecraft/worldgen/world_preset
  # The GameTest server always takes the "flat" preset; in this world only, "flat" is the normal world.
  cat > run/world/datapacks/soak/pack.mcmeta <<'EOF'
{"pack": {"pack_format": 15, "description": "soak run: normal terrain"}}
EOF
  cat > run/world/datapacks/soak/data/minecraft/worldgen/world_preset/flat.json <<'EOF'
{"dimensions": {
  "minecraft:overworld": {"type": "minecraft:overworld", "generator": {"type": "minecraft:noise", "settings": "minecraft:overworld", "biome_source": {"type": "minecraft:multi_noise", "preset": "minecraft:overworld"}}},
  "minecraft:the_nether": {"type": "minecraft:the_nether", "generator": {"type": "minecraft:noise", "settings": "minecraft:nether", "biome_source": {"type": "minecraft:multi_noise", "preset": "minecraft:nether"}}},
  "minecraft:the_end": {"type": "minecraft:the_end", "generator": {"type": "minecraft:noise", "settings": "minecraft:end", "biome_source": {"type": "minecraft:the_end"}}}
}}
EOF
  # What the playtest pack sets, plus the elemental trial the installer turns on with Ice and Fire.
  printf '[nightmare]\nenabled = true\n[mea]\nenabled = true\n[endfight]\nelemental-trial = true\nemperor-rules = true\n' > run/world/serverconfig/btcf-server.toml
fi
mkdir -p build/soak
N=$(( $(ls build/soak/segment-*.log 2>/dev/null | wc -l) + 1 ))
LOG=build/soak/segment-$N.log
EXTRA=""
if [ -n "${REAL_MODS:-}${WITH_OAT:-}" ]; then
  SRG=$(find "${GRADLE_USER_HOME:-$HOME/.gradle}/caches/minecraftforge" -name srg-mcp.srg 2>/dev/null | head -1)
  [ -n "$SRG" ] || { echo "soak: FAILED (run tools/run_gametests.sh once first)"; exit 1; }
  EXTRA="-PsrgMcp=${SRG}"
  [ -z "${REAL_MODS:-}" ] || EXTRA="$EXTRA -PrealMods=${REAL_MODS}"
  if [ -n "${WITH_OAT:-}" ]; then
    rm -rf build/oatdev && mkdir -p build/oatdev
    cp oat/build/libs/oat-"$(grep '^mod_version=' oat/gradle.properties | cut -d= -f2)".jar build/oatdev/ \
      || { echo "soak: FAILED (WITH_OAT: build OAT first, ./gradlew -p oat build)"; exit 1; }
    EXTRA="$EXTRA -PwithOat"
  fi
fi
JAVA_TOOL_OPTIONS="${JAVA_TOOL_OPTIONS:-} ${SOAK_JVM:--Xmx4G}" BTCF_SOAK="$DAYS" BTCF_GAMETEST_FILTER=soakRun \
  ./gradlew runGameTestServer --no-daemon $EXTRA > "$LOG" 2>&1
STATUS=$?
grep -E "\[soak\]" "$LOG" | tail -40
if [ -n "${WITH_OAT:-}" ] && ! grep -q "OAT loaded" "$LOG"; then echo "soak: FAILED (OAT did not load)"; exit 1; fi
if [ $STATUS -ne 0 ] || ! grep -q "\[soak\] segment done" "$LOG"; then echo "soak: FAILED (exit $STATUS), see $LOG"; exit 1; fi
echo "soak: segment $N done, $LOG"
