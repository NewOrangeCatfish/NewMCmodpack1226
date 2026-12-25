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


# A small drawing for an item: each letter is one of the colours, a dot is empty
POLLEN = ["................", "................", "......a.........", "....a...c.......", "........b.......", "......bbab..a...",
          "...c.bbaabb.....", "....bbacaabb....", "...bbaaaacabb...", "..bbacaaaaaabb..", "..baaaacaacaab..", ".bbcaaaaaaaaabb.",
          ".dbbaacaaacabbd.", "..ddbbbbbbbbdd..", "....dddddddd....", "................"]
MEAT = ["................", "................", "................", ".........ddd....", ".......ddaaad...", "......daabaad...",
        ".....daaaaacd...", "....daabaaacd...", "...daaaaabacd...", "..daacaaaaacd...", "..daaaaaaaccd...", "..daabaaaccd....",
        "..dcaaacccd.....", "...ddccddd......", ".....dd.........", "................"]


def icon(rows, colours, name):
    image = Image.new("RGBA", (16, 16))
    for y, row in enumerate(rows):
        for x, letter in enumerate(row):
            if letter != ".":
                image.putpixel((x, y), rgb(colours[letter]))
    image.save(os.path.join(OUT, "..", "item", name + ".png"))


def items():
    icon(POLLEN, {"a": "e9d93b", "b": "c7ab1f", "c": "fff59a", "d": "8c7410"}, "nm_bloom_pollen")
    icon(MEAT, {"a": "d9bfa6", "b": "f0dccb", "c": "b5937a", "d": "6e5446"}, "nm_raw_grub_meat")
    icon(MEAT, {"a": "a8672f", "b": "cf9150", "c": "7e4a1f", "d": "43260f"}, "nm_cooked_grub_meat")


def ore(base, seed, colours, name):
    """Our own Underworld stone with a few small lumps of metal set in it."""
    image = Image.open(os.path.join(OUT, base + ".png")).convert("RGBA")
    pick = random.Random(seed)
    for cx, cy in ((3, 3), (11, 2), (7, 8), (2, 12), (12, 11)):
        x, y = cx + pick.randrange(2), cy + pick.randrange(2)
        for dx, dy, shade in ((0, 0, 0), (1, 0, 1), (0, 1, 1), (1, 1, 2), (-1, 1, 2), (1, -1, 0)):
            if pick.random() < 0.8:
                image.putpixel(((x + dx) % 16, (y + dy) % 16), rgb(colours[shade]))
    save(image, name)


DUST = ["................", "................", "................", "................", ".........a......", "....c...........",
        "......ab....c...", ".....abbc.......", "....abcbbc.a....", "...abbbccbb.....", "..abcbbbbbcb....", "..bbbcbbcbbbc...",
        ".bbcbbbbbbbcbc..", "..cccccccccccc..", "................", "................"]
BLOB = ["................", "................", "................", "......dddd......", "....ddabbbd.....", "...dabaabbbd....",
        "...daaabbbbbd...", "..dabbbbbbbbd...", "..dbbbbbbbbcd...", "..dbbbbbbbccd...", "..dcbbbbbcccd...", "...dccccccdd....",
        "....ddccddd.....", "......dd........", "................", "................"]
BONE = ["................", "............dd..", "...........daad.", "...........daabd", "..........dabbd.", ".........dabdd..",
        "........dab.....", ".......dbd......", "......d.d.......", ".....dab........", "..dddab.........", ".daabbd.........",
        ".dabbdd.........", "..dbbd..........", "...dd...........", "................"]
THREAD = ["................", "................", ".........aa.....", "........a..b....", ".......a....b...", ".......a...b....",
          "........bbb.....", ".......ab.......", "......ab........", ".....ab...aa....", "....ab...a..b...", "...ab....a..b...",
          "...ab.....bb....", "....abbbbb......", "................", "................"]
PETAL = ["................", "................", "................", "..........ddd...", "........ddaabd..", ".......daaabbd..",
         "......daacabbd..", ".....daacabbd...", "....daacabbd....", "....dacabbbd....", "...dcabbbbd.....", "...dabbbbd......",
         "...dbbddd.......", "..d.dd..........", "................", "................"]
SEEDS = ["................", "................", "................", "....dd..........", "...dabd.........", "...dbbd...dd....",
         "....dd...dabd...", ".........dbbd...", "..........dd....", "......dd........", ".....dabd...dd..", "..dd.dbbd..dabd.",
         ".dabd.dd...dbbd.", ".dbbd.......dd..", "..dd............", "................"]
