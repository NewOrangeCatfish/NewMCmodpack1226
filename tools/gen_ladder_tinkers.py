#!/usr/bin/env python3
"""The Tinkers' Construct side of the pickaxe ladder: head materials and their stats and traits, alloys, melting, casting,
the lower heat for the Nether metals and the upgrades that no longer raise a pickaxe. Everything goes into the
`btcf_ladder` data pack (added only with Tinkers), plus names and colours for the new materials.

Run from the repo root, with the Tinkers' Construct jar (3.12.1.231) that the overrides are made from:
    python3 -I tools/gen_ladder_tinkers.py path/to/TConstruct.jar
"""
import json
import pathlib
import sys
import zipfile

ROOT = pathlib.Path(__file__).resolve().parent.parent
RES = ROOT / "src/main/resources"
PACK_DATA = RES / "btcf_ladder/data"

# ---- the ladder: material -> (rung's mining tier, uses, mining speed, attack). The rungs' own metals.
LADDER = {
    "tconstruct:flint": ("stone", 100, 3.5, 0.5),
    "tconstruct:rock": ("stone", 100, 3.5, 0.5),
    "tconstruct:copper": ("copper", 180, 4.25, 0.75),
    "tconstruct:bronze": ("bronze", 270, 4.75, 1.0),
    "tconstruct:iron": ("iron", 360, 5.5, 1.25),
    "btcf:deep_iron": ("deep_iron", 470, 6.0, 1.5),
    "tconstruct:steel": ("diamond", 620, 6.75, 1.75),
    "tconstruct:cobalt": ("cobalt", 760, 7.0, 2.1),
    "btcf:mithril": ("mithril", 900, 8.0, 2.3),
    "tconstruct:manyullyn": ("manyullyn", 1100, 10.0, 2.5),
    "btcf:netherite": ("netherite", 1350, 10.75, 2.7),
    "btcf:adamantium": ("adamantium", 1600, 11.5, 3.0),
}
# Every other head: never above the step already needed to make it, with Tinkers' own numbers capped below that
# step's metal (SIDE_CAP), so a side metal never beats the next rung.
OTHERS = {
    "amethyst_bronze": ("copper", 720, 7.0, 1.5), "bone": ("stone", 100, 2.5, 1.25), "chorus": ("stone", 180, 3.0, 1.0),
    "treated_wood": ("stone", 300, 3.5, 1.5), "seared_stone": ("copper", 225, 6.5, 1.5), "scorched_stone": ("copper", 120, 4.5, 2.5),
    "whitestone": ("copper", 275, 6.0, 1.25), "slimewood": ("copper", 375, 4.0, 1.0), "plated_slimewood": ("copper", 595, 5.0, 2.0),
    "venombone": ("copper", 175, 4.5, 2.25), "necrotic_bone": ("copper", 125, 4.0, 2.25), "blazing_bone": ("copper", 530, 6.0, 3.0),
    "pig_iron": ("iron", 580, 6.0, 2.5), "slimesteel": ("iron", 1040, 6.0, 2.5), "cinderslime": ("iron", 1221, 6.5, 2.25),
    "rose_gold": ("gold", 175, 9.0, 1.0), "lead": ("iron", 200, 6.5, 1.75), "silver": ("iron", 300, 5.5, 2.25),
    "osmium": ("iron", 500, 4.5, 2.0), "electrum": ("iron", 225, 8.0, 1.5), "invar": ("iron", 630, 5.5, 2.5),
    "constantan": ("iron", 675, 7.5, 1.75), "pewter": ("iron", 316, 3.5, 3.0), "necronium": ("iron", 357, 4.0, 2.75),
    "ironwood": ("iron", 512, 6.5, 2.0), "steeleaf": ("iron", 200, 8.0, 3.0), "fiery": ("iron", 1024, 8.0, 3.5),
    "knightmetal": ("iron", 512, 8.0, 3.0), "nicrosil": ("iron", 816, 6.0, 3.16), "knightslime": ("deep_iron", 1047, 7.5, 3.25),
    "nahuatl": ("diamond", 350, 4.5, 3.0), "hepatizon": ("cobalt", 975, 8.0, 2.5), "queens_slime": ("cobalt", 1650, 6.0, 2.0),
    "ancient": ("manyullyn", 745, 7.0, 2.5),
}
SIDE_CAP = {"stone": (100, 3.5, 0.5), "gold": (100, 3.5, 0.5), "copper": (170, 4.0, 0.75), "iron": (350, 5.25, 1.25),
            "deep_iron": (450, 5.75, 1.5), "diamond": (600, 6.5, 1.75), "cobalt": (740, 7.0, 2.1), "manyullyn": (1050, 9.0, 2.5)}
