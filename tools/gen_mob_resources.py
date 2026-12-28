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
            # dye damage, not the wool colour number: 0 is the ink sac, 15 is bone meal
            c = meta["meta"] if isinstance(meta, dict) else meta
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


# Nightmare Mode 1.1.6 (elmi2305, MIT) util/NMInitializer: what it changes in the BTW professions, only while
# Nightmare is on. The numbers below are the source's; inputs are halved like BTW's (the owner's grind cut).
def _stack(spec):
    """"item" or ("item", n) or ("item", min, max); "btcf:" and "minecraft:" are written out."""
    if isinstance(spec, str):
        spec = (spec, 1, 1)
    elif len(spec) == 2:
        spec = (spec[0], spec[1], spec[1])
    return {"item": spec[0], "min": spec[1], "max": spec[2]}


def _nm(tid, level, mode, inp, out, inp2=None, w=1.0, mandatory=False, level_up=False):
    t = {"id": tid, "level": level, "weight": w, "mandatory": mandatory, "default": False, "level_up": level_up,
         "mode": mode, "input": halve(inp if isinstance(inp, dict) else _stack(inp))}
    if inp2 is not None:
        t["input2"] = halve(inp2 if isinstance(inp2, dict) else _stack(inp2))
    t["output"] = out if isinstance(out, dict) else _stack(out)
    return t


def _buy(tid, level, item, emeralds=1, **kw):
    return _nm(tid, level, "villager_buys", item, ("minecraft:emerald",) + (
        (emeralds,) if isinstance(emeralds, int) else emeralds), **kw)


def _sell(tid, level, item, emeralds=1, **kw):
    return _nm(tid, level, "villager_sells", ("minecraft:emerald", emeralds), item, **kw)


def _scroll(tid, level, enchantment, orbs, **kw):
    out = {"item": "btcf:arcane_scroll", "min": 1, "max": 1, "enchantment": "minecraft:" + enchantment}
    return _nm(tid, level, "convert", "minecraft:paper", out, inp2=("btcf:nm_blood_orb",) + orbs, **kw)


def _water():
    return {"item": "minecraft:potion", "min": 1, "max": 1, "potion": "minecraft:water"}


def _potion(item, potion):
    return {"item": item, "min": 1, "max": 1, "potion": potion}


