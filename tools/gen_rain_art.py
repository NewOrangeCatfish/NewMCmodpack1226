#!/usr/bin/env python3
"""Draws the coloured rain of Nightmare Mode (green Slime Rain, red Blood Moon rain). Our own streaks, not a recoloured game file."""
import os
import random

from PIL import Image

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), os.pardir, "src", "main", "resources", "assets", "btcf", "textures", "environment")
WIDTH, HEIGHT = 64, 256
# name: (colour, streaks, seed)
RAINS = {"nm_slime_rain.png": ((60, 190, 60), 90, 7), "nm_blood_rain.png": ((170, 8, 8), 80, 11)}


def draw(colour, streaks, seed):
    rng = random.Random(seed)
    img = Image.new("RGBA", (WIDTH, HEIGHT), colour + (0,))
    for _ in range(streaks):
        x, y, length = rng.randrange(WIDTH), rng.randrange(HEIGHT), rng.randint(3, 11)
        shade = rng.uniform(0.8, 1.15)
        rgb = tuple(min(255, int(c * shade)) for c in colour)
        for i in range(length):
            # the tail is faint and the head is solid; streaks wrap so the picture tiles
            img.putpixel((x, (y + i) % HEIGHT), rgb + (int(90 + 150 * (i + 1) / length),))
    return img


def main():
    for name, (colour, streaks, seed) in RAINS.items():
        draw(colour, streaks, seed).save(os.path.join(OUT, name))
        print("wrote", name)


if __name__ == "__main__":
    main()
