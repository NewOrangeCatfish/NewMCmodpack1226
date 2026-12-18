"""Build the BTW CE feature inventory from an extracted release jar.

usage: python3 -I extract_features.py <extracted-jar-dir> <output-dir>
Reads only. Writes TSV/text tables of NAMES (no textures, no code, no jar content).
"""
import collections
import json
import os
import re
import subprocess
import sys

JAR, OUT = sys.argv[1], sys.argv[2]
JAVAP = "/usr/lib/jvm/java-17-openjdk-amd64/bin/javap"
os.makedirs(OUT, exist_ok=True)

HEADERS = {
    "BTW Blocks", "BTW Complex Blocks", "Vanilla Blocks Renamed", "BTW Items",
    "BTW Complex Items", "Vanilla Items Renamed", "Colored items", "Potions",
    "Container", "Entities", "KeyBindings", "Chat Messages", "Death Messages",
    "Status effects", "Commands", "Menu strings", "Attributes", "Achievements",
    "Iron Age Tab", "Automation Tab", "End Game Tab", "Extras Tab",
}

# heuristic grouping, first match wins (planning aid only)
RULES = [
    ("nether-end-magic", ["nether", "soul", "groth", "blood", "hellfire", "ender", "arcane", "scroll", "infernal", "enchant", "wither", "ghast", "dragon", "skull", "spectacle", "brimstone", "portal", "end "]),
    ("mechanical-power", ["axle", "gearbox", "windmill", "wind mill", "waterwheel", "water wheel", "crank", "pulley", "belt", "screw", "power", "cog", "gear"]),
    ("machines-processing", ["mill stone", "millstone", "saw", "turntable", "kiln", "cauldron", "crucible", "forge", "hopper", "filter", "loom", "bellows", "dispenser", "detector", "anvil", "platform", "lens", "piston", "pump", "oven", "campfire", "brazier", "stoked", "vessel", "anchor", "logic", "buddy", "block of"]),
    ("farming-food", ["hemp", "wheat", "crop", "seed", "flour", "dough", "bread", "cake", "pastry", "pie", "cookie", "stew", "soup", "chocolate", "milk", "melon", "pumpkin", "carrot", "potato", "apple", "mushroom", "meat", "chop", "steak", "beef", "pork", "chicken", "fish", "egg", "sugar", "cooked", "raw", "food", "compost", "fertiliz", "farmland", "sapling", "berry", "cocoa", "kibble", "bone meal"]),
    ("tools-weapons-armor", ["pickaxe", "axe", "shovel", "hoe", "sword", "helmet", "chestplate", "leggings", "boots", "armor", "plate", "bow", "arrow", "broadhead", "dynamite", "charge", "mattock", "battleaxe", "club", "shears", "knife", "fishing", "compass", "clock", "bandage", "sling", "chisel", "bucket"]),
    ("materials-metals", ["ingot", "nugget", "steel", "diamond", "iron", "gold", "ore", "dust", "cloth", "leather", "fabric", "rope", "fibre", "fiber", "bone", "tallow", "glue", "clay", "coal", "charcoal", "sawdust", "ash", "potash", "nitre", "sulfur", "sulphur", "lime", "cement", "concrete", "string", "feather", "wool", "hide", "scrap"]),
    ("building-aesthetic", ["slab", "stair", "brick", "stone", "plank", "wood", "log", "glass", "fence", "wall", "vase", "candle", "column", "pillar", "siding", "moulding", "molding", "corner", "table", "door", "gate", "ladder", "sign", "carpet", "bed", "chest", "crate", "barrel", "basket", "trapdoor", "sand", "dirt", "grass", "leaves", "sapling"]),
    ("mobs-world", ["wolf", "spider", "squid", "villager", "creeper", "zombie", "skeleton", "mob", "spawn", "chicken", "cow", "pig", "sheep", "ocelot", "bat", "witch", "slime"]),
]


def group(text):
    t = " " + text.lower() + " "
    for name, words in RULES:
        for w in words:
            if w in t:
                return name
    return "other"


def tsv(name, header, rows):
    path = os.path.join(OUT, name)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        f.write("\t".join(header) + "\n")
        for r in rows:
            f.write("\t".join(str(x).replace("\t", " ").replace("\n", " ") for x in r) + "\n")
    return len(rows)


# ---- lang
section = ""
entries = []  # (section, key, value)
for raw in open(os.path.join(JAR, "assets/btw/lang/en_US.lang"), encoding="utf-8", errors="replace"):
    line = raw.rstrip("\n").rstrip("\r")
    if not line.strip():
        continue
    if line.startswith("#"):
        t = line.lstrip("#").strip()
        if t in HEADERS:
            section = t
        continue
    if "=" in line:
        k, v = line.split("=", 1)
        entries.append((section, k.strip(), v.strip()))

