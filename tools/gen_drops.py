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
    # (read) SandAndGravelSlabBlock.dropComponentItemsOnBadBreak: 3 sand piles or 3 gravel piles (a full block gives 6)
    "sand_slab": [("sand_pile", 3)], "gravel_slab": [("gravel_pile", 3)], "sand_and_gravel_slab": [("gravel_pile", 3)],
    # stone
    "white_stone_block": [("white_stone", 5), ("gravel_pile", 1)],            # (read) 5 white stone, gravel count inferred
    "mossy_white_cobble": [("white_stone", 6)],                               # (read) x6
    # (read) MossyCobblestoneBlock drops 6 stone pieces per strata; BTW piece = stone item with strata damage, mid strata = deepslate_piece (idmap)
    "mossy_cobbled_deepslate": [("deepslate_piece", 6)], "deep_strata_mossy_cobblestone": [("deep_strata_stone_piece", 6)],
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
    # uncooked food drops its item (BTW UnfiredPotteryBlock.idDropped)
    "urn_block": [("urn", 1)],                                                  # (read) AestheticNonOpaqueBlock subtype 0 drops the urn item
    "uncooked_cake_block": [("unbaked_cake", 1)],
    "uncooked_pumpkin_pie_block": [("unbaked_pumpkin_pie", 1)],
    "uncooked_bread_block": [("bread_dough", 1)],
    "uncooked_cookies_block": [("unbaked_cookies", 1)],
}

# wet pottery and uncooked food models (BTW UnfiredPotteryBlock.renderBlock boxes, read; fractions of a block in the source).
def _b(*f):
    return tuple(round(v * 16, 3) for v in f)


_CRUCIBLE = [_b(0.0625, 0, 0.0625, 0.1875, 1, 0.8125), _b(0.0625, 0, 0.8125, 0.8125, 1, 0.9375), _b(0.8125, 0, 0.1875, 0.9375, 1, 0.9375),
             _b(0.1875, 0, 0.0625, 0.9375, 1, 0.1875), _b(0.1875, 0, 0.1875, 0.8125, 0.125, 0.8125), _b(0, 0.125, 0, 0.125, 0.875, 0.875),
             _b(0, 0.125, 0.875, 0.875, 0.875, 1), _b(0.875, 0.125, 0.125, 1, 0.875, 1), _b(0.125, 0.125, 0, 1, 0.875, 0.125)]
_PLANTER = [_b(0.125, 0, 0.125, 0.25, 0.6875, 0.75), _b(0.125, 0, 0.75, 0.75, 0.6875, 0.875), _b(0.75, 0, 0.25, 0.875, 0.6875, 0.875),
            _b(0.25, 0, 0.125, 0.875, 0.6875, 0.25), _b(0.25, 0, 0.25, 0.75, 0.125, 0.75), _b(0, 0.6875, 0, 0.125, 1, 0.875),
            _b(0, 0.6875, 0.875, 0.875, 1, 1), _b(0.875, 0.6875, 0.125, 1, 1, 1), _b(0.125, 0.6875, 0, 1, 1, 0.125)]
_VASE = [_b(0.25, 0, 0.25, 0.75, 0.0625, 0.75), _b(0.1875, 0.0625, 0.1875, 0.8125, 0.4375, 0.8125), _b(0.25, 0.4375, 0.25, 0.75, 0.5, 0.75),
         _b(0.375, 0.5, 0.375, 0.625, 0.9375, 0.625), _b(0.3125, 0.9375, 0.3125, 0.6875, 1, 0.6875)]
_URN = [_b(0.375, 0, 0.375, 0.625, 0.0625, 0.625), _b(0.3125, 0.0625, 0.3125, 0.6875, 0.4375, 0.6875), _b(0.375, 0.4375, 0.375, 0.625, 0.5, 0.625),
        _b(0.3125, 0.5, 0.3125, 0.6875, 0.5625, 0.6875), _b(0.375, 0.5625, 0.375, 0.625, 0.625, 0.625)]
