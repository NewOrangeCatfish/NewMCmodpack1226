#!/usr/bin/env python3
"""Assets of the placeable ore chunks (package orechunk): a small lump model, block states, loot tables.
Textures btcf:block/iron_ore_chunk and gold_ore_chunk already exist (copied from BTW CE by tools/gen_registry.py,
credit in docs/assets-register.tsv). Run: python3 -I tools/gen_orechunk_assets.py (needs no work/)."""
import json, pathlib, shutil

ROOT = pathlib.Path(__file__).resolve().parent.parent
RES = ROOT / "src/main/resources"
OUT = RES / "assets/btcf"
DATA = RES / "data/btcf"
SRC = ROOT / "work/jar/assets/btw/textures/blocks"
REGISTER = ROOT / "docs/assets-register.tsv"
FACES = ("down", "up", "north", "south", "west", "east")


def wj(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, indent=2) + "\n")


def textures():
    """tools/gen_registry.py deletes these two files once the blocks are external, so copy them back (needs work/)."""
    rows = []
    for ore in ("iron", "gold"):
        dst = OUT / f"textures/block/{ore}_ore_chunk.png"
        if SRC.is_dir():
            dst.parent.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(SRC / f"{ore}_ore_chunk.png", dst)
        rows.append(f"src/main/resources/assets/btcf/textures/block/{ore}_ore_chunk.png\tCC BY 4.0\tassets/btw/textures/blocks/{ore}_ore_chunk.png\tnone (file copied, folder renamed)")
    have = REGISTER.read_text().splitlines()
    add = [r for r in rows if r.split("\t")[0] not in {h.split("\t")[0] for h in have}]
    if add:
        REGISTER.write_text("\n".join(have + add) + "\n")


def main():
    textures()
    for ore in ("iron", "gold"):
        name = f"{ore}_ore_chunk_block"
        tex = f"btcf:block/{ore}_ore_chunk"
        wj(OUT / f"models/block/{name}.json", {"parent": "minecraft:block/block", "textures": {"particle": tex, "all": tex},
            "elements": [{"from": [4, 0, 4], "to": [12, 4, 12], "faces": {d: {"texture": "#all"} for d in FACES}}]})
        wj(OUT / f"blockstates/{name}.json", {"variants": {"": {"model": f"btcf:block/{name}"}}})
        wj(DATA / f"loot_tables/blocks/{name}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "bonus_rolls": 0,
            "entries": [{"type": "minecraft:item", "name": f"btcf:{ore}_ore_chunk"}],
            "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    print("ore chunk assets written")


main()
