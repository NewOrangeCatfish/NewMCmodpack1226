#!/usr/bin/env python3
"""The pickaxe ladder's ores: textures (our own drawings), models, names, loot, tags, world generation, and the data pack
`btcf_ladder` that switches the ladder on. The pack is only added when Tinkers' Construct is loaded (ladder/Ladder.java),
so without Tinkers nothing here changes how the game plays.

Run from the repo root: python3 -I tools/gen_ladder.py   (needs Pillow)
Shared files (tags, lang) are merged, never overwritten.
"""
import json
import pathlib
import random

ROOT = pathlib.Path(__file__).resolve().parent.parent
RES = ROOT / "src/main/resources"
MOD = "btcf"
PACK = RES / "btcf_ladder"
PACK_DATA = PACK / "data"

# block id, name, ore key, base texture (referenced by name, never copied), raw item
ORES = [
    ("tin_ore", "Tin Ore", "tin", "minecraft:block/stone", "raw_tin"),
    ("deepslate_tin_ore", "Deepslate Tin Ore", "tin", "minecraft:block/deepslate", "raw_tin"),
    ("deep_iron_ore", "Deep Iron Ore", "deep_iron", "minecraft:block/deepslate", "raw_deep_iron"),
    ("manganese_ore", "Manganese Ore", "manganese", f"{MOD}:block/deep_strata_stone", "raw_manganese"),
    ("mithril_ore", "Mithril Ore", "mithril", f"{MOD}:block/deep_strata_stone", "raw_mithril"),
    ("ardite_ore", "Ardite Ore", "ardite", "minecraft:block/netherrack", "raw_ardite"),
    ("adamantium_ore", "Adamantium Ore", "adamantium", "minecraft:block/netherrack", "raw_adamantium"),
]

# metal key -> (display name, dark, mid, light)
METALS = {
    "tin": ("Tin", (104, 122, 134), (172, 190, 200), (224, 236, 242)),
    "bronze": ("Bronze", (112, 70, 32), (184, 124, 62), (238, 188, 112)),
    "deep_iron": ("Deep Iron", (38, 44, 92), (84, 96, 164), (150, 164, 226)),
    "manganese": ("Manganese", (96, 44, 70), (166, 88, 118), (224, 150, 172)),
    "mithril": ("Mithril", (52, 128, 140), (130, 212, 218), (222, 252, 250)),
    "ardite": ("Ardite", (134, 58, 12), (226, 118, 30), (255, 190, 84)),
    "adamantium": ("Adamantium", (58, 20, 84), (128, 62, 168), (204, 150, 236)),
}
RAW = ["tin", "deep_iron", "manganese", "mithril", "ardite", "adamantium"]
INGOTS = ["tin", "bronze", "deep_iron", "manganese", "mithril", "ardite", "adamantium"]


def dump(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, indent=2) + "\n")


def insert(path, closing, lines):
    """Adds lines before the last closing bracket and leaves the rest of a shared file byte for byte as it was."""
    text = path.read_text()
    end = text.rindex(closing)
    head = text[:end].rstrip()
    sep = "" if head.endswith(("{", "[")) else ","
    path.write_text(head + sep + "\n" + ",\n".join(lines) + "\n" + text[end:].lstrip(" ") if lines else text)


def merge_values(path, values):
    """Tag file: union with whatever is already there."""
    if not path.exists():
        dump(path, {"replace": False, "values": values})
        return
    old = json.loads(path.read_text())["values"]
    insert(path, "]", [f"    {json.dumps(v)}" for v in values if v not in old])


# ---------------------------------------------------------------- art

def speck_overlay(metal, seed):
    """Transparent 16x16 with a few ore lumps; drawn over the rock texture."""
    from PIL import Image
    _, dark, mid, light = METALS[metal]
    rnd = random.Random(seed)
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    centres = [(4, 4), (11, 3), (8, 9), (3, 12), (12, 12)]
    for cx, cy in centres:
        cx += rnd.randint(-1, 1)
        cy += rnd.randint(-1, 1)
        cells = {(cx, cy), (cx + 1, cy), (cx, cy + 1), (cx + 1, cy + 1)}
        for _ in range(3):
            x, y = rnd.choice(sorted(cells))
            cells.add((x + rnd.choice((-1, 0, 1)), y + rnd.choice((-1, 0, 1))))
        cells = {(x, y) for x, y in cells if 0 <= x < 16 and 0 <= y < 16}
        for x, y in cells:
            col = mid
            if (x, y + 1) not in cells and (x + 1, y) not in cells:
                col = dark
            elif (x - 1, y) not in cells and (x, y - 1) not in cells:
                col = light
            elif (x, y + 1) not in cells:
                col = dark
            im.putpixel((x, y), col + (255,))
    return im


