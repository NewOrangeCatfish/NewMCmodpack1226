#!/usr/bin/env python3
"""Writes data/btcf/btcf_trades/merchant.json: the Nightmare Merchant's trades.

Rules (read from Nightmare Mode 1.1.6, MIT, util/NMInitializer.addNightmareVillagerTrades): villager level 1 to 4 trade
tables with "buy" (the villager buys from the player for emeralds) and "sell" rows; level-up trades hand over a rare item.
Items our port does not have yet are left out. Run: python3 -I tools/gen_nightmare_merchant.py [--check]
"""
import json, os, sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src", "main", "resources", "data", "btcf", "btcf_trades", "merchant.json")


def stack(item, lo, hi=None):
    return {"item": item, "min": lo, "max": lo if hi is None else hi}


def buy(tid, level, item, lo, hi, weight=1.0, emeralds=(1, 1), level_up=False, mandatory=False):
    return {"id": tid, "level": level, "weight": weight, "mandatory": mandatory, "default": False, "level_up": level_up,
            "mode": "villager_buys", "input": stack(item, lo, hi), "output": stack("minecraft:emerald", *emeralds)}


def sell(tid, level, item, lo, hi, weight=1.0, emeralds=(1, 1)):
    return {"id": tid, "level": level, "weight": weight, "mandatory": False, "default": False, "level_up": False,
            "mode": "villager_sells", "input": stack("minecraft:emerald", *emeralds), "output": stack(item, lo, hi)}


def scroll(tid, level, material, lo, hi, enchantment, weight=1.0):
    """Paper plus a Nightmare drop converts into an arcane scroll."""
    out = stack("btcf:arcane_scroll", 1)
    out["enchantment"] = "minecraft:" + enchantment
    return {"id": tid, "level": level, "weight": weight, "mandatory": False, "default": False, "level_up": False,
            "mode": "convert", "input": stack("minecraft:paper", 1), "input2": stack(material, lo, hi), "output": out}


def one_of(tid, *variants):
    """A mandatory level 5 trade: one of the variants, picked when the Merchant reaches level 5."""
    return {"id": tid, "level": 5, "weight": 1.0, "mandatory": True, "default": False, "level_up": False,
            "mode": "variants", "variants": list(variants)}


def rare(item, lo=1, hi=None):
    return sell("level_5_" + item.split(":")[1], 5, item, lo, lo if hi is None else hi)


def healing_splash():
    """The source hands over 64 splash potions of Healing II in one stack; the owner chose one (they do not stack here)."""
    trade = sell("level_5_healing_splash", 5, "minecraft:splash_potion", 1, 1)
    trade["output"]["potion"] = "minecraft:strong_healing"
    return trade


def healing_buy():
    """The Merchant buys Potions of Healing II; the source asks for one or two in one stack, they do not stack here."""
    trade = buy("healing_potion", 2, "minecraft:potion", 1, 1)
    trade["input"]["potion"] = "minecraft:strong_healing"
    return trade


NM = lambda n: "btcf:nm_" + n

