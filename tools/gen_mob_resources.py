#!/usr/bin/env python3
"""Generate the Forge resource data of the mob and villager port from data/trades.json and data/mobs.json.

Run from the repo root:  python3 -I tools/gen_mob_resources.py
Writes (own format, facts extracted from BTW CE 3.1.1, CC BY 4.0, see CREDITS.md):
  src/main/resources/data/btcf/btcf_trades/<profession>.json   villager trades (one file per profession)
  src/main/resources/data/btcf/btcf_mob_drops/<mob>.json      drop rules that replace vanilla drops
  src/main/resources/btcf_data/mob_attributes.json             attribute base values for vanilla mobs

Id rules: a BTW item or block becomes btcf:<snake_case of the BTW field name> (the blocks and items port
must register under the same names; trades with an id that is not registered are skipped at run time).
A Yarn 1.6.4 vanilla name becomes a 1.20.1 id through the tables below. A name that is in neither table
makes this script fail, so nothing is dropped silently.
"""
import json
import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "src", "main", "resources")

WOOD_TYPES = ["oak", "spruce", "birch", "jungle", "blood_wood"]
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__))))
from recipes.idmap import OVERRIDES as ID_OVERRIDES  # BTW name#meta -> registry id, shared with the recipe generator

DYE_COLORS = ["black", "red", "green", "brown", "blue", "purple", "cyan", "light_gray", "gray", "pink", "lime",
              "yellow", "light_blue", "magenta", "orange", "white"]
WOOL_COLORS = ["white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
               "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"]
# 1.6.4 item name (Yarn constant, lower case) -> 1.20.1 item id. Names that are the same are listed too, so a typo fails.
VANILLA = {
    "anvil_block": "anvil", "apple": "apple", "arrow": "arrow", "blaze_powder": "blaze_powder", "bow": "bow",
    "bread": "bread", "brewing_stand": "brewing_stand", "cactus": "cactus", "cake": "cake",
    "chain_boots": "chainmail_boots", "chain_chestplate": "chainmail_chestplate",
    "chain_helmet": "chainmail_helmet", "chain_leggings": "chainmail_leggings", "chicken": "chicken",
    "cookie": "cookie", "diamond": "diamond", "diamond_axe": "diamond_axe", "diamond_boots": "diamond_boots",
    "diamond_chestplate": "diamond_chestplate", "diamond_helmet": "diamond_helmet", "diamond_hoe": "diamond_hoe",
    "diamond_leggings": "diamond_leggings", "diamond_pickaxe": "diamond_pickaxe",
    "diamond_shovel": "diamond_shovel", "diamond_sword": "diamond_sword", "egg": "egg", "emerald": "emerald",
    "enchanted_book": "enchanted_book", "enchanting_table": "enchanting_table", "ender_pearl": "ender_pearl",
    "eye_of_ender": "ender_eye", "feather": "feather", "fermented_spider_eye": "fermented_spider_eye",
    "fish": "cod", "fishing_rod": "fishing_rod", "flint_and_steel": "flint_and_steel",
    "ghast_tear": "ghast_tear", "glass_bottle": "glass_bottle", "glass_pane": "glass_pane",
    "glowstone": "glowstone_dust", "gold_nugget": "gold_nugget", "iron_axe": "iron_axe",
    "iron_boots": "iron_boots", "iron_chestplate": "iron_chestplate", "iron_helmet": "iron_helmet",
    "iron_hoe": "iron_hoe", "iron_ingot": "iron_ingot", "iron_leggings": "iron_leggings",
    "iron_pickaxe": "iron_pickaxe", "iron_shovel": "iron_shovel", "iron_sword": "iron_sword", "lead": "lead",
    "leather": "leather", "magma_cream": "magma_cream", "meat": "beef", "melon": "melon_slice",
    "milk_bucket": "milk_bucket", "mossy_cobblestone": "mossy_cobblestone", "mycelium": "mycelium",
    "name_tag": "name_tag", "nether_star": "nether_star", "nether_wart": "nether_wart", "painting": "painting",
    "paper": "paper", "piston": "piston", "porkchop": "porkchop", "potato": "potato",
    "pumpkin_pie": "pumpkin_pie", "redstone": "redstone", "saddle": "saddle", "shears": "shears",
    "spider_eye": "spider_eye", "string": "string", "sugar": "sugar", "writable_book": "writable_book",
    # more names used by the drop rules
    "blaze_rod": "blaze_rod", "bone": "bone", "cooked_porkchop": "cooked_porkchop", "snowball": "snowball",
    "rotten_flesh": "rotten_flesh", "slime_ball": "slime_ball", "stick": "stick", "wool": "white_wool",
    "chicken_cooked": "cooked_chicken", "steak": "cooked_beef", "fireball": "fire_charge",
}
# BTW names that are vanilla-named in 1.20.1 even though the extractor marks them non-vanilla (BTW re-registers
# them): wheat, carrot, red and brown mushroom. They stay minecraft: so ordinary mods and recipes work.
BTW_AS_VANILLA = {"wheat": "wheat", "carrot": "carrot", "brownMushroom": "brown_mushroom", "redMushroom": "red_mushroom",
                  "cactus": "cactus", "cocoaBeans": "cocoa_beans"}


