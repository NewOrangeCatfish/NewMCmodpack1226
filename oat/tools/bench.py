#!/usr/bin/env python3
"""Measuring runs: the real client with the built jars, a new world per run, the same scene every time.

Usage (from the repository root, after `./gradlew build` and `./gradlew -p oat build`):
    python3 -I oat/tools/bench.py                          # all six scenes, full pack, twice each
    python3 -I oat/tools/bench.py --scenario mobs --runs 1
    python3 -I oat/tools/bench.py --off all --label without
    python3 -I oat/tools/bench.py --off mobs --label mobs-off   # one part off, to see what it gains
    # on against off, taking turns, three rounds: the way to tell a gain from noise
    python3 -I oat/tools/bench.py --variant on --variant off=all --runs 3 --label paired
    python3 -I oat/tools/bench.py --variant new --variant old=all --btcf old=other/btcf.jar --runs 3

Needs what tools/client_shots/boot_check.py needs (Java 17, xvfb-run, libgl1-mesa-dri). No account, no EULA. Other mods are
downloaded into the work folder and never committed. The world is not drawn during a run (no graphics card here), so these
runs measure the game itself, not frame rate. See oat/README.md for what each number means.
"""
import argparse, json, os, pathlib, re, shutil, signal, subprocess, sys, time, urllib.parse

ROOT = pathlib.Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / 'tools' / 'client_shots'))
import boot_check  # noqa: E402

SCENARIOS = ['normal', 'travel', 'mobs', 'create', 'farmobs', 'factory']
# only when asked for with --scenario: other mods' machines, and the bare flat world to compare them with
EXTRA_SCENARIOS = ['flat', 'mekanism', 'mekanismidle', 'tinkers', 'tinkersidle']
API = 'https://api.modrinth.com/v2'
# the metrics shown in the summary, in this order
SHOWN = ['mspt_avg', 'mspt_p95', 'mspt_p99', 'block_entity_ms', 'alloc_kb_per_tick', 'gc_count', 'gc_ms', 'heap_mb', 'chunks', 'entities',
         'block_entities', 'mobs', 'create_turning', 'create_contraptions',
         'mekanism_block_entities', 'mekanism_asleep', 'mekanism_ingots', 'mekanism_tank_mb', 'tinkers_block_entities', 'tinkers_cast_blocks', 'title_seconds', 'title_heap_mb', 'mods']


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


def jfr_settings(java, out):
    """Java's "profile" settings, but sampling the stacks ten times as often: the server thread is mostly asleep."""
    home = pathlib.Path(shutil.which(java)).resolve().parent.parent
    text = (home / 'lib' / 'jfr' / 'profile.jfc').read_text()
    text, found = re.subn(r'(<event name="jdk.ExecutionSample">.*?<setting name="period"[^>]*>)[^<]*', r'\g<1>2 ms', text, flags=re.S)
    if found != 1:
        raise SystemExit('cannot set the sampling period in profile.jfc')
    file = (out / 'sample.jfc').resolve()
    file.write_text(text)
    return file


def run(a, java, installed, mods, scenario, out, off):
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
    if a.resume and report.exists():
        return read(report)
    report.unlink(missing_ok=True)
    jvm = ['-Xms4G', '-Xmx4G', f'-Doat.bench={scenario}', f'-Doat.bench.out={report}', f'-Doat.bench.warmup={a.warmup}',
           f'-Doat.bench.ticks={a.ticks}', f'-Doat.off={off}']
    if a.look:
        jvm.append('-Doat.bench.look=true')
    if a.jfr:
        jvm.append(f'-XX:StartFlightRecording=settings={jfr_settings(java, out)},filename={out / (scenario + ".jfr")},dumponexit=true')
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
        print(f'bench: {scenario} FAILED, no report. Log: {log}', flush=True)
        return None
    values = read(report)
    print(f'bench: {scenario} done after {int(time.time() - start)} s: ' + ', '.join(f'{k} {values[k]}' for k in SHOWN if k in values),
          flush=True)
    return values


def read(report):
    return dict(line.split('=', 1) for line in report.read_text().splitlines())


def numbers(runs, key):
    out = []
    for r in runs:
        try:
            out.append(float(r[key]))
        except (KeyError, ValueError):
            pass
    return out


