#!/usr/bin/env python3
"""The check of the two item drawing fixes (drawing.itemquads, drawing.itemsort): the real client with the built jars and
the full pack.

Usage (from the repository root, after `./gradlew build` and `./gradlew -p oat build`):
    python3 -I oat/tools/items_check.py

Writes every item of the pack and thousands of made-up faces with the fixes on and off and compares the bytes, compares the
order of see-through faces, takes the same pictures of a Create base both ways, and times both. Any differing byte or pixel
fails the run. Needs what oat/tools/bench.py needs. No account, no EULA. See docs/threads/create-drawing.md.
"""
import argparse, os, pathlib, re, sys

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
import bench  # noqa: E402
import hiding_check  # noqa: E402


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument('--work', default=str(bench.ROOT / 'build' / 'oat-items'))
    ap.add_argument('--timeout', type=int, default=2400)
    a = ap.parse_args()
    a.flywheel_off, a.only = False, ''
    work = pathlib.Path(a.work).resolve()
    work.mkdir(parents=True, exist_ok=True)
    java = os.path.join(os.environ['JAVA_HOME'], 'bin', 'java') if os.environ.get('JAVA_HOME') else 'java'
    installed = bench.boot_check.install(work / 'client', java)
    mods = [bench.one('build/libs/btcf-*.jar'), bench.one('oat/build/libs/oat-*.jar')]
    mods += sorted(bench.pack_mods(work / 'pack-mods').glob('*.jar'))
    if not hiding_check.run(a, java, installed, mods, 'items', work / 'items'):
        sys.exit(1)
    text = (work / 'items' / 'items.txt').read_text()
    bad = []
    for name, least in (('ITEMS', 500), ('MADEUP', 1000), ('ORDER', 100), ('PICTURES', 3)):
        found = re.search(name + r' (?:compared )?(\d+), (?:with a )?(?:different|difference) (\d+)', text)
        if not found or int(found[1]) < least:
            bad.append(f'{name}: nothing was tested')
        elif int(found[2]):
            bad.append(f'{name}: {found[2]} differ')
    short = re.search(r'faces written the short way (\d+)', text)
    if not short or int(short[1]) == 0:
        bad.append('the short writing never ran')
    counted = re.search(r'sorted the short way (\d+)', text)
    if not counted or int(counted[1]) == 0:
        bad.append('the short sorting never ran')
    print('items check: ' + ('FAILED: ' + '; '.join(bad) if bad else 'passed'))
    sys.exit(1 if bad else 0)


if __name__ == '__main__':
    main()
