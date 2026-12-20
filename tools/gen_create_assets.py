"""Writes the small asset set of the Create side blocks (stone and andesite hand crank, kinetic dynamo): blockstates,
models (parented to Create's own models, so no Create asset is copied), item models, loot tables and lang keys.
Run from the repo root: python3 -I tools/gen_create_assets.py   (add --check to only compare)
Create's hand crank blockstate rotations are written out here so the script needs no Create jar."""
import json
import os
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "src", "main", "resources")
CHECK = "--check" in sys.argv
changed = []


def put(rel, obj):
    path = os.path.join(RES, rel)
    text = json.dumps(obj, indent=2, ensure_ascii=False) + "\n"
    if os.path.exists(path) and open(path, encoding="utf-8").read() == text:
        return
    changed.append(rel)
    if not CHECK:
        os.makedirs(os.path.dirname(path), exist_ok=True)
        open(path, "w", encoding="utf-8").write(text)


# Create's hand crank block model points toward -Y when facing=down; these are the rotations of Create's own blockstate.
ROT = {"up": {}, "down": {"x": 180}, "north": {"x": 90}, "south": {"x": 90, "y": 180},
       "west": {"x": 90, "y": 270}, "east": {"x": 90, "y": 90}}


def crank(name, textures):
    variants = {}
    for facing, rot in ROT.items():
        for wl in ("false", "true"):
            v = {"model": f"btcf:block/{name}"}
            v.update(rot)
            variants[f"facing={facing},waterlogged={wl}"] = v
    put(f"assets/btcf/blockstates/{name}.json", {"variants": variants})
    model = {"parent": "create:block/hand_crank/block"}
    if textures:
        model["textures"] = textures
    put(f"assets/btcf/models/block/{name}.json", model)
    item = {"parent": "create:block/hand_crank/item"}
    if textures:
        item["textures"] = {k: v for k, v in textures.items() if k != "particle"}
    put(f"assets/btcf/models/item/{name}.json", item)


# Loot tables of these blocks live in the Create pack (tools/gen_create_pack.py): without Create the items do not exist and the table fails to parse.
def loot(name):
    return {"type": "minecraft:block", "pools": [{"rolls": 1.0, "bonus_rolls": 0.0,
            "entries": [{"type": "minecraft:item", "name": f"btcf:{name}"}],
            "conditions": [{"condition": "minecraft:survives_explosion"}]}]}


stone = {"0": "minecraft:block/stone", "1": "minecraft:block/stone", "particle": "minecraft:block/stone"}
crank("stone_hand_crank", stone)
crank("andesite_hand_crank", None)

# kinetic dynamo: Create's encased shaft model with a brass casing (axis states of Create's encased shaft)
put("assets/btcf/blockstates/kinetic_dynamo.json", {"variants": {
    "axis=x": {"model": "btcf:block/kinetic_dynamo", "uvlock": True, "x": 90, "y": 90},
    "axis=y": {"model": "btcf:block/kinetic_dynamo", "uvlock": True},
    "axis=z": {"model": "btcf:block/kinetic_dynamo", "uvlock": True, "x": 90, "y": 180}}})
put("assets/btcf/models/block/kinetic_dynamo.json", {"parent": "create:block/encased_shaft/block",
    "textures": {"casing": "create:block/brass_casing", "opening": "create:block/gearbox"}})
put("assets/btcf/models/item/kinetic_dynamo.json", {"parent": "create:block/encased_shaft/item",
    "textures": {"casing": "create:block/brass_casing", "opening": "create:block/gearbox"}})

lang_path = os.path.join(RES, "assets/btcf/lang/en_us.json")
lang = json.load(open(lang_path, encoding="utf-8"))
new = {
    "block.btcf.stone_hand_crank": "Stone Hand Crank",
    "block.btcf.andesite_hand_crank": "Andesite Hand Crank",
    "block.btcf.kinetic_dynamo": "Kinetic Dynamo",
    "tooltip.btcf.dynamo.rate": "Generating %s FE/t (%s%% efficiency)",
    "tooltip.btcf.dynamo.buffer": "Buffer %s / %s FE",
    "message.btcf.water_wheel_limit": "Too many water wheels on one Create network (at most %s). The last block broke.",
}
if any(lang.get(k) != v for k, v in new.items()):
    changed.append("assets/btcf/lang/en_us.json")
    if not CHECK:
        lang.update(new)
        json.dump(lang, open(lang_path, "w", encoding="utf-8"), indent=2, ensure_ascii=False)
        open(lang_path, "a", encoding="utf-8").write("\n")

print(("STALE: " if CHECK and changed else "wrote: " if changed else "up to date: ") + ", ".join(changed))
sys.exit(1 if CHECK and changed else 0)
