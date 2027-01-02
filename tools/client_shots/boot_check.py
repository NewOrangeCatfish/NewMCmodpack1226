#!/usr/bin/env python3
"""Starts a production Forge 1.20.1 client with the built (remapped) jar and fails unless it reaches the title screen.

Headless GameTests never apply client code, so a bad client mixin passes them and stops every player at startup.
This catches that. No Minecraft account, no EULA (that is a server file), nothing is committed: the Forge installer and
Minecraft's own files are downloaded from their official hosts and checked against their published SHA-1.

Usage (repo root, after ./gradlew build):
    python3 -I tools/client_shots/boot_check.py [--jar FILE] [--work DIR] [--extra-mods DIR] [--timeout SECONDS]
Needs: Java 17 (JAVA_HOME or `java` on PATH), Xvfb (xvfb-run) when there is no DISPLAY, libgl1-mesa-dri.
Exit code 0 = title screen reached. The game log is WORK/game.log.
"""
import argparse, glob, hashlib, json, os, pathlib, shutil, signal, subprocess, sys, time, urllib.request

MC = '1.20.1'
FORGE = '47.4.29'
FORGE_ID = f'{MC}-forge-{FORGE}'
FORGE_MAVEN = f'https://maven.minecraftforge.net/releases/net/minecraftforge/forge/{MC}-{FORGE}/forge-{MC}-{FORGE}-installer.jar'
MANIFEST = 'https://piston-meta.mojang.com/mc/game/version_manifest_v2.json'
MARKER = 'btcf: title screen reached'  # logged by client/ClassicTitle


def get(url):
    # a generic client name: the Forge maven refuses Python's default one
    return urllib.request.urlopen(urllib.request.Request(url, headers={'User-Agent': 'mod-boot-check/1.0'}), timeout=120).read()


def fetch(url, dest, sha1=None):
    """Downloads url to dest (kept if already right). Fails on a wrong SHA-1."""
    dest = pathlib.Path(dest)
    if dest.exists() and (sha1 is None or hashlib.sha1(dest.read_bytes()).hexdigest() == sha1):
        return dest
    dest.parent.mkdir(parents=True, exist_ok=True)
    for attempt in (1, 2, 3):
        try:
            data = get(url)
            if sha1 and hashlib.sha1(data).hexdigest() != sha1:
                raise IOError('wrong SHA-1')
            dest.write_bytes(data)
            return dest
        except Exception as e:
            if attempt == 3:
                raise SystemExit(f'download failed: {url}: {e}')
            time.sleep(5 * attempt)


def allowed(rules):
    if not rules:
        return True
    ok = False
    for r in rules:
        if r.get('features'):
            continue
        os_rule = r.get('os', {})
        if os_rule.get('name') in (None, 'linux') and os_rule.get('arch') in (None, 'x86_64'):
            ok = r['action'] == 'allow'
    return ok


def install(work, java):
    """Vanilla version json, libraries, client jar and asset index, then the official Forge installer."""
    mc = work / 'minecraft'
    manifest = json.loads(fetch(MANIFEST, work / 'manifest.json').read_text())
    entry = next(v for v in manifest['versions'] if v['id'] == MC)
    van = json.loads(fetch(entry['url'], mc / f'versions/{MC}/{MC}.json', entry['sha1']).read_text())
    client = van['downloads']['client']
    fetch(client['url'], mc / f'versions/{MC}/{MC}.jar', client['sha1'])
    if not (mc / f'versions/{FORGE_ID}/{FORGE_ID}.json').exists():
        sha = get(FORGE_MAVEN + '.sha1').decode().split()[0]
        installer = fetch(FORGE_MAVEN, work / 'forge-installer.jar', sha)
        (mc / 'launcher_profiles.json').write_text('{"profiles":{},"settings":{},"version":3}')
        subprocess.run([java, '-jar', str(installer), '--installClient', str(mc)], check=True, cwd=work,
                       stdout=(work / 'forge-install.log').open('w'), stderr=subprocess.STDOUT)
    forge = json.loads((mc / f'versions/{FORGE_ID}/{FORGE_ID}.json').read_text())
    # only the asset index: without the objects the game has no sounds or extra languages, which a boot check can do without
    index = van['assetIndex']
    fetch(index['url'], mc / f'assets/indexes/{index["id"]}.json', index['sha1'])
    classpath, seen = [], set()
    for version in (forge, van):
        for lib in version['libraries']:
            if not allowed(lib.get('rules')):
                continue
            parts = lib['name'].split(':')
            key = (parts[0], parts[1], parts[3] if len(parts) > 3 else '')
            if key in seen:
                continue
            seen.add(key)
            art = lib['downloads']['artifact']
            path = mc / 'libraries' / art['path']
            if art.get('url'):
                fetch(art['url'], path, art.get('sha1'))
            classpath.append(str(path))
    jar = mc / f'versions/{FORGE_ID}/{FORGE_ID}.jar'
    if not jar.exists():
        shutil.copy(mc / f'versions/{MC}/{MC}.jar', jar)
    classpath.append(str(jar))
    return mc, van, forge, classpath


