#!/usr/bin/env python3
"""Generate the 1.20.1 advancement JSON, lang file, item tags and event catalogue from data/achievements.json.

Usage (repo root):
  python3 -I tools/gen_advancements.py            write everything
  python3 -I tools/gen_advancements.py --check    fail if the committed files differ from a fresh run

Inputs : data/achievements.json (BTW CE 3.1.1 facts, CC BY 4.0), tools/advancement_ids.json (hand overrides),
         src/main/java/** (scanned for DeferredRegister-style `.register("name"` calls, see icon_for()).
Outputs: src/main/resources/data/btcf/advancements/<tab>/<id>.json   (155 files: 150 achievements + 5 tab roots)
         src/main/resources/assets/btcf/lang/en_us.json   (shared file: only keys starting with advancements.btcf. are ours)
         src/main/resources/data/btcf/tags/items/*.json
         docs/advancement-events.md
Design in docs/threads/port-advancements.md. Written new; BTW CE is only the specification of names, tabs, links, texts.
"""
import json, re, sys, pathlib, collections

ROOT = pathlib.Path(__file__).resolve().parent.parent
DATA = ROOT / "data" / "achievements.json"
OVERRIDES = ROOT / "tools" / "advancement_ids.json"
ADV_DIR = ROOT / "src/main/resources/data/btcf/advancements"
LANG = ROOT / "src/main/resources/assets/btcf/lang/en_us.json"
TAG_DIR = ROOT / "src/main/resources/data/btcf/tags/items"
EVENT_DOC = ROOT / "docs/advancement-events.md"
JAVA_SRC = ROOT / "src/main/java"

