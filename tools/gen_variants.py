"""Variant blocks and items for tools/gen_registry.py.

BTW 1.6.4 packs many blocks into one id with a metadata value (siding and corner, aesthetic blocks, strata, colours).
1.20.1 has no metadata, so each variant becomes its own block or item. The ids follow tools/recipes/idmap.py, which
decides what the recipes ask for. Everything here is data: a list of variants with a stats source record and a texture.

Used by gen_registry.build_blocks and build_items. No Minecraft files are read here.
"""
import re

WOOL = ["white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray", "cyan", "purple",
        "blue", "brown", "green", "red", "black"]
WOODS = ["oak", "spruce", "birch", "jungle", "blood_wood"]

SIDING_SHAPES = ["siding", "corner", "bench", "wall"]
MOULDING_SHAPES = ["moulding", "column", "pedestal", "table"]
DISPLAY_SHAPE = {"wall": "Decorative Wall"}


def snake(n):
    n = re.sub(r"([a-z0-9])([A-Z])", r"\1_\2", n)
    n = re.sub(r"([A-Z]+)([A-Z][a-z])", r"\1_\2", n)
    return n.lower()


def part_family(rec):
    """'oakWoodSidingAndCorner' -> ('oak', SIDING_SHAPES). None if not a combined part record."""
    if rec.startswith("legacy"):
        return None
    m = re.fullmatch(r"(oak|spruce|birch|jungle|bloodWood)Wood(SidingAndCorner|MouldingAndDecorative)", rec)
    if m:
        return snake(m.group(1)), (SIDING_SHAPES if m.group(2) == "SidingAndCorner" else MOULDING_SHAPES)
    m = re.fullmatch(r"(.+?)(SidingAndCorner|MouldingAndDecorative)", rec)
    if m:
        return snake(m.group(1)), (SIDING_SHAPES if m.group(2) == "SidingAndCorner" else MOULDING_SHAPES)
    return None


class V:
    """One block variant. base = BTW record whose stats it copies. tex = texture key (see gen_registry.Tex.faces)
    or a dict of faces {side, top, bottom}."""

    def __init__(self, name, base, tex, kind=None, display=None, **over):
        self.name, self.base, self.tex, self.kind, self.display, self.over = name, base, tex, kind, display, over


