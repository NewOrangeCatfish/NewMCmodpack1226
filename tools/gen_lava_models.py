#!/usr/bin/env python3
"""Writes the lava-in-cracks look of the loose stone blocks (BTW LavaReceiverBlock overlay textures, CC BY 4.0).

For each loose block with a `lava_cracks` state the blockstate picks the plain cube model when the state is false and a
second model, `<name>_lava`, when it is true: the same cube plus an overlay cube 0.01 pixel larger that carries BTW's
`*_lava_overlay` texture (animated, see the .mcmeta). Run from the repo root by tools/gen_registry.py; reads the cube models
that gen_registry already wrote.
"""
import json
import os

RES = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "btcf")

# loose block -> BTW overlay texture (strata 2 is the deepslate layer here, strata 3 the deep strata)
OVERLAYS = {
    "loose_cobblestone": "loose_cobblestone_lava_overlay",
    "loose_stone_brick": "loose_stone_brick_lava_overlay",
    "loose_cobbled_deepslate": "loose_cobblestone_lava_overlay_strata_2",
    "loose_deepslate_brick": "loose_stone_brick_lava_overlay_strata_2",
    "loose_deep_strata_cobblestone": "loose_cobblestone_lava_overlay_strata_3",
    "loose_deep_strata_stone_brick": "loose_stone_brick_lava_overlay_strata_3",
    "loose_white_cobble": "loose_white_cobble_lava_overlay",
    "loose_white_stone_brick": "loose_white_stone_brick_lava_overlay",
}
OVERLAY_TEXTURES = sorted(set(OVERLAYS.values()))
FACES = ("down", "up", "north", "south", "west", "east")


def cube(lo, hi, tex):
    return {"from": [lo] * 3, "to": [hi] * 3, "faces": {f: {"uv": [0, 0, 16, 16], "texture": tex, "cullface": f} for f in FACES}}


def main():
    for name, ov in OVERLAYS.items():
        base = os.path.join(RES, "models", "block", name + ".json")
        with open(base, encoding="utf-8") as f:
            all_tex = json.load(f)["textures"]["all"]
        model = {"textures": {"particle": all_tex, "all": all_tex, "overlay": "btcf:block/" + ov},
                 "elements": [cube(0, 16, "#all"), {**cube(-0.01, 16.01, "#overlay"), "shade": False}]}
        for path, data in ((os.path.join(RES, "models", "block", name + "_lava.json"), model),
                           (os.path.join(RES, "blockstates", name + ".json"),
                            {"variants": {"lava_cracks=false": {"model": "btcf:block/" + name},
                                          "lava_cracks=true": {"model": "btcf:block/" + name + "_lava"}}})):
            with open(path, "w", encoding="utf-8", newline="\n") as f:
                json.dump(data, f, indent=1)
                f.write("\n")


if __name__ == "__main__":
    main()