# ---- vanilla 1.6.4 names -> 1.20.1 ids. ("item", id) or ("tag", id). Hand written. -------------------------------
VANILLA = {
    "Block.BEACON": ("item", "btcf:beacon"), "Block.DRAGON_EGG": ("item", "minecraft:dragon_egg"),
    "Block.ENCHANTING_TABLE": ("item", "minecraft:enchanting_table"), "Block.END_STONE": ("item", "minecraft:end_stone"),
    "Block.FIRE": ("item", "minecraft:flint_and_steel"), "Block.JUKEBOX": ("item", "minecraft:jukebox"),
    "Block.LOG": ("tag", "minecraft:logs"), "Block.NETHERRACK": ("item", "minecraft:netherrack"),
    "Block.OBSIDIAN": ("item", "minecraft:obsidian"), "Block.PISTON": ("item", "minecraft:piston"),
    "Block.PLANKS": ("tag", "minecraft:planks"),
    "Item.BED": ("tag", "minecraft:beds"), "Item.BLAZE_POWDER": ("item", "minecraft:blaze_powder"),
    "Item.BLAZE_ROD": ("item", "minecraft:blaze_rod"), "Item.BOAT": ("tag", "minecraft:boats"),
    "Item.BONE": ("item", "minecraft:bone"), "Item.BRICK": ("item", "minecraft:brick"),
    "Item.CAKE": ("item", "minecraft:cake"), "Item.COMPASS": ("item", "minecraft:compass"),
    "Item.COOKED_PORKCHOP": ("item", "minecraft:cooked_porkchop"), "Item.DIAMOND": ("item", "minecraft:diamond"),
    "Item.DIAMOND_CHESTPLATE": ("item", "minecraft:diamond_chestplate"),
    "Item.DIAMOND_PICKAXE": ("item", "minecraft:diamond_pickaxe"), "Item.EGG": ("item", "minecraft:egg"),
    "Item.EMERALD": ("item", "minecraft:emerald"), "Item.ENCHANTED_BOOK": ("item", "minecraft:enchanted_book"),
    "Item.EYE_OF_ENDER": ("item", "minecraft:ender_eye"), "Item.FEATHER": ("item", "minecraft:feather"),
    "Item.FIREBALL": ("item", "minecraft:fire_charge"), "Item.FISH": ("tag", "minecraft:fishes"),
    "Item.GHAST_TEAR": ("item", "minecraft:ghast_tear"), "Item.GOLD_AXE": ("item", "minecraft:golden_axe"),
    "Item.GOLD_SWORD": ("item", "minecraft:golden_sword"), "Item.IRON_AXE": ("item", "minecraft:iron_axe"),
    "Item.IRON_CHESTPLATE": ("item", "minecraft:iron_chestplate"), "Item.IRON_HOE": ("item", "minecraft:iron_hoe"),
    "Item.IRON_INGOT": ("item", "minecraft:iron_ingot"), "Item.IRON_PICKAXE": ("item", "minecraft:iron_pickaxe"),
    "Item.IRON_SWORD": ("item", "minecraft:iron_sword"), "Item.LEAD": ("item", "minecraft:lead"),
    "Item.LEATHER": ("item", "minecraft:leather"), "Item.MILK_BUCKET": ("item", "minecraft:milk_bucket"),
    "Item.NETHER_STAR": ("item", "minecraft:nether_star"), "Item.REDSTONE": ("item", "minecraft:redstone"),
    "Item.SADDLE": ("item", "minecraft:saddle"), "Item.SHEARS": ("item", "minecraft:shears"),
    "Item.STEAK": ("item", "minecraft:cooked_beef"), "Item.STICK": ("item", "minecraft:stick"),
    "Item.STONE_AXE": ("item", "minecraft:stone_axe"), "Item.STONE_HOE": ("item", "minecraft:stone_hoe"),
    "Item.STONE_PICKAXE": ("item", "minecraft:stone_pickaxe"), "Item.STONE_SHOVEL": ("item", "minecraft:stone_shovel"),
    "Item.STRING": ("item", "minecraft:string"), "Item.SUGARCANE": ("item", "minecraft:sugar_cane"),
}
# Item tags: BTWTags.x -> tag id. Vanilla tags are reused where the meaning is the same.
TAGS = {
    "BTWTags.logs": "minecraft:logs", "BTWTags.planks": "minecraft:planks",
    "BTWTags.cookedMeats": "btcf:cooked_meats", "BTWTags.woolArmor": "btcf:armor/wool",
    "BTWTags.barkBoxes": "btcf:bark_boxes", "BTWTags.stoneBrickItems": "btcf:bricks/stone",
    "BTWTags.ironArmor": "btcf:iron_armor", "BTWTags.diamondArmor": "btcf:diamond_armor",
    "BTWTags.steelArmor": "btcf:armor/steel",
}
# Tags this tool ships (members known now). Empty list = the owning feature thread fills it.
TAG_MEMBERS = {
    "cooked_meats": ["minecraft:cooked_beef", "minecraft:cooked_porkchop", "minecraft:cooked_chicken",
                     "minecraft:cooked_mutton", "minecraft:cooked_rabbit", "minecraft:cooked_cod",
                     "minecraft:cooked_salmon"],
    "iron_armor": ["minecraft:iron_helmet", "minecraft:iron_chestplate", "minecraft:iron_leggings", "minecraft:iron_boots"],
    "diamond_armor": ["minecraft:diamond_helmet", "minecraft:diamond_chestplate", "minecraft:diamond_leggings",
                      "minecraft:diamond_boots"],
    "bark_boxes": [],   # wool_armor, steel_armor, stone_brick_items are armor/wool, armor/steel, bricks/stone (tools/extract_tags.py)
}
# Icon fallbacks (vanilla items) for BTW things that do not exist as btcf items yet. Used until the item is registered.
ICON_FALLBACK = {
    "BTWBlocks.bellows": "minecraft:leather", "BTWBlocks.blockDispenser": "minecraft:dispenser",
    "BTWBlocks.cauldron": "minecraft:cauldron", "BTWBlocks.chest": "minecraft:chest",
    "BTWBlocks.companionCube": "minecraft:gray_wool", "BTWBlocks.crucible": "minecraft:cauldron",
    "BTWBlocks.dormandSoulforge": "minecraft:anvil", "BTWBlocks.hamper": "minecraft:barrel",
    "BTWBlocks.handCrank": "minecraft:lever", "BTWBlocks.hibachi": "minecraft:campfire",
    "BTWBlocks.hopper": "minecraft:hopper", "BTWBlocks.idleLooseOven": "minecraft:furnace",
    "BTWBlocks.infernalEnchanter": "minecraft:enchanting_table", "BTWBlocks.millstone": "minecraft:grindstone",
    "BTWBlocks.oakBarkBox": "minecraft:oak_log", "BTWBlocks.pistonShovel": "minecraft:piston",
    "BTWBlocks.planterWithSoil": "minecraft:flower_pot", "BTWBlocks.saw": "minecraft:iron_axe",
    "BTWBlocks.soulforge": "minecraft:anvil", "BTWBlocks.turntable": "minecraft:repeater",
    "BTWBlocks.unfiredPottery": "minecraft:clay", "BTWBlocks.unlitCampfire": "minecraft:campfire",
    "BTWBlocks.wickerBasket": "minecraft:bamboo", "BTWBlocks.workStump": "minecraft:stripped_oak_log",
    "BTWItems.arcaneScroll": "minecraft:enchanted_book", "BTWItems.baitedFishingRod": "minecraft:fishing_rod",
    "BTWItems.battleaxe": "minecraft:iron_axe", "BTWItems.bedroll": "minecraft:red_bed",
    "BTWItems.blastingOil": "minecraft:fire_charge", "BTWItems.boneCarving": "minecraft:bone_meal",
    "BTWItems.boneClub": "minecraft:bone", "BTWItems.boneFishHook": "minecraft:bone",
    "BTWItems.bowDrill": "minecraft:stick", "BTWItems.creeperOysters": "minecraft:slime_ball",
    "BTWItems.diamondIngot": "minecraft:diamond", "BTWItems.diamondPile": "minecraft:diamond",
    "BTWItems.dung": "minecraft:clay_ball", "BTWItems.dynamite": "minecraft:tnt",
    "BTWItems.emeraldPile": "minecraft:emerald", "BTWItems.enderSpectacles": "minecraft:ender_eye",
    "BTWItems.firePlough": "minecraft:flint_and_steel", "BTWItems.gear": "minecraft:iron_nugget",
    "BTWItems.hellfireDust": "minecraft:glowstone_dust", "BTWItems.hemp": "minecraft:wheat",
    "BTWItems.hempFibers": "minecraft:string", "BTWItems.hempSeeds": "minecraft:wheat_seeds",
    "BTWItems.ironChisel": "minecraft:iron_pickaxe", "BTWItems.ironNugget": "minecraft:iron_nugget",
    "BTWItems.ironOreChunk": "minecraft:raw_iron", "BTWItems.knitting": "minecraft:white_wool",
    "BTWItems.knittingNeedles": "minecraft:stick", "BTWItems.mattock": "minecraft:iron_pickaxe",
    "BTWItems.netherGrothSpores": "minecraft:nether_wart", "BTWItems.nethercoal": "minecraft:charcoal",
    "BTWItems.plateBreastplate": "minecraft:iron_chestplate", "BTWItems.pointyStick": "minecraft:stick",
    "BTWItems.rawMysteryMeat": "minecraft:rotten_flesh", "BTWItems.redstoneLatch": "minecraft:repeater",
    "BTWItems.sharpStone": "minecraft:flint", "BTWItems.soulSandPile": "minecraft:soul_sand",
    "BTWItems.soulUrn": "minecraft:glass_bottle", "BTWItems.soulforgedSteelIngot": "minecraft:netherite_ingot",
    "BTWItems.stoneBrick": "minecraft:brick", "BTWItems.tannedLeather": "minecraft:leather",
    "BTWItems.unfiredCrudeBrick": "minecraft:clay_ball", "BTWItems.urn": "minecraft:glass_bottle",
    "BTWItems.waterWheel": "minecraft:oak_planks", "BTWItems.wickerWeaving": "minecraft:bamboo", "BTWItems.windMill": "minecraft:feather",
    "BTWItems.windMillBlade": "minecraft:feather", "BTWItems.woodenClub": "minecraft:stick",
    "BTWItems.wool": "minecraft:white_wool", "BTWItems.woolBoots": "minecraft:leather_boots",
    "BTWItems.woolChest": "minecraft:leather_chestplate", "BTWItems.woolKnit": "minecraft:white_wool",
    "new ItemStack(BTWBlocks.aestheticEarth, 1, 6)": "minecraft:dirt",
    "new ItemStack(BTWBlocks.aestheticOpaque, 1, 12)": "minecraft:stone_bricks",
    "new ItemStack(BTWBlocks.aestheticOpaque, 1, 15)": "minecraft:stone_bricks",
    "new ItemStack(BTWBlocks.aestheticVegetation, 1, 2)": "minecraft:nether_wart",
    "new ItemStack(BTWBlocks.companionCube, 1, 8)": "minecraft:stone_slab",
    "new ItemStack(BTWItems.wool, 1, Color.RED.colorID)": "minecraft:red_wool",
    "new ItemStack(Item.DYES, 1, Color.BLACK.colorID)": "minecraft:ink_sac",
    "new ItemStack(Item.SKULL, 1, 0)": "minecraft:skeleton_skull",
    "new ItemStack(Item.SKULL, 1, 1)": "minecraft:wither_skeleton_skull",
    "new ItemStack(Item.SKULL, 1, 5)": "minecraft:dragon_head",
}
# Every tab uses the same dark stone tile (tools/gen_advancement_background.py), like BTW's achievement screen.
TAB_BACKGROUND = {t: "btcf:textures/gui/advancements/backgrounds/btw_stone.png"
                  for t in ("getting_started", "iron_age", "automation", "end_game", "extras")}
