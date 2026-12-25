"""Id mapping for the recipe generator (tools/generate_recipes.py).

Maps BTW CE 3.1.1 recipe names (1.6.4 era, with numeric metadata) to Minecraft 1.20.1 / btcf ids.
Everything here is a CONVENTION of the recipe thread, not a decision of the blocks/items threads. Whoever registers
a block or item under another id edits this file (or the OVERRIDES table) and re-runs the generator.

Result of a lookup is a Ref: dict with exactly one of
  {"id": "ns:path"}           one registry item (a block item has the block's id)
  {"any": ["ns:a", "ns:b"]}   any of several items
  {"tag": "ns:path"}          an item tag
and optionally "nbt" (SNBT string) and "unresolved": true when no rule matched and a placeholder id was made.
"""
import re

ANY = 32767

# 1.6.4 colour order of wool, carpet, stained clay (meta -> colour)
WOOL = ["white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
        "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"]
# 1.6.4 dye metadata -> colour (0 ink sac ... 15 bone meal)
DYE = ["black", "red", "green", "brown", "blue", "purple", "cyan", "light_gray",
       "gray", "pink", "lime", "yellow", "light_blue", "magenta", "orange", "white"]
DYE_ITEM = {"black": "minecraft:ink_sac", "brown": "minecraft:cocoa_beans", "blue": "minecraft:lapis_lazuli",
            "white": "minecraft:bone_meal"}
WOOD = ["oak", "spruce", "birch", "jungle", "blood_wood"]  # BTW wood types 0..4 (4 = blood wood)