def table(results, names):
    """One variant: every run side by side. Several: the mean of each, and how far each is from the first one."""
    lines = []
    for scenario, by_name in results.items():
        lines.append(f'\n[{scenario}]')
        if len(names) == 1:
            runs = by_name[names[0]]
            for key in SHOWN:
                if any(key in r for r in runs):
                    lines.append(f'{key:22}' + ''.join(f'{r.get(key, "-"):>12}' for r in runs))
            continue
        lines.append(f'{"":22}' + ''.join(f'{n + " (" + str(len(by_name[n])) + ")":>16}' for n in names)
                     + ''.join(f'{n + " vs " + names[0]:>22}' for n in names[1:]))
        for key in SHOWN:
            values = [numbers(by_name[n], key) for n in names]
            if not all(values):
                continue
            means = [sum(v) / len(v) for v in values]
            line = f'{key:22}' + ''.join(f'{m:16.2f}' for m in means)
            for v, m in zip(values[1:], means[1:]):
                change = f'{(m - means[0]) / means[0] * 100:+.1f}%' if means[0] else '-'
                # "apart": every run of one is above every run of the other; with two runs or fewer that says little
                apart = min(len(v), len(values[0])) >= 3 and (min(v) > max(values[0]) or max(v) < min(values[0]))
                line += f'{change + (" apart" if apart else ""):>22}'
            lines.append(line)
    return '\n'.join(lines) + '\n'


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument('--scenario', action='append', choices=SCENARIOS + EXTRA_SCENARIOS, help='may be given more than once; default all but the extra ones')
    ap.add_argument('--runs', type=int, default=2)
    ap.add_argument('--pack', choices=['full', 'btcf'], default='full', help='all the pack\'s mods, or only btcf')
    ap.add_argument('--off', default='', help='switches to turn off: all, a part, or part.fix, comma separated')
    ap.add_argument('--label', default='run', help='name of the result folder')
    ap.add_argument('--variant', action='append', metavar='NAME[=SWITCHES]',
                    help='a setup to compare: a name and the switches it turns off; give two or more, the first is the reference')
    ap.add_argument('--btcf', action='append', default=[], metavar='NAME=JAR', help='another btcf jar for one variant')
    ap.add_argument('--resume', action='store_true', help='keep the runs of this label that already have a report')
    ap.add_argument('--view', type=int, default=12, help='view and simulation distance')
    ap.add_argument('--warmup', type=int, default=3600, help='ticks before measuring (20 a second)')
    ap.add_argument('--ticks', type=int, default=2400, help='ticks measured')
    ap.add_argument('--look', action='store_true', help='draw the world with the meter on and save a screenshot (numbers not comparable)')
    ap.add_argument('--jfr', action='store_true', help='also record a Java Flight Recorder file (see oat/tools/Hotspots.java)')
    ap.add_argument('--work', default=str(ROOT / 'build' / 'oat-bench'))
    ap.add_argument('--timeout', type=int, default=1500)
    a = ap.parse_args()
    scenarios = a.scenario or SCENARIOS
    needs_pack = [s for s in scenarios if s in ('create', 'factory')]
    if a.pack == 'btcf' and needs_pack:
        scenarios = [s for s in scenarios if s not in needs_pack]
        print(f'bench: the {" and ".join(needs_pack)} scene needs the full pack, left out')
    work = pathlib.Path(a.work).resolve()
    work.mkdir(parents=True, exist_ok=True)
    java = os.path.join(os.environ['JAVA_HOME'], 'bin', 'java') if os.environ.get('JAVA_HOME') else 'java'
    installed = boot_check.install(work / 'client', java)
    mods = [one('build/libs/btcf-*.jar'), one('oat/build/libs/oat-*.jar')]
    if a.pack == 'full':
        mods += sorted(pack_mods(work / 'pack-mods').glob('*.jar'))
    commit = subprocess.run(['git', 'rev-parse', '--short', 'HEAD'], cwd=ROOT, capture_output=True, text=True).stdout.strip()
    variants = dict((v.split('=', 1) + [''])[:2] for v in a.variant) if a.variant else {'run': a.off}
    other = dict(v.split('=', 1) for v in a.btcf)
    if set(other) - set(variants):
        raise SystemExit(f'--btcf names a variant that does not exist: {sorted(set(other) - set(variants))}')
    names = list(variants)
    head = (f'commit {commit}, pack {a.pack}, view distance {a.view}, warm-up {a.warmup} and {a.ticks} measured ticks, '
            f'{os.cpu_count()} processors, switched off: '
            + ', '.join(f'{n}="{variants[n]}"' + (f' with {other[n]}' if n in other else '') for n in names))
    results, failed = {}, []
    for n in range(1, a.runs + 1):
        for scenario in scenarios:
            # turn about, so that a machine that slowly gets faster or slower does not favour one side
            for name in names if n % 2 else names[::-1]:
                out = work / a.label / f'{n}' / name
                out.mkdir(parents=True, exist_ok=True)
                jars = [pathlib.Path(other[name]).resolve()] + mods[1:] if name in other else mods
                values = run(a, java, installed, jars, scenario, out, variants[name])
                runs = results.setdefault(scenario, {}).setdefault(name, [])
                if values is None:
                    failed.append(f'{scenario}, {name}, round {n}')
                else:
                    runs.append(values)
                text = head + '\n' + table({s: {m: r.get(m, []) for m in names} for s, r in results.items()}, names)
                if failed:
                    text += '\nFAILED runs: ' + '; '.join(failed) + '\n'
                (work / a.label / 'results.txt').write_text(text)
    print('\n' + text)
    if failed:
        sys.exit(1)


if __name__ == '__main__':
    main()
