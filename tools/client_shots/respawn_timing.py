#!/usr/bin/env python3
"""Times respawns in the real (production) client: longest server tick, stop between ticks and frame gap around each death.

Build first, from the repository root. The btcf jar must contain the timing driver, so build it with the shots script,
and keep it apart from the normal jar (never ship it):
    ./gradlew -I tools/client_shots/shots.gradle renameJar --no-configuration-cache && cp build/libs/btcf-0.0.1.jar /tmp/btcf-timing.jar
    ./gradlew -p oat build
    python3 -I tools/client_shots/respawn_timing.py --jar /tmp/btcf-timing.jar
    python3 -I tools/client_shots/respawn_timing.py --report build/respawn-timing     # numbers again, no run

Same needs as boot_check.py. No account, no EULA (singleplayer). The pack's mods are downloaded, never committed.
Frames are drawn by the processor here (no graphics card), so frame times are slower than on a real PC.
"""
import argparse, os, pathlib, shutil, signal, statistics, subprocess, sys, time

ROOT = pathlib.Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / 'tools' / 'client_shots'))
sys.path.insert(0, str(ROOT / 'oat' / 'tools'))
import boot_check  # noqa: E402
import bench  # noqa: E402

AFTER = 15  # seconds after the click that count as "after the respawn"


def run(a, java, installed, mods, out):
    mc, van, forge, classpath = installed
    game = out / 'game'
    shutil.rmtree(game, ignore_errors=True)
    for folder in ('mods', 'natives', 'defaultconfigs'):
        (game / folder).mkdir(parents=True)
    for jar in mods:
        shutil.copy(jar, game / 'mods')
    config = (ROOT / 'tools' / 'modpack' / 'btcf-server.toml').read_text()
    if any(j.name.lower().startswith('iceandfire') for j in mods) and '[endfight]' not in config:
        config += '\n[endfight]\n\telemental-trial = true\n\temperor-rules = true\n'
    (game / 'defaultconfigs' / 'btcf-server.toml').write_text(config)
    (game / 'options.txt').write_text('onboardAccessibility:false\nskipMultiplayerWarning:true\ntutorialStep:none\n'
                                      'pauseOnLostFocus:false\nsoundCategory_master:0.0\nmaxFps:60\nenableVsync:false\n'
                                      f'renderDistance:{a.view}\nsimulationDistance:{a.view}\n')
    report = out / 'timing.txt'
    report.unlink(missing_ok=True)
    cmd = boot_check.command(java, mc, game, van, forge, classpath)
    jvm = ['-Xms4G', '-Xmx4G', f'-Dbtcf.respawn.out={report}', f'-Dbtcf.respawn.deaths={a.deaths}']
    cmd = [cmd[0]] + jvm + [c for c in cmd[1:] if not c.startswith('-Xmx')]
    env = dict(os.environ, LIBGL_ALWAYS_SOFTWARE='1')
    if not env.get('DISPLAY'):
        cmd = ['xvfb-run', '-a', '-s', '-screen 0 854x480x24'] + cmd
    log = out / 'game.log'
    proc = subprocess.Popen(cmd, cwd=game, env=env, stdout=log.open('w'), stderr=subprocess.STDOUT, start_new_session=True)
    start = time.time()
    try:
        while proc.poll() is None and time.time() - start < a.timeout:
            time.sleep(5)
    finally:
        if proc.poll() is None:
            os.killpg(proc.pid, signal.SIGKILL)  # our own process group only
            proc.wait()
    done = report.exists() and ' mark done' in report.read_text()
    oat = 'OAT loaded' in log.read_text(errors='replace')
    print(f'{out.name}: {"done" if done else "FAILED"} after {int(time.time() - start)} s, OAT loaded: {oat}', flush=True)
    return done


def parse(report):
    frames, starts, ends, client, events, stalls = [], [], [], [], [], []
    for line in report.read_text().splitlines():
        t, kind, *rest = line.split(' ', 2)
        t = int(t)
        rest = rest[0] if rest else ''
        if kind == 'frame':
            frames.append(t)
        elif kind == 'start':
            starts.append(t)
        elif kind == 'end':
            ends.append(t)
        elif kind == 'client':
            client.append((t, int(rest.split('=')[1])))
        elif kind == 'stall':
            stalls.append((t, rest))
        else:
            events.append((t, kind, rest))
    return sorted(frames), sorted(starts), sorted(ends), client, events, stalls


def longest_gap(times, a, b):
    """Longest gap in ms that ends between two marks (a stop belongs to the window in which it is over)."""
    best = 0
    for x, y in zip(times, times[1:]):
        if a < y <= b:
            best = max(best, y - x)
    return best / 1e6


def longest_tick(starts, ends, a, b):
    best, i = 0, 0
    for s in starts:
        while i < len(ends) and ends[i] < s:
            i += 1
        if i < len(ends) and a < ends[i] <= b:
            best = max(best, ends[i] - s)
    return best / 1e6


def window(data, a, b):
    frames, starts, ends, client, *_ = data
    gc = [g for t, g in client if a <= t <= b]
    return {'tick': longest_tick(starts, ends, a, b), 'between': longest_gap(starts, a, b),
            'frame': longest_gap(frames, a, b), 'gc': (gc[-1] - gc[0]) if gc else 0}