TRADES = [
    buy("rotten_flesh", 1, "minecraft:rotten_flesh", 8, 16, 0.3),
    buy("black_dye", 1, "minecraft:ink_sac", 12, 18, 0.3),  # 1.6.4 black dye is the ink sac
    buy("magic_feather", 1, NM("magic_feather"), 1, 2, 0.3),
    buy("ender_pearl", 1, "minecraft:ender_pearl", 1, 1),
    buy("fire_rod", 1, NM("hell_fire_rod"), 1, 3, 0.5),
    buy("blood_milk", 1, NM("blood_milk"), 1, 1, 0.2),
    buy("decayed_flesh", 2, NM("decayed_flesh"), 4, 6),
    buy("silver_lump", 2, NM("silver_lump"), 2, 3),
    sell("dung_apple", 2, NM("dung_apple"), 1, 1, 0.3),
    buy("creeper_tear", 2, NM("creeper_tear"), 1, 1),
    buy("shadow_rod", 2, NM("shadow_rod"), 1, 2),
    sell("blaze_rod", 3, "minecraft:blaze_rod", 2, 4),
    sell("name_tag", 3, "minecraft:name_tag", 2, 4),
    buy("spider_fangs", 3, NM("spider_fangs"), 2, 4),
    buy("ghast_tentacle", 3, NM("ghast_tentacle"), 1, 2),
    buy("sulfur", 3, NM("sulfur"), 3, 6),
    buy("charred_flesh", 3, NM("charred_flesh"), 1, 2),
    sell("magma_cream", 3, "minecraft:magma_cream", 6, 8),
    buy("speed_coil", 3, NM("speed_coil"), 1, 1, 0.5),
    buy("withered_bone", 3, NM("withered_bone"), 1, 2),
    sell("ghast_tear", 4, "minecraft:ghast_tear", 4, 6),
    buy("water_rod", 4, NM("water_rod"), 1, 2),
    buy("void_sack", 4, NM("void_sack"), 1, 3),
    buy("elemental_rod", 4, NM("elemental_rod"), 1, 1, 0.6),
    buy("void_membrane", 4, NM("void_membrane"), 1, 1),
    buy("creeper_chop", 4, NM("creeper_chop"), 1, 1),
    buy("darksun_fragment", 4, NM("darksun_fragment"), 1, 1),
    buy("eye_of_ender", 4, "minecraft:ender_eye", 1, 1),
    scroll("scroll_power", 1, NM("blood_orb"), 16, 24, "power"),
    scroll("scroll_infinity", 2, NM("darksun_fragment"), 4, 8, "infinity", 0.7),
    scroll("scroll_blast", 2, NM("darksun_fragment"), 1, 2, "blast_protection", 0.55),
    scroll("scroll_sharpness", 3, NM("darksun_fragment"), 4, 8, "sharpness", 0.55),
    sell("soul_flux", 2, "btcf:soul_flux", 4, 8),
    healing_buy(),
    buy("creeper_tear_4", 4, NM("creeper_tear"), 1, 1, 0.2),
    sell("blood_bones_3", 3, NM("blood_bones"), 1, 1, 0.02),
    sell("blood_bones_4", 4, NM("blood_bones"), 1, 1, 1.2),
    # level 5: one of each group. Left out: the fire, portal, end portal and powered axle blocks, which have no 1.20 item.
    # Still water and still lava are sold as buckets.
    one_of("level_5_goods", rare("minecraft:ender_pearl", 32, 64), rare(NM("rifle")), rare(NM("rpg")), healing_splash()),
    {**rare(NM("time_bottle")), "mandatory": True},
    one_of("level_5_fluids", rare("minecraft:water_bucket"), rare("minecraft:lava_bucket")),
    one_of("level_5_world", rare("minecraft:bedrock"), rare("minecraft:end_portal_frame", 12)),
    one_of("level_5_relics", rare("minecraft:spawner"), rare("minecraft:dragon_egg"), rare("minecraft:crafting_table")),
    # level-up trades: the villager asks for one rare item before it learns more
    buy("level_up_dragon_egg", 1, "minecraft:dragon_egg", 1, 1, level_up=True),
    buy("level_up_void_membrane", 2, NM("void_membrane"), 3, 3, level_up=True),
    buy("level_up_darksun", 3, NM("darksun_fragment"), 16, 16, level_up=True),
    buy("level_up_blood_star", 4, NM("star_of_the_blood_god"), 1, 1, level_up=True),
]


def build():
    return {"_comment": "Generated by tools/gen_nightmare_merchant.py (rules from Nightmare Mode 1.1.6, MIT). Do not edit by hand.",
            "profession": "merchant", "caste": "nightmare", "trades": TRADES}


if __name__ == "__main__":
    text = json.dumps(build(), indent=1) + "\n"
    if "--check" in sys.argv:
        ok = os.path.exists(OUT) and open(OUT).read() == text
        print("nightmare merchant trades are up to date" if ok else "nightmare merchant trades are STALE")
        sys.exit(0 if ok else 1)
    with open(OUT, "w") as f:
        f.write(text)
    print("wrote", OUT, len(TRADES), "trades")
