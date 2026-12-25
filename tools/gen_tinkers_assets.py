"""Draws the few 16x16 textures btcf adds for Tinkers' Construct (own art, no Tinkers file is copied):

  tool/shovel/head.png, head_broken.png   grey base of the shovel head; Tinkers tints it with the material colour
  (and the same two as head_*_tconstruct_unknown.png, the sprite Tinkers uses when a tool has no material)
  gui/tinker_pattern/shovel_head.png      the pattern icon in the part builder
  cast/ sand_cast/ red_sand_cast / shovel_head.png   the three casts of the shovel head
  dragon_bone_club.png                    the club (bone club recoloured), only when the bone club texture is there

Run: python3 -I tools/gen_tinkers_assets.py   (needs Pillow; output is committed, so only run it to change the art)
"""
import math
import os
import sys

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TEX = os.path.join(ROOT, "src/main/resources/assets/btcf/textures")

OUT, DARK, MID, LIGHT, SHINE = 0x3F, 0x66, 0xB2, 0xD8, 0xFF


def blade_mask():
    """Spade blade, tip to the upper right, socket on the end of the handle (12,4)."""
    cells = set()
    ax, ay = 1 / math.sqrt(2), -1 / math.sqrt(2)  # direction away from the handle
    for y in range(16):
        for x in range(16):
            dx, dy = x + 0.5 - 11.0, y + 0.5 - 5.0
            t = dx * ax + dy * ay          # along the blade, 0 at the socket
            w = abs(dx * -ay + dy * ax)    # distance from the axis
            if t < -0.4 or t > 6.2:
                continue
            half = 1.2 + 1.55 * min(t, 3.0) / 3.0 if t <= 3.0 else 2.75 * math.sqrt(max(0.0, 1 - ((t - 3.0) / 3.3) ** 2))
            if w <= half:
                cells.add((x, y))
    return cells


def head(broken=False):
    cells = blade_mask()
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    ax, ay = 1 / math.sqrt(2), -1 / math.sqrt(2)
    for (x, y) in cells:
        edge = any((x + dx, y + dy) not in cells for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
        dx, dy = x + 0.5 - 11.0, y + 0.5 - 5.0
        side = dx * -ay + dy * ax  # + = lower right side of the axis
        v = OUT if edge else (LIGHT if side < -0.9 else MID if side < 0.7 else DARK)
        if not edge and side < -0.2 and dx * ax + dy * ay > 3.5:
            v = SHINE
        img.putpixel((x, y), (v, v, v, 255))
    if broken:  # a bite out of the middle
        for (x, y) in list(cells):
            dx, dy = x + 0.5 - 12.6, y + 0.5 - 2.8
            if dx * dx + dy * dy < 2.2:
                img.putpixel((x, y), (0, 0, 0, 0))
    return img


def silhouette(color, outline=None):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    cells = blade_mask()
    for (x, y) in cells:
        img.putpixel((x, y), color + (255,))
    # little handle stub so the pattern reads as a shovel head
    for i in range(0, 5):
        img.putpixel((10 - i, 6 + i), (color + (255,)))
    return img


def cast(base, dark, light, hole):
    img = Image.new("RGBA", (16, 16), base + (255,))
    for x in range(16):
        img.putpixel((x, 15), dark + (255,))
        img.putpixel((15, x), dark + (255,))
        img.putpixel((x, 0), light + (255,))
        img.putpixel((0, x), light + (255,))
    # the empty head shape cut into the plate, moved a bit left and down so it sits in the middle
    for (x, y) in blade_mask():
        xx, yy = x - 3, y + 4
        if 0 <= xx < 16 and 0 <= yy < 16:
            img.putpixel((xx, yy), hole + (255,))
    for i in range(0, 4):
        img.putpixel((7 - i, 10 + i), hole + (255,))
    return img


def save(img, rel):
    path = os.path.join(TEX, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)
    print("wrote", os.path.relpath(path, ROOT))


def main():
    save(head(), "item/tool/shovel/head.png")
    # Tinkers asks for this sprite for a shovel of no material (the creative tab and JEI): without it, a missing texture
    save(head(), "item/tool/shovel/head_tconstruct_unknown.png")
    save(head(True), "item/tool/shovel/head_broken.png")
    save(head(True), "item/tool/shovel/head_broken_tconstruct_unknown.png")
    save(silhouette((0x32, 0x32, 0x32)), "gui/tinker_pattern/shovel_head.png")
    save(cast((0xFD, 0xF5, 0x5F), (0xED, 0xAD, 0x17), (0xFE, 0xFF, 0xBD), (0xC8, 0x8A, 0x10)), "item/cast/shovel_head.png")
    save(cast((0xE3, 0xDB, 0xB0), (0xD1, 0xBA, 0x8A), (0xED, 0xEB, 0xCB), (0xB8, 0xA3, 0x78)), "item/sand_cast/shovel_head.png")
    save(cast((0xCB, 0x6E, 0x24), (0xAC, 0x57, 0x12), (0xD9, 0x7B, 0x30), (0x8E, 0x45, 0x0C)), "item/red_sand_cast/shovel_head.png")
    club = os.path.join(TEX, "item/bone_club.png")
    if os.path.exists(club):
        im = Image.open(club).convert("RGBA")
        for y in range(im.size[1]):
            for x in range(im.size[0]):
                r, g, b, a = im.getpixel((x, y))
                if a:  # warm bone to a cooler, greyer dragon bone with a faint blue
                    lum = (r + g + b) / 3
                    im.putpixel((x, y), (int(lum * 0.86), int(lum * 0.93), min(255, int(lum * 1.08)), a))
        save(im, "item/dragon_bone_club.png")


if __name__ == "__main__":
    sys.exit(main())