def nightmare_trades():
    return {
        "farmer": [
            _sell("nm_sell_grass", 1, ("minecraft:grass_block", 2, 4), w=0.3),
            _nm("nm_convert_grass_seeds", 1, "convert", ("minecraft:grass", 2, 4), ("btcf:hemp_seeds", 2, 6),
                inp2=("minecraft:emerald", 1, 2), w=0.3),
            _buy("nm_buy_millstone", 2, ("btcf:millstone", 2), emeralds=2, level_up=True),
            _buy("nm_buy_shears", 2, "minecraft:shears", w=0.4),
            _buy("nm_buy_red_mushrooms", 3, ("minecraft:red_mushroom", 2, 5), w=1.2),
            _buy("nm_buy_water_bucket", 3, "minecraft:water_bucket"),
            _buy("nm_buy_chowder", 4, ("btcf:chowder", 1, 2)),
            _scroll("nm_scroll_efficiency", 5, "efficiency", (8, 16), mandatory=True),
        ],
        "librarian": [
            _buy("nm_buy_knitting_needles", 1, "btcf:nm_knitting_needles", emeralds=(2, 3)),
            _buy("nm_buy_bookshelf", 2, ("minecraft:bookshelf", 1, 2)),
            _buy("nm_buy_book", 2, ("minecraft:book", 3, 6)),
            _buy("nm_buy_repeater", 2, ("minecraft:repeater", 1, 2)),
            _buy("nm_buy_hellfire_dust", 3, ("btcf:hellfire_dust", 16, 24)),
            _nm("nm_convert_bandage", 3, "convert", ("btcf:white_wool_piece", 2, 4), ("btcf:nm_bandage", 1, 2),
                inp2=("minecraft:emerald", 1, 2)),
            _buy("nm_buy_block_dispenser", 4, ("btcf:block_dispenser", 1, 2)),
            _buy("nm_buy_buddy_block", 4, ("btcf:buddy_block", 1, 2)),
            _buy("nm_buy_detector_block", 4, ("btcf:detector_block", 1, 3)),
            _scroll("nm_scroll_blast", 4, "blast_protection", (12, 24), w=1.2),
            _sell("nm_sell_soul_flux", 4, ("btcf:soul_flux", 2, 4), w=1.2),
            _scroll("nm_scroll_power", 5, "power", (24, 32)),
            _nm("nm_convert_eye_of_ender", 5, "convert", "btcf:corpse_eye", "minecraft:ender_eye",
                inp2=("btcf:nm_blood_orb", 4, 10), mandatory=True),
        ],
        "priest": [
            _buy("nm_buy_ocular", 2, "btcf:ocular_of_ender", emeralds=2, level_up=True),
            _buy("nm_buy_nether_wart", 2, ("minecraft:nether_wart", 4, 8)),
            _buy("nm_buy_nitre", 3, ("btcf:nitre", 8, 16)),
            # The source gives the price as (10, 6); 1.6.4 returns the first number then.
            _sell("nm_sell_enchanting_table", 3, "minecraft:enchanting_table", emeralds=10, w=0.35),
            _scroll("nm_scroll_punch", 3, "punch", (8, 12), w=0.1),
            _scroll("nm_scroll_fortune", 3, "fortune", (32, 64), w=0.1),
            # Potion 16453: a splash potion of healing. The source sells two; 1.20.1 potions do not stack.
            _nm("nm_convert_healing", 3, "convert", _water(), _potion("minecraft:splash_potion", "minecraft:healing"),
                inp2=("minecraft:emerald", 1, 3)),
            _nm("nm_convert_golden_apple", 4, "convert", "minecraft:golden_apple", "minecraft:enchanted_golden_apple",
                inp2=("btcf:nm_blood_orb", 10, 18), mandatory=True),
            _nm("nm_level_up_saplings", 4, "convert", ("btcf:blood_wood_sapling", 3), "minecraft:enchanting_table",
                level_up=True),
            _scroll("nm_scroll_protection", 5, "protection", (16, 24)),
            _nm("nm_convert_dragon_egg", 5, "convert", "btcf:nm_rifle", "minecraft:dragon_egg", inp2="btcf:nm_rpg",
                mandatory=True),
        ],
        "blacksmith": [
            _buy("nm_buy_stone_pickaxe", 1, "minecraft:stone_pickaxe"),
            _sell("nm_sell_bandage", 2, ("btcf:nm_bandage", 2)),
            _buy("nm_buy_redstone", 2, ("minecraft:redstone", 32, 64), w=0.8),
            _buy("nm_buy_flint_and_steel", 2, "minecraft:flint_and_steel"),
            _nm("nm_convert_flint_blocks", 3, "convert", ("btcf:flint_block", 4, 8), "minecraft:emerald"),
            _buy("nm_buy_diamond_plate", 3, "btcf:diamond_armor_plate"),
            _scroll("nm_scroll_looting", 3, "looting", (24, 32), w=0.9),
            _sell("nm_sell_golden_apples", 3, ("minecraft:golden_apple", 8, 16)),
            _nm("nm_convert_strength", 3, "convert", _water(), _potion("minecraft:potion", "minecraft:strength"),
                inp2=("minecraft:emerald", 1, 3)),
            _scroll("nm_scroll_unbreaking", 4, "unbreaking", (12, 18)),
        ],
        "butcher": [
            _buy("nm_buy_leash", 1, ("minecraft:lead", 2, 6)),
            _buy("nm_buy_iron_sword", 2, "minecraft:iron_sword", w=0.3),
            _scroll("nm_scroll_thorns", 3, "thorns", (6, 12)),
            _scroll("nm_scroll_feather_falling", 4, "feather_falling", (24, 32), w=2.0),
        ],
    }


# BTW trades Nightmare takes away. Kept on purpose: buy_paper (the source both removes it and changes its count; the
# change is what takes effect there). The ender pearl to eye of ender trade is replaced by nm_convert_eye_of_ender.
NIGHTMARE_REMOVED = {
    "farmer": ["buy_millstone", "sell_looting_scroll", "buy_brown_mushrooms"],
    "librarian": ["sell_advanced_redstone", "sell_power_scroll", "buy_bat_wings", "convert_eyes_of_ender"],
    "priest": ["sell_fortune_scroll", "buy_vessel_of_the_dragon", "buy_infernal_enchanter"],
    "blacksmith": ["sell_unbreaking_scroll"],
    "butcher": ["sell_sharpness_scroll", "buy_leash"],
}

