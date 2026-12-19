#!/usr/bin/env python3 -I
"""Writes the all-air GameTest templates used by the machine tests: machine_room (9x9x9) and machine_hall (3x3x132).

Run: python3 -I tools/make_machine_templates.py
Own work, no Mojang data. Same minimal gzip NBT writer as tools/make_empty_structure.py.
"""
import gzip
import pathlib
import struct


def s(v):
    b = v.encode()
    return struct.pack(">H", len(b)) + b


def tag(t, name, payload):
    return bytes([t]) + s(name) + payload


def i32(v):
    return struct.pack(">i", v)


def list_of(tid, items):
    return bytes([tid]) + i32(len(items)) + b"".join(items)


def compound(*named):
    return b"".join(named) + b"\x00"


def write(name, sx, sy, sz):
    size = tag(9, "size", list_of(3, [i32(sx), i32(sy), i32(sz)]))
    palette = tag(9, "palette", list_of(10, [compound(tag(8, "Name", s("minecraft:air")))]))
    blocks = tag(9, "blocks", list_of(10, [
        compound(tag(9, "pos", list_of(3, [i32(x), i32(y), i32(z)])), tag(3, "state", i32(0)))
        for y in range(sy) for z in range(sz) for x in range(sx)]))
    entities = tag(9, "entities", list_of(0, []))
    data = tag(3, "DataVersion", i32(3465))  # 1.20.1
    root = bytes([10]) + s("") + compound(size, palette, blocks, entities, data)
    out = pathlib.Path(__file__).resolve().parent.parent / ("src/main/resources/data/btcf/structures/%s.nbt" % name)
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_bytes(gzip.compress(root, mtime=0))
    print("wrote", out, out.stat().st_size, "bytes")


write("machine_room", 9, 9, 9)
write("machine_hall", 3, 3, 132)