BTCF_TIERS = ("copper", "bronze", "deep_iron", "cobalt", "mithril", "manyullyn", "adamantium")

# new material -> (trait, sort order, tier shown in books, colour, molten fluid, melt and cast heat, ingot tag)
NEW_MATERIALS = {
    "deep_iron": ("reinforced", 23, 3, "FF5460A4", "forge:molten_deep_iron", 800, "forge:ingots/deep_iron"),
    "mithril": ("momentum", 24, 4, "FF82D4DA", "forge:molten_mithril", 1000, "forge:ingots/mithril"),
    "netherite": ("worldbound", 25, 4, "FF4A4046", "forge:molten_netherite", 1000, "forge:ingots/netherite"),
    "adamantium": ("reinforced", 26, 4, "FF803EA8", "forge:molten_adamantium", 1000, "forge:ingots/adamantium"),
}
MATERIAL_NAMES = {"deep_iron": "Deep Iron", "mithril": "Mithril", "netherite": "Netherite", "adamantium": "Adamantium"}
# metals with no Tinkers recipes of their own: melt heat. (Tin and bronze come with Tinkers, through the forge tags.)
NEW_METALS = {"deep_iron": 800, "manganese": 800, "mithril": 1000, "ardite": 1000, "adamantium": 1000}
# Coal heat (800) now covers everything up to steel, and lava (1000) the rest: stock recipes hotter than this are lowered.
MAX_HEAT = {"molten_steel": 800, "molten_manyullyn": 1000, "molten_netherite": 1000, "molten_debris": 1000}


def dump(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, indent=2) + "\n")


def tier_id(name):
    return f"btcf:ladder_{name}" if name in BTCF_TIERS else f"minecraft:{name}"


def recipe(name, obj):
    dump(PACK_DATA / f"btcf/recipes/ladder/{name}.json", obj)


def fluid(amount, tag):
    return {"amount": amount, "tag": tag}


# ---------------------------------------------------------------- materials

