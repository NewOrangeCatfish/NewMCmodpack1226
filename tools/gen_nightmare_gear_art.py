#!/usr/bin/env python3 -I
"""Draws the textures of Nightmare Mode items that are our own art (the source's versions are recolours of the game's
textures, which may not be committed). Run: python3 -I tools/gen_nightmare_gear_art.py (needs Pillow)."""
from pathlib import Path
from PIL import Image

OUT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/btcf/textures"


def draw(name, rows, colours):
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    assert len(rows) == 16 and all(len(r) == 16 for r in rows), name
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c != ".":
                im.putpixel((x, y), colours[c] + (255,))
    im.save(OUT / name)


def ladder(name, light, mid, dark):
    rows = []
    for y in range(16):
        row = ["."] * 16
        row[2], row[3], row[12], row[13] = "l", "d", "l", "d"
        if y % 4 in (1, 2):
            for x in range(4, 12):
                row[x] = "m" if y % 4 == 1 else "d"
        rows.append("".join(row))
    draw(name, rows, {"l": light, "m": mid, "d": dark})


ladder("block/nm_stone_ladder.png", (150, 150, 146), (128, 128, 124), (86, 86, 84))
ladder("block/nm_iron_ladder.png", (224, 224, 228), (188, 190, 196), (120, 122, 130))

ROD = [
    "................",
    ".............ii.",
    "............iLi.",
    "...........iLi..",
    "..........iLis..",
    ".........iLi.s..",
    "........iLi..s..",
    ".......iLi...s..",
    "......iLi....s..",
    ".....iLi.....s..",
    "....wWi......s..",
    "...wWw.......s..",
    "..wWw.......sss.",
    ".wWw........s.s.",
    "wWw..........ss.",
    "ww..............",
]
CAST = [r[:13] + ("s" if 4 <= y <= 15 else ".") + ".." for y, r in enumerate(ROD)]
ROD_COLOURS = {"i": (96, 98, 108), "L": (214, 216, 224), "w": (70, 46, 24), "W": (128, 88, 46), "s": (60, 60, 60)}
draw("item/nm_iron_fishing_rod.png", ROD, ROD_COLOURS)
draw("item/nm_iron_fishing_rod_cast.png", CAST, ROD_COLOURS)

draw("item/nm_dung_apple.png", [
    "................",
    "........s.......",
    ".......ss.......",
    ".......s........",
    "....ddd.sdd.....",
    "...dmmmddmmd....",
    "..dmllmmmmmmd...",
    "..dmlmmmmdmmd...",
    "..dmmmmmmmmmd...",
    "..dmmmdmmmlmd...",
    "..dmmmmmmmmmd...",
    "...dmmmmdmmd....",
    "...ddmmmmmdd....",
    "....ddmddmd.....",
    ".....dd..dd.....",
    "................",
], {"s": (70, 48, 20), "d": (52, 30, 8), "m": (104, 70, 24), "l": (148, 112, 46)})
print("ok")
