#!/usr/bin/env python3 -I
"""Food values and player death drops from BTW CE 3.1.1 (CC BY 4.0), for the port-food-death thread.

Reads (all under work/, never committed):
  - data/items.json (committed, our own extraction) for the BTW food items,
  - the decompiled `Item.<clinit>` of the server patch (vanilla foods that BTW redefines),
  - the decompiled stubs of FoodItem, HungerManager, CakeBlock and ServerPlayerEntity (scale, cake, death drops),
  - work/src (decompiled btw.*) for the classes that override getHungerRestored.
Writes data/food.json and data/death-drops.json (our own format, numbers and names only).

Usage: tools/extract_food.py [--check]
  needs work/ (run tools/decompile_btw.sh first); the stub dump goes to work/food-dump.
"""
import gzip, json, os, re, subprocess, sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
W = ROOT / "work"
DUMP = W / "food-dump"
JAVA = os.environ.get("JAVA17", "/usr/lib/jvm/java-17-openjdk-amd64/bin/java")

# BTW item classes whose getHungerRestored returns the stored value without the x3 (already in 0..60 points).
RAW_POINT_CLASSES = ["MushroomItem", "CocoaBeanItem", "SeedFoodItem", "HighResolutionFoodItem"]
MOB_EFFECT = {"field_3182": "hunger", "field_3184": "poison", "field_3175": "regeneration"}

# BTW 1.6.4 vanilla texture name -> 1.20.1 item ids that carry the same food. Everything else keeps vanilla 1.20.1 food
# (nutrition x 3 points, vanilla saturation modifier).
VANILLA_MAP = {
    "apple": ["minecraft:apple"],
    "mushroom_stew": ["minecraft:mushroom_stew"],
    "bread": ["minecraft:bread"],
    "porkchop_raw": ["minecraft:porkchop"],
    "porkchop_cooked": ["minecraft:cooked_porkchop"],
    "apple_golden": ["minecraft:golden_apple"],
    "fish_raw": ["minecraft:cod", "minecraft:salmon"],
    "fish_cooked": ["minecraft:cooked_cod", "minecraft:cooked_salmon"],
    "cookie": ["minecraft:cookie"],
    "melon": ["minecraft:melon_slice"],
    "seeds_pumpkin": ["minecraft:pumpkin_seeds"],
    "beef_raw": ["minecraft:beef"],
    "beef_cooked": ["minecraft:cooked_beef"],
    "chicken_raw": ["minecraft:chicken"],
    "chicken_cooked": ["minecraft:cooked_chicken"],
    "rotten_flesh": ["minecraft:rotten_flesh"],
    "spider_eye": ["minecraft:spider_eye"],
    "carrot": ["minecraft:carrot"],
    "potato": ["minecraft:potato"],
    "potato_baked": ["minecraft:baked_potato"],
    "potato_poisonous": ["minecraft:poisonous_potato"],
    "carrot_golden": ["minecraft:golden_carrot"],
    "pumpkin_pie": ["minecraft:pumpkin_pie"],
}
# Items the 1.6.4 table defines that have no 1.20.1 food counterpart in this mapping (kept for the record).
NOT_MAPPED_NOTE = "skull, potion, bucket of milk and other non-food items are not in the table"

CLINIT_RE = re.compile(r"class_1069\.field_\d+ = (.*?);\n", re.S)


def decompile(side, classes):
    DUMP.mkdir(parents=True, exist_ok=True)
    subprocess.run([sys.executable, "-I", str(ROOT / "tools" / "extract_mobs_patch_decompile.py"), side, str(DUMP)] + classes,
                   check=True, capture_output=True, text=True)


def read_stub(cls, kind_name):
    """Return the text of the decompiled stub whose method is kind_name (or whose index says so)."""
    d = DUMP / "out" / cls
    idx = {}
    for line in (d / "index.tsv").read_text().splitlines():
        parts = line.split("\t")
        idx[parts[0]] = parts
    out = {}
    for f in d.glob("*.java"):
        out[f.stem] = f.read_text()
    return out, idx


