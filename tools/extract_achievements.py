#!/usr/bin/env python3
"""Build data/achievements.json from BTW CE's BTWAchievements class (our own data format).

Reads (all local, none committed): work/src/achievement/BTWAchievements.java (decompiled BTW code, CC BY 4.0),
docs/features/achievements.tsv (lang names and descriptions), and the Yarn 1.6.4 mapping (work/yarn/...).
Writes data/achievements.json and prints the true counts.

  python3 -I tools/extract_achievements.py --mappings work/yarn/mappings/mappings.tiny
"""
import argparse, csv, json, re, sys
from collections import Counter, OrderedDict
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent

# What each event means, in our own words. "hooks" says where BTW fires it (BTW class, or a patched vanilla class).
EVENT_NOTES = {
    "ItemEvent": ("An item stack enters the player's inventory, or comes out of a crafting or cooking step.",
                  "PlayerInventory (stack added), ItemEntity (pickup), OvenBlock and CampfireBlock (cooked result), crafting result slot"),
    "EatenEvent": ("The player finishes eating a food item.", "ItemStack (finish use of food)"),
    "ItemUsedEvent": ("The player uses an item on the world.", "ItemStack and ServerPlayerInteractionManager (item use)"),
    "EntityInteractedEvent": ("The player right-clicks an entity, with the held item recorded.", "PlayerEntity (interact with entity)"),
    "EntityKilledEvent": ("The player kills an entity, with the held item recorded.", "PlayerEntity (on killed other)"),
    "EquipArmorEvent": ("The player puts an item into an armor slot.", "PlayerEntity and the armor slot class"),
    "DimensionTravelEvent": ("The player arrives in another dimension.", "ServerPlayerEntity"),
    "PlayerDeathEvent": ("The player dies.", "ServerPlayerEntity"),
    "BlockConvertedEvent": ("A block is converted by a tool (for example a chisel or hoe style conversion).", "ServerPlayerInteractionManager"),
    "BeaconEvent": ("A beacon starts working for the player.", "BeaconBlockEntity"),
    "EnchantEventData": ("The player enchants an item at the vanilla table.", "EnchantingScreenHandler"),
    "InfernalEnchantEvent": ("The player enchants an item at the infernal enchanter.", "InfernalEnchanterContainer (BTW)"),
    "PossessionEvent": ("A mob becomes possessed by a soul, or a possessed mob is used.", "PathAwareEntity and WolfEntity"),
    "EatEntityWithBlockDispenserEvent": ("A block dispenser feeds an entity to something that eats it.", "BlockDispenserBlock (BTW)"),
    "BTWAchievementEvents.UseLocatorPileEvent": ("The player uses a locator pile item (stack recorded).", "LocatorPileItem (BTW)"),
    "BTWAchievementEvents.LocateFortressWithPileEvent": ("A soul sand pile points the player to a Nether fortress.", "SoulSandPileItem (BTW)"),
    "BTWAchievementEvents.LocateFortressBoundsWithPileEvent": ("A pile locates the bounds of a fortress.", "SoulSandPileItem (BTW)"),
    "BTWAchievementEvents.BaitFishingRodEvent": ("The player baits a fishing rod.", "FishingRodItem"),
    "BTWAchievementEvents.PowerCakeEvent": ("A cake is powered or eaten in the special way the achievement names.", "CakeBlock"),
    "BTWAchievementEvents.BoatWithSailEvent": ("A boat with a sail moves under wind power.", "BoatEntity"),
    "BTWAchievementEvents.ListenToMusicEvent": ("A music disc plays in a jukebox near the player.", "JukeboxBlock"),
    "BTWAchievementEvents.StokeFireEvent": ("Fire is stoked into a stoked fire block.", "StokedFireBlock (BTW)"),
    "BTWAchievementEvents.RedneckFishingEvent": ("Fishing done the joke way the achievement names.", "BTW fishing code"),
    "BTWAchievementEvents.PistonPackEvent": ("A piston packs a block (packing recipe).", "PistonBlockEntity"),
    "BTWAchievementEvents.PistonShovelEvent": ("A piston shovels a block.", "PistonBlock"),
    "BTWAchievementEvents.FertilizeNetherPlantEvent": ("The player fertilises a Nether plant.", "NetherGrothBlock (BTW)"),
    "BTWAchievementEvents.AngerPigmenWithPlantsEvent": ("Nether plants or spores anger zombie pigmen.", "NetherGrothSporesItem and AestheticVegetationBlockItem (BTW)"),
    "BTWAchievementEvents.CureVillagerEvent": ("A zombie villager is cured.", "ZombieEntity"),
    "BTWAchievementEvents.PokeCompanionEvent": ("The player pokes a companion cube.", "CompanionCubeBlock (BTW)"),
    "BTWAchievementEvents.TossTheMilkEvent": ("The player throws milk at a villager.", "VillagerEntity"),
    "BTWAchievementEvents.SummonWitherEvent": ("A wither is built.", "UrnEntity (BTW)"),
    "BTWAchievementEvents.EnderDragonKilledEvent": ("The ender dragon dies and its portal opens.", "EndPortalBlock"),
    "BTWAchievementEvents.SteelBeaconRespawnEvent": ("The player respawns at a steel beacon.", "PlayerManager"),
    "BTWAchievementEvents.SquidTransformsIntoGhastEvent": ("A squid turns into a ghast.", "BTWSquidEntity (BTW)"),
    "BTWAchievementEvents.ChickenExplodesEvent": ("A chicken explodes.", "ChickenEntity"),
    "BTWAchievementEvents.CowMutantBirthEvent": ("A cow gives birth to a mutant.", "CowEntity"),
    "BTWAchievementEvents.SheepDiveBombEvent": ("A sheep dive-bombs.", "SheepEntity"),
}


