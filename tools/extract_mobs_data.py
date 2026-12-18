#!/usr/bin/env python3 -I
"""E5 part 2: mob data -> data/mobs.json (structured part).

Inputs (all under work/, gitignored, made by other scripts):
  work/src/entity/mob/*.java          decompiled BTW mob classes (tools/decompile_btw.sh)
  work/pdec/out/<class>/*.java        vanilla methods BTW added or changed, one stub per method (tools/extract_mobs_patch_decompile.py)
  work/yarn/mappings/mappings.tiny    Legacy Fabric Yarn 1.6.4+build.604 (intermediary -> named)
Reads attributes, AI goal lists, size, scroll drops and item references of drop methods. Output holds numbers and names, no code.
The hand-written part (drop rules in words, behaviour notes) lives in tools/mobs_notes.json and is merged here.
"""
import json, re, sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
W = ROOT / "work"
TINY = W / "yarn/mappings/mappings.tiny"
PD = W / "pdec/out"
SRC = W / "src/entity/mob"

FIELDS, CLASSES, METHODS = {}, {}, {}
for ln in TINY.read_text().splitlines():
    p = ln.split("\t")
    if p[0] == "c":
        CLASSES[p[2].split("/")[-1]] = p[3].split("/")[-1]
    elif len(p) >= 6 and p[1] == "f":
        FIELDS[p[4]] = p[5]
    elif len(p) >= 6 and p[1] == "m":
        METHODS[p[4]] = p[5]

# vanilla class hierarchy for the mobs we cover (1.6.4 layout, (inferred) from the parents BTW's own classes extend)
PARENT = {
    "class_969": "class_975", "class_978": "class_975", "class_982": "class_975", "class_976": "class_982", "class_980": "class_975",
    "class_968": "class_980", "class_979": "class_871", "class_974": "class_979", "class_972": "class_871", "class_967": "class_975",
    "class_970": "class_975", "class_977": "class_975", "class_1414": "class_975", "class_1410": "class_975", "class_959": "class_871",
    "class_973": "class_975", "class_943": "class_942", "class_944": "class_942", "class_948": "class_942", "class_949": "class_942",
    "class_1712": "class_942", "class_947": "class_880", "class_954": "class_880", "class_946": "class_944", "class_1402": "class_871",
    "class_952": "class_877", "class_950": "class_877", "class_985": "class_862", "class_942": "class_862", "class_862": "class_877",
    "class_880": "class_942", "class_975": "class_877", "class_877": "class_871", "class_871": "class_1699", "class_1699": None,
}
# BTW classes: parent is a vanilla class
BTW_MOBS = {
    "DireWolfEntity": ("fcDireWolf", 238, "class_877"),
    "JungleSpiderEntity": ("fcJungleSpider", 240, "class_980"),
    "BTWCaveSpiderEntity": ("CaveSpider", 59, "class_980"),
    "BTWSquidEntity": ("Squid", 94, "class_953"),
}
VANILLA = {  # intermediary -> (registry name, id)
    "class_969": ("Creeper", 50), "class_978": ("Skeleton", 51), "class_980": ("Spider", 52), "class_973": ("Giant", 53),
    "class_982": ("Zombie", 54), "class_979": ("Slime", 55), "class_972": ("Ghast", 56), "class_976": ("PigZombie", 57),
    "class_970": ("Enderman", 58), "class_977": ("Silverfish", 60), "class_967": ("Blaze", 61), "class_974": ("LavaSlime", 62),
    "class_959": ("EnderDragon", 63), "class_1410": ("WitherBoss", 64), "class_1402": ("Bat", 65), "class_1414": ("Witch", 66),
    "class_948": ("Pig", 90), "class_949": ("Sheep", 91), "class_944": ("Cow", 92), "class_943": ("Chicken", 93), "class_954": ("Wolf", 95),
    "class_946": ("MushroomCow", 96), "class_950": ("SnowMan", 97), "class_947": ("Ozelot", 98), "class_952": ("VillagerGolem", 99),
    "class_985": ("Villager", 120), "class_1712": ("EntityHorse", 100),
}


def yarn_class(c):
    return CLASSES.get(c, c)


def yarn_field(f):
    return FIELDS.get(f, f)


