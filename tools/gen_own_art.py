#!/usr/bin/env python3
"""Our own drawings that replace BTW CE and Nightmare Mode textures which were close edits of Mojang art (see tools/vanilla_refs.json and CREDITS.md).
Everything is drawn from numbers here, no Mojang or BTW pixels are read. Run: python3 -I tools/gen_own_art.py   (needs Pillow)
   python3 -I tools/gen_own_art.py --check   compares the committed files with a fresh drawing (skipped when Pillow is missing)
tools/vanilla_refs.py apply calls this after the generators, so a rerun of tools/gen_registry.py cannot bring the BTW edits back.
Slot positions of the screens are the ones the menus use (MachineMenuKind, GuiClient)."""
import os
import random
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TEX = os.path.join(ROOT, "src", "main", "resources", "assets", "btcf", "textures")

# ---- screens: 256 x 256 file, picture in the top left corner
SLOTS_PLAYER = lambda top: [(8 + 18 * c, top + 18 * r) for r in range(3) for c in range(9)] + [(8 + 18 * c, top + 58) for c in range(9)]
SCREENS = {
    # name: (width, height, slots (x, y of the 16 x 16 inside), arrows (x, y, w))
    "hamper": (176, 167, [(62 + 18 * c, 17 + 18 * r) for r in range(3) for c in range(3)] + SLOTS_PLAYER(85) [:27] + [(8 + 18 * c, 143) for c in range(9)], []),
    # BTW's layout: a 2 x 2 rope hold under a gear that lights up (drawn at 176, 0) while the pulley has mechanical power
    "pulley": (176, 174, [(71 + 18 * c, 43 + 18 * r) for r in range(2) for c in range(2)] + SLOTS_PLAYER(93)[:27]
               + [(8 + 18 * c, 151) for c in range(9)], []),
    "millstone": (196, 184, [(80, 45)] + SLOTS_PLAYER(102)[:27] + [(8 + 18 * c, 160) for c in range(9)], []),
    "block_dispenser": (196, 184, [(53 + 18 * c, 17 + 18 * r) for r in range(4) for c in range(4)] + SLOTS_PLAYER(102)[:27]
                        + [(8 + 18 * c, 160) for c in range(9)], []),
    "soulforge": (176, 184, [(23 + 18 * c, 17 + 18 * r) for r in range(4) for c in range(4)] + [(132, 40)] + SLOTS_PLAYER(102)[:27]
                  + [(8 + 18 * c, 160) for c in range(9)], [(100, 44, 22)]),
}


def screen(name):
    from PIL import Image
    w, h, slots, arrows = SCREENS[name]
    im = Image.new("RGBA", (256, 256), (0, 0, 0, 0))
    px = im.load()
    for y in range(h):
        for x in range(w):
            px[x, y] = (198, 198, 198, 255)
    for x in range(w):  # bevel: light top and left, dark bottom and right, black corners cut
        for t in range(3):
            px[x, t] = (255, 255, 255, 255) if t < 2 else (198, 198, 198, 255)
            px[x, h - 1 - t] = (85, 85, 85, 255) if t < 2 else (198, 198, 198, 255)
    for y in range(h):
        for t in range(3):
            px[t, y] = (255, 255, 255, 255) if t < 2 else (198, 198, 198, 255)
            px[w - 1 - t, y] = (85, 85, 85, 255) if t < 2 else (198, 198, 198, 255)
    for (x, y) in [(0, 0), (w - 1, 0), (0, h - 1), (w - 1, h - 1)]:
        px[x, y] = (0, 0, 0, 0)
    for sx, sy in slots:  # 18 x 18 slot: dark top and left, white bottom and right, grey inside
        for i in range(18):
            px[sx - 1 + i, sy - 1] = (55, 55, 55, 255)
            px[sx - 1, sy - 1 + i] = (55, 55, 55, 255)
            px[sx - 1 + i, sy + 16] = (255, 255, 255, 255)
            px[sx + 16, sy - 1 + i] = (255, 255, 255, 255)
        for yy in range(16):
            for xx in range(16):
                px[sx + xx, sy + yy] = (139, 139, 139, 255)
    for ax, ay, aw in arrows:  # progress arrow outline, dark grey
        for i in range(aw):
            px[ax + i, ay + 4] = (85, 85, 85, 255)
            px[ax + i, ay + 5] = (85, 85, 85, 255)
        for i in range(5):
            for dy in (i - 4, 4 - i):
                px[ax + aw - 5 + i, ay + 4 + dy] = (85, 85, 85, 255)
    if name == "pulley":
        gear = ["......##......",
                "..##..##..##..",
                "..##########..",
                "...########...",
                "...##oooo##...",
                ".###oo..oo###.",
                "####o....o####",
                "####o....o####",
                ".###oo..oo###.",
                "...##oooo##...",
                "...########...",
                "..##########..",
                "..##..##..##..",
                "......##......"]
        for y, row in enumerate(gear):
            for x, ch in enumerate(row):
                if ch == ".":
                    continue
                px[80 + x, 18 + y] = (139, 139, 139, 255)  # unpowered: a grey shadow in the panel
                px[176 + x, y] = (92, 68, 40, 255) if ch == "o" else (164, 126, 76, 255)
    return im


