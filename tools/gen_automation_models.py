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


def main():
    spikes()


if __name__ == "__main__":
    main()