TAB_TITLE = {"getting_started": "Getting Started", "iron_age": "The Iron Age", "automation": "Automation",
             "end_game": "End Game", "extras": "Extras"}
TAB_BLURB = {"getting_started": "Survive the first days.", "iron_age": "From stone tools to the forge.",
             "automation": "Let the machines work.", "end_game": "The End, steel and beyond.",
             "extras": "Souls, possession and oddities."}

# ---- the 38 achievements whose unlock is a Java expression, translated by hand (inferred from the expression text).
# Each value: ("item", {items, tags}) -> btcf:item_obtained   or   (event, facts, item-spec-or-None) -> btcf:event.# BTW wording that is no longer true here: with Nightmare on the librarian does not take ender pearls.
DESCRIPTIONS = {"convert_eyes_of_ender": "Get Eyes of Ender from a Librarian"}

def ev(event, facts=None, item=None):
    return {"event": event, "facts": facts or {}, "item": item}
EXPR = {
    "killed_skeleton_with_club": ev("entity_killed", {"entity": "minecraft:skeleton"}, {"items": ["btcf:bone_club"]}),
    "place_tool": ev("tool_placed"),
    "make_work_stump": ev("block_converted", {"block": "btcf:work_stump", "finished": "true"}),
    "enter_nether": ev("dimension_travel", {"dimension": "minecraft:the_nether"}),
    "enter_end": ev("dimension_travel", {"dimension": "minecraft:the_end"}),
    "enter_end_root": ev("dimension_travel", {"dimension": "minecraft:the_end"}),
    "exploded_with_blasting_oil": ev("player_death", {"source": "btcf:blasting_oil"}),
    "make_packed_earth": ev("piston_pack", {"block": "btcf:packed_earth"}),
    # BTW also accepts aestheticVegetation metadata 2; no registered btcf item matches it (variant not expanded), so only the spores count.
    "craft_nether_plant": {"items": ["btcf:nether_groth_spores"]},
    "traded_with_butcher": ev("villager_trade", {"profession": "btcf:butcher"}),
    "max_level_butcher": ev("villager_trade", {"profession": "btcf:butcher", "level": {"min": 5}}),
    "traded_with_priest": ev("villager_trade", {"profession": "btcf:priest"}),
    "max_level_priest": ev("villager_trade", {"profession": "btcf:priest", "level": {"min": 5}}),
    "traded_with_librarian": ev("villager_trade", {"profession": "btcf:librarian"}),
    "max_level_librarian": ev("villager_trade", {"profession": "btcf:librarian", "level": {"min": 5}}),
    "traded_with_blacksmith": ev("villager_trade", {"profession": "btcf:blacksmith"}),
    "max_level_blacksmith": ev("villager_trade", {"profession": "btcf:blacksmith", "level": {"min": 5}}),
    "traded_with_farmer": ev("villager_trade", {"profession": "btcf:farmer"}),
    "max_level_farmer": ev("villager_trade", {"profession": "btcf:farmer", "level": {"min": 5}}),
    "make_companion_cube": ev("entity_eaten_by_block_dispenser", {"entity": "minecraft:wolf"}),
    "make_companion_slab": {"items": ["btcf:companion_slab"]},
    # Item.SKULL metadata 1 is the wither skeleton skull in 1.6.4 (inferred); metadata 5 (infused) has no 1.20.1 item yet.
    "get_runed_skull": {"items": ["minecraft:wither_skeleton_skull"]},
    "get_infused_skull": {"items": ["btcf:infused_skull"]},
    "max_infernal_enchant": ev("infernal_enchant", {"max_power": "true"}),
    "max_steel_beacon": ev("beacon", {"effect": "btcf:spawn_anchor", "level": {"min": 4}}),
    "steel_beacon_respawn_across_dimensions": ev("steel_beacon_respawn", {"cross_dimension": "true"}),
    "possess_entity_with_death": ev("possession", {"source": "btcf:death"}),
    "possess_wolf": ev("possession", {"entity": "minecraft:wolf"}),
    "possess_squid_with_wolf": ev("possession", {"entity": "minecraft:squid", "source": "minecraft:wolf"}),
    "possess_chicken": ev("possession", {"entity": "minecraft:chicken"}),
    "possess_cow": ev("possession", {"entity": "minecraft:cow"}),
    "cow_mutant_birth": ev("cow_mutant_birth"),
    "possess_sheep": ev("possession", {"entity": "minecraft:sheep"}),
    "shear_possessed_sheep_with_block_dispenser": ev("entity_eaten_by_block_dispenser",
                                                     {"entity": "minecraft:sheep", "fully_possessed": "true", "airborne": "true"}),
    "lead_possessed_sheep": ev("entity_interacted", {"entity": "minecraft:sheep", "sheared": "false", "fully_possessed": "true"},
                               {"items": ["minecraft:lead"], "allow_empty": True}),
    "possess_pig": ev("possession", {"entity": "minecraft:pig"}),
    "possess_horse": ev("possession", {"entity": "minecraft:horse"}),
    "possess_villager": ev("possession", {"entity": "minecraft:villager"}),
}
# Event classes that are not simple "get this item": class name -> btcf:event name.
EVENT_NAMES = {
    "EntityInteractedEvent": "entity_interacted", "PossessionEvent": "possession", "EquipArmorEvent": "equip_armor",
    "DimensionTravelEvent": "dimension_travel", "EatenEvent": "item_eaten", "EatEntityWithBlockDispenserEvent":
    "entity_eaten_by_block_dispenser", "InfernalEnchantEvent": "infernal_enchant", "EntityKilledEvent": "entity_killed",
    "ItemUsedEvent": "item_used", "BlockConvertedEvent": "block_converted", "PlayerDeathEvent": "player_death",
    "BeaconEvent": "beacon",
}
# Events this mod already fires (Forge event hooks in AdvancementHooks.java). Everything else is a hook for a feature thread.
HOOKED = {"item_obtained", "equip_armor", "entity_killed", "player_death", "dimension_travel",
          "item_eaten", "ender_dragon_killed", "cure_villager", "summon_wither", "entity_interacted",
          "villager_trade", "stoke_fire", "bait_fishing_rod"}