def materials(jar):
    read = lambda p: json.loads(jar.read(p))
    known = {f"tconstruct:{n.split('/')[-1][:-5]}" for n in jar.namelist()
             if n.startswith("data/tconstruct/tinkering/materials/stats/") and n.endswith(".json")
             and "tconstruct:head" in read(n)["stats"]}
    listed = set(LADDER) | {f"tconstruct:{m}" for m in OTHERS}
    missing = known - listed - {"tconstruct:wood"}  # the tech tree pack takes the wooden head away
    assert not missing, f"head materials with no place on the ladder: {sorted(missing)}"

    mats = dict(LADDER)
    for name, (rung, uses, speed, attack) in OTHERS.items():
        cap = SIDE_CAP[rung]
        mats[f"tconstruct:{name}"] = (rung, min(uses, cap[0]), min(speed, cap[1]), min(attack, cap[2]))
    for material, (rung, uses, speed, attack) in mats.items():
        ns, name = material.split(":")
        stats = {"tconstruct:head": {"durability": uses, "mining_speed": speed, "melee_attack": attack, "mining_tier": tier_id(rung)}}
        if ns == "btcf":
            stats["tconstruct:handle"] = {"durability": 0.1, "mining_speed": 0.05, "melee_speed": 0.0, "melee_damage": 0.0}
            stats["tconstruct:binding"] = {}
        # Tinkers merges these files key by key, so this changes only the head numbers
        dump(PACK_DATA / f"{ns}/tinkering/materials/stats/{name}.json", {"stats": stats})

    lang_path = RES / "assets/btcf/lang/en_us.json"
    lines = []
    old = json.loads(lang_path.read_text())
    for name, (trait, order, shown, colour, molten, heat, ingot) in NEW_MATERIALS.items():
        dump(PACK_DATA / f"btcf/tinkering/materials/definition/{name}.json",
             {"craftable": False, "hidden": False, "sortOrder": order, "tier": shown})
        dump(PACK_DATA / f"btcf/tinkering/materials/traits/{name}.json", {"default": [{"name": f"tconstruct:{trait}", "level": 1}]})
        dump(RES / f"assets/btcf/tinkering/materials/{name}.json", {"color": colour, "fallbacks": ["metal"]})
        if f"material.btcf.{name}" not in old:
            lines.append(f"  {json.dumps(f'material.btcf.{name}')}: {json.dumps(MATERIAL_NAMES[name])}")
        recipe(f"material_casting/{name}", {"type": "tconstruct:material_fluid", "fluid": fluid(90, molten),
                                            "output": f"btcf:{name}", "temperature": heat})
        recipe(f"material_melting/{name}", {"type": "tconstruct:material_melting", "input": f"btcf:{name}",
                                            "result": fluid(90, molten), "temperature": heat})
        recipe(f"material/{name}", {"type": "tconstruct:material", "ingredient": {"tag": ingot}, "material": f"btcf:{name}",
                                    "needed": 1, "value": 1})
    if lines:
        text = lang_path.read_text()
        end = text.rindex("}")
        lang_path.write_text(text[:end].rstrip() + ",\n" + ",\n".join(lines) + "\n" + text[end:])

    # copper pulls drops to you and iron gives bonus XP: Tinkers' own head traits, swapped to the rung they help most
    for name, trait in (("copper", "magnetic"), ("iron", "experienced")):
        traits = read(f"data/tconstruct/tinkering/materials/traits/{name}.json")
        traits["default"] = [{"name": f"tconstruct:{trait}", "level": 1}]
        dump(PACK_DATA / f"tconstruct/tinkering/materials/traits/{name}.json", traits)


def modifiers(jar):
    read = lambda p: json.loads(jar.read(p))
    # diamond, emerald and netherite upgrades keep everything but the higher mining level, which would skip rungs
    for name in ("diamond", "emerald", "netherite"):
        data = read(f"data/tconstruct/tinkering/modifiers/{name}.json")
        before = len(data["modules"])
        data["modules"] = [m for m in data["modules"] if not (m.get("type") == "tconstruct:set_stat" and m.get("stat") == "tconstruct:harvest_tier")]
        assert len(data["modules"]) < before, name
        dump(PACK_DATA / f"tconstruct/tinkering/modifiers/{name}.json", data)
    # bronze's trait added up to 12 mining speed, far past the next rungs: now up to 1
    data = read("data/tconstruct/tinkering/modifiers/maintained.json")
    changed = 0
    for module in data["modules"]:
        if module.get("type") == "tconstruct:conditional_mining_speed":
            module["formula"] = [0.5 if x == 6.0 else x for x in module["formula"]]
            changed += module["formula"].count(0.5) > 1
    assert changed == 1
    dump(PACK_DATA / "tconstruct/tinkering/modifiers/maintained.json", data)


# ---------------------------------------------------------------- smeltery