def command(java, mc, game, van, forge, classpath, name='Dev'):
    values = {'natives_directory': str(game / 'natives'), 'launcher_name': 'boot-check', 'launcher_version': '1',
              'classpath': os.pathsep.join(classpath), 'library_directory': str(mc / 'libraries'),
              'classpath_separator': os.pathsep, 'version_name': FORGE_ID, 'auth_player_name': name,
              'game_directory': str(game), 'assets_root': str(mc / 'assets'), 'assets_index_name': van['assetIndex']['id'],
              'auth_uuid': '380df991f603344ca090369bad2a924a', 'auth_access_token': '0', 'clientid': '0',
              'auth_xuid': '0', 'user_type': 'legacy', 'version_type': 'release'}

    def expand(items):
        out = []
        for item in items:
            if isinstance(item, dict):
                if any(r.get('features') for r in item.get('rules', [])) or not allowed(item.get('rules')):
                    continue
                item = item['value']
            for s in item if isinstance(item, list) else [item]:
                for k, v in values.items():
                    s = s.replace('${' + k + '}', v)
                out.append(s)
        return out

    jvm = expand(van['arguments']['jvm']) + expand(forge['arguments'].get('jvm', []))
    args = expand(van['arguments']['game']) + expand(forge['arguments']['game'])
    return [java, '-Xmx3G'] + jvm + [forge['mainClass']] + args


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--jar')
    ap.add_argument('--work', default='build/client-boot')
    ap.add_argument('--extra-mods', help='folder of other mod jars to load too')
    ap.add_argument('--timeout', type=int, default=600)
    a = ap.parse_args()
    jars = [a.jar] if a.jar else [j for j in glob.glob('build/libs/btcf-*.jar') if not j.endswith('-unobfuscated.jar')]
    if len(jars) != 1:
        raise SystemExit(f'need exactly one built jar (run ./gradlew build, or pass --jar): {jars}')
    work = pathlib.Path(a.work).resolve()
    work.mkdir(parents=True, exist_ok=True)
    java = os.path.join(os.environ['JAVA_HOME'], 'bin', 'java') if os.environ.get('JAVA_HOME') else 'java'
    mc, van, forge, classpath = install(work, java)

    game = work / 'game'
    shutil.rmtree(game, ignore_errors=True)
    (game / 'mods').mkdir(parents=True)
    (game / 'natives').mkdir()
    shutil.copy(jars[0], game / 'mods')
    for extra in glob.glob(os.path.join(a.extra_mods, '*.jar')) if a.extra_mods else []:
        shutil.copy(extra, game / 'mods')
    (game / 'options.txt').write_text('onboardAccessibility:false\nskipMultiplayerWarning:true\ntutorialStep:none\n'
                                      'pauseOnLostFocus:false\nsoundCategory_master:0.0\nmaxFps:10\n')
    cmd = command(java, mc, game, van, forge, classpath)
    env = dict(os.environ, LIBGL_ALWAYS_SOFTWARE='1')
    if not env.get('DISPLAY'):
        cmd = ['xvfb-run', '-a', '-s', '-screen 0 854x480x24'] + cmd
    log = work / 'game.log'
    start = time.time()
    proc = subprocess.Popen(cmd, cwd=game, env=env, stdout=log.open('w'), stderr=subprocess.STDOUT, start_new_session=True)
    reached = False
    try:
        while time.time() - start < a.timeout:
            reached = MARKER in log.read_text(errors='replace')
            if reached or proc.poll() is not None:
                break
            time.sleep(2)
    finally:
        if proc.poll() is None:
            os.killpg(proc.pid, signal.SIGKILL)  # our own process group only
            proc.wait()
    took = int(time.time() - start)
    if reached:
        print(f'client boot: title screen reached after {took} s')
        return 0
    why = f'exited with code {proc.returncode}' if took < a.timeout else f'still not there after {a.timeout} s'
    print(f'client boot: FAILED, {why}. Last lines of {log}:')
    print('\n'.join(log.read_text(errors='replace').splitlines()[-80:]))
    return 1


if __name__ == '__main__':
    sys.exit(main())
