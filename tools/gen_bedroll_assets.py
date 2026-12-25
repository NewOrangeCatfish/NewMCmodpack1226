#!/usr/bin/env python3
"""Assets of the bedroll block (package bedroll): models, block state, loot table. Own files, vanilla white wool texture.
Run: python3 -I tools/gen_bedroll_assets.py (needs no work/)."""
import json, pathlib

ROOT = pathlib.Path(__file__).resolve().parent.parent
RES = ROOT / "src/main/resources"
OUT = RES / "assets/btcf"
DATA = RES / "data/btcf"
FACES = ("down", "up", "north", "south", "west", "east")


def wj(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, indent=2) + "\n")


def box(frm, to):
    return {"from": frm, "to": to, "faces": {d: {"texture": "#wool"} for d in FACES}}


def main():
    tex = {"particle": "minecraft:block/white_wool", "wool": "minecraft:block/white_wool"}
    # modelled for facing=south (the head is at +z); the block state rotates it
    wj(OUT / "models/block/bedroll_foot.json", {"parent": "minecraft:block/block", "textures": tex, "elements": [box([0, 0, 0], [16, 2, 16])]})
    wj(OUT / "models/block/bedroll_head.json", {"parent": "minecraft:block/block", "textures": tex,
        "elements": [box([0, 0, 0], [16, 2, 16]), box([2, 2, 9], [14, 3, 15])]})
    rot = {"south": 0, "west": 90, "north": 180, "east": 270}
    variants = {}
    for facing, y in rot.items():
        for part in ("foot", "head"):
            for occ in ("false", "true"):
                v = {"model": f"btcf:block/bedroll_{part}"}
                if y:
                    v["y"] = y
                variants[f"facing={facing},occupied={occ},part={part}"] = v
    wj(OUT / "blockstates/bedroll_block.json", {"variants": variants})
    wj(DATA / "loot_tables/blocks/bedroll_block.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "bonus_rolls": 0,
        "entries": [{"type": "minecraft:item", "name": "btcf:bedroll"}],
        "conditions": [{"condition": "minecraft:block_state_property", "block": "btcf:bedroll_block", "properties": {"part": "foot"}},
                       {"condition": "minecraft:survives_explosion"}]}]})
    print("bedroll assets written")


main()
