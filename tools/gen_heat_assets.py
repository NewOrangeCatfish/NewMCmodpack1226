#!/usr/bin/env python3
"""Copies the BTW CE textures of the heat machines into src/main/resources/assets/btcf and writes their models and
block states. Needs work/ from tools/decompile_btw.sh. Run: python3 -I tools/gen_heat_assets.py
Textures are BTW CE 3.1.1 (CC BY 4.0), copied unchanged and renamed; see CREDITS.md. Models are our own."""
import json, pathlib, shutil, sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
SRC = ROOT / "work/jar/assets/btw/textures"
OUT = ROOT / "src/main/resources/assets/btcf"
if not SRC.is_dir():
    sys.exit("work/ missing: run tools/decompile_btw.sh first")

# (destination under textures/, source under BTW textures/)
BLOCK_TEX = {n: n for n in [
    "hibachi", "hibachi_top", "hibachi_bottom",
    "bellows", "bellows_front", "bellows_top", "bellows_compressed", "bellows_front_compressed",
    "cauldron", "cauldron_top", "cauldron_bottom", "cauldron_contents",
    "crucible", "crucible_top", "crucible_bottom", "crucible_contents",
    "loose_brick", *[f"kiln_cooking_overlay_{i}" for i in range(1, 8)],
    "oven", "oven_top", "oven_front", "oven_front_lit",
    "oven_mortared", "oven_top_mortared", "oven_front_mortared", "oven_front_lit_mortared",
    "campfire", "campfire_side", "campfire_flame", "campfire_spit", "campfire_support", "burned_campfire",
    "soulforge_front", "soulforge_side", "soulforge_top",
    "stoked_fire_base_0", "stoked_fire_base_1",
]}
GUI_TEX = ["cooking_vessel", "soulforge"]


def copy(rel_src, rel_dst):
    s = SRC / rel_src
    d = OUT / "textures" / rel_dst
    d.parent.mkdir(parents=True, exist_ok=True)
    shutil.copyfile(s, d)
    meta = pathlib.Path(str(s) + ".mcmeta")
    if meta.exists():
        shutil.copyfile(meta, pathlib.Path(str(d) + ".mcmeta"))


for n in BLOCK_TEX:
    copy(f"blocks/{n}.png", f"block/{n}.png")
for n in GUI_TEX:
    copy(f"gui/{n}.png", f"gui/{n}.png")


def w(path, obj):
    p = OUT / path
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(json.dumps(obj, indent=2) + "\n")


def tex(n):
    return f"btcf:block/{n}"


def box(frm, to, faces, shade=True):
    e = {"from": frm, "to": to, "faces": faces}
    if not shade:
        e["shade"] = False
    return e


def face(t, uv=None, cull=None):
    f = {"texture": t}
    if uv:
        f["uv"] = uv
    if cull:
        f["cullface"] = cull
    return f


def cube_faces(up, down, side, cull=True):
    c = (lambda d: d) if cull else (lambda d: None)
    return {"up": face(up, cull=c("up")), "down": face(down, cull=c("down")),
            "north": face(side, cull=c("north")), "south": face(side, cull=c("south")),
            "east": face(side, cull=c("east")), "west": face(side, cull=c("west"))}


DIRS = (("north", 0), ("east", 90), ("south", 180), ("west", 270))

# ---- hibachi
w("models/block/hibachi.json", {"parent": "minecraft:block/cube_bottom_top",
   "textures": {"top": tex("hibachi_top"), "bottom": tex("hibachi_bottom"), "side": tex("hibachi")}})
w("blockstates/hibachi.json", {"variants": {"lit=false": {"model": "btcf:block/hibachi"}, "lit=true": {"model": "btcf:block/hibachi"}}})
w("models/item/hibachi.json", {"parent": "btcf:block/hibachi"})

# ---- bellows (front texture on the facing side; compressed variant is 11/16 high)
w("models/block/bellows.json", {"parent": "minecraft:block/orientable",
   "textures": {"top": tex("bellows_top"), "side": tex("bellows"), "front": tex("bellows_front")}})
