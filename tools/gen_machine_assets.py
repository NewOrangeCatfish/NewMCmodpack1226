#!/usr/bin/env python3 -I
"""Generates the resource files of the powered machines (blockstates, models, loot tables, tags, lang) and
copies the BTW CE textures they use (CC BY 4.0, registered in CREDITS.md). Run from the repo root after
tools/decompile_btw.sh (needs work/jar for the textures). Output is committed, the build does not need work/.

  python3 -I tools/gen_machine_assets.py
"""
import json
import os
import shutil
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "src/main/resources")
ASSETS = os.path.join(RES, "assets/btcf")
DATA = os.path.join(RES, "data/btcf")
BTW_TEX = os.path.join(ROOT, "work/jar/assets/btw/textures/blocks")
MC = "minecraft"


def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w") as f:
        json.dump(obj, f, indent=2, sort_keys=False)
        f.write("\n")


copied = set()
KEEP_LOOT = {"saw", "hopper"}


def tex(name):
    """Copy a BTW texture (and its .mcmeta) and return its btcf resource name."""
    if name not in copied:
        src = os.path.join(BTW_TEX, name + ".png")
        if not os.path.exists(src):
            sys.exit("missing BTW texture " + src + " (run tools/decompile_btw.sh first)")
        dst = os.path.join(ASSETS, "textures/block", name + ".png")
        os.makedirs(os.path.dirname(dst), exist_ok=True)
        shutil.copyfile(src, dst)
        if os.path.exists(src + ".mcmeta"):
            shutil.copyfile(src + ".mcmeta", dst + ".mcmeta")
        copied.add(name)
    return "btcf:block/" + name


def model(name, obj):
    write(os.path.join(ASSETS, "models/block", name + ".json"), obj)


def item_model(name, parent=None):
    write(os.path.join(ASSETS, "models/item", name + ".json"), {"parent": parent or "btcf:block/" + name})


def loot_self(name):
    if os.path.exists(os.path.join(DATA, "loot_tables/blocks", name + ".json")) and name in KEEP_LOOT:
        return  # the blocks thread's generator writes the BTW drop rules (wrong tool drops the parts) for these
    write(os.path.join(DATA, "loot_tables/blocks", name + ".json"), {
        "type": "minecraft:block",
        "pools": [{"rolls": 1.0, "bonus_rolls": 0.0,
                   "entries": [{"type": "minecraft:item", "name": "btcf:" + name}],
                   "conditions": [{"condition": "minecraft:survives_explosion"}]}],
    })