SHAPES = {
    # o outline, d dark, m mid, l light
    "raw": [
        "................",
        "................",
        "......oooo......",
        "....oollmmo.....",
        "...olllmmmmoo...",
        "...olmmmdmmmmo..",
        "..olmmmdddmmmo..",
        "..ommmmmdmmldo..",
        "..ommdmmmmllddo.",
        "...odddmmmmmddo.",
        "...oddmmmdmmddo.",
        "....oddmdddmdo..",
        ".....oodddddo...",
        ".......oooo.....",
        "................",
        "................",
    ],
    "ingot": [
        "................",
        "................",
        "................",
        "................",
        ".........oooo...",
        ".......oollllo..",
        ".....oolllllmo..",
        "...oolllllmmdo..",
        "..olllllmmmddo..",
        "..ommmmmmmddoo..",
        "..ommmmmddoo....",
        "..odddddoo......",
        "...ooooo........",
        "................",
        "................",
        "................",
    ],
}


def item_art(shape, metal):
    from PIL import Image
    _, dark, mid, light = METALS[metal]
    outline = tuple(v // 2 for v in dark)
    colours = {"o": outline, "d": dark, "m": mid, "l": light}
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(SHAPES[shape]):
        for x, ch in enumerate(row):
            if ch in colours:
                im.putpixel((x, y), colours[ch] + (255,))
    return im


def textures():
    block_dir = RES / f"assets/{MOD}/textures/block"
    item_dir = RES / f"assets/{MOD}/textures/item"
    block_dir.mkdir(parents=True, exist_ok=True)
    item_dir.mkdir(parents=True, exist_ok=True)
    seeds = {"tin": 11, "deep_iron": 23, "manganese": 37, "mithril": 41, "ardite": 53, "adamantium": 67}
    for metal, seed in seeds.items():
        speck_overlay(metal, seed).save(block_dir / f"ladder_{metal}_overlay.png")
    for metal in RAW:
        item_art("raw", metal).save(item_dir / f"raw_{metal}.png")
    for metal in INGOTS:
        item_art("ingot", metal).save(item_dir / f"{metal}_ingot.png")


# ---------------------------------------------------------------- models, names, loot

def overlay_model(base, metal):
    cube = lambda tex: {"from": [0, 0, 0], "to": [16, 16, 16], "faces": {
        f: {"texture": tex, "cullface": f} for f in ("down", "up", "north", "south", "west", "east")}}
    return {"parent": "minecraft:block/block", "render_type": "minecraft:cutout",
            "textures": {"particle": base, "base": base, "specks": f"{MOD}:block/ladder_{metal}_overlay"},
            "elements": [cube("#base"), cube("#specks")]}


def ore_loot(block, raw):
    silk = {"condition": "minecraft:match_tool",
            "predicate": {"enchantments": [{"enchantment": "minecraft:silk_touch", "levels": {"min": 1}}]}}
    return {"type": "minecraft:block", "pools": [{"rolls": 1.0, "bonus_rolls": 0.0, "entries": [{
        "type": "minecraft:alternatives", "children": [
            # the tool test comes on both entries: TNT, creepers and pistons carry no tool and get nothing
            {"type": "minecraft:item", "conditions": [{"condition": "btcf:correct_tool"}, silk], "name": f"{MOD}:{block}"},
            {"type": "minecraft:item", "conditions": [{"condition": "btcf:correct_tool"}], "name": f"{MOD}:{raw}", "functions": [
                {"function": "minecraft:apply_bonus", "enchantment": "minecraft:fortune", "formula": "minecraft:ore_drops"},
                {"function": "minecraft:explosion_decay"}]}]}]}]}


def blocks_and_items():
    assets = RES / f"assets/{MOD}"
    lang_path = assets / "lang/en_us.json"
    lang = {}
    for block, name, metal, base, raw in ORES:
        dump(assets / f"blockstates/{block}.json", {"variants": {"": {"model": f"{MOD}:block/{block}"}}})
        dump(assets / f"models/block/{block}.json", overlay_model(base, metal))
        dump(assets / f"models/item/{block}.json", {"parent": f"{MOD}:block/{block}"})
        dump(RES / f"data/{MOD}/loot_tables/blocks/{block}.json", ore_loot(block, raw))
        lang[f"block.{MOD}.{block}"] = name
    for metal in RAW:
        lang[f"item.{MOD}.raw_{metal}"] = f"Raw {METALS[metal][0]}"
        dump(assets / f"models/item/raw_{metal}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{MOD}:item/raw_{metal}"}})
    for metal in INGOTS:
        lang[f"item.{MOD}.{metal}_ingot"] = f"{METALS[metal][0]} Ingot"
        dump(assets / f"models/item/{metal}_ingot.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{MOD}:item/{metal}_ingot"}})
    for metal in ("deep_iron", "manganese", "mithril", "ardite", "adamantium"):
        lang[f"fluid_type.{MOD}.molten_{metal}"] = f"Molten {METALS[metal][0]}"
    lang[f"tooltip.{MOD}.miner_ladder_ores"] = "Leaves pickaxe-locked ores in the ground. Mine those with a pickaxe."
    old = json.loads(lang_path.read_text())
    insert(lang_path, "}", [f"  {json.dumps(k)}: {json.dumps(v)}" for k, v in lang.items() if k not in old])


