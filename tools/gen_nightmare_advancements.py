#!/usr/bin/env python3
"""Generate the Nightmare Mode achievements as 1.20.1 advancements from data/nightmare/achievements.tsv.

Usage (repo root):
  python3 -I tools/gen_nightmare_advancements.py            write everything
  python3 -I tools/gen_nightmare_advancements.py --check    fail if the committed files differ from a fresh run

Inputs : data/nightmare/achievements.tsv (names, descriptions, tabs, parents from Nightmare Mode 1.1.6 by elmi2305, MIT),
         data/achievements.json (BTW CE ids, so a parent that is a BTW achievement resolves), the hand table UNLOCK below.
Outputs: src/main/resources/data/btcf_nightmare/advancements/<tab>/<id>.json, the lang keys advancements.btcf_nightmare.*
         in src/main/resources/assets/btcf/lang/en_us.json (other keys stay), docs/nightmare-advancements.md.
Each advancement hangs under the existing tab root (btcf:<tab>/root), so the tabs are the BTW tabs; a parent that is a BTW
achievement or another Nightmare one is also listed in "requires" (BTW rule: no achievement before all its parents).
"""
import json, re, sys, pathlib

ROOT = pathlib.Path(__file__).resolve().parent.parent
TSV = ROOT / "data/nightmare/achievements.tsv"
BTW = ROOT / "data/achievements.json"
OUT = ROOT / "src/main/resources/data/btcf_nightmare/advancements"
LANG = ROOT / "src/main/resources/assets/btcf/lang/en_us.json"
DOC = ROOT / "docs/nightmare-advancements.md"
NS = "btcf_nightmare"
TABS = {"TAB_GETTING_STARTED": "getting_started", "TAB_IRON_AGE": "iron_age", "TAB_AUTOMATION": "automation",
        "TAB_END_GAME": "end_game", "TAB_EXTRAS": "extras"}

