#!/usr/bin/env python3
"""Turns the Underworld's structure files from Nightmare Mode (MIT, elmi2305, branch uw-dev) into 1.20.1 templates.

The source files hold 1.6 block numbers, which its palettes (RibcageClosed/Open, MushroomStructurePalette) give a meaning.
The same meanings are written here in 1.20.1 blocks. What the source picks at random for each block (a facing, a candle's
colour) is picked here once per position and kept in the template.

Usage: python3 -I tools/gen_underworld_structures.py <uw-dev checkout>/src/main/resources/structures
"""
import gzip
import os
import random
import struct
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src/main/resources/data/btcf/structures/underworld")
DATA_VERSION = 3465  # 1.20.1

END, BYTE, SHORT, INT, LONG, FLOAT, DOUBLE, BYTES, STRING, LIST, COMPOUND, INTS, LONGS = range(13)
_PACK = {BYTE: ">b", SHORT: ">h", INT: ">i", LONG: ">q", FLOAT: ">f", DOUBLE: ">d"}


def read_nbt(path):
    with open(path, "rb") as handle:
        data = handle.read()
    if data[:2] == b"\x1f\x8b":
        data = gzip.decompress(data)
    at = 0

    def take(fmt):
        nonlocal at
        value = struct.unpack_from(fmt, data, at)[0]
        at += struct.calcsize(fmt)
        return value

    def text():
        nonlocal at
        length = take(">H")
        value = data[at:at + length].decode("utf-8")
        at += length
        return value

    def payload(kind):
        nonlocal at
        if kind in _PACK:
            return take(_PACK[kind])
        if kind == STRING:
            return text()
        if kind == LIST:
            inner, length = take(">b"), take(">i")
            return [payload(inner) for _ in range(length)]
        if kind == COMPOUND:
            out = {}
            while True:
                inner = take(">b")
                if inner == END:
                    return out
                name = text()
                out[name] = payload(inner)
        if kind == BYTES:
            length = take(">i")
            at += length
            return data[at - length:at]
        size = {INTS: ">i", LONGS: ">q"}[kind]
        return [take(size) for _ in range(take(">i"))]

    kind = take(">b")
    text()
    return payload(kind)


def write_nbt(path, root):
    """Writes ints, strings, lists and compounds, which is all a template needs."""
    out = bytearray()

    def kind_of(value):
        if isinstance(value, bool):
            return BYTE
        if isinstance(value, int):
            return INT
        if isinstance(value, str):
            return STRING
        if isinstance(value, list):
            return LIST
        return COMPOUND

    def text(value):
        raw = value.encode("utf-8")
        out.extend(struct.pack(">H", len(raw)) + raw)

    def payload(value):
        kind = kind_of(value)
        if kind in (BYTE, INT):
            out.extend(struct.pack(_PACK[kind], value))
        elif kind == STRING:
            text(value)
        elif kind == LIST:
            inner = kind_of(value[0]) if value else END
            out.extend(struct.pack(">bi", inner, len(value)))
            for item in value:
                payload(item)
        else:
            for name, item in value.items():
                out.append(kind_of(item))
                text(name)
                payload(item)
            out.append(END)

    out.append(COMPOUND)
    text("")
    payload(root)
    with open(path, "wb") as handle:
        with gzip.GzipFile(filename="", mode="wb", fileobj=handle, mtime=0) as packed:
            packed.write(bytes(out))


HORIZONTAL = ["north", "east", "south", "west"]
ALL_SIDES = ["down", "up"] + HORIZONTAL
COLOURS = ["white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray", "cyan", "purple",
           "blue", "brown", "green", "red", "black"]
VASES = ["vase"] + [c + "_vase" for c in COLOURS if c != "white"]


def state(name, **properties):
    return (name if ":" in name else "btcf:" + name, tuple(sorted(properties.items())))


def mc(name, **properties):
    return state("minecraft:" + name, **properties)


# source block number -> what it is, for the blocks that are the same wherever they stand
PLAIN = {
    1: state("nm_mush_stem"), 19: state("nm_mush_stem"), 21: state("nm_mush_stem"), 42: state("nm_mush_stem"),
    89: state("nm_mush_stem"), 5: state("nm_mush_cap_yellow"), 46: state("nm_mush_cap_white"),
    20: state("nm_mush_wall_yellow"), 24: state("nm_mush_wall_purple"), 12: state("nm_mush_floor_yellow"),
    45: state("nm_mush_floor_purple"), 43: state("nm_mush_upper_floor_yellow"), 30: state("nm_mush_upper_floor_purple"),
    4: state("nm_mush_innards"), 41: state("nm_mush_innards_explosive"), 35: state("nm_mush_bookshelf"),
    60: state("nm_flower_grass"),
    61: mc("hay_block"), 64: state("campfire", level="0"), 69: mc("bookshelf"), 73: mc("cobweb"),
    77: state("hopper", has_filter="false", powered="false"), 75: state("pulley", powered="false"),
    66: state("barrel"), 62: mc("water", level="0"), 84: mc("gray_wool"), 65: mc("note_block"), 83: mc("quartz_block"),
    82: state("quartz_bench"), 88: state("quartz_moulding", facing="north", edge="top"), 80: mc("jukebox"),
    78: mc("tnt"), 94: state("dragon_vessel"), 15: mc("iron_block"), 14: mc("gold_block"), 16: mc("diamond_block"),
    86: state("planter_soul_sand"), 56: state("planter"), 87: mc("nether_wart", age="0"),
    76: state("turntable", powered="false", setting="0"), 3: mc("smooth_stone_slab", type="bottom"),
    54: mc("brick_slab", type="bottom"), 90: mc("brewing_stand"), 93: mc("enchanting_table"), 55: mc("bricks"),
    47: state("oven", facing="west", lit="false"), 48: mc("anvil", facing="north"),
    53: state("work_stump", finished="true", wood="0"), 50: mc("rail", shape="north_south"),
}
# the source's disenchantment table is not in this mod, so its two places stay empty
SKIPPED = {25}


