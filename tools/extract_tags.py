#!/usr/bin/env python3
"""E1b: members of every BTW tag (BTWTags) as plain data, written to data/tags.json.

Reads work/src/item/BTWTags.java (made by tools/decompile_btw.sh), runs the tag builder calls of the static block
(Tag.of, add, addUntilDamage, addFromAndUntilDamage, addIgnoringMeta) and records the members. Facts only, no code.
Entries use the same naming as data/recipes: {"item"|"block": "btw:<field>" | "vanilla:<yarn name lower case>", "meta": n}
and {"tag": "<field>"}. meta 32767 = any. A bare Item or Block argument is meta 0 (new ItemStack(x) has damage 0).
Run from the repo root:  python3 -I tools/extract_tags.py
"""
import json
import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "work", "src", "item", "BTWTags.java")
ANY = 32767
COLORS = ["black", "red", "green", "brown", "blue", "purple", "cyan", "light_gray", "gray", "pink", "lime", "yellow",
          "light_blue", "magenta", "orange", "white"]


def split_top(s, sep=","):
    out, depth, cur, instr = [], 0, "", False
    for ch in s:
        if ch == '"':
            instr = not instr
        if not instr:
            if ch in "([{":
                depth += 1
            elif ch in ")]}":
                depth -= 1
            elif ch == sep and depth == 0:
                out.append(cur.strip())
                cur = ""
                continue
        cur += ch
    if cur.strip():
        out.append(cur.strip())
    return out


def strip_comments(t):
    t = re.sub(r"/\*.*?\*/", "", t, flags=re.S)
    return re.sub(r"//[^\n]*", "", t)


class Ctx:
    def __init__(self, fields):
        self.fields = fields
        self.warnings = []

    def stack(self, expr):
        """expression -> (kind, name, meta) or ('tag', field) or None"""
        expr = expr.strip()
        m = re.fullmatch(r"new ItemStack\((.*)\)", expr, flags=re.S)
        if m:
            a = split_top(m.group(1))
            base = self.ref(a[0])
            if base is None or base[0] == "tag":
                return None
            meta = 0
            if len(a) >= 3:
                mm = re.fullmatch(r"Color\.([A-Z_]+)\.colorID", a[2])
                meta = int(a[2]) if a[2].isdigit() else COLORS.index(mm.group(1).lower()) if mm else None
                if meta is None:
                    self.warnings.append("meta expression " + a[2])
                    return None
            return (base[0], base[1], meta)
        r = self.ref(expr)
        if r is None:
            return None
        if r[0] == "tag":
            return r
        return (r[0], r[1], 0)

    def ref(self, e):
        e = e.strip()
        m = re.fullmatch(r"Item\.([A-Z0-9_]+)", e)
        if m:
            return ("item", "vanilla:" + m.group(1).lower())
        m = re.fullmatch(r"Block\.([A-Z0-9_]+)", e)
        if m:
            return ("block", "vanilla:" + m.group(1).lower())
        m = re.fullmatch(r"BTWItems\.(\w+)", e)
        if m:
            return ("item", "btw:" + m.group(1))
        m = re.fullmatch(r"BTWBlocks\.(\w+)", e)
        if m:
            return ("block", "btw:" + m.group(1))
        m = re.fullmatch(r"(\w+)", e)
        if m and m.group(1) in self.fields:
            return ("tag", m.group(1))
        self.warnings.append("unparsed argument " + e)
        return None


def entry(kind_name_meta):
    k = kind_name_meta
    if k[0] == "tag":
        return {"tag": k[1]}
    return {k[0]: k[1], "meta": k[2]}


