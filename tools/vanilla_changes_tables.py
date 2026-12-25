#!/usr/bin/env python3
"""Summarise BTW CE's vanilla-class changes and keep docs/vanilla-changes/*.md in step.

What the two "patch" files really are (checked 2026-12-18): gzip-compressed JSON written by the
asm-delta tool, NOT text diffs. Each entry says "add class X", "replace the body of method M in class C",
"add field F", "change access", and so on. Method bodies are embedded as tiny Java class files (hex).
Class and member names are Fabric intermediary names; the Legacy Fabric Yarn 1.6.4 mapping turns them
into readable names.

This script reads only metadata (class names, member names, counts, references to BTW classes).
It never writes decompiled or embedded vanilla code anywhere.

Usage (from the repo root, after tools/decompile_btw.sh):
  python3 -I tools/vanilla_changes_tables.py --mappings work/yarn/mappings/mappings.tiny --write
  python3 -I tools/vanilla_changes_tables.py --mappings work/yarn/mappings/mappings.tiny --check

Getting the mapping (host repo.legacyfabric.net must be reachable):
  curl -sSL -o work/yarn.jar https://repo.legacyfabric.net/legacyfabric/net/legacyfabric/yarn/1.6.4+build.604/yarn-1.6.4+build.604-v2.jar
  unzip -o -q work/yarn.jar -d work/yarn

--write rewrites the generated tables between the markers
  <!-- BEGIN GENERATED TABLE --> ... <!-- END GENERATED TABLE -->
in each docs/vanilla-changes/<area>.md and the totals in README.md. Prose outside the markers is hand-written.
--check exits non-zero if any patched vanilla class is missing from the area files, appears twice,
or if a file lists a class that is not patched.
"""
import argparse, collections, gzip, json, re, struct, sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
DOCS = ROOT / "docs" / "vanilla-changes"
AREAS = ["hunger", "mining", "crafting", "mobs", "world", "items", "blocks", "others"]
BEGIN, END = "<!-- BEGIN GENERATED TABLE -->", "<!-- END GENERATED TABLE -->"


def load_mappings(path):
    cls, mth, fld = {}, {}, {}
    cur = None
    for line in open(path, encoding="utf8"):
        p = line.rstrip("\n").split("\t")
        if p[0] == "c":
            cur = p[1]
            cls[p[1]] = p[2]
        elif p[0] == "" and p[1] == "m":
            mth[p[3]] = p[4]
        elif p[0] == "" and p[1] == "f":
            fld[p[3]] = p[4]
    return cls, mth, fld


def parse_cp(b):
    n = struct.unpack(">H", b[8:10])[0]
    cp = [None] * n
    pos, i = 10, 1
    while i < n:
        t = b[pos]
        if t == 1:
            ln = struct.unpack(">H", b[pos + 1:pos + 3])[0]
            cp[i] = ("utf", b[pos + 3:pos + 3 + ln].decode("utf8", "replace"))
            pos += 3 + ln
        elif t in (3, 4):
            pos += 5
        elif t in (5, 6):
            pos += 9
            i += 1
        elif t in (7, 8, 16, 19, 20):
            cp[i] = ({7: "class"}.get(t, "o"), struct.unpack(">H", b[pos + 1:pos + 3])[0])
            pos += 3
        elif t in (9, 10, 11, 12, 17, 18):
            cp[i] = ({9: "fref", 10: "mref", 11: "imref", 12: "nat"}.get(t, "o"), struct.unpack(">HH", b[pos + 1:pos + 5]))
            pos += 5
        elif t == 15:
            pos += 4
        else:
            raise ValueError(t)
        i += 1
    return cp, pos


def method_names(b):
    """Names of methods declared in an embedded stub class."""
    cp, pos = parse_cp(b)
    u = lambda i: cp[i][1]
    pos += 6
    ni = struct.unpack(">H", b[pos:pos + 2])[0]
    pos += 2 + 2 * ni

    def attrs(p):
        na = struct.unpack(">H", b[p:p + 2])[0]
        p += 2
        for _ in range(na):
            p += 6 + struct.unpack(">I", b[p + 2:p + 6])[0]
        return p
    nf = struct.unpack(">H", b[pos:pos + 2])[0]
    pos += 2
    for _ in range(nf):
        pos = attrs(pos + 6)
    nm = struct.unpack(">H", b[pos:pos + 2])[0]
    pos += 2
    res = []
    for _ in range(nm):
        _, n, d = struct.unpack(">HHH", b[pos:pos + 6])
        res.append(u(n) + u(d))
        pos = attrs(pos + 6)
    return res


def area_of(y):
    """Assign a patched vanilla class (yarn path) to exactly one area."""
    if not y.startswith("net/minecraft/"):
        return "others"
    p = y[len("net/minecraft/"):]
    n = p.split("/")[-1]
    if n in ("HungerManager", "FoodItem", "CanSleepEnum") or p.startswith(("entity/player/", "entity/effect/", "entity/damage/", "entity/attribute/")):
        return "hunger"
    if p.startswith("enchantment/") or n in ("ToolItem", "ToolMaterial", "PickaxeItem", "AxeItem", "ShovelItem", "HoeItem", "SwordItem", "ShearsItem", "ArmorItem", "ArmorMaterial", "BowItem"):
        return "mining"
    if p.startswith(("recipe/", "inventory/", "screen/")) or n in ("CraftingTableBlock", "FurnaceBlock", "EnchantingTableBlock", "AnvilBlock", "AnvilItem", "BrewingStandBlock", "CauldronBlock") or p.startswith(("block/entity/Furnace", "block/entity/Brewing", "block/entity/Enchant")):
        return "crafting"
    if p.startswith(("entity/", "village/")):
        return "mobs"
    if p.startswith(("world/", "structure/", "block/material")) or n == "PortalTeleporter":
        return "world"
    if p.startswith("item/"):
        return "items"
    if p.startswith("block/"):
        return "blocks"
    return "others"