def find_stub(stubs, needle):
    hits = [t for t in stubs.values() if needle in t]
    if len(hits) != 1:
        raise SystemExit("expected exactly one stub with %r, found %d" % (needle, len(hits)))
    return hits[0]


def parse_effects(stmt):
    effects = []
    for m in re.finditer(r"\.method_3335\(class_860\.(field_\d+)\.field_\d+, (\d+), (\d+), ([\d.]+)F\)", stmt):
        effects.append({"effect": MOB_EFFECT[m.group(1)], "seconds": int(m.group(2)), "amplifier": int(m.group(3)),
                        "chance": float(m.group(4))})
    if ".setStandardFoodPoisoningEffect()" in stmt:
        effects.append({"effect": "hunger", "seconds": 60, "amplifier": 0, "chance": 0.5})
    if ".setIncreasedFoodPoisoningEffect()" in stmt:
        effects.append({"effect": "hunger", "seconds": 60, "amplifier": 0, "chance": 0.8})
    return effects


def parse_vanilla(clinit):
    """Foods defined in the patched Item.<clinit>. Returns {texture_name: record}."""
    out = {}
    for m in CLINIT_RE.finditer(clinit):
        stmt = m.group(1)
        tex = re.search(r'\.method_6325\("([a-z_]+)"\)', stmt)
        if not tex:
            continue
        name = tex.group(1)
        rec = None
        c = re.match(r"(?:\([\w.]+\))?new (class_1065|class_1066)\((\d+), (\d+), ([\d.]+)F, (true|false)\)", stmt)
        if c:
            rec = dict(java="FoodItem", healed=int(c.group(3)), sat=float(c.group(4)), wolf=c.group(5) == "true", raw=False)
        c = re.match(r"new FoodItem\((\d+), (\d+), ([\d.]+)F, (true|false), \"\w+\"(?:, (true|false))?\)", stmt)
        if c:
            rec = dict(java="FoodItem", healed=int(c.group(2)), sat=float(c.group(3)), wolf=c.group(4) == "true", raw=False,
                       zombies=c.group(5) == "true")
        c = re.match(r"new HighResolutionFoodItem\((\d+), (\d+), ([\d.]+)F, (true|false), \"\w+\"\)", stmt)
        if c:
            rec = dict(java="HighResolutionFoodItem", healed=int(c.group(2)), sat=float(c.group(3)), wolf=c.group(4) == "true", raw=True)
        c = re.match(r"new SeedFoodItem\((\d+), (\d+), ([\d.]+)F, ", stmt)
        if c:
            rec = dict(java="SeedFoodItem", healed=int(c.group(2)), sat=float(c.group(3)), wolf=False, raw=True)
        c = re.match(r"new MushroomSoupItem\((\d+), (\d+)\)", stmt)
        if c:
            rec = dict(java="MushroomSoupItem", healed=int(c.group(2)), sat=0.25, wolf=False, raw=False)
        if stmt.startswith("new RottenFleshItem("):
            rec = dict(java="RottenFleshItem", healed=3, sat=0.0, wolf=True, raw=False)  # values from RottenFleshItem.java
        if rec is None:
            continue
        rec["always_edible"] = ".method_3340()" in stmt
        rec["effects"] = parse_effects(stmt)
        if rec["java"] == "RottenFleshItem":
            rec["effects"].append({"effect": "hunger", "seconds": 60, "amplifier": 0, "chance": 0.8})
        out[name] = rec
    return out


