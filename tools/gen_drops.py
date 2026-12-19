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
    "mid_strata_rough_stone": [("mid_strata_stone_piece", 8)],
    "deep_strata_rough_stone": [("deep_strata_stone_piece", 8)],
    "rough_white_stone": [("white_stone", 8)],
}

NOTHING_PREFIX = "infested_"


def bad_break_for(name, spec):
    """List of (item, count) for a block's wrong-tool drops, or None."""
    if name in BAD_BREAK:
        return BAD_BREAK[name]
    if spec.get("kind") == "part" and spec.get("name", "").split("_" + spec.get("shape", "?"))[0] in WOOD_FAMILIES:
        return [("saw_dust", WOOD_PART_SAWDUST[spec["shape"]])]
    return None
