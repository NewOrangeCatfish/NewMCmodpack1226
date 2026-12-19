#!/usr/bin/env python3
"""Hopper filter and blow distance tags (BTW btw.item.Filtering) as item tag files.

Reads work/src/item/Filtering.java (made by tools/decompile_btw.sh), takes the listed members of every tag (the explicit
lists only; the property based part, "every item that is not a block item and stacks", is code in HopperFilters.java) and
writes src/main/resources/data/btcf/tags/items/{hopper_filters/*,filtered_as_*,*_blow_distance}.json using the id map of the
recipe generator. Facts only. Run from the repo root:  python3 -I tools/gen_hopper_filters.py
"""
import json
import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, os.path.join(ROOT, "tools", "recipes"))
import idmap  # noqa: E402

SRC = os.path.join(ROOT, "work", "src", "item", "Filtering.java")
OUT = os.path.join(ROOT, "src", "main", "resources", "data", "btcf", "tags", "items")
BLACK_DYE = {"item": "vanilla:dyes", "meta": 0}


# The id map points a few BTW names at btcf ids that do not exist (BTWTags.ladders is btcf:ladder, wheat seeds are
# btcf:wheat_seeds, but both are the vanilla items here). Added by hand, with the reason.
FIXUPS = {
    "hopper_filters/items": ["minecraft:ladder"],
    "filtered_as_powder": ["minecraft:wheat_seeds"],
}


def jload(p):
    with open(p, encoding="utf-8") as f:
        return json.load(f)


def split_top(s):
    out, depth, cur = [], 0, ""
    for ch in s:
        if ch in "([{":
            depth += 1
        elif ch in ")]}":
            depth -= 1
        elif ch == "," and depth == 0:
            out.append(cur.strip())
            cur = ""
            continue
        cur += ch
    if cur.strip():
        out.append(cur.strip())
    return out


def balanced(text, start):
    """text[start] is '(' ; returns the content up to the matching ')' and the end index."""
    depth = 0
    for i in range(start, len(text)):
        if text[i] == "(":
            depth += 1
        elif text[i] == ")":
            depth -= 1
            if depth == 0:
                return text[start + 1:i], i
    raise ValueError("unbalanced")


def token(t):
    t = t.strip()
    if t.startswith("new ItemStack("):
        if "Item.DYES" in t and "BLACK" in t:
            return dict(BLACK_DYE)
        return None
    m = re.fullmatch(r"BTWTags\.(\w+)", t)
    if m:
        return {"tag": m.group(1)}
    m = re.fullmatch(r"BTWItems\.(\w+)", t)
    if m:
        return {"item": "btw:" + m.group(1)}
    m = re.fullmatch(r"BTWBlocks\.(\w+)", t)
    if m:
        return {"block": "btw:" + m.group(1)}
    m = re.fullmatch(r"(Item|Block)\.(\w+)", t)
    if m:
        kind = "item" if m.group(1) == "Item" else "block"
        return {kind: "vanilla:" + m.group(2).lower()}
    return None


def main():
    src = open(SRC, encoding="utf-8").read()
    blocks = [b["name"] for b in jload(os.path.join(ROOT, "data", "blocks.json"))["blocks"]]
    items = [i["name"] for i in jload(os.path.join(ROOT, "data", "items.json"))["items"]]
    ids = idmap.IdMap(blocks, items)
    tags = {}
    # declarations: Tag.of(loc("x"), args...) followed by chained .add(args...)
    for m in re.finditer(r'Tag\.of\(loc\("([^"]+)"\)', src):
        name = m.group(1)
        i = m.start() + len("Tag.of")
        body, end = balanced(src, i)
        args = split_top(body)[1:]
        entries = list(args)
        pos = end + 1
        while True:
            mm = re.match(r"\s*\.add\(", src[pos:])
            if not mm:
                break
            paren = pos + mm.end() - 1
            body2, end2 = balanced(src, paren)
            entries += split_top(body2)
            pos = end2 + 1
        tags[name] = entries
    # the static block: three groups of tag.add(...) calls
    sb = src[src.rindex("static {"):]
    groups = sb.split("Arrays.stream(new Tag[]{")[1:]
    targets = []
    for g in groups:
        names = re.match(r"([^}]*)\}", g).group(1)
        adds = []
        for am in re.finditer(r"tag\.add\(", g):
            body, _ = balanced(g, am.end() - 1)
            adds += split_top(body)
        targets.append(([n.strip() for n in names.split(",")], adds))
    snake_to_name = {"filteredAsThin": "filtered_as_thin", "filteredAsSmall": "filtered_as_small", "filteredAsNarrow": "filtered_as_narrow"}
    for names, adds in targets:
        for n in names:
            tags.setdefault(snake_to_name[n], []).extend(adds)
    unresolved = []
    written = 0
    for name, entries in sorted(tags.items()):
        values, seen = [], set()
        for e in entries:
            ref = token(e)
            if ref is None:
                unresolved.append((name, e))
                continue
            r = ids.resolve(ref)
            if r.get("id", "").startswith("btcf:unmapped_") and ref.get("item", "").startswith("vanilla:"):
                r = {"id": "minecraft:" + ref["item"].split(":", 1)[1]}   # a vanilla item the id map has no row for
            members = ["#" + r["tag"]] if "tag" in r else r["any"] if "any" in r else [r["id"]]
            for mem in members:
                if mem not in seen:
                    seen.add(mem)
                    values.append({"id": mem, "required": False} if "btcf:" in mem or mem.startswith("#btcf:") else mem)
        for extra in FIXUPS.get(name, []):
            if extra not in seen:
                values.append(extra)
        path = os.path.join(OUT, name + ".json")
        os.makedirs(os.path.dirname(path), exist_ok=True)
        with open(path, "w", encoding="utf-8") as f:
            json.dump({"replace": False, "values": values}, f, indent=2)
            f.write("\n")
        written += 1
    # the list of all seven filters (BTW hopperFilterTags)
    with open(os.path.join(OUT, "hopper_filters.json"), "w", encoding="utf-8") as f:
        json.dump({"replace": False, "values": ["#btcf:hopper_filters/" + n for n in
                   ("soul", "powdery", "thin", "small", "narrow", "stackable", "items")]}, f, indent=2)
        f.write("\n")
    print("wrote %d tag files, %d unresolved: %s" % (written, len(unresolved), unresolved))
    print("unresolved in id map: %s" % dict(ids.unresolved))


if __name__ == "__main__":
    main()