def btw_foods():
    items = json.load(open(ROOT / "data" / "items.json"))["items"]
    reg = json.load(open(ROOT / "src" / "main" / "resources" / "btcf_registry" / "items.json"))["items"]
    bw2id = {r["bw"]: r["name"] for r in reg}
    out = []
    for it in items:
        f = it.get("food")
        if not f:
            continue
        raw = any(c in RAW_POINT_CLASSES for c in it["class_chain"])
        effects = []
        for e in f.get("effects", []):
            ref = str(e["potion"].get("ref", "")).split(".")
            eff = MOB_EFFECT.get(ref[1]) if len(ref) > 1 else None
            if eff is None:
                raise SystemExit("unmapped effect ref %s on %s" % (e["potion"], it["name"]))
            effects.append({"effect": eff, "seconds": int(e["duration"]), "amplifier": int(e["amplifier"]), "chance": float(e["probability"])})
        out.append({
            "btw_name": it["name"], "id": "btcf:" + bw2id[it["name"]], "class": it["class"],
            "hunger_healed": f["hunger_healed"], "points": f["hunger_healed"] * (1 if raw else 3),
            "points_scale": "raw (class overrides getHungerRestored)" if raw else "x3",
            "saturation": f["saturation_modifier"], "wolf_meat": bool(f.get("wolf_meat")),
            "zombies_consume": bool(f.get("zombies_consume")), "always_edible": bool(f.get("always_edible")),
            "effects": effects,
        })
    return out