counts = {}


def by_sections(secs, prefix):
    rows = []
    for s, k, v in entries:
        if s in secs and k.startswith(prefix) and k.endswith(".name"):
            rows.append(("todo", s, k, v, group(k + " " + v)))
    return rows


blocks = by_sections({"BTW Blocks", "BTW Complex Blocks", "Vanilla Blocks Renamed"}, "tile.")
items = by_sections({"BTW Items", "BTW Complex Items", "Vanilla Items Renamed", "Colored items"}, "item.")
counts["blocks"] = tsv("blocks.tsv", ["status", "lang_section", "lang_key", "display_name", "group_heuristic"], blocks)
counts["items"] = tsv("items.tsv", ["status", "lang_section", "lang_key", "display_name", "group_heuristic"], items)

# entities, potions, status effects, commands, attributes, messages, death messages
other = []
for s, k, v in entries:
    if s in {"Potions", "Entities", "Status effects", "Commands", "Attributes", "Chat Messages", "Death Messages", "KeyBindings", "Container", "Menu strings"}:
        other.append(("todo", s, k, v))
counts["other_lang"] = tsv("systems-strings.tsv", ["status", "lang_section", "lang_key", "text"], other)

# achievements: pair name + .desc
ach = collections.OrderedDict()
tabs = {}
for s, k, v in entries:
    if k.startswith("achievementtab."):
        tabs[k] = v
    if k.startswith("achievement.") and not k.startswith("achievementtab."):
        base = k[:-5] if k.endswith(".desc") else k
        a = ach.setdefault(base, {"tab": s, "name": "", "desc": ""})
        if k.endswith(".desc"):
            a["desc"] = v
        else:
            a["name"] = v
rows = [("todo", a["tab"], k, a["name"], a["desc"]) for k, a in ach.items()]
counts["achievements"] = tsv("achievements.tsv", ["status", "lang_section", "key", "name", "description"], rows)
counts["achievement_tabs"] = tabs

# ---- code registry (static field names only, via javap)


def fields(cls):
    p = subprocess.run([JAVAP, "-p", "-cp", JAR, cls], capture_output=True, text=True)
    out = []
    for line in p.stdout.splitlines():
        m = re.match(r"\s+public static (?:final )?(\S+) (\w+);", line)
        if m:
            out.append((m.group(2), m.group(1)))
    return out


for cls, fname in (("btw.block.BTWBlocks", "registry-blocks.tsv"), ("btw.item.BTWItems", "registry-items.tsv"), ("btw.achievement.BTWAchievements", "registry-achievements.tsv")):
    fl = fields(cls)
    counts[fname] = tsv(fname, ["status", "field", "type_intermediary"], [("todo", n, t) for n, t in fl])

# ---- class inventory by package (own code only: btw/**), outer classes only
rows = []
pkgcount = collections.Counter()
for dp, dn, fn in os.walk(os.path.join(JAR, "btw")):
    for f in sorted(fn):
        if f.endswith(".class") and "$" not in f:
            pkg = os.path.relpath(dp, JAR).replace(os.sep, ".")
            rows.append(("todo", pkg, f[:-6], group(f[:-6])))
            pkgcount[pkg] += 1
rows.sort(key=lambda r: (r[1], r[2]))
counts["classes"] = tsv("classes.tsv", ["status", "package", "class", "group_heuristic"], rows)
counts["classes_by_package"] = dict(pkgcount.most_common())

# ---- crafting systems
cm = sorted(f[:-6] for f in os.listdir(os.path.join(JAR, "btw/crafting/manager")) if f.endswith(".class") and "$" not in f)
counts["crafting_managers"] = cm

# ---- changelog areas
areas = collections.Counter()
versions = []
for line in open(os.path.join(JAR, "CHANGELOG.md"), encoding="utf-8", errors="replace"):
    m = re.match(r"#\s*##\s*Version (\S+)", line)
    if m:
        versions.append(m.group(1))
    m = re.match(r"(##|###)\s+(.*\S)", line)
    if m:
        areas[m.group(2).strip()] += 1
tsv("changelog-areas.tsv", ["mentions", "area"], [(n, a) for a, n in areas.most_common()])
counts["changelog_versions"] = len(versions)
counts["changelog_oldest"] = versions[-1] if versions else None
counts["changelog_areas_unique"] = len(areas)

# group tallies
for name, rowset in (("blocks", blocks), ("items", items)):
    counts[name + "_by_group"] = dict(collections.Counter(r[4] for r in rowset).most_common())

print(json.dumps(counts, indent=1))