def sprite(rows, palette):
    from PIL import Image
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch in palette:
                im.putpixel((x, y), palette[ch] + (255,))
    return im


IRON = {"I": (190, 190, 190), "i": (140, 140, 140), "d": (80, 80, 80), "H": (110, 75, 40), "h": (145, 100, 55)}


def tool(head_cells):
    """Handle from the bottom left to the top right, plus the head cells given as {(x, y): letter}."""
    grid = [["." for _ in range(16)] for _ in range(16)]
    for t in range(11):
        grid[13 - t][2 + t] = "h" if t % 2 else "H"
    for (x, y), ch in head_cells.items():
        grid[y][x] = ch
    return ["".join(r) for r in grid]


def mattock():
    cells = {}
    for k in range(-4, 4):  # head across the handle's end: pick to the left, flat blade to the right
        cells[(11 + k, 4 + k)] = "I"
        cells[(10 + k, 4 + k)] = "i"
    return sprite(tool(cells), IRON)


def battleaxe():
    cells = {}
    for y in range(1, 9):  # broad blade on the left of the handle's top
        for x in range(4, 12):
            if x + y < 15 and x + (8 - y) > 5 and abs((x - 8)) + abs(y - 4) < 8:
                cells[(x, y)] = "I" if (x + y) % 3 else "i"
    for y in range(2, 8):
        cells[(3, y)] = "d"
    return sprite(tool(cells), IRON)


def bucket(content):
    pal = {"o": (150, 150, 150), "O": (105, 105, 105), "c": content, "C": tuple(max(0, v - 30) for v in content)}
    rows = ["................",
            "....o......o....",
            ".....o....o.....",
            "....oooooooo....",
            "...oOccccccOo...",
            "...oOCccccCOo...",
            "...oOOOOOOOOo...",
            "...ooooooooooo..",
            "....oOOOOOOOo...",
            "....oOOOOOOOo...",
            "....oOOOOOOOo...",
            "....oOOOOOOOo...",
            ".....oOOOOOo....",
            ".....oooooooo...",
            "................",
            "................"]
    rows = [r[:16].ljust(16, ".") for r in rows]
    return sprite(rows, pal)


def noise_block(base, spread, seed, extra=None):
    from PIL import Image
    rnd = random.Random(seed)
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            d = rnd.randint(-spread, spread)
            im.putpixel((x, y), tuple(max(0, min(255, b + d)) for b in base) + (255,))
    if extra:
        extra(im)
    return im


def companion_front(im):
    heart = ["..aa..aa..", ".aaaaaaaa.", "aaaaaaaaaa", "aaaaaaaaaa", ".aaaaaaaa.", "..aaaaaa..", "...aaaa...", "....aa...."]
    for y, row in enumerate(heart):
        for x, ch in enumerate(row):
            if ch == "a":
                im.putpixel((3 + x, 4 + y), (235, 90, 130, 255))


def enchanter_top(im):
    import math
    for y in range(16):
        for x in range(16):
            r = math.hypot(x - 7.5, y - 7.5)
            if 4.6 < r < 6.0:
                im.putpixel((x, y), (190, 40, 40, 255))
            elif r < 1.5:
                im.putpixel((x, y), (230, 120, 40, 255))


def stump(bark, dark, seed):
    """Side of a tree stump: bark in vertical ridges, a pale cut rim on top and roots that widen into shadow at the bottom."""
    from PIL import Image
    rnd = random.Random(seed)
    im = Image.new("RGBA", (16, 16))
    ridge = [rnd.choice((-14, -6, 0, 6, 12)) for _ in range(16)]
    for y in range(16):
        for x in range(16):
            base = bark
            if rnd.random() < 0.18 or (ridge[x] < -6 and y % 5 != 0):
                base = dark
            d = ridge[x] // 2 + rnd.randint(-5, 5)
            if y >= 12 and (x * 7 + seed) % 5 >= 15 - y:
                base = dark
                d -= 10
            if y < 2:
                base = tuple(min(255, v + 45) for v in bark)
            im.putpixel((x, y), tuple(max(0, min(255, v + d)) for v in base) + (255,))
    return im


