"""Writes techtree/pack/btcf_techtree_create: the data pack that TechTreePack adds only when Create is installed.
It switches off the recipes the Create Java replaces (BTW hand crank and saw, Create's own hand crank), adds the recipes
of the stone and andesite hand crank and the kinetic dynamo, and rewires two BTW advancements to the Create blocks
(Gets a saw: the Create mechanical saw; Cranky Business: the stone hand crank).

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

# advancements rewired to the Create side. A condition that fails would delete the advancement, but this pack only exists with Create.
saw = load_src("data/btcf/advancements/iron_age/craft_saw.json")
saw["display"]["icon"] = {"item": "create:mechanical_saw"}
saw["criteria"]["unlock"]["conditions"]["items"] = ["create:mechanical_saw"]
put("data/btcf/advancements/iron_age/craft_saw.json", saw)

adv = load_src("data/btcf/advancements/getting_started/craft_hand_crank.json")
adv["display"]["icon"] = {"item": "btcf:stone_hand_crank"}
adv["criteria"]["unlock"]["conditions"]["items"] = ["btcf:stone_hand_crank", "btcf:hand_crank"]
put("data/btcf/advancements/getting_started/craft_hand_crank.json", adv)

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