FRUIT = ["................", "................", "........e.......", ".......e........", ".....ddedd......", "....daaabbd.....",
         "...daaabbbbd....", "...daabbbbbd....", "...dabbbbbcd....", "...dbbbbbbcd....", "....dbbbbcd.....", "....dbbbccd.....",
         ".....ddcdd......", ".......d........", "................", "................"]
FLASK = ["................", "......eeee......", "......dffd......", ".......ff.......", "......d..d......", "......d..d......",
         ".....d....d.....", "....daaaaaad....", "...dacaaaabbd...", "...daaaaabbbd...", "...dbaaabbbbd...", "...dbbbbbbbbd...",
         "....dbbbbbbd....", ".....dddddd.....", "................", "................"]
HEART = ["................", "................", "...ddd....ddd...", "..daabd..daabd..", ".dacaabddaabbbd.", ".daaaabaaabbbbd.",
         ".daabbbbbbbbbbd.", ".dabbebbbbbbbcd.", "..dbbbeebbbbcd..", "...dbbbbebbcd...", "....dbbbbecd....", ".....dbbbcd.....",
         "......dbcd......", ".......dd.......", "................", "................"]
TORCH = ["................", "................", "................", "................", "................", "................",
         ".......ab.......", ".......ca.......", ".......de.......", ".......de.......", ".......de.......", ".......de.......",
         ".......de.......", ".......de.......", ".......de.......", ".......de......."]


def materials():
    ore("nm_undercobble", "titanium", ["dfe6ee", "aab6c8", "6f7d96"], "nm_titanium_ore")
    ore("nm_underrock", "tungsten", ["9fb59a", "66806a", "3c5142"], "nm_tungsten_ore")
    icon(BLOB, {"a": "eef2f7", "b": "b4bccb", "c": "7b8498", "d": "454c5e"}, "nm_raw_titanium")
    icon(DUST, {"a": "c9c2b8", "b": "7d746b", "c": "3f3a36"}, "nm_blast_dust")
    icon(BLOB, {"a": "ffb057", "b": "c9621d", "c": "8a3510", "d": "4a1a08"}, "nm_cinder_resin")
    icon(BONE, {"a": "f1ead6", "b": "cfc4a6", "d": "6d634b"}, "nm_brittle_bone")
    icon(THREAD, {"a": "e7def2", "b": "8d7ba8"}, "nm_underweb_thread")
    icon(BLOB, {"a": "fff0a0", "b": "d9b52e", "c": "9a7a12", "d": "5c4708"}, "nm_bloom_resin")
    icon(BLOB, {"a": "f2d7ff", "b": "a760c8", "c": "6c2f8c", "d": "37144a"}, "nm_mycelial_core")
    icon(PETAL, {"a": "fff1fa", "b": "f2a8da", "c": "c95fa8", "d": "7c2f66"}, "nm_lucid_petal")
    icon(SEEDS, {"a": "ffd6ee", "b": "b9679c", "d": "4f2642"}, "nm_lucid_bloom_seeds")
    icon(FRUIT, {"a": "d9f6ff", "b": "79c6e8", "c": "3f7fb0", "d": "1f3f5e", "e": "4f7a2a"}, "nm_lucid_fruit")
    icon(FLASK, {"a": "bdeeff", "b": "62b4dd", "c": "ffffff", "d": "c9d3da", "e": "8a5a32", "f": "a9713f"}, "nm_clarity_draught")
    icon(HEART, {"a": "c8f29a", "b": "6fae45", "c": "ecffd0", "d": "264a18", "e": "f2a8da"}, "nm_verdant_heart")
    icon(HEART, {"a": "e3bdf5", "b": "8f4bb4", "c": "fbefff", "d": "331548", "e": "f4dc12"}, "nm_mycelial_heart")
    image = Image.new("RGBA", (16, 16))
    colours = {"a": "9ff5ee", "b": "4fd0c9", "c": "2f9a98", "d": "6b4a30", "e": "4a321f"}
    for y, row in enumerate(TORCH):
        for x, letter in enumerate(row):
            if letter != ".":
                image.putpixel((x, y), rgb(colours[letter]))
    save(image, "nm_soul_torch")


def faces(u, v, w, h, d):
    """The rectangles of a texture that one box of a model reads."""
    return [(u + d, v, w, d), (u + d + w, v, w, d), (u, v + d, d, h), (u + d, v + d, w, h), (u + d + w, v + d, d, h),
            (u + d + w + d, v + d, w, h)]