w("models/block/bellows_contracted.json", {
   "textures": {"side": tex("bellows_compressed"), "front": tex("bellows_front_compressed"), "top": tex("bellows_top"), "particle": tex("bellows_compressed")},
   "elements": [box([0, 0, 0], [16, 11, 16], {
       "up": face("#top"), "down": face("#top", cull="down"),
       "north": face("#front", cull="north"), "south": face("#side", cull="south"),
       "east": face("#side", cull="east"), "west": face("#side", cull="west")})]})
w("blockstates/bellows.json", {"variants": {
   f"contracted={c},facing={f}": {"model": "btcf:block/" + ("bellows_contracted" if c == "true" else "bellows"), "y": y}
   for f, y in DIRS for c in ("false", "true")}})
w("models/item/bellows.json", {"parent": "btcf:block/bellows"})

# ---- cauldron and crucible: body with a hollow top (the top texture is the frame), contents plane inside
for n in ("cauldron", "crucible"):
    w(f"models/block/{n}.json", {
       "textures": {"side": tex(n), "top": tex(f"{n}_top"), "bottom": tex(f"{n}_bottom"), "contents": tex(f"{n}_contents"), "particle": tex(n)},
       "elements": [
           box([1, 0, 1], [15, 16, 15], {
               "up": face("#top", [1, 1, 15, 15]), "down": face("#bottom", [1, 1, 15, 15]),
               "north": face("#side", [1, 0, 15, 16]), "south": face("#side", [1, 0, 15, 16]),
               "east": face("#side", [1, 0, 15, 16]), "west": face("#side", [1, 0, 15, 16])}),
       ]})
    w(f"blockstates/{n}.json", {"variants": {f"facing={f}": {"model": f"btcf:block/{n}"} for f, _ in DIRS}})
    w(f"models/item/{n}.json", {"parent": f"btcf:block/{n}"})

# ---- loose brick and kiln (cook stage 1..7 overlay)
w("models/block/loose_brick.json", {"parent": "minecraft:block/cube_all", "textures": {"all": tex("loose_brick")}})
w("blockstates/loose_brick.json", {"variants": {"": {"model": "btcf:block/loose_brick"}}})
w("models/item/loose_brick.json", {"parent": "btcf:block/loose_brick"})
w("models/block/kiln.json", {"parent": "minecraft:block/cube_all", "textures": {"all": tex("loose_brick")}})
for s in range(1, 8):
    w(f"models/block/kiln_{s}.json", {
       "render_type": "minecraft:cutout",
       "textures": {"all": tex("loose_brick"), "overlay": tex(f"kiln_cooking_overlay_{s}"), "particle": tex("loose_brick")},
       "elements": [box([0, 0, 0], [16, 16, 16], cube_faces("#all", "#all", "#all")),
                    box([-0.01, -0.01, -0.01], [16.01, 16.01, 16.01], cube_faces("#overlay", "#overlay", "#overlay", cull=False))]})
kv = {}
for c in range(16):
    kv[f"cook={c}"] = {"model": "btcf:block/kiln" if c == 0 else f"btcf:block/kiln_{max(1, -(-c * 7 // 15))}"}
w("blockstates/kiln.json", {"variants": kv})
w("models/item/kiln.json", {"parent": "btcf:block/kiln"})

# ---- oven: btcf:oven is the mortared brick oven, btcf:loose_oven the loose one (plain textures)
# models/block/template_oven.json is written by hand: the front textures have an open mouth, so it needs inner walls
for reg, suffix in (("oven", "_mortared"), ("loose_oven", "")):
    for lit in ("", "_lit"):
        front = "oven_front_lit" if lit else "oven_front"
        w(f"models/block/{reg}{lit}.json", {"parent": "btcf:block/template_oven",
           "textures": {"top": tex("oven_top" + suffix), "side": tex("oven" + suffix), "front": tex(front + suffix)}})
    w(f"blockstates/{reg}.json", {"variants": {
       f"facing={f},lit={l}": {"model": "btcf:block/" + reg + ("_lit" if l == "true" else ""), "y": y}
       for f, y in DIRS for l in ("false", "true")}})
    w(f"models/item/{reg}.json", {"parent": f"btcf:block/{reg}"})

