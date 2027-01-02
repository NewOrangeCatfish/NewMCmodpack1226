#!/usr/bin/env python3
"""The pickaxe ladder's player hints: one advancement per pickaxe, and the words for it and for the ore tooltips.

Usage (repo root):
  python3 -I tools/gen_ladder_hints.py            write everything
  python3 -I tools/gen_ladder_hints.py --check    fail if the committed files differ from a fresh run

Outputs: src/main/resources/btcf_techtree_tinkers_ladder/   a data pack loaded only with Tinkers' Construct (TechTreePack),
             on top of btcf_techtree_tinkers: nine new pickaxe advancements (data/btcf_ladder) and three BTW ones
             (stone, iron, and diamond, which is now steel) rewritten to name the next ore.
         src/main/resources/assets/btcf/lang/en_us.json   only keys starting advancements.btcf_ladder. and tooltip.btcf.ladder.
Run tools/gen_advancement_layout.py afterwards (it places the new nodes).
"""
import json
import pathlib
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
PACK = ROOT / "src/main/resources/btcf_techtree_tinkers_ladder"
LANG = ROOT / "src/main/resources/assets/btcf/lang/en_us.json"

PICKS = ["tconstruct:pickaxe", "tconstruct:pickadze", "tconstruct:sledge_hammer", "tconstruct:vein_hammer"]

# One row per rung: (advancement id, tool tier, head material, pickaxe name, title, what to do next).
# A title of None keeps BTW's title (the three rewritten BTW advancements).
RUNGS = [
    ("btcf:getting_started/craft_stone_pickaxe", None, "tconstruct:flint", "a flint or stone pickaxe", None,
     "Obtain a flint or stone pickaxe. Next: copper ore."),
    ("btcf_ladder:getting_started/copper_pickaxe", "btcf:ladder_copper", "tconstruct:copper", "a copper pickaxe",
     "Penny Pick", "Obtain a copper pickaxe. Next: tin ore."),
    ("btcf_ladder:getting_started/bronze_pickaxe", "btcf:ladder_bronze", "tconstruct:bronze", "a bronze pickaxe",
     "Bronze Age", "Obtain a bronze pickaxe. Next: iron ore, down in the deepslate."),
    ("btcf:iron_age/craft_iron_pickaxe", "minecraft:iron", "tconstruct:iron", "an iron pickaxe", None,
     "Obtain an iron pickaxe. Next: deep iron ore, in the lower deepslate."),
    ("btcf_ladder:iron_age/deep_iron_pickaxe", "btcf:ladder_deep_iron", "btcf:deep_iron", "a deep iron pickaxe",
     "Deeper Metal", "Obtain a deep iron pickaxe. Next: manganese ore, in the deepest rock."),
    ("btcf:iron_age/craft_diamond_pickaxe", "minecraft:diamond", "tconstruct:steel", "a steel pickaxe", None,
     "Obtain a steel pickaxe. Next: cobalt ore, in the Nether."),
    ("btcf_ladder:iron_age/cobalt_pickaxe", "btcf:ladder_cobalt", "tconstruct:cobalt", "a cobalt pickaxe",
     "Feeling Blue", "Obtain a cobalt pickaxe. Next: mithril ore, beside the manganese."),
    ("btcf_ladder:iron_age/mithril_pickaxe", "btcf:ladder_mithril", "btcf:mithril", "a mithril pickaxe",
     "Light as Air", "Obtain a mithril pickaxe. Next: ardite ore, in the Nether."),
    ("btcf_ladder:iron_age/manyullyn_pickaxe", "btcf:ladder_manyullyn", "tconstruct:manyullyn", "a manyullyn pickaxe",
     "Purple Patch", "Obtain a manyullyn pickaxe. Next: ancient debris."),
    ("btcf_ladder:iron_age/netherite_pickaxe", "minecraft:netherite", "btcf:netherite", "a netherite pickaxe",
     "Fireproof", "Obtain a netherite pickaxe. Next: adamantium ore, deep in the Nether."),
    ("btcf_ladder:iron_age/adamantium_pickaxe", "btcf:ladder_adamantium", "btcf:adamantium", "an adamantium pickaxe",
     "Hardest There Is", "Obtain an adamantium pickaxe. Next: its head makes the soulforged pickaxe."),
    ("btcf_ladder:end_game/soulforged_pickaxe", "btcf:soulforged_steel", None, "a soulforged steel pickaxe",
     "Top of the Ladder", "Obtain the soulforged pickaxe. No pickaxe is better."),
]