def main():
    check = "--check" in sys.argv
    if not (W / "jar" / "output-server-release.patch").exists():
        raise SystemExit("work/ missing: run tools/decompile_btw.sh first")
    decompile("server", ["class_1069", "class_1065", "class_1001", "class_116", "class_798"])

    # --- scale (FoodItem, HungerManager) ---
    fi, _ = read_stub("class_1065", None)
    assert "return super.field_4199 * 3;" in find_stub(fi, "getHungerRestored")
    hm, _ = read_stub("class_1001", None)
    add = find_stub(hm, "Math.min(iFoodGain + super.field_4081, 60)")
    assert "iExcessFood * fFatMultiplier / 3.0F, 20.0F" in add
    assert "(super.field_4081 + 5) / 6 * 2.0F" in find_stub(hm, "private boolean shouldBurnFatBeforeHunger()")
    cake, _ = read_stub("class_116", None)
    ck = find_stub(cake, "private void eatCakeSliceLocal")
    m = re.search(r"method_3241\((\d+), ([\d.]+)F\)", ck)
    s = re.search(r"eatState >= (\d+)", ck)
    cake_rec = {"always_edible": True, "points": int(m.group(1)), "saturation": float(m.group(2)), "slices": int(s.group(1)),
                "source": "CakeBlock.eatCakeSliceLocal (patch), FoodValues.CAKE_SLICE_* are 4 and 1.0 but unused (read)"}

    # --- vanilla foods ---
    stubs, idx = read_stub("class_1069", None)
    clinit_id = [k for k, v in idx.items() if len(v) > 2 and v[2] == "<clinit>"][0]
    vanilla = parse_vanilla(stubs[clinit_id])
    overrides = []
    for tex, ids in VANILLA_MAP.items():
        r = vanilla.get(tex)
        if r is None:
            raise SystemExit("vanilla food %s not found in Item.<clinit>" % tex)
        for i in ids:
            overrides.append({"id": i, "btw_texture": tex, "java": r["java"], "hunger_healed": r["healed"],
                              "points": r["healed"] * (1 if r["raw"] else 3), "points_scale": "raw" if r["raw"] else "x3",
                              "saturation": r["sat"], "wolf_meat": r["wolf"], "always_edible": r["always_edible"],
                              "effects": r["effects"]})
    unmapped = sorted(set(vanilla) - set(VANILLA_MAP))

    food = {
        "_meta": {"generated_by": "tools/extract_food.py", "source": "BTW CE 3.1.1 (CC BY 4.0): FoodItem, HungerManager, CakeBlock, Item.<clinit> patches; btw.item.*",
                  "evidence": "(read) decompiled bytecode and source, no game run"},
        "scale": {
            "max_food": 60, "points_per_vanilla_shank": 3,
            "rule": "FoodItem.getHungerRestored returns hunger_healed * 3; classes MushroomItem, CocoaBeanItem, SeedFoodItem and HighResolutionFoodItem return hunger_healed unchanged (already points)",
            "excess_rule": "HungerManager.add: food = min(food + gain, 60); excess = gain - actual gain; saturation = min(saturation + excess * itemSaturation / 3, 20)",
            "eat_ticks": 32, "can_eat": "no while the Hunger effect is active; otherwise food below 60 or always_edible",
            "can_drink": "not while the Hunger effect is active",
        },
        "raw_point_classes": RAW_POINT_CLASSES,
        "cake": cake_rec,
        "btw_items": btw_foods(),
        "vanilla_overrides": overrides,
        "vanilla_foods_not_mapped": unmapped,
        "fallback": "every other food (other mods, 1.20.1-only vanilla foods): nutrition x 3 points, vanilla saturation modifier, vanilla effects",
        "note": NOT_MAPPED_NOTE,
    }

    # --- death drops ---
    sp, sidx = read_stub("class_798", None)
    head = find_stub(sp, "protected void checkForHeadDrop")
    mm = find_stub(sp, "private void dropMysteryMeat(int")
    n = int(re.search(r"nextInt\((\d+)\)", head).group(1))
    thr = int(re.search(r"iHeadChance < (\d+)", head).group(1))
    window = int(re.search(r">= (\d+)L", mm).group(1))
    base = int(re.search(r"iNumDropped = (\d+) \+ iFat", mm).group(1))
    fatdiv = int(re.search(r"getFatPenaltyLevel\(\) / (\d+)", mm).group(1))
    assert "iHeadChance = 0" in head and "damageSourceChoppingBlock" in head and "battleaxe" in head
    assert "this.hasHeadCrabbedSquid()" in mm and "ShouldBurningAnimalsDropCookedMeat" in mm
    drops = {
        "_meta": {"generated_by": "tools/extract_food.py", "source": "BTW CE 3.1.1 (CC BY 4.0): ServerPlayerEntity.customModDrops, dropMysteryMeat, checkForHeadDrop, PlayerEntity.dropHead",
                  "evidence": "(read) decompiled bytecode of the patch, no game run"},
        "called_from": "ServerPlayerEntity.onDeath, after the inventory drop and regardless of the keepInventory rule",
        "looting": "max(ambient looting modifier, killer player's looting enchantment level); the ambient modifier is not read (unknown)",
        "head": {"roll": "nextInt(%d) minus looting" % n, "roll_range": n, "drops_if_below": thr,
                 "forced_when": ["killer is a player holding the battleaxe", "the damage source is the chopping block (killer not a player)"],
                 "item": "skull, damage 3 (player head), SkullOwner = dead player's name"},
        "mystery_meat": {
            "skipped_if": ["the player has a head-crabbed squid"],
            "window_ticks": window,
            "drops_unless": "last hardcore spawn assignment is within the window (assignment time 0 or in the future counts as outside)",
            "item": {"default": "raw_mystery_meat", "bound_respawn_beacon_exists": "rotten_flesh",
                     "on_fire": {"if_param_ShouldBurningAnimalsDropCookedMeat": "cooked_mystery_meat", "else": "burned_meat"}},
            "item_priority": "beacon first, then on fire, then raw",
            "count": "%d + fatPenaltyLevel / %d (integer division), one item per drop call" % (base, fatdiv),
            "base_count": base, "fat_divisor": fatdiv,
        },
    }
    if check:
        for fn, obj in (("food.json", food), ("death-drops.json", drops)):
            if json.load(open(ROOT / "data" / fn)) != obj:
                raise SystemExit("data/%s differs from the extraction" % fn)
        print("CHECK OK")
        return
    (ROOT / "data" / "food.json").write_text(json.dumps(food, indent=1) + "\n")
    (ROOT / "data" / "death-drops.json").write_text(json.dumps(drops, indent=1) + "\n")
    print("btw food items:", len(food["btw_items"]), "vanilla overrides:", len(overrides), "vanilla foods not mapped:", unmapped)
    print("death drops: head 1/%d (<%d), window %d, count %d + fat/%d" % (n, thr, window, base, fatdiv))


if __name__ == "__main__":
    main()
