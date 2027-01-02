#!/usr/bin/env python3
"""Vanilla block rules BTW CE 3.1.1 changes (hardness, blast resistance, harvest level, wrong-tool drops).

Source (read): the patched vanilla block classes decompiled by tools/extract_worldgen_dump.py (Yarn names), constructors
(setStrength = hardness, setResistance x 0.6 = 1.20.1 resistance) and the added methods getHarvestToolLevel,
dropComponentItemsOnBadBreak and method_398 (item dropped with the right tool). BTW has four woods: oak, spruce, birch,
jungle; the other 1.20.1 woods have no BTW rule and stay vanilla. Only values that differ from 1.20.1 vanilla are listed
for hardness and resistance.

Writes (all ours, committed):
  src/main/resources/btcf_data/vanilla_blocks.json         table read by io.github.neworangecatfish.btcf.tool.VanillaBlockRules
  src/main/resources/data/minecraft/loot_tables/blocks/*.json   right tool: the block's drop; wrong tool or hand: its parts
  src/main/resources/data/minecraft/tags/blocks/needs_{iron,diamond}_tool.json   (vanilla entries merged, ours kept)
Run: python3 -I tools/gen_vanilla_block_rules.py      Check: python3 -I tools/gen_vanilla_block_rules.py --check
"""
import json, os, sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "src/main/resources")
WOODS = ["oak", "spruce", "birch", "jungle"]
MODERN = ["acacia", "dark_oak", "mangrove", "cherry"]


def mc(n):
    return "minecraft:" + n


def bt(n):
    return "btcf:" + n


# id -> rule. hardness/resistance None = vanilla value stays. level: BTW harvest level 2 iron, 3 diamond.
# drop: item the right tool gives ("self" = the block, a (item, chance) pair for gravel); bad: [(item, count)] for the wrong tool.
R = {}


def rule(i, hardness=None, resistance=None, level=None, drop=None, bad=None):
    R[i] = dict(hardness=hardness, resistance=resistance, level=level, drop=drop, bad=bad)


for w in WOODS + MODERN:
    # MODERN woods (1.7 to 1.20 additions) have no BTW rule: they follow oak so that no new wood is a shortcut around the log chewing
    # and sawing progression (owner playtest 2: acacia dropped a full log by hand and crafted into planks). Their bark items are ours.
    rule(mc(w + "_planks"), hardness=1.0, level=2, drop="self", bad=[(bt("saw_dust"), 2)])
    rule(mc(w + "_fence_gate"), hardness=1.5, level=2, drop="self", bad=[(bt("saw_dust"), 2)])
    for pre in ("", "stripped_"):
        for suf in ("_log", "_wood"):
            rule(mc(pre + w + suf), hardness=1.25, drop="self", bad=[(bt("saw_dust"), 6), (bt(w + "_bark"), 1)])
# Nether stems and bamboo: no bark and no chewing, the same planks and log hardness, the wrong tool gives saw dust only
for w, parts in (("crimson", ("stem", "hyphae")), ("warped", ("stem", "hyphae")), ("bamboo", ("block",))):
    rule(mc(w + "_planks"), hardness=1.0, level=2, drop="self", bad=[(bt("saw_dust"), 2)])
    rule(mc(w + "_fence_gate"), hardness=1.5, level=2, drop="self", bad=[(bt("saw_dust"), 2)])
    for pre in ("", "stripped_"):
        for part in parts:
            rule(mc(pre + w + "_" + part), hardness=1.25, drop="self", bad=[(bt("saw_dust"), 6)])
rule(mc("bamboo_mosaic"), hardness=1.0, level=2, drop="self", bad=[(bt("saw_dust"), 2)])
# BTW PressurePlateBlockWood: harvest level 2 like planks, sawdust x2 for the wrong tool (hardness 0.5 is the vanilla value)
for w in ("oak", "spruce", "birch", "jungle", "acacia", "dark_oak", "mangrove", "cherry", "bamboo", "crimson", "warped"):
    rule(mc(w + "_pressure_plate"), level=2, drop="self", bad=[(bt("saw_dust"), 2)])
# Owner playtest 2: the vanilla pumpkin (world generation, stems) and its carved forms are chopped with an axe; by hand they drop nothing.
# Shears still carve a pumpkin into a carved pumpkin and seeds (vanilla block interaction).
for g in ("pumpkin", "carved_pumpkin", "jack_o_lantern"):
    rule(mc(g), drop="self", bad=[])
