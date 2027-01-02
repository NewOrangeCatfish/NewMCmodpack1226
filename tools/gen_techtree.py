#!/usr/bin/env python3
"""Generates the modpack tech tree datapack from techtree/spec/*.json.

  python3 -I tools/gen_techtree.py            write techtree/pack/btcf_techtree and techtree/GATES.md
  python3 -I tools/gen_techtree.py --check    fail (exit 1) if the committed output is stale or an id is unknown
  python3 -I tools/gen_techtree.py --snapshot rebuild techtree/ids/<mod>.txt from the mod jars unpacked in work/scan
                                              (names only; needs work/, see docs/MODPACK_TECH_TREE.md)

Every generated file carries a forge:mod_loaded condition, so btcf alone loads none of it.
Ids of the four mods are checked against techtree/ids/<mod>.txt (item and block names, no assets).
"""
import glob
import json
import os
import re
import sys
sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import techtree_v2

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SPEC = os.path.join(ROOT, "techtree", "spec")
OUT = os.path.join(ROOT, "techtree", "pack", "btcf_techtree")
OUT2 = os.path.join(ROOT, "techtree", "pack", "btcf_techtree_tinkers")  # selected only with Tinkers' Construct, see tools/techtree_v2.py
IDS = os.path.join(ROOT, "techtree", "ids")
SCAN_DIRS = {"create": "create-*", "tconstruct": "TConstruct-*", "mekanism": "Mekanism-*", "iceandfire": "iaf-ce"}
MODS = ["create", "tconstruct", "mekanism", "iceandfire"]
MOD_NAMES = {"create": "Create", "tconstruct": "Tinkers' Construct", "mekanism": "Mekanism", "mekanismgenerators": "Mekanism Generators", "iceandfire": "Ice and Fire", "minecraft": "Vanilla", "btcf": "BTW / btcf"}
NS = "btcf_techtree"
# vanilla ids the spec uses (checked by hand against 1.20.1)
VANILLA = {"glowstone_dust", "andesite", "furnace", "nether_star", "ender_eye", "ender_pearl", "dragon_breath", "beacon", "flint", "gravel", "redstone_block", "snow_block", "iron_ingot", "water_bucket", "bone", "bucket", "powered_rail"}


def load(name):
    with open(os.path.join(SPEC, name), encoding="utf-8") as f:
        return json.load(f)


def cond(mod, also=()):
    return [{"type": "forge:mod_loaded", "modid": m} for m in (mod, *also)]


def dump(obj):
    return json.dumps(obj, indent=1, ensure_ascii=False) + "\n"


# ---- known ids ------------------------------------------------------------------------------------------------------

def read_ids(mod):
    p = os.path.join(IDS, mod + ".txt")
    if not os.path.exists(p):
        return None
    with open(p, encoding="utf-8") as f:
        return {l.strip() for l in f if l.strip() and not l.startswith("#")}


def btcf_known():
    """btcf item ids: registry json, recipe manifest, and registered names found in the Java sources."""
    ids = set()
    for n, key in (("items", "items"), ("blocks", "blocks")):
        p = os.path.join(ROOT, "src/main/resources/btcf_registry", n + ".json")
        with open(p, encoding="utf-8") as f:
            ids |= {e["name"] for e in json.load(f)[key]}
    p = os.path.join(ROOT, "src/main/resources/data/btcf/recipe_manifest.json")
    if os.path.exists(p):
        with open(p, encoding="utf-8") as f:
            m = json.load(f)
        txt = json.dumps(m)
        ids |= {x for x in re.findall(r"btcf:([a-z0-9_]+)", txt)}
    for jf in glob.glob(os.path.join(ROOT, "src/main/java/**/*.java"), recursive=True):
        with open(jf, encoding="utf-8") as f:
            ids |= set(re.findall(r'(?:register\w*|\bblock)\("([a-z0-9_]+)"', f.read()))
    return ids


def ids_in(obj):
    """All item ids (not tags) named in a recipe or ingredient structure."""
    out = []
    if isinstance(obj, dict):
        for k, v in obj.items():
            if k == "item" and isinstance(v, str):
                out.append(v)
            else:
                out += ids_in(v)
    elif isinstance(obj, list):
        for v in obj:
            out += ids_in(v)
    return out


# ---- generation -----------------------------------------------------------------------------------------------------

def recipe_path(rid):
    ns, p = rid.split(":", 1)
    return os.path.join("data", ns, "recipes", p + ".json")