# Yarn 1.6.4 name -> 1.20.1 id, same for item and block use. Kind-specific entries: "item:name" / "block:name".
V = {
    "activator_rail": "activator_rail", "anvil_block": "anvil", "arrow": "arrow", "baked_potato": "baked_potato",
    "bed": "red_bed", "birch_stairs": "birch_stairs", "blaze_powder": "blaze_powder", "blaze_rod": "blaze_rod",
    "boat": "oak_boat", "bone": "bone", "book": "book", "bookshelf": "bookshelf", "bow": "bow", "bowl": "bowl",
    "bread": "bread", "brewing_stand": "brewing_stand", "brick": "brick", "brick_stairs": "brick_stairs",
    "bricks": "bricks", "brown_mushroom": "brown_mushroom", "bucket": "bucket", "cactus": "cactus", "cake": "cake",
    "carrot_on_a_stick": "carrot_on_a_stick", "carrots": "carrot", "cauldron": "cauldron",
    "chain_boots": "chainmail_boots", "chain_chestplate": "chainmail_chestplate",
    "chain_helmet": "chainmail_helmet", "chain_leggings": "chainmail_leggings", "chest": "chest",
    "chicken": "chicken", "chicken_cooked": "cooked_chicken", "item:clay": "clay_ball", "block:clay": "clay",
    "clock": "clock", "coal_block": "coal_block", "coal_ore": "coal_ore", "cobweb": "cobweb",
    "comparator": "comparator", "compass": "compass", "cooked_porkchop": "cooked_porkchop", "cookie": "cookie",
    "crafting_table": "crafting_table", "daylight_detector": "daylight_detector", "detector_rail": "detector_rail",
    "diamond": "diamond", "diamond_axe": "diamond_axe", "diamond_block": "diamond_block",
    "diamond_boots": "diamond_boots", "diamond_chestplate": "diamond_chestplate",
    "diamond_helmet": "diamond_helmet", "diamond_hoe": "diamond_hoe", "diamond_horse_armor": "diamond_horse_armor",
    "diamond_leggings": "diamond_leggings", "diamond_ore": "diamond_ore", "diamond_pickaxe": "diamond_pickaxe",
    "diamond_shovel": "diamond_shovel", "diamond_sword": "diamond_sword", "dirt": "dirt",
    "dispenser": "dispenser", "dropper": "dropper", "egg": "egg", "emerald": "emerald",
    "emerald_block": "emerald_block", "emerald_ore": "emerald_ore", "enchanted_book": "enchanted_book",
    "enchanting_table": "enchanting_table", "end_stone": "end_stone", "ender_pearl": "ender_pearl",
    "eye_of_ender": "ender_eye", "feather": "feather", "fence_gate": "oak_fence_gate",
    "fermented_spider_eye": "fermented_spider_eye", "fish": "cod", "fish_cooked": "cooked_cod",
    "fishing_rod": "fishing_rod", "flint": "flint", "flint_and_steel": "flint_and_steel", "furnace": "furnace",
    "glass_block": "glass", "glass_bottle": "glass_bottle", "glass_pane": "glass_pane", "glowstone": "glowstone",
    "gold_axe": "golden_axe", "gold_block": "gold_block", "gold_boots": "golden_boots",
    "gold_chestplate": "golden_chestplate", "gold_helmet": "golden_helmet", "gold_hoe": "golden_hoe",
    "gold_horse_armor": "golden_horse_armor", "gold_ingot": "gold_ingot", "gold_leggings": "golden_leggings",
    "gold_nugget": "gold_nugget", "gold_ore": "gold_ore", "gold_pickaxe": "golden_pickaxe",
    "gold_shovel": "golden_shovel", "gold_sword": "golden_sword", "golden_carrot": "golden_carrot",
    "gravel_block": "gravel", "gunpowder": "gunpowder", "hardened_clay": "terracotta", "hay": "hay_block",
    "heavy_weighted_pressure_plate": "heavy_weighted_pressure_plate", "hopper": "hopper",
    "iron_axe": "iron_axe", "iron_bars": "iron_bars", "iron_block": "iron_block", "iron_boots": "iron_boots",
    "iron_chestplate": "iron_chestplate", "iron_door": "iron_door", "iron_helmet": "iron_helmet",
    "iron_hoe": "iron_hoe", "iron_horse_armor": "iron_horse_armor", "iron_ingot": "iron_ingot",
    "iron_leggings": "iron_leggings", "iron_ore": "iron_ore", "iron_pickaxe": "iron_pickaxe",
    "iron_shovel": "iron_shovel", "iron_sword": "iron_sword", "item_frame": "item_frame",
    "jack_o_lantern": "jack_o_lantern", "jukebox": "jukebox", "jungle_stairs": "jungle_stairs",
    "ladder_block": "ladder", "lapis_block": "lapis_block", "lapis_ore": "lapis_ore",
    "lava_bucket": "lava_bucket", "lead": "lead", "leather": "leather", "leather_boots": "leather_boots",
    "leather_chestplate": "leather_chestplate", "leather_helmet": "leather_helmet",
    "leather_leggings": "leather_leggings", "lever": "lever",
    "light_weighted_pressure_plate": "light_weighted_pressure_plate", "lit_redstone_torch": "redstone_torch",
    "map": "filled_map", "meat": "beef", "item:melon": "melon_slice", "block:melon": "melon",
    "melon_seeds": "melon_seeds", "milk_bucket": "milk_bucket", "minecart": "minecart",
    "minecart_chest": "chest_minecart", "minecart_furnace": "furnace_minecart",
    "minecart_hopper": "hopper_minecart", "minecarttnt": "tnt_minecart", "mossy_cobblestone": "mossy_cobblestone",
    "mushroom_stew": "mushroom_stew", "mycelium": "mycelium", "name_tag": "name_tag",
    "nether_brick_fence": "nether_brick_fence", "nether_brick_stairs": "nether_brick_stairs",
    "item:nether_bricks": "nether_brick", "block:nether_bricks": "nether_bricks", "nether_quartz": "quartz",
    "nether_quartz_ore": "nether_quartz_ore", "nether_star": "nether_star", "nether_wart": "nether_wart",
    "netherrack": "netherrack", "noteblock": "note_block", "obsidian": "obsidian", "paper": "paper",
    "piston": "piston", "porkchop": "porkchop", "potato": "potato", "pumpkin": "pumpkin",
    "pumpkin_pie": "pumpkin_pie", "pumpkin_seeds": "pumpkin_seeds", "quartz_block": "quartz_block",
    "quartz_stairs": "quartz_stairs", "rail_block": "rail", "red_mushroom": "red_mushroom",
    "redstone": "redstone", "redstone_block": "redstone_block", "redstone_lamp": "redstone_lamp",
    "redstone_ore": "redstone_ore", "rotten_flesh": "rotten_flesh", "saddle": "saddle", "sand_block": "sand",
    "sandstone": "sandstone", "sandstone_stairs": "sandstone_stairs", "shears": "shears", "sign": "oak_sign",
    "slimeball": "slime_ball", "splash_potion": "splash_potion", "snow_block": "snow_block", "snow_layer": "snow", "snowball": "snowball",
    "soulsand": "soul_sand", "spider_eye": "spider_eye", "spruce_stairs": "spruce_stairs",
    "steak": "cooked_beef", "stick": "stick", "sticky_piston": "sticky_piston", "stone_axe": "stone_axe",
    "stone_brick_stairs": "stone_brick_stairs", "stone_bricks": "cobblestone",  # Yarn 1.6.4 misnames: this is cobblestone
    "stone_button": "stone_button", "stone_hoe": "stone_hoe", "stone_pickaxe": "stone_pickaxe",
    "stone_pressure_plate": "stone_pressure_plate", "stone_shovel": "stone_shovel", "stone_stairs": "cobblestone_stairs",
    "stone_sword": "stone_sword", "string": "string", "sugar": "sugar", "sugarcane": "sugar_cane", "tnt": "tnt",
    "torch": "torch", "trapdoor": "oak_trapdoor", "trapped_chest": "trapped_chest",
    "tripwire_hook": "tripwire_hook", "vine": "vine", "water_bucket": "water_bucket", "wheat": "wheat",
    "wheat_seeds": "wheat_seeds", "wood_axe": "wooden_axe", "wood_hoe": "wooden_hoe",
    "wood_pickaxe": "wooden_pickaxe", "wood_shovel": "wooden_shovel", "wood_sword": "wooden_sword",
    "wooden_button": "oak_button", "wooden_door": "oak_door", "wooden_fence": "oak_fence",
    "wooden_pressure_plate": "oak_pressure_plate", "wooden_stairs": "oak_stairs", "writable_book": "writable_book",
    "yellow_flower": "dandelion", "apple": "apple", "fireball": "fire_charge", "golden_apple": "golden_apple",
    "grass_block": "grass_block", "poisonous_potato": "poisonous_potato", "written_book": "written_book", "empty_map": "map", "powered_rail": "powered_rail", "fire": "fire", "lit_redstone_torch_": "redstone_torch",
}