def shared_tags():
    merge_values(RES / "data/minecraft/tags/blocks/mineable/pickaxe.json", [f"{MOD}:{o[0]}" for o in ORES])
    keys = sorted({o[2] for o in ORES})
    for kind in ("blocks", "items"):
        for metal in keys:
            merge_values(RES / f"data/forge/tags/{kind}/ores/{metal}.json", [f"{MOD}:{o[0]}" for o in ORES if o[2] == metal])
        merge_values(RES / f"data/forge/tags/{kind}/ores.json", [f"#forge:ores/{m}" for m in keys])
    for metal in INGOTS:
        merge_values(RES / f"data/forge/tags/items/ingots/{metal}.json", [f"{MOD}:{metal}_ingot"])
    merge_values(RES / "data/forge/tags/items/ingots.json", [f"#forge:ingots/{m}" for m in INGOTS])
    for metal in RAW:
        merge_values(RES / f"data/forge/tags/items/raw_materials/{metal}.json", [f"{MOD}:raw_{metal}"])
    merge_values(RES / "data/forge/tags/items/raw_materials.json", [f"#forge:raw_materials/{m}" for m in RAW])


# ---------------------------------------------------------------- the switch: data pack btcf_ladder

def pack_tags():
    def tag(ns, name, values, remove=None):
        dump(PACK_DATA / f"{ns}/tags/blocks/{name}.json",
             {"replace": False, "values": values, **({"remove": remove} if remove else {})})

    b = lambda *ids: [f"{MOD}:{i}" for i in ids]
    vanilla = lambda *ids: [f"minecraft:{i}" for i in ids]
    optional = lambda i: {"id": i, "required": False}
    iron_ores = vanilla("iron_ore", "deepslate_iron_ore") + b("deep_strata_iron_ore")
    steel_ore = b("nm_steel_ore", "nm_deepslate_steel_ore", "nm_deep_strata_steel_ore")

    tag(MOD, "needs_ladder_copper", b("tin_ore", "deepslate_tin_ore"))
    tag(MOD, "needs_ladder_bronze", iron_ores + vanilla("deepslate"))
    tag("minecraft", "needs_iron_tool", b("deep_iron_ore") + vanilla("lapis_ore", "deepslate_lapis_ore") + b("deep_strata_lapis_ore"),
        # deepslate now needs bronze and the deepest rock deep iron, so both leave the iron list
        remove=vanilla("deepslate") + b("deep_strata_stone"))
    tag(MOD, "needs_ladder_deep_iron", b("manganese_ore", "deep_strata_stone"))
    tag("minecraft", "needs_diamond_tool", [optional("tconstruct:cobalt_ore")])
    tag(MOD, "needs_ladder_cobalt", b("mithril_ore"))
    tag(MOD, "needs_ladder_mithril", b("ardite_ore"))
    tag(MOD, "needs_ladder_manyullyn", vanilla("ancient_debris"))
    tag("forge", "needs_netherite_tool", b("adamantium_ore"))
    # Nightmare steel ore gives the top metal, so it waits for the last Tinkers pickaxe
    tag(MOD, "needs_ladder_adamantium", steel_ore)

    # every block a too weak pickaxe hit should leave standing (the player hints read this tag)
    tag(MOD, "ladder_gated",
        b("tin_ore", "deepslate_tin_ore", "deep_iron_ore", "manganese_ore", "mithril_ore", "ardite_ore", "adamantium_ore")
        + iron_ores + vanilla("deepslate", "gold_ore", "deepslate_gold_ore", "diamond_ore", "deepslate_diamond_ore",
                              "redstone_ore", "deepslate_redstone_ore", "lapis_ore", "deepslate_lapis_ore",
                              "emerald_ore", "deepslate_emerald_ore", "obsidian", "ancient_debris")
        + b("deep_strata_stone", "deep_strata_gold_ore", "deep_strata_diamond_ore", "deep_strata_redstone_ore",
            "deep_strata_lapis_ore", "deep_strata_emerald_ore", "nm_undercobble")
        + steel_ore + [optional("tconstruct:cobalt_ore")])

    # the ores among them (no rock, no obsidian): Mekanism's Digital Miner leaves these in the ground, since it would take
    # every one with only an iron pickaxe's worth of progress behind it (owner, 2027-01-02). It still digs around them.
    gated = json.loads((PACK_DATA / f"{MOD}/tags/blocks/ladder_gated.json").read_text())["values"]
    rock = set(vanilla("deepslate", "obsidian") + b("deep_strata_stone", "nm_undercobble"))
    tag(MOD, "ladder_ores", [v for v in gated if not (isinstance(v, str) and v in rock)])
    tag("mekanism", "miner_blacklist", [f"#{MOD}:ladder_ores"])