def scan_fired_events():
    """Event names that main code (not tests) passes to BtcfAdvancementApi.fire / fireNear: found by scanning src/main/java."""
    found = set()
    for f in (ROOT / "src/main/java").rglob("*.java"):
        if "gametest" in f.parts:
            continue
        for m in re.finditer(r'\bfire(?:Near)?\(([^;]*?)"([a-z_]+)"', f.read_text()):
            found.add(m.group(2))
    return found

def snake(s):
    s = re.sub(r"(?<=[a-z0-9])(?=[A-Z])", "_", s)
    return s.lower()

def load_overrides():
    """Hand overrides plus the ids other threads registered under a different name (btcf_registry/external.json,
    e.g. BTWBlocks.unlitCampfire -> btcf:campfire, BTWItems.windMillBlade -> btcf:sail). Hand overrides win."""
    out = {}
    ext = ROOT / "src/main/resources/btcf_registry/external.json"
    if ext.exists():
        e = json.loads(ext.read_text())
        for kind, prefix in (("blocks", "BTWBlocks."), ("items", "BTWItems.")):
            for row in e.get(kind, []):
                if row.get("bw") and row.get("id"):
                    out[prefix + row["bw"]] = "btcf:" + row["id"]
    if OVERRIDES.exists():
        out.update(json.loads(OVERRIDES.read_text()))
    return out