# name -> {meta: id or "#tag"}; ANY key = any metadata. Keys use the same kind prefixes as V.
VM = {
    "coal": {0: "coal", 1: "charcoal", ANY: "#minecraft:coals"},
    "log": {0: "oak_log", 1: "spruce_log", 2: "birch_log", 3: "jungle_log", ANY: "#minecraft:logs"},
    "planks": {0: "oak_planks", 1: "spruce_planks", 2: "birch_planks", 3: "jungle_planks",
               4: "btcf:blood_wood_planks", ANY: "#minecraft:planks"},
    "wooden_slab": {0: "oak_slab", 1: "spruce_slab", 2: "birch_slab", 3: "jungle_slab", 4: "btcf:blood_wood_slab",
                    ANY: "#minecraft:wooden_slabs"},
    "sapling": {0: "oak_sapling", 1: "spruce_sapling", 2: "birch_sapling", 3: "jungle_sapling",
                ANY: "#minecraft:saplings"},
    "red_flower": {0: "poppy", 1: "blue_orchid", 2: "allium", 3: "azure_bluet", 4: "red_tulip", 5: "orange_tulip",
                   6: "white_tulip", 7: "pink_tulip", 8: "oxeye_daisy", ANY: "#minecraft:small_flowers"},
    "skull": {0: "skeleton_skull", 1: "wither_skeleton_skull", 2: "zombie_head", 3: "player_head",
              4: "creeper_head", 5: "dragon_head"},
    "stone_block": {0: "stone", 1: "btcf:mid_strata_stone", 2: "btcf:deep_strata_stone", ANY: "stone"},
    "stone_bricks": {0: "cobblestone", 1: "btcf:mid_strata_cobblestone", 2: "btcf:deep_strata_cobblestone",
                     ANY: "cobblestone"},
    "leaves": {0: "oak_leaves", 1: "spruce_leaves", 2: "birch_leaves", 3: "jungle_leaves", ANY: "#minecraft:leaves"},
    "tallgrass": {0: "dead_bush", 1: "grass", 2: "fern"},
    "mossy_cobblestone": {0: "mossy_cobblestone", 1: "btcf:mid_strata_mossy_cobblestone",
                          2: "btcf:deep_strata_mossy_cobblestone"},
    "cobblestone_wall": {0: "cobblestone_wall", 1: "mossy_cobblestone_wall",
                         4: "btcf:mid_strata_cobblestone_wall", 5: "btcf:mid_strata_mossy_cobblestone_wall",
                         8: "btcf:deep_strata_cobblestone_wall", 9: "btcf:deep_strata_mossy_cobblestone_wall"},
    "stone_slab": {0: "stone_slab", 1: "sandstone_slab", 3: "cobblestone_slab", 4: "brick_slab",
                   5: "stone_brick_slab", 6: "nether_brick_slab", 7: "quartz_slab"},
    "sandstone": {0: "sandstone", 1: "chiseled_sandstone", 2: "cut_sandstone", ANY: "sandstone"},
}