def smeltery(jar):
    for metal, heat in NEW_METALS.items():
        molten = f"forge:molten_{metal}"
        for form, tag, time in (("raw", f"forge:raw_materials/{metal}", 90), ("ore", f"forge:ores/{metal}", 120),
                                ("ingot", f"forge:ingots/{metal}", 60)):
            recipe(f"melting/{metal}_{form}", {"type": "tconstruct:melting", "ingredient": {"tag": tag},
                                               "result": fluid(90, molten), "temperature": heat, "time": time})
        for kind, cast, extra in (("gold", "tconstruct:casts/multi_use/ingot", {}),
                                  ("sand", "tconstruct:casts/single_use/ingot", {"cast_consumed": True})):
            recipe(f"casting/{metal}_ingot_{kind}_cast", {"type": "tconstruct:casting_table", "cast": {"tag": cast}, "cooling_time": 60,
                                                          "fluid": fluid(90, molten), "result": {"tag": f"forge:ingots/{metal}"}, **extra})
    recipe("steel", {"type": "tconstruct:alloy", "temperature": 800, "result": fluid(20, "forge:molten_steel"),
                     "inputs": [fluid(10, "forge:molten_deep_iron"), fluid(10, "forge:molten_manganese")]})

    alloy = lambda inputs, result, amount, heat: {"type": "tconstruct:alloy", "inputs": inputs,
                                                  "result": fluid(amount, result), "temperature": heat}
    alloys = PACK_DATA / "tconstruct/recipes/smeltery/alloys"
    # 2 copper ore and 1 tin ore make a head (Tinkers' own batch of 360 mB would ask for 3 copper)
    dump(alloys / "molten_bronze.json", alloy([fluid(30, "forge:molten_copper"), fluid(10, "forge:molten_tin")], "forge:molten_bronze", 40, 700))
    dump(alloys / "molten_manyullyn.json", alloy([fluid(10, "forge:molten_cobalt"), fluid(10, "forge:molten_ardite")], "forge:molten_manyullyn", 20, 1000))
    # equal parts: a netherite head is 2 ancient debris and 2 gold ingots
    dump(alloys / "molten_netherite.json", alloy([fluid(10, "tconstruct:molten_debris"), fluid(10, "forge:molten_gold")], "forge:molten_netherite", 10, 1000))

    # ancient debris melts plainly: one debris, one ingot's worth
    debris = "tconstruct/recipes/smeltery/melting/metal/molten_debris"
    for form, tag, time in (("ore", "forge:ores/netherite_scrap", 143), ("scrap", "forge:ingots/netherite_scrap", 71)):
        assert f"data/{debris}/{form}.json" in jar.namelist()
        dump(PACK_DATA / f"{debris}/{form}.json", {"type": "tconstruct:melting", "ingredient": {"tag": tag},
                                                  "result": fluid(90, "tconstruct:molten_debris"), "temperature": 1000, "time": time})


def cooler(jar):
    """Lowers the heat of every other stock recipe for the metals in MAX_HEAT. Files written above are left alone."""
    n = 0
    for path in jar.namelist():
        if not (path.startswith("data/tconstruct/recipes/") and path.endswith(".json")):
            continue
        target = PACK_DATA / path[len("data/"):]
        text = jar.read(path).decode()
        if "temperature" not in text or not any(m in text for m in MAX_HEAT):
            continue
        data = json.loads(text)
        changed = False
        for one in [data] + [r["recipe"] for r in data.get("recipes", [])]:
            fluids = [one.get("fluid"), one.get("result")]
            for f in fluids:
                if not isinstance(f, dict):
                    continue
                key = (f.get("tag") or f.get("fluid") or "").split(":")[-1]
                if key in MAX_HEAT and one.get("temperature", 0) > MAX_HEAT[key]:
                    one["temperature"] = MAX_HEAT[key]
                    changed = True
        if changed and not (path.startswith("data/tconstruct/recipes/smeltery/alloys/") or "/molten_debris/" in path):
            dump(target, data)
            n += 1
    return n


def main():
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    jar = zipfile.ZipFile(sys.argv[1])
    materials(jar)
    modifiers(jar)
    smeltery(jar)
    print("ladder Tinkers data written;", cooler(jar), "stock recipes lowered in heat")


if __name__ == "__main__":
    main()
