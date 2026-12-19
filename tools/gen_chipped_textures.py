#!/usr/bin/env python3
"""Writes the bark-chipped log side textures (<wood>_chipped_log.png) used by chewed logs.

BTW shows a chewed log as smooth, mottled wood with the bark gone (playtest 1: the stump bark texture looked wrong).
We draw our own 16x16 textures (no BTW pixels): the mean colour of the wood's stump texture, a little lighter,
with low-contrast deterministic mottling and faint vertical streaks. Run from the repo root; needs Pillow.
"""
import os
import random
from PIL import Image

TEX = os.path.join("src", "main", "resources", "assets", "btcf", "textures", "block")
WOODS = ("oak", "spruce", "birch", "jungle")


def mean_colour(path):
    im = Image.open(path).convert("RGB")
    px = list(im.getdata())
    return tuple(sum(p[i] for p in px) / len(px) for i in range(3))


def make(wood):
    base = mean_colour(os.path.join(TEX, "%s_stump.png" % wood))
    lift = 1.12 if wood != "birch" else 0.9
    rng = random.Random("chipped:" + wood)
    # smooth field: 4x4 coarse noise, bilinear upsampled, plus per-column streak offset
    coarse = [[rng.uniform(-1, 1) for _ in range(5)] for _ in range(5)]
    streak = [rng.uniform(-0.5, 0.5) for _ in range(16)]
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            gx, gy = x / 4.0, y / 4.0
            x0, y0 = int(gx), int(gy)
            fx, fy = gx - x0, gy - y0
            v = (coarse[y0][x0] * (1 - fx) * (1 - fy) + coarse[y0][x0 + 1] * fx * (1 - fy)
                 + coarse[y0 + 1][x0] * (1 - fx) * fy + coarse[y0 + 1][x0 + 1] * fx * fy)
            v = v * 0.07 + streak[x] * 0.05 + rng.uniform(-0.025, 0.025)
            im.putpixel((x, y), tuple(max(0, min(255, int(c * lift * (1 + v)))) for c in base) + (255,))
    return im


def main():
    for w in WOODS:
        make(w).save(os.path.join(TEX, "%s_chipped_log.png" % w))
        print("wrote", w)


if __name__ == "__main__":
    main()