def item_ref(s):
    s = s.strip()
    m = re.fullmatch(r"BTWItems\.(\w+)\.field_4308", s)
    if m:
        return m.group(1)
    m = re.fullmatch(r"BTWBlocks\.(\w+)\.field_466", s)
    if m:
        return "block:" + m.group(1)
    m = re.fullmatch(r"class_1069\.(field_\d+)\.field_4308", s)
    if m:
        return yarn_field(m.group(1)).lower()
    m = re.fullmatch(r"class_197\.(field_\d+)\.field_466", s)
    if m:
        return "block:" + yarn_field(m.group(1)).lower()
    if re.fullmatch(r"[a-z]\w*", s):
        return None  # a local variable; the choice is described in drop_rules_in_words
    if re.fullmatch(r"[a-z]\w*", s):
        return None  # local variable: the item choice is described in drop_rules_in_words
    return "?" + s


def split_methods(text):
    """yield (name, body) for each top-level method in a decompiled class or stub"""
    out = []
    for m in re.finditer(r"^   (?:public |protected |private |static |final )*[\w<>\[\], .?]+? (\w+)\(([^)]*)\) \{", text, re.M):
        i = m.end()
        depth = 1
        j = i
        while depth and j < len(text):
            if text[j] == "{":
                depth += 1
            elif text[j] == "}":
                depth -= 1
            j += 1
        out.append((m.group(1), text[m.start():j]))
    return out


def attr_name(a):
    m = re.fullmatch(r"class_1715\.(field_\d+)", a)
    if m:
        return yarn_field(m.group(1)).replace("GENERIC_", "").lower()
    return a.replace("BTWAttributes.", "btw:")


def parse_attributes(body):
    out = []
    for m in re.finditer(r"this\.method_6110\(([\w.]+)\)\.method_6189\(([^;]+)\);", body):
        out.append({"attribute": attr_name(m.group(1)), "base_value": m.group(2).strip()})
    for m in re.finditer(r"this\.method_6128\(\)\.method_6210\(([\w.]+)\)(?:\.method_6189\(([^;]+)\))?;", body):
        d = {"attribute": attr_name(m.group(1)), "registered": True}
        if m.group(2):
            d["base_value"] = m.group(2).strip()
        out.append(d)
    params = sorted(set(re.findall(r"DifficultyParam\.(\w+)|getDifficultyParameter\((\w+)\.class\)", body) and [a or b for a, b in re.findall(r"DifficultyParam\.(\w+)|getDifficultyParameter\((\w+)\.class\)", body)]))
    return out, params


def parse_goals(body):
    goals, targets = [], []
    cond_stack = []
    depth = 0
    for ln in body.split("\n"):
        s = ln.strip()
        mi = re.match(r"if \((.*)\) \{$", s)
        m = re.search(r"(?:this|super)\.(field_3336|field_3337)\.method_2751\((\d+), new ([\w.]+)\((.*)\)\);", s)
        if m:
            tgt = goals if m.group(1) == "field_3336" else targets
            args = re.sub(r"\bthis\b,?\s*", "", m.group(4)).strip(", ")
            args = re.sub(r"\b(class_\d+)\.class", lambda x: yarn_class(x.group(1)), args)
            e = {"priority": int(m.group(2)), "goal": yarn_class(m.group(3)), "args": args}
            if cond_stack:
                e["only_if"] = " and ".join(cond_stack)
            tgt.append(e)
        if mi:
            cond_stack.append(mi.group(1))
            depth += 1
        elif s.endswith("{"):
            cond_stack.append(None) if False else None
            depth += 0
        if s == "}":
            if cond_stack:
                cond_stack.pop()
    return goals, targets


def drop_items(body):
    items = []
    for m in re.finditer(r"method_2526\(([^,]+(?:\.field_4308)?), ([^)]+)\)", body):
        items.append({"item": item_ref(m.group(1)), "count": m.group(2).strip()})
    for m in re.finditer(r"new class_1071\(([\w.]+(?:\.field_4308)?)(?:, ([^,)]+))?(?:, ([^)]+))?\)", body):
        d = {"item": item_ref(m.group(1) if m.group(1).endswith("field_4308") else m.group(1) + ".field_4308") if "field_4308" in m.group(1) or "." in m.group(1) else m.group(1)}
        if m.group(2):
            d["count"] = m.group(2).strip()
        if m.group(3):
            d["meta"] = m.group(3).strip()
        items.append(d)
    for m in re.finditer(r"return ([\w.]+\.field_4308);", body):
        items.append({"item": item_ref(m.group(1)), "role": "main drop id"})
    if re.search(r"return 0;", body) and not items:
        items.append({"item": None, "role": "no default drop (returns 0)"})
    for m in re.finditer(r"\? ([\w.]+\.field_4308) : ([\w.]+\.field_4308)", body):
        items.append({"item": item_ref(m.group(1)), "role": "main drop id (branch A)"})
        items.append({"item": item_ref(m.group(2)), "role": "main drop id (branch B)"})
    return items


