#!/usr/bin/env python3
"""Writes the element models and blockstates of the hand-shaped Automation blocks (metal spikes, lightning rod, stake,
stake string, placed shaft). Boxes follow BTW CE 3.1.1 (MetalSpikeModel, StakeBlock, StakeStringBlock, PlacedShaftBlock;
read, our own JSON). Textures are BTW CE's (CC BY 4.0, see CREDITS.md). Run from the repo root, no inputs. Called by
tools/gen_registry.py after it writes the placeholder blockstates."""
import json
import os

RES = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "btcf")
S = 16.0


def wj(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf8") as f:
        json.dump(obj, f, indent=1)
        f.write("\n")


def faces(x0, y0, z0, x1, y1, z1, tex="#t"):
    return {
        "down": {"uv": [x0, z0, x1, z1], "texture": tex},
        "up": {"uv": [x0, z0, x1, z1], "texture": tex},
        "north": {"uv": [x0, S - y1, x1, S - y0], "texture": tex},
        "south": {"uv": [x0, S - y1, x1, S - y0], "texture": tex},
        "west": {"uv": [z0, S - y1, z1, S - y0], "texture": tex},
        "east": {"uv": [z0, S - y1, z1, S - y0], "texture": tex},
    }


def elem(x0, y0, z0, x1, y1, z1, tex="#t"):
    return {"from": [x0, y0, z0], "to": [x1, y1, z1], "faces": faces(x0, y0, z0, x1, y1, z1, tex)}


def model(name, texture, elements):
    wj(os.path.join(RES, "models", "block", name + ".json"),
       {"textures": {"t": "btcf:block/" + texture, "particle": "btcf:block/" + texture}, "elements": elements})


def spikes():
    for n in ("iron_spike", "lightning_rod"):
        model(n + "_center", n, [elem(6, 0, 6, 10, 16, 10)])
        model(n + "_strut", n, [elem(7.5, 7, 0, 8.5, 9, 8)])
        parts = [{"apply": {"model": "btcf:block/%s_center" % n}}]
        for d, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
            a = {"model": "btcf:block/%s_strut" % n}
            if y:
                a["y"] = y
            parts.append({"when": {d: "true"}, "apply": a})
        wj(os.path.join(RES, "blockstates", n + ".json"), {"multipart": parts})
        # the item shows the centre column
        wj(os.path.join(RES, "models", "block", n + ".json"),
           {"parent": "btcf:block/%s_center" % n})


ROT = {"up": {}, "down": {"x": 180}, "north": {"x": 90}, "south": {"x": 270}, "east": {"x": 90, "y": 90}, "west": {"x": 90, "y": 270}}


def stake():
    model("stake_block", "stake_side", [elem(6, 0, 6, 10, 10, 10)])
    wj(os.path.join(RES, "blockstates", "stake_block.json"),
       {"variants": {"facing=" + f: dict({"model": "btcf:block/stake_block"}, **r) for f, r in ROT.items()}})
    model("stake_string_x", "stake_string", [elem(0, 7.5, 7.5, 16, 8.5, 8.5)])
    model("stake_string_y", "stake_string", [elem(7.5, 0, 7.5, 8.5, 16, 8.5)])
    model("stake_string_z", "stake_string", [elem(7.5, 7.5, 0, 8.5, 8.5, 16)])
    parts = [{"when": {a: "true"}, "apply": {"model": "btcf:block/stake_string_" + a}} for a in "xyz"]
    wj(os.path.join(RES, "blockstates", "stake_string.json"), {"multipart": parts})
    wj(os.path.join(RES, "models", "block", "stake_string.json"), {"parent": "btcf:block/stake_string_x"})


OPP = {"up": "down", "down": "up", "north": "south", "south": "north", "east": "west", "west": "east"}


def shaft():
    """Shaft pushed into the block on its FACING side: the column starts 4/16 off that side (BTW boxShaft 0.25..1)."""
    model("placed_shaft", "shaft", [elem(7, 4, 7, 9, 16, 9)])
    wj(os.path.join(RES, "blockstates", "placed_shaft.json"),
       {"variants": {"facing=" + f: dict({"model": "btcf:block/placed_shaft"}, **ROT[OPP[f]]) for f in ROT}})


def companion():
    """Cube with the BTW front texture on the facing side (north in the model)."""
    full = {f: {"uv": [0, 0, 16, 16], "texture": "#side"} for f in ("down", "up", "south", "west", "east")}
    full["north"] = {"uv": [0, 0, 16, 16], "texture": "#front"}
    wj(os.path.join(RES, "models", "block", "companion_cube.json"),
       {"textures": {"side": "btcf:block/companion_cube", "front": "btcf:block/companion_cube_front",
                     "particle": "btcf:block/companion_cube"},
        "elements": [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": full}]})
    rots = {"north": {}, "east": {"y": 90}, "south": {"y": 180}, "west": {"y": 270}, "up": {"x": 270}, "down": {"x": 90}}
    wj(os.path.join(RES, "blockstates", "companion_cube.json"),
       {"variants": {"facing=" + f: dict({"model": "btcf:block/companion_cube"}, **r) for f, r in rots.items()}})


def carved_pumpkin():
    """Vanilla's orientable carved pumpkin model, rotated to the carved face looking toward the player."""
    wj(os.path.join(RES, "models", "block", "carved_pumpkin.json"), {"parent": "minecraft:block/carved_pumpkin"})
    wj(os.path.join(RES, "blockstates", "carved_pumpkin.json"),
       {"variants": {"facing=" + f: dict({"model": "btcf:block/carved_pumpkin"}, **({"y": y} if y else {}))
                     for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})


def jack_o_lantern():
    """Vanilla's orientable jack o'lantern model, facing like the carved pumpkin."""
    wj(os.path.join(RES, "models", "block", "jack_o_lantern.json"), {"parent": "minecraft:block/jack_o_lantern"})
    wj(os.path.join(RES, "blockstates", "jack_o_lantern.json"),
       {"variants": {"facing=" + f: dict({"model": "btcf:block/jack_o_lantern"}, **({"y": y} if y else {}))
                     for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})


def main():
    carved_pumpkin()
    jack_o_lantern()
    companion()
    spikes()
    stake()
    shaft()


if __name__ == "__main__":
    main()
