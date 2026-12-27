"""Writes techtree/pack/btcf_techtree_create: the data pack that TechTreePack adds only when Create is installed.
It switches off the recipes the Create Java replaces (BTW hand crank, saw and mill stone, Create's own hand crank), adds the recipes
of the stone and andesite hand crank and the kinetic dynamo, lets the Create saw be crafted from iron ingots, and rewires BTW advancements to the Create blocks
(saw, millstone, windmill, water wheel, hand crank), switches off the BTW axle network recipes and makes Create gearboxes need hemp rope.

Run from the repo root: python3 -I tools/gen_create_pack.py   (--check compares only)
"""
import json
import os
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "techtree", "pack", "btcf_techtree_create")
SRC = os.path.join(ROOT, "src", "main", "resources")
FALSE = [{"type": "forge:false"}]
CREATE = [{"type": "forge:mod_loaded", "modid": "create"}]
CREATE_MEK = CREATE + [{"type": "forge:mod_loaded", "modid": "mekanism"}]

files = {}


def put(rel, obj):
    files[rel] = json.dumps(obj, indent=1, ensure_ascii=False) + "\n"


def load_src(rel):
    with open(os.path.join(SRC, rel), encoding="utf-8") as f:
        return json.load(f)


put("pack.mcmeta", {"pack": {"pack_format": 15, "description": "Better Than Catfish: Create powered machines, hand cranks and the kinetic dynamo. Added only when Create is installed."}})

# switched off
put("data/btcf/recipes/crafting/shaped/0140_hand_crank.json", {"conditions": FALSE})  # replaced by the stone hand crank (same recipe)
put("data/btcf/recipes/crafting/shaped/0173_saw.json", {"conditions": FALSE})  # the Create saw replaces the BTW saw
put("data/create/recipes/crafting/kinetics/hand_crank.json", {"conditions": FALSE})  # replaced by the andesite hand crank (same recipe)
put("data/btcf/recipes/crafting/shaped/0141_millstone.json", {"conditions": FALSE})  # the Create millstone replaces the BTW mill stone

# the BTW axle network is replaced by Create shafts: axle, gear box, clutch, windmills and water wheel can no longer be crafted
# (the blocks stay registered so old worlds load; they are hidden from the creative tabs in PowerRegistry)
for n in ("0137_axle", "0138_gear_box", "0139_redstone_clutch", "0197_water_wheel", "0199_windmill", "0218_vertical_windmill"):
    put(f"data/btcf/recipes/crafting/shaped/{n}.json", {"conditions": FALSE})

# Create gearboxes need hemp rope (btcf:rope) in two corners. The two conversion recipes (gearbox <-> vertical gearbox, 1 to 1) stay.
ANDESITE = {"B": {"item": "create:andesite_casing"}, "C": {"item": "create:cogwheel"}, "R": {"item": "btcf:rope"}}
put("data/create/recipes/crafting/kinetics/gearbox.json", {"conditions": CREATE, "type": "minecraft:crafting_shaped", "category": "misc",
    "key": ANDESITE, "pattern": [" C ", "CBC", "RCR"], "result": {"item": "create:gearbox"}, "show_notification": True})
put("data/create/recipes/crafting/kinetics/vertical_gearbox.json", {"conditions": CREATE, "type": "minecraft:crafting_shaped", "category": "misc",
    "key": ANDESITE, "pattern": ["C C", "RBR", "C C"], "result": {"item": "create:vertical_gearbox"}, "show_notification": True})

# The Create saw replaces the BTW saw, so it has to be craftable first. BTW makes iron blocks only by piston packing, a piston
# needs wooden sidings, sidings need a saw, the saw needed iron sheets from a Mechanical Press and the press needs an iron block:
# a loop with no way in. The saw takes iron ingots in place of its three sheets (the same metal). The press is unchanged.
put("data/create/recipes/crafting/kinetics/mechanical_saw.json", {"conditions": CREATE, "type": "minecraft:crafting_shaped", "category": "misc",
    "key": {"A": {"tag": "forge:ingots/iron"}, "C": {"item": "create:andesite_casing"}},
    "pattern": [" A ", "AAA", " C "], "result": {"item": "create:mechanical_saw"}, "show_notification": True})