# The rewritten BTW advancements keep BTW's parent, items and title; the steel one hangs under the deep iron pickaxe.
BTW = {
    "btcf:getting_started/craft_stone_pickaxe": {
        "parent": "btcf:getting_started/make_work_stump", "item": "minecraft:stone_pickaxe",
        "title": "getting_started.craft_stone_pickaxe", "requires": ["btcf:getting_started/make_work_stump"]},
    "btcf:iron_age/craft_iron_pickaxe": {
        "parent": "btcf:iron_age/iron_age", "item": "minecraft:iron_pickaxe",
        "title": "iron_age.craft_iron_pickaxe",
        "requires": ["btcf_ladder:getting_started/bronze_pickaxe", "btcf:iron_age/iron_age"]},
    "btcf:iron_age/craft_diamond_pickaxe": {
        "parent": "btcf_ladder:iron_age/deep_iron_pickaxe", "item": "minecraft:diamond_pickaxe",
        "title": "iron_age.craft_diamond_pickaxe", "requires": ["btcf_ladder:iron_age/deep_iron_pickaxe"]},
}
# The soulforged pickaxe is BTW's own item; it starts the top rung's branch in the End Game tab.
SOULFORGED_ITEM = "btcf:steel_pickaxe"
SOULFORGED_PARENT = "btcf:end_game/craft_steel"


def icon(material):
    if material is None:
        return {"item": SOULFORGED_ITEM}
    return {"item": "tconstruct:pickaxe",
            "nbt": '{tic_materials:["%s","tconstruct:wood","tconstruct:wood"]}' % material}


def advancements():
    out, lang = {}, {}
    previous = None
    for number, (aid, tier, material, name, title, text) in enumerate(RUNGS, 1):
        ns, path = aid.split(":")
        short = path.split("/")[1]
        lang[f"tooltip.btcf.ladder.{number}"] = f"Needs {name}"
        lang[f"advancements.btcf_ladder.{short}.description"] = text
        conditions = {"items": list(PICKS)}
        if aid in BTW:
            b = BTW[aid]
            parent, title_key, requires = b["parent"], f"advancements.btcf.{b['title']}.title", b["requires"]
            conditions["items"].insert(0, b["item"])
        else:
            lang[f"advancements.btcf_ladder.{short}.title"] = title
            title_key = f"advancements.btcf_ladder.{short}.title"
            parent, requires = previous, [previous]
            if number == 2:
                requires = []  # the stone pickaxe advancement waits for a work stump, which needs a bronze or iron chisel
            if material is None:
                conditions["items"].insert(0, SOULFORGED_ITEM)
                parent = SOULFORGED_PARENT
        conditions["requires"] = requires
        if tier:
            conditions["min_tier"] = tier
        if not requires:
            del conditions["requires"]
        out[aid] = {
            "parent": parent,
            "display": {"icon": icon(material), "title": {"translate": title_key},
                        "description": {"translate": f"advancements.btcf_ladder.{short}.description"},
                        "frame": "goal" if number in (6, 12) else "task",
                        "show_toast": True, "announce_to_chat": True, "hidden": False},
            "criteria": {"unlock": {"trigger": "btcf:item_obtained", "conditions": conditions}},
            "requirements": [["unlock"]]}
        previous = aid
    return out, lang


OWNED = ("advancements.btcf_ladder.", "tooltip.btcf.ladder.")


def merged_lang(mine):
    """The lang file is shared: keep every key that is not ours where it is and update ours in place. New keys go before the
    Nightmare block, which tools/gen_nightmare_advancements.py --check wants to find at the end."""
    old = json.loads(LANG.read_text())
    new = {k: v for k, v in mine.items() if k not in old}
    merged = {}
    for k, v in old.items():
        if new and k.startswith("advancements.btcf_nightmare."):
            merged.update(new)
            new = {}
        if not k.startswith(OWNED) or k in mine:
            merged[k] = mine.get(k, v)
    merged.update(new)
    indent = 2 if LANG.read_text().split("\n")[1].startswith('  "') else 1
    return json.dumps(merged, indent=indent, ensure_ascii=False) + "\n"


def files():
    advs, lang = advancements()
    out = {PACK / "pack.mcmeta": json.dumps({"pack": {
        "pack_format": 15, "description": "Better Than Catfish: the pickaxe ladder's advancements (Tinkers' Construct)."}},
        indent=1) + "\n"}
    for aid, adv in advs.items():
        ns, path = aid.split(":")
        out[PACK / "data" / ns / "advancements" / (path + ".json")] = json.dumps(adv, indent=1) + "\n"
    out[LANG] = merged_lang(lang)
    return out


def main():
    out = files()
    if "--check" in sys.argv:
        bad = [str(p) for p, t in out.items() if not p.exists() or p.read_text() != t]
        bad += ["extra " + str(p) for p in PACK.rglob("*") if p.is_file() and p not in out]
        if bad:
            print("STALE:", bad[:5])
            sys.exit(1)
        print("CHECK OK: %d generated files are current" % len(out))
        return
    for p in list(PACK.rglob("*.json")):
        p.unlink()
    for p, t in out.items():
        p.parent.mkdir(parents=True, exist_ok=True)
        p.write_text(t)
    print("wrote %d files" % len(out))


if __name__ == "__main__":
    main()