def build():
    eras = load("eras.json")["eras"]
    gates = load("gates.json")["gates"]
    tags = load("tags.json")["tags"]
    advs = load("advancements.json")["advancements"]
    files = {}
    problems = []
    known = {m: read_ids(m) for m in MODS}
    bt = btcf_known()

    def check_id(i, where):
        ns, name = i.split(":", 1)
        if ns == "minecraft":
            if name not in VANILLA:
                problems.append(f"{where}: vanilla id {i} not in the checked list")
        elif ns == "btcf":
            if name not in bt:
                problems.append(f"{where}: unknown btcf id {i}")
        elif ns in known:
            if known[ns] is not None and name not in known[ns]:
                problems.append(f"{where}: unknown {ns} id {i}")
        else:
            problems.append(f"{where}: namespace {ns} not allowed")

    files["pack.mcmeta"] = dump({"pack": {
        "pack_format": 15,
        "description": "Better Than Catfish tech tree for Create, Tinkers' Construct, Mekanism and Ice and Fire. Every file loads only when its mod is present."}})

    scan = {m: glob.glob(os.path.join(ROOT, "work", "scan", pat))[:1] for m, pat in SCAN_DIRS.items()}
    checked_originals = 0

    def original(rid):
        ns, p = rid.split(":", 1)
        for base in scan.get(ns, []):
            f = os.path.join(base, "data", ns, "recipes", p + ".json")
            if os.path.exists(f):
                with open(f, encoding="utf-8") as fh:
                    return json.load(fh)
        return None

    for g in gates:
        mod = g["mod"]
        if g["action"] in ("replace", "disable") and scan.get(mod):
            o = original(g["id"])
            if o is None:
                problems.append(f'{g["id"]}: no original recipe with this id in the mod jar')
            elif g["action"] == "replace":
                checked_originals += 1
                crafting = lambda t: str(t).startswith("minecraft:crafting_")
                if o.get("type") != g["recipe"].get("type") and not (crafting(o.get("type")) and crafting(g["recipe"].get("type"))):
                    problems.append(f'{g["id"]}: type {g["recipe"].get("type")} differs from the original {o.get("type")}')
                orr, nr = o.get("result"), g["recipe"].get("result")
                orr = orr.get("item") if isinstance(orr, dict) else orr
                nr = nr.get("item") if isinstance(nr, dict) else nr
                if orr != nr:
                    problems.append(f'{g["id"]}: result {nr} differs from the original {orr}')
                if o.get("type") == "iceandfire:dragonforge" and set(o) != set(g["recipe"]):
                    problems.append(f'{g["id"]}: dragonforge keys differ from the original')
        if g["action"] == "disable":
            files[recipe_path(g["id"])] = dump({"conditions": [{"type": "forge:false"}]})
            continue
        r = dict(g["recipe"])
        for i in ids_in(r):
            check_id(i, g["id"])
        out = {"conditions": cond(mod, g.get("also_mods", ()))}
        out.update(r)
        files[recipe_path(g["id"])] = dump(out)

    seen = set()
    for a in advs:
        key = f'{a["mod"]}/{a["name"]}'
        seen.add(key)
    for a in advs:
        # "event": earned by a named btcf event from our code, not by holding an item
        items = [] if "event" in a else a["item"] if isinstance(a["item"], list) else [a["item"]]  # a list: any one of them earns it
        for i in items:
            check_id(i, a["name"])
        check_id(a["icon"], a["name"])
        parent = a["parent"]
        if parent.startswith("@"):
            if parent[1:] not in seen:
                problems.append(f'{a["name"]}: parent {parent} not in spec')
            parent = f"{NS}:{parent[1:]}"
        else:
            if not os.path.exists(os.path.join(ROOT, "src/main/resources/data", *parent.split(":")[:1], "advancements", parent.split(":")[1] + ".json")):
                problems.append(f'{a["name"]}: btcf parent {parent} does not exist')
        for r in a["requires"]:
            if not os.path.exists(os.path.join(ROOT, "src/main/resources/data/btcf/advancements", r.split(":")[1] + ".json")):
                problems.append(f'{a["name"]}: requires {r} does not exist')
        c = {"event": a["event"]} if "event" in a else {"items": items}
        if a["requires"]:
            c["requires"] = a["requires"]
        adv = {
            "conditions": cond(a["mod"], a.get("also_mods", ())),
            "parent": parent,
            "display": {
                "icon": {"item": a["icon"]},
                "title": {"text": a["title"]},
                "description": {"text": a["desc"]},
                "frame": a["frame"],
                "show_toast": True,
                "announce_to_chat": True,
                "hidden": False,
            },
            "criteria": {"unlock": {"trigger": "btcf:event" if "event" in a else "btcf:item_obtained", "conditions": c}},
            "requirements": [["unlock"]],
        }
        files[f'data/{NS}/advancements/{a["mod"]}/{a["name"]}.json'] = dump(adv)

    for tag, values in tags.items():
        ns, p = tag.split(":", 1)
        files[f"data/{ns}/tags/items/{p}.json"] = dump({"replace": False, "values": [{"id": v, "required": False} for v in values]})
    for e in eras:
        files[f'data/{NS}/tags/items/keys/{e["id"].lower()}.json'] = dump(
            {"replace": False, "values": [{"id": v, "required": False} for v in e["keys"]]})

    files.update(shared_grids())

    # v2 rules (tools/techtree_v2.py): need the unpacked mod jars, otherwise the committed files are kept and only listed
    v2rows, v2main, v2tink = [], {}, {}
    if any(scan.values()):
        v2 = techtree_v2.V2(ROOT, scan, v2main, v2tink, problems, v2rows)
        v2.run()
        v2files = {}
        v2files.update(v2main)
        v2files.update({"../btcf_techtree_tinkers/" + k: v for k, v in v2tink.items()})
        v2files["../btcf_techtree_tinkers/pack.mcmeta"] = dump({"pack": {
            "pack_format": 15, "description": "Better Than Catfish tech tree, Tinkers' Construct only: removes the other tool recipes."}})
        for k, text in v2files.items():
            if "/recipes/" in k and "/recipes/create/" not in k:  # mirrored BTW recipes were checked by tools/generate_recipes.py
                for i in ids_in(json.loads(text)):
                    check_id(i, k)
        files.update(v2files)
        files["../../v2_manifest.txt"] = "\n".join(sorted(v2files)) + "\n"
        gates = gates + v2rows
    else:
        print("note: work/scan is missing, the v2 rules (tools/techtree_v2.py) are not regenerated or checked")
    files["../../GATES.md"] = gates_md(eras, gates, advs)
    if checked_originals:
        print(f"originals compared: {checked_originals} (type and result match the mod recipes)")
    return files, problems