def scroll_drop(body):
    m = re.search(r"nextInt\((\d+)\) == 0", body)
    e = re.search(r"class_1127\.(field_\d+)\.field_4476", body)
    if m and e:
        return {"one_in": int(m.group(1)), "enchantment": yarn_field(e.group(1)).lower().rstrip("_")}
    return None


DROP_NAMES = {"method_2587": "dropLoot", "method_2606": "getDropItemId", "dropLoot": "dropLoot", "dropHead": "dropHead", "dropMutton": "dropMutton",
              "method_2549": "dropRare", "method_2588": "dropRare"}
SOUND_NAMES = {"method_2603": "ambient_sound", "method_2604": "hurt_sound", "method_2605": "death_sound"}


def analyse(methods):
    r = {"attributes_set": [], "goals": [], "target_goals": [], "drops": [], "sounds": {}, "size": None, "difficulty_params": [], "btw_methods": []}
    for name, body in methods:
        r["difficulty_params"] += re.findall(r"getDifficultyParameter\((\w+)\.class\)", body)
        if name == "method_6129":
            a, p = parse_attributes(body)
            r["attributes_set"] += a
            r["difficulty_params"] += p
        elif name == "<init>" or re.match(r"\w+Entity$", name) or name.startswith("class_") or name == "qaa":
            pass
        if "method_2751" in body:
            g, t = parse_goals(body)
            r["goals"] += g
            r["target_goals"] += t
        m = re.search(r"this\.method_2491\(([\d.F]+), ([\d.F]+)\)", body)
        if m:
            r["size"] = {"width": float(m.group(1).rstrip("F")), "height": float(m.group(2).rstrip("F"))}
        if name in DROP_NAMES:
            d = {"method": DROP_NAMES[name], "items": drop_items(body)}
            r["drops"].append(d)
        if name == "checkForScrollDrop":
            r["scroll_drop"] = scroll_drop(body)
        if name in SOUND_NAMES:
            m = re.search(r'return "([\w.]+)"', body)
            if m:
                r["sounds"][SOUND_NAMES[name]] = m.group(1)
        if re.match(r"[a-z]\w+$", name) and not name.startswith("method_") and name not in ("lambda",):
            r["btw_methods"].append(name)
    r["difficulty_params"] = sorted(set(r["difficulty_params"]))
    r["btw_methods"] = sorted(set(r["btw_methods"]))
    return r


def vanilla_methods(cls):
    d = PD / cls
    ms = []
    if not d.exists():
        return ms
    idx = {}
    for ln in (d / "index.tsv").read_text().splitlines():
        p = ln.split("\t")
        if len(p) >= 3:
            idx[p[0]] = p[2]
    for f in sorted(d.glob("*.java")):
        t = f.read_text()
        for name, body in split_methods(t):
            ms.append((name if name != idx.get(f.stem, "") and not name.startswith("q") else idx.get(f.stem) or name, body))
    return ms


def effective(chain_results):
    """merge attribute base values from root to leaf. chain_results: list of dicts root..leaf"""
    eff = {}
    for r in chain_results:
        for a in r.get("attributes_set", []):
            if "base_value" in a:
                eff[a["attribute"]] = a["base_value"]
    return eff


LIST_NAMES = {"field_4626": "monster", "field_4627": "passive", "field_4628": "water", "field_5477": "ambient_flying"}


def spawn_lists():
    """spawn entries BTW sets in the biome constructors (patch) and the Nether fortress generator (source)"""
    out = []
    for cls in sorted(p.name for p in PD.iterdir() if p.is_dir()):
        yn = yarn_class(cls)
        if not yn.endswith("Biome") and cls != "class_1170":
            continue
        for f in sorted((PD / cls).glob("*.java")):
            t = f.read_text()
            for m in re.finditer(r"super\.(field_\d+)\.(clear)\(\);|super\.(field_\d+)\.add\(new class_1171\((\w+)\.class, (\d+), (\d+), (\d+)\)\);", t):
                if m.group(2):
                    if m.group(1) in LIST_NAMES:
                        out.append({"biome": yn, "list": LIST_NAMES[m.group(1)], "op": "clear"})
                elif m.group(3) in LIST_NAMES:
                    ent = m.group(4)
                    out.append({"biome": yn, "list": LIST_NAMES[m.group(3)], "op": "add",
                                "mob": yarn_class(ent) if ent.startswith("class_") else ent, "weight": int(m.group(5)), "min_group": int(m.group(6)), "max_group": int(m.group(7))})
    src = (W / "src/world/structure/NetherBridgeMapGen.java").read_text()
    for m in re.finditer(r"mobSpawnList\.add\(new class_1171\((\w+)\.class, (\d+), (\d+), (\d+)\)\);", src):
        out.append({"biome": "(Nether fortress structure)", "list": "monster", "op": "add", "mob": yarn_class(m.group(1)),
                    "weight": int(m.group(2)), "min_group": int(m.group(3)), "max_group": int(m.group(4))})
    return out