def block_variants():
    """Return (variants, replaced). replaced = BTW records whose single block is replaced by the variants."""
    v = []
    replaced = set()

    # aesthetic opaque (metadata 0..15)
    ao = [("dung_block", "dung", {}), ("steel_block", "soulforged_steel_block",
                                      dict(hardness=5.0, resistance=10.0, tool="pickaxe", level=2)),
          ("hellfire_block", "concentrated_hellfire_block", dict(hardness=3.0, resistance=6.0, light=15)),
          ("padding_block", "padding", dict(hardness=0.5, resistance=1.0, sound={"vanilla": "WOOL"})),
          ("soap_block", "soap", dict(hardness=0.5, resistance=1.0)),
          ("flint_block", "minecraft:gravel", dict(hardness=2.0, resistance=3.0)),
          ("netherrack_with_growth", "minecraft:netherrack", dict(hardness=0.6)),
          ("white_cobblestone", "white_cobble", dict(hardness=2.0, resistance=6.0)),
          ("barrel", "barrel", dict(hardness=2.0, resistance=3.0, tool="axe")),
          ("chopping_block_dirty", "dirty_chopping_block", dict(hardness=2.0, resistance=3.0, tool="axe")),
          ("chopping_block", "chopping_block", dict(hardness=2.0, resistance=3.0, tool="axe")),
          ("ender_block", "ender_block", dict(hardness=3.0, resistance=6.0)),
          ("bone_block", "bone_block", dict(hardness=2.0, resistance=3.0))]
    for name, tex, over in ao:
        v.append(V(name, "aestheticOpaque", tex, **over))
    replaced.add("aestheticOpaque")

    # aesthetic earth (blight, packed earth, dung earth)
    # BTW texture files are numbered one above the block level (level 0 uses blight_level_1 files)
    ae = [("blight_level_0", "blight_level_1"), ("blight_level_1", "blight_level_2"), ("blight_level_2", "blight_level_3"),
          ("blight_roots_level_2", ("blight_level_3_side", "blight_level_3_roots", "blight_level_3_bottom")),
          ("blight_level_3", "blight_level_4"),
          ("blight_roots_level_3", ("blight_level_4_side", "blight_level_4_roots", "blight_level_3_bottom")),
          ("packed_earth", "packed_earth"), ("dung_earth", "dung")]
    for name, tex in ae:
        v.append(V(name, "aestheticEarth", tex))
    replaced.add("aestheticEarth")

    # aesthetic vegetation: vine trap, blood wood sapling
    v.append(V("vine_trap", "aestheticVegetation", "vine_trap", kind="plant"))
    v.append(V("blood_wood_sapling", "aestheticVegetation", "minecraft:oak_sapling", kind="plant"))
    replaced.add("aestheticVegetation")

    # planter soils
    v.append(V("planter_soil", "planterWithSoil", ("planter", "planter_top_dry", "planter")))
    v.append(V("planter_soil_fertilized", "planterWithSoil", ("planter", "planter_top_dry_fertilized", "planter")))
    v.append(V("planter_soul_sand", "planterWithSoil", ("planter", "planter_top_soulsand", "planter")))

    # unfired pottery and uncooked food placed in the world
    for n in ("unfired_crucible", "unfired_planter", "unfired_urn", "unfired_vase", "unfired_mould"):
        v.append(V(n, "unfiredPottery", "unfired_pottery"))
    v.append(V("unfired_crude_brick_placed", "unfiredPottery", "unfired_pottery"))
    v.append(V("unfired_nether_brick_placed", "unfiredPottery", "nether_sludge"))
    for n in ("uncooked_bread_block", "uncooked_cake_block", "uncooked_cookies_block", "uncooked_pumpkin_pie_block"):
        v.append(V(n, "unfiredPottery", ("uncooked_pastry", "uncooked_pumpkin_pie_top") if "pie" in n else "uncooked_pastry"))

    # the placed urn (BTW aestheticNonOpaque subtype 0): a fired urn standing on a block; a powered soul sand hopper above fills it with souls
    v.append(V("urn_block", "aestheticNonOpaque", "urn", kind="full", opaque=False, hardness=2.0, resistance=2.0))

    # sparse mycelium: mycelium that has not grown in (BTW mycelium metadata 1); spreads onto loose dirt, grows into mycelium
    v.append(V("sparse_mycelium", "myceliumSlab", ("minecraft:mycelium_side", "sparse_mycelium", "minecraft:dirt"), kind="full"))

    # potato crop: BTW PotatoBlock replaces the vanilla potato and grows once a day like the carrot (stats and states copied from the carrot crop)
    v.append(V("potato_crop", "carrotCrop", "potatoes_0"))

    # infested deepslate (Decision 4: BTW's infested mid strata blocks are deepslate; vanilla has only infested_deepslate)
    for n, t in (("infested_cobbled_deepslate", "minecraft:cobbled_deepslate"),
                 ("infested_deepslate_bricks", "minecraft:deepslate_bricks"),
                 ("infested_cracked_deepslate_bricks", "minecraft:cracked_deepslate_bricks"),
                 ("infested_chiseled_deepslate", "minecraft:chiseled_deepslate"),
                 ("infested_mossy_deepslate_bricks", "stonebrick_mossy_strata_2")):
        v.append(V(n, "infestedStone", t, display="Infested Chiseled Deepslate Bricks" if n == "infested_chiseled_deepslate" else None))

    # companion cube slab, dirt/sand/gravel slabs the recipes name
    v.append(V("companion_slab", "dirtSlab", "minecraft:white_wool", kind="slab"))
    v.append(V("dirt_slab_packed", "dirtSlab", "packed_earth", kind="slab"))
    v.append(V("sand_slab", "dirtSlab", "minecraft:sand", kind="slab", sound={"vanilla": "SAND"}))
    v.append(V("gravel_slab", "dirtSlab", "minecraft:gravel", kind="slab", sound={"vanilla": "GRAVEL"}))
    v.append(V("white_cobblestone_slab", "whiteStoneSlab", "white_cobble", kind="slab"))
    v.append(V("white_cobblestone_wall", "whiteCobbleWall", "white_cobble", kind="wall"))
    v.append(V("mossy_white_cobble_wall", "whiteCobbleWall", "mossy_white_cobble", kind="wall"))
    for s, t in (("chiseled", "white_stone_brick_chiseled"), ("cracked", "white_stone_brick_cracked"),
                 ("mossy", "white_stone_brick_mossy")):
        v.append(V("white_stone_brick_" + s, "whiteStoneBrick", t))
    v.append(V("blood_wood_planks", "bloodWoodStairs", "blood_wood_planks", kind="full", hardness=2.0, resistance=3.0))
    v.append(V("blood_wood_slab", "bloodWoodStairs", "blood_wood_planks", kind="slab", hardness=2.0, resistance=3.0))

    # strata (mid = 2, deep = 3) of stone, cobblestone, stone brick; loose versions; slabs; walls
    for s, n in (("mid_strata", 2), ("deep_strata", 3)):
        st = "_strata_%d" % n
        v.append(V(s + "_stone", "whiteStone", "stone" + st, hardness=2.0 + n, resistance=6.0 + 3 * n))
        if s == "mid_strata":
            pass
        v.append(V(s + "_cobblestone", "whiteStone", "cobblestone" + st, hardness=2.0 + n, resistance=6.0 + 3 * n))
        v.append(V(s + "_mossy_cobblestone", "whiteStone", "cobblestone_mossy" + st, hardness=2.0 + n, resistance=6.0 + 3 * n))
        v.append(V(s + "_stone_bricks", "whiteStone", "stonebrick" + st, hardness=2.0 + n, resistance=6.0 + 3 * n))
        v.append(V(s + "_cracked_stone_bricks", "whiteStone", "stonebrick_cracked" + st, hardness=2.0 + n, resistance=6.0 + 3 * n))
        v.append(V(s + "_mossy_stone_bricks", "whiteStone", "stonebrick_mossy" + st, hardness=2.0 + n, resistance=6.0 + 3 * n))
        v.append(V(s + "_chiseled_stone_bricks", "whiteStone", "stonebrick_carved" + st, hardness=2.0 + n, resistance=6.0 + 3 * n))
        v.append(V(s + "_stone_slab", "whiteStoneSlab", "stone" + st, kind="slab", hardness=2.0 + n))
        v.append(V(s + "_cobblestone_slab", "whiteStoneSlab", "cobblestone" + st, kind="slab", hardness=2.0 + n))
        v.append(V(s + "_stone_brick_slab", "whiteStoneSlab", "stonebrick" + st, kind="slab", hardness=2.0 + n))
        v.append(V(s + "_cobblestone_wall", "whiteCobbleWall", "cobblestone" + st, kind="wall"))
        v.append(V(s + "_mossy_cobblestone_wall", "whiteCobbleWall", "cobblestone_mossy" + st, kind="wall"))
        v.append(V("loose_" + s + "_cobblestone", "looseCobblestone", "loose_cobblestone" + st))
        v.append(V("loose_" + s + "_cobblestone_slab", "looseCobblestoneSlab", "loose_cobblestone" + st, kind="slab"))
        v.append(V("loose_" + s + "_stone_brick", "looseStoneBrick", "loose_stone_brick" + st))
        v.append(V("loose_" + s + "_stone_brick_slab", "looseStoneBrickSlab", "loose_stone_brick" + st, kind="slab"))

    # coloured wool slabs (BTW woolSlab metadata = colour) and coloured vases (vase metadata = colour)
    for c in WOOL:
        v.append(V(c + "_wool_slab", "woolSlab", "minecraft:" + c + "_wool", kind="slab", sound={"vanilla": "WOOL"}))
    replaced.add("woolSlab")
    for c in WOOL[1:]:
        v.append(V(c + "_vase", "vase", c + "_vase"))
    return v, replaced


def item_variants():
    """(name, texture base under btw items or 'minecraft:item/x', source item record or None) for new items."""
    out = []
    for w in WOODS:
        out.append((w + "_bark", w + "_bark", "bark"))
    for c in WOOL:
        out.append((c + "_wool_piece", "wool", "wool"))
        out.append((c + "_knit_wool", "wool_knit", "woolKnit"))
    for s, t in (("", "stone"), ("mid_strata_", "stone_strata_2"), ("deep_strata_", "stone_strata_3")):
        out.append((s + "stone_piece", t, "stone"))
    for s, t in (("", "stone_brick"), ("mid_strata_", "stone_brick_strata_2"), ("deep_strata_", "stone_brick_strata_3")):
        out.append((s + "stone_brick_piece", t, "stoneBrick"))
    return out


ITEM_REPLACED = {"bark", "wool", "woolKnit", "stone", "stoneBrick"}