# loot tables of the Create blocks (the items exist only with Create, so a table in the main data would fail to parse without it)
for name in ("stone_hand_crank", "andesite_hand_crank", "kinetic_dynamo"):
    put(f"data/btcf/loot_tables/blocks/{name}.json", {"type": "minecraft:block", "pools": [{"rolls": 1.0, "bonus_rolls": 0.0,
        "entries": [{"type": "minecraft:item", "name": f"btcf:{name}"}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})

# the BTW hand crank recipe, now giving the stone hand crank
crank = load_src("data/btcf/recipes/crafting/shaped/0140_hand_crank.json")
crank["result"] = {"item": "btcf:stone_hand_crank"}
crank["conditions"] = CREATE + [c for c in crank["conditions"] if c.get("item") != "btcf:hand_crank"]
crank.pop("btcf", None)
put("data/btcf_techtree/recipes/create/stone_hand_crank.json", crank)

# Create's hand crank recipe (planks and an andesite alloy), giving the andesite hand crank
put("data/btcf_techtree/recipes/create/andesite_hand_crank.json", {
    "conditions": CREATE,
    "type": "minecraft:crafting_shaped",
    "category": "misc",
    "pattern": ["CCC", "  A"],
    "key": {"A": {"item": "create:andesite_alloy"}, "C": {"tag": "minecraft:planks"}},
    "result": {"item": "btcf:andesite_hand_crank"}})

# the dynamo: needs a second energy core blueprint (the first opens the metallurgic infuser), so it needs Mekanism too
put("data/btcf_techtree/recipes/create/kinetic_dynamo.json", {
    "conditions": CREATE_MEK,
    "type": "minecraft:crafting_shapeless",
    "category": "misc",
    "ingredients": [{"item": "create:brass_casing"}, {"item": "create:shaft"}, {"item": "create:electron_tube"},
                    {"item": "btcf:energy_core_blueprint"}],
    "result": {"item": "btcf:kinetic_dynamo"}})

# the BTW mill stone is replaced by the Create millstone: its 19 recipes become create:milling recipes (same results, merged
# into at most 4 result lines). Create's own recipes for the same inputs are switched off so BTW's results win.
MILL_TIME = 100
CREATE_MILLING_SAME_INPUT = {"minecraft:wheat": "wheat", "minecraft:poppy": "poppy", "minecraft:dandelion": "dandelion",
                             "minecraft:sugar_cane": "sugar_cane", "minecraft:bone": "bone"}
mill_dir = os.path.join(SRC, "data", "btcf", "recipes", "mill_stone")


def milling(r, fn):
    assert len(r["inputs"]) == 1, fn
    ing = r["inputs"][0]
    merged = {}
    for o in r["outputs"]:
        merged[o["item"]] = merged.get(o["item"], 0) + o.get("count", 1)
    assert len(merged) <= 4, fn
    results = []
    for item, count in merged.items():
        e = {"item": item}
        if count > 1:
            e["count"] = count
        results.append(e)
    return {"conditions": CREATE, "type": "create:milling", "ingredients": [ing], "processingTime": MILL_TIME, "results": results}


n_mill = 0
for fn in sorted(os.listdir(mill_dir)):
    r = load_src(f"data/btcf/recipes/mill_stone/{fn}")
    put(f"data/btcf_techtree/recipes/create/millstone/{fn}", milling(r, fn))
    n_mill += 1
    ing = r["inputs"][0]
    if ing.get("item") in CREATE_MILLING_SAME_INPUT:
        put(f"data/create/recipes/milling/{CREATE_MILLING_SAME_INPUT[ing['item']]}.json", {"conditions": FALSE})
assert n_mill == 19, n_mill
# Mill stone recipes written by hand sit outside mill_stone/ (the Nightmare ones). They are replaced under their own id, so the
# "nightmare_" prefix still hides them while Nightmare Mode is off.
for fn in sorted(os.listdir(os.path.join(SRC, "data", "btcf", "recipes"))):
    if fn.endswith(".json"):
        r = load_src(f"data/btcf/recipes/{fn}")
        if r.get("type") == "btcf:mill_stone":
            put(f"data/btcf/recipes/{fn}", milling(r, fn))
# BTW coal dust grinds the whole minecraft:coals tag; Create's own coal and charcoal milling recipes take the same input, so they are
# switched off too (a second recipe for one input makes the result depend on load order).
for name in ("coal", "charcoal"):
    put(f"data/create/recipes/milling/{name}.json", {"conditions": FALSE})

# advancements rewired to the Create side. A condition that fails would delete the advancement, but this pack only exists with Create.
saw = load_src("data/btcf/advancements/iron_age/craft_saw.json")
saw["display"]["icon"] = {"item": "create:mechanical_saw"}
saw["criteria"]["unlock"]["conditions"]["items"] = ["create:mechanical_saw"]
put("data/btcf/advancements/iron_age/craft_saw.json", saw)

mill = load_src("data/btcf/advancements/getting_started/craft_millstone.json")
mill["display"]["icon"] = {"item": "create:millstone"}
mill["criteria"]["unlock"]["conditions"]["items"] = ["create:millstone"]
put("data/btcf/advancements/getting_started/craft_millstone.json", mill)

adv = load_src("data/btcf/advancements/getting_started/craft_hand_crank.json")
adv["display"]["icon"] = {"item": "btcf:stone_hand_crank"}
adv["criteria"]["unlock"]["conditions"]["items"] = ["btcf:stone_hand_crank", "btcf:hand_crank"]
put("data/btcf/advancements/getting_started/craft_hand_crank.json", adv)

# Windmill and Water Wheel advancements now watch the Create items (parents and requirements are untouched)
for name, items, icon in (("craft_windmill", ["create:windmill_bearing"], "create:windmill_bearing"),
                          ("craft_water_wheel", ["create:water_wheel", "create:large_water_wheel"], "create:water_wheel")):
    a = load_src(f"data/btcf/advancements/iron_age/{name}.json")
    a["display"]["icon"] = {"item": icon}
    a["criteria"]["unlock"]["conditions"]["items"] = items
    put(f"data/btcf/advancements/iron_age/{name}.json", a)

# the farmer buys a water wheel for 3 emeralds: with Create he buys the Create one
farmer = load_src("data/btcf/btcf_trades/farmer.json")
n_wheel = 0
def swap_wheel(o):
    global n_wheel
    if isinstance(o, dict):
        for k, v in o.items():
            if v == "btcf:water_wheel":
                o[k] = "create:water_wheel"
                n_wheel += 1
            else:
                swap_wheel(v)
    elif isinstance(o, list):
        for v in o:
            swap_wheel(v)
swap_wheel(farmer)
assert n_wheel == 1, n_wheel
n_mill_trade = 0
def swap_mill(o):
    global n_mill_trade
    if isinstance(o, dict):
        for k, v in o.items():
            if v == "btcf:millstone":
                o[k] = "create:millstone"
                n_mill_trade += 1
            else:
                swap_mill(v)
    elif isinstance(o, list):
        for v in o:
            swap_mill(v)
swap_mill(farmer)
assert n_mill_trade == 2, n_mill_trade  # BTW's trade and Nightmare's
put("data/btcf/btcf_trades/farmer.json", farmer)

# the butcher buys a saw for 2 emeralds: with Create he buys the Create saw instead (the BTW saw can no longer be crafted)
trades = load_src("data/btcf/btcf_trades/butcher.json")
changed = 0
def swap(o):
    global changed
    if isinstance(o, dict):
        for k, v in o.items():
            if v == "btcf:saw":
                o[k] = "create:mechanical_saw"
                changed += 1
            else:
                swap(v)
    elif isinstance(o, list):
        for v in o:
            swap(v)
swap(trades)
assert changed == 1, changed
put("data/btcf/btcf_trades/butcher.json", trades)


def main():
    stale = []
    for rel, text in files.items():
        path = os.path.join(OUT, rel)
        if not os.path.exists(path) or open(path, encoding="utf-8").read() != text:
            stale.append(rel)
    present = set()
    for dp, _, fs in os.walk(OUT):
        for f in fs:
            present.add(os.path.relpath(os.path.join(dp, f), OUT))
    stale += ["extra " + p for p in sorted(present - set(files))]
    if "--check" in sys.argv:
        print("STALE: " + ", ".join(stale) if stale else f"CHECK OK: {len(files)} files")
        return 1 if stale else 0
    for p in sorted(present - set(files)):
        os.remove(os.path.join(OUT, p))
    for rel, text in files.items():
        path = os.path.join(OUT, rel)
        os.makedirs(os.path.dirname(path), exist_ok=True)
        with open(path, "w", encoding="utf-8") as f:
            f.write(text)
    print(f"wrote {len(files)} files")
    return 0


if __name__ == "__main__":
    sys.exit(main())
