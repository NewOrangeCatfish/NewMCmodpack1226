#!/usr/bin/env python3
"""Writes the element models and blockstates of chewed logs and log spikes.

Geometry follows BTW CE 3.1.1 ChewedLogBlock.initModels and LogSpikeModel (read from the decompiled source, our own JSON
elements). Textures are BTW CE's stump textures (CC BY 4.0, see CREDITS.md). Run from the repo root; no inputs needed.

Chewed log (axis Y model, rotated by the blockstate): damage d = 0..3. d = 0 is one box inset 1/16. For d >= 1 the log is an
hourglass: caps (gap 1/16, 3/16 high), ring 1 (gap 2/16, 2/16 high, d >= 2), ring 2 (gap 3/16, 2/16 high, d == 3), and a
centre box (gap 1/16 + d/16 ... see CENTER) between them. An end that joins another log ("join") has no cap or rings and the
centre box reaches the end.
"""
import json
import os

RES = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "btcf")
WOODS = ["oak", "spruce", "birch", "jungle"]
S = 16.0


def face_set(x0, y0, z0, x1, y1, z1):
    """Six faces: sides use #side, ends use #top, uv from the box position (pixels)."""
    return {
        "down": {"uv": [x0, z0, x1, z1], "texture": "#top"},
        "up": {"uv": [x0, z0, x1, z1], "texture": "#top"},
        "north": {"uv": [x0, S - y1, x1, S - y0], "texture": "#side"},
        "south": {"uv": [x0, S - y1, x1, S - y0], "texture": "#side"},
        "west": {"uv": [z0, S - y1, z1, S - y0], "texture": "#side"},
        "east": {"uv": [z0, S - y1, z1, S - y0], "texture": "#side"},
    }


def box(gap, y0, y1):
    g = gap * S
    return {"from": [g, y0 * S, g], "to": [S - g, y1 * S, S - g], "faces": face_set(g, y0 * S, g, S - g, y1 * S, S - g)}


def chewed_elements(d, join_neg, join_pos):
    if d == 0:
        return [box(1 / 16, 0.0, 1.0)]
    centre_gap = 1 / 16 + d / 16
    h0 = 0.1875 + 0.125 * (d - 1)
    lo = 0.0 if join_neg else h0
    hi = 1.0 if join_pos else 1.0 - h0
    els = [box(centre_gap, lo, hi)]
    layers = [(1 / 16, 0.0, 0.1875)]
    if d >= 2:
        layers.append((2 / 16, 0.1875, 0.3125))
    if d >= 3:
        layers.append((3 / 16, 0.3125, 0.4375))
    for gap, y0, y1 in layers:
        if not join_neg:
            els.append(box(gap, y0, y1))
        if not join_pos:
            els.append(box(gap, 1.0 - y1, 1.0 - y0))
    return els


def spike_elements():
    els = [box(1 / 16, 0.0, 0.1875)]
    for layer in range(1, 7):
        y0 = 0.1875 + 0.125 * (layer - 1)
        els.append(box(1 / 16 + layer / 16, y0, y0 + 0.125))
    return els


def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w") as f:
        json.dump(obj, f, indent=1)
        f.write("\n")


def model(wood, elements, chipped=False):
    """Chewed logs (chipped=True) use the smooth bark-chipped side from tools/gen_chipped_textures.py, like BTW; spikes keep the stump side."""
    side = "btcf:block/%s_chipped_log" % wood if chipped else "btcf:block/%s_stump" % wood
    return {"textures": {"side": side, "top": "btcf:block/%s_stump_top" % wood, "particle": side}, "elements": elements}


ROT = {"y": {}, "x": {"x": 90, "y": 90}, "z": {"x": 270}}
SPIKE_ROT = {"up": {}, "down": {"x": 180}, "north": {"x": 90}, "south": {"x": 270}, "east": {"x": 90, "y": 90}, "west": {"x": 90, "y": 270}}


def work_stump(wood):
    """Work stump per wood: side from the work stump texture; an unfinished one has the plain stump top."""
    out = {}
    for finished in (True, False):
        top = "btcf:block/%s_work_stump_top" % wood if finished else "btcf:block/%s_stump_top" % wood
        out[finished] = {"parent": "minecraft:block/cube_bottom_top", "textures": {
            "side": "btcf:block/%s_work_stump" % wood, "top": top, "bottom": "btcf:block/%s_stump_top" % wood}}
    return out


