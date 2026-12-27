#!/usr/bin/env python3
"""Measuring runs: the real client with the built jars, a new world per run, the same scene every time.

Usage (from the repository root, after `./gradlew build` and `./gradlew -p oat build`):
    python3 -I oat/tools/bench.py                          # all four scenes, full pack, twice each
    python3 -I oat/tools/bench.py --scenario mobs --runs 1
    python3 -I oat/tools/bench.py --off all --label without
    python3 -I oat/tools/bench.py --off mobs --label mobs-off   # one part off, to see what it gains

Needs what tools/client_shots/boot_check.py needs (Java 17, xvfb-run, libgl1-mesa-dri). No account, no EULA. Other mods are
downloaded into the work folder and never committed. The world is not drawn during a run (no graphics card here), so these
runs measure the game itself, not frame rate. See oat/README.md for what each number means.
"""
import argparse, json, os, pathlib, re, shutil, signal, subprocess, sys, time, urllib.parse

ROOT = pathlib.Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / 'tools' / 'client_shots'))
import boot_check  # noqa: E402

SCENARIOS = ['normal', 'travel', 'mobs', 'create']
API = 'https://api.modrinth.com/v2'
# the metrics shown in the summary, in this order
SHOWN = ['mspt_avg', 'mspt_p95', 'mspt_p99', 'alloc_kb_per_tick', 'gc_count', 'gc_ms', 'heap_mb', 'chunks', 'entities',
         'block_entities', 'create_turning', 'create_contraptions', 'title_seconds', 'title_heap_mb', 'mods']


def one(pattern):
    found = [p for p in ROOT.glob(pattern) if not p.name.endswith(('-unobfuscated.jar', '-renamed.jar'))]
    if len(found) != 1:
        raise SystemExit(f'need exactly one jar matching {pattern} (build first): {found}')
    return found[0]


def modrinth(url):
    return json.loads(boot_check.get(url))


def download(version, folder):
    file = next((f for f in version['files'] if f['primary']), version['files'][0])
    boot_check.fetch(file['url'], folder / file['filename'], file['hashes']['sha1'])


def pack_mods(folder):
    """The mods the installer adds, at the versions it pins (read from tools/modpack/install.ps1), and JEI."""
    stamp = folder / 'done'
    script = (ROOT / 'tools' / 'modpack' / 'install.ps1').read_text()
    pins = [i for group in re.findall(r'^\s*Install-PinnedMods @\(([^)]*)\)', script, re.M) for i in re.findall(r"'(\w+)'", group)]
    if not pins:
        raise SystemExit('no pinned mods found in tools/modpack/install.ps1')
    if stamp.exists() and stamp.read_text() == ' '.join(pins):
        return folder
    shutil.rmtree(folder, ignore_errors=True)
    folder.mkdir(parents=True)
    for pin in pins:
        download(modrinth(f'{API}/version/{pin}'), folder)
    query = urllib.parse.urlencode({'game_versions': '["1.20.1"]', 'loaders': '["forge"]'})
    todo, done = ['jei'], set()
    while todo:
        version = modrinth(f'{API}/project/{todo.pop()}/version?{query}')[0]
        done.add(version['project_id'])
        download(version, folder)
        todo += [d['project_id'] for d in version['dependencies']
                 if d['dependency_type'] == 'required' and d['project_id'] and d['project_id'] not in done]
    stamp.write_text(' '.join(pins))
    return folder