def blooms(seed, size, boxes, vines, flowers):
    """A see-through layer of vines and blossoms, drawn only where the model has faces."""
    pick = random.Random(seed)
    image = Image.new("RGBA", size)
    for box in boxes:
        for x0, y0, w, h in faces(*box):
            area = w * h
            for _ in range(area * vines // 100):
                x, y = x0 + pick.randrange(w), y0 + pick.randrange(h)
                for _ in range(pick.randrange(2, 6)):
                    image.putpixel((x, y), rgb(pick.choice(["3f7a2a", "58993a", "2e5c1f"])))
                    x = min(x0 + w - 1, max(x0, x + pick.choice([-1, 0, 1])))
                    y = min(y0 + h - 1, y + 1)
            for _ in range(area * flowers // 100):
                x, y = x0 + pick.randrange(w), y0 + pick.randrange(h)
                petal = rgb(pick.choice(["f4dc12", "fbe838", "e8a9e0", "f2f2f2"]))
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    if x0 <= x + dx < x0 + w and y0 <= y + dy < y0 + h:
                        image.putpixel((x + dx, y + dy), petal)
                image.putpixel((x, y), rgb("d98a0b"))
    return image


def mob_layers():
    entity = os.path.join(OUT, "..", "entity")
    zombie = [(0, 0, 8, 8, 8), (16, 16, 8, 12, 4), (40, 16, 4, 12, 4), (32, 48, 4, 12, 4), (0, 16, 4, 12, 4), (16, 48, 4, 12, 4)]
    blooms("flower zombie", (64, 64), zombie, 6, 2).save(os.path.join(entity, "nm_flower_zombie_blooms.png"))
    skeleton = [(0, 0, 8, 8, 8), (16, 16, 8, 12, 4), (40, 16, 2, 12, 2), (0, 16, 2, 12, 2)]
    blooms("flower skeleton", (64, 32), skeleton, 7, 3).save(os.path.join(entity, "nm_flower_skeleton_blooms.png"))
    creeper = [(0, 0, 8, 8, 8), (16, 16, 8, 12, 4), (0, 16, 4, 6, 4)]
    blooms("flower creeper", (64, 32), creeper, 6, 3).save(os.path.join(entity, "nm_flower_creeper_blooms.png"))


def void_squid():
    """Our own skin for the Void Squid: near black with violet mottling and two pale eyes."""
    pick = random.Random("void squid")
    image = Image.new("RGBA", (64, 32))
    for box in ((0, 0, 12, 16, 12), (48, 0, 2, 18, 2)):
        for x0, y0, w, h in faces(*box):
            for x in range(x0, x0 + w):
                for y in range(y0, min(y0 + h, 32)):
                    image.putpixel((x, y), rgb(pick.choices(["140c1f", "1d1230", "2c1a47", "4d2b78"], [8, 6, 3, 1])[0]))
    # the front of the body is the 12 by 16 face that starts at (12, 12)
    for left in (13, 20):
        for x in range(left, left + 3):
            for y in range(20, 23):
                image.putpixel((x, y), rgb("d9c8ff"))
        image.putpixel((left + 1, 21), rgb("5a1fa0"))
    image.save(os.path.join(OUT, "..", "entity", "nm_void_squid.png"))


def awakened_wither():
    """A see-through layer of violet cracks worn over the Wither's own skin."""
    pick = random.Random("awakened wither")
    image = Image.new("RGBA", (64, 64))
    boxes = [(0, 0, 8, 8, 8), (32, 0, 6, 6, 6), (0, 16, 20, 3, 3), (0, 22, 3, 10, 3), (24, 22, 11, 2, 2), (12, 22, 3, 6, 3)]
    for box in boxes:
        for x0, y0, w, h in faces(*box):
            for _ in range(max(1, w * h // 24)):
                x, y = x0 + pick.randrange(w), y0 + pick.randrange(h)
                for _ in range(pick.randrange(2, 7)):
                    image.putpixel((x, y), rgb(pick.choice(["6b1fb8", "8a3ae0", "b77bff"])))
                    x = min(x0 + w - 1, max(x0, x + pick.choice([-1, 0, 1])))
                    y = min(y0 + h - 1, max(y0, y + pick.choice([0, 1])))
    image.save(os.path.join(OUT, "..", "entity", "nm_awakened_wither_cracks.png"))


def main():
    materials()
    awakened_wither()
    void_squid()
    items()
    mob_layers()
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
