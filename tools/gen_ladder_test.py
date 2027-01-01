#!/usr/bin/env python3
"""TEST BRANCH ONLY: Tinkers materials for the proposed pickaxe ladder.
  tools/gen_ladder_test.py stock     Tinkers' own head numbers, only the mining levels moved onto the ladder
  tools/gen_ladder_test.py proposed  the proposed head numbers, traits and upgrade fixes
"""
import json, os, sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
R = ROOT + "/src/main/resources/data"


def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w") as f:
        f.write(json.dumps(obj, indent=2) + "\n")


def tier(name):
    return ("btcf:ladder_" + name) if name in ("copper", "bronze", "deep_iron", "cobalt", "mithril", "manyullyn", "adamantium") else "minecraft:" + name


# material: (ladder level, stock durability, stock speed, stock attack, proposed durability, speed, attack)
LADDER = {  # level, stock (durability, speed, attack), proposed (durability, speed, attack)
    "tconstruct:flint": ("stone", 85, 3.5, 1.25, 100, 3.5, 0.5),
    "tconstruct:rock": ("stone", 130, 4.0, 1.0, 100, 3.5, 0.5),
    "tconstruct:copper": ("copper", 210, 5.0, 0.5, 180, 4.25, 0.75),
    "tconstruct:bronze": ("bronze", 760, 6.5, 2.25, 270, 4.75, 1.0),
    "tconstruct:iron": ("iron", 250, 6.0, 2.0, 360, 5.5, 1.25),
    "btcf:ladder_deep_iron": ("deep_iron", 300, 6.0, 2.25, 470, 6.0, 1.5),
    "tconstruct:steel": ("diamond", 775, 6.0, 2.75, 620, 6.75, 1.75),
    "tconstruct:cobalt": ("cobalt", 800, 6.5, 2.25, 760, 7.0, 2.1),
    "btcf:ladder_mithril": ("mithril", 900, 7.0, 2.75, 900, 8.0, 2.3),
    "tconstruct:manyullyn": ("manyullyn", 1250, 6.5, 3.5, 1100, 10.0, 2.5),
    "btcf:ladder_netherite": ("netherite", 1300, 8.0, 3.5, 1350, 10.75, 2.7),
    "btcf:ladder_adamantium": ("adamantium", 1500, 9.0, 4.0, 1600, 11.5, 3.0),
}
# Every other head: never above the step already needed to make it. Numbers stay Tinkers' own in "stock" mode.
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
# In "proposed" mode the side metals stay below the ladder metal of their level so they never beat the next step.
SIDE_CAP = {"stone": (100, 3.5, 0.5), "gold": (100, 3.5, 0.5), "copper": (170, 4.0, 0.75), "iron": (350, 5.25, 1.25),
            "deep_iron": (450, 5.75, 1.5), "diamond": (600, 6.5, 1.75), "cobalt": (740, 7.0, 2.1), "manyullyn": (1050, 9.0, 2.5)}
NEW_TRAITS = {"ladder_deep_iron": "stoneshield", "ladder_mithril": "momentum", "ladder_netherite": "worldbound", "ladder_adamantium": "reinforced"}
# Proposed only: stoneshield does not work on BTCF's stone, so deep iron takes reinforced; dwarven (copper) adds up to +11 speed.
PROPOSED_TRAITS = {"ladder_deep_iron": "reinforced"}
UPGRADES = ("diamond", "emerald", "netherite")


def fixes(mode):
    """Proposed only. Data overrides: upgrades stop raising the mining level, copper loses dwarven, maintained is cut to a twelfth."""
    # Tinkers' own files, unpacked from its jar into the gitignored work/ folder (never committed)
    base = ROOT + "/work/scan/tconstruct/data/tconstruct/tinkering/modifiers/"
    if mode == "proposed" and not os.path.exists(base + "maintained.json"):
        sys.exit("unpack the Tinkers' jar into work/scan/tconstruct first")
    copper = f"{R}/tconstruct/tinkering/materials/traits/copper.json"
    out = [f"{R}/tconstruct/tinkering/modifiers/{m}.json" for m in UPGRADES + ("maintained",)] + [copper]
    for p in out:
        if os.path.exists(p):
            os.remove(p)
    if mode != "proposed":
        return
    for m in UPGRADES:
        o = json.load(open(base + m + ".json"))
        o["modules"] = [x for x in o["modules"] if x.get("type") != "tconstruct:set_stat"]
        w(f"{R}/tconstruct/tinkering/modifiers/{m}.json", o)
    o = json.load(open(base + "maintained.json"))
    for module in o["modules"]:
        module["formula"] = [0.5 if x == 6.0 else x for x in module.get("formula", [])] or module.get("formula")
    w(f"{R}/tconstruct/tinkering/modifiers/maintained.json", o)
    w(copper, {"default": [{"name": "tconstruct:experienced", "level": 1}]})


def main(mode):
    mats = {}
    for m, (lvl, d, s, a, pd, ps, pa) in LADDER.items():
        mats[m] = (lvl, pd, ps, pa) if mode == "proposed" else (lvl, d, s, a)
    for m, (lvl, d, s, a) in OTHERS.items():
        if mode == "proposed":
            cap = SIDE_CAP[lvl]
            d, s, a = min(d, cap[0]), min(s, cap[1]), min(a, cap[2])
        mats["tconstruct:" + m] = (lvl, d, s, a)
    for m, (lvl, d, s, a) in mats.items():
        ns, name = m.split(":")
        head = {"durability": d, "mining_speed": s, "melee_attack": a, "mining_tier": tier(lvl) if lvl != "gold" else "minecraft:gold"}
        stats = {"tconstruct:head": head}
        if ns == "btcf":
            stats["tconstruct:handle"] = {"durability": 0.1, "mining_speed": 0.05, "melee_speed": 0.0, "melee_damage": 0.0}
            stats["tconstruct:binding"] = {}
        w(f"{R}/{ns}/tinkering/materials/stats/{name}.json", {"stats": stats})
    fixes(mode)
    traits = dict(NEW_TRAITS, **(PROPOSED_TRAITS if mode == "proposed" else {}))
    for i, (name, trait) in enumerate(traits.items()):
        w(f"{R}/btcf/tinkering/materials/definition/{name}.json", {"craftable": False, "hidden": False, "sortOrder": 50 + i, "tier": 3})
        w(f"{R}/btcf/tinkering/materials/traits/{name}.json", {"default": [{"name": "tconstruct:" + trait, "level": 1}]})
    # netherite has a Tinkers molten fluid already, so its casting can be wired here (the other three need a new fluid)
    w(f"{R}/btcf_tinkers/recipes/ladder/netherite_casting.json",
      {"type": "tconstruct:material_fluid", "fluid": {"amount": 90, "tag": "forge:molten_netherite"}, "output": "btcf:ladder_netherite", "temperature": 1000})


main(sys.argv[1] if len(sys.argv) > 1 else "proposed")