UNFIRED_ELEMENTS = {
    "urn_block": _URN,
    "unfired_crucible": _CRUCIBLE, "unfired_planter": _PLANTER, "unfired_vase": _VASE, "unfired_urn": _URN,
    "unfired_mould": [_b(0.3125, 0, 0.3125, 0.6875, 0.125, 0.6875)],
    "uncooked_cake_block": [_b(0.0625, 0, 0.0625, 0.9375, 0.5, 0.9375)],
    "uncooked_pumpkin_pie_block": [_b(0.125, 0, 0.125, 0.875, 0.25, 0.875)],
}


def _cookies(i_aligned):
    ni, nk, sx, sz = (4, 2, 0.125, 0.375) if i_aligned else (2, 4, 0.375, 0.125)
    return [_b(sx + a * 0.25 - 0.0625, 0, sz + k * 0.25 - 0.0625, sx + a * 0.25 + 0.0625, 0.0625, sz + k * 0.25 + 0.0625)
            for a in range(ni) for k in range(nk)]


# lying along X or Z: name -> (boxes along X, boxes along Z). Wet bricks and bread dough: 12 x 4 x 6 sixteenths.
_BRICK_X, _BRICK_Z = [_b(0.125, 0, 0.3125, 0.875, 0.25, 0.6875)], [_b(0.3125, 0, 0.125, 0.6875, 0.25, 0.875)]
UNFIRED_AXIS_ELEMENTS = {
    "unfired_crude_brick_placed": (_BRICK_X, _BRICK_Z), "unfired_nether_brick_placed": (_BRICK_X, _BRICK_Z),
    "uncooked_bread_block": (_BRICK_X, _BRICK_Z), "uncooked_cookies_block": (_cookies(True), _cookies(False)),
}

# Owner playtest 2: a pumpkin can only be harvested with an axe (by hand or any other tool it drops nothing); shears carve it
AXE_ONLY = {"fresh_pumpkin", "carved_pumpkin", "jack_o_lantern"}

NOTHING_PREFIX = "infested_"
NOTHING = {"flaming_ladder", "milk_fluid", "chocolate_milk_fluid", "charred_stump", "nether_groth", "ash_cover_block", "smoldering_log", "wood_cinders"}  # BTW LadderBlockFlaming, the milk puddles, charred stumps, smouldering logs, cinders, ash and Groth drop nothing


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
    "potato_crop": {"tex": ["potatoes_%d" % (a >> 1 if a < 6 else (2 if a == 6 else 3)) for a in range(8)], "full": 7,
                    "drops": [("minecraft:potato", 1, None), ("minecraft:potato", 1, 0.3333333)]},
    "flowering_carrot_crop": {"tex": ["carrot_flowers_%d" % (a >> 1 if a < 6 else (2 if a == 6 else 3)) for a in range(8)],
                              "full": 7, "drops": [("carrot_seeds", 2, None)]},
}
# single-state crop: the hemp top block (one texture, drops hemp, 50 percent seeds)
SINGLE_PLANTS = {"hemp_crop": {"tex": "hemp_top", "drops": [("hemp", 1, None), ("hemp_seeds", 1, 0.5)]}}

# farmland drops loose dirt with the right tool (BTW), dirt piles otherwise
DROP_ITEM_OVERRIDE = {"farmland": "loose_dirt", "fertilized_farmland": "loose_dirt", "legacy_fertilized_farmland": "loose_dirt",
                      "sparse_mycelium": "minecraft:dirt",
                      "deep_strata_cobblestone": "loose_deep_strata_cobblestone"}  # BTW CobblestoneBlock drops the loose block of its strata  # BTW sparse mycelium drops plain dirt

# vanilla silk touch (BTW canSilkHarvest): these keep themselves under silk touch although their drop is something else
SILK_KEEPS = {"deep_strata_cobblestone", "sparse_mycelium"}