def snake(name):
    s = re.sub(r"([a-z0-9])([A-Z])", r"\1_\2", name)
    return s.lower()


def mc(path):
    return "minecraft:" + path


def meta_color(meta):
    if isinstance(meta, dict):
        return WOOL_COLORS.index(meta["color"]) if meta["color"] in WOOL_COLORS else meta["meta"]
    return meta


def item_id(slot):
    """Return (item id, extra dict). Meta numbers become the 1.20.1 item that stands for them."""
    name, vanilla, meta = slot["name"], slot.get("vanilla"), slot.get("meta")
    extra = {}
    if name in BTW_AS_VANILLA:
        return mc(BTW_AS_VANILLA[name]), extra
    if vanilla is not False:
        # vanilla items, with metadata
        if name == "log":
            return mc(["oak", "spruce", "birch", "jungle"][meta or 0] + "_log"), extra
        if name == "coal":
            return mc("charcoal" if meta == 1 else "coal"), extra
        if name == "carpet":
            return mc(WOOL_COLORS[meta_color(meta)] + "_carpet"), extra
        if name == "dyes":
            c = meta_color(meta)
            return mc({0: "ink_sac", 15: "bone_meal"}[c]), extra
        if name == "skull":
            return mc({None: "skeleton_skull", 0: "skeleton_skull", 1: "wither_skeleton_skull", 2: "zombie_head",
                       3: "player_head", 4: "creeper_head", 5: "dragon_head"}[meta]), extra
        if name in VANILLA:
            return mc(VANILLA[name]), extra
        raise SystemExit("unmapped vanilla item name: %r" % (name,))
    if name == "arcaneScroll":
        extra["enchantment"] = mc(slot["enchantment"])
        return "btcf:arcane_scroll", extra
    if name in ("candle", "woolKnit"):
        # registry ids are <colour>_candle and <colour>_knit_wool (same names the recipe generator uses)
        # knit wool is numbered in dye order, candles in block colour order (see tools/recipes/idmap.py)
        palette = DYE_COLORS if name == "woolKnit" else WOOL_COLORS
        colour = meta["color"] if isinstance(meta, dict) and meta.get("color") in WOOL_COLORS else palette[meta_color(meta)]
        return "btcf:" + colour + ("_candle" if name == "candle" else "_knit_wool"), extra
    if name == "bark" and isinstance(meta, int) and 0 <= meta < len(WOOD_TYPES):
        return "btcf:" + WOOD_TYPES[meta] + "_bark", extra
    if name in ID_OVERRIDES or "%s#%s" % (name, meta) in ID_OVERRIDES:
        return ID_OVERRIDES.get("%s#%s" % (name, meta)) or ID_OVERRIDES[name], extra
    if name in ("aestheticOpaque", "aestheticVegetation", "bark"):
        extra["btw_meta"] = meta
        return "btcf:" + snake(name), extra
    return "btcf:" + snake(name), extra


def stack(slot):
    if not slot:
        return None
    iid, extra = item_id(slot)
    d = {"item": iid, "min": slot["min"], "max": slot["max"]}
    d.update(extra)
    return d