def registered_names():
    """Names passed to `.register("name"` anywhere in src/main/java: if a btcf item/block of that name exists, icons use it."""
    names = set()
    for p in JAVA_SRC.rglob("*.java"):
        names.update(re.findall(r'\.register\(\s*"([a-z0-9_]+)"', p.read_text()))
    return names

def ref_to_id(ref, overrides):
    """BTW ref (Item.X, Block.X, BTWItems.x, BTWBlocks.x, BTWTags.x) -> ("item"|"tag", id)."""
    if ref in overrides:
        o = overrides[ref]
        return ("tag", o[4:]) if o.startswith("tag:") else ("item", o)
    if ref in VANILLA:
        return VANILLA[ref]
    if ref in TAGS:
        return ("tag", TAGS[ref])
    m = re.fullmatch(r"BTW(?:Items|Blocks)\.(\w+)", ref)
    if m:
        return ("item", "btcf:" + snake(m.group(1)))
    raise SystemExit("no id mapping for " + ref)

def icon_for(ref, registered, overrides):
    if ref in overrides and not overrides[ref].startswith("tag:"):
        return overrides[ref]
    if ref.startswith("Item.") or ref.startswith("Block."):
        kind, i = VANILLA[ref]
        if kind == "tag":   # a tag cannot be an icon; use any member
            return {"minecraft:logs": "minecraft:oak_log", "minecraft:planks": "minecraft:oak_planks",
                    "minecraft:beds": "minecraft:red_bed", "minecraft:boats": "minecraft:oak_boat",
                    "minecraft:fishes": "minecraft:cod"}[i]
        return i
    m = re.fullmatch(r"BTW(?:Items|Blocks)\.(\w+)", ref)
    if m and snake(m.group(1)) in registered:
        return "btcf:" + snake(m.group(1))
    if ref in ICON_FALLBACK:
        return ICON_FALLBACK[ref]
    raise SystemExit("no icon fallback for " + ref)

