"""Draws the 16x16 textures of the element dragon bone blades, their charges and the Storm Capacitor (own art).

Run: python3 -I tools/gen_dragon_blade_art.py   (needs Pillow; output is committed, so only run it to change the art)
"""
import os

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TEX = os.path.join(ROOT, "src/main/resources/assets/btcf/textures")

# dark, mid, light
ELEMENTS = {
    "spark": ((0x6E, 0x55, 0xC8), (0xB7, 0x9C, 0xFF), (0xF4, 0xEE, 0xFF)),
    "ember": ((0x9E, 0x2B, 0x0E), (0xF2, 0x6B, 0x1D), (0xFF, 0xD3, 0x5A)),
    "rime": ((0x23, 0x6C, 0x9C), (0x55, 0xBF, 0xE8), (0xE3, 0xFA, 0xFF)),
}
BONE_OUT, BONE_DARK, BONE, BONE_LIGHT = (0x4A, 0x40, 0x2E), (0xA8, 0x9A, 0x78), (0xD8, 0xCC, 0xA8), (0xF2, 0xEA, 0xCF)
GRIP_DARK, GRIP = (0x2A, 0x1B, 0x10), (0x5E, 0x3D, 0x22)


def picture(rows, colours):
    assert len(rows) == 16 and all(len(r) == 16 for r in rows), [len(r) for r in rows]
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c != ".":
                img.putpixel((x, y), colours[c] + (255,))
    return img


BLADE = [
    ".............OOO",
    "............OLLO",
    "...........OLBEO",
    "..........OLBEO.",
    ".........OLBEO..",
    "........OLBEO...",
    ".......OLBEO....",
    "..oo..OLBEO.....",
    "..omooLBEO......",
    "...omMmEO.......",
    "....omMo........",
    "...gGomMo.......",
    "..gGg.oomo......",
    ".gGg....oo......",
    "oMg.............",
    "ooo.............",
]

CHARGE = {
    "spark": [
        "................",
        "......oooo......",
        "....oommmmoo....",
        "...ommmmlmmmo...",
        "...ommmllmmmo...",
        "..ommmllmmmmmo..",
        "..ommllmmmmmmo..",
        "..omlllllllmmo..",
        "..ommmmmmllmmo..",
        "..ommmmmllmmmo..",
        "...ommmllmmmo...",
        "...ommmlmmmmo...",
        "....oommmmoo....",
        "......oooo......",
        "................",
        "................",
    ],
    "ember": [
        "................",
        "......oooo......",
        "....oommmmoo....",
        "...ommmmlmmmo...",
        "...ommmllmmmo...",
        "..ommmmllmmmmo..",
        "..ommmlllmlmmo..",
        "..omlmlllllmmo..",
        "..omllllllllmo..",
        "..omlllmmlllmo..",
        "...omllmmllmo...",
        "...ommllllmmo...",
        "....oommmmoo....",
        "......oooo......",
        "................",
        "................",
    ],
    "rime": [
        "................",
        "......oooo......",
        "....oommmmoo....",
        "...ommmmlmmmo...",
        "...omlmmlmmlo...",
        "..ommmlmlmlmmo..",
        "..ommmmlllmmmo..",
        "..omllllllllmo..",
        "..ommmmlllmmmo..",
        "..ommmlmlmlmmo..",
        "...omlmmlmmlo...",
        "...ommmmlmmmo...",
        "....oommmmoo....",
        "......oooo......",
        "................",
        "................",
    ],
}

BONE_PIC = [
    "................",
    "..........OOO...",
    ".........OLLBO..",
    ".........OLBBOO.",
    "........OLBPBLBO",
    ".......OLBPBOBBO",
    "......OLBPBDOOO.",
    ".....OLBPBDO....",
    "....OLBPBDO.....",
    ".OOOLBPBDO......",
    "OLLBBPBDO.......",
    "OLBBBBDO........",
    ".OOOLBBO........",
    "....OBDO........",
    ".....OO.........",
    "................",
]


def capacitor(face):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 255))
    steel, steel_dark, steel_light = (0x6B, 0x70, 0x78), (0x3A, 0x3E, 0x45), (0x98, 0x9E, 0xA6)
    copper, copper_dark = (0xC8, 0x77, 0x45), (0x86, 0x49, 0x2A)
    glow = ELEMENTS["spark"]
    for y in range(16):
        for x in range(16):
            edge = x in (0, 15) or y in (0, 15)
            c = steel_dark if edge else steel
            if not edge and (x == 1 or y == 1):
                c = steel_light
            if face == "side" and 2 <= x <= 13 and y in (4, 5, 7, 8, 10, 11):
                c = copper if y in (4, 7, 10) else copper_dark
            if face in ("top", "top_charged"):
                r = max(abs(x - 7.5), abs(y - 7.5))
                if 3.5 <= r <= 5.5:
                    c = copper if (x + y) % 2 == 0 else copper_dark
                if r <= 2.5:
                    c = steel_dark if face == "top" else (glow[2] if r <= 1.5 else glow[1])
            if face != "bottom" and (x, y) in ((2, 2), (13, 2), (2, 13), (13, 13)):
                c = steel_light
            img.putpixel((x, y), c + (255,))
    return img


def save(img, *path):
    p = os.path.join(TEX, *path)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    img.save(p)


def main():
    for name, (dark, mid, light) in ELEMENTS.items():
        save(picture(BLADE, {"O": BONE_OUT, "L": BONE_LIGHT, "B": BONE, "E": mid, "o": dark, "m": mid, "M": light,
                             "g": GRIP_DARK, "G": GRIP}), "item", name + "_dragon_blade.png")
        save(picture(CHARGE[name], {"o": dark, "m": mid, "l": light}), "item", name + "_charge.png")
    save(picture(BONE_PIC, {"O": BONE_OUT, "L": BONE_LIGHT, "B": BONE, "D": BONE_DARK, "P": ELEMENTS["spark"][0]}),
         "item", "condensed_dragon_bone.png")
    for face in ("side", "top", "top_charged", "bottom"):
        save(capacitor(face), "block", "storm_capacitor_" + face + ".png")


if __name__ == "__main__":
    main()
