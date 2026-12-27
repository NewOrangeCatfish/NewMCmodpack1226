#!/usr/bin/env python3
"""Writes the measured drawing sizes of every mob (oat/src/main/resources/oat/hiding/reach.properties) from zoo reports.

Usage (from the repository root): python3 -I oat/tools/write_reach.py build/oat-hiding/zoo/zoo.txt [more reports]
Each kind keeps the largest value seen in any report and in the file that is already there, so a run can only widen.
--replace starts from an empty file instead.
"""
import pathlib, sys

FILE = pathlib.Path(__file__).resolve().parents[1] / 'src/main/resources/oat/hiding/reach.properties'
HEAD = ('# How far each mob draws from its feet at normal size: sideways (any facing), below, above. Measured, not chosen:\n'
        '# oat/tools/hiding_check.py --scene zoo, then oat/tools/write_reach.py. A kind that is missing is never hidden.\n')


def main():
    args = [a for a in sys.argv[1:] if a != '--replace']
    sizes = {}
    if FILE.exists() and '--replace' not in sys.argv:
        for line in FILE.read_text().splitlines():
            if line and not line.startswith('#'):
                key, value = line.split('=', 1)
                sizes[key.replace('\\:', ':')] = [float(v) for v in value.split(',')]
    before = len(sizes)
    found = 0
    for report in args:
        for line in pathlib.Path(report).read_text().splitlines():
            if line.startswith('REACH '):
                _, key, *values = line.split()
                old = sizes.get(key, [0.0, 0.0, 0.0])
                sizes[key] = [max(a, float(b)) for a, b in zip(old, values)]
                found += 1
    if not found:
        raise SystemExit('no REACH lines in the reports: nothing written')
    FILE.parent.mkdir(parents=True, exist_ok=True)
    body = ''.join(f'{k.replace(":", chr(92) + ":")}={v[0]:.2f},{max(v[1], 0):.2f},{v[2]:.2f}\n' for k, v in sorted(sizes.items()))
    FILE.write_text(HEAD + body)
    print(f'{FILE}: {len(sizes)} kinds ({before} before)')


if __name__ == '__main__':
    main()