# New counts Nightmare gives BTW trades (NMInitializer.editExistingTrades): id -> (input, output); None = unchanged.
# Input is what the player hands over, output what the player gets.
NIGHTMARE_COUNTS = {
    "farmer": {
        "buy_loose_dirt": ((12, 24), None), "buy_logs_variant_oak": ((12, 16), None),
        "buy_logs_variant_spruce": ((8, 16), None), "buy_logs_variant_birch": ((12, 16), None),
        "buy_logs_variant_jungle": ((4, 8), None), "buy_brown_wool": ((2, 4), (2, 3)),
        "buy_bone_meal": ((6, 12), None), "buy_iron_hoe": (None, (1, 2)), "buy_sugar": ((6, 12), None),
        "buy_cocoa_beans": ((4, 8), None), "buy_hemp_seeds": ((4, 8), None), "buy_eggs": ((2, 6), None),
        "buy_glass_panes": ((16, 16), None), "buy_milk_bucket": ((1, 1), None), "sell_wheat": (None, (4, 8)),
        "sell_sugar_cane_roots": ((1, 1), (2, 3)), "buy_melons": ((2, 4), None), "buy_pumpkins": ((2, 4), None),
        "buy_shears": (None, (2, 3)), "buy_flint_and_steel": (None, (1, 2)), "buy_light_block": ((1, 2), None),
        "buy_stump_remover": ((1, 2), None),
    },
    "librarian": {
        "buy_paper": ((4, 8), None), "buy_ink": ((4, 6), None), "buy_feathers": ((4, 6), None),
        "buy_redstone_latch": ((1, 2), None), "buy_brewing_stand": (None, (4, 4)),
        "buy_nether_wart": ((4, 8), None), "buy_glowstone": ((8, 16), None), "buy_nitre": ((16, 24), None),
        "buy_spider_eyes": ((2, 4), None), "buy_witch_warts": ((1, 2), None),
        "buy_mysterious_glands": ((4, 6), None), "buy_fermented_spider_eyes": ((2, 4), None),
        "buy_ghast_tears": ((1, 2), None), "buy_magma_cream": ((1, 2), None), "buy_blaze_powder": ((2, 3), None),
        "buy_brimstone": ((4, 8), None), "buy_blood_wood_saplings": ((1, 1), None),
        "buy_nether_groth_spores": ((1, 1), None),
    },
    "priest": {
        "buy_hemp": ((3, 6), None), "buy_red_mushrooms": ((4, 6), None), "buy_cactus": ((3, 6), None),
        "buy_enchanting_table": (None, (3, 3)), "buy_mob_heads_variant_skeleton": ((2, 4), None),
        "buy_mob_heads_variant_zombie": ((2, 4), None), "buy_mob_heads_variant_creeper": ((1, 2), None),
        "buy_bone_block": ((1, 3), None), "buy_rotten_flesh_block": ((2, 4), None),
        "buy_candles_variant_black": ((2, 4), None), "buy_candles_variant_white": ((2, 4), None),
        "buy_candles_variant_red": ((2, 4), None), "buy_candles_variant_yellow": ((2, 4), None),
        "buy_candles_variant_blue": ((2, 4), None), "buy_candles_variant_green": ((2, 4), None),
        "buy_soul_urn": ((1, 2), None), "buy_canvas": ((1, 1), None),
    },
    "blacksmith": {
        "buy_coal": ((8, 12), None), "buy_birch_logs": ((8, 12), None), "buy_iron_nuggets": ((6, 10), None),
        "buy_oven": (None, (2, 2)), "buy_anvil_level_up": (None, (3, 6)), "buy_hibachi": ((1, 1), (1, 2)),
        "buy_gold_nuggets": ((2, 6), None), "buy_charcoal": ((2, 4), None), "buy_iron_ingot": ((1, 1), (2, 3)),
        "buy_bellows": (None, (3, 6)), "buy_nethercoal": ((6, 12), None), "buy_creeper_oysters": ((8, 12), None),
        "buy_diamonds": ((1, 2), (2, 2)), "buy_padding": ((2, 4), None), "buy_straps": ((6, 8), None),
        "buy_crucible": (None, (4, 4)), "buy_hafts": ((1, 2), None), "buy_mining_charges": ((1, 2), None),
        "buy_steel_ingots": (None, (4, 4)), "buy_soul_flux": ((1, 4), None),
    },
    "butcher": {
        "buy_arrows": ((3, 6), None), "buy_shears_butcher": (None, (2, 2)), "buy_bow": (None, (1, 2)),
        "buy_cauldron": (None, (3, 4)), "buy_flour": ((4, 6), None), "buy_dung": ((1, 3), None),
        "buy_spruce_bark": ((16, 24), None), "buy_leather": ((2, 4), None), "buy_saw": (None, (4, 6)),
        "buy_potatoes": ((4, 6), None), "buy_carrots": ((3, 4), None), "buy_wolf_chops": ((1, 2), None),
        "buy_mystery_meat": ((1, 1), None), "buy_screw": ((1, 2), (3, 4)), "buy_broadhead_arrows": ((2, 4), None),
    },
}


def leaf_ids(trades):
    for t in trades:
        if t["mode"] == "variants":
            yield from leaf_ids(t["variants"])
        else:
            yield t["id"]


def nightmare_changes(prof, trades, doc):
    added = nightmare_trades().get(prof)
    if added:
        doc["nightmare_trades"] = added
    removed = NIGHTMARE_REMOVED.get(prof)
    if removed:
        unknown = set(removed) - {t["id"] for t in trades}
        if unknown:
            raise SystemExit("%s: Nightmare removes unknown trades %s" % (prof, sorted(unknown)))
        doc["nightmare_removed"] = removed
    counts = NIGHTMARE_COUNTS.get(prof)
    if counts:
        unknown = set(counts) - set(leaf_ids(trades))
        if unknown:
            raise SystemExit("%s: Nightmare changes unknown trades %s" % (prof, sorted(unknown)))
        out = {}
        for tid, (inp, outp) in counts.items():
            c = {}
            if inp:
                half = halve({"min": inp[0], "max": inp[1]})
                c["input"] = [half["min"], half["max"]]
            if outp:
                c["output"] = list(outp)
            out[tid] = c
        doc["nightmare_counts"] = out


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
        nightmare_changes(prof, trades, doc)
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