rule(mc("chest"), hardness=1.5, level=2, drop="self", bad=[(bt("saw_dust"), 6), (mc("stick"), 2)])
rule(mc("trapped_chest"), hardness=1.5, level=2, drop="self", bad=[(bt("saw_dust"), 6), (mc("stick"), 2)])
rule(mc("bookshelf"), level=2, drop=mc("book") + "*3", bad=[(bt("saw_dust"), 2), (mc("book"), 3)])
rule(mc("crafting_table"), drop="self", bad=[(bt("saw_dust"), 3), (mc("stick"), 1)])
rule(mc("jukebox"), hardness=1.5)
rule(mc("nether_bricks"), drop=bt("loose_nether_brick"))  # BTW NetherBrickBlock drops the loose block (it is mortared again with sludge); the wrong tool drops nothing (inferred)
rule(mc("netherrack"), hardness=0.6)  # BTW NetherrackBlock setStrength(0.6), vanilla 0.4; its resistance 0.6667 x 0.6 = 0.4 equals vanilla
rule(mc("furnace"), hardness=3.0)
for q in ("quartz_block", "chiseled_quartz_block", "quartz_pillar"):
    rule(mc(q), hardness=1.0, resistance=3.0)
for s in ("sandstone", "chiseled_sandstone", "cut_sandstone"):
    rule(mc(s), hardness=1.5, level=3, drop="self", bad=[(bt("sand_pile"), 16)])
rule(mc("stone"), hardness=2.25, level=2, drop=bt("loose_cobblestone"), bad=[(bt("stone_piece"), 5), (bt("gravel_pile"), 3)])
for s in ("stone_bricks", "mossy_stone_bricks", "cracked_stone_bricks", "chiseled_stone_bricks"):
    rule(mc(s), hardness=2.25)
for p in ("piston", "sticky_piston", "piston_head"):
    rule(mc(p), hardness=0.5)
rule(mc("enchanting_table"), level=3, drop="self")
# BTW CobblestoneBlock.method_398 gives the loose block of the strata (stone: loose cobblestone, mid: loose cobbled deepslate); no bad-break parts (read)
rule(mc("cobblestone"), drop=bt("loose_cobblestone"))
rule(mc("cobbled_deepslate"), drop=bt("loose_cobbled_deepslate"))
# BTW BrickBlock.method_398 gives the loose brick block (mortared again with clay, MortarApplication); no bad-break parts (read)
rule(mc("bricks"), drop=bt("loose_brick"))
# BTW MossyCobblestoneBlock: harvest level 2 (iron), hardness 2.0 and resistance 10 x 0.6 = vanilla; the wrong tool drops 6 stone pieces (read)
rule(mc("mossy_cobblestone"), level=2, drop="self", bad=[(bt("stone_piece"), 6)])
# BTW NetherQuartzOreBlock setStrength(1.0), vanilla 3.0; resistance 5 x 0.6 = 3.0 = vanilla (read)
rule(mc("nether_quartz_ore"), hardness=1.0)
rule(mc("deepslate"), level=2)  # BTW mid strata stone (decision 4: vanilla deepslate); loot stays vanilla
rule(mc("dirt"), drop=bt("loose_dirt"), bad=[(bt("dirt_pile"), 6)])
rule(mc("grass_block"), drop=bt("loose_dirt"), bad=[(bt("dirt_pile"), 6)])
rule(mc("mycelium"), drop=bt("loose_dirt"), bad=[(bt("dirt_pile"), 6)])
# 1.7 to 1.20 dirt kinds: by hand each used to give a whole dirt block (podzol, coarse dirt, rooted dirt, path), a BTW dirt shortcut.
for d in ("podzol", "coarse_dirt", "rooted_dirt", "dirt_path"):
    rule(mc(d), drop=bt("loose_dirt"), bad=[(bt("dirt_pile"), 6)])
rule(mc("red_sand"), drop="self", bad=[(bt("sand_pile"), 6)])
rule(mc("gravel"), drop=(mc("flint"), 0.1, mc("gravel")), bad=[(bt("gravel_pile"), 6)])
rule(mc("sand"), drop="self", bad=[(bt("sand_pile"), 6)])
rule(mc("soul_sand"), drop="self", bad=[(bt("soul_sand_pile"), 3)])
# BTW ClayBlock (patch): any shovel gives 4 clay balls with the normal fortune rule (method_397); by hand or any other wrong tool it
# drops 1 clay pile and 4 dirt piles (dropComponentItemsOnBadBreak, piles mode, the default). Owner 2026-12-19: by hand 1 clay, shovel more;
# the stone shovel restriction (ShovelItemStone, DoesStoneShovelDropPiles) is NOT ported, a stone shovel is a normal shovel.
rule(mc("clay"), drop="clay_special", bad=[(bt("clay_pile"), 1), (bt("dirt_pile"), 4)])