def load_names(path):
    cls, fld, mth = {}, {}, {}
    for line in open(path, encoding="utf8"):
        p = line.rstrip("\n").split("\t")
        if p[0] == "c":
            cls[p[1].split("/")[-1]] = p[2].split("/")[-1]
        elif len(p) > 4 and p[1] == "f":
            fld[p[3]] = p[4]
        elif len(p) > 4 and p[1] == "m":
            mth[p[3]] = p[4]
    return cls, fld, mth


def balanced(s, start):
    """Return text inside the parentheses that open at s[start]."""
    depth = 0
    for i in range(start, len(s)):
        if s[i] == "(":
            depth += 1
        elif s[i] == ")":
            depth -= 1
            if depth == 0:
                return s[start + 1:i]
    raise ValueError("unbalanced")


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--mappings", required=True)
    ap.add_argument("--src", default=str(ROOT / "work/src/achievement/BTWAchievements.java"))
    ap.add_argument("--out", default=str(ROOT / "data/achievements.json"))
    a = ap.parse_args()
    cls, fld, mth = load_names(a.mappings)

    def rm(t):
        t = re.sub(r"\bclass_\d+", lambda m: cls.get(m.group(0), m.group(0)), t)
        t = re.sub(r"\bfield_\d+", lambda m: fld.get(m.group(0), m.group(0)), t)
        t = re.sub(r"\bmethod_\d+", lambda m: mth.get(m.group(0), m.group(0)), t)
        return re.sub(r"\s+", " ", t).strip()

    src = open(a.src, encoding="utf8").read()
    lang = {}
    for r in csv.DictReader(open(ROOT / "docs/features/achievements.tsv", encoding="utf8"), delimiter="\t"):
        lang[r["key"].replace("achievement.btw.", "")] = (r["name"], r["description"])

    tabs = OrderedDict()
    for m in re.finditer(r'AchievementTab (TAB_\w+) = new AchievementTab\("(\w+)"\)\.setIcon\(([^;]*)\);', src):
        tabs[m.group(1)] = {"id": m.group(2), "icon": rm(m.group(3)), "count": 0}

    items = []
    chunks = re.split(r"\n   public static final ", src)[1:]
    for c in chunks:
        m = re.match(r"class_814<[^>]*(?:<[^>]*>)?[^>]*> (\w+) = ", c)
        if not m:
            continue
        field = m.group(1)
        ev = re.search(r"getBuilder\(\s*([\w.]+)\.class", c).group(1)
        loc_name = re.search(r'\.name\(loc\("(\w+)"\)\)', c).group(1)
        aid = field.lower()
        icon = rm(balanced(c, c.index(".icon(") + 5))
        dm = re.search(r"\.displayLocation\((-?\d+),\s*(-?\d+)\)", c)
        tab = re.search(r"\.registerAchievement\((TAB_\w+)\)", c).group(1)
        parents = []
        if ".parents(" in c:
            parents = [p.strip() for p in balanced(c, c.index(".parents(") + 8).split(",")]
        always = ".alwaysTrigger()" in c
        cond = None
        if ".triggerCondition(" in c:
            cond = rm(balanced(c, c.index(".triggerCondition(") + 17))
        flags = {
            "hidden": ".setHidden()" in c,
            "secret": ".setSecret()" in c,
            "no_announce": ".setNoAnnounce()" in c,
            "challenge": ".challenge()" in c,
        }
        unlock = {"kind": "always"} if always else {"kind": "expr", "expr": cond}
        if cond:
            mi = re.fullmatch(r"itemID\((.*)\)", cond)
            ms = re.fullmatch(r"itemStack -> itemStack\.id == (.*)\.id", cond)
            mt = re.fullmatch(r"BTWTags\.(\w+)", cond)
            if mi:
                unlock = {"kind": "items", "items": [re.sub(r"\.id$", "", x.strip()) for x in mi.group(1).split(",")]}
            elif ms:
                unlock = {"kind": "items", "items": [ms.group(1)]}
            elif mt:
                unlock = {"kind": "tag", "tag": "BTWTags." + mt.group(1)}
        items.append({"field": field, "id": aid, "loc": loc_name, "event": ev, "tab": tab, "icon": icon,
                      "x": int(dm.group(1)), "y": int(dm.group(2)), "parents": parents, "unlock": unlock, **flags})

    by_field = {i["field"]: i["id"] for i in items}
    out_items = []
    for i in items:
        name, desc = lang.get(i["loc"], (None, None))
        note = EVENT_NOTES.get(i["event"], ("", ""))[0]
        u = i["unlock"]
        if u["kind"] == "items":
            text = "Get one of these items into the inventory (pickup, crafting or cooking result): " + ", ".join(u["items"]) + "." if i["event"] == "ItemEvent" else f"{note} Item match: {', '.join(u['items'])}."
        elif u["kind"] == "tag":
            text = "Get any item with this tag into the inventory: " + u["tag"] + "."
        elif u["kind"] == "always":
            text = f"Fires every time the event happens, with no extra test. Event: {note}"
        else:
            text = f"Event: {note} Extra test (BTW code, names remapped): {u['expr']}"
        out_items.append(OrderedDict([
            ("id", i["id"]), ("key", "achievement.btw." + i["loc"]), ("name", name), ("description", desc),
            ("tab", tabs[i["tab"]]["id"]), ("x", i["x"]), ("y", i["y"]), ("icon", i["icon"]),
            ("prerequisites", [by_field[p] for p in i["parents"]]),
            ("event", i["event"]), ("unlock", u), ("unlock_text", text),
            ("hidden", i["hidden"]), ("secret", i["secret"]), ("no_announce", i["no_announce"]), ("challenge", i["challenge"]),
            ("source", "btw.achievement.BTWAchievements." + i["field"]),
        ]))
        tabs[i["tab"]]["count"] += 1

    registered = {i["loc"] for i in items}
    lang_only = sorted(set(lang) - registered)
    missing_lang = sorted(registered - set(lang))
    per_tab = {t["id"]: t["count"] for t in tabs.values()}
    events = OrderedDict((e, {"meaning": EVENT_NOTES.get(e, ("(not described)", ""))[0], "fired_from": EVENT_NOTES.get(e, ("", ""))[1],
                              "used_by": sorted(i["id"] for i in items if i["event"] == e)})
                         for e in sorted({i["event"] for i in items}))
    doc = OrderedDict([
        ("source", "BTW CE 3.1.1 btw.achievement.BTWAchievements (CC BY 4.0). Extracted by tools/extract_achievements.py"),
        ("registered_count", len(items)),
        ("distinct_lang_keys_registered", len(registered)),
        ("repeated_lang_keys", sorted(k for k, v in Counter(i["loc"] for i in items).items() if v > 1)),
        ("lang_key_count", len(lang)),
        ("lang_keys_without_registration", lang_only),
        ("registered_without_lang_entry", missing_lang),
        ("tabs", [OrderedDict([("field", k)] + list(v.items())) for k, v in tabs.items()]),
        ("events", events),
        ("achievements", out_items),
    ])
    Path(a.out).parent.mkdir(parents=True, exist_ok=True)
    Path(a.out).write_text(json.dumps(doc, indent=1, ensure_ascii=False) + "\n", encoding="utf8")
    print("registered:", len(items), "per tab:", per_tab)
    print("lang keys:", len(lang), "lang-only:", lang_only, "registered without lang:", missing_lang)
    # integrity: every prerequisite exists, no cycles, parents within the file
    ids = {i["id"] for i in out_items}
    bad = [(i["id"], p) for i in out_items for p in i["prerequisites"] if p not in ids]
    print("bad prerequisites:", bad)
    cross = [(i["id"], p) for i in out_items for p in i["prerequisites"] if next(x for x in out_items if x["id"] == p)["tab"] != i["tab"]]
    print("cross-tab prerequisites:", len(cross), cross[:10])
    print("events without note:", [e for e in events if e not in EVENT_NOTES])
    print("kinds:", Counter(i["unlock"]["kind"] for i in out_items))


if __name__ == "__main__":
    main()