def shared_grids():
    """One grid, one result (GameTest CraftingClashGameTests). Where two mods, or a mod and BTW, ask for the same grid only
    one of the two items can be made, so the mod's recipe moves. BTW's recipe keeps the plain grid. Same ratios as before."""
    def any_of(*mods):
        return [{"type": "forge:or", "values": [cond(m)[0] for m in mods]}] if len(mods) > 1 else cond(mods[0])

    def shapeless(ingredient, count, item, n):
        return {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [ingredient] * n,
                "result": {"item": item, "count": count * n} if count * n > 1 else {"item": item}}

    def moved_if(others, ingredient, count, item, n, own):
        """The mod's own recipe, asking for n of the ingredient while one of {others} is installed."""
        return {"conditions": cond(own), "type": "forge:conditional", "recipes": [
            {"conditions": cond(own) + any_of(*others), "recipe": shapeless(ingredient, count, item, n)},
            {"conditions": cond(own), "recipe": shapeless(ingredient, count, item, 1)}]}

    def plain(mod, recipe):
        return dict({"conditions": cond(mod)}, **recipe)

    copper = {"item": "minecraft:copper_ingot"}
    out = {
        # BTW: one sand gives eight sand piles, two give a gravel slab
        "data/tconstruct/recipes/smeltery/sand_cast.json":
            plain("tconstruct", shapeless({"tag": "forge:sand/colorless"}, 4, "tconstruct:blank_sand_cast", 3)),
        # the mod takes the vanilla beacon away (BTW's beacon has this grid); Tinkers' copy brought it back
        "data/tconstruct/recipes/common/glass/vanilla/beacon.json": {"conditions": [{"type": "forge:false"}]},
        # the steel tags hold Tinkers' and soulforged steel as well: each steel now gives its own mod's nuggets and ingots
        "data/mekanism/recipes/nuggets/steel.json":
            plain("mekanism", shapeless({"item": "mekanism:ingot_steel"}, 9, "mekanism:nugget_steel", 1)),
        "data/mekanism/recipes/processing/steel/ingot/from_block.json":
            plain("mekanism", shapeless({"item": "mekanism:block_steel"}, 9, "mekanism:ingot_steel", 1)),
        # three mods make their own nugget from one copper ingot: Create keeps 1, Tinkers takes 2, Ice and Fire 6
        "data/tconstruct/recipes/common/materials/copper_nugget_from_ingot.json":
            moved_if(("create",), copper, 9, "tconstruct:copper_nugget", 2, "tconstruct"),
        "data/iceandfire/recipes/copper_ingot_to_nuggets.json":
            moved_if(("create", "tconstruct"), copper, 9, "iceandfire:copper_nugget", 6, "iceandfire"),
    }
    return {path: dump(obj) for path, obj in out.items()}