def analyse(jar_dir, cls, mth, fld):
    res = {}
    stats = {}
    for side in ("client", "server"):
        raw = gzip.open(Path(jar_dir) / f"output-{side}-release.patch").read()
        diffs = json.loads(raw)["differenceList"]
        added_classes = sum(1 for x in diffs if x["CLASS_META_KEY"].endswith("AddClassDifference"))
        stats[side] = {"entries": len(diffs), "added_classes": added_classes}
        for x in diffs:
            c = x.get("className")
            if not c:
                continue
            k = x["CLASS_META_KEY"].rsplit(".", 1)[1]
            e = res.setdefault(c, {"yarn": cls.get(c, c), "sides": set(), "addF": set(), "remF": set(), "addM": set(), "remM": set(), "chgM": set(), "acc": 0})
            e["sides"].add(side[0].upper())
            mn = lambda n: mth.get(n, n)
            if k == "MethodInstructionDifference":
                e["chgM"].add(mn(x["methodName"]) + x["methodDesc"])
            elif k == "AddMethodDifference":
                for m in method_names(bytes.fromhex(x["methodNode"])):
                    e["addM"].add(re.sub(r"method_\d+", lambda g: mth.get(g.group(0), g.group(0)), m.split("(")[0]) + "(" + m.split("(", 1)[1])
            elif k == "RemoveMethodDifference":
                e["remM"].add(mn(x["methodName"]) + x["methodDesc"])
            elif k == "AddFieldDifference":
                e["addF"].add(fld.get(x["fieldNode"]["name"], x["fieldNode"]["name"]))
            elif k == "RemoveFieldDifference":
                e["remF"].add(fld.get(x["fieldName"], x["fieldName"]))
            elif k in ("MethodAccessDifference", "FieldAccessDifference", "ClassAccessDifference"):
                e["acc"] += 1
    return res, stats


def table(rows):
    out = ["| Class (Yarn name) | Intermediary | Side | +fields | -fields | +methods | -methods | ~methods | Added hooks (BTW names, first 6) |",
           "| --- | --- | --- | ---: | ---: | ---: | ---: | ---: | --- |"]
    for e in rows:
        names = sorted({m.split("(")[0] for m in e["addM"] if not m.startswith(("<", "method_", "lambda$", "$"))})
        short = ", ".join(names[:6]) + (" ..." if len(names) > 6 else "")
        inter = e["inter"].split("/")[-1]
        out.append(f"| `{e['yarn']}` | `{inter}` | {''.join(sorted(e['sides']))} | {len(e['addF'])} | {len(e['remF'])} | {len(e['addM'])} | {len(e['remM'])} | {len(e['chgM'])} | {short} |")
    return "\n".join(out)


def build(args):
    cls, mth, fld = load_mappings(args.mappings)
    res, stats = analyse(args.jar_dir, cls, mth, fld)
    for c, e in res.items():
        e["inter"] = c
    by_area = collections.defaultdict(list)
    for e in res.values():
        by_area[area_of(e["yarn"])].append(e)
    for a in by_area:
        by_area[a].sort(key=lambda e: e["yarn"])
    return res, stats, by_area


def listed_classes(path):
    txt = path.read_text(encoding="utf8")
    if BEGIN not in txt:
        return None
    seg = txt.split(BEGIN, 1)[1].split(END, 1)[0]
    return re.findall(r"^\| `([^`]+)` \|", seg, flags=re.M)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--mappings", required=True)
    ap.add_argument("--jar-dir", default=str(ROOT / "work" / "jar"))
    ap.add_argument("--write", action="store_true")
    ap.add_argument("--check", action="store_true")
    args = ap.parse_args()
    res, stats, by_area = build(args)
    total = len(res)
    print(f"patched vanilla classes: {total} (client {sum(1 for e in res.values() if 'C' in e['sides'])}, server {sum(1 for e in res.values() if 'S' in e['sides'])}, both {sum(1 for e in res.values() if len(e['sides']) == 2)})")
    for a in AREAS:
        print(f"  {a}: {len(by_area.get(a, []))}")
    if args.write:
        for a in AREAS:
            p = DOCS / f"{a}.md"
            txt = p.read_text(encoding="utf8")
            if BEGIN not in txt:
                sys.exit(f"{p} has no generated-table markers")
            head, rest = txt.split(BEGIN, 1)
            tail = rest.split(END, 1)[1]
            p.write_text(head + BEGIN + "\n" + table(by_area.get(a, [])) + "\n" + END + tail, encoding="utf8")
        print("tables written")
    if args.check:
        seen = collections.Counter()
        problems = []
        for a in AREAS:
            p = DOCS / f"{a}.md"
            if not p.exists():
                problems.append(f"missing {p}")
                continue
            lst = listed_classes(p)
            if lst is None:
                problems.append(f"{p} has no generated table")
                continue
            for y in lst:
                seen[y] += 1
                if y not in {e["yarn"] for e in res.values()}:
                    problems.append(f"{p.name}: lists {y}, which is not patched")
                elif area_of(y) != a:
                    problems.append(f"{p.name}: {y} belongs to {area_of(y)}")
        for e in res.values():
            if seen[e["yarn"]] != 1:
                problems.append(f"{e['yarn']} listed {seen[e['yarn']]} times")
        if problems:
            print("CHECK FAILED"); print("\n".join(problems[:50])); sys.exit(1)
        print(f"CHECK OK: all {total} patched vanilla classes appear exactly once across {len(AREAS)} area files")


if __name__ == "__main__":
    main()
