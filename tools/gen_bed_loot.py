#!/usr/bin/env python3 -I
"""Loot tables of the 16 vanilla beds: BTW BedBlock.dropBlockAsItemWithChance never drops the bed, it drops its parts
(3 saw dust, 1 stick, 2 padding) for the foot half (read). In 1.20.1 the loot of a bed is paid once, from the head state, whichever
half is broken, so the condition stays part=head. Run: python3 -I tools/gen_bed_loot.py"""
import json, pathlib

OUT = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/data/minecraft/loot_tables/blocks"
COLOURS = ["white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray", "cyan", "purple", "blue", "brown",
           "green", "red", "black"]
PARTS = [("btcf:saw_dust", 3), ("minecraft:stick", 1), ("btcf:padding", 2)]


def main():
    for c in COLOURS:
        block = "minecraft:%s_bed" % c
        pools = []
        for item, n in PARTS:
            pools.append({"rolls": 1, "bonus_rolls": 0,
                          "entries": [{"type": "minecraft:item", "name": item, "functions": [{"function": "minecraft:set_count", "count": n}]}],
                          "conditions": [{"condition": "minecraft:block_state_property", "block": block, "properties": {"part": "head"}},
                                         {"condition": "minecraft:survives_explosion"}]})
        (OUT / ("%s_bed.json" % c)).write_text(json.dumps({"type": "minecraft:block", "pools": pools}, indent=2) + "\n")
    print("bed loot written:", len(COLOURS))


main()
