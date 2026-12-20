#!/usr/bin/env python3
"""Write the 16x16 dark stone tile used as the background of every advancement tab (own art, procedural, seeded).
Usage: python3 -I tools/gen_advancement_background.py   (needs Pillow)"""
import pathlib, random
from PIL import Image

OUT = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/assets/btcf/textures/gui/advancements/backgrounds/btw_stone.png"
rnd = random.Random(1218)
img = Image.new("RGB", (16, 16))
for x in range(16):
    for y in range(16):
        v = 44 + rnd.randint(-7, 7)
        img.putpixel((x, y), (v, v, v + 1))
# a few darker cracks and lighter flecks so the repeat is less obvious
for _ in range(10):
    x, y = rnd.randrange(16), rnd.randrange(16)
    d = rnd.choice((-12, 10))
    r, g, b = img.getpixel((x, y))
    img.putpixel((x, y), (r + d, g + d, b + d))
OUT.parent.mkdir(parents=True, exist_ok=True)
img.save(OUT, optimize=True)
print("wrote", OUT)