def smoldering_log():
    """Smouldering log: the plain cube plus a slightly larger shell with the ember overlay, lit at full brightness (Forge face data)."""
    def faces(tex, extra):
        return {d: dict({"uv": [0, 0, 16, 16], "texture": tex}, **extra) for d in ("down", "up", "north", "south", "west", "east")}
    glow = {"forge_data": {"block_light": 15, "sky_light": 15}}
    return {"render_type": "minecraft:cutout",
            "textures": {"all": "btcf:block/smouldering_log", "embers": "btcf:block/smouldering_log_embers_overlay", "particle": "btcf:block/smouldering_log"},
            "elements": [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": faces("#all", {})},
                         {"from": [-0.01, -0.01, -0.01], "to": [16.01, 16.01, 16.01], "faces": faces("#embers", glow)}]}


def dormant_soulforge():
    """Dormant soulforge: one 10/16 thick box (BTW bounds 3..13 across its facing), the dormant texture on every face."""
    faces = {d: {"texture": "#all"} for d in ("down", "up", "north", "south", "west", "east")}
    box_model = {"textures": {"all": "btcf:block/dormant_soulforge", "particle": "btcf:block/dormant_soulforge"},
             "elements": [{"from": [3, 0, 0], "to": [13, 16, 16], "faces": faces}]}
    state = {"variants": {"facing=%s" % f: {"model": "btcf:block/dormand_soulforge", "y": y}
                          for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}}
    return box_model, state


def main():
    df_model, df_state = dormant_soulforge()
    write(os.path.join(RES, "models", "block", "dormand_soulforge.json"), df_model)
    write(os.path.join(RES, "blockstates", "dormand_soulforge.json"), df_state)
    write(os.path.join(RES, "models", "block", "smoldering_log.json"), smoldering_log())
    # work stumps (BTW WorkStumpBlock: four woods, finished flag)
    ws_variants = {}
    for i, w in enumerate(WOODS):
        for finished, m in work_stump(w).items():
            name = "work_stump_%s%s" % (w, "" if finished else "_unfinished")
            write(os.path.join(RES, "models", "block", name + ".json"), m)
            ws_variants["finished=%s,wood=%d" % (str(finished).lower(), i)] = {"model": "btcf:block/" + name}
    write(os.path.join(RES, "blockstates", "work_stump.json"), {"variants": ws_variants})
    # charred stump: narrow at the top (caps and rings at the bottom), one texture
    cv = {}
    for d in range(4):
        m = {"textures": {"side": "btcf:block/charred_stump", "top": "btcf:block/charred_stump", "particle": "btcf:block/charred_stump"},
             "elements": chewed_elements(d, False, True)}
        write(os.path.join(RES, "models", "block", "charred_stump_d%d.json" % d), m)
        cv["damage=%d" % d] = {"model": "btcf:block/charred_stump_d%d" % d}
    write(os.path.join(RES, "blockstates", "charred_stump.json"), {"variants": cv})
    for w in WOODS:
        variants = {}
        for d in range(4):
            combos = [(False, False)] if d == 0 else [(False, False), (False, True), (True, False), (True, True)]
            for jn, jp in combos:
                name = "%s_chewed_log_d%d%s" % (w, d, "" if d == 0 else "_%s%s" % ("n" if jn else "o", "p" if jp else "o"))
                write(os.path.join(RES, "models", "block", name + ".json"), model(w, chewed_elements(d, jn, jp), True))
                for axis, rot in ROT.items():
                    key = "axis=%s,damage=%d" % (axis, d)
                    if d:
                        key += ",join_neg=%s,join_pos=%s" % (str(jn).lower(), str(jp).lower())
                    variants[key] = dict({"model": "btcf:block/" + name}, **rot)
        write(os.path.join(RES, "blockstates", "%s_chewed_log.json" % w), {"variants": variants})
        # item / particle model (gen_registry writes a stump-textured cube first; this overwrites it)
        write(os.path.join(RES, "models", "block", "%s_chewed_log.json" % w), {
            "parent": "minecraft:block/cube_bottom_top", "textures": {
                "side": "btcf:block/%s_chipped_log" % w, "top": "btcf:block/%s_stump_top" % w, "bottom": "btcf:block/%s_stump_top" % w}})
        write(os.path.join(RES, "models", "block", "%s_log_spike_model.json" % w), model(w, spike_elements()))
        write(os.path.join(RES, "blockstates", "%s_log_spike.json" % w),
              {"variants": {"facing=" + f: dict({"model": "btcf:block/%s_log_spike_model" % w}, **r) for f, r in SPIKE_ROT.items()}})


if __name__ == "__main__":
    main()
