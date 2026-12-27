#!/bin/bash
# Two real dev clients on two virtual displays: a host that opens its world to LAN and a guest that joins it.
# No Minecraft account and no EULA: offline users "Dev" (host) and "Guest", and the host's server skips the session check.
#
# Usage (repo root):   tools/client_shots/multiplayer.sh
#                      WITH_OAT=1 REAL_MODS=all tools/client_shots/multiplayer.sh     (as tools/run_gametests.sh; build OAT first)
#                      WITH_OAT=1 GUEST_WITHOUT=oat tools/client_shots/multiplayer.sh (the guest has no OAT)
# It starts the host, waits for its title screen, then starts the guest with the same Java command line (same mods), and keeps running.
# Then append commands to run/client-shots/shots.cmds (host) and run/client-guest/shots.cmds (guest); see ClientShots.java and
# MultiplayerShots.java. A typical start:
#   host:  world mp flat 1 | ingame | lan 25599
#   guest: join 25599 | ingame
# Logs: run/client-shots/out.log and run/client-guest/out.log (lines starting SHOTS). Stop by appending "quit" to both.
set -euo pipefail
cd "$(dirname "$0")/../.."
H=run/client-shots
G=run/client-guest
mkdir -p "$H" "$G/defaultconfigs" "$G/mods"
ARGS=()
if [ -n "${REAL_MODS:-}${WITH_OAT:-}" ]; then
  SRG=$(find "${GRADLE_USER_HOME:-$HOME/.gradle}/caches/minecraftforge" -name srg-mcp.srg 2>/dev/null | head -1)
  [ -n "$SRG" ] || { echo "srg-mcp.srg not found: run tools/run_gametests.sh once first"; exit 1; }
  ARGS+=("-PsrgMcp=$SRG")
  [ -z "${REAL_MODS:-}" ] || ARGS+=("-PrealMods=$REAL_MODS")
  if [ -n "${WITH_OAT:-}" ]; then
    rm -rf build/oatdev && mkdir -p build/oatdev
    cp oat/build/libs/oat-"$(grep '^mod_version=' oat/gradle.properties | cut -d= -f2)".jar build/oatdev/
    ARGS+=("-PwithOat")
  fi
fi
: > "$H/out.log"
tools/client_shots/run.sh ${ARGS[@]+"${ARGS[@]}"} > "$H/out.log" 2>&1 &
HOST_RUN=$!
echo title >> "$H/shots.cmds"
sleep 5
echo title >> "$H/shots.cmds"   # run.sh empties the file when it starts
for _ in $(seq 1 120); do
  grep -q 'SHOTS done .* title' "$H/out.log" && break
  kill -0 $HOST_RUN 2>/dev/null || { echo "host ended early, see $H/out.log"; exit 1; }
  sleep 10
done
grep -q 'SHOTS done .* title' "$H/out.log" || { echo "host did not reach the title screen"; exit 1; }
PID=""
for p in /proc/[0-9]*; do
  [ -r $p/environ ] || continue
  if { tr '\0' '\n' < $p/environ | grep -qx "BTCF_SHOTS=$PWD/$H/shots.cmds"; } 2>/dev/null \
      && [ "$(readlink $p/cwd 2>/dev/null)" = "$PWD/$H" ] && readlink $p/exe 2>/dev/null | grep -q java; then
    PID=${p#/proc/}
  fi
done
[ -n "$PID" ] || { echo "host java process not found"; exit 1; }
cp tools/modpack/btcf-server.toml "$G/defaultconfigs/btcf-server.toml"
cp "$H/options.txt" "$G/options.txt"
[ -d "$H/config" ] && { rm -rf "$G/config"; cp -r "$H/config" "$G/config"; }
: > "$G/shots.cmds"
python3 -I - "$PID" "$PWD/$H" "$PWD/$G" <<'PY'
import os, sys, subprocess
pid, host, guest = sys.argv[1:]
argv = open(f'/proc/{pid}/cmdline', 'rb').read().split(b'\0')[:-1]
argv = [a.decode() for a in argv]
env = dict(e.decode().split('=', 1) for e in open(f'/proc/{pid}/environ', 'rb').read().split(b'\0') if b'=' in e)
env['BTCF_SHOTS'] = guest + '/shots.cmds'
env.pop('DISPLAY', None)
env.pop('XAUTHORITY', None)
argv = [a.replace(host, guest) for a in argv]
if '--username' in argv:
    argv[argv.index('--username') + 1] = 'Guest'
else:
    argv += ['--username', 'Guest']
if '--gameDir' in argv:
    argv[argv.index('--gameDir') + 1] = guest
# GUEST_WITHOUT=<part of a jar name> leaves that jar off the guest's classpath (e.g. oat: a friend without our optimization mod)
without = os.environ.get('GUEST_WITHOUT')
if without:
    argv = [':'.join(p for p in a.split(':') if without not in os.path.basename(p)) if ':' in a and '.jar' in a else a for a in argv]
log = open(guest + '/out.log', 'w')
subprocess.Popen(['xvfb-run', '-a', '-s', '-screen 0 1280x720x24'] + argv, cwd=guest, env=env, stdout=log, stderr=subprocess.STDOUT,
                 start_new_session=True)
PY
echo "host pid $PID, guest started"
wait $HOST_RUN