I = lambda *items: {"items": [("btcf:" + i if ":" not in i else i) for i in items]}
K = lambda ent: {"event": "entity_killed", "facts": {"entity": ent}}
E = lambda name: {"event": name}
# key -> (icon, unlock). Missing key: icon minecraft:paper, event nm_<key> that no code fires yet.
# Fired by NightmareAdvancements: nm_morning_second_day, nm_hardmode, nm_first_bloodmoon, nm_wither_bloodmoon, nm_first_eclipse, nm_survive_hell.
UNLOCK = {
    "MORNING_SECOND_DAY": ("minecraft:clock", E("nm_morning_second_day")),
    "HIT_BURNING_SKELETON": ("minecraft:arrow", E("nm_hit_burning_skeleton")),
    "CRAFT_OVEN_FAST": ("btcf:oven", E("nm_craft_oven_fast")),
    "KILL_ANIMAL": ("btcf:bone_club", E("nm_kill_animal")),
    "CRAFT_IRON_NEEDLES": ("btcf:knitting_needles", I("nm_knitting_needles")),
    "CRAFT_BANDAGE": ("btcf:nm_bandage", I("nm_bandage")),
    "MAKE_SKY_BASE": ("minecraft:feather", E("nm_make_sky_base")),
    "EAT_RAW_FOOD": ("minecraft:beef", E("nm_eat_raw_food")),
    "SNOWBALL_MOB": ("minecraft:snowball", E("nm_snowball_mob")),
    "SNOWBALL_MOB_KILL": ("minecraft:snowball", E("nm_snowball_mob_kill")),
    "KILL_SQUID": ("minecraft:ink_sac", None),
    "COOK_SQUID": ("minecraft:cooked_cod", None),
    "KILL_BLOODZOMBIE": ("btcf:blood_zombie_spawn_egg", K("btcf:blood_zombie")),
    "KILL_WITHER_STRATA_3": ("minecraft:wither_skeleton_skull", E("nm_kill_wither_strata_3")),
    "MINE_LAVA_PILLOW": ("minecraft:lava_bucket", E("nm_mine_lava_pillow")),
    "IRON_ZOMBIE": ("minecraft:iron_helmet", E("nm_iron_zombie")),
    "CRAFT_LADDER": ("btcf:ladder", I("ladder")),
    "CRAFT_ROAD": ("minecraft:gravel", I("nm_road")),
    "CRAFT_STONE_LADDER": ("btcf:nm_stone_ladder", I("nm_stone_ladder")),
    "CRAFT_PLANTER": ("btcf:planter", I("planter")),
    "KILL_SQUID": ("btcf:nm_calamari", I("nm_calamari")),
    "COOK_SQUID": ("btcf:nm_calamari_roast", I("nm_calamari_roast")),
    "GET_FRIED_CALAMARI": ("btcf:nm_fried_calamari", I("nm_fried_calamari")),
    "ECLIPSE_COW_MILK": ("btcf:nm_blood_milk", I("nm_blood_milk")),
    "MAGIC_ARROW": ("btcf:nm_magic_arrow", I("nm_magic_arrow")),
    "ECLIPSE_BOW": ("btcf:nm_eclipse_bow", I("nm_eclipse_bow")),
    "HIGH_DAMAGE_ARROW": ("btcf:nm_magic_arrow", E("nm_high_damage_arrow")),
    "HIGH_PIERCE_ARROW": ("btcf:nm_magic_arrow", E("nm_high_pierce_arrow")),
    "GET_IRON_SWORD": ("minecraft:iron_sword", I("minecraft:iron_sword")),
    "CRAFT_IRON_LADDER": ("btcf:nm_iron_ladder", I("nm_iron_ladder")),
    "HARDMODE": ("minecraft:netherrack", E("nm_hardmode")),
    "FIRST_BLOODMOON": ("btcf:nm_blood_orb", E("nm_first_bloodmoon")),
    "BLOOD_ORB": ("btcf:nm_blood_orb", I("nm_blood_orb")),
    "BLOOD_INGOT": ("btcf:nm_blood_ingot", I("nm_blood_ingot")),
    "BLOOD_SWORD": ("btcf:nm_blood_sword", I("nm_blood_sword")),
    "BLOOD_PICK": ("btcf:nm_blood_pickaxe", I("nm_blood_pickaxe")),
    "BLOOD_AXE": ("btcf:nm_blood_axe", I("nm_blood_axe")),
    "BLOOD_SHOVEL": ("btcf:nm_blood_shovel", I("nm_blood_shovel")),
    "BLOOD_HOE": ("btcf:nm_blood_hoe", I("nm_blood_hoe")),
    "SHADOW_JUMP_SCARE": ("btcf:shadow_zombie_spawn_egg", E("nm_shadow_jump_scare")),
    "BLOOD_CHEST": ("btcf:nm_blood_chest", I("nm_blood_chest")),
    "KILL_TERRENCE": ("minecraft:skeleton_skull", E("nm_kill_terrence")),
    "SLEEP_NETHER": ("minecraft:red_bed", E("nm_sleep_nether")),
    "EQUIP_BLOOD_ARMOR": ("btcf:nm_blood_chestplate", E("nm_equip_blood_armor")),
    "CRAFT_FABRIC": ("btcf:fabric", I("fabric")),
    "CRAFT_BED": ("btcf:bed", I("bed")),
    "FILTER_BRIMSTONE": ("btcf:brimstone", I("brimstone")),
    "CRAFT_GUNPOWDER": ("minecraft:gunpowder", I("minecraft:gunpowder")),
    "CRAFT_TNT": ("minecraft:tnt", I("minecraft:tnt")),
    "GET_GROUND_NETHERRACK": ("btcf:ground_netherrack", I("ground_netherrack")),
    "CRAFT_HELLFORGE": ("btcf:nm_hellforge", I("nm_hellforge")),
    "CRAFT_REFINED_DIAMOND": ("btcf:nm_refined_diamond_ingot", I("nm_refined_diamond_ingot")),
    "CRAFT_IRON_ROD": ("btcf:nm_iron_fishing_rod", I("nm_iron_fishing_rod")),
    "CRAFT_CHAIN_ARMOR": ("minecraft:chainmail_chestplate", I("minecraft:chainmail_helmet", "minecraft:chainmail_chestplate", "minecraft:chainmail_leggings", "minecraft:chainmail_boots")),
    "ALCHEMY_DUST": ("btcf:nm_alchemy_powder", E("nm_alchemy_dust")),
    "ANCIENT_SAND": ("btcf:nm_ancient_sand", E("nm_ancient_sand")),
    "MINE_STEEL": ("btcf:steel_nugget", E("nm_mine_steel")),
    "KILL_WANDERING_TRADER": ("btcf:tanned_leather", E("nm_kill_wandering_trader")),
    "WITHER_BLOODMOON": ("btcf:nm_blood_orb", E("nm_wither_bloodmoon")),
    "CRAFT_CORPSE_EYE": ("btcf:corpse_eye", I("corpse_eye")),
    "CRAFT_ASPHALT": ("minecraft:black_concrete", I("nm_asphalt")),
    "CRAFT_STEEL_LOCKER": ("btcf:nm_steel_locker", I("nm_steel_locker")),
    "CRAFT_STEEL_INGOT": ("btcf:soulforged_steel_ingot", I("soulforged_steel_ingot")),
    "STEEL_SWORD": ("btcf:steel_sword", I("steel_sword")),
    "STEEL_AXE": ("btcf:steel_axe", I("steel_axe")),
    "STEEL_BATTLEAXE": ("btcf:battleaxe", I("battleaxe")),
    "STEEL_PICKAXE": ("btcf:steel_pickaxe", I("steel_pickaxe")),
    "STEEL_SHOVEL": ("btcf:steel_shovel", I("steel_shovel")),
    "STEEL_MATTOCK": ("btcf:mattock", I("mattock")),
    "STEEL_HOE": ("btcf:steel_hoe", I("steel_hoe")),
    "RIFLE_RPG": ("btcf:nm_rpg", I("nm_rifle", "nm_rpg")),
    "DUNG_APPLE": ("btcf:nm_dung_apple", E("nm_dung_apple")),
    "VILLAGER_VESSEL": ("btcf:dragon_vessel", {"event": "entity_eaten_by_block_dispenser", "facts": {"entity": "btcf:villager"}}),
    "FIRST_ECLIPSE": ("btcf:nm_darksun_fragment", E("nm_first_eclipse")),
    "GET_ECLIPSE_SHARD": ("btcf:nm_darksun_fragment", I("nm_darksun_fragment")),
    "GET_MAGIC_FEATHER": ("btcf:nm_magic_feather", I("nm_magic_feather")),
    "KILL_ECLIPSE_ANIMAL": ("minecraft:beef", E("nm_kill_eclipse_animal")),
    "ECLIPSE_SHADOW_ZOMBIE": ("btcf:nm_charred_flesh", I("nm_charred_flesh")),
    "SURVIVE_HELL": ("btcf:nm_hell_gem", E("nm_survive_hell")),
    "ECLIPSE_SQUID": ("btcf:nm_void_sack", I("nm_void_sack")),
    "ECLIPSE_GHAST": ("btcf:nm_ghast_tentacle", I("nm_ghast_tentacle", "nm_creeper_tear")),
    "ECLIPSE_WITCH": ("btcf:nm_void_membrane", I("nm_void_membrane")),
    "KILL_BLOODWITHER": ("btcf:nm_star_of_the_blood_god", K("btcf:blood_wither")),
    "ENVY": ("minecraft:emerald", K("btcf:faux_villager")),
    "BEACON_GOLD": ("minecraft:gold_block", {"event": "beacon", "facts": {"effect": "btcf:haste", "level": {"min": 4}}}),
    "BEACON_HELLFIRE": ("btcf:hellfire_block", {"event": "beacon", "facts": {"effect": "btcf:hellfire", "level": {"min": 4}}}),
    "BEACON_DIAMOND": ("minecraft:diamond_block", {"event": "beacon", "facts": {"effect": "btcf:fortune", "level": {"min": 4}}}),
    "BEACON_DUNG": ("btcf:dung_earth", {"event": "beacon", "facts": {"effect": "btcf:nausea", "level": {"min": 4}}}),
    "BEACON_EMERALD": ("minecraft:emerald_block", {"event": "beacon", "facts": {"effect": "btcf:looting", "level": {"min": 4}}}),
    "BEACON_ENDER_BLOCK": ("btcf:ender_block", {"event": "beacon", "facts": {"effect": "btcf:ender_antenna", "level": {"min": 4}}}),
    "BEACON_GLASS": ("minecraft:glass", {"event": "beacon", "facts": {"effect": "btcf:decorative", "level": {"min": 4}}}),
    "BEACON_GLOWSTONE": ("minecraft:glowstone", {"event": "beacon", "facts": {"effect": "btcf:night_vision", "level": {"min": 4}}}),
    "BEACON_LAPIS": ("minecraft:lapis_block", {"event": "beacon", "facts": {"effect": "btcf:true_sight", "level": {"min": 4}}}),
    "BEACON_IRON": ("minecraft:iron_block", {"event": "beacon", "facts": {"effect": "btcf:magnetic_pole", "level": {"min": 4}}}),
    "BEACON_SPIDER": ("btcf:spider_eye_block", {"event": "beacon", "facts": {"effect": "btcf:jungle_repel", "level": {"min": 4}}}),
    "ECLIPSE_ENDERMAN": ("minecraft:ender_pearl", E("nm_eclipse_enderman")),
    "WRATH": ("minecraft:iron_sword", E("nm_wrath")),
    "ECLIPSE_COW_KNOCKBACK": ("minecraft:leather", E("nm_eclipse_cow_knockback")),
    "RIDE_CHICKEN": ("minecraft:feather", E("nm_ride_chicken")),
    "NIGHTMARE_MERCHANT": ("minecraft:emerald", E("nm_nightmare_merchant")),
    "NIGHTMARE_MERCHANT_LEVEL_2": ("minecraft:emerald", E("nm_nightmare_merchant_level_2")),
    "NIGHTMARE_MERCHANT_LEVEL_3": ("minecraft:emerald", E("nm_nightmare_merchant_level_3")),
    "NIGHTMARE_MERCHANT_LEVEL_4": ("minecraft:emerald", E("nm_nightmare_merchant_level_4")),
    "NIGHTMARE_MERCHANT_LEVEL_5": ("minecraft:emerald_block", E("nm_nightmare_merchant_level_5")),
    "LUST": ("minecraft:redstone", E("nm_lust")),
    "SLOTH": ("btcf:bed", E("nm_sloth")),
    "PRIDE": ("minecraft:leather_chestplate", E("nm_pride")),
    "GREED": ("minecraft:gold_nugget", E("nm_greed")),
    "GLUTTONY": ("minecraft:cooked_beef", E("nm_gluttony")),
    "SINNER": ("minecraft:skeleton_skull", E("nm_sinner")),
    "BEACON_ALL": ("minecraft:beacon", E("nm_beacon_all")),
    "BUILD_PORTAL_CORE": ("btcf:nm_portal_core", I("nm_portal_core")),
    "ENTER_UNDERWORLD": ("btcf:nm_undercobble", E("nm_enter_underworld")),
    "MAKE_SOUL_LIGHT": ("btcf:nm_soul_torch", I("nm_soul_torch")),
    "VERDANT_HEART": ("btcf:nm_verdant_heart", E("nm_verdant_heart")),
    "BOTTOM_OUT_SANITY": ("btcf:nm_clarity_draught", E("nm_bottom_out_sanity")),
    "FIND_MYCELIAL_CORE": ("btcf:nm_mycelial_core", I("nm_mycelial_core")),
    "MYCELIAL_HEART": ("btcf:nm_mycelial_heart", E("nm_mycelial_heart")),
}
DEFAULT_ICON = {"TAB_GETTING_STARTED": "minecraft:paper", "TAB_IRON_AGE": "minecraft:iron_ingot", "TAB_AUTOMATION": "minecraft:redstone",
                "TAB_END_GAME": "minecraft:ender_eye", "TAB_EXTRAS": "minecraft:nether_star"}