def gates_md(eras, gates, advs):
    L = ["# Tech tree gates (generated by tools/gen_techtree.py, do not edit)", "",
         "Era = ladder step, see docs/MODPACK_TECH_TREE.md.", "",
         "| Era | Mod | Recipe id | Action | Why |", "| --- | --- | --- | --- | --- |"]
    order = {e["id"]: n for n, e in enumerate(eras)}
    for g in sorted(gates, key=lambda g: (order[g["era"]], g["mod"], g["id"])):
        L.append(f'| {g["era"]} | {MOD_NAMES[g["mod"]]} | `{g["id"]}` | {g["action"]} | {g["why"]} |')
    L += ["", f"Advancements: {len(advs)}", "", "| Mod | Count |", "| --- | --- |"]
    for m in MODS:
        L.append(f'| {MOD_NAMES[m]} | {sum(1 for a in advs if a["mod"] == m)} |')
    return "\n".join(L) + "\n"


def snapshot():
    root = os.path.join(ROOT, "work", "scan")
    dirs = SCAN_DIRS
    os.makedirs(IDS, exist_ok=True)
    for mod, pat in dirs.items():
        found = glob.glob(os.path.join(root, pat))
        if not found:
            print("missing work/scan for", mod)
            return 1
        base = found[0]
        names = set()
        lp = os.path.join(base, "assets", mod, "lang", "en_us.json")
        if os.path.exists(lp):
            with open(lp, encoding="utf-8") as f:
                for k in json.load(f):
                    m = re.match(r"(?:item|block)\.%s\.([a-z0-9_/]+)$" % mod, k)
                    if m:
                        names.add(m.group(1))
        for rf in glob.glob(os.path.join(base, "data", "*", "recipes", "**", "*.json"), recursive=True):
            try:
                with open(rf, encoding="utf-8") as f:
                    j = json.load(f)
            except ValueError:
                continue
            res = j.get("result")
            res = res.get("item") if isinstance(res, dict) else res
            if isinstance(res, str) and res.startswith(mod + ":"):
                names.add(res.split(":", 1)[1])
        with open(os.path.join(IDS, mod + ".txt"), "w", encoding="utf-8") as f:
            f.write(f"# {mod}: item and block names from lang files and recipe results (names only)\n")
            f.write("\n".join(sorted(names)) + "\n")
        print(mod, len(names))
    return 0


def main():
    if "--snapshot" in sys.argv:
        return snapshot()
    files, problems = build()
    for p in problems:
        print("PROBLEM:", p)
    if problems:
        return 1
    manifest = os.path.join(ROOT, "techtree", "v2_manifest.txt")
    if not any(f.startswith("../btcf_techtree_tinkers/") for f in files):
        # no work/scan: keep the committed v2 files, compare only the rest
        keep = set()
        if os.path.exists(manifest):
            keep = {l.strip() for l in open(manifest, encoding="utf-8") if l.strip()}
        keep.add("../../GATES.md")
        keep.add("../../v2_manifest.txt")
        for k in keep:
            files.pop(k, None)
    else:
        keep = set()
    roots = (OUT, OUT2)
    if "--check" in sys.argv:
        stale = []
        for rel, text in files.items():
            path = os.path.normpath(os.path.join(OUT, rel))
            if not os.path.exists(path) or open(path, encoding="utf-8").read() != text:
                stale.append(rel)
        want = {os.path.normpath(os.path.join(OUT, r)) for r in list(files) + list(keep)}
        for r in roots:
            for p in glob.glob(os.path.join(r, "**", "*"), recursive=True):
                if os.path.isfile(p) and os.path.normpath(p) not in want:
                    stale.append("extra " + os.path.relpath(p, OUT))
        if stale:
            print("STALE:", *stale[:10], sep="\n  ")
            return 1
        print(f"CHECK OK: {len(files)} files compared, {len(keep)} v2 files kept (no work/scan)" if keep else f"CHECK OK: {len(files)} files")
        return 0
    if keep:
        print("refusing to write: work/scan is missing, so the v2 files cannot be regenerated")
        return 1
    for r in roots:
        for p in glob.glob(os.path.join(r, "**", "*"), recursive=True):
            if os.path.isfile(p):
                os.remove(p)
    for rel, text in files.items():
        path = os.path.normpath(os.path.join(OUT, rel))
        os.makedirs(os.path.dirname(path), exist_ok=True)
        with open(path, "w", encoding="utf-8") as f:
            f.write(text)
    print(f"wrote {len(files)} files")
    return 0


if __name__ == "__main__":
    sys.exit(main())
