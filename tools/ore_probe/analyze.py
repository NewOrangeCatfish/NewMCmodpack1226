#!/usr/bin/env python3
"""Counts ores in the terrain dumps written by run.sh. Needs numpy and scipy.

Usage: analyze.py build/ore_probe/<mode> [--json out.json]

Per ore: blocks and veins per chunk (a vein is a group of touching ore blocks), vein size, height range, and a
strip-mining model: a straight 1 wide, 2 high tunnel sees the ore in its two blocks and in the six blocks that touch
its floor, roof and walls. "dug per find" is solid blocks dug per new vein seen, at the best height for that ore.
"""
import gzip
import json
import pathlib
import re
import sys

import numpy as np
from scipy import ndimage

HERE = pathlib.Path(__file__).resolve().parent
AIR, WATER, LAVA = 1, 2, 3
CUBE = np.ones((3, 3, 3), dtype=bool)


def group_of(block, markers):
    if block in markers:
        return markers[block]
    namespace, path = block.split(":")
    name = re.sub(r"^(deep_strata_|deepslate_|raw_|nether_)", "", path)
    name = re.sub(r"(_ore|_block)$", "", name)
    if namespace in ("minecraft", "btcf"):
        return name
    return f"{name} ({namespace})"


def load(path):
    raw = gzip.open(path).read()
    end = raw.index(b"\n")
    head = json.loads(raw[:end])
    palette = json.loads(raw[raw.rindex(b'["'):])
    height = head["maxY"] - head["minY"]
    side = head["side"]
    size = 12 + height * 256
    areas = {}
    offset = end + 1
    while int.from_bytes(raw[offset:offset + 4], "big", signed=True) >= 0:
        area, cx, cz = (int.from_bytes(raw[offset + i:offset + i + 4], "big", signed=True) for i in (0, 4, 8))
        chunk = np.frombuffer(raw, np.uint8, height * 256, offset + 12).reshape(height, 16, 16)
        areas.setdefault(area, {})[(cx, cz)] = chunk
        offset += size
    volumes = []
    for chunks in areas.values():
        x0 = min(c[0] for c in chunks)
        z0 = min(c[1] for c in chunks)
        volume = np.zeros((height, side * 16, side * 16), np.uint8)
        for (cx, cz), chunk in chunks.items():
            volume[:, (cz - z0) * 16:(cz - z0 + 1) * 16, (cx - x0) * 16:(cx - x0 + 1) * 16] = chunk
        volumes.append(volume)
    return head, palette, volumes


