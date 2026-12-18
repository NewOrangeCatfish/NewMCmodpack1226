#!/usr/bin/env python3
"""List btcf ids the recipe manifest expects that no spec or known external registration provides.
Usage: python3 -I tools/manifest_coverage.py"""
import json, os, re, sys
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "src", "main", "resources")
man = json.load(open(os.path.join(RES, "data", "btcf", "recipe_manifest.json")))
have = set()
for f, k in (("blocks.json", "blocks"), ("items.json", "items")):
    have |= {x["name"] for x in json.load(open(os.path.join(RES, "btcf_registry", f)))[k]}
ext = json.load(open(os.path.join(RES, "btcf_registry", "external.json")))
for k in ("blocks", "items"):
    have |= {x["id"] for x in ext[k]}
# ids other threads register directly in Java (power, heat, worldgen, mobs)
for d in ("power", "heat", "worldgen", "mobs"):
    base = os.path.join(ROOT, "src", "main", "java", "io", "github", "neworangecatfish", "btcf", d)
    for dp, _, fs in os.walk(base):
        for fn in fs:
            if fn.endswith(".java"):
                txt = open(os.path.join(dp, fn)).read()
                have |= set(re.findall(r'(?:BLOCKS|ITEMS|block)\.register\(\s*"([a-z0-9_]+)"', txt))
                have |= set(re.findall(r'\bblock\(\s*"([a-z0-9_]+)"', txt))
have |= {"deep_strata_stone"} | {"deep_strata_%s_ore" % o for o in "coal copper iron gold redstone lapis diamond emerald".split()}
want = {i[5:] for i in man["btcf_ids_referenced"] if i.startswith("btcf:")}
missing = sorted(want - have)
print("manifest ids", len(want), "covered", len(want) - len(missing), "missing", len(missing))
print("\n".join(missing))
sys.exit(0)