def wj(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf8") as f:
        json.dump(obj, f, indent=1)
        f.write("\n")


def cond_correct():
    return {"condition": "btcf:correct_tool"}


def item(name, count=1):
    e = {"type": "minecraft:item", "name": name}
    if count != 1:
        e["functions"] = [{"function": "minecraft:set_count", "count": count, "add": False}]
    return e


SILK = {"condition": "minecraft:match_tool", "predicate": {"enchantments": [
    {"enchantment": "minecraft:silk_touch", "levels": {"min": 1}}]}}
# Vanilla blocks whose own table keeps the block under silk touch. Our drop rule replaces that table, so it keeps the branch.
SILK_KEEPS = {mc(n) for n in ("stone", "cobblestone", "cobbled_deepslate", "bricks", "nether_bricks", "grass_block", "mycelium",
                              "podzol", "bookshelf", "gravel")}


def loot(bid, r):
    d = r["drop"]
    surv = {"condition": "minecraft:survives_explosion"}
    if d == "self":
        right = item(bid)
    elif isinstance(d, tuple):  # (rare item, chance, common item)
        right = {"type": "minecraft:alternatives", "children": [
            {**item(d[0]), "conditions": [{"condition": "minecraft:random_chance", "chance": d[1]}]}, item(d[2])]}
    elif d == "clay_special":  # silk touch keeps the block; otherwise 4 clay balls with fortune like an ore (BTW quantityDroppedWithBonus)
        right = {"type": "minecraft:alternatives", "children": [
            {**item(bid), "conditions": [{"condition": "minecraft:match_tool", "predicate": {"enchantments": [
                {"enchantment": "minecraft:silk_touch", "levels": {"min": 1}}]}}]},
            {"type": "minecraft:item", "name": mc("clay_ball"), "functions": [
                {"function": "minecraft:set_count", "count": 4, "add": False},
                {"function": "minecraft:apply_bonus", "enchantment": "minecraft:fortune", "formula": "minecraft:ore_drops"}]}]}
    elif "*" in d:
        n, c = d.split("*")
        right = item(n, int(c))
    else:
        right = item(d)
    if bid in SILK_KEEPS:  # vanilla silk touch (BTW canSilkHarvest): the right tool with silk touch gives the block itself
        right = {"type": "minecraft:alternatives", "children": [{**item(bid), "conditions": [SILK]}, right]}
    pools = [{"rolls": 1, "bonus_rolls": 0, "entries": [right], "conditions": [cond_correct(), surv]}]
    for n, c in (r["bad"] or []):  # one pool per part: a pool picks only one of its entries
        pools.append({"rolls": 1, "bonus_rolls": 0, "entries": [item(n, c)],
                      "conditions": [{"condition": "minecraft:inverted", "term": cond_correct()}, surv]})
    if bid == mc("gravel"):  # modpack rule (owner 2026-12-19): breaking gravel with a sharp stone has a 25 percent chance of flint
        pools.append({"rolls": 1, "bonus_rolls": 0, "entries": [item(mc("flint"))], "conditions": [
            {"condition": "minecraft:inverted", "term": cond_correct()},
            {"condition": "minecraft:match_tool", "predicate": {"items": [bt("sharp_stone")]}},
            {"condition": "minecraft:random_chance", "chance": 0.25}, surv]})
    return {"type": "minecraft:block", "pools": pools}


def merge_needs(name, ids):
    path = os.path.join(RES, "data/minecraft/tags/blocks", name + ".json")
    old = json.load(open(path, encoding="utf8"))["values"] if os.path.exists(path) else []
    keep = [v for v in old if not (isinstance(v, str) and v.startswith("minecraft:") and v in R)]
    wj(path, {"replace": False, "values": sorted(set(keep) | set(ids))})


def main():
    spec = {"_about": "BTW CE 3.1.1 changes to vanilla blocks, written by tools/gen_vanilla_block_rules.py (read from patched vanilla block classes)",
            "blocks": {}}
    for bid, r in sorted(R.items()):
        spec["blocks"][bid] = {"hardness": r["hardness"], "resistance": r["resistance"], "level": r["level"],
                               "wrongToolDrops": bool(r["drop"] is not None)}
    out = {}
    if "--check" in sys.argv:
        cur = json.load(open(os.path.join(RES, "btcf_data/vanilla_blocks.json"), encoding="utf8"))
        if cur != spec:
            sys.exit("vanilla_blocks.json is out of date: run tools/gen_vanilla_block_rules.py")
        print("ok:", len(spec["blocks"]), "blocks")
        return
    wj(os.path.join(RES, "btcf_data/vanilla_blocks.json"), spec)
    n = 0
    for bid, r in R.items():
        if r["drop"] is not None:
            wj(os.path.join(RES, "data/minecraft/loot_tables/blocks", bid.split(":")[1] + ".json"), loot(bid, r))
            n += 1
    for lv, name in ((2, "needs_iron_tool"), (3, "needs_diamond_tool")):
        merge_needs(name, [b for b, r in R.items() if r["level"] == lv])
    print("rules", len(R), "loot tables", n)


main()