def analyze(path, markers, only=None):
    head, palette, volumes = load(path)
    min_y = head["minY"]
    chunks = len(volumes) * head["side"] ** 2
    groups = {}
    for index, block in enumerate(palette[4:], 4):
        groups.setdefault(group_of(block, markers), []).append(index)
    result = {}
    for name, ids in sorted(groups.items()):
        if only and name not in only:
            continue
        labelled = []
        sizes_all, exposed_all, lava_all, ys = [], 0, 0, []
        for volume in volumes:
            mask = np.isin(volume, ids)
            labels, count = ndimage.label(mask, structure=CUBE)
            sizes = np.bincount(labels.ravel(), minlength=count + 1)
            sizes[0] = 0
            labelled.append((labels, sizes))
            sizes_all.extend(sizes[1:])
            ys.append(np.nonzero(mask)[0] + min_y)
            for value, which in ((AIR, "air"), (LAVA, "lava")):
                touching = np.unique(labels[ndimage.binary_dilation(volume == value) & mask])
                if which == "air":
                    exposed_all += len(touching)
                else:
                    lava_all += len(touching)
        sizes_all = np.array(sizes_all)
        ys = np.concatenate(ys)
        lo, hi = int(np.percentile(ys, 2)), int(np.percentile(ys, 98))
        # Strip mining at every second height in the range where the ore is.
        levels = {}
        for feet in range(max(lo - 1, min_y + 5), min(hi + 1, head["maxY"] - 3) + 1, 2):
            i = feet - min_y
            dug = finds = usable = blocks = 0
            for volume, (labels, sizes) in zip(volumes, labelled):
                slab = volume[i:i + 2, 1:-1, :]
                dug += int(np.count_nonzero((slab != AIR) & (slab != WATER) & (slab != LAVA)))
                seen = np.stack([labels[i, 1:-1], labels[i + 1, 1:-1], labels[i - 1, 1:-1], labels[i + 2, 1:-1],
                                 labels[i, :-2], labels[i, 2:], labels[i + 1, :-2], labels[i + 1, 2:]])
                for z in np.nonzero(seen.any(axis=(0, 2)))[0]:
                    found = np.unique(seen[:, z])
                    found = found[found > 0]
                    finds += len(found)
                    usable += int(np.count_nonzero(sizes[found] >= 2))
                    blocks += int(sizes[found].sum())
            if finds:
                levels[feet] = (dug / finds, dug / max(usable, 1), dug / blocks)
        if not levels:
            continue
        best = min(levels, key=lambda y: levels[y][2])
        good = [y for y in levels if levels[y][2] <= levels[best][2] * 1.5]
        result[name] = {
            "blocks_per_chunk": round(float(sizes_all.sum()) / chunks, 2),
            "veins_per_chunk": round(len(sizes_all) / chunks, 2),
            "vein_mean": round(float(sizes_all.mean()), 1),
            "vein_median": int(np.median(sizes_all)),
            "vein_2plus_pct": round(100 * float((sizes_all >= 2).mean())),
            "vein_3plus_pct": round(100 * float((sizes_all >= 3).mean())),
            "y_low": lo, "y_high": hi,
            "best_y": best, "good_y": [min(good), max(good)],
            "dug_per_find": round(levels[best][0]),
            "dug_per_2block_find": round(levels[best][1]),
            "dug_per_ore_block": round(levels[best][2], 1),
            "open_veins_per_chunk": round(exposed_all / chunks, 2),
            "lava_veins_pct": round(100 * lava_all / len(sizes_all)),
        }
    return head, chunks, result


COLUMNS = [("ore", None), ("blocks/chunk", "blocks_per_chunk"), ("veins/chunk", "veins_per_chunk"), ("vein mean", "vein_mean"),
           ("2+ %", "vein_2plus_pct"), ("3+ %", "vein_3plus_pct"), ("y", None), ("best y", "best_y"),
           ("dug/find", "dug_per_find"), ("dug/2+ find", "dug_per_2block_find"), ("dug/ore block", "dug_per_ore_block"),
           ("open veins/chunk", "open_veins_per_chunk"), ("by lava %", "lava_veins_pct")]


def table(result):
    lines = ["| " + " | ".join(c[0] for c in COLUMNS) + " |", "|" + " --- |" * len(COLUMNS)]
    for name, row in result.items():
        cells = []
        for title, key in COLUMNS:
            if title == "ore":
                cells.append(name)
            elif title == "y":
                cells.append(f"{row['y_low']} to {row['y_high']}")
            else:
                cells.append(str(row[key]))
        lines.append("| " + " | ".join(cells) + " |")
    return "\n".join(lines)


def main():
    prefix = sys.argv[1]
    ores = json.loads((HERE / "ores.json").read_text())
    markers = {o["marker"]: o.get("as", name) for name, o in ores.items()}
    out = {}
    for dim in ("overworld", "nether"):
        head, chunks, result = analyze(f"{prefix}.{dim}.bin.gz", markers)
        print(f"\n## {dim}: {chunks} chunks, seed {head['seed']}\n")
        print(table(result))
        out[dim] = result
    if "--json" in sys.argv:
        pathlib.Path(sys.argv[sys.argv.index("--json") + 1]).write_text(json.dumps(out, indent=2) + "\n")


if __name__ == "__main__":
    main()