BTW_ITEMS_DAMAGE_PROGRESS = {  # items whose meta is a progress/damage value, not a variant (meta dropped)
    "boneCarving", "sinewExtractingBeef", "sinewExtractingWolf", "wickerWeaving", "webUntangling", "knitting",
}

# Explicit BTW overrides: "name" or "name#meta" -> id (already namespaced) or "#tag"
OVERRIDES = {
    # one block with a lit property (machine thread) replaces BTW's off and on blocks
    "lightBlockOff": "btcf:light_block", "lightBlockOn": "btcf:light_block",
    "aestheticOpaque#0": "btcf:wicker_block", "aestheticOpaque#1": "btcf:dung_block",
    "aestheticOpaque#2": "btcf:steel_block", "aestheticOpaque#3": "btcf:hellfire_block",
    "aestheticOpaque#4": "btcf:padding_block", "aestheticOpaque#5": "btcf:soap_block",
    "aestheticOpaque#6": "btcf:rope", "aestheticOpaque#7": "btcf:flint_block",
    "aestheticOpaque#8": "btcf:netherrack_with_growth", "aestheticOpaque#9": "btcf:white_stone",
    "aestheticOpaque#10": "btcf:white_cobblestone", "aestheticOpaque#11": "btcf:barrel",
    "aestheticOpaque#12": "btcf:chopping_block_dirty", "aestheticOpaque#13": "btcf:chopping_block",
    "aestheticOpaque#14": "btcf:ender_block", "aestheticOpaque#15": "btcf:bone_block",
    "aestheticEarth#0": "btcf:blight_level_0", "aestheticEarth#1": "btcf:blight_level_1",
    "aestheticEarth#2": "btcf:blight_level_2", "aestheticEarth#3": "btcf:blight_roots_level_2",
    "aestheticEarth#4": "btcf:blight_level_3", "aestheticEarth#5": "btcf:blight_roots_level_3",
    "aestheticEarth#6": "btcf:packed_earth", "aestheticEarth#7": "btcf:dung_earth",
    "aestheticVegetation#0": "btcf:vine_trap", "aestheticVegetation#1": "btcf:vine_trap",
    "aestheticVegetation#2": "btcf:blood_wood_sapling", "aestheticVegetation#3": "btcf:blood_leaves",
    "aestheticNonOpaque#0": "btcf:urn", "aestheticNonOpaque#1": "btcf:stone_column",
    "aestheticNonOpaque#2": "btcf:stone_pedestal", "aestheticNonOpaque#3": "btcf:stone_pedestal",
    "aestheticNonOpaque#4": "btcf:stone_table", "aestheticNonOpaque#5": "btcf:wicker_slab",
    "aestheticNonOpaque#6": "btcf:grate", "aestheticNonOpaque#7": "btcf:wicker_block_thin",
    "aestheticNonOpaque#8": "btcf:slats", "aestheticNonOpaque#9": "btcf:wicker_slab",
    "aestheticNonOpaque#10": "btcf:white_cobblestone_slab", "aestheticNonOpaque#11": "btcf:white_cobblestone_slab",
    "aestheticNonOpaque#12": "btcf:lightning_rod",
    "unfiredPottery#0": "btcf:unfired_crucible", "unfiredPottery#1": "btcf:unfired_planter",
    "unfiredPottery#2": "btcf:unfired_vase", "unfiredPottery#3": "btcf:unfired_urn",
    "unfiredPottery#4": "btcf:unfired_mould", "unfiredPottery#5": "btcf:unfired_crude_brick_placed",
    "unfiredPottery#6": "btcf:unfired_crude_brick_placed", "unfiredPottery#7": "btcf:unfired_nether_brick_placed",
    "unfiredPottery#8": "btcf:unfired_nether_brick_placed", "unfiredPottery#9": "btcf:uncooked_cake_block",
    "unfiredPottery#10": "btcf:uncooked_cookies_block", "unfiredPottery#11": "btcf:uncooked_cookies_block",
    "unfiredPottery#12": "btcf:uncooked_pumpkin_pie_block", "unfiredPottery#13": "btcf:uncooked_bread_block",
    "unfiredPottery#14": "btcf:uncooked_bread_block",
    "planter#0": "btcf:planter", "planter#1": "btcf:planter_soil", "planter#2": "btcf:planter_soil_fertilized",
    "planter#8": "btcf:planter_soul_sand",
    "companionCube#1": "btcf:companion_slab", "whiteStoneStairs#8": "btcf:white_stone_stairs",
    "whiteStoneBrick#1": "btcf:white_stone_brick_mossy", "whiteStoneBrick#2": "btcf:white_stone_brick_cracked",
    "whiteStoneBrick#3": "btcf:white_stone_brick_chiseled", "whiteCobbleWall#1": "btcf:mossy_white_cobble_wall",
    "whiteCobbleWall#0": "btcf:white_cobblestone_wall",
    "dirtSlab#1": "btcf:grass_slab", "dirtSlab#3": "btcf:dirt_slab_packed",
    "sandAndGravelSlab#0": "btcf:sand_slab", "sandAndGravelSlab#1": "btcf:gravel_slab",
    "legacyStoneAndOakCorner#0": "btcf:legacy_oak_corner", "legacyStoneAndOakCorner#8": "btcf:legacy_stone_corner",
    "legacyStoneAndOakSiding#0": "btcf:legacy_stone_siding", "legacyStoneAndOakSiding#1": "btcf:legacy_oak_siding",
    "bark#5": "btcf:bark",
    # BTW blocks that are vanilla blocks in 1.20.1 (blocks/items thread: tools/gen_registry.py VANILLA_OVERRIDE)
    "chest": "minecraft:chest", "web": "minecraft:cobweb", "workbench": "minecraft:crafting_table",
    "woodenDoor": "minecraft:oak_door",
    # ids that the power and heat ports registered under another name (see src/main/resources/btcf_registry/external.json)
    "windMill": "btcf:windmill", "verticalWindMill": "btcf:vertical_windmill", "windMillBlade": "btcf:sail",
    "ropeBlock": "btcf:rope",
    "unlitCampfire": "btcf:campfire", "idleOven": "btcf:oven", "idleLooseOven": "btcf:loose_oven",
}