def main():
    text = strip_comments(open(SRC, encoding="utf-8").read())
    fields = set(re.findall(r"public static (?:final )?Tag (\w+)\s*[;=]", text))
    fields.discard("EMPTY")
    head, _, block = text.partition("static {")
    head = head.split("public class BTWTags {", 1)[1]
    block = block[:block.rindex("}", 0, block.rindex("}"))]
    # fields with an initializer in their declaration come first in class order
    inits = [re.sub(r"^public static (final )?Tag ", "", x.strip()) for x in split_top(head, ";") if "= Tag.of(" in x]
    block = ";\n".join(inits) + ";\n" + block
    ctx = Ctx(fields)
    tags = {}      # field -> dict
    order = []

    def new_tag(field, loc):
        tags[field] = {"field": field, "id": loc, "entries": []}
        order.append(field)

    # the colored dye loop and the brown dung line are fixed text in the source
    for i, c in enumerate(COLORS):
        f = f"coloredDyes[{i}]"
        new_tag(f, "dyes/" + c)
        tags[f]["entries"].append({"item": "vanilla:dyes", "meta": i})
    tags["coloredDyes[3]"]["entries"].append({"item": "btw:dung", "meta": 0})

    stmts = [s.strip() for s in split_top(block, ";")]
    seen = 0
    for st in stmts:
        if st.startswith("for (") or st.startswith("coloredDyes"):
            continue
        if st.startswith("ArrayList<") or st.startswith("Item.POTION.method"):
            continue
        m = re.match(r"(\w+)\s*=\s*Tag\.of\((.*)\)\s*((?:\.\w+\(.*\))?)\s*$", st, flags=re.S)
        if st.startswith("potions.add"):
            tags["potions"]["entries"] += [{"item": "vanilla:potion", "meta": 0}, {"item": "vanilla:splash_potion", "meta": 0}]
            tags["potions"]["note"] = "runtime list of vanilla potions in BTW (getSubItems); written as the two potion items"
            continue
        m = re.match(r"(\w+)\s*=\s*Tag\.of\(", st)
        if not m:
            ctx.warnings.append("skipped statement: " + st[:80].replace("\n", " "))
            continue
        field = m.group(1)
        # find the matching close paren of Tag.of(
        start = m.end()
        depth, i = 1, start
        while depth:
            depth += {"(": 1, ")": -1}.get(st[i], 0)
            i += 1
        args = split_top(st[start:i - 1])
        chain = st[i:]
        lm = re.fullmatch(r'loc\("([^"]+)"\)', args[0])
        if not lm:
            ctx.warnings.append("no loc in " + field)
            continue
        new_tag(field, lm.group(1))
        seen += 1
        ent = tags[field]["entries"]
        for a in args[1:]:
            s = ctx.stack(a)
            if s:
                ent.append(entry(s))
        for cm in re.finditer(r"\.(add\w*)\(", chain):
            name = cm.group(1)
            j = cm.end()
            depth = 1
            k = j
            while depth:
                depth += {"(": 1, ")": -1}.get(chain[k], 0)
                k += 1
            cargs = split_top(chain[j:k - 1])
            if name == "add" and cargs and cargs[0].startswith("Arrays.stream"):
                # powders: every dye colour except black and blue
                for c in range(16):
                    if c not in (0, 4):
                        ent.append({"item": "vanilla:dyes", "meta": c})
                continue
            if name == "addUntilDamage":
                s = ctx.ref(cargs[1])
                for meta in range(0, int(cargs[0]) + 1):
                    ent.append({s[0]: s[1], "meta": meta})
            elif name == "addFromAndUntilDamage":
                s = ctx.ref(cargs[2])
                for meta in range(int(cargs[0]), int(cargs[1]) + 1):
                    ent.append({s[0]: s[1], "meta": meta})
            elif name == "addIgnoringMeta":
                for a in cargs:
                    s = ctx.ref(a)
                    if s:
                        ent.append({s[0]: s[1], "meta": ANY})
            elif name == "add":
                for a in cargs:
                    s = ctx.stack(a)
                    if s:
                        ent.append(entry(s))
            else:
                ctx.warnings.append("unknown call " + name)
    missing = sorted(f for f in fields if f not in tags)
    out = {
        "generated_by": "tools/extract_tags.py",
        "source": "btw.item.BTWTags static block (BTW CE 3.1.1, CC BY 4.0)",
        "evidence": "(read) static reading of the decompiled class, builder calls interpreted",
        "semantics": ["entry meta 32767 = any damage; a bare Item/Block argument is meta 0", "{\"tag\": f} includes tag field f"],
        "counts": {"tag_fields": len(fields), "tags": len(order), "entries": sum(len(t["entries"]) for t in tags.values())},
        "fields_without_tag": missing,
        "warnings": ctx.warnings,
        "tags": [tags[f] for f in order],
    }
    with open(os.path.join(ROOT, "data", "tags.json"), "w", encoding="utf-8", newline="\n") as f:
        json.dump(out, f, indent=1, ensure_ascii=False)
        f.write("\n")
    print(out["counts"], "missing:", missing, "warnings:", len(ctx.warnings))
    for w in ctx.warnings[:20]:
        print(" ", w)
    if missing or ctx.warnings:
        sys.exit(1)


if __name__ == "__main__":
    main()
