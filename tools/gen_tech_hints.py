#!/usr/bin/env python3
"""Writes src/main/resources/assets/btcf/techtree_hints.json from techtree/spec/gates.json and eras.json.

  python3 -I tools/gen_tech_hints.py          write the file
  python3 -I tools/gen_tech_hints.py --check  exit 1 if the committed file is stale

One entry per item whose recipe is added or replaced by an era gate: {"era": "T3", "needs": ["minecraft:ender_eye"]}. The client shows it as a tooltip line (also in JEI),
so a player sees why an item has no recipe yet. Names only, no assets.
"""
import json
import os
import sys
sys.dont_write_bytecode = True

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SPEC = os.path.join(ROOT, "techtree", "spec")
OUT = os.path.join(ROOT, "src", "main", "resources", "assets", "btcf", "techtree_hints.json")

# Eras that get a hint. The texts are lang keys tooltip.btcf.era.<id> and tooltip.btcf.era.<id>.opens.
ERAS = {"T1", "T2", "T3", "T4", "T5"}
# Key items the auto-detection above cannot see (they are not in tools/../eras.json "keys").
EXTRA_NEEDS = {"mekanism:metallurgic_infuser": ["btcf:energy_core_blueprint"]}


def items_in(o, out):
    if isinstance(o, dict):
        if isinstance(o.get("item"), str):
            out.append(o["item"])
        for v in o.values():
            items_in(v, out)
    elif isinstance(o, list):
        for v in o:
            items_in(v, out)


def result_item(recipe):
    r = recipe.get("result")
    if isinstance(r, dict):
        return r.get("item")
    if isinstance(r, str):
        return r
    return None


def build():
    eras = json.load(open(os.path.join(SPEC, "eras.json")))["eras"]
    keys = {e["id"]: e["keys"] for e in eras}
    all_keys = {k for ks in keys.values() for k in ks}
    hints = {}
    for g in json.load(open(os.path.join(SPEC, "gates.json")))["gates"]:
        if g["action"] == "disable" or "recipe" not in g or g["era"] not in ERAS:
            continue
        item = result_item(g["recipe"])
        if not item:
            continue
        ing = []
        items_in(g["recipe"].get("ingredients", g["recipe"].get("key", [])), ing)
        needs = sorted({i for i in ing if i in all_keys} | set(EXTRA_NEEDS.get(item, [])))
        entry = {"era": g["era"], "needs": needs}
        old = hints.get(item)
        if old is None or g["era"] > old["era"]:  # an item with several gates shows the latest era
            hints[item] = entry
    return {k: hints[k] for k in sorted(hints)}


def main():
    text = json.dumps(build(), indent=2, sort_keys=True) + "\n"
    if "--check" in sys.argv:
        cur = open(OUT).read() if os.path.exists(OUT) else ""
        if cur != text:
            print("techtree_hints.json is stale: run python3 -I tools/gen_tech_hints.py")
            sys.exit(1)
        print("techtree_hints.json ok")
        return
    with open(OUT, "w") as f:
        f.write(text)
    print("wrote", OUT)


main()