# Families with a strata meta: block name -> id by strata meta (0 stone, 1 mid, 2 deep)
STRATA_FAMILY = {
    "stoneSlab": "{s}stone_slab", "cobblestoneSlab": "{s}cobblestone_slab", "stoneBrickSlab": "{s}stone_brick_slab",
    "stone": "{s}stone_piece", "stoneBrick": "{s}stone_brick_piece",
}
STRATA_PREFIX = {0: "", 1: "mid_strata_", 2: "deep_strata_"}
LOOSE_STRATA = {"looseCobblestone", "looseCobblestoneSlab", "looseStoneBrick", "looseStoneBrickSlab"}
COLORED = {"wool": "{c}_wool_piece", "woolKnit": "{c}_knit_wool", "woolSlab": "{c}_wool_slab",
           "candle": "{c}_candle"}


# Decision 4: the middle strata layer is vanilla deepslate, so BTW's mid-strata blocks are not registered as such. Recipe
# ids that named one are mapped to the nearest vanilla deepslate block; the rest (mossy, loose, pieces, siding, corner,
# bench, moulding, column, pedestal, table) become btcf deepslate blocks (deepslate_name below, registered by gen_registry).
MID_STRATA_TO_DEEPSLATE = {
    "stone": "deepslate",
    "cobblestone": "cobbled_deepslate", "cobblestone_slab": "cobbled_deepslate_slab",
    "cobblestone_stairs": "cobbled_deepslate_stairs", "cobblestone_wall": "cobbled_deepslate_wall",
    "stone_slab": "polished_deepslate_slab", "stone_stairs": "polished_deepslate_stairs",
    "stone_wall": "polished_deepslate_wall",
    "stone_bricks": "deepslate_bricks", "cracked_stone_bricks": "cracked_deepslate_bricks",
    "chiseled_stone_bricks": "chiseled_deepslate", "stone_brick_slab": "deepslate_brick_slab",
    "stone_brick_stairs": "deepslate_brick_stairs", "stone_brick_wall": "deepslate_brick_wall",
}


