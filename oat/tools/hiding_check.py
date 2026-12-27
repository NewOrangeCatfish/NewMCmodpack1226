#!/usr/bin/env python3
"""The check that hiding never makes something visible disappear: the real client with the built jars and the full pack.

Usage (from the repository root, after `./gradlew build` and `./gradlew -p oat build`):
    python3 -I oat/tools/hiding_check.py                 # walls, zoo, machines and speed
    python3 -I oat/tools/hiding_check.py --scene walls

walls and machines take the same picture with the hiding on and off; any differing pixel fails the run. zoo and machines
draw every mob and block entity into a recorder and fail if a drawing reaches outside the box the hiding tests. speed only
measures frame times with the hiding on and off. Needs what
oat/tools/bench.py needs. No account, no EULA. See docs/threads/oat-hiding.md.
"""
import argparse, os, pathlib, re, shutil, signal, subprocess, sys, time

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
import bench  # noqa: E402  (also puts tools/client_shots on the path)

boot_check = bench.boot_check
SCENES = ['walls', 'zoo', 'machines', 'speed']


def run(a, java, installed, mods, scene, out):
    mc, van, forge, classpath = installed
    game = out / 'game'
    shutil.rmtree(out, ignore_errors=True)
    for folder in ('mods', 'natives', 'defaultconfigs', 'config'):
        (game / folder).mkdir(parents=True)
    for jar in mods:
        shutil.copy(jar, game / 'mods')
    shutil.copy(bench.ROOT / 'tools' / 'modpack' / 'btcf-server.toml', game / 'defaultconfigs')
    if a.flywheel_off:
        # Create then draws everything itself, through the same renderers this check measures.
        (game / 'config' / 'flywheel-client.toml').write_text('backend = "flywheel:off"\n')
    (game / 'options.txt').write_text('onboardAccessibility:false\nskipMultiplayerWarning:true\ntutorialStep:none\n'
                                      'pauseOnLostFocus:false\nsoundCategory_master:0.0\n'
                                      f'maxFps:{260 if scene in ("speed", "items") else 30}\nenableVsync:false\n'
                                      'renderDistance:10\nsimulationDistance:10\n')
    report = out / f'{scene}.txt'
    jvm = [f'-Doat.hiding.check={scene}', f'-Doat.hiding.check.out={report}', f'-Doat.hiding.check.only={a.only}']
    cmd = boot_check.command(java, mc, game, van, forge, classpath)
    cmd = [cmd[0], '-Xmx4G'] + jvm + [c for c in cmd[1:] if not c.startswith('-Xmx')]
    env = dict(os.environ, LIBGL_ALWAYS_SOFTWARE='1')
    if not env.get('DISPLAY'):
        cmd = ['xvfb-run', '-a', '-s', '-screen 0 854x480x24'] + cmd
    log = out / f'{scene}.log'
    proc = subprocess.Popen(cmd, cwd=game, env=env, stdout=log.open('w'), stderr=subprocess.STDOUT, start_new_session=True)
    start = time.time()
    try:
        while proc.poll() is None and time.time() - start < a.timeout:
            if report.exists():  # written at the end; the game then closes itself
                try:
                    proc.wait(60)
                except subprocess.TimeoutExpired:
                    pass
                break
            time.sleep(3)
    finally:
        if proc.poll() is None:
            os.killpg(proc.pid, signal.SIGKILL)  # our own process group only
            proc.wait()
    if not report.exists():
        print('\n'.join(log.read_text(errors='replace').splitlines()[-80:]))
        print(f'hiding check: {scene} FAILED, no report. Log: {log}')
        return False
    text = report.read_text()
    print(f'--- {scene} after {int(time.time() - start)} s\n{text}', flush=True)
    bad = [l for l in text.splitlines() if l.startswith('FAILED')]
    pictures = re.search(r'PICTURES (\d+), with a difference (\d+), with something not drawn (\d+)', text)
    reach = re.search(r'kinds measured (\d+), sticking out of their box (\d+)', text)
    if scene in ('walls', 'machines'):
        if not pictures or int(pictures[1]) == 0 or int(pictures[3]) == 0:
            bad.append('no pictures with something hidden: nothing was tested')
        elif int(pictures[2]):
            bad.append(f'{pictures[2]} pictures differ')
    if scene in ('zoo', 'machines'):
        if not reach or int(reach[1]) == 0:
            bad.append('nothing was measured')
        elif int(reach[2]):
            bad.append(f'{reach[2]} kinds are drawn outside their box')
    print(f'hiding check: {scene} ' + ('FAILED: ' + '; '.join(bad) if bad else 'passed'))
    return not bad


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument('--scene', action='append', choices=SCENES)
    ap.add_argument('--only', default='', choices=['', 'entities', 'blocks'], help='half of the zoo scene')
    ap.add_argument('--flywheel-off', action='store_true', help='Create draws through its ordinary renderers')
    ap.add_argument('--work', default=str(bench.ROOT / 'build' / 'oat-hiding'))
    ap.add_argument('--timeout', type=int, default=2400)
    a = ap.parse_args()
    work = pathlib.Path(a.work).resolve()
    work.mkdir(parents=True, exist_ok=True)
    java = os.path.join(os.environ['JAVA_HOME'], 'bin', 'java') if os.environ.get('JAVA_HOME') else 'java'
    installed = boot_check.install(work / 'client', java)
    mods = [bench.one('build/libs/btcf-*.jar'), bench.one('oat/build/libs/oat-*.jar')]
    mods += sorted(bench.pack_mods(work / 'pack-mods').glob('*.jar'))
    ok = True
    for scene in a.scene or SCENES:
        ok &= run(a, java, installed, mods, scene, work / (scene + ('-noflywheel' if a.flywheel_off else '')))
    sys.exit(0 if ok else 1)


if __name__ == '__main__':
    main()