# ---- soulforge: 10/16 thick across its facing (north/south facing: thin in x), side faces use the big face texture
w("models/block/soulforge.json", {
   "textures": {"front": tex("soulforge_front"), "side": tex("soulforge_side"), "top": tex("soulforge_top"), "particle": tex("soulforge_side")},
   "elements": [box([3, 0, 0], [13, 16, 16], {
       "up": face("#top", [3, 0, 13, 16]), "down": face("#side", [3, 0, 13, 16], "down"),
       "north": face("#side", [3, 0, 13, 16], "north"), "south": face("#side", [3, 0, 13, 16], "south"),
       "east": face("#front"), "west": face("#front")})]})
w("blockstates/soulforge.json", {"variants": {f"facing={f}": {"model": "btcf:block/soulforge", "y": y} for f, y in DIRS}})
w("models/item/soulforge.json", {"parent": "btcf:block/soulforge"})

# ---- campfire: low log base, flames by level (1 small, 2 medium, 3 large); the spit on two supports only with a spit
def campfire_model(textures, elements):
    return {"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "textures": textures, "elements": elements}


def campfire(flame_h, burned):
    top = "burned_campfire" if burned else "campfire"
    els = [box([0, 0, 0], [16, 4, 16], {"up": face("#top"), "down": face("#side"), "north": face("#side"),
                                         "south": face("#side"), "east": face("#side"), "west": face("#side")})]
    if flame_h:
        els.append(box([0, 4, 8], [16, 4 + flame_h, 8], {"north": face("#flame"), "south": face("#flame")}, shade=False))
        els.append(box([8, 4, 0], [8, 4 + flame_h, 16], {"east": face("#flame"), "west": face("#flame")}, shade=False))
    return campfire_model({"top": tex(top), "side": tex("campfire_side"), "flame": "minecraft:block/campfire_fire",
                           "particle": tex("campfire_side")}, els)


w("models/block/campfire_unlit.json", campfire(0, False))
w("models/block/campfire_0.json", campfire(0, True))
w("models/block/campfire_1.json", campfire(4, False))
w("models/block/campfire_2.json", campfire(8, False))
w("models/block/campfire_3.json", campfire(12, False))
w("models/block/campfire_spit.json", campfire_model(
    {"support": tex("campfire_support"), "spit": tex("campfire_spit"), "particle": tex("campfire_side")},
    [box([1, 4, 7], [2, 12, 9], cube_faces("#support", "#support", "#support", cull=False)),
     box([14, 4, 7], [15, 12, 9], cube_faces("#support", "#support", "#support", cull=False)),
     box([1, 11, 7.5], [15, 12.5, 8.5], cube_faces("#spit", "#spit", "#spit", cull=False))]))
w("blockstates/campfire.json", {"multipart": [
    {"when": {"level": "0", "burned": "false"}, "apply": {"model": "btcf:block/campfire_unlit"}},
    {"when": {"level": "0", "burned": "true"}, "apply": {"model": "btcf:block/campfire_0"}}]
    + [{"when": {"level": str(i)}, "apply": {"model": f"btcf:block/campfire_{i}"}} for i in (1, 2, 3)]
    + [{"when": {"spit": "true"}, "apply": {"model": "btcf:block/campfire_spit"}}]})
w("models/item/campfire.json", {"parent": "btcf:block/campfire_2"})

# ---- stoked fire (animated BTW fire textures; the vanilla floor-fire template draws them)
for i in (0, 1):
    w(f"models/block/stoked_fire_floor{i}.json", {"parent": "minecraft:block/template_fire_floor",
       "render_type": "minecraft:cutout", "textures": {"fire": tex(f"stoked_fire_base_{i}")}})
w("blockstates/stoked_fire.json", {"variants": {f"counter={c}": [{"model": "btcf:block/stoked_fire_floor0"}, {"model": "btcf:block/stoked_fire_floor1"}] for c in range(3)}})
print("ok")