def read_rows():
    raw = [l for l in TSV.read_text().split("\n") if l and not l.startswith("#")]
    merged = []
    for l in raw:
        if "\t" in l and not l.startswith(" "):
            merged.append(l)
        elif merged:
            merged[-1] += " " + l.strip()  # a parents list that spans lines (BEACON_ALL)
    rows = {}
    for l in merged[1:]:
        c = l.split("\t") + [""] * 8
        const = c[0]
        if not c[2] or not const:
            continue  # CRAFT_BASKET_NM: no name, a duplicate of the BTW basket achievement
        parents = [p for p in re.split(r"[,\s]+", c[6].strip()) if p]
        rows[const] = {"const": const, "name": c[2], "desc": c[3] or "???", "tab": c[5], "parents": parents, "flags": c[7].split()}
    return rows


def adv_id(const):
    return const.lower()


def build():
    rows = read_rows()
    btw = {a["id"]: a["tab"] for a in json.load(open(BTW))["achievements"]}
    files, lang, fired, unfired = {}, {}, [], []
    for const, r in rows.items():
        tab = TABS[r["tab"]]
        pids = []
        for p in r["parents"]:
            if p in rows:
                pids.append(f"{NS}:{TABS[rows[p]['tab']]}/{adv_id(p)}")
            elif p.lower() in btw:
                pids.append(f"btcf:{btw[p.lower()]}/{p.lower()}")
        parent = pids[0] if pids else f"btcf:{tab}/root"
        icon, unlock = UNLOCK.get(const, (DEFAULT_ICON[r["tab"]], None))
        if unlock is None:
            ev = "nm_" + const.lower()
            unlock = E(ev)
            unfired.append(const)
        elif unlock.get("event", "").startswith("nm_"):
            fired.append(const)
        cond = {"trigger": "btcf:item_obtained" if "items" in unlock else "btcf:event", "conditions": {}}
        if "items" in unlock:
            cond["conditions"]["items"] = unlock["items"]
        else:
            cond["conditions"]["event"] = unlock["event"]
            if "facts" in unlock:
                cond["conditions"]["facts"] = unlock["facts"]
        if pids:
            cond["conditions"]["requires"] = pids
        key = f"advancements.{NS}.{tab}.{adv_id(const)}"
        lang[key + ".title"] = r["name"]
        lang[key + ".description"] = r["desc"]
        special = "special" in r["flags"]
        files[f"{tab}/{adv_id(const)}.json"] = {
            "parent": parent,
            "display": {"icon": {"item": icon}, "title": {"translate": key + ".title"}, "description": {"translate": key + ".description"},
                        "frame": "challenge" if special else "task", "show_toast": True, "announce_to_chat": True, "hidden": "secret" in r["flags"]},
            "criteria": {"unlock": cond},
            "requirements": [["unlock"]],
        }
    return files, lang, rows, fired, unfired