def registry():
    t = (PD / "class_867").glob("*.java")
    reg = []
    for f in t:
        for m in re.finditer(r'class_867\.method_(2569|2570)\((\w+)\.class, "(\w+)", (\d+)(?:, (\d+), (\d+))?\);', f.read_text()):
            e = {"name": m.group(3), "id": int(m.group(4)), "class": yarn_class(m.group(2)) if m.group(2).startswith("class_") else m.group(2),
                 "kind": "mob (has spawn egg)" if m.group(1) == "2570" else "entity", "source": "vanilla patch class_867.<clinit>"}
            if m.group(5):
                e["egg_colors"] = [int(m.group(5)), int(m.group(6))]
            reg.append(e)
    src = (W / "src/entity/util/BTWEntityMapper.java").read_text()
    for m in re.finditer(r'class_867\.method_(2569|2570)\((\w+)\.class, "(\w+)", (\d+)(?:, (\d+), (\d+))?\);', src):
        e = {"name": m.group(3), "id": int(m.group(4)), "class": m.group(2), "kind": "mob (has spawn egg)" if m.group(1) == "2570" else "entity", "source": "btw.entity.util.BTWEntityMapper"}
        if m.group(5):
            e["egg_colors"] = [int(m.group(5)), int(m.group(6))]
        reg.append(e)
    return sorted(reg, key=lambda e: e["id"])


def main():
    notes_path = ROOT / "tools" / "mobs_notes.json"
    notes = json.loads(notes_path.read_text()) if notes_path.exists() else {}
    res = {}
    cache = {}

    def get(cls):
        if cls not in cache:
            cache[cls] = analyse(vanilla_methods(cls)) if cls else {}
        return cache[cls]
    for cls, (reg, rid) in VANILLA.items():
        r = get(cls)
        chain = []
        c = cls
        while c:
            chain.append(c)
            c = PARENT.get(c)
        chain_res = [get(c) for c in reversed(chain)]
        key = yarn_class(cls)
        res[key] = {"origin": "vanilla mob changed by BTW", "intermediary": cls, "entity_name": reg, "entity_id": rid,
                    "parent_chain_yarn": [yarn_class(c) for c in chain[1:]],
                    **{k: r[k] for k in ("attributes_set", "goals", "target_goals", "drops", "sounds", "size", "difficulty_params", "btw_methods")},
                    "scroll_drop": r.get("scroll_drop"),
                    "attributes_effective": effective(chain_res),
                    "source": "vanilla patch (output-server-release.patch), class %s" % cls}
    for fname, (reg, rid, parent) in BTW_MOBS.items():
        text = (SRC / (fname + ".java")).read_text()
        r = analyse(split_methods(text))
        chain = [parent]
        c = PARENT.get(parent)
        while c:
            chain.append(c); c = PARENT.get(c)
        chain_res = [get(c) for c in reversed(chain)] + [r]
        res[fname] = {"origin": "BTW mob", "entity_name": reg, "entity_id": rid, "parent_chain_yarn": [yarn_class(c) for c in chain],
                      **{k: r[k] for k in ("attributes_set", "goals", "target_goals", "drops", "sounds", "size", "difficulty_params", "btw_methods")},
                      "scroll_drop": r.get("scroll_drop"), "attributes_effective": effective(chain_res),
                      "source": "btw.entity.mob." + fname}
    return res


def patched_mob_classes():
    import gzip
    d = json.load(gzip.open(W / "jar/output-server-release.patch"))
    names = {e["className"].split("/")[-1] for e in d["differenceList"] if "className" in e}
    out = {}
    for ln in TINY.read_text().splitlines():
        p = ln.split("\t")
        if p[0] == "c" and p[2].split("/")[-1] in names and re.search(r"/entity/(mob|passive|boss)(/|$)", p[3]):
            out[p[2].split("/")[-1]] = p[3].split("/")[-1]
    return out


