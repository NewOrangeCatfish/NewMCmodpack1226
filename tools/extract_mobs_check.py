#!/usr/bin/env python3 -I
"""Check data/trades.json and data/mobs.json completeness flags. Exit 1 on any failure."""
import json, sys
from pathlib import Path
R = Path(__file__).resolve().parent.parent
t = json.load(open(R / "data/trades.json"))
m = json.load(open(R / "data/mobs.json"))
c, k = t["completeness_check"], m["completeness_check"]
fails = []
for key in ("names_match", "terminals_match", "variants_match_build_calls", "every_profession_has_level_up_1_to_4"):
    if not c[key]:
        fails.append("trades: " + key)
if c["unresolved_item_refs"]:
    fails.append("trades: unresolved item refs")
if sorted(c["defaults"]) != ["blacksmith", "butcher", "farmer", "librarian", "priest"]:
    fails.append("trades: not one default per profession")
for key in ("patched_classes_without_a_record", "registry_mobs_without_a_record", "records_without_hand_written_notes"):
    if k[key]:
        fails.append("mobs: %s %s" % (key, k[key]))
if k["mob_records"] < 31:
    fails.append("mobs: fewer than 31 records")
flat = sum(1 for _ in t["trades"])
print("trades entries:", flat, "mob records:", k["mob_records"], "spawn rows:", k["spawn_list_rows"])
print("FAIL" if fails else "OK", fails)
sys.exit(1 if fails else 0)