PART_SHAPES = "siding|corner|bench|moulding|column|pedestal|table"
MID_STRATA_RENAME = {
    "mid_strata_placed_stone": "deepslate_placed_stone",
    "mid_strata_stone_piece": "deepslate_piece", "mid_strata_stone_brick_piece": "deepslate_brick_piece",
    "mid_strata_mossy_cobblestone": "mossy_cobbled_deepslate",
    "mid_strata_mossy_cobblestone_wall": "mossy_cobbled_deepslate_wall",
    "mid_strata_mossy_stone_bricks": "mossy_deepslate_bricks",
    "loose_mid_strata_cobblestone": "loose_cobbled_deepslate",
    "loose_mid_strata_cobblestone_slab": "loose_cobbled_deepslate_slab",
    "loose_mid_strata_stone_brick": "loose_deepslate_brick",
    "loose_mid_strata_stone_brick_slab": "loose_deepslate_brick_slab",
}


def deepslate_name(name):
    """btcf name (no namespace) of the deepslate version of a mid-strata block or item that vanilla has no block for,
    or None. Registered by tools/gen_registry.py (the mid-strata names are renamed there), named by the recipes here."""
    if name in MID_STRATA_RENAME:
        return MID_STRATA_RENAME[name]
    m = re.fullmatch(r"mid_strata_stone_(%s)" % PART_SHAPES, name)
    if m:
        return "deepslate_" + m.group(1)
    m = re.fullmatch(r"mid_strata_stone_brick_(%s)" % PART_SHAPES, name)
    if m:
        return "deepslate_brick_" + m.group(1)
    return None


def is_mid_strata(i):
    return "mid_strata_" in i


def mid_to_deepslate(i):
    """Vanilla deepslate id for a btcf mid-strata id, or None when there is none."""
    if i.startswith("btcf:mid_strata_") and i[len("btcf:mid_strata_"):] in MID_STRATA_TO_DEEPSLATE:
        return "minecraft:" + MID_STRATA_TO_DEEPSLATE[i[len("btcf:mid_strata_"):]]
    return None


def snake(name):
    s = re.sub(r"([a-z0-9])([A-Z])", r"\1_\2", name)
    s = re.sub(r"([A-Z]+)([A-Z][a-z])", r"\1_\2", s)
    return s.lower()


def ns(path):
    return path if ":" in path else "minecraft:" + path