def mushroom_state(source, meta, pick):
    if source == 5 and meta == 2:
        return mc("iron_ore")
    if source in PLAIN:
        return PLAIN[source]
    if source == 74:
        return state("saw", facing=pick.choice(ALL_SIDES), powered="false")
    if source == 81:
        return mc("sticky_piston", facing=pick.choice(ALL_SIDES), extended="false")
    if source == 68:
        return mc("piston", facing=pick.choice(ALL_SIDES), extended="false")
    if source == 67:
        return state("gear_box", facing=pick.choice(ALL_SIDES), on="false")
    if source == 71:
        return state("block_dispenser", facing=pick.choice(ALL_SIDES), triggered="false")
    if source == 49:
        return mc("chest", facing=pick.choice(HORIZONTAL), type="single")
    if source == 92:
        return state("nm_blood_chest", facing=pick.choice(HORIZONTAL))
    if source == 72:
        return state("soulforge", facing=pick.choice(HORIZONTAL))
    if source in (85, 57):
        return state(pick.choice(COLOURS) + "_candle", count=str(pick.randint(1, 4)), lit="false")
    if source == 58:
        return state(pick.choice(VASES))
    if source == 70:
        return mc(pick.choice(["flower_pot", "potted_poppy", "potted_dandelion", "potted_oak_sapling"]))
    if source == 91:
        level = pick.randint(0, 3)
        return mc("water_cauldron", level=str(level)) if level else mc("cauldron")
    if source in (52, 79):
        return mc("spawner")
    if source in (59, 63):
        return None  # needs its neighbours, filled in afterwards
    raise ValueError("unmapped source block %d:%d" % (source, meta))


def convert(path, pick_state):
    source = read_nbt(path)
    palette = [(entry["id"], entry.get("meta", 0)) for entry in source["palette"]]
    cells = {}
    for block in source["blocks"]:
        number, meta = (block["id"], block.get("meta", 0)) if "id" in block else palette[block["state"]]
        if number and number not in SKIPPED:
            x, y, z = block["pos"]
            cells[(x, y, z)] = (number, meta)

    states = {}
    for pos, (number, meta) in cells.items():
        states[pos] = pick_state(number, meta, random.Random("%d,%d,%d" % pos))

    for (x, y, z), (number, _) in cells.items():
        if number == 59:  # a rose bush, two blocks tall where there is room
            if (x, y + 1, z) not in cells:
                states[(x, y, z)] = mc("rose_bush", half="lower")
                states[(x, y + 1, z)] = mc("rose_bush", half="upper")
            else:
                states[(x, y, z)] = mc("poppy")
        elif number == 63:
            joined = {side: str((x + dx, y, z + dz) in cells).lower()
                      for side, dx, dz in (("north", 0, -1), ("east", 1, 0), ("south", 0, 1), ("west", -1, 0))}
            states[(x, y, z)] = mc("oak_fence", **joined)
    return source["size"], states


def template(size, states):
    names = sorted(set(states.values()))
    index = {value: i for i, value in enumerate(names)}
    palette = []
    for name, properties in names:
        entry = {"Name": name}
        if properties:
            entry["Properties"] = dict(properties)
        palette.append(entry)
    blocks = []
    for pos in sorted(states, key=lambda p: (p[1], p[2], p[0])):
        entry = {"state": index[states[pos]], "pos": list(pos)}
        name = states[pos][0]
        if name == "btcf:nm_blood_chest":
            table = "underworld_mushroom_top" if pos[1] > 30 else "underworld_mushroom"
            entry["nbt"] = {"id": "btcf:nm_chest", "LootTable": "btcf:chests/" + table}
        elif name == "minecraft:spawner":
            # a 1.6 spawner that was never told what to hold makes pigs
            entry["nbt"] = {"id": "minecraft:mob_spawner", "SpawnData": {"entity": {"id": "minecraft:pig"}}}
        blocks.append(entry)
    return {"DataVersion": DATA_VERSION, "size": list(size), "palette": palette, "blocks": blocks, "entities": []}


def main():
    source = sys.argv[1]
    os.makedirs(OUT, exist_ok=True)
    bone = lambda number, meta, pick: state("bone_block")
    for file, name, pick_state in (("ribcageClosed.nbt", "ribcage_closed", bone), ("ribcageOpen.nbt", "ribcage_open", bone),
                                   ("mushroom.nbt", "giant_mushroom", mushroom_state)):
        size, states = convert(os.path.join(source, file), pick_state)
        write_nbt(os.path.join(OUT, name + ".nbt"), template(size, states))
        print(name, size, len(states), "blocks")


if __name__ == "__main__":
    main()
