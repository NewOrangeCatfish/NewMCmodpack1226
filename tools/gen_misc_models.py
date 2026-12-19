#!/usr/bin/env python3
"""Thin model for the ash ground cover (BTW AshGroundCoverBlock: a 2/16 layer). Run by tools/gen_registry.py after the cube models."""
import json
import os

RES = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "btcf")


def main():
    face = {"uv": [0, 0, 16, 16], "texture": "#all"}
    side = {"uv": [0, 14, 16, 16], "texture": "#all"}
    model = {"textures": {"particle": "btcf:block/ash", "all": "btcf:block/ash"},
             "elements": [{"from": [0, 0, 0], "to": [16, 2, 16],
                           "faces": {"down": face, "up": face, "north": side, "south": side, "west": side, "east": side}}]}
    with open(os.path.join(RES, "models", "block", "ash_cover_block.json"), "w", encoding="utf-8", newline="\n") as f:
        json.dump(model, f, indent=1)
        f.write("\n")


if __name__ == "__main__":
    main()
