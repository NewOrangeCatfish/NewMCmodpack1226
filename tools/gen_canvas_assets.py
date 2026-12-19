#!/usr/bin/env python3 -I
"""Cuts the ten BTW canvas pictures out of the BTW CE painting sheet (work/jar/assets/btw/textures/painting/canvas.png) into
src/main/resources/assets/btcf/textures/painting/<name>.png and credits them in docs/assets-register.tsv (CC BY 4.0).
Sizes and offsets are BTW's CanvasArt table (read). Run: python3 -I tools/gen_canvas_assets.py (needs work/jar and Pillow)."""
import pathlib
from PIL import Image

ROOT = pathlib.Path(__file__).resolve().parent.parent
SHEET = ROOT / "work/jar/assets/btw/textures/painting/canvas.png"
OUT = ROOT / "src/main/resources/assets/btcf/textures/painting"
REGISTER = ROOT / "docs/assets-register.tsv"
# name, width px, height px, offset x, offset y (BTW CanvasArt)
ART = [("icarus", 64, 64, 0, 0), ("dagon", 64, 64, 64, 0), ("pentacle", 64, 64, 128, 0), ("dragon", 64, 64, 192, 0),
       ("tree_of_life", 64, 96, 0, 64), ("magician", 48, 96, 64, 64), ("hanged_man", 48, 96, 112, 64),
       ("death", 48, 96, 160, 64), ("fool", 48, 96, 208, 64), ("isle_of_dead", 96, 48, 0, 160)]


def main():
    sheet = Image.open(SHEET).convert("RGBA")
    OUT.mkdir(parents=True, exist_ok=True)
    rows = []
    for name, w, h, ox, oy in ART:
        sheet.crop((ox, oy, ox + w, oy + h)).save(OUT / (name + ".png"))
        rows.append("src/main/resources/assets/btcf/textures/painting/%s.png\tCC BY 4.0\tassets/btw/textures/painting/canvas.png\tcropped %dx%d at %d,%d from the sheet" % (name, w, h, ox, oy))
    lines = REGISTER.read_text(encoding="utf8").splitlines()
    kept = [l for l in lines if "textures/painting/" not in l.split("\t")[0]]
    tail = [l for l in kept if l.split("\t")[0].endswith("textures/block/placeholder.png")]  # gen_registry.py keeps this row last
    body = [l for l in kept[1:] if l not in tail]
    REGISTER.write_text("\n".join(kept[:1] + sorted(body + rows) + tail) + "\n", encoding="utf8")
    print("canvas pictures written:", len(ART))


main()
