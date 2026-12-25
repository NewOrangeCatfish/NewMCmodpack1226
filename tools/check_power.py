#!/usr/bin/env python3
"""E9: check data/power.json. Needs no work/ folder. Exit 1 on any failure; a run that checks 0 things also fails."""
import json
import sys
from pathlib import Path

d = json.loads((Path(__file__).resolve().parent.parent / "data" / "power.json").read_text())
checks = []


def t(name, ok):
    checks.append((name, bool(ok)))


t("script completeness flag", d["_completeness_ok"])
t("all completeness entries ok (>= 8)", len(d["_completeness"]) >= 8 and all(c["ok"] for c in d["_completeness"]))
t("11 power machines covered: 9 consumers + gear box + hand crank", len(d["consumers"]) == 9 and "gear_box" in d and "hand_crank" in d)
t("3 mill sources", [s["id"] for s in d["sources"]] == ["wind_mill", "vertical_wind_mill", "water_wheel"])
t("no UNPARSED text anywhere", "UNPARSED" not in json.dumps(d))
t("axle levels 0..3, source 4", d["levels"]["axle_level_range"] == [0, 3] and d["levels"]["source_axle_block_level"] == 4)
t("chain limit is 3 axles", d["chain_limits"]["max_powered_axles_in_line_from_one_source"] == 3)
t("every consumer has a tick rate and input rule", all(c["tick_rate"] > 0 and c["input"]["expr_checked"] for c in d["consumers"]))
t("every util function lists its users or is flagged unused", all("used_by" in u for u in d["mechanical_util_functions"]))
t("platform numbers present", d["platform_system"]["numbers"]["anchor_speed_blocks_per_tick"] == 0.05)
t("evidence tags on every section that has one are non-empty", all(v["tag"] for k, v in d.items() if isinstance(v, dict) and "tag" in v))
bad = [n for n, ok in checks if not ok]
print("%d checks, %d failed" % (len(checks), len(bad)))
for n, ok in checks:
    print(("ok   " if ok else "FAIL ") + n)
sys.exit(1 if bad or not checks else 0)
