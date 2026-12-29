#!/usr/bin/env python3
"""The production Forge client (the built jar, other mods' jars beside it) driven by the screenshot commands of ClientShots.

The dev client (run.sh) cannot load JEI, and the other mods only renamed. This one takes the jars players install.
Build a jar that holds the driver first; NEVER ship that jar:
    ./gradlew -I tools/client_shots/shots.gradle assemble
    python3 -I tools/client_shots/prod.py --extra-mods DIR        (runs until a "quit" command)
Then append commands to WORK/shots.cmds (see ClientShots.java and JeiShots.java).
Two players: start a second one with --work OTHER --name Guest, `lan 25599` on the first and `join 25599` on the second. The log is WORK/game.log, pictures are
in WORK/game/screenshots/. The game folder is kept between runs; --fresh empties it. Nightmare Mode is on for new worlds.
No Minecraft account, no EULA.
"""
import argparse, glob, os, pathlib, shutil, subprocess, sys

sys.path.append(str(pathlib.Path(__file__).resolve().parent))
import boot_check


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--extra-mods', help='folder of other mod jars to load too')
    ap.add_argument('--work', default='build/client-prod')
    ap.add_argument('--fresh', action='store_true')
    ap.add_argument('--name', default='Dev', help='the offline player name; a second client (its own --work) joins a `lan` host')
    ap.add_argument('--trial', action='store_true', help="the End fight trial on for new worlds, as the installer's Ice and Fire choice does")
    a = ap.parse_args()
    jars = [j for j in glob.glob('build/libs/btcf-*.jar') if not j.endswith('-unobfuscated.jar')]
    if len(jars) != 1:
        raise SystemExit(f'need exactly one built jar: {jars}')
    work = pathlib.Path(a.work).resolve()
    work.mkdir(parents=True, exist_ok=True)
    java = os.path.join(os.environ['JAVA_HOME'], 'bin', 'java') if os.environ.get('JAVA_HOME') else 'java'
    mc, van, forge, classpath = boot_check.install(work, java)
    game = work / 'game'
    if a.fresh:
        shutil.rmtree(game, ignore_errors=True)
    shutil.rmtree(game / 'mods', ignore_errors=True)
    for d in ('mods', 'natives', 'defaultconfigs'):
        (game / d).mkdir(parents=True, exist_ok=True)
    for jar in jars + (glob.glob(os.path.join(a.extra_mods, '*.jar')) if a.extra_mods else []):
        shutil.copy(jar, game / 'mods')
    shutil.copy('tools/modpack/btcf-server.toml', game / 'defaultconfigs')
    if a.trial:
        with (game / 'defaultconfigs' / 'btcf-server.toml').open('a') as f:
            f.write('[endfight]\n\telemental-trial = true\n\temperor-rules = true\n')
    if not (game / 'options.txt').exists():
        (game / 'options.txt').write_text('onboardAccessibility:false\nskipMultiplayerWarning:true\ntutorialStep:none\n'
                                          'pauseOnLostFocus:false\nsoundCategory_master:0.0\njoinedFirstServer:true\n'
                                          'guiScale:2\nrenderDistance:5\nsimulationDistance:5\nmaxFps:20\nenableVsync:false\n')
    cmds = work / 'shots.cmds'
    cmds.write_text('')
    env = dict(os.environ, LIBGL_ALWAYS_SOFTWARE='1', BTCF_SHOTS=str(cmds))
    cmd = boot_check.command(java, mc, game, van, forge, classpath, a.name)
    cmd[1] = '-Xmx5G'
    if not env.get('DISPLAY'):
        cmd = ['xvfb-run', '-a', '-s', '-screen 0 854x480x24'] + cmd
    with (work / 'game.log').open('w') as log:
        sys.exit(subprocess.call(cmd, cwd=game, env=env, stdout=log, stderr=subprocess.STDOUT))


if __name__ == '__main__':
    main()