def faced_cube(name, front, side, top, bottom, back=None):
    """Cube whose front is north (rotate with blockstate y/x). Models: faces named by texture variables."""
    textures = {"front": front, "side": side, "top": top, "bottom": bottom, "particle": side}
    faces = {"north": {"texture": "#front"}, "south": {"texture": "#back" if back else "#side"},
             "east": {"texture": "#side"}, "west": {"texture": "#side"},
             "up": {"texture": "#top"}, "down": {"texture": "#bottom"}}
    if back:
        textures["back"] = back
    model(name, {"textures": textures,
                 "elements": [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": faces}]})


FACING6 = {
    "down": {"x": 90}, "up": {"x": 270}, "north": {}, "south": {"y": 180}, "west": {"y": 270}, "east": {"y": 90},
}


def facing_states(name, extra=None):
    """Blockstate with variants for facing (and optional extra property values -> model suffix)."""
    variants = {}
    extra = extra or {"": None}
    for facing, rot in FACING6.items():
        for key, suffix in extra.items():
            k = "facing=" + facing + ("," + key if key else "")
            v = {"model": "btcf:block/" + name + (suffix or "")}
            v.update(rot)
            variants[k] = v
    write(os.path.join(ASSETS, "blockstates", name + ".json"), {"variants": variants})


def simple_state(name, model_name=None):
    write(os.path.join(ASSETS, "blockstates", name + ".json"), {"variants": {"": {"model": "btcf:block/" + (model_name or name)}}})


names = {
    "millstone": "Millstone", "saw": "Saw", "turntable": "Turntable", "hopper": "Hopper",
    "block_dispenser": "Block Dispenser", "detector_block": "Detector Block", "detector_logic": "Detector Logic",
    "lens": "Lens", "buddy_block": "Buddy Block", "light_block": "Light Block",
}

# ---- millstone (animated powered textures are 16x256 strips with .mcmeta) ----
for state, suffix in (("false", ""), ("true", "_powered")):
    model("millstone" + suffix, {"parent": "minecraft:block/cube_bottom_top", "textures": {
        "top": tex("millstone_top" + suffix.replace("_powered", "_powered")),
        "bottom": tex("millstone_bottom" + suffix),
        "side": tex("millstone" + suffix), "particle": tex("millstone")}})
write(os.path.join(ASSETS, "blockstates/millstone.json"), {"variants": {
    "powered=false": {"model": "btcf:block/millstone"}, "powered=true": {"model": "btcf:block/millstone_powered"}}})
item_model("millstone")

# ---- turntable ----
model("turntable", {"parent": "minecraft:block/cube_bottom_top", "textures": {
    "top": tex("turntable_top"), "bottom": tex("turntable_bottom"), "side": tex("turntable"), "particle": tex("turntable")}})
write(os.path.join(ASSETS, "blockstates/turntable.json"), {"variants": {
    "powered=%s,setting=%d" % (on, s): {"model": "btcf:block/turntable"} for on in ("false", "true") for s in range(4)}})
item_model("turntable")

# ---- saw: base on the back three quarters, thin blade on the front quarter (blade side = facing) ----
for suffix, blade in (("", "saw_blade"), ("_powered", "saw_blade_powered")):
    model("saw" + suffix, {"textures": {"front": tex("saw_front"), "back": tex("saw_back"), "side": tex("saw"),
                                         "blade": tex(blade), "particle": tex("saw")},
                           "elements": [
        {"from": [0, 0, 4], "to": [16, 16, 16], "faces": {
            "north": {"texture": "#front"}, "south": {"texture": "#back"}, "east": {"texture": "#side"},
            "west": {"texture": "#side"}, "up": {"texture": "#side"}, "down": {"texture": "#side"}}},
        {"from": [3, 7.9, 0], "to": [13, 8.1, 4], "faces": {
            "up": {"texture": "#blade", "uv": [3, 0, 13, 4]}, "down": {"texture": "#blade", "uv": [3, 0, 13, 4]}}}]})
facing_states("saw", {"powered=false": "", "powered=true": "_powered"})
item_model("saw")

# ---- hopper ----
model("hopper", {"textures": {"side": tex("hopper"), "top": tex("hopper_top"), "inside": tex("hopper_interior"),
                               "bottom": tex("hopper_bottom"), "nozzle": tex("hopper_nozzle"), "particle": tex("hopper")},
                 "elements": [
    {"from": [0, 10, 0], "to": [16, 16, 16], "faces": {
        "north": {"texture": "#side"}, "south": {"texture": "#side"}, "east": {"texture": "#side"},
        "west": {"texture": "#side"}, "up": {"texture": "#top"}, "down": {"texture": "#bottom"}}},
    {"from": [4, 4, 4], "to": [12, 10, 12], "faces": {
        "north": {"texture": "#side"}, "south": {"texture": "#side"}, "east": {"texture": "#side"},
        "west": {"texture": "#side"}, "down": {"texture": "#bottom"}}},
    {"from": [6, 0, 6], "to": [10, 4, 10], "faces": {
        "north": {"texture": "#nozzle"}, "south": {"texture": "#nozzle"}, "east": {"texture": "#nozzle"},
        "west": {"texture": "#nozzle"}, "down": {"texture": "#nozzle"}}}]})
write(os.path.join(ASSETS, "blockstates/hopper.json"), {"variants": {
    "has_filter=%s,powered=%s" % (f, o): {"model": "btcf:block/hopper"} for f in ("false", "true") for o in ("false", "true")}})
item_model("hopper")

# ---- block dispenser, detector, buddy, lens (front texture on the facing side) ----
faced_cube("block_dispenser", tex("block_dispenser_front"), tex("block_dispenser"), tex("block_dispenser_top"),
           tex("block_dispenser_bottom"))
write(os.path.join(ASSETS, "blockstates/block_dispenser.json"), {"variants": {
    "facing=%s,triggered=%s" % (f, t): dict({"model": "btcf:block/block_dispenser"}, **rot)
    for f, rot in FACING6.items() for t in ("false", "true")}})
item_model("block_dispenser")

for suffix in ("", "_on"):
    faced_cube("detector_block" + suffix, tex("detector_block_front" + suffix), tex("detector_block"),
               tex("detector_block_top"), tex("detector_block_bottom"))
write(os.path.join(ASSETS, "blockstates/detector_block.json"), {"variants": {
    "facing=%s,on=%s" % (f, o): dict({"model": "btcf:block/detector_block" + ("_on" if o == "true" else "")}, **rot)
    for f, rot in FACING6.items() for o in ("false", "true")}})
item_model("detector_block")

faced_cube("buddy_block", tex("buddy_block_front"), tex("buddy_block"), tex("buddy_block"), tex("buddy_block"))
faced_cube("buddy_block_on", tex("buddy_block_front_on"), tex("buddy_block_on"), tex("buddy_block_on"), tex("buddy_block_on"))
write(os.path.join(ASSETS, "blockstates/buddy_block.json"), {"variants": {
    "facing=%s,on=%s" % (f, o): dict({"model": "btcf:block/buddy_block" + ("_on" if o == "true" else "")}, **rot)
    for f, rot in FACING6.items() for o in ("false", "true")}})
item_model("buddy_block")

# lens: output on the facing side, input behind it
for suffix, out in (("", "lens_output"), ("_lit", "lens_spotlight")):
    faced_cube("lens" + suffix, tex(out), tex("lens"), tex("lens"), tex("lens"), back=tex("lens_input"))
write(os.path.join(ASSETS, "blockstates/lens.json"), {"variants": {
    "facing=%s,lit=%s" % (f, l): dict({"model": "btcf:block/lens" + ("_lit" if l == "true" else "")}, **rot)
    for f, rot in FACING6.items() for l in ("false", "true")}})
item_model("lens")

# light block
model("light_block", {"parent": "minecraft:block/cube_all", "textures": {"all": tex("light_block")}})
model("light_block_lit", {"parent": "minecraft:block/cube_all", "textures": {"all": tex("light_block_lit")}})
write(os.path.join(ASSETS, "blockstates/light_block.json"), {"variants": {
    "lit=false": {"model": "btcf:block/light_block"}, "lit=true": {"model": "btcf:block/light_block_lit"}}})
item_model("light_block")

# detector logic: invisible
model("detector_logic", {"textures": {"particle": tex("detector_block_top")}, "elements": []})
write(os.path.join(ASSETS, "blockstates/detector_logic.json"), {"variants": {"": {"model": "btcf:block/detector_logic"}}})

# ---- lang ----
lang = {"block.btcf." + k: v for k, v in names.items()}
lang.update({
    "container.btcf.millstone": "Millstone", "container.btcf.hopper": "Hopper", "container.btcf.block_dispenser": "Block Dispenser",
    "message.btcf.turntable_setting": "Turntable: %s ticks per turn",
    "death.attack.btcf.saw": "%1$s rests in pieces", "death.attack.btcf.saw.player": "%1$s rests in pieces whilst fighting %2$s",
})
lang_path = os.path.join(ASSETS, "lang/en_us.json")
if os.path.exists(lang_path):  # shared file: merge, never overwrite other threads' keys
    with open(lang_path) as fh:
        merged = json.load(fh)
    for stale in ("block.btcf.light_block_off", "block.btcf.light_block_on", "block.btcf.glowing_detector_logic"):
        merged.pop(stale, None)
    merged.update(lang)
    lang = dict(sorted(merged.items()))
write(lang_path, lang)

# ---- loot tables (drop self) ----
for n in names:
    if n != "detector_logic":
        loot_self(n)

# ---- tags ----
def tag(path, values):
    write(os.path.join(DATA, path + ".json"), {"replace": False, "values": values})


OPT = lambda i: {"id": i, "required": False}
tag("tags/blocks/saw_drops_as_item", ["#minecraft:leaves"])
tag("tags/blocks/breaks_saw", [])
tag("tags/blocks/saw_chopping_block_clean", ["btcf:chopping_block"])
tag("tags/blocks/saw_chopping_block_dirty", ["btcf:chopping_block_dirty"])
tag("tags/blocks/block_dispenser_keeps", ["minecraft:bedrock", OPT("btcf:cement"), OPT("btcf:placed_cement_bucket"),
    OPT("btcf:mid_strata_rough_stone"), OPT("btcf:upper_strata_rough_stone"), OPT("btcf:deep_strata_rough_stone")])  # BTW: rough stone is only taken at metadata 0 (the surface layer)
tag("tags/blocks/block_dispenser_destroys", [OPT("btcf:lava_pillow")])
tag("tags/items/block_dispenser_throws", ["minecraft:egg", "minecraft:snowball", "minecraft:arrow", "minecraft:spectral_arrow",
    "minecraft:tipped_arrow", "minecraft:splash_potion", "minecraft:lingering_potion", "minecraft:experience_bottle",
    "minecraft:fire_charge", "minecraft:ender_pearl"]
    + [OPT("btcf:" + i) for i in ("soul_urn", "dynamite", "broadhead_arrow", "rotten_arrow", "nether_sludge")])
tag("tags/blocks/buddy_ignores", ["btcf:buddy_block", "minecraft:redstone_wire", "btcf:detector_logic"])
tag("tags/blocks/turntable_ignores", ["btcf:detector_logic"])
# BTW: which blocks pass the turn on, upwards and sideways, and which end it (redstone conductors always pass it)
COMPANIONS = ["btcf:light_block", "btcf:companion_cube"]
MORE = [OPT(i) for i in ("btcf:platform", "btcf:piston_shovel", "btcf:infernal_enchanter")]
tag("tags/blocks/turntable_transmits_vertically", ["#minecraft:stairs"] + COMPANIONS
    + [OPT("btcf:platform"), OPT("btcf:soulforge"), OPT("btcf:piston_shovel"), OPT("btcf:infernal_enchanter")])
tag("tags/blocks/turntable_transmits_horizontally", COMPANIONS + MORE)
tag("tags/blocks/turntable_stops_here", [OPT("btcf:unfired_clay"), OPT("btcf:nether_sludge_block")])
tag("tags/blocks/turntable_swings_around", [])
pick = ["btcf:light_block", "btcf:millstone", "btcf:turntable", "btcf:block_dispenser", "btcf:detector_block", "btcf:lens", "btcf:buddy_block"]
axe = ["btcf:saw", "btcf:hopper"]
for name, values in (("pickaxe", pick), ("axe", axe)):  # shared tags: add our ids, keep the others
    path = os.path.join(ROOT, "src/main/resources/data/minecraft/tags/blocks/mineable/%s.json" % name)
    old = json.load(open(path))["values"] if os.path.exists(path) else []
    # BTW's two light block ids and the glowing logic block are single blocks with a property here
    old = [v for v in old if v not in ("btcf:light_block_off", "btcf:light_block_on", "btcf:glowing_detector_logic")]
    write(path, {"replace": False, "values": old + [v for v in values if v not in old]})
write(os.path.join(DATA, "damage_type/saw.json"), {"message_id": "btcf.saw", "scaling": "when_caused_by_living_non_player", "exhaustion": 0.1})

print("generated; textures copied:", len(copied))