def run(a, java, installed, mods, scenario, out):
    mc, van, forge, classpath = installed
    game = out / 'game'
    shutil.rmtree(game, ignore_errors=True)
    for folder in ('mods', 'natives', 'defaultconfigs'):
        (game / folder).mkdir(parents=True)
    for jar in mods:
        shutil.copy(jar, game / 'mods')
    # Nightmare Mode on, as the pack's installer sets it up, and the End fight trial when Ice and Fire is in
    config = (ROOT / 'tools' / 'modpack' / 'btcf-server.toml').read_text()
    if any(j.name.lower().startswith('iceandfire') for j in mods) and '[endfight]' not in config:
        config += '\n[endfight]\n\telemental-trial = true\n\temperor-rules = true\n'
    (game / 'defaultconfigs' / 'btcf-server.toml').write_text(config)
    (game / 'options.txt').write_text('onboardAccessibility:false\nskipMultiplayerWarning:true\ntutorialStep:none\n'
                                      'pauseOnLostFocus:false\nsoundCategory_master:0.0\nmaxFps:20\n'
                                      f'renderDistance:{a.view}\nsimulationDistance:{a.view}\n')
    report = out / f'{scenario}.txt'
    report.unlink(missing_ok=True)
    jvm = ['-Xms4G', '-Xmx4G', f'-Doat.bench={scenario}', f'-Doat.bench.out={report}', f'-Doat.bench.warmup={a.warmup}',
           f'-Doat.bench.ticks={a.ticks}', f'-Doat.off={a.off}']
    if a.look:
        jvm.append('-Doat.bench.look=true')
    if a.jfr:
        jvm.append(f'-XX:StartFlightRecording=settings=profile,filename={out / (scenario + ".jfr")},dumponexit=true')
    cmd = boot_check.command(java, mc, game, van, forge, classpath)
    cmd = [cmd[0]] + jvm + [c for c in cmd[1:] if not c.startswith('-Xmx')]
    env = dict(os.environ, LIBGL_ALWAYS_SOFTWARE='1')
    if not env.get('DISPLAY'):
        cmd = ['xvfb-run', '-a', '-s', '-screen 0 854x480x24'] + cmd
    log = out / f'{scenario}.log'
    proc = subprocess.Popen(cmd, cwd=game, env=env, stdout=log.open('w'), stderr=subprocess.STDOUT, start_new_session=True)
    start = time.time()
    try:
        while proc.poll() is None and time.time() - start < a.timeout:
            if 'bench: FAILED' in log.read_text(errors='replace'):
                break
            if report.exists():  # the game closes itself; give it a minute, a hanging shutdown does not spoil the numbers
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
        print('\n'.join(log.read_text(errors='replace').splitlines()[-60:]))
        raise SystemExit(f'bench: {scenario} FAILED, no report. Log: {log}')
    values = dict(line.split('=', 1) for line in report.read_text().splitlines())
    print(f'bench: {scenario} done after {int(time.time() - start)} s: ' + ', '.join(f'{k} {values[k]}' for k in SHOWN if k in values),
          flush=True)
    return values


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument('--scenario', action='append', choices=SCENARIOS, help='may be given more than once; default all')
    ap.add_argument('--runs', type=int, default=2)
    ap.add_argument('--pack', choices=['full', 'btcf'], default='full', help='all the pack\'s mods, or only btcf')
    ap.add_argument('--off', default='', help='switches to turn off: all, a part, or part.fix, comma separated')
    ap.add_argument('--label', default='run', help='name of the result folder')
    ap.add_argument('--view', type=int, default=12, help='view and simulation distance')
    ap.add_argument('--warmup', type=int, default=3600, help='ticks before measuring (20 a second)')
    ap.add_argument('--ticks', type=int, default=2400, help='ticks measured')
    ap.add_argument('--look', action='store_true', help='draw the world with the meter on and save a screenshot (numbers not comparable)')
    ap.add_argument('--jfr', action='store_true', help='also record a Java Flight Recorder file (see oat/tools/Hotspots.java)')
    ap.add_argument('--work', default=str(ROOT / 'build' / 'oat-bench'))
    ap.add_argument('--timeout', type=int, default=1500)
    a = ap.parse_args()
    scenarios = a.scenario or SCENARIOS
    if a.pack == 'btcf' and 'create' in scenarios:
        scenarios = [s for s in scenarios if s != 'create']
        print('bench: the create scene needs the full pack, left out')
    work = pathlib.Path(a.work).resolve()
    work.mkdir(parents=True, exist_ok=True)
    java = os.path.join(os.environ['JAVA_HOME'], 'bin', 'java') if os.environ.get('JAVA_HOME') else 'java'
    installed = boot_check.install(work / 'client', java)
    mods = [one('build/libs/btcf-*.jar'), one('oat/build/libs/oat-*.jar')]
    if a.pack == 'full':
        mods += sorted(pack_mods(work / 'pack-mods').glob('*.jar'))
    commit = subprocess.run(['git', 'rev-parse', '--short', 'HEAD'], cwd=ROOT, capture_output=True, text=True).stdout.strip()
    results = {}
    for n in range(1, a.runs + 1):
        out = work / a.label / f'{n}'
        out.mkdir(parents=True, exist_ok=True)
        for scenario in scenarios:
            results.setdefault(scenario, []).append(run(a, java, installed, mods, scenario, out))
    lines = [f'commit {commit}, pack {a.pack}, view distance {a.view}, off "{a.off}", warm-up {a.warmup} and {a.ticks} measured ticks, '
             f'{os.cpu_count()} processors']
    for scenario, runs in results.items():
        lines.append(f'\n[{scenario}]')
        for key in SHOWN:
            if any(key in r for r in runs):
                lines.append(f'{key:22}' + ''.join(f'{r.get(key, "-"):>12}' for r in runs))
    text = '\n'.join(lines) + '\n'
    (work / a.label / 'results.txt').write_text(text)
    print('\n' + text)


if __name__ == '__main__':
    main()
