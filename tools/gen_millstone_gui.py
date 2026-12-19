#!/usr/bin/env python3
"""Millstone screen background: BTW CE has no millstone screen, so the block dispenser background (BTW CE 3.1.1, CC BY 4.0) is
edited here: the 4 by 4 slot grid is painted out and one slot is put in the middle. Output is committed (derived art, credited in
CREDITS.md). Run: python3 tools/gen_millstone_gui.py (needs Pillow and work/jar from tools/decompile_btw.sh)."""
from PIL import Image
src = Image.open("work/jar/assets/btw/textures/gui/block_dispenser.png").convert("RGBA")
panel = (198, 198, 198, 255)
slot = src.crop((52, 16, 52 + 18, 16 + 18))  # one slot with its frame
out = src.copy()
for y in range(15, 15 + 76):
    for x in range(51, 51 + 76):
        out.putpixel((x, y), panel)
out.paste(slot, (79, 44))  # slot content origin (80, 45)
out.save("src/main/resources/assets/btcf/textures/gui/millstone.png")
