#!/usr/bin/env python3
"""Generates the data and asset JSON for the deep strata block and its eight ore variants.

Run from the repo root: python3 -I tools/gen_strata_data.py
Reads textures from work/jar (the BTW CE jar unpacked by tools/decompile_btw.sh, gitignored) ONLY when --textures is given.
Own script. Shared files (tags, lang) are merged, never overwritten.
"""
import json, pathlib, sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
RES = ROOT / "src/main/resources"
MOD = "btcf"

# name, vanilla block ids replaced by the variant, drop item, loot kind, mining tier tag (None = any pickaxe)
ORES = [
    ("coal", ["coal_ore", "deepslate_coal_ore"], "coal", "tiered", None),
    ("copper", ["copper_ore", "deepslate_copper_ore"], "raw_copper", "copper", "needs_stone_tool"),
    ("iron", ["iron_ore", "deepslate_iron_ore"], "btcf:iron_ore_chunk", "tiered", "needs_stone_tool"),
    ("gold", ["gold_ore", "deepslate_gold_ore"], "btcf:gold_ore_chunk", "tiered", "needs_iron_tool"),
    ("redstone", ["redstone_ore", "deepslate_redstone_ore"], "redstone", "redstone18", "needs_iron_tool"),
    ("lapis", ["lapis_ore", "deepslate_lapis_ore"], "lapis_lazuli", "lapis", "needs_stone_tool"),
    ("diamond", ["diamond_ore", "deepslate_diamond_ore"], "diamond", "ore_drops", "needs_iron_tool"),
    ("emerald", ["emerald_ore", "deepslate_emerald_ore"], "emerald", "ore_drops", "needs_iron_tool"),
]


def dump(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, indent=2) + "\n")


def merge_values(path, values):
    """Tag file: union with whatever is already there (other threads add their own values)."""
    existing = []
    if path.exists():
        existing = json.loads(path.read_text()).get("values", [])
    merged = list(existing)
    for v in values:
        if v not in merged:
            merged.append(v)
    dump(path, {"replace": False, "values": merged})


def silk(block):
    return {"condition": "minecraft:match_tool",
            "predicate": {"enchantments": [{"enchantment": "minecraft:silk_touch", "levels": {"min": 1}}]}}


