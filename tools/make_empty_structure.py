#!/usr/bin/env python3
"""Writes GameTest templates under src/main/resources/data/btcf/structures/: empty.nbt (3x3x3), arena.nbt (7x7x7) and endgame_arena.nbt (13x13x13), all air.

Run: python3 tools/make_empty_structure.py
Own work, no Mojang data. Minimal gzip NBT writer, standard library only.
"""
import gzip, struct, pathlib

def s(v): b = v.encode(); return struct.pack(">H", len(b)) + b
def tag(t, name, payload): return bytes([t]) + s(name) + payload
def i32(v): return struct.pack(">i", v)

def list_of(tid, items): return bytes([tid]) + i32(len(items)) + b"".join(items)
def compound(*named): return b"".join(named) + b"\x00"

def write(name, SIZE):
    size = tag(9, "size", list_of(3, [i32(SIZE)] * 3))
    # palette: one entry, minecraft:air
    palette = tag(9, "palette", list_of(10, [compound(tag(8, "Name", s("minecraft:air")))]))
    blocks = tag(9, "blocks", list_of(10, [
        compound(tag(9, "pos", list_of(3, [i32(x), i32(y), i32(z)])), tag(3, "state", i32(0)))
        for y in range(SIZE) for z in range(SIZE) for x in range(SIZE)]))
    entities = tag(9, "entities", list_of(0, []))
    data = tag(3, "DataVersion", i32(3465))  # 1.20.1
    root = bytes([10]) + s("") + compound(size, palette, blocks, entities, data)

    out = pathlib.Path(__file__).resolve().parent.parent / f"src/main/resources/data/btcf/structures/{name}.nbt"
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_bytes(gzip.compress(root, mtime=0))
    print("wrote", out, out.stat().st_size, "bytes")


write("empty", 3)
write("arena", 7)
write("endgame_arena", 13)  # beacon pyramids (9 wide, 4 deep) need more room