def pack_loot():
    """Bronze counts as iron level for ore drops: the "iron tier" test of the ore tables asks iron ore, not diamond ore.
    Iron and gold also stop dropping without a tool, so TNT and creepers cannot skip the pickaxe."""
    held = {"condition": "minecraft:match_tool", "predicate": {}}
    n = 0
    for source in sorted((RES / "data").glob("*/loot_tables/blocks/*_ore.json")):
        text = source.read_text()
        if '"btcf:tool_can_harvest"' not in text:
            continue
        changed = json.dumps(json.loads(text)).replace('"block": "minecraft:diamond_ore"', '"block": "minecraft:iron_ore"')
        table = json.loads(changed)
        if "coal" not in source.name:
            for entry in table["pools"][0]["entries"][0]["children"][1:]:
                entry["conditions"] = entry.get("conditions", []) + [held]
        dump(PACK / source.relative_to(RES), table)
        n += 1
    assert n >= 8, n
    # Tinkers' cobalt ore (its own table plus the "a tool was held" test), so TNT cannot skip the steel pickaxe
    silk = {"condition": "minecraft:match_tool",
            "predicate": {"enchantments": [{"enchantment": "minecraft:silk_touch", "levels": {"min": 1}}]}}
    dump(PACK_DATA / "tconstruct/loot_tables/blocks/cobalt_ore.json", {"type": "minecraft:block", "pools": [{
        "rolls": 1.0, "bonus_rolls": 0.0, "entries": [{"type": "minecraft:alternatives", "children": [
            {"type": "minecraft:item", "conditions": [silk], "name": "tconstruct:cobalt_ore"},
            {"type": "minecraft:item", "conditions": [held], "name": "tconstruct:raw_cobalt", "functions": [
                {"function": "minecraft:apply_bonus", "enchantment": "minecraft:fortune", "formula": "minecraft:ore_drops"},
                {"function": "minecraft:explosion_decay"}]}]}]}]})


