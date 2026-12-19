#!/usr/bin/env python3
"""Writes the configured features of BTW's sapling trees to src/main/resources/data/btcf/worldgen/configured_feature/sapling/.

BTW CE's sapling growers (data/worldgen.json "trees"): the height ranges below are BTW's (read from the grower table:
oak 4..6, big oak 5..16, taiga spruce 6..9, taiga pine 7..11, birch 5..7, jungle 4..10, big jungle 10..30). A vanilla trunk
placer gives height = base + rand(0..a) + rand(0..b), so (base, a, b) is chosen to hit BTW's min and max exactly.
The leaf shapes are vanilla foliage placers (BTW's own leaf algorithms are not copied). (inferred) shape, (read) heights.
Run: python3 -I tools/gen_tree_features.py
"""
import json, os

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src", "main", "resources", "data", "btcf", "worldgen", "configured_feature", "sapling")


def state(name, props=None):
    d = {"Name": name}
    if props:
        d["Properties"] = props
    return {"type": "minecraft:simple_state_provider", "state": d}


def leaves(wood):
    return state("minecraft:%s_leaves" % wood, {"distance": "7", "persistent": "false", "waterlogged": "false"})


def log(wood):
    return state("minecraft:%s_log" % wood, {"axis": "y"})


def const(v):
    return {"type": "minecraft:constant", "value": v}


def uni(a, b):
    return {"type": "minecraft:uniform", "value": {"min_inclusive": a, "max_inclusive": b}}


def tree(wood, trunk, foliage, size, decorators=None):
    return {"type": "minecraft:tree", "config": {
        "ignore_vines": True,
        "force_dirt": False,
        "minimum_size": size,
        "dirt_provider": state("minecraft:dirt"),
        "trunk_provider": log(wood),
        "foliage_provider": leaves(wood),
        "trunk_placer": trunk,
        "foliage_placer": foliage,
        "decorators": decorators or []}}


def straight(base, a, b):
    return {"type": "minecraft:straight_trunk_placer", "base_height": base, "height_rand_a": a, "height_rand_b": b}


def two_layers(limit, lower, upper):
    return {"type": "minecraft:two_layers_feature_size", "limit": limit, "lower_size": lower, "upper_size": upper}


blob = {"type": "minecraft:blob_foliage_placer", "radius": const(2), "offset": const(0), "height": 3}
jungle_decor = [{"type": "minecraft:trunk_vine"}, {"type": "minecraft:leave_vine", "probability": 0.25}, {"type": "minecraft:cocoa", "probability": 0.2}]

FEATURES = {
    # id: (min, max height, config)
    "oak": (4, 6, tree("oak", straight(4, 2, 0), blob, two_layers(1, 0, 1))),
    "big_oak": (5, 16, tree("oak", {"type": "minecraft:fancy_trunk_placer", "base_height": 5, "height_rand_a": 11, "height_rand_b": 0},
                            {"type": "minecraft:fancy_foliage_placer", "radius": const(2), "offset": const(4), "height": 4}, two_layers(0, 0, 0))),
    "taiga": (6, 9, tree("spruce", straight(6, 3, 0),
                         {"type": "minecraft:spruce_foliage_placer", "radius": uni(2, 3), "offset": uni(0, 2), "trunk_height": uni(1, 2)},
                         two_layers(2, 0, 2))),
    "taiga_pine": (7, 11, tree("spruce", straight(7, 4, 0),
                               {"type": "minecraft:pine_foliage_placer", "radius": const(1), "offset": const(1), "height": uni(3, 4)},
                               two_layers(2, 0, 2))),
    "birch": (5, 7, tree("birch", straight(5, 2, 0), blob, two_layers(1, 0, 1))),
    "jungle": (4, 10, tree("jungle", straight(4, 6, 0), blob, two_layers(1, 0, 1), jungle_decor)),
    "big_jungle": (10, 30, tree("jungle", {"type": "minecraft:mega_jungle_trunk_placer", "base_height": 10, "height_rand_a": 2, "height_rand_b": 18},
                                {"type": "minecraft:jungle_foliage_placer", "radius": const(2), "offset": const(0), "height": 2}, two_layers(1, 1, 2), jungle_decor)),
}

if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    for name, (lo, hi, cfg) in FEATURES.items():
        with open(os.path.join(OUT, name + ".json"), "w") as f:
            json.dump(cfg, f, indent=2)
            f.write("\n")
    print("wrote", len(FEATURES), "features;", json.dumps({n: [v[0], v[1]] for n, v in FEATURES.items()}))
