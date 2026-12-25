#!/usr/bin/env python3 -I
"""Draws the textures of Nightmare Mode items that are our own art (the source's versions are recolours of the game's
textures, which may not be committed), and of the Blood Chest, Steel Locker and Hellforge. Run: python3 -I tools/gen_nightmare_gear_art.py (needs Pillow)."""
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

def chest(name, body, edge, band, latch):
    """Top, side and front of a chest of our own drawing: a framed box with a band, the front with a latch."""
    for face in ("top", "side", "front"):
        im = Image.new("RGBA", (16, 16), body + (255,))
        for y in range(16):
            for x in range(16):
                c = body
                if (x * 7 + y * 3) % 11 == 0:
                    c = tuple(max(v - 10, 0) for v in body)
                # the model shows x 1..14, and y 2..15 on the sides
                left, right, low, high = 1, 14, (15 if face != "top" else 14), (2 if face != "top" else 1)
                if x in (left, right) or y in (low, high):
                    c = edge
                elif face != "top" and y in (6, 7):
                    c = band
                im.putpixel((x, y), c + (255,))
        if face == "front":
            for x in (7, 8):
                for y in (6, 7, 8, 9):
                    im.putpixel((x, y), latch + (255,))
        im.save(OUT / f"block/{name}_{face}.png")


chest("nm_blood_chest", (116, 22, 26), (52, 6, 10), (162, 40, 40), (232, 196, 120))
chest("nm_steel_locker", (82, 86, 94), (34, 36, 42), (120, 126, 138), (206, 210, 220))


def hellforge(name, mouth=None):
    """Nether brick courses; the front has a mouth above and a fuel slot below (glowing when lit)."""
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 255))
    for y in range(16):
        for x in range(16):
            shift = 0 if (y // 4) % 2 == 0 else 4
            mortar = y % 4 == 3 or (x + shift) % 8 == 7
            c = (38, 14, 16) if mortar else (86 + (x * 5 + y * 11) % 3 * 7, 32, 34)
            if mouth is not None:
                if 3 <= x <= 12 and 2 <= y <= 8:
                    c = (60, 56, 60) if x in (3, 12) or y in (2, 8) else (16, 8, 8)
                elif 3 <= x <= 12 and 11 <= y <= 14:
                    c = (60, 56, 60) if x in (3, 12) or y in (11, 14) else mouth[(x + y) % len(mouth)]
            im.putpixel((x, y), c + (255,))
    im.save(OUT / f"block/{name}.png")


hellforge("nm_hellforge_side")
hellforge("nm_hellforge_front", [(20, 10, 8)])
hellforge("nm_hellforge_front_lit", [(255, 188, 48), (236, 108, 20), (255, 140, 30)])
print("ok")
