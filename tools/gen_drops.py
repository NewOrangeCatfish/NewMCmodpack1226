"""BTW drop rules that differ from "the block drops itself", for tools/gen_registry.py.

Source: data/blocks.json `drops` (dropComponentItemsOnBadBreak, method_410 and friends) read by hand; the extractor leaves
many counts unresolved, so the table here is curated. (read) = a count that data/blocks.json or the decompiled BTW CE
source states, (inferred) = a guess that keeps the rule's shape. Item ids are btcf ids or vanilla ids ("minecraft:stick").

Rules:
  BAD_BREAK  broken with the wrong tool (not the block's effective tool class, or too low a harvest level): the block drops
             its component items instead of itself. Blocks with no effective tool always drop components.
  FIXED      drops these on any break (rough stone breaks into pieces).
  NOTHING    drops nothing (infested blocks release silverfish in BTW, here they just vanish).
"""

DIRT = [("dirt_pile", 6)]
DIRT_SLAB = [("dirt_pile", 3)]

BAD_BREAK = {
    # soil (read: dirtPile x6 for full blocks, x3 for slabs)
    "farmland": DIRT, "fertilized_farmland": DIRT, "legacy_fertilized_farmland": DIRT, "loose_dirt": DIRT,
    "loose_sparse_grass": DIRT, "dirt_slab": DIRT_SLAB, "grass_slab": DIRT_SLAB, "mycelium_slab": DIRT_SLAB,
    "loose_dirt_slab": DIRT_SLAB, "loose_sparse_grass_slab": DIRT_SLAB,
    # stone
    "white_stone_block": [("white_stone", 5), ("gravel_pile", 1)],            # (read) 5 white stone, gravel count inferred
    "mossy_white_cobble": [("white_stone", 6)],                               # (read) x6
    "white_stone_slab": [("loose_white_cobble_slab", 1)],                      # (inferred) count
    "cobblestone_slab": [("loose_cobblestone_slab", 1)], "stone_slab": [("loose_cobblestone_slab", 1)],
    "stone_brick_slab": [("loose_stone_brick_slab", 1)],
    "iron_ore_chunk_storage": [("iron_ore_chunk", 9)], "gold_ore_chunk_storage": [("gold_ore_chunk", 9)],  # (read)
    # wood and wicker
    "wicker_block": [("wicker_pane", 3), ("saw_dust", 6)], "wicker_slab": [("wicker_pane", 1), ("saw_dust", 3)],
    "wicker_pane_block": [("wicker_pane", 1), ("saw_dust", 2)],
    "grate_pane": [("minecraft:stick", 2), ("saw_dust", 2)], "slats_pane": [("minecraft:stick", 2), ("saw_dust", 2)],
    "hamper": [("hemp_fibers", 2), ("wicker_pane", 4), ("saw_dust", 2)],
    "wicker_basket": [("hemp_fibers", 1), ("wicker_pane", 2)],
    "blood_wood_log": [("saw_dust", 4), ("blood_wood_bark", 1), ("soul_dust", 1)],
    "blood_wood_stairs": [("saw_dust", 2)],
    "bed": [("saw_dust", 3), ("minecraft:stick", 1), ("padding", 2)],
    "work_stump": [("saw_dust", 6)],
    "oak_bark_box": [("oak_bark", 2)], "spruce_bark_box": [("spruce_bark", 2)], "birch_bark_box": [("birch_bark", 2)],
    "jungle_bark_box": [("jungle_bark", 2)],
    # machines that no other thread owns
    "hopper": [("minecraft:stick", 2), ("saw_dust", 2), ("gear", 1)],
    "saw": [("gear", 1), ("minecraft:stick", 2), ("saw_dust", 3), ("minecraft:iron_ingot", 2), ("iron_nugget", 4), ("leather_strap", 3)],
    "loom": [("saw_dust", 2), ("gear", 1)],
    "screw_pump": [("screw", 1), ("minecraft:stick", 4), ("saw_dust", 4)],
    # buckets placed as blocks
    "placed_bucket": [("minecraft:bucket", 1)], "placed_water_bucket": [("minecraft:bucket", 1)],
    "placed_cement_bucket": [("minecraft:bucket", 1)], "placed_milk_bucket": [("minecraft:bucket", 1)],
    "placed_milk_chocolate_bucket": [("minecraft:bucket", 1)],
}

# wooden parts (siding, corner, ...) broken without an axe drop saw dust (inferred counts)
WOOD_PART_SAWDUST = {"siding": 2, "corner": 1, "bench": 2, "wall": 2, "moulding": 1, "column": 1, "pedestal": 1, "table": 2}
WOOD_FAMILIES = ["oak", "spruce", "birch", "jungle", "blood_wood"]

# rough stone breaks into pieces whatever the tool (read: BTW RoughStoneBlock drops 8 - damage/2 stone pieces, fresh = 8)
FIXED = {
    "upper_strata_rough_stone": [("stone_piece", 8)],
    "deep_strata_rough_stone": [("deep_strata_stone_piece", 8)],
    "rough_white_stone": [("white_stone", 8)],
    # wet pottery (BTW UnfiredClayBlock drops 9 clay; UnfiredPotteryBlock subtype 5/6 drops the wet brick, 7/8 nether sludge)
    "unfired_clay": [("minecraft:clay_ball", 9)],
    "unfired_crude_brick_placed": [("unfired_brick", 1)],
    "unfired_nether_brick_placed": [("nether_sludge", 1)],
}