def loot(block_id, drop, kind):
    uniform = lambda lo, hi: {"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}}
    ore_bonus = {"function": "minecraft:apply_bonus", "enchantment": "minecraft:fortune", "formula": "minecraft:ore_drops"}
    decay = {"function": "minecraft:explosion_decay"}
    if kind == "tiered":
        return loot_tiered(block_id, drop)
    if kind == "redstone18":
        return loot_redstone(block_id, drop)
    if kind == "ore_drops":
        fns = [ore_bonus, decay]
    elif kind == "copper":
        fns = [uniform(2.0, 5.0), ore_bonus, decay]
    elif kind == "lapis":
        fns = [uniform(4.0, 9.0), ore_bonus, decay]
    elif kind == "redstone":
        fns = [uniform(4.0, 5.0), {"function": "minecraft:apply_bonus", "enchantment": "minecraft:fortune",
                                   "formula": "minecraft:uniform_bonus_count", "parameters": {"bonusMultiplier": 1}}, decay]
    else:
        raise ValueError(kind)
    return {"type": "minecraft:block", "pools": [{"rolls": 1.0, "bonus_rolls": 0.0, "entries": [{
        "type": "minecraft:alternatives", "children": [
            {"type": "minecraft:item", "conditions": [silk(block_id)], "name": f"{MOD}:{block_id}"},
            {"type": "minecraft:item", "functions": fns, "name": drop if ":" in drop else f"minecraft:{drop}"}]}]}]}


def loot_tiered(block_id, drop):
    """Modpack rule (owner, 2026-12-19): a stone or flint tool gets 1 iron ore chunk; an iron-tier tool or better gets 2, with
    a 25 percent chance of 3; fortune adds uniform 0..2*level, so fortune III tops out at 9 chunks (3 + 6), which is one
    iron ingot of nuggets. "Iron tier" is tested with `btcf:tool_can_harvest` on a block that needs an iron tool."""
    fortune = {"function": "minecraft:apply_bonus", "enchantment": "minecraft:fortune",
               "formula": "minecraft:uniform_bonus_count", "parameters": {"bonusMultiplier": 2}}
    decay = {"function": "minecraft:explosion_decay"}
    count = lambda c: {"function": "minecraft:set_count", "count": c, "add": False}
    iron_tier = {"condition": "btcf:tool_can_harvest", "block": "minecraft:diamond_ore"}
    drop = drop if ":" in drop else f"minecraft:{drop}"
    return {"type": "minecraft:block", "pools": [{"rolls": 1.0, "bonus_rolls": 0.0, "entries": [{
        "type": "minecraft:alternatives", "children": [
            {"type": "minecraft:item", "conditions": [silk(block_id)], "name": f"{MOD}:{block_id}"},
            {"type": "minecraft:item", "conditions": [iron_tier], "name": drop,
             "functions": [count(2.0), {"function": "minecraft:set_count", "count": {"type": "minecraft:binomial", "n": 1, "p": 0.25}, "add": True},
                           fortune, decay]},
            {"type": "minecraft:item", "name": drop, "functions": [count(1.0), fortune, decay]}]}]}]}


def loot_redstone(block_id, drop):
    """Owner 2026-12-19: redstone drops at least 3 (3 to 6) and fortune III goes up to 18 (6 + 12)."""
    fortune = {"function": "minecraft:apply_bonus", "enchantment": "minecraft:fortune",
               "formula": "minecraft:uniform_bonus_count", "parameters": {"bonusMultiplier": 4}}
    return {"type": "minecraft:block", "pools": [{"rolls": 1.0, "bonus_rolls": 0.0, "entries": [{
        "type": "minecraft:alternatives", "children": [
            {"type": "minecraft:item", "conditions": [silk(block_id)], "name": f"{MOD}:{block_id}"},
            {"type": "minecraft:item", "name": f"minecraft:{drop}", "functions": [
                {"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 3.0, "max": 6.0}, "add": False},
                fortune, {"function": "minecraft:explosion_decay"}]}]}]}]}


def loot_vanilla(block_id, drop, kind):
    """Same table as `loot`, but the silk touch entry gives the vanilla block."""
    t = loot(block_id, drop, kind)
    t["pools"][0]["entries"][0]["children"][0]["name"] = f"minecraft:{block_id}"
    return t


def main():
    # strata rules: first match wins, ores before plain stone
    rules = []
    for name, froms, _, _, _ in ORES:
        rules.append({"from": [f"minecraft:{f}" for f in froms], "to": {"Name": f"{MOD}:deep_strata_{name}_ore"}})
    rules.append({"from": "#minecraft:base_stone_overworld", "to": {"Name": f"{MOD}:deep_strata_stone"}})
    dump(RES / f"data/{MOD}/worldgen/configured_feature/strata_deep.json",
         {"type": f"{MOD}:strata", "config": {"rules": rules, "top_y": -40, "top_random": 2}})

    # BTW ore rule: iron and gold ore drop ore chunks (IronOreBlock/GoldOreBlock.method_398), also the vanilla ore blocks the
    # first two strata layers keep (a mining charge uses the same loot table)
    for name, froms, drop, kind, _ in ORES:
        if ":" in drop or kind in ("tiered", "redstone18"):
            for v in froms:
                dump(RES / f"data/minecraft/loot_tables/blocks/{v}.json", loot_vanilla(v, drop, kind))

    lang_path = RES / f"assets/{MOD}/lang/en_us.json"
    lang = json.loads(lang_path.read_text()) if lang_path.exists() else {}
    lang[f"block.{MOD}.deep_strata_stone"] = "Deep Strata Stone"

    pick, tiers = [f"{MOD}:deep_strata_stone"], {"needs_stone_tool": [f"{MOD}:deep_strata_stone"], "needs_iron_tool": []}
    for name, froms, drop, kind, tier in ORES:
        bid = f"deep_strata_{name}_ore"
        pick.append(f"{MOD}:{bid}")
        if tier:
            tiers[tier].append(f"{MOD}:{bid}")
        lang[f"block.{MOD}.{bid}"] = f"Deep Strata {name.capitalize()} Ore"
        dump(RES / f"data/{MOD}/loot_tables/blocks/{bid}.json", loot(bid, drop, kind))
        dump(RES / f"assets/{MOD}/models/block/{bid}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"{MOD}:block/{bid}"}})
        dump(RES / f"assets/{MOD}/models/item/{bid}.json", {"parent": f"{MOD}:block/{bid}"})
        if name == "redstone":
            dump(RES / f"assets/{MOD}/blockstates/{bid}.json",
                 {"variants": {"lit=false": {"model": f"{MOD}:block/{bid}"}, "lit=true": {"model": f"{MOD}:block/{bid}"}}})
        else:
            dump(RES / f"assets/{MOD}/blockstates/{bid}.json", {"variants": {"": {"model": f"{MOD}:block/{bid}"}}})
        for kindname in ("blocks", "items"):
            merge_values(RES / f"data/forge/tags/{kindname}/ores/{name}.json", [f"{MOD}:{bid}"])
    for kindname in ("blocks", "items"):
        merge_values(RES / f"data/forge/tags/{kindname}/ores.json", [f"#forge:ores/{n[0]}" for n in ORES])
    lang_path.parent.mkdir(parents=True, exist_ok=True)
    dump(lang_path, dict(sorted(lang.items())))
    merge_values(RES / "data/minecraft/tags/blocks/mineable/pickaxe.json", pick)
    for tier, vals in tiers.items():
        merge_values(RES / f"data/minecraft/tags/blocks/{tier}.json", vals)
    print("generated", len(ORES), "ore variants plus the stone")

    if "--textures" in sys.argv:
        textures()


def textures():
    """Copies BTW CE strata-3 textures (CC BY 4.0, see CREDITS.md) and derives copper from iron. Needs work/jar."""
    from PIL import Image
    src = ROOT / "work/jar/assets/btw/textures/blocks"
    out = RES / f"assets/{MOD}/textures/block"
    out.mkdir(parents=True, exist_ok=True)
    Image.open(src / "stone_strata_3.png").convert("RGBA").save(out / "deep_strata_stone.png")
    for name, *_ in ORES:
        if name == "copper":
            continue
        Image.open(src / f"{name}_ore_strata_3.png").convert("RGBA").save(out / f"deep_strata_{name}_ore.png")
    # copper: BTW has no copper. Take the iron strata-3 texture, find the ore pixels (those that differ from the stone
    # texture) and recolour them orange-brown keeping each pixel's brightness.
    base = Image.open(src / "stone_strata_3.png").convert("RGBA")
    iron = Image.open(src / "iron_ore_strata_3.png").convert("RGBA")
    cop = iron.copy()
    for x in range(16):
        for y in range(16):
            if iron.getpixel((x, y)) != base.getpixel((x, y)):
                r, g, b, a = iron.getpixel((x, y))
                v = (r + g + b) / 3 / 255
                cop.putpixel((x, y), (min(255, int(60 + 190 * v)), min(255, int(40 + 105 * v)), min(255, int(20 + 60 * v)), a))
    cop.save(out / "deep_strata_copper_ore.png")
    print("textures written")


if __name__ == "__main__":
    main()
