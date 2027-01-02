#!/usr/bin/env python3
"""Writes the placeholder ore features for the ladder ore test from ores.json.

Each new ore is a marker block that never generates by itself (glazed terracotta), placed by a normal
minecraft:ore feature, so the counts are what a real ore with these numbers would give.
"""
import json
import pathlib
import shutil

HERE = pathlib.Path(__file__).resolve().parent
OUT = HERE / "ladder" / "data" / "oreprobe"


def dump(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, indent=2) + "\n")


def main():
    ores = json.loads((HERE / "ores.json").read_text())
    shutil.rmtree(HERE / "ladder", ignore_errors=True)
    by_dim = {"overworld": [], "nether": []}
    for name, o in ores.items():
        state = {"Name": o["marker"]}
        if o["dim"] == "overworld":
            targets = [{"target": {"predicate_type": "minecraft:tag_match", "tag": t}, "state": state}
                       for t in ("minecraft:stone_ore_replaceables", "minecraft:deepslate_ore_replaceables")]
        else:
            targets = [{"target": {"predicate_type": "minecraft:tag_match", "tag": "minecraft:base_stone_nether"},
                        "state": state}]
        dump(OUT / "worldgen" / "configured_feature" / f"{name}.json",
             {"type": "minecraft:ore", "config": {"size": o["size"], "discard_chance_on_air_exposure": 0.0, "targets": targets}})
        dump(OUT / "worldgen" / "placed_feature" / f"{name}.json", {
            "feature": f"oreprobe:{name}",
            "placement": [
                {"type": "minecraft:count", "count": o["count"]},
                {"type": "minecraft:in_square"},
                {"type": "minecraft:height_range", "height": {
                    "type": "minecraft:" + o.get("shape", "uniform"),
                    "min_inclusive": {"absolute": o["min"]},
                    "max_inclusive": {"absolute": o["max"]}}},
                {"type": "minecraft:biome"}]})
        by_dim[o["dim"]].append(f"oreprobe:{name}")
    for dim, step in (("overworld", "underground_ores"), ("nether", "underground_decoration")):
        dump(OUT / "forge" / "biome_modifier" / f"{dim}.json",
             {"type": "forge:add_features", "biomes": f"#minecraft:is_{dim}", "features": by_dim[dim], "step": step})


if __name__ == "__main__":
    main()
