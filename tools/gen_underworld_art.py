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


# The giant mushrooms: (base, darker, lighter) for each flesh
YELLOW = ["c8c446", "a9a535", "dcd968"]
PURPLE = ["9a4fc8", "7b36ab", "b36fda"]
CAP_YELLOW = ["f4dc12", "e8cc08", "fbe838"]
CAP_WHITE = ["d8d8d8", "cccccc", "e4e4e4"]
STEM = ["c2bcac", "aba592", "d2cdc0"]


def blobs(seed, shades, pores):
    """A soft flesh: a speckled ground with a few two-pixel pores."""
    image = speckle(seed, shades, [6, 2, 2])
    pick = random.Random(seed + " pores")
    for _ in range(pores):
        x, y = pick.randrange(16), pick.randrange(16)
        image.putpixel((x, y), rgb(shades[1]))
        image.putpixel(((x + 1) % 16, y), rgb(shades[1]))
        image.putpixel((x, (y + 15) % 16), rgb(shades[2]))
    return image


def stem():
    image = speckle("mushroom stem", STEM, [8, 2, 2])
    pick = random.Random("mushroom stem grain")
    for _ in range(18):
        x, y, length = pick.randrange(16), pick.randrange(16), pick.randrange(3, 8)
        colour = rgb(pick.choice([STEM[1], STEM[2]]))
        for i in range(length):
            image.putpixel((x, (y + i) % 16), colour)
    return image


def innards():
    """Cracked, crumbly stem: pale lumps in darker seams."""
    pick = random.Random("mushroom innards")
    seeds = [(pick.randrange(16), pick.randrange(16), pick.choice(["c2bcac", "b3ad9c", "cfc9bb"])) for _ in range(14)]

    def near(x, y):
        def far(point):
            dx, dy = min(abs(x - point[0]), 16 - abs(x - point[0])), min(abs(y - point[1]), 16 - abs(y - point[1]))
            return dx * dx + dy * dy
        ordered = sorted(seeds, key=far)
        return ordered[0], far(ordered[1]) - far(ordered[0])

    image = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            point, gap = near(x, y)
            image.putpixel((x, y), rgb("7f7a65" if gap <= 2 else point[2]))
    return image


def shelves():
    """Blue mushroom-wood shelves with two rows of books."""
    wood = speckle("shelf wood", ["1565b0", "0e4f8e", "1b74c6"], [6, 2, 2])
    for y in (0, 7, 8, 15):
        for x in range(16):
            wood.putpixel((x, y), rgb("0b3f73" if y in (7, 15) else "1b74c6"))
    top = wood.copy()
    for x in (0, 5, 10, 15):
        for y in range(16):
            top.putpixel((x, y), rgb("0b3f73"))
    side = wood.copy()
    pick = random.Random("shelf books")
    covers = ["8c1f2a", "c9a227", "1f7a5c", "6d2a85", "b34a1c", "2a8f9e", "a3316b", "3d6b21"]
    for low in (1, 9):
        x = 1
        while x < 15:
            width, height = pick.choice([1, 2, 2]), pick.choice([4, 5, 6])
            colour = rgb(pick.choice(covers))
            band = tuple(min(255, c + 60) for c in colour[:3]) + (255,)
            for dx in range(min(width, 15 - x)):
                for dy in range(6):
                    empty = rgb("10223f")
                    cover = band if dy == 6 - height + 1 else colour
                    side.putpixel((x + dx, low + dy), cover if dy >= 6 - height else empty)
            x += width
    return side, top


def mushrooms():
    save(stem(), "nm_mush_stem")
    save(innards(), "nm_mush_innards")
    save(blobs("yellow cap", CAP_YELLOW, 6), "nm_mush_cap_yellow")
    save(blobs("white cap", CAP_WHITE, 6), "nm_mush_cap_white")
    save(blobs("yellow wall", YELLOW, 16), "nm_mush_wall_yellow")
    save(blobs("purple flesh", PURPLE, 16), "nm_mush_purple")
    save(blobs("yellow floor", ["bdbb52", "9c9a3c", "d2d078"], 22), "nm_mush_floor_yellow")
    save(blobs("yellow gills", ["dad76c", "8d8a2e", "eeeb98"], 30), "nm_mush_gills_yellow")
    side, top = shelves()
    save(side, "nm_mush_bookshelf")
    save(top, "nm_mush_bookshelf_top")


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

    mushrooms()


if __name__ == "__main__":
    main()