def unlock_criterion(a, overrides):
    """Returns (trigger, conditions dict) for one achievement, without the `requires` list."""
    u, aid = a["unlock"], a["id"]
    if aid in EXPR:
        e = EXPR[aid]
        if "event" in e:
            c = {"event": e["event"]}
            if e["facts"]:
                c["facts"] = e["facts"]
            if e["item"]:
                c["item"] = e["item"]
            return "btcf:event", c
        return "btcf:item_obtained", {"items": e["items"]}
    event = a["event"].replace("BTWAchievementEvents.", "")
    name = EVENT_NAMES.get(event, snake(event[:-5]) if event.endswith("Event") else snake(event))
    if u["kind"] == "always":
        return "btcf:event", {"event": name}
    refs = u.get("items") or ([u["tag"]] if u["kind"] == "tag" else [])
    items, tags = [], []
    for r in refs:
        k, i = ref_to_id(r, overrides)
        (items if k == "item" else tags).append(i)
    spec = {}
    if items: spec["items"] = items
    if tags: spec["tags"] = tags
    if event == "ItemEvent":
        return "btcf:item_obtained", spec
    return "btcf:event", {"event": name, "item": spec}

def build():
    d = json.loads(DATA.read_text())
    overrides = load_overrides()
    registered = registered_names()
    ach = d["achievements"]
    by_id = {a["id"]: a for a in ach}
    out, lang, events = {}, {}, collections.OrderedDict()
    lang["advancements.btcf.tab_hint"] = "Better Than Catfish achievements"
    for t in d["tabs"]:
        tid = t["id"]
        out[f"{tid}/root"] = {
            "display": {"icon": {"item": icon_for(t["icon"], registered, overrides)},
                        "title": {"translate": f"advancements.btcf.{tid}.root.title"},
                        "description": {"translate": f"advancements.btcf.{tid}.root.description"},
                        "background": TAB_BACKGROUND[tid], "frame": "task", "show_toast": False,
                        "announce_to_chat": False, "hidden": True},
            # A tab root is only the tab itself: hidden and never done, so the screen draws no node for it
            # (tools/gen_advancement_layout.py puts it under the first real node, client/AdvancementTabs hides its lines).
            "criteria": {"never": {"trigger": "minecraft:impossible"}},
            "requirements": [["never"]]}
        lang[f"advancements.btcf.{tid}.root.title"] = TAB_TITLE[tid]
        lang[f"advancements.btcf.{tid}.root.description"] = TAB_BLURB[tid]
    for a in ach:
        tid = a["tab"]
        trig, cond = unlock_criterion(a, overrides)
        cond = dict(cond)
        if a["prerequisites"]:
            cond["requires"] = ["btcf:%s/%s" % (by_id[p]["tab"], p) for p in a["prerequisites"]]
        same_tab = [p for p in a["prerequisites"] if by_id[p]["tab"] == tid]
        parent = "btcf:%s/%s" % (tid, same_tab[0] if same_tab else "root")
        key = f"advancements.btcf.{tid}.{a['id']}"
        out[f"{tid}/{a['id']}"] = {
            "parent": parent,
            "display": {"icon": {"item": icon_for(a["icon"], registered, overrides)},
                        "title": {"translate": key + ".title"}, "description": {"translate": key + ".description"},
                        "frame": "challenge" if a["challenge"] else "task",
                        "show_toast": not a["no_announce"], "announce_to_chat": not a["no_announce"],
                        "hidden": bool(a["hidden"] or a["secret"])},
            "criteria": {"unlock": {"trigger": trig, "conditions": cond}},
            "requirements": [["unlock"]]}
        lang[key + ".title"] = a["name"]
        lang[key + ".description"] = DESCRIPTIONS.get(a["id"], a["description"])
        if trig == "btcf:event":
            e = events.setdefault(cond["event"], {"facts": set(), "item": False, "used_by": []})
            e["facts"].update(cond.get("facts", {}).keys())
            e["item"] = e["item"] or "item" in cond
            e["used_by"].append(a["id"])
        else:
            e = events.setdefault("item_obtained", {"facts": set(), "item": True, "used_by": []})
            e["used_by"].append(a["id"])
    return d, out, lang, events

