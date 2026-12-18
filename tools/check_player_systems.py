#!/usr/bin/env python3
"""Check data/player-systems.json on its own (no work/ needed): shape, counts and internal consistency.

The extractor (tools/extract_player_systems.py) checks the file against the BTW source while it writes it.
This checker re-checks what can be checked from the JSON alone, so CI or a reviewer can run it cheaply.
Exit 1 on any problem. A run that checks nothing counts as failed.
"""
import json, sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
d = json.load(open(ROOT / "data" / "player-systems.json", encoding="utf8"))
errs, checks = [], 0


def ok(cond, msg):
    global checks
    checks += 1
    if not cond:
        errs.append(msg)


ef = d["status_ladders"]["effects"]
cats = d["status_ladders"]["categories"]
ok(cats == ["gloom", "hunger", "health", "fat"], "categories %s" % cats)
want = {"gloom": 3, "hunger": 5, "health": 5, "fat": 4}
for c, n in want.items():
    lv = sorted(e["level"] for e in ef if e["category"] == c)
    ok(lv == list(range(1, n + 1)), "%s levels %s" % (c, lv))
ok(len(ef) == sum(want.values()), "17 effects expected")
for e in ef:
    ok(e["lang_key"] in d["lang"], "lang " + e["lang_key"])
    ok(0 < e["effectiveness_multiplier"] <= 1, "multiplier " + e["name"])
# ladders are monotone: higher level never has a larger multiplier within a category
for c in ("hunger", "health", "fat"):
    m = [e["effectiveness_multiplier"] for e in sorted((e for e in ef if e["category"] == c), key=lambda e: e["level"])]
    ok(m == sorted(m, reverse=True), c + " multipliers not non-increasing")
# difficulty modes
modes = {m["id"]: m for m in d["difficulty"]["modes"]}
ok(set(modes) == {"btw:standard", "btw:relaxed", "btw:hostile", "btw:classic", "btw:hostile_locked"}, "difficulty ids %s" % sorted(modes))
names = {p["name"] for p in d["difficulty"]["parameters"]}
ok(len(names) == len(d["difficulty"]["parameters"]), "duplicate parameter")
for m in modes.values():
    ok(set(m["effective"]) == names, "effective params of " + m["id"])
    for c in ("hunger", "health", "fat"):
        rows = m["status_ladder_bounds"][c]
        ok(len(rows) == want[c], "bounds rows " + m["id"] + c)
        for r in rows:
            ok(r["value_above"] < r["value_at_most"], "empty band %s %s %s" % (m["id"], c, r["name"]))
ok(modes["btw:classic"]["effective"]["StatusEffectGap"] == 10, "classic gap")
ok(modes["btw:hostile_locked"]["effective"]["IsRestricted"] is True, "hostile_locked restricted")
# the standard bands the docs quote
std = {r["name"]: (r["value_above"], r["value_at_most"]) for r in modes["btw:standard"]["status_ladder_bounds"]["hunger"]}
ok(std["peckish"] == (18, 24) and std["starving"] == (-6, 0), "standard hunger bands")
# commands, beacons
ok(sorted(c["name"] for c in d["commands"]) == ["difficulty", "global", "loc", "panorama", "setworldspawn"], "commands")
ok(len(d["beacons"]["effects"]) == 13 and len(d["beacons"]["block_effects"]) == 14, "beacon counts")
consts = {e["constant"] for e in d["beacons"]["effects"]}
for r in d["beacons"]["block_effects"]:
    ok(r["effect"] in consts, "beacon row effect " + r["effect"])
ok(d["beacons"]["range_per_level_blocks"] == [0, 20, 40, 80, 160], "beacon ranges")
# extractor result and counts
ok(d["checks"]["result"] == "OK", "extractor result")
c = d["checks"]["counts"]
ok(c["difficulty_parameters"] == len(d["difficulty"]["parameters"]) and c["status_effects"] == len(ef), "counts block")
ok(c["bytecode_bound_values"] == len(d["checks"]["bytecode_bound_values"]) and c["bytecode_bound_values"] > 0, "bound values")
if errs or checks == 0:
    print("CHECK FAILED (%d checks, %d problems):" % (checks, len(errs)))
    for e in errs:
        print(" -", e)
    sys.exit(1)
print("CHECK OK: %d checks passed (%d status effects, %d difficulty parameters, %d modes, %d bytecode-bound values)" % (checks, len(ef), len(names), len(modes), c["bytecode_bound_values"]))