class IdMap:
    def __init__(self, block_names, item_names):
        self.blocks = set(block_names)
        self.items = set(item_names)
        self.unresolved = {}   # key -> count
        self.notes = {}        # key -> note about a rule that guessed
        self.used = {}         # btcf id -> count of references
        self.tags_used = {}    # btcf item tag -> count of references

    # ---- helpers
    def _ref(self, value, nbt=None):
        if isinstance(value, dict):
            return value
        if value.startswith("#"):
            return {"tag": value[1:]}
        value = ns(value)
        value = self._deepslate(value)
        if value.startswith("btcf:") and not is_mid_strata(value):
            self.used[value] = self.used.get(value, 0) + 1
        r = {"id": value}
        if nbt:
            r["nbt"] = nbt
        return r

    @staticmethod
    def _deepslate(value):
        """A btcf mid-strata id becomes a vanilla deepslate id, or a btcf deepslate id, or stays (no mapping)."""
        if is_mid_strata(value):
            if mid_to_deepslate(value):
                return mid_to_deepslate(value)
            d = deepslate_name(value.split(":", 1)[-1])
            if d:
                return "btcf:" + d
        return value

    def _unresolved(self, key, path):
        self.unresolved[key] = self.unresolved.get(key, 0) + 1
        return self._ref("btcf:" + path)

    def _any(self, ids):
        ids = [i if ":" in i else "btcf:" + i for i in ids]
        mapped = []
        for i in ids:
            i = self._deepslate(i)
            if is_mid_strata(i):
                i = None   # no equivalent at all: left out of the alternatives
            if i and i not in mapped:
                mapped.append(i)
        ids = mapped
        for i in ids:
            if i.startswith("btcf:"):
                self.used[i] = self.used.get(i, 0) + 1
        return {"any": ids}

    # ---- vanilla
    def vanilla(self, kind, name, meta):
        mkey = f"{kind}:{name}"
        if meta is None:
            meta = 0   # a 1.6.4 stack written without damage has damage 0
        if name == "potion":
            return self._ref("potion", nbt='{Potion:"minecraft:water"}')
        if name == "dyes":
            if meta in (ANY, None):
                return {"tag": "forge:dyes"}
            c = DYE[meta]
            return self._ref(DYE_ITEM.get(c, f"{c}_dye"))
        if name == "wool":
            if meta in (ANY, None):
                return {"tag": "minecraft:wool"}
            return self._ref(f"{WOOL[meta]}_wool")
        if name == "carpet":
            if meta in (ANY, None):
                return {"tag": "minecraft:wool_carpets"}
            return self._ref(f"{WOOL[meta]}_carpet")
        if name == "tainted_hardened_clay":
            if meta in (ANY, None):
                return {"tag": "minecraft:terracotta"}
            return self._ref(f"{WOOL[meta]}_terracotta")
        if name == "stone_brick" and meta != ANY:
            variants = ["stone_bricks", "mossy_stone_bricks", "cracked_stone_bricks", "chiseled_stone_bricks"]
            strata = meta >> 2
            if strata > 2:
                return self._unresolved(f"vanilla:{name}#{meta}", f"unmapped_{name}_m{meta}")
            v = variants[meta & 3]
            return self._ref(v if strata == 0 else f"btcf:{STRATA_PREFIX[strata]}{v}")
        if name == "stone_brick":
            return self._any([f"{STRATA_PREFIX[st]}stone_bricks" if st else "minecraft:stone_bricks" for st in range(3)])
        if name in VM:
            table = VM[name]
            m = 0 if meta is None else meta
            if name == "log" and m not in (ANY,):
                m &= 3
            if name == "wooden_slab" and m not in (ANY,):
                m &= 7   # bit 3 = upper half
            if m in table:
                return self._ref(table[m])
            if ANY in table and m == ANY:
                return self._ref(table[ANY])
            return self._unresolved(f"vanilla:{name}#{m}", f"unmapped_{name}_m{m}")
        if mkey in V:
            return self._ref(V[mkey])
        if name in V:
            return self._ref(V[name])
        return self._unresolved(f"vanilla:{name}", f"unmapped_{name}")

    # ---- btw
    def btw(self, kind, name, meta):
        m = 0 if meta is None else meta
        in_b, in_i = name in self.blocks, name in self.items
        suffix = ""
        if in_b and in_i and kind == "block":
            suffix = "_block"
        if name in BTW_ITEMS_DAMAGE_PROGRESS:
            return self._ref("btcf:" + snake(name))
        # explicit overrides
        k = f"{name}#{m}"
        if k in OVERRIDES:
            return self._ref(OVERRIDES[k])
        if name in OVERRIDES:
            return self._ref(OVERRIDES[name])
        # colour families
        if name in COLORED:
            if m == ANY:
                return self._any([COLORED[name].format(c=c) for c in WOOL])
            if name == "candle" and m == 16:
                return self._ref("btcf:candle")
            if 0 <= m <= 15:
                # wool pieces and knit wool are items: BTW numbers them in dye order (0 black ... 15 white; read from the
                # dye recipes: black dye + meta 15 gives meta 0). Slabs and candles use the block order.
                palette = DYE if name in ("wool", "woolKnit") else WOOL
                return self._ref("btcf:" + COLORED[name].format(c=palette[m]))
        if name == "arcaneScroll":
            return self._ref("btcf:arcane_scroll", nbt=None if m == ANY else f"{{Scroll:{m}}}")
        if re.fullmatch(r"(oak|spruce|birch|jungle)Sapling", name):
            return self._ref("btcf:" + snake(name))   # meta is the growth stage
        if name == "vase":
            if m == 0:
                return self._ref("btcf:vase")
            if 1 <= m <= 15:
                return self._ref(f"btcf:{WOOL[m]}_vase")
        if name == "tuningFork":
            return self._ref("btcf:tuning_fork", nbt=None if m == ANY else f"{{Note:{m}}}")
        if name == "bark":
            if m == ANY:
                return self._any([f"{w}_bark" for w in WOOD])
            if 0 <= m < len(WOOD):
                return self._ref(f"btcf:{WOOD[m]}_bark")
        if name in STRATA_FAMILY:
            if m == ANY:
                return self._any([STRATA_FAMILY[name].format(s=p) for p in STRATA_PREFIX.values()])
            if m in STRATA_PREFIX:
                return self._ref("btcf:" + STRATA_FAMILY[name].format(s=STRATA_PREFIX[m]))
        if name in LOOSE_STRATA:
            s = {0: 0, 4: 1, 8: 2}.get(m)
            if s is not None:
                base = snake(name)  # loose_cobblestone
                return self._ref("btcf:" + base.replace("loose_", "loose_" + STRATA_PREFIX[s], 1))
        # wood families: <wood>WoodSidingAndCorner, <wood>WoodMouldingAndDecorative
        mt = re.fullmatch(r"(oak|spruce|birch|jungle|bloodWood)Wood(SidingAndCorner|MouldingAndDecorative)", name)
        mt2 = re.fullmatch(r"(.+?)(SidingAndCorner|MouldingAndDecorative)", name)
        if mt2 and name != "legacyStoneAndOakSiding":
            base = snake(mt.group(1) if mt else mt2.group(1))
            fam = mt2.group(2)
            if m == ANY:
                shapes = ["siding", "corner", "bench", "wall"] if fam == "SidingAndCorner" else [
                    "moulding", "column", "pedestal", "table"]
                return self._any([f"{base}_{x}" for x in shapes])
            if fam == "SidingAndCorner":
                if m in (12, 14):
                    return self._ref(f"btcf:{base}_{'bench' if m == 12 else 'wall'}")
                return self._ref(f"btcf:{base}_{'corner' if m & 1 else 'siding'}")
            deco = {12: "column", 13: "pedestal", 14: "pedestal", 15: "table"}
            return self._ref(f"btcf:{base}_{deco[m] if m in deco else 'moulding'}")
        # wood stub items: a decorative stub's damage = type&3 | type>>2<<4 | sub<<2; a plain stub's damage is the wood type
        ms = re.fullmatch(r"wood(Siding|Moulding|Corner)(Decorative)?Stub(ID)?", name)
        if ms:
            typ = (m & 3) | ((m >> 4) << 2) if ms.group(2) else m
            sub = (m >> 2) & 3
            if typ < len(WOOD):
                shape = {"Siding": "siding", "Moulding": "moulding", "Corner": "corner"}[ms.group(1)]
                if ms.group(2):
                    # Decorative stubs (BTW TYPE_BENCH 0, TYPE_FENCE 1; TYPE_COLUMN 0, TYPE_PEDESTAL 1, TYPE_TABLE 2).
                    # The fence is our "wall".
                    shape = {"Siding": ["bench", "wall", "wall", "wall"][sub],
                             "Moulding": ["column", "pedestal", "table", "table"][sub]}.get(ms.group(1), shape)
                return self._ref(f"btcf:{WOOD[typ]}_{shape}")
        # default: snake case of the BTW name; meta must be 0 / none / any
        base = "btcf:" + snake(name) + suffix
        if m in (0, ANY):
            return self._ref(base)
        # metas the rules above did not cover: placeholder, listed in the manifest
        return self._unresolved(f"btw:{name}#{m}", snake(name) + f"_m{m}")

    def resolve(self, ref, kind=None):
        """ref: dict from the recipe data with 'item' or 'block' or 'tag' (+ 'meta'). Returns a Ref."""
        if "tag" in ref:
            return {"tag": self.tag(ref["tag"])}
        key = "block" if "block" in ref else "item"
        full = ref[key]
        meta = ref.get("meta")
        ns_, name = full.split(":", 1)
        if ns_ == "vanilla":
            return self.vanilla(key, name, meta)
        return self.btw(key, name, meta)

    _TAGS = None

    @classmethod
    def tag_ids(cls):
        """BTWTags field name -> btcf item tag id, from data/tags.json (tools/extract_tags.py)"""
        if cls._TAGS is None:
            import json
            import os
            path = os.path.join(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))), "data", "tags.json")
            with open(path, encoding="utf-8") as f:
                cls._TAGS = {t["field"]: "btcf:" + t["id"] for t in json.load(f)["tags"]}
        return cls._TAGS

    def tag(self, name):
        m = re.fullmatch(r"BTWTags\.(\w+\[\d+\])", name)
        key = m.group(1) if m else name
        t = self.tag_ids().get(key)
        if t is None:
            self.unresolved["tag:" + name] = self.unresolved.get("tag:" + name, 0) + 1
            t = "btcf:unmapped_" + snake(name)
        self.tags_used[t] = self.tags_used.get(t, 0) + 1
        return t