def halve(s):
    """Grind cut (owner 2026-12-20): every trade input (and the arcane scroll cost) is half of BTW's, rounded up, at least 1."""
    if s is None:
        return s
    s = dict(s)
    for k in ("min", "max"):
        s[k] = max(1, (s[k] + 1) // 2)
    return s


def convert_trade(t):
    out = {
        "id": t["name"].split(":")[-1],
        "level": t["level"],
        "weight": t["weight"],
        "mandatory": t.get("mandatory", False),
        "default": t.get("default", False),
        "level_up": t.get("level_up_trade", False),
        "mode": t["mode"],
    }
    if t["mode"] == "variants":
        out["variants"] = [convert_trade(v) for v in t["variants"]]
        return out
    inp, inp2, outp = t.get("villager_input"), t.get("villager_input2"), t.get("villager_output")
    if t["mode"] == "enchant":
        # input is the tool or armor itself; the result is that item, enchanted at 10 to 19 level equivalent.
        base = {"item": mc(VANILLA[inp["name"]]) if inp["name"] in VANILLA else None, "min": 1, "max": 1}
        if base["item"] is None:
            raise SystemExit("unmapped enchant item %r" % inp["name"])
        out["input"] = base
        out["input2"] = halve(stack(inp2))
        out["output"] = {"item": base["item"], "min": 1, "max": 1, "enchant_random": [10, 19]}
        return out
    out["input"] = halve(stack(inp))
    if inp2:
        out["input2"] = halve(stack(inp2))
    out["output"] = stack(outp)
    if t.get("effect"):
        out["effect"] = True
    return out


# Nightmare Mode 1.1.6 (elmi2305, MIT) util/NMInitializer: trades it adds to BTW professions (only while Nightmare is on).
# buy("nmlibrarian0", level 1, knitting needles x1, for 2 to 3 emeralds)
NIGHTMARE_TRADES = {"librarian": [{
    "id": "nm_buy_knitting_needles", "level": 1, "weight": 1.0, "mandatory": False, "default": False, "level_up": False,
    "mode": "villager_buys", "input": {"item": "btcf:nm_knitting_needles", "min": 1, "max": 1},
    "output": {"item": "minecraft:emerald", "min": 2, "max": 3}}]}


def gen_trades():
    t = json.load(open(os.path.join(ROOT, "data", "trades.json")))
    d = os.path.join(RES, "data", "btcf", "btcf_trades")
    os.makedirs(d, exist_ok=True)
    by_prof = {}
    for tr in t["trades"]:
        by_prof.setdefault(tr["profession"], []).append(convert_trade(tr))
    caste = {}
    for cid, c in t["system"]["castes"].items():
        for p in c["professions"]:
            caste[p] = c["name"]
    for prof, trades in by_prof.items():
        doc = {"_comment": "Generated by tools/gen_mob_resources.py from data/trades.json (BTW CE 3.1.1, CC BY 4.0). Do not edit by hand.",
               "profession": prof, "caste": caste[prof], "trades": trades}
        if prof in NIGHTMARE_TRADES:
            doc["nightmare_trades"] = NIGHTMARE_TRADES[prof]
        with open(os.path.join(d, prof + ".json"), "w") as f:
            json.dump(doc, f, indent=1)
            f.write("\n")
    return {p: len(v) for p, v in by_prof.items()}


# ---------------------------------------------------------------- mob attributes
MOB_TYPES = {
    "CreeperEntity": "creeper", "SkeletonEntity": "skeleton", "SpiderEntity": "spider", "GiantEntity": "giant",
    "ZombieEntity": "zombie", "SlimeEntity": "slime", "GhastEntity": "ghast",
    "ZombiePigmanEntity": "zombified_piglin", "EndermanEntity": "enderman", "SilverfishEntity": "silverfish",
    "BlazeEntity": "blaze", "MagmaCubeEntity": "magma_cube", "EnderDragonEntity": "ender_dragon",
    "WitherEntity": "wither", "BatEntity": "bat", "WitchEntity": "witch", "PigEntity": "pig",
    "SheepEntity": "sheep", "CowEntity": "cow", "ChickenEntity": "chicken", "WolfEntity": "wolf",
    "MooshroomEntity": "mooshroom", "SnowGolemEntity": "snow_golem", "OcelotEntity": "ocelot",
    "IronGolemEntity": "iron_golem", "VillagerEntity": "villager",
    "BTWSquidEntity": "squid", "BTWCaveSpiderEntity": "cave_spider",  # BTW replaces these two, we change the vanilla ones
}
# 1.6.4 movement speeds of these mobs are on another scale in 1.20.1 (spider 0.8 vs 0.3 and so on) or are
# shared with a mob that 1.20.1 splits up, so the speed is not copied (inferred, not verifiable in the jar).
SPEED_SKIP = {"SpiderEntity", "SilverfishEntity", "BlazeEntity", "ZombiePigmanEntity", "MagmaCubeEntity",
              "EndermanEntity", "BatEntity", "VillagerEntity"}
ATTR = {"max_health": "minecraft:generic.max_health", "movement_speed": "minecraft:generic.movement_speed",
        "attack_damage": "minecraft:generic.attack_damage"}
NUM = re.compile(r"^-?[0-9]+(\.[0-9]+)?F?$")


def gen_attributes():
    m = json.load(open(os.path.join(ROOT, "data", "mobs.json")))
    out = {}
    skipped = []
    for k, mob in m["mobs"].items():
        if k not in MOB_TYPES:
            continue
        for a in mob.get("attributes_set", []):
            name, val = a["attribute"], a["base_value"]
            if name not in ATTR:
                skipped.append((k, name, val, "no 1.20.1 attribute used"))
                continue
            if not NUM.match(val):
                skipped.append((k, name, val, "expression"))
                continue
            if name == "movement_speed" and k in SPEED_SKIP:
                skipped.append((k, name, val, "speed scale differs"))
                continue
            out.setdefault(mc(MOB_TYPES[k]), {})[ATTR[name]] = float(val.rstrip("F"))
    d = os.path.join(RES, "btcf_data")
    os.makedirs(d, exist_ok=True)
    with open(os.path.join(d, "mob_attributes.json"), "w") as f:
        json.dump({"_comment": "Generated by tools/gen_mob_resources.py from data/mobs.json (BTW CE 3.1.1, CC BY 4.0).",
                   "attributes": out}, f, indent=1)
        f.write("\n")
    return out, skipped


# ---------------------------------------------------------------- drops
# Hand-written from the 'drop_rules_in_words' lines of data/mobs.json (each marked (read) there).
# count = base + sum(nextInt(n + l * looting) for [n, l] in dice); chance: nextInt(bound) - mult * looting <= 0.
# hunger: how animal hunger scales the count: meat (full / half when famished / none when starving),
#         halve (full / half when famished or starving), fed (only when fully fed). None = no scaling.
def die(*d):
    return [list(x) for x in d]


def drop(item, base=0, dice=(), cooked=None, burned=None, hunger=None, chance=None, alt_looting=False, enchant=None,
         player_kill=False, always_in_nether=False):
    d = {"item": item, "base": base, "dice": [list(x) for x in dice]}
    if cooked:
        d["cooked"] = cooked
    if burned:
        d["burned"] = burned
    if hunger:
        d["hunger"] = hunger
    if chance:
        d["chance"] = {"bound": chance[0], "looting_mult": chance[1]}
    if alt_looting:
        d["or_looting_roll"] = True
    if enchant:
        d["enchantment"] = enchant
    if player_kill:
        d["player_kill_only"] = True
    if always_in_nether:
        d["always_in_nether"] = True
    return d


MEAT = "btcf:burned_meat"
DROPS = {
    "creeper": ("minecraft:creeper", ["minecraft:gunpowder"], [
        drop("btcf:nitre", 0, [(3, 0), (1, 1)]),
        drop("btcf:creeper_oysters", 1, chance=(3, 0), alt_looting=True)]),
    "skeleton": ("minecraft:skeleton", ["minecraft:bone"], [
        drop("minecraft:bone", 0, [(3, 1)])]),
    "wither_skeleton": ("minecraft:wither_skeleton", [], []),
    "spider": ("minecraft:spider", ["minecraft:spider_eye"], [
        drop("minecraft:spider_eye", 1, chance=(8, 2))]),
    "cave_spider": ("minecraft:cave_spider", ["minecraft:spider_eye"], []),
    "zombie": ("minecraft:zombie", [], []),
    "zombie_villager": ("minecraft:zombie_villager", ["minecraft:rotten_flesh"], [
        drop("btcf:raw_mystery_meat", 0, [(3, 1)])]),
    "ghast": ("minecraft:ghast", ["minecraft:ghast_tear", "minecraft:gunpowder"], [
        drop("minecraft:ghast_tear", 0, [(2, 0), (1, 1)]),
        drop("minecraft:fire_charge", 0, [(3, 0), (1, 1)])]),
    "zombified_piglin": ("minecraft:zombified_piglin", ["minecraft:rotten_flesh", "minecraft:gold_nugget"], [
        drop("minecraft:rotten_flesh", 0, [(2, 1)]),
        drop("minecraft:gold_nugget", 0, [(2, 1)], chance=(10, 0), always_in_nether=True)]),
    "enderman": ("minecraft:enderman", ["minecraft:ender_pearl"], [
        drop("minecraft:ender_pearl", 0, [(2, 1)])]),
    "silverfish": ("minecraft:silverfish", [], []),
    "blaze": ("minecraft:blaze", ["minecraft:blaze_rod"], [
        drop("minecraft:blaze_rod", 0, [(2, 1)], player_kill=False)]),
    "magma_cube": ("minecraft:magma_cube", ["minecraft:magma_cream"], []),
    "wither": ("minecraft:wither", ["minecraft:nether_star"], [drop("minecraft:nether_star", 1)]),
    "bat": ("minecraft:bat", [], [
        drop("btcf:bat_wing", 1)]),
    "pig": ("minecraft:pig", ["minecraft:porkchop", "minecraft:cooked_porkchop"], [
        drop("minecraft:porkchop", 1, [(2, 0), (1, 1)], cooked="minecraft:cooked_porkchop", burned=MEAT, hunger="meat")]),
    "cow": ("minecraft:cow", ["minecraft:beef", "minecraft:cooked_beef", "minecraft:leather"], [
        drop("minecraft:beef", 1, [(3, 0), (1, 1)], cooked="minecraft:cooked_beef", burned=MEAT, hunger="meat")]),
    "mooshroom": ("minecraft:mooshroom", ["minecraft:beef", "minecraft:cooked_beef", "minecraft:leather"], [
        drop("minecraft:beef", 1, [(3, 0), (1, 1)], cooked="minecraft:cooked_beef", burned=MEAT, hunger="meat")]),
    "sheep": ("minecraft:sheep", ["minecraft:mutton", "minecraft:cooked_mutton"], [
        drop("btcf:raw_mutton", 1, [(2, 0), (1, 1)], cooked="btcf:cooked_mutton", burned=MEAT, hunger="meat")]),
    "chicken": ("minecraft:chicken", ["minecraft:feather", "minecraft:chicken", "minecraft:cooked_chicken"], [
        drop("minecraft:feather", 1, [(3, 0), (1, 1)], hunger="meat"),
        drop("minecraft:chicken", 1, cooked="minecraft:cooked_chicken", burned=MEAT, hunger="fed")]),
    "wolf": ("minecraft:wolf", [], [
        drop("btcf:raw_wolf_chop", 1, cooked="btcf:cooked_wolf_chop", burned=MEAT)]),
    "snow_golem": ("minecraft:snow_golem", ["minecraft:snowball"], [
        drop("minecraft:snowball", 0, [(16, 0)])]),
    "iron_golem": ("minecraft:iron_golem", ["minecraft:poppy", "minecraft:iron_ingot"], [
        drop("minecraft:poppy", 0, [(3, 0)]),
        drop("minecraft:iron_ingot", 3, [(3, 0)])]),
    "villager": ("minecraft:villager", [], [
        drop("btcf:raw_mystery_meat", 1, [(3, 0), (1, 1)], cooked="btcf:cooked_mystery_meat", burned=MEAT)]),
    "btcf_villager": ("btcf:villager", [], [
        drop("btcf:raw_mystery_meat", 1, [(3, 0), (1, 1)], cooked="btcf:cooked_mystery_meat", burned=MEAT)]),
    "horse": ("minecraft:horse", ["minecraft:leather"], [
        drop("minecraft:leather", 1, [(3, 0), (1, 1)], hunger="halve"),
        drop("btcf:raw_cheval", 1, [(3, 0), (1, 1)], cooked="btcf:cooked_cheval", burned=MEAT, hunger="meat")]),
    "donkey": ("minecraft:donkey", ["minecraft:leather"], [
        drop("minecraft:leather", 1, [(3, 0), (1, 1)], hunger="halve"),
        drop("btcf:raw_cheval", 1, [(3, 0), (1, 1)], cooked="btcf:cooked_cheval", burned=MEAT, hunger="meat")]),
    "mule": ("minecraft:mule", ["minecraft:leather"], [
        drop("minecraft:leather", 1, [(3, 0), (1, 1)], hunger="halve"),
        drop("btcf:raw_cheval", 1, [(3, 0), (1, 1)], cooked="btcf:cooked_cheval", burned=MEAT, hunger="meat")]),
    "squid": ("minecraft:squid", ["minecraft:ink_sac"], [
        drop("minecraft:ink_sac", 1, [(3, 1)]),
        drop("btcf:mysterious_gland", 1, chance=(8, 1))]),
    "dire_wolf": ("btcf:dire_wolf", [], [
        drop("minecraft:rotten_flesh", 0, [(3, 1)]),
        drop("btcf:raw_liver", 1)]),
    "jungle_spider": ("btcf:jungle_spider", [], [
        drop("minecraft:fermented_spider_eye", 1, chance=(16, 2))]),
}
# Arcane scroll drops: (mob, one_in, enchantment) read from mobs.json scroll_drop. The roll fires per kill
# (inferred: the call site of checkForScrollDrop was not traced).
SCROLLS_FROM = {"CreeperEntity": "creeper", "SkeletonEntity": "skeleton", "SpiderEntity": "spider",
                "ZombieEntity": "zombie", "SlimeEntity": "slime", "GhastEntity": "ghast",
                "ZombiePigmanEntity": "zombified_piglin", "EndermanEntity": "enderman",
                "SilverfishEntity": "silverfish", "BlazeEntity": "blaze", "MagmaCubeEntity": "magma_cube",
                "BatEntity": "bat", "WitchEntity": "witch", "BTWSquidEntity": "squid"}


def gen_drops():
    m = json.load(open(os.path.join(ROOT, "data", "mobs.json")))
    scrolls = {}
    for k, mob in m["mobs"].items():
        sd = mob.get("scroll_drop")
        if sd:
            if k not in SCROLLS_FROM:
                raise SystemExit("scroll drop on %s has no mapped 1.20.1 entity" % k)
            scrolls[SCROLLS_FROM[k]] = (sd["one_in"], sd["enchantment"])
    d = os.path.join(RES, "data", "btcf", "btcf_mob_drops")
    os.makedirs(d, exist_ok=True)
    names = set(DROPS) | set(scrolls)
    for name in sorted(names):
        entity, remove, entries = DROPS.get(name, (mc(name), [], []))
        doc = {"_comment": "Generated by tools/gen_mob_resources.py. Rules are from data/mobs.json drop_rules_in_words (BTW CE 3.1.1, CC BY 4.0).",
               "entity": entity, "remove_vanilla_items": remove, "drops": entries}
        if name in scrolls:
            doc["arcane_scroll"] = {"one_in": scrolls[name][0], "enchantment": mc(scrolls[name][1])}
        with open(os.path.join(d, name + ".json"), "w") as f:
            json.dump(doc, f, indent=1)
            f.write("\n")
    return sorted(names)


def main():
    counts = gen_trades()
    attrs, skipped = gen_attributes()
    drops = gen_drops()
    print("trade entries per profession:", counts)
    print("attribute entries:", sum(len(v) for v in attrs.values()), "on", len(attrs), "mobs; skipped:", len(skipped))
    for s in skipped:
        print("  skipped", s)
    print("drop files:", len(drops))


if __name__ == "__main__":
    sys.exit(main())