# feature, vein size, tries per chunk, lowest y, highest y, rock it replaces (measured, docs/threads/ladder-ore-spawn.md)
VEINS = [
    ("ladder_manganese", "manganese_ore", 8, 3, -58, -40, "deepslate"),
    ("ladder_deep_iron", "deep_iron_ore", 7, 4, -40, -16, "deepslate"),
    ("ladder_mithril", "mithril_ore", 8, 2, -58, -40, "deepslate"),
    ("ladder_ardite", "ardite_ore", 7, 7, 10, 58, "netherrack"),
    ("ladder_adamantium", "adamantium_ore", 6, 3, 8, 24, "netherrack"),
    ("ladder_debris", "minecraft:ancient_debris", 4, 1, 8, 24, "netherrack"),
]
# Mekanism 10.4's own tin, which ours replaces: same vein sizes, tries and heights (read from its OreType.TIN).
TIN_VEINS = [
    ("ladder_tin_small", 4, 14, "trapezoid", -20, 94),
    ("ladder_tin_large", 9, 12, "trapezoid", -32, 72),
]

STONE = {"predicate_type": "minecraft:tag_match", "tag": "minecraft:stone_ore_replaceables"}
DEEPSLATE = {"predicate_type": "minecraft:tag_match", "tag": "minecraft:deepslate_ore_replaceables"}
NETHERRACK = {"predicate_type": "minecraft:block_match", "block": "minecraft:netherrack"}


def height(kind, lo, hi):
    return {"type": "minecraft:height_range", "height": {
        "type": f"minecraft:{kind}", "min_inclusive": {"absolute": lo}, "max_inclusive": {"absolute": hi}}}


def feature(name, size, targets, count, height_mod):
    dump(RES / f"data/{MOD}/worldgen/configured_feature/{name}.json",
         {"type": "minecraft:ore", "config": {"size": size, "discard_chance_on_air_exposure": 0.0, "targets": targets}})
    dump(RES / f"data/{MOD}/worldgen/placed_feature/{name}.json", {"feature": f"{MOD}:{name}", "placement": [
        {"type": "minecraft:count", "count": count}, {"type": "minecraft:in_square"}, height_mod, {"type": "minecraft:biome"}]})


def fluid_tags():
    for metal in ("deep_iron", "manganese", "mithril", "ardite", "adamantium"):
        dump(PACK_DATA / f"forge/tags/fluids/molten_{metal}.json",
             {"replace": False, "values": [f"{MOD}:molten_{metal}", f"{MOD}:flowing_molten_{metal}"]})


def worldgen():
    state = lambda b: {"Name": b if ":" in b else f"{MOD}:{b}"}
    for name, block, size, tries, lo, hi, rock in VEINS:
        target = DEEPSLATE if rock == "deepslate" else NETHERRACK
        feature(name, size, [{"target": target, "state": state(block)}], tries, height("uniform", lo, hi))
    for name, size, tries, kind, lo, hi in TIN_VEINS:
        feature(name, size, [{"target": STONE, "state": state("tin_ore")}, {"target": DEEPSLATE, "state": state("deepslate_tin_ore")}],
                tries, height(kind, lo, hi))
    modifiers = {
        "add_ladder_overworld": ("#minecraft:is_overworld",
                                 [n for n, *_, rock in VEINS if rock == "deepslate"] + [t[0] for t in TIN_VEINS]),
        "add_ladder_nether": ("#minecraft:is_nether", [n for n, *_, rock in VEINS if rock == "netherrack"]),
    }
    for name, (biomes, features) in modifiers.items():
        dump(PACK_DATA / f"{MOD}/forge/biome_modifier/{name}.json", {
            "type": "forge:add_features", "biomes": biomes, "features": [f"{MOD}:{f}" for f in features], "step": "underground_ores"})
    dump(PACK_DATA / f"{MOD}/forge/biome_modifier/remove_mekanism_tin.json", {
        "forge:conditions": [{"type": "forge:mod_loaded", "modid": "mekanism"}],
        "type": "forge:remove_features", "biomes": "#mekanism:spawn_ores",
        "features": ["mekanism:ore_tin_small", "mekanism:ore_tin_large"], "steps": "underground_ores"})
    dump(PACK / "pack.mcmeta", {"pack": {"pack_format": 15, "description": "Better Than Catfish pickaxe ladder"}})


def main():
    textures()
    blocks_and_items()
    shared_tags()
    pack_tags()
    pack_loot()
    fluid_tags()
    worldgen()
    print("ladder data written")


if __name__ == "__main__":
    main()