def doc(rows, fired, unfired):
    lines = ["# Nightmare Mode advancements (generated by tools/gen_nightmare_advancements.py, do not edit)", "",
             f"{len(rows)} advancements in namespace `{NS}`, hung under the BTW tab roots. Names and descriptions from Nightmare Mode 1.1.6, the Underworld's from its uw-dev branch (MIT).", "",
             f"- Fired by code now ({len(fired)}): " + ", ".join(f"`{c.lower()}`" for c in fired),
             f"- Unlocked by an item or a kill now: {len(rows) - len(fired) - len(unfired)}",
             f"- Waiting for a hook ({len(unfired)}), event `nm_<id>`: the feature or the event is not ported yet.", "", "| Id | Event |", "|---|---|"]
    lines += [f"| `{c.lower()}` | `nm_{c.lower()}` |" for c in unfired]
    return "\n".join(lines) + "\n"


def main():
    files, lang, rows, fired, unfired = build()
    check = "--check" in sys.argv
    texts = {OUT / k: json.dumps(v, indent=2) + "\n" for k, v in files.items()}
    cur = json.load(open(LANG))
    mine = lambda k: k.startswith(f"advancements.{NS}.")
    new = {k: v for k, v in cur.items() if not mine(k)}
    new.update(lang)
    texts[LANG] = json.dumps(new, indent=2, ensure_ascii=False) + "\n"
    texts[DOC] = doc(rows, fired, unfired)
    bad = [str(p) for p, t in texts.items() if not p.exists() or p.read_text() != t]
    stale = [str(p) for p in OUT.rglob("*.json") if p not in texts] if OUT.exists() else []
    if check:
        if bad or stale:
            print("STALE:", bad[:5], stale[:5]); sys.exit(1)
        print(f"nightmare advancements are up to date: {len(files)} files")
        return
    for p in stale:
        pathlib.Path(p).unlink()
    for p, t in texts.items():
        p.parent.mkdir(parents=True, exist_ok=True)
        p.write_text(t)
    print(f"wrote {len(files)} advancements; fired {len(fired)}, unfired {len(unfired)}")


main()
