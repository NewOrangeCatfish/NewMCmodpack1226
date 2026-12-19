#!/usr/bin/env python3
"""Assets of the sun-baked bricks (package brick): textures copied from BTW CE (CC BY 4.0, see CREDITS.md), models,
block states, loot tables. Needs work/ from tools/decompile_btw.sh. Run: python3 -I tools/gen_brick_assets.py
Models, block states and loot tables are our own. Lang keys are written by hand in en_us.json."""
import json, pathlib, shutil, sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
SRC = ROOT / "work/jar/assets/btw/textures/blocks"
RES = ROOT / "src/main/resources"
OUT = RES / "assets/btcf"
DATA = RES / "data/btcf"
REGISTER = ROOT / "docs/assets-register.tsv"

TEXTURES = {"cooked_brick.png": "cooked_brick.png", "unfired_crude_brick.png": "unfired_crude_brick.png"}
for i in range(1, 8):
    TEXTURES[f"unfired_brick_cook_overlay_{i}.png"] = f"crude_brick_cook_overlay_{i}.png"


def wj(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, indent=2) + "\n")


def main():
    if not SRC.is_dir():
        sys.exit("work/ missing: run tools/decompile_btw.sh first")
    rows = []
    for s, d in TEXTURES.items():
        dst = OUT / "textures/block" / d
        dst.parent.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(SRC / s, dst)
        rows.append(f"src/main/resources/assets/btcf/textures/block/{d}\tCC BY 4.0\tassets/btw/textures/blocks/{s}\tnone (file copied, renamed)")
    existing = REGISTER.read_text().splitlines()
    have = {r.split("\t")[0] for r in existing}
    add = [r for r in rows if r.split("\t")[0] not in have]
    if add:
        REGISTER.write_text("\n".join(existing + add) + "\n")

    # shapes in 16ths: along X is x 2..14, z 5..11; along Z is x 5..11, z 2..14. Height 4.
    shapes = {"x": ([2, 0, 5], [14, 4, 11]), "z": ([5, 0, 2], [11, 4, 14])}
    for axis, (frm, to) in shapes.items():
        m = {"parent": "minecraft:block/block", "textures": {"particle": "btcf:block/cooked_brick", "all": "btcf:block/cooked_brick"},
             "elements": [{"from": frm, "to": to, "faces": {
                 "down": {"texture": "#all"}, "up": {"texture": "#all"}, "north": {"texture": "#all"},
                 "south": {"texture": "#all"}, "west": {"texture": "#all"}, "east": {"texture": "#all"}}}]}
        wj(OUT / f"models/block/placed_brick_{axis}.json", m)
        for stage in range(0, 8):
            tex = {"particle": "btcf:block/unfired_crude_brick", "all": "btcf:block/unfired_crude_brick"}
            els = [{"from": frm, "to": to, "faces": {d: {"texture": "#all"} for d in ("down", "up", "north", "south", "west", "east")}}]
            if stage:
                tex["overlay"] = f"btcf:block/crude_brick_cook_overlay_{stage}"
                grow = [frm[0] - 0.01, frm[1] - 0.0, frm[2] - 0.01], [to[0] + 0.01, to[1] + 0.01, to[2] + 0.01]
                els.append({"from": grow[0], "to": grow[1], "faces": {d: {"texture": "#overlay"} for d in ("down", "up", "north", "south", "west", "east")}})
            wj(OUT / f"models/block/placed_unfired_crude_brick_{axis}_{stage}.json",
               {"parent": "minecraft:block/block", "textures": tex, "elements": els})
    wj(OUT / "blockstates/placed_brick.json", {"variants": {
        "axis=x": {"model": "btcf:block/placed_brick_x"}, "axis=z": {"model": "btcf:block/placed_brick_z"}}})
    wj(OUT / "blockstates/placed_unfired_crude_brick.json", {"variants": {
        f"axis={a},cook={c}": {"model": f"btcf:block/placed_unfired_crude_brick_{a}_{c}"} for a in "xz" for c in range(8)}})

    def loot(item):
        return {"type": "minecraft:block", "pools": [{"rolls": 1, "bonus_rolls": 0,
                "entries": [{"type": "minecraft:item", "name": item}],
                "conditions": [{"condition": "minecraft:survives_explosion"}]}]}
    wj(DATA / "loot_tables/blocks/placed_brick.json", loot("minecraft:brick"))
    wj(DATA / "loot_tables/blocks/placed_unfired_crude_brick.json", loot("minecraft:clay_ball"))
    print("brick assets written")


main()