def event_doc(d, events):
    hooked = HOOKED | scan_fired_events()  # static list plus every event name main code fires
    meaning = {}
    for k, v in d["events"].items():
        n = k.replace("BTWAchievementEvents.", "")
        n = EVENT_NAMES.get(n, snake(n[:-5]) if n.endswith("Event") else snake(n))
        meaning[n] = v["meaning"] + " Hook in BTW: " + v["fired_from"] + "."
    meaning["item_obtained"] = "An item stack enters the player's inventory (pickup, crafting, cooking). Done here by a scan every 20 ticks."
    meaning["tool_placed"] = "The player stores a tool in a block (ctrl right click, BTW's place-tool). Replaces BTW's ItemUsedEvent test."
    meaning["villager_trade"] = "The player trades with a villager (BTW EntityInteractedEvent with a villager); `profession` and trade `level`."
    lines = ["# Advancement events (generated by tools/gen_advancements.py, do not edit)", "",
             "Feature threads fire these with `BtcfAdvancementApi.fire(ServerPlayer, \"<event>\", facts)` (see "
             "`docs/threads/port-advancements.md`). Facts are strings; `true`/`false` for booleans, numbers as decimal text. "
             "An advancement condition matches when every listed fact is present and equal (or inside `min`/`max`), "
             "and the optional `item` condition matches the stack passed to `fire`.", "",
             "| Event | Meaning | Facts used | Item condition | Used by | Fired by |", "|---|---|---|---|---|---|"]
    for name in sorted(events):
        e = events[name]
        fired = "**done (hooked in code)**" if name in hooked else "**needs a hook** from the feature thread"
        lines.append("| `%s` | %s | %s | %s | %d: %s | %s |" % (
            name, meaning.get(name, "(see data/achievements.json)"),
            ", ".join("`%s`" % f for f in sorted(e["facts"])) or "-", "yes" if e["item"] else "-",
            len(e["used_by"]), ", ".join(e["used_by"]) if len(e["used_by"]) <= 4 else ", ".join(e["used_by"][:4]) + ", ...", fired))
    lines += ["", "Totals: %d event names (item_obtained included), %d need a hook still." % (
        len(events), len([n for n in events if n not in hooked])), ""]
    return "\n".join(lines)

