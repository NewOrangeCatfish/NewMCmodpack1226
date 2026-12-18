#!/usr/bin/env python3
"""Completeness check for data/blocks.json and data/items.json against docs/features/registry-*.tsv.
Exit code 1 if any registry row is neither extracted nor listed with a reason, or if a file holds 0 records."""
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent


def rows(p):
    out = []
    for i, line in enumerate(open(p)):
        if i == 0:
            continue
        f = line.rstrip("\n").split("\t")
        if len(f) >= 3:
            out.append((f[1], f[2]))
    return out


def check(kind, key):
    reg = rows(ROOT / ("docs/features/registry-%s.tsv" % kind))
    d = json.load(open(ROOT / ("data/%s.json" % kind)))
    recs = d[key]
    names = {r["name"] for r in recs}
    base = {re.sub(r"\[\d+\]$", "", n) for n in names}
    mats = {m["name"] for m in d.get("materials", [])}
    snds = {m["name"] for m in d.get("step_sounds", [])}
    listed = {m["field"] for m in d["registry_rows_not_extracted"]}
    covered, missing, listed_only = 0, [], []
    for field, ty in reg:
        if field in base or field in mats or field in snds:
            covered += 1
        elif field in listed:
            listed_only.append(field)
        else:
            missing.append(field)
    print("%s: registry rows %d, extracted %d, listed as not extracted %d %s, silently missing %d" % (
        kind, len(reg), covered, len(listed_only), listed_only, len(missing)))
    if missing:
        print("  MISSING:", missing)
    if len(recs) == 0:
        print("  FAIL: 0 records")
        return False
    if kind == "blocks":
        no_h = [r["name"] for r in recs if "hardness" not in r["properties"]]
        print("  blocks without a hardness property: %d %s" % (len(no_h), no_h))
        bad = [r["name"] for r in recs if isinstance(r["properties"].get("hardness"), (int, float)) and r["properties"]["hardness"] < -1]
        print("  blocks with hardness below -1: %s" % bad)
        ids = [r["id"] for r in recs if r["id"] is not None]
        dup = sorted({i for i in ids if ids.count(i) > 1})
        print("  duplicate block ids: %s" % dup)
    else:
        ids = [r["id"] for r in recs if r["id"] is not None]
        dup = sorted({i for i in ids if ids.count(i) > 1})
        print("  duplicate item ids: %s" % dup)
        unres = [r["name"] for r in recs if any(isinstance(v, dict) and "unresolved" in v for v in r["properties"].values())]
        print("  items with an unresolved property: %s" % unres)
    return not missing


ok = check("blocks", "blocks") & check("items", "items")
sys.exit(0 if ok else 1)