# wet pottery shapes in 16ths (BTW UnfiredPotteryBlock bounds): from, to
UNFIRED_BOXES = {
    "unfired_vase": ((3, 0, 3), (13, 16, 13)),
    "unfired_urn": ((5, 0, 5), (11, 10, 11)),
    "unfired_mould": ((5, 0, 5), (11, 2, 11)),
}
# wet bricks lie along X or Z (shared with the crude brick, package brick)
UNFIRED_BRICKS = {"unfired_crude_brick_placed", "unfired_nether_brick_placed"}

NOTHING_PREFIX = "infested_"
NOTHING = {"flaming_ladder", "milk_fluid", "chocolate_milk_fluid", "charred_stump", "nether_groth"}  # BTW LadderBlockFlaming, the milk puddles, charred stumps and Groth drop nothing


def bad_break_for(name, spec):
    """List of (item, count) for a block's wrong-tool drops, or None."""
    if name in BAD_BREAK:
        return BAD_BREAK[name]
    if spec.get("kind") == "part" and spec.get("name", "").split("_" + spec.get("shape", "?"))[0] in WOOD_FAMILIES:
        return [("saw_dust", WOOD_PART_SAWDUST[spec["shape"]])]
    return None


# ---- staged crops (BTW CropsBlock family). Block states come from the BTW growth level (age) and are rendered per age.
# "tex": BTW texture name per age 0..7 (a block with fewer stages repeats the last one). "drops": stacks dropped when the
# block is fully grown (age >= full). Hemp top block has no age and drops always. chance None = always.
def _seq(fmt, n):
    return [fmt % i for i in range(n)]

CROPS = {
    "hemp_roots": {"tex": _seq("hemp_%d", 8), "full": 7, "drops": [("hemp_seeds", 1, None)]},
    "wheat_crop": {"tex": _seq("wheat_%d", 8), "full": 7, "drops": [("straw", 1, None)]},
    "wheat_crop_top": {"tex": _seq("wheat_top_%d", 4) + ["wheat_top_3"] * 4, "full": 3, "drops": [("wheat", 1, None)]},
    "carrot_crop": {"tex": ["carrots_%d" % (a >> 1 if a < 6 else (2 if a == 6 else 3)) for a in range(8)], "full": 7,
                    "drops": [("carrot", 1, None)]},
    "flowering_carrot_crop": {"tex": ["carrot_flowers_%d" % (a >> 1 if a < 6 else (2 if a == 6 else 3)) for a in range(8)],
                              "full": 7, "drops": [("carrot_seeds", 2, None)]},
}
# single-state crop: the hemp top block (one texture, drops hemp, 50 percent seeds)
SINGLE_PLANTS = {"hemp_crop": {"tex": "hemp_top", "drops": [("hemp", 1, None), ("hemp_seeds", 1, 0.5)]}}

# farmland drops loose dirt with the right tool (BTW), dirt piles otherwise
DROP_ITEM_OVERRIDE = {"farmland": "loose_dirt", "fertilized_farmland": "loose_dirt", "legacy_fertilized_farmland": "loose_dirt",
                      "sparse_mycelium": "minecraft:dirt"}  # BTW sparse mycelium drops plain dirt

# saplings (BTW SaplingBlock): 8 growth stages shown with 4 textures, always drop themselves (also when young)
_SAPLING_STAGE_TEX = [0, 0, 0, 1, 1, 2, 2, 3]
for _t in ("oak", "spruce", "birch", "jungle"):
    CROPS[_t + "_sapling"] = {"tex": ["%s_sapling_%d" % (_t, i) for i in _SAPLING_STAGE_TEX], "full": 7, "always": True,
                              "drops": [(_t + "_sapling", 1, None)]}

# weeds: the weed level (0 to 7) is the block state; shown with 4 textures, drops nothing
CROPS["weeds"] = {"prop": "weeds", "tex": ["weeds_%d" % i for i in (0, 0, 1, 1, 2, 2, 3, 3)], "full": 7, "always": True, "drops": []}
# crops that show weeds over them (a multipart overlay with the weeds models, picked by the "weeds" state)
WEEDY = {"hemp_roots", "wheat_crop", "carrot_crop", "flowering_carrot_crop"}

# blocks with a wet and a dry top (state "hydrated"): name -> (dry top, wet top, side, bottom); "minecraft:..." is a vanilla texture name
HYDRATED = {
    "farmland": ("minecraft:block/farmland", "minecraft:block/farmland_moist", "minecraft:block/dirt", "minecraft:block/dirt"),
    "fertilized_farmland": ("farmland_fertilized_dry", "farmland_fertilized_wet", "minecraft:block/dirt", "minecraft:block/dirt"),
    "legacy_fertilized_farmland": ("farmland_fertilized_dry", "farmland_fertilized_wet", "minecraft:block/dirt", "minecraft:block/dirt"),
    "planter_soil": ("planter_top_dry", "planter_top_wet", "planter", "planter"),
    "planter_with_soil": ("planter_top_dry", "planter_top_wet", "planter", "planter"),
    "planter_soil_fertilized": ("planter_top_dry_fertilized", "planter_top_wet_fertilized", "planter", "planter"),
}