OWNED_PREFIX = "advancements.btcf."

def merged_lang(mine):
    """The lang file is shared with other feature threads: keep every key that is not ours, replace ours."""
    old = json.loads(LANG.read_text()) if LANG.exists() else {}
    # keep every foreign key where it is, update our keys in place, append new keys of ours at the end:
    # a stable order means fewer merge conflicts between threads that all edit this file
    merged = {k: v for k, v in old.items() if not k.startswith(OWNED_PREFIX) or k in mine}
    for k, v in sorted(mine.items()):
        merged[k] = v
    indent = 2 if LANG.exists() and LANG.read_text().split("\n")[1].startswith('  "') else 1  # keep the file's current style
    return json.dumps(merged, indent=indent, ensure_ascii=False) + "\n"

def files():
    d, adv, lang, events = build()
    f = {}
    for k, v in adv.items():
        f[ADV_DIR / (k + ".json")] = json.dumps(v, indent=2) + "\n"
    f[LANG] = merged_lang(lang)
    for name, members in TAG_MEMBERS.items():
        if not members:
            continue  # empty here means "not ours": tools/extract_tags.py (BTWTags members) writes those tag files
        f[TAG_DIR / (name + ".json")] = json.dumps({"replace": False, "values": members}, indent=2) + "\n"
    f[EVENT_DOC] = event_doc(d, events)
    return f

def main():
    check = "--check" in sys.argv
    f = files()
    if check:
        bad = [str(p) for p, t in f.items() if not p.exists() or p.read_text() != t]
        existing = set(ADV_DIR.rglob("*.json")) if ADV_DIR.exists() else set()
        stale = [str(p) for p in existing if p not in f]
        if bad or stale:
            print("STALE:", bad[:5], stale[:5]); sys.exit(1)
        print("CHECK OK: %d generated files are current" % len(f)); return
    if ADV_DIR.exists():
        for p in ADV_DIR.rglob("*.json"): p.unlink()
    for p, t in f.items():
        p.parent.mkdir(parents=True, exist_ok=True); p.write_text(t)
    print("wrote %d files (%d advancements)" % (len(f), len([p for p in f if ADV_DIR in p.parents])))

if __name__ == "__main__":
    main()