def powered_rail(plate, plate_dark):
    """Detector rail while a cart is on it: four ties, two iron rails and a red-rimmed plate."""
    from PIL import Image
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))

    def box(x0, y0, x1, y1, c):
        for y in range(y0, y1):
            for x in range(x0, x1):
                im.putpixel((x, y), c + (255,))
    for y in (1, 5, 9, 13):  # ties
        box(1, y, 15, y + 1, (128, 94, 56))
        box(1, y + 1, 15, y + 2, (92, 66, 38))
    for x in (2, 12):  # rails over the ties
        box(x, 0, x + 1, 16, (178, 180, 186))
        box(x + 1, 0, x + 2, 16, (108, 110, 118))
        for y in (3, 11):
            box(x, y, x + 1, y + 1, (150, 152, 158))
    box(5, 5, 11, 11, (214, 40, 30))  # lit rim: the rail is powered
    box(5, 10, 11, 11, (150, 22, 18))
    box(6, 6, 10, 10, plate)
    box(6, 9, 10, 10, plate_dark)
    box(9, 6, 10, 10, plate_dark)
    return im


def blood_bucket():
    pal = {"o": (92, 92, 98), "O": (188, 188, 194), "c": (178, 18, 22), "C": (140, 8, 14)}
    rows = ["................", "....o......o....", ".....o....o.....", "....oooooooo....", "...oOccccccOo...",
            "...oOCccccCOo...", "...oOOOOOOOOo...", "...oooooooooo...", "....oOOOOOOOo...", "....oOOOOOOOo...",
            "....oOOOOOOOo...", "....oOOOOOOOo...", ".....oOOOOOo....", ".....oooooooo...", "................", "................"]
    return sprite(rows, pal)


def deep_steel_ore():
    from PIL import Image
    rnd = random.Random(4711)
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        band = rnd.choice((-10, -4, 0, 5, 9))  # flat layers, like slate
        x = 0
        while x < 16:
            run, d = rnd.randint(2, 6), rnd.randint(-5, 5)
            for i in range(x, min(16, x + run)):
                v = band + d
                im.putpixel((i, y), (74 + v, 74 + v, 80 + v, 255))
            x += run
    for cx, cy in ((3, 3), (11, 2), (7, 8), (2, 12), (12, 11)):
        for dx, dy in ((0, 0), (1, 0), (-1, 0), (0, 1), (1, 1), (0, -1)):
            im.putpixel((cx + dx, cy + dy), (16, 17, 22, 255))
        im.putpixel((cx, cy), (96, 108, 130, 255))
    return im


def own_files():
    out = {}
    for name in SCREENS:
        out["gui/%s.png" % name] = lambda n=name: screen(n)
    out["block/oak_stump.png"] = lambda: stump((110, 87, 52), (72, 56, 32), 21)
    out["block/spruce_stump.png"] = lambda: stump((70, 48, 24), (42, 28, 12), 22)
    out["block/birch_stump.png"] = lambda: stump((205, 205, 198), (80, 78, 70), 23)
    out["block/jungle_stump.png"] = lambda: stump((90, 72, 30), (55, 45, 15), 24)
    out["item/mattock.png"] = mattock
    out["item/battleaxe.png"] = battleaxe
    out["item/cement_bucket.png"] = lambda: bucket((170, 170, 165))
    out["item/chocolate_milk_bucket.png"] = lambda: bucket((110, 70, 40))
    out["block/companion_cube_front.png"] = lambda: noise_block((225, 225, 225), 6, 11, companion_front)
    out["block/infernal_enchanter_top.png"] = lambda: noise_block((45, 25, 55), 8, 12, enchanter_top)
    out["block/hand_crank_bottom.png"] = lambda: noise_block((125, 125, 125), 14, 13)
    out["block/wooden_detector_rail_powered.png"] = lambda: powered_rail((166, 122, 72), (112, 80, 44))
    out["block/steel_detector_rail_powered.png"] = lambda: powered_rail((72, 62, 70), (30, 24, 30))
    out["item/nm_blood_milk.png"] = blood_bucket
    out["block/nm_deepslate_steel_ore.png"] = deep_steel_ore
    return out


def main():
    try:
        import PIL  # noqa: F401
    except ImportError:
        print("Pillow missing, own art not drawn")
        return 0
    bad = 0
    for rel, make in own_files().items():
        path = os.path.join(TEX, rel)
        im = make()
        if "--check" in sys.argv:
            from PIL import Image
            if not os.path.exists(path) or Image.open(path).convert("RGBA").tobytes() != im.tobytes():
                print("differs:", rel)
                bad += 1
        else:
            os.makedirs(os.path.dirname(path), exist_ok=True)
            im.save(path)
    if "--check" in sys.argv:
        print("gen_own_art CHECK", "OK" if not bad else "MISMATCH")
    return 1 if bad else 0


if __name__ == "__main__":
    sys.exit(main())
