#!/usr/bin/env python3
"""Draws the Underworld textures that Nightmare Mode made by recolouring Mojang's art, so they are ours (MIT).

Only colours are shared with the originals; the pixel patterns come from the seeded noise below.
Usage: python3 -I tools/gen_underworld_art.py
"""
import os
import random

from PIL import Image

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src/main/resources/assets/btcf/textures/block")


def rgb(text):
    return tuple(int(text[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


def speckle(seed, colours, weights):
    pick = random.Random(seed)
    image = Image.new("RGBA", (16, 16))
    image.putdata([rgb(pick.choices(colours, weights)[0]) for _ in range(256)])
    return image


def save(image, name):
    image.save(os.path.join(OUT, name + ".png"))


DIRT = (["783533", "985146", "bd6d59", "56191f", "876885"], [34, 30, 16, 16, 4])


def main():
    dirt = speckle("flower dirt", *DIRT)
    save(dirt, "nm_flower_dirt")

    side = dirt.copy()
    grass = speckle("flower grass edge", ["d5cb06", "bfb703", "ede00d", "aea800"], [4, 3, 2, 1])
    pick = random.Random("flower grass fringe")
    for x in range(16):
        for y in range(pick.choice([2, 3, 3, 4, 5])):
            side.putpixel((x, y), grass.getpixel((x, y)))
    save(side, "nm_flower_grass_side")

    bark = speckle("void bark", ["2e2e2e", "454545", "4f4f4f"], [5, 3, 1])
    pick = random.Random("void bark cracks")
    for _ in range(14):
        x, y, length = pick.randrange(16), pick.randrange(16), pick.randrange(2, 7)
        for i in range(length):
            bark.putpixel((x, (y + i) % 16), rgb(pick.choice(["0c0c0c", "050505"])))
    save(bark, "nm_void_log")

    top = speckle("void heartwood", ["1b1b1b", "202020", "171717"], [1, 1, 1])
    for ring, colour in ((0, "404040"), (3, "262626"), (5, "101010")):
        for i in range(ring, 16 - ring):
            for x, y in ((i, ring), (i, 15 - ring), (ring, i), (15 - ring, i)):
                top.putpixel((x, y), rgb(colour))
    save(top, "nm_void_log_top")


if __name__ == "__main__":
    main()