# saplings (BTW SaplingBlock): 8 growth stages shown with 4 textures, always drop themselves (also when young)
_SAPLING_STAGE_TEX = [0, 0, 0, 1, 1, 2, 2, 3]
for _t in ("oak", "spruce", "birch", "jungle"):
    CROPS[_t + "_sapling"] = {"tex": ["%s_sapling_%d" % (_t, i) for i in _SAPLING_STAGE_TEX], "full": 7, "always": True,
                              "drops": [(_t + "_sapling", 1, None)]}

# weeds: the weed level (0 to 7) is the block state; shown with 4 textures, drops nothing
CROPS["weeds"] = {"prop": "weeds", "tex": ["weeds_%d" % i for i in (0, 0, 1, 1, 2, 2, 3, 3)], "full": 7, "always": True, "drops": []}
# crops that show weeds over them (a multipart overlay with the weeds models, picked by the "weeds" state)
WEEDY = {"hemp_roots", "wheat_crop", "carrot_crop", "flowering_carrot_crop", "potato_crop"}

# blocks with a wet and a dry top (state "hydrated"): name -> (dry top, wet top, side, bottom); "minecraft:..." is a vanilla texture name
HYDRATED = {
    "farmland": ("minecraft:block/farmland", "minecraft:block/farmland_moist", "minecraft:block/dirt", "minecraft:block/dirt"),
    "fertilized_farmland": ("farmland_fertilized_dry", "farmland_fertilized_wet", "minecraft:block/dirt", "minecraft:block/dirt"),
    "legacy_fertilized_farmland": ("farmland_fertilized_dry", "farmland_fertilized_wet", "minecraft:block/dirt", "minecraft:block/dirt"),
    "planter_soil": ("planter_top_dry", "planter_top_wet", "planter", "planter"),
    "planter_with_soil": ("planter_top_dry", "planter_top_wet", "planter", "planter"),
    "planter_soil_fertilized": ("planter_top_dry_fertilized", "planter_top_wet_fertilized", "planter", "planter"),
}


# placed stone clusters (BTW PlacedStoneBlock): block -> piece item. Up to four pieces, one per corner of the cell.
PLACED_STONES = {"upper_strata_placed_stone": "stone_piece", "deepslate_placed_stone": "deepslate_piece",
                 "deep_strata_placed_stone": "deep_strata_stone_piece", "white_stone_placed_stone": "white_stone"}
# corner order = BTW mask bit 0..3: sw (x<.5, z>.5), se (x>.5, z>.5), ne (x>.5, z<.5), nw (x<.5, z<.5)
PLACED_STONE_CORNERS = ["sw", "se", "ne", "nw"]
# BTW PlacedStoneBlock.models: three variants chosen by position, one box per corner (fractions of a block)
PLACED_STONE_MODELS = [
    [(0.0625, 0, 0.5625, 0.4375, 0.1875, 0.9375), (0.5625, 0, 0.5625, 0.9375, 0.125, 0.9375),
     (0.5625, 0, 0.0625, 0.9375, 0.1875, 0.4375), (0.0625, 0, 0.0625, 0.4375, 0.125, 0.4375)],
    [(0.0625, 0, 0.5625, 0.5, 0.1875, 0.9375), (0.625, 0, 0.5625, 0.9375, 0.125, 0.9375),
     (0.4375, 0, 0.0625, 0.9375, 0.1875, 0.4375), (0.0625, 0, 0.0625, 0.3125, 0.125, 0.4375)],
    [(0.0625, 0, 0.5625, 0.4375, 0.125, 0.9375), (0.5625, 0, 0.5, 0.9375, 0.1875, 0.9375),
     (0.5625, 0, 0.0625, 0.9375, 0.125, 0.375), (0.0625, 0, 0.0625, 0.4375, 0.1875, 0.4375)],
]
