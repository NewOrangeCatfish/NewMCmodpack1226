#!/usr/bin/env python3
"""Switches off the vanilla recipes that 1.7 to 1.20 added and that skip a BTW progression step (owner playtest 2: "go through all the
additions from 1.20 down to 1.6 and make sure no item can break the game"). The list and the reasons are in docs/POST_1_6_AUDIT.md.

Writes data/recipes_extra/minecraft/<id>.json ({"conditions": [{"type": "forge:false"}]}); run tools/generate_recipes.py afterwards, it
copies them into src/main/resources/data. Run from the repo root:  python3 -I tools/gen_post16_gates.py
"""
import json
import os

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "data", "recipes_extra", "minecraft")
IDS = os.path.join(ROOT, "tools", "recipes", "vanilla_recipe_ids_1_20_1.txt")

# recipe id -> why (see docs/POST_1_6_AUDIT.md)
OFF = {
    "barrel": "storage: BTW has hampers, baskets and bark boxes; the chest recipe is off too",
    "campfire": "BTW has its own campfire; the vanilla one cooks and lights with no BTW fire steps",
    "soul_campfire": "same as the campfire",
    "soul_torch": "an endless torch; BTW torches burn out",
    "soul_lantern": "an endless light made of a soul torch",
    "candle": "BTW has its own candle (tallow); the vanilla one needs string and honeycomb",
    "blast_furnace": "BTW replaced the furnace by the kiln, oven and crucible",
    "smoker": "BTW replaced the furnace by the kiln, oven and crucible",
    "stonecutter": "cobblestone to bricks and slabs with no mortar or saw",
    "loom": "BTW has its own loom",
    "leather": "four rabbit hides into leather skips the BTW tanning chain",
    "stick_from_bamboo_item": "sticks without any wood",
}


def main():
    known = {l.strip() for l in open(IDS) if l.strip()}
    os.makedirs(OUT, exist_ok=True)
    for i in OFF:
        assert i in known, "not a vanilla 1.20.1 recipe id: " + i
        with open(os.path.join(OUT, i + ".json"), "w") as f:
            json.dump({"conditions": [{"type": "forge:false"}]}, f, indent=1)
            f.write("\n")
    print("post-1.6 gates:", len(OFF), "vanilla recipes off")


if __name__ == "__main__":
    main()