if __name__ == "__main__":
    mobs = main()
    notes = json.loads((ROOT / "tools" / "mobs_notes.json").read_text())
    for k, v in mobs.items():
        n = notes["mobs"].get(k)
        v["drop_rules_in_words"] = (n or {}).get("drops_rules", [])
        v["behaviour_notes"] = (n or {}).get("behaviour", [])
        v["has_notes"] = n is not None
    spawn = spawn_lists()
    reg = registry()
    patched = patched_mob_classes()
    covered = {v.get("intermediary") for v in mobs.values() if v.get("intermediary")}
    base_classes = {"class_975", "class_942", "class_862", "class_880", "class_877", "class_871"}
    superseded = {"class_968": "CaveSpiderEntity: the registry maps the name CaveSpider (id 59) to BTWCaveSpiderEntity, so the vanilla class is only the parent of the BTW one"}
    missing_vanilla = {c: n for c, n in patched.items() if c not in covered and c not in base_classes and c not in superseded}
    egg_mobs = [e["name"] for e in reg if e["kind"].startswith("mob")]
    covered_names = {v["entity_name"] for v in mobs.values()}
    chk = {
        "mob_records": len(mobs),
        "vanilla_mob_classes_patched_in_entity_mob_passive_boss_packages": len(patched),
        "of_those_covered_as_records": sum(1 for c in patched if c in covered),
        "of_those_base_classes_not_a_mob": sorted(patched[c] for c in patched if c in base_classes),
        "patched_classes_without_a_record": sorted(missing_vanilla.values()),
        "patched_classes_superseded_by_a_btw_class": sorted(superseded.values()),
        "registry_mobs_with_spawn_egg": len(egg_mobs),
        "registry_mobs_without_a_record": sorted(n for n in egg_mobs if n not in covered_names and not n.startswith("addonVillager")),
        "records_without_hand_written_notes": sorted(k for k, v in mobs.items() if not v["has_notes"]),
        "records_with_no_attribute_set_in_patch": sorted(k for k, v in mobs.items() if not v["attributes_set"]),
        "records_with_no_goal_list_in_patch": sorted(k for k, v in mobs.items() if not v["goals"]),
        "spawn_list_rows": len(spawn),
    }
    out = {
        "_meta": {
            "what": "Mob stats, drops, AI goals and spawn lists for BTW CE 3.1.1: BTW's own mobs and the vanilla mobs BTW changes",
            "license": "Facts extracted from BTW Community Edition 3.1.1 (CC BY 4.0), own format",
            "extractor": "tools/extract_mobs_data.py (+ tools/extract_mobs_patch_decompile.py, tools/mobs_notes.json for the words)",
            "how_to_read": {
                "attributes_set": "attribute base values written by this class's attribute method. 'registered' = the attribute is created on the entity here. Values with a letter (0.8F) are Java float literals; expressions name a difficulty parameter.",
                "attributes_effective": "(inferred) base values merged from the root class down to the mob, using only classes BTW changed. Missing attributes fall back to vanilla defaults, see systems.attribute_defaults.",
                "goals / target_goals": "AI goals in registration order: lower priority number runs first. Goal names are Legacy Fabric Yarn 1.6.4 class names. 'only_if' = registered only when that condition holds. Empty means BTW did not change this class's constructor, so the vanilla list applies (unknown content).",
                "drops": "automatically extracted item references of the drop methods (item names are BTW names or Yarn constant names). The meaning, counts and conditions are in drop_rules_in_words.",
                "scroll_drop": "chance 1 in N of an arcane scroll of the named enchantment, read from checkForScrollDrop",
                "size": "hitbox width and height set in the constructor, when BTW sets it",
                "difficulty_params": "difficulty parameter classes this mob reads. Values are E7's job.",
            },
            "evidence": "(read) unless marked. Vanilla methods read through the BTW ASM-delta patch (output-server-release.patch), only added or changed methods exist there; anything else about vanilla mobs is (unknown).",
        },
        "systems": notes["systems"],
        "entity_registry": reg,
        "spawn_lists": {
            "note": "Entries BTW's patch adds to each biome class constructor. The base Biome class lists apply to every biome first; each subclass row then clears or adds on top. Weights and group sizes are as in vanilla's spawn entries (weight, min group, max group). The Nether biome's own list is not in the patch, so it is vanilla's and unread (unknown).",
            "rows": spawn,
        },
        "mobs": mobs,
        "completeness_check": chk,
    }
    dst = ROOT / "data" / "mobs.json"
    dst.parent.mkdir(exist_ok=True)
    json.dump(out, open(dst, "w"), indent=1)
    print(json.dumps(chk, indent=1))