def analyse(report):
    data = parse(report)
    events = data[4]
    at = {}
    for t, kind, rest in events:
        at.setdefault((kind, rest.split(' ')[0]), (t, rest))
    # the made-up stop begins at the control mark, so the baseline ends a moment before it
    out = {'baseline': window(data, at['mark', 'baseline'][0], at['mark', 'control'][0] - 100_000_000),
           'control': window(data, at['mark', 'control'][0] - 200_000_000, at['mark', 'controlend'][0]),
           'deaths': [], 'stalls': data[5], 'unexpected': sum(1 for e in events if e[1] == 'unexpected')}
    n = 1
    while ('kill', str(n)) in at and ('click', str(n)) in at and ('ingame', str(n)) in at:
        kill, click = at['kill', str(n)][0], at['click', str(n)][0]
        ingame, where = at['ingame', str(n)]
        d = {'screen': window(data, kill, click), 'after': window(data, click, click + AFTER * 10**9),
             'alive': (at['alive', str(n)][0] - click) / 1e9, 'ingame': (ingame - click) / 1e9,
             'from': at['kill', str(n)][1].split(' at ')[1], 'to': at.get(('where', str(n)), (0, where))[1].split(' at ')[1],
             'columns': at.get(('columns', str(n)), (0, ''))[1]}
        out['deaths'].append(d)
        n += 1
    return out


def show(folder):
    results = {}
    for report in sorted(folder.glob('*/timing.txt')):
        variant = report.parent.name.rsplit('-', 1)[0]
        results.setdefault(variant, []).append((report.parent.name, analyse(report)))
    for variant, runs in results.items():
        for name, r in runs:
            print(f'\n== {name}: {len(r["deaths"])} deaths, unexpected deaths {r["unexpected"]}')
            for label in ('baseline', 'control'):
                w = r[label]
                print(f'{label:9} tick {w["tick"]:6.0f}  between ticks {w["between"]:6.0f}  frame {w["frame"]:6.0f}  gc {w["gc"]}')
            print('death | death screen: tick between frame | after click: tick between frame gc | alive s  ingame s | moved')
            for i, d in enumerate(r['deaths'], 1):
                s, w = d['screen'], d['after']
                (x1, _, z1), (x2, _, z2) = (tuple(map(int, d[k].split(','))) for k in ('from', 'to'))
                print(f'{i:5} | {s["tick"]:6.0f} {s["between"]:6.0f} {s["frame"]:6.0f} | {w["tick"]:6.0f} {w["between"]:6.0f} '
                      f'{w["frame"]:6.0f} {w["gc"]:5} | {d["alive"]:5.2f} {d["ingame"]:5.2f} | {((x2 - x1) ** 2 + (z2 - z1) ** 2) ** 0.5:6.0f}')
        deaths = [d for _, r in runs for d in r['deaths']]
        print(f'\n## {variant}: {len(deaths)} deaths (ms: median / worst)')
        for label, key in (('death screen', 'screen'), ('after click', 'after')):
            for metric in ('tick', 'between', 'frame'):
                values = [d[key][metric] for d in deaths]
                print(f'{label:13} {metric:8} {statistics.median(values):6.0f} / {max(values):6.0f}')
        for key in ('alive', 'ingame'):
            values = [d[key] for d in deaths]
            print(f'click to {key:13} {statistics.median(values):.2f} / {max(values):.2f} s')


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument('--jar', help='btcf jar built with tools/client_shots/shots.gradle')
    ap.add_argument('--work', default='build/respawn-timing')
    ap.add_argument('--deaths', type=int, default=12)
    ap.add_argument('--runs', type=int, default=2, help='runs of each variant, taking turns')
    ap.add_argument('--variant', action='append', choices=['oat', 'nooat'], help='default both')
    ap.add_argument('--view', type=int, default=8, help='view and simulation distance')
    ap.add_argument('--timeout', type=int, default=1500, help='seconds for one run')
    ap.add_argument('--report', help='only print the numbers of a work folder')
    a = ap.parse_args()
    if a.report:
        show(pathlib.Path(a.report))
        return 0
    if not a.jar:
        raise SystemExit('--jar is needed (see the top of this file)')
    work = (ROOT / a.work).resolve()
    work.mkdir(parents=True, exist_ok=True)
    java = os.path.join(os.environ['JAVA_HOME'], 'bin', 'java') if os.environ.get('JAVA_HOME') else 'java'
    installed = boot_check.install(work / 'client', java)
    pack = bench.pack_mods(work / 'pack-mods')
    mods = [pathlib.Path(a.jar).resolve()] + sorted(pack.glob('*.jar'))
    oat = bench.one('oat/build/libs/oat-*.jar')
    ok = True
    for i in range(1, a.runs + 1):
        for variant in a.variant or ['oat', 'nooat']:
            out = work / f'{variant}-{i}'
            out.mkdir(exist_ok=True)
            ok &= run(a, java, installed, mods + ([oat] if variant == 'oat' else []), out)
    if ok:
        show(work)
    return 0 if ok else 1


if __name__ == '__main__':
    sys.exit(main())
