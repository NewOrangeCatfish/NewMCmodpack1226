#!/usr/bin/env python3
"""Generate the btcf block and item registry spec plus the assets that go with it.

Reads  data/blocks.json, data/items.json (our own extracted data) and, for names and art, work/jar (the unpacked
       BTW CE 3.1.1 jar from tools/decompile_btw.sh; never committed).
Writes src/main/resources/btcf_registry/{blocks,items,sounds}.json  spec read by the Java registrars
       src/main/resources/assets/btcf/...   blockstates, models, lang, sounds.json, textures, sounds
       src/main/resources/data/btcf/...     loot tables
       src/main/resources/data/minecraft/tags/blocks/mineable/*.json and data/btcf/tags/blocks/needs_*.json
       docs/assets-register.tsv             one row per copied BTW CE asset

Usage: python3 -I tools/gen_registry.py         (needs work/jar)
       python3 -I tools/gen_registry.py --check  (no work/ needed: compares committed spec with data/*.json)

Textures and sounds are BTW CE assets (CC BY 4.0, a few files MIT from other authors, see CREDITS.md). Vanilla
Minecraft textures are never copied: models point at minecraft:block/... names instead.
"""
import copy, json, os, re, shutil, struct, sys, zlib
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_drops as GD
import gen_variants as GV  # noqa: E402  (our own module next to this script)
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "recipes"))
import idmap as RM  # noqa: E402  (names of the deepslate versions, shared with the recipe generator)

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
JAR = os.path.join(ROOT, "work", "jar")
RES = os.path.join(ROOT, "src", "main", "resources")
ASSETS = os.path.join(RES, "assets", "btcf")
DATA = os.path.join(RES, "data", "btcf")
SPEC_DIR = os.path.join(RES, "btcf_registry")


# every file this generator writes (repo-relative); used to delete stale files without touching other threads' files
WRITTEN = set()


def DROPPED(name):
    """Ids that are not registered because Decision 4 replaces them (mid strata = vanilla deepslate)."""
    return "mid_strata" in name or "midstrata" in name


# Texture keys of the deepslate versions that keep a BTW mid-strata block's shape: vanilla textures by reference.
# Mossy and loose blocks have no vanilla texture, so they keep their BTW mid-strata one.
def deepslate_tex(new):
    if re.fullmatch(r"deepslate_(siding|corner|bench|moulding|column|pedestal|table)", new):
        return "minecraft:polished_deepslate"
    if re.fullmatch(r"deepslate_brick_(siding|corner|bench|moulding|column|pedestal|table)", new):
        return "minecraft:deepslate_bricks"
    return None


def apply_decision_4(specs, tex_of, rec_of=None):
    """Mid-strata blocks and items: renamed to their deepslate version where vanilla has none, dropped otherwise."""
    out = []
    for sp in specs:
        old = sp["name"]
        if not DROPPED(old):
            out.append(sp)
            continue
        new = RM.deepslate_name(old)
        if not new:
            continue
        sp["name"] = new
        sp["display"] = pretty(new)
        for d in (tex_of, rec_of):
            if d is not None and old in d:
                d[new] = d.pop(old)
        t = deepslate_tex(new)
        if t and tex_of is not None:
            tex_of[new] = t
        out.append(sp)
    renamed = {sp["name"] for sp in out}
    for sp in out:
        b = sp.get("base")
        if isinstance(b, dict) and b.get("btcf") and DROPPED(b["btcf"]):
            b["btcf"] = RM.deepslate_name(b["btcf"]) or b["btcf"]
    return out


def cp(src, dst):
    os.makedirs(os.path.dirname(dst), exist_ok=True)
    shutil.copyfile(src, dst)
    WRITTEN.add(os.path.relpath(dst, ROOT).replace(os.sep, "/"))


def snake(n):
    # same rule as tools/recipes/idmap.py so recipe ids and registry ids agree
    n = re.sub(r"\[(\d+)\]", r"_\1", n)
    n = re.sub(r"([a-z0-9])([A-Z])", r"\1_\2", n)
    n = re.sub(r"([A-Z]+)([A-Z][a-z])", r"\1_\2", n)
    return n.lower()


def pretty(n):
    return " ".join(w.capitalize() for w in snake(n).split("_"))


def lc(n):
    return n[0].lower() + n[1:]


# BTW records that are patched vanilla blocks. 1.20.1 already has them; the change belongs to the vanilla-changes work.
VANILLA_OVERRIDE = {
    "workbench": "vanilla crafting table (BTW changes its recipes)",
    "chest": "vanilla chest",
    "web": "vanilla cobweb",
    "woodenDoor": "vanilla wooden door",
}
# 1.6.4 double-slab ids. A 1.20.1 SlabBlock has a double state, so these fold into the single slab record.
MERGED = {"whiteStoneDoubleSlab": "whiteStoneSlab", "cobblestoneDoubleSlab": "cobblestoneSlab",
          "stoneBrickDoubleSlab": "stoneBrickSlab", "stoneDoubleSlab": "stoneSlab", "woolSlabTop": "woolSlab"}

# Blocks and items that other threads register in their own packages (power, heat, worldgen). They are listed in the spec
# under "external" and nothing is generated or registered for them here. Value = owning package.
EXTERNAL_BLOCKS = {
    "axle": "power", "axlePowerSource": "power", "gearBox": "power", "redstoneClutch": "power", "handCrank": "power",
    "pulley": "power", "anchor": "power", "platform": "power", "ropeBlock": "power",
    "hibachi": "heat", "bellows": "heat", "stokedFire": "heat", "looseBrick": "heat", "kiln": "heat",
    "cauldron": "heat", "crucible": "heat", "soulforge": "heat",
    "unlitCampfire": "heat", "smallCampfire": "heat", "mediumCampfire": "heat", "largeCampfire": "heat",
    "idleOven": "heat", "burningOven": "heat", "idleLooseOven": "heat", "burningLooseOven": "heat",
    # powered machines (package machine): their own classes, block entities, models and textures
    "millstone": "machine", "saw": "machine", "turntable": "machine", "hopper": "machine", "blockDispenser": "machine",
    "detectorBlock": "machine", "detectorLogic": "machine", "glowingDetectorLogic": "machine", "lens": "machine",
    "buddyBlock": "machine", "lightBlockOff": "machine", "lightBlockOn": "machine",
    # sun-baked crude bricks (package brick): own classes, block entity, models, loot tables
    "placedUnfiredCrudeBrick": "brick", "placedBrick": "brick",
    # bedroll (package bedroll): own class, models, block state, loot table
    "bedroll": "bedroll",
    # placeable ore chunks (package orechunk): own class, models, block states, loot tables
    "ironOreChunk": "orechunk", "goldOreChunk": "orechunk",
}
# external block registry ids that differ from snake(BTW name)
EXTERNAL_REG = {"axlePowerSource": "powered_axle", "ropeBlock": "rope", "unlitCampfire": "campfire", "smallCampfire": "campfire",
                "mediumCampfire": "campfire", "largeCampfire": "campfire", "idleOven": "oven", "burningOven": "oven",
                "idleLooseOven": "loose_oven", "burningLooseOven": "loose_oven",
                "bedroll": "bedroll_block", "ironOreChunk": "iron_ore_chunk_block", "goldOreChunk": "gold_ore_chunk_block", "glowingDetectorLogic": "detector_logic", "lightBlockOff": "light_block", "lightBlockOn": "light_block"}
# ids of variant blocks that other threads already register (worldgen: deep strata stone and the deep ores)
VARIANT_EXTERNAL = {"deep_strata_stone": "worldgen"}
EXTERNAL_ITEMS = {"gear": "power", "waterWheel": "power", "windMill": "power", "verticalWindMill": "power",
                  "windMillBlade": "power", "rope": "power", "hempFibers": "power", "sawDust": "power"}
EXTERNAL_ITEM_REG = {"windMill": "windmill", "verticalWindMill": "vertical_windmill", "windMillBlade": "sail"}

MACHINE = {
    "VesselBlock", "KilnBlock", "HopperBlock", "SawBlock", "MillstoneBlock", "TurntableBlock", "PulleyBlock",
    "BellowsBlock", "HibachiBlock", "PlatformBlock", "BlockDispenserBlock", "ScrewPumpBlock", "SoulforgeBlock",
    "DormantSoulforgeBlock", "InfernalEnchanterBlock", "AxleBlock", "GearBoxBlock", "HandCrankBlock",
    "PlacedShaftBlock", "AnchorBlock", "DetectorBlock", "DetectorLogicBlock", "LensBlock", "BuddyBlock",
    "PistonShovelBlock", "OvenBlock", "CampfireBlock", "LoomBlock", "CementBlock", "StokedFireBlock",
    "BasketBlock", "PlanterBlockBase", "UnfiredPotteryBlock", "MiningChargeBlock", "LightningRodBlock",
    "WorkStumpBlock", "PlacedToolBlock", "RopeBlock", "StakeBlock", "StakeStringBlock", "CompanionCubeBlock",
    "CookingVesselBlock",
}

VANILLA_SOUND = {"wood": "WOOD", "stone": "STONE", "metal": "METAL", "grass": "GRASS", "cloth": "WOOL",
                 "sand": "SAND", "gravel": "GRAVEL", "glass": "GLASS"}
VANILLA_STEP_REFS = {"cropStepSound": "CROP", "grassStepSound": "GRASS", "squishStepSound": "SLIME_BLOCK"}
STRATA_DIR = {"cobblestoneStepSound": "stone", "stoneStepSound": "stone",
              "cobblestoneStrata2StepSound": "stone_strata_2", "stoneStrata2StepSound": "stone_strata_2",
              "cobblestoneStrata3StepSound": "stone_strata_3", "stoneStrata3StepSound": "stone_strata_3"}

TAB = {"field_4174": "building", "field_4175": "decoration", "field_4176": "mechanical", "field_4177": "transport",
       "field_4178": "misc", "field_4180": "food", "field_4181": "tools", "field_4182": "combat",
       "field_4184": "materials"}

# vanilla stone-family blocks used as stairs/slab bases and as texture references (names only, never copied)
VANILLA_BASE = {"stone": "stone", "cobblestone": "cobblestone", "midStrataStone": "stone", "deepStrataStone": "deepslate",
                "midStrataCobblestone": "cobblestone", "deepStrataCobblestone": "cobbled_deepslate",
                "stoneBrick": "stone_bricks", "midStrataStoneBrick": "stone_bricks", "deepStrataStoneBrick": "deepslate_bricks",
                "looseCobblestone": "cobblestone", "looseCobbledDeepslate": "cobbled_deepslate",
                "looseCobbledBlackstone": "blackstone", "looseDeepslateBrick": "deepslate_bricks",
                "looseBlackstoneBrick": "blackstone", "wool": "white_wool", "bone": "bone_block", "dirt": "dirt",
                "looseDirt": "dirt", "brick": "bricks", "netherBrick": "nether_bricks", "sandstone": "sandstone",
                "quartz": "quartz_block", "oakWood": "oak_planks", "spruceWood": "spruce_planks",
                "birchWood": "birch_planks", "jungleWood": "jungle_planks", "bloodWood": None}
# manual texture aliases: BTW block name -> btcf texture base (BTW file) or "minecraft:..." vanilla block texture
ALIAS = {
    "stoneSidingAndCorner": "minecraft:stone", "stoneMouldingAndDecorative": "minecraft:stone",
    "stoneStairs": "minecraft:stone", "sandstoneSidingAndCorner": "minecraft:sandstone",
    "sandstoneMouldingAndDecorative": "minecraft:sandstone", "brickSidingAndCorner": "minecraft:bricks",
    "brickMouldingAndDecorative": "minecraft:bricks", "netherBrickSidingAndCorner": "minecraft:nether_bricks",
    "netherBrickMouldingAndDecorative": "minecraft:nether_bricks", "quartzSidingAndCorner": "minecraft:quartz_block_side",
    "quartzMouldingAndDecorative": "minecraft:quartz_block_side", "stoneBrickSidingAndCorner": "minecraft:stone_bricks",
    "stoneBrickMouldingAndDecorative": "minecraft:stone_bricks", "oakWoodSidingAndCorner": "minecraft:oak_planks",
    "oakWoodMouldingAndDecorative": "minecraft:oak_planks", "spruceWoodSidingAndCorner": "minecraft:spruce_planks",
    "spruceWoodMouldingAndDecorative": "minecraft:spruce_planks", "birchWoodSidingAndCorner": "minecraft:birch_planks",
    "birchWoodMouldingAndDecorative": "minecraft:birch_planks", "jungleWoodSidingAndCorner": "minecraft:jungle_planks",
    "jungleWoodMouldingAndDecorative": "minecraft:jungle_planks", "bloodWoodSidingAndCorner": "blood_wood_planks",
    "bloodWoodMouldingAndDecorative": "blood_wood_planks", "bloodWoodStairs": "blood_wood_planks",
    "bloodWoodLeaves": "minecraft:oak_leaves", "dirtSlab": "minecraft:dirt", "grassSlab": "grass_slab",
    "woolSlab": "minecraft:white_wool", "boneSlab": "bone_block", "rottenFleshSlab": "rotten_flesh_block",
    "myceliumSlab": "mycelium_slab", "looseDirtSlab": "loose_dirt", "looseSnowSlab": "loose_snow",
    "solidSnowSlab": "snow", "solidSnow": "snow", "creeperOysterSlab": "creeper_oyster_block",
    "spiderEyeSlab": "spider_eye_block", "nitreSlab": "nitre_block", "wickerSlab": "wicker",
    "wickerBlock": "wicker", "wickerPane": "wicker", "gratePane": "grate", "slatsPane": "slats",
    "looseSparseGrassSlab": "loose_grass_slab", "looseSparseGrass": "sparse_loose_grass",
    "sandAndGravelSlab": "minecraft:sand", "stoneSlab": "minecraft:stone", "cobblestoneSlab": "minecraft:cobblestone",
    "stoneBrickSlab": "minecraft:stone_bricks", "whiteStoneSlab": "white_stone", "farmland": "minecraft:dirt",
    "fertilizedFarmland": "farmland_fertilized_dry", "legacyFertilizedFarmland": "farmland_fertilized_dry",
    "aestheticEarth": "packed_earth", "aestheticOpaqueEarth": "packed_earth", "aestheticOpaque": "minecraft:stone",
    "aestheticNonOpaque": "minecraft:stone", "aestheticVegetation": "minecraft:grass_block_side",
    "soulforgedSteelBlock": "soulforged_steel_block", "diamondIngot": "diamond_gem_block",
    "dragonVessel": "dragon_vessel", "infernalEnchanter": "infernal_enchanter", "dormandSoulforge": "dormant_soulforge",
    "lightBlockOff": "light_block", "lightBlockOn": "light_block_lit", "glowingDetectorLogic": "minecraft:redstone_lamp_on",
    "detectorLogic": "minecraft:stone", "gearBox": "gearbox", "redstoneClutch": "redstone_clutch",
    "netherGroth": "nether_groth", "placedUnfiredCrudeBrick": "unfired_crude_brick", "placedBrick": "cooked_brick",
    "unfiredClay": "minecraft:clay", "unfiredPottery": "unfired_pottery", "netherSludge": "nether_sludge",
    "ironOreChunk": "iron_ore_chunk", "goldOreChunk": "gold_ore_chunk", "ironOreChunkStorage": "iron_ore_block",
    "goldOreChunkStorage": "gold_ore_block", "lavaPillow": "lava_pillow", "charcoalBlock": "charcoal_block",
    "nethercoalBlock": "nethercoal_block", "rottenFleshBlock": "rotten_flesh_block", "smolderingLog": "smouldering_log",
    "woodCinders": "wood_cinders", "ashCoverBlock": "ash", "looseSnow": "loose_snow", "fallingNetherrack": "netherrack",
    "companionCube": "companion_cube", "stokedFire": "stoked_fire_base_0", "workStump": "oak_work_stump",
    "stake": "stake_side", "stakeString": "stake_side_string", "pistonShovel": "piston_shovel", "ladder": "minecraft:ladder",
    "flamingLadder": "minecraft:ladder", "finiteUnlitTorch": "finite_torch", "finiteBurningTorch": "finite_torch_lit",
    "infiniteUnlitTorch": "nether_torch", "infiniteBurningTorch": "nether_torch_lit", "steelPressurePlate": "minecraft:iron_block",
    "woodenDetectorRail": "wooden_detector_rail", "steelDetectorRail": "steel_detector_rail",
    "milkFluid": "milk", "chocolateMilkFluid": "chocolate_milk", "placedBucket": "bucket", "placedWaterBucket": "bucket_water",
    "placedCementBucket": "cement", "placedMilkBucket": "milk", "placedMilkChocolateBucket": "chocolate_milk",
    "ropeBlock": "rope_block", "hempCrop": "hemp_7", "hempRoots": "hemp_0", "wheatCrop": "wheat_7", "wheatCropTop": "wheat_top_3",
    "carrotCrop": "carrots_3", "floweringCarrotCrop": "carrot_flowers_3", "weeds": "weeds_3", "sugarCane": "minecraft:sugar_cane",
    "sugarCaneRoots": "sugar_cane_roots", "oakSapling": "oak_sapling_3", "spruceSapling": "spruce_sapling_3",
    "birchSapling": "birch_sapling_3", "jungleSapling": "jungle_sapling_3", "bloodWoodLog": "blood_wood_log",
    "brownMushroomCap": "minecraft:brown_mushroom_block", "redMushroomCap": "minecraft:red_mushroom_block",
    "freshPumpkin": "minecraft:pumpkin_side", "carvedPumpkin": "minecraft:carved_pumpkin", "jackOLantern": "minecraft:jack_o_lantern",
    "bed": "minecraft:white_wool", "bedroll": "minecraft:white_wool", "oldBedroll": "minecraft:white_wool",
    "thatch": "thatch_side", "legacyCandle": "old_candle_wick", "plainCandle": "candle",
    "oakChewedLog": "oak_stump", "spruceChewedLog": "spruce_stump", "birchChewedLog": "birch_stump",
    "jungleChewedLog": "jungle_stump", "oakLogSpike": "oak_stump", "spruceLogSpike": "spruce_stump",
    "birchLogSpike": "birch_stump", "jungleLogSpike": "jungle_stump", "charredStump": "charred_stump",
    "oakBarkBox": "hamper", "spruceBarkBox": "hamper", "birchBarkBox": "hamper", "jungleBarkBox": "hamper",
    "wickerBasket": "wicker_basket", "idleOven": "oven", "burningOven": "oven_front_lit", "idleLooseOven": "oven",
    "burningLooseOven": "oven_front_lit", "unlitCampfire": "campfire", "smallCampfire": "campfire",
    "mediumCampfire": "campfire", "largeCampfire": "campfire", "placedTool": "minecraft:oak_planks",
    "planter": "planter", "planterWithSoil": "planter_top_wet", "vase": "white_vase", "hand_crank": "hand_crank",
    "handCrank": "hand_crank", "axle": "axle", "axlePowerSource": "axle_powered", "placedShaft": "shaft",
    "platform": "platform", "pulley": "pulley", "turntable": "turntable", "millstone": "millstone",
    "bellows": "bellows", "hibachi": "hibachi", "hopper": "hopper", "saw": "saw", "kiln": "minecraft:bricks",
    "cauldron": "cauldron", "crucible": "crucible", "soulforge": "soulforge", "screwPump": "screw_pump",
    "blockDispenser": "block_dispenser", "buddyBlock": "buddy_block", "detectorBlock": "detector_block",
    "lens": "lens", "anchor": "anchor", "miningCharge": "mining_charge", "lightningRod": "lightning_rod",
    "ironSpike": "iron_spike", "cement": "cement", "nitreBlock": "nitre_block", "spiderEyeBlock": "spider_eye_block",
    "creeperOysterBlock": "creeper_oyster_block", "looseBrick": "loose_brick", "looseNetherBrick": "loose_nether_brick",
    "whiteStoneBrick": "white_stone_brick", "roughWhiteStone": "rough_white_stone",
    "upperStrataPlacedStone": "minecraft:stone", "midStrataPlacedStone": "stone_strata_2", "deepStrataPlacedStone": "stone_strata_3",
    "whiteStonePlacedStone": "white_stone", "upperStrataRoughStone": "rough_stone", "midStrataRoughStone": "rough_stone_strata_2",
    "deepStrataRoughStone": "rough_stone_strata_3", "whiteStoneBrickSidingAndCorner": "white_stone_brick",
    "whiteStoneBrickMouldingAndDecorative": "white_stone_brick", "whiteStoneSidingAndCorner": "white_stone",
    "whiteStoneMouldingAndDecorative": "white_stone", "whiteCobbleWall": "white_cobble",
    "midStrataStoneBrickSidingAndCorner": "stonebrick_strata_2", "midStrataStoneBrickMouldingAndDecorative": "stonebrick_strata_2",
    "deepStrataStoneBrickSidingAndCorner": "stonebrick_strata_3", "deepStrataStoneBrickMouldingAndDecorative": "stonebrick_strata_3",
    "midStrataStoneSidingAndCorner": "stone_strata_2", "midStrataStoneMouldingAndDecorative": "stone_strata_2",
    "deepStrataStoneSidingAndCorner": "stone_strata_3", "deepStrataStoneMouldingAndDecorative": "stone_strata_3",
    "midStrataStoneStairs": "stone_strata_2", "deepStrataStoneStairs": "stone_strata_3",
    "midStrataCobblestoneStairs": "cobblestone_strata_2", "deepStrataCobblestoneStairs": "cobblestone_strata_3",
    "midStrataStoneBrickStairs": "stonebrick_strata_2", "deepStrataStoneBrickStairs": "stonebrick_strata_3",
    "looseCobbledDeepslateStairs": "loose_cobblestone_strata_3", "looseCobbledBlackstoneStairs": "loose_cobblestone_strata_3",
    "looseDeepslateBrickStairs": "loose_stone_brick_strata_3", "looseBlackstoneBrickStairs": "loose_stone_brick_strata_3",
    "infestedStone": "minecraft:stone", "infestedMidStrataStone": "stone_strata_2", "infestedDeepStrataStone": "stone_strata_3",
    "infestedCobblestone": "minecraft:cobblestone", "infestedStoneBrick": "minecraft:stone_bricks",
    "infestedMossyStoneBrick": "minecraft:mossy_stone_bricks", "infestedCrackedStoneBrick": "minecraft:cracked_stone_bricks",
    "infestedChiseledStoneBrick": "minecraft:chiseled_stone_bricks", "infestedMidStrataCobblestone": "cobblestone_strata_2",
    "infestedDeepstrataCobblestone": "cobblestone_strata_3", "infestedMidStrataStoneBrick": "stonebrick_strata_2",
    "infestedMidStrataMossyStoneBrick": "stonebrick_mossy_strata_2", "infestedMidStrataCrackedStoneBrick": "stonebrick_cracked_strata_2",
    "infestedMidStrataChiseledStoneBrick": "stonebrick_carved_strata_2", "infestedDeepStrataStoneBrick": "stonebrick_strata_3",
    "infestedDeepStrataMossyStoneBrick": "stonebrick_mossy_strata_3", "infestedDeepStrataCrackedStoneBrick": "stonebrick_cracked_strata_3",
    "infestedDeepStrataChiseledStoneBrick": "stonebrick_carved_strata_3", "infestedWhiteStone": "white_stone",
    "infestedWhiteCobble": "white_cobble", "infestedWhiteStoneBrick": "white_stone_brick",
    "infestedCrackedWhiteStoneBrick": "white_stone_brick_cracked", "infestedMossyWhiteStoneBrick": "white_stone_brick_mossy",
    "infestedChiseledWhiteStoneBrick": "white_stone_brick_chiseled", "looseWhiteCobbleStairs": "loose_white_cobble",
    "whiteCobbleStairs": "white_cobble", "whiteStoneBrickStairs": "white_stone_brick", "whiteStoneStairs": "white_stone",
    "looseWhiteStoneBrickStairs": "loose_white_stone_brick", "looseWhiteCobbleSlab": "loose_white_cobble",
    "looseWhiteStoneBrickSlab": "loose_white_stone_brick", "whiteStoneBrickSlab": "white_stone_brick",
    "looseBrickStairs": "loose_brick", "looseBrickSlab": "loose_brick", "looseCobblestoneStairs": "loose_cobblestone",
    "looseCobblestoneSlab": "loose_cobblestone", "looseStoneBrickStairs": "loose_stone_brick",
    "looseStoneBrickSlab": "loose_stone_brick", "looseNetherBrickSlab": "loose_nether_brick",
    "looseNetherBrickStairs": "loose_nether_brick",
}

# step through the faces by suffix to get a cube model
FACE_SUFFIX = {"top": ("_top", "_end"), "bottom": ("_bottom",), "side": ("_side", ""), "front": ("_front",)}


class Tex:
    def __init__(self):
        self.blocks = self._ls("blocks")
        self.items = self._ls("items")
        self.copy_blocks = set()
        self.copy_items = set()
        self.placeholders = []

    @staticmethod
    def _ls(sub):
        p = os.path.join(JAR, "assets", "btw", "textures", sub)
        return {f[:-4] for f in os.listdir(p) if f.endswith(".png")} if os.path.isdir(p) else set()

    def faces(self, base):
        """BTW texture base name -> faces dict of refs ('btcf:block/x'), or None."""
        if base.startswith("minecraft:"):
            r = "minecraft:block/" + base.split(":", 1)[1]
            return {"side": r, "top": r, "bottom": r, "front": None}
        has = lambda s: s in self.blocks
        if not (has(base) or any(has(base + s) for s in ("_top", "_side", "_front", "_bottom"))):
            return None
        side = next((base + s for s in ("_side", "") if has(base + s)), None)
        top = next((base + s for s in ("_top", "_end") if has(base + s)), None)
        bottom = next((base + s for s in ("_bottom",) if has(base + s)), None)
        front = next((base + s for s in ("_front",) if has(base + s)), None)
        side = side or front or top or bottom
        ref = lambda t: ("btcf:block/" + t) if t else None
        for t in (side, top, bottom, front):
            if t:
                self.copy_blocks.add(t)
        return {"side": ref(side), "top": ref(top or side), "bottom": ref(bottom or top or side), "front": ref(front)}


def item_ref(i):
    return i if ":" in i else "btcf:" + i


def stack_entries(stacks):
    return [{"type": "minecraft:item", "name": item_ref(d["item"]),
             "functions": [{"function": "minecraft:set_count", "count": d["count"], "add": False}]} for d in stacks]


def crop_loot(n):
    """Staged crops drop only when fully grown (BTW CropsBlock); the hemp top block always drops."""
    c = GD.CROPS.get(n)
    cond = [{"condition": "minecraft:survives_explosion"}]
    if c:
        if not c.get("always"):
            cond.append({"condition": "minecraft:block_state_property", "block": "btcf:" + n, "properties": {c.get("prop", "age"): str(c["full"])}})
    drops = (c or GD.SINGLE_PLANTS[n])["drops"]
    pools = []
    for item, count, chance in drops:
        conds = list(cond) + ([{"condition": "minecraft:random_chance", "chance": chance}] if chance else [])
        pools.append({"rolls": 1, "bonus_rolls": 0, "conditions": conds, "entries": [
            {"type": "minecraft:item", "name": item_ref(item), "functions": [{"function": "minecraft:set_count", "count": count, "add": False}]}]})
    return {"type": "minecraft:block", "pools": pools}


def loot_table(spec, n, drop_item, k):
    """Loot table of a block. See tools/gen_drops.py for the rules."""
    surv = [{"condition": "minecraft:survives_explosion"}]
    if spec.get("no_drops"):
        return {"type": "minecraft:block", "pools": []}
    if n in GD.PLACED_STONES:  # one piece per occupied corner
        return {"type": "minecraft:block", "pools": [
            {"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:item", "name": "btcf:" + GD.PLACED_STONES[n]}],
             "conditions": surv + [{"condition": "minecraft:block_state_property", "block": "btcf:" + n, "properties": {c: "true"}}]}
            for c in GD.PLACED_STONE_CORNERS]}
    def pools_for(stacks, conds):
        # one pool per stack: a pool picks a single entry, so several items need several pools
        return [{"rolls": 1, "bonus_rolls": 0, "entries": [e], "conditions": conds} for e in stack_entries(stacks)]
    if spec.get("fixed_drops"):
        return {"type": "minecraft:block", "pools": pools_for(spec["fixed_drops"], surv)}
    if n.endswith("_chewed_log") and n[:-len("_chewed_log")] in GD.WOOD_FAMILIES:
        # (read) BTW ChewedLogBlock.dropComponentItemsOnBadBreak: one saw dust, a second one from a stump; nothing harvests it
        stump = [{"condition": "minecraft:block_state_property", "block": "btcf:" + n, "properties": {"stump": "true"}}]
        return {"type": "minecraft:block", "pools": pools_for([{"item": "saw_dust", "count": 1}], surv)
                + pools_for([{"item": "saw_dust", "count": 1}], surv + stump)}
    if n in GD.CROPS or n in GD.SINGLE_PLANTS:
        return crop_loot(n)
    drop_item = GD.DROP_ITEM_OVERRIDE.get(n, drop_item)
    own = {"type": "minecraft:item", "name": drop_item if ":" in drop_item else "btcf:" + drop_item}
    if k == "slab":
        own["functions"] = [{"function": "minecraft:set_count", "count": 2, "add": False,
            "conditions": [{"condition": "minecraft:block_state_property", "block": "btcf:" + n, "properties": {"type": "double"}}]}]
    if n in GD.AXE_ONLY:  # pumpkins: the block only with the right tool (an axe), nothing otherwise
        return {"type": "minecraft:block", "pools": [{"rolls": 1, "bonus_rolls": 0, "entries": [own],
                                                      "conditions": [{"condition": "btcf:correct_tool"}] + surv}]}
    if spec.get("bad_break"):
        pools = []
        if spec["tool"]:
            correct = {"condition": "btcf:correct_tool"}
            pools.append({"rolls": 1, "bonus_rolls": 0, "entries": [own], "conditions": [correct] + surv})
            pools += pools_for(spec["bad_break"], [{"condition": "minecraft:inverted", "term": correct}] + surv)
        else:
            pools += pools_for(spec["bad_break"], surv)
        return {"type": "minecraft:block", "pools": pools}
    if n in GD.SILK_KEEPS:
        silk = {"condition": "minecraft:match_tool", "predicate": {"enchantments": [
            {"enchantment": "minecraft:silk_touch", "levels": {"min": 1}}]}}
        own = {"type": "minecraft:alternatives", "children": [
            {"type": "minecraft:item", "name": "btcf:" + n, "conditions": [silk]}, own]}
    return {"type": "minecraft:block", "pools": [{"rolls": 1, "bonus_rolls": 0, "entries": [own], "conditions": surv}]}


def faces_for(t, tex):
    """Texture key from tools/gen_variants.py: a BTW texture base name, 'minecraft:x', or (side, top[, bottom])."""
    if isinstance(t, str):
        return tex.faces(t)
    fs = [tex.faces(x) for x in t]
    if not all(fs):
        return None
    side = fs[0]["side"]
    top = fs[1]["side"] if len(fs) > 1 else fs[0]["top"]
    bottom = fs[2]["side"] if len(fs) > 2 else top
    return {"side": side, "top": top, "bottom": bottom, "front": None}


def block_faces(rec, tex, by_name, seen=None):
    seen = seen or set()
    n = rec["name"]
    if n in seen:
        return None
    seen.add(n)
    cands = []
    t = rec["properties"].get("texture")
    if isinstance(t, str) and t.startswith("btw:"):
        cands.append(t[4:])
    if n in ALIAS:
        cands.append(ALIAS[n])
    cands.append(snake(n))
    for c in cands:
        f = tex.faces(c)
        if f:
            return f
    for pat in (r"^infested(.+)$", r"^loose(.+)$", r"^placed(.+)$", r"^(.+)Stairs$", r"^(.+)Slab$", r"^(.+)Wall$"):
        m = re.match(pat, n)
        if m:
            b = lc(m.group(1))
            if b in by_name:
                f = block_faces(by_name[b], tex, by_name, seen)
                if f:
                    return f
            if b in VANILLA_BASE and VANILLA_BASE[b]:
                r = "minecraft:block/" + VANILLA_BASE[b]
                return {"side": r, "top": r, "bottom": r, "front": None}
    return None


def write_png(path, rgb):
    w = h = 16
    raw = b"".join(b"\x00" + bytes(rgb) * w for _ in range(h))
    def chunk(t, d):
        c = struct.pack(">I", len(d)) + t + d
        return c + struct.pack(">I", zlib.crc32(t + d) & 0xffffffff)
    png = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 2, 0, 0, 0)) + \
        chunk(b"IDAT", zlib.compress(raw)) + chunk(b"IEND", b"")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    open(path, "wb").write(png)
    WRITTEN.add(os.path.relpath(path, ROOT).replace(os.sep, "/"))


# --------------------------------------------------------------------------- spec

def load_lang():
    t = {}
    p = os.path.join(JAR, "assets", "btw", "lang", "en_US.lang")
    if os.path.exists(p):
        for l in open(p, encoding="utf8"):
            l = l.rstrip("\n")
            if "=" in l and not l.startswith("#"):
                k, v = l.split("=", 1)
                t[k] = v
    return t


def block_kind(rec):
    chain = set(rec["class_chain"]) | {rec["class"]}
    n = rec["name"]
    par = rec["vanilla_or_unresolved_parent"]
    if "SlabBlock" in chain or par == "class_143" or n.endswith("Slab"):
        return "slab"
    if "StairsBlockBase" in chain or n.endswith("Stairs"):
        return "stairs"
    if "WallBlock" in chain or par == "class_1307":
        return "wall"
    if "PaneBlock" in chain or par == "class_196":
        return "pane"
    if "TorchBlockBase" in chain:
        return "torch"
    if "LadderBlockBase" in chain:
        return "ladder"
    if "PressurePlateBlock" in chain or par == "class_170":
        return "pressure_plate"
    if "BloodWoodLogBlock" in chain or n == "thatch":
        return "log"
    if "BloodWoodLeavesBlock" in chain or par == "class_150":
        return "leaves"
    if chain & {"CandleBlock", "LegacyCandleBlock"}:
        return "small"
    if chain & {"PlantsBlock", "CropsBlock", "SugarCaneBlockBase", "SaplingBlock", "CarrotBlockBase"} or par == "class_122":
        return "plant"
    if chain & MACHINE:
        return "machine"
    if chain & {"FallingBlock", "FallingFullBlock"}:
        return "falling"
    return "full"


def sound_of(rec, step_info):
    s = rec["properties"].get("step_sound")
    if not s:
        return {"vanilla": "STONE"}
    if "vanilla_step_sound" in s:
        return {"vanilla": VANILLA_SOUND.get(s["vanilla_step_sound"], "STONE")}
    ref = s.get("ref") or ""
    if ref.startswith("BTWBlocks."):
        f = ref.split(".", 1)[1]
        if f in STRATA_DIR:
            return {"btcf": STRATA_DIR[f], "volume": 1.0, "pitch": 1.0}
        if f in VANILLA_STEP_REFS:
            return {"vanilla": VANILLA_STEP_REFS[f]}
        if f in step_info:
            return {"btcf": step_info[f]["dir"], "volume": step_info[f]["volume"], "pitch": step_info[f]["pitch"]}
    return {"vanilla": "STONE"}


VANILLA_HARDNESS = {"stone": 1.5, "cobblestone": 2.0, "stone_bricks": 1.5, "deepslate": 3.0, "cobbled_deepslate": 3.5,
                    "deepslate_bricks": 3.5, "blackstone": 1.5, "bricks": 2.0, "nether_bricks": 2.0, "sandstone": 0.8,
                    "dirt": 0.5, "white_wool": 0.8, "bone_block": 2.0}


def derived_hardness(n, by_name):
    """Stairs and slabs whose hardness BTW copies from the base block at runtime: take the base block's value."""
    b = base_of(n, by_name)
    if b and "btcf" in b:
        r = by_name.get(b["btcf"])
        if r and isinstance(r["properties"].get("hardness"), (int, float)):
            return r["properties"]["hardness"]
    if b and "minecraft" in b:
        return VANILLA_HARDNESS.get(b["minecraft"], 1.5)
    return 2.0 if "Wood" in n else 1.5


def base_of(n, by_name):
    m = re.match(r"^(.+?)(Stairs|Slab)$", n)
    if not m:
        return None
    b = lc(m.group(1))
    if b in by_name and b not in VANILLA_OVERRIDE:
        return {"btcf": b}  # BTW name for now; build_blocks swaps in the registry name
    if VANILLA_BASE.get(b):
        return {"minecraft": VANILLA_BASE[b]}
    return None


EXTERNAL_REPORT = {"blocks": [], "items": []}


REC_OF = {}   # variant block name -> BTW record it takes its stats from
TEX_OF = {}   # variant block name -> texture key (str, or tuple side/top/bottom)

# Part shapes, in pixels (x0,y0,z0,x1,y1,z1) in the default pose. Numbers read from BTW CE (SidingAndCornerBlock,
# MouldingAndDecorativeBlock, SidingAndCornerAndDecorativeBlock and the Wall variants), written in our own words:
#   siding = bottom half slab, corner = 8 px cube, moulding = 16x8x8 bar, column = 10 px square full height,
#   pedestal = 12 px slab + 14 px step + 12 px cap (bottom pose, "half2" flips it), table = 2 px top + leg (14 px tall),
#   bench = 2 px top at y 6..8 + leg (6 px tall). Wood families have a 4 px leg, stone families a 8 px leg and a
#   cobblestone-wall style decorative wall; wood families have a fence (post + two rails) instead.
WOOD_FAMILIES = {"oak", "spruce", "birch", "jungle", "blood_wood"}


def part_shape(shape, wood):
    leg = [6, 0, 6, 10, 6, 10] if wood else [4, 0, 4, 12, 6, 12]
    tleg = [6, 0, 6, 10, 14, 10] if wood else [4, 0, 4, 12, 14, 12]
    return {
        "siding": ("dir6", [[0, 0, 0, 16, 8, 16]], None),
        "corner": ("quad8", [[0, 0, 0, 8, 8, 8]], None),
        "moulding": ("edge12", [[0, 0, 0, 16, 8, 8]], None),
        "bench": ("none", [[0, 6, 0, 16, 8, 16], leg], None),
        # fence4: the post, plus arms in the north pose (they turn with y rotations) for each connected side
        "wall": ("fence4", [[6, 0, 6, 10, 16, 10]] if wood else [[4, 0, 4, 12, 16, 12]],
                 [[7, 12, 0, 9, 15, 6], [7, 6, 0, 9, 9, 6]] if wood else [[5, 0, 0, 11, 13, 4]]),
        "column": ("none", [[3, 0, 3, 13, 16, 13]], None),
        "pedestal": ("half2", [[0, 0, 0, 16, 12, 16], [1, 12, 1, 15, 14, 15], [2, 14, 2, 14, 16, 14]], None),
        "table": ("none", [[0, 14, 0, 16, 16, 16], tleg], None),
    }[shape]


# BTW column texture of each moulding record (the sides of the column)
COLUMN_TEX = {
    "oakWoodMouldingAndDecorative": "oak_column", "spruceWoodMouldingAndDecorative": "spruce_column",
    "birchWoodMouldingAndDecorative": "birch_column", "jungleWoodMouldingAndDecorative": "jungle_column",
    "bloodWoodMouldingAndDecorative": "blood_wood_column", "quartzMouldingAndDecorative": "quartz_column",
    "brickMouldingAndDecorative": "brick_column", "netherBrickMouldingAndDecorative": "nether_brick_column",
    "sandstoneMouldingAndDecorative": "sandstone_column", "stoneMouldingAndDecorative": "stone_column",
    "stoneBrickMouldingAndDecorative": "stonebrick_column", "whiteStoneMouldingAndDecorative": "white_stone_column",
    "whiteStoneBrickMouldingAndDecorative": "white_stone_brick_column",
    "midStrataStoneMouldingAndDecorative": "stone_column_strata_2", "deepStrataStoneMouldingAndDecorative": "stone_column_strata_3",
    "midStrataStoneBrickMouldingAndDecorative": "stonebrick_column_strata_2",
    "deepStrataStoneBrickMouldingAndDecorative": "stonebrick_column_strata_3",
}


def _box_el(b, roles=None):
    r = roles or {}
    return {"from": b[:3], "to": b[3:], "faces": {
        "down": {"texture": "#" + r.get("down", "bottom")}, "up": {"texture": "#" + r.get("up", "top")},
        "north": {"texture": "#" + r.get("side", "side")}, "south": {"texture": "#" + r.get("side", "side")},
        "west": {"texture": "#" + r.get("side", "side")}, "east": {"texture": "#" + r.get("side", "side")}}}


def part_models(spec, n, faces, tex, ms, bs):
    """Block models, blockstate and item model of one part block (siding, corner, ... table). Returns the item parent.

    Every model has the vanilla block parent, so the item shows with the usual inventory, hand and ground transforms
    (a block model without it is drawn flat and oversized in JEI, which was the playtest-1 complaint). The inventory
    shapes follow BTW CE: siding is a standing half block, corner a small centred cube, moulding a centred bar, fence
    and wall a post with two arms."""
    shape, orient, wood = spec["shape"], spec["orient"], spec.get("style") == "wood"
    side, top, bottom = faces["side"], faces["top"], faces["bottom"]
    if spec["bw"].startswith("sandstone"):  # BTW uses its sandstone top picture on every face of these
        side = bottom = top
    texs = {"particle": side, "side": side, "top": top, "bottom": bottom}
    if shape == "column":
        col = COLUMN_TEX.get(spec["bw"])
        cf = tex.faces(col) if col else None
        if cf:
            texs["side"] = cf["side"]
            texs["particle"] = cf["side"]
        texs["top"] = texs["bottom"] = side
    if shape in ("pedestal", "table", "bench"):
        texs["top"] = texs["bottom"] = side
        texs["side"] = side

    def model(name, elements):
        wj(os.path.join(ms, name + ".json"), {"parent": "minecraft:block/block", "textures": texs, "elements": elements})

    els = [_box_el(b) for b in spec["boxes"]]
    m = {"model": "btcf:block/" + n}
    yrot = {"north": 0, "east": 90, "south": 180, "west": 270}
    inv = None  # separate inventory model name, when it differs from the placed one
    if shape == "siding":
        model(n, els)
        model(n + "_inv", [_box_el([0, 0, 0, 8, 16, 16])])
        inv = n + "_inv"
    elif shape == "corner":
        model(n, els)
        model(n + "_inv", [_box_el([4, 4, 4, 12, 12, 12])])
        inv = n + "_inv"
    elif shape == "moulding":
        model(n, els)
        model(n + "_vertical", [_box_el([0, 0, 0, 8, 16, 8])])
        model(n + "_inv", [_box_el([0, 4, 4, 16, 12, 12])])
        inv = n + "_inv"
    elif shape == "wall":
        post = [_box_el(b) for b in spec["boxes"]]
        arm = [_box_el(b) for b in spec["arms"]]
        model(n + "_post", post)
        model(n + "_arm", arm)
        # inventory: the post and two arms along x (BTW renderFenceInvBlock and the wall's inventory render)
        east = [_box_el(b) for b in (_turn(a, 1) for a in spec["arms"])] + [_box_el(b) for b in (_turn(a, 3) for a in spec["arms"])]
        model(n, post + east)
    else:
        model(n, els)
    # blockstate
    if orient == "dir6":
        st = {"down": {}, "south": {"x": 90}, "west": {"x": 90, "y": 90}, "north": {"x": 90, "y": 180},
              "east": {"x": 90, "y": 270}, "up": {"x": 180}}
        wj(bs, {"variants": {"facing=" + d: {**m, **r} for d, r in st.items()}})
    elif orient == "quad8":
        v8 = {}
        for d, y in yrot.items():
            v8["facing=%s,half=bottom" % d] = {**m, **({"y": y} if y else {})}
            v8["facing=%s,half=top" % d] = {**m, "x": 180, **({"y": y} if y else {})}
        wj(bs, {"variants": v8})
    elif orient == "edge12":
        v12 = {}
        for d, y in yrot.items():
            yy = {"y": y} if y else {}
            v12["facing=%s,edge=bottom" % d] = {**m, **yy}
            v12["facing=%s,edge=top" % d] = {**m, "x": 180, **yy}
            v12["facing=%s,edge=vertical" % d] = {"model": "btcf:block/%s_vertical" % n, **yy}
        wj(bs, {"variants": v12})
    elif orient == "half2":
        wj(bs, {"variants": {"half=bottom": m, "half=top": {**m, "x": 180}}})
    elif orient == "fence4":
        mp = [{"apply": {"model": "btcf:block/%s_post" % n}}]
        for d, y in yrot.items():
            mp.append({"when": {d: "true"}, "apply": {"model": "btcf:block/%s_arm" % n, **({"y": y} if y else {})}})
        wj(bs, {"multipart": mp})
    else:
        wj(bs, {"variants": {"": m}})
    return "btcf:block/" + (inv or n)


def _turn(b, steps):
    """Box turned by y steps of 90 degrees (the same maths as block/PartGeometry.rotate)."""
    lo, hi = [99, 99, 99], [-99, -99, -99]
    for i in range(8):
        p = [b[3] if i & 1 else b[0], b[4] if i & 2 else b[1], b[5] if i & 4 else b[2]]
        for _ in range(steps):
            p = [16 - p[2], p[1], p[0]]
        for d in range(3):
            lo[d], hi[d] = min(lo[d], p[d]), max(hi[d], p[d])
    return lo + hi


def expand_block_variants(out, by_rec, by_name):
    """Replace combined metadata records by one block per variant (see tools/gen_variants.py)."""
    vlist, replaced = GV.block_variants()
    parts = []
    for rec in by_name:
        pf = GV.part_family(rec)
        if pf and rec in by_rec:
            parts.append((rec, pf[0], pf[1]))
            replaced.add(rec)
    extras = []
    for v in vlist:
        if v.name in VARIANT_EXTERNAL:  # another thread registers this id
            EXTERNAL_REPORT["blocks"].append({"bw": None, "id": v.name, "owner": VARIANT_EXTERNAL[v.name]})
            continue
        base = by_rec[v.base]
        sp = copy.deepcopy(base)
        for k in ("block_item", "base", "variants_todo"):
            sp.pop(k, None)
        kind = v.kind or base["kind"]
        o = v.over
        sp.update({"name": v.name, "display": v.display or pretty(v.name), "kind": kind, "extra": True,
                   "bw": v.base if v.base in replaced else None})
        for k in ("hardness", "resistance", "light", "tool", "level", "sound"):
            if k in o:
                sp[k] = o[k]
        if "hardness" in o and "resistance" not in o:
            sp["resistance"] = max(o["hardness"] * 3, 0.0)
        sp["opaque"] = bool(base["opaque"] and kind in ("full", "falling", "machine", "log"))
        if kind in ("plant", "slab", "wall"):
            sp["random_ticks"] = False
        if kind == "plant":
            sp["opaque"] = False
        REC_OF[v.name] = by_name[base["bw"]]
        TEX_OF[v.name] = v.tex
        extras.append(sp)
    for rec, fam, shapes in parts:
        base = by_rec[rec]
        for shape in shapes:
            orient, boxes, arms = part_shape(shape, fam in WOOD_FAMILIES)
            sp = copy.deepcopy(base)
            for k in ("block_item", "base", "variants_todo"):
                sp.pop(k, None)
            name = "%s_%s" % (fam, shape)
            sp.update({"name": name, "display": pretty(name).replace("Wall", "Decorative Wall") if shape == "wall" else pretty(name),
                       "kind": "part", "shape": shape, "orient": orient, "boxes": boxes, "opaque": False, "extra": True,
                       "style": "wood" if fam in WOOD_FAMILIES else "stone", **({"arms": arms} if arms else {}),
                       "bw": rec, "random_ticks": False})
            REC_OF[name] = by_name[rec]
            TEX_OF[name] = ALIAS.get(rec) or fam
            extras.append(sp)
    kept = [sp for sp in out if sp["bw"] not in replaced]
    for sp in kept + extras:
        bb = GD.bad_break_for(sp["name"], sp)
        if bb:
            sp["bad_break"] = [{"item": i, "count": c} for i, c in bb]
        if sp["name"] in GD.FIXED:
            sp["fixed_drops"] = [{"item": i, "count": c} for i, c in GD.FIXED[sp["name"]]]
        if sp["name"].startswith(GD.NOTHING_PREFIX) or sp["name"] in GD.NOTHING:
            sp["no_drops"] = True
    names = [sp["name"] for sp in kept + extras]
    dup = sorted({n for n in names if names.count(n) > 1})
    if dup:
        raise SystemExit("duplicate block names after expanding variants: %s" % dup)
    return kept + extras


def build_blocks(bj, ij, lang, step_info):
    by_name = {b["name"]: b for b in bj["blocks"]}
    item_snake = {snake(x["name"]) for x in ij["items"]}
    block_item_of = item_block_links(ij, by_name)
    own_item_for = {}
    for it, bl in block_item_of.items():
        if snake(it) == snake(bl):
            own_item_for[bl] = snake(it)
    out, skipped, merged = [], [], []
    by_rec = {}
    item_exact = {x["name"] for x in ij["items"]}
    for rec in bj["blocks"]:
        n = rec["name"]
        if n in EXTERNAL_BLOCKS:
            EXTERNAL_REPORT["blocks"].append({"bw": n, "id": EXTERNAL_REG.get(n, snake(n)), "owner": EXTERNAL_BLOCKS[n]})
            continue
        if n in VANILLA_OVERRIDE:
            skipped.append({"bw": n, "reason": VANILLA_OVERRIDE[n]})
            continue
        if n in MERGED:
            merged.append({"bw": n, "into": snake(MERGED[n]), "reason": "1.20.1 slab block has a double state"})
            continue
        pr = rec["properties"]
        reg = snake(n)
        if n.startswith("coloredCandle["):
            reg = snake(pr["texture"].split(":")[-1])
        # same rule as tools/recipes/idmap.py: a block that shares its BTW name with an item gets "_block"
        if n in item_exact or (reg in item_snake and n not in own_item_for):
            reg += "_block"
        kind = block_kind(rec)
        hard = pr.get("hardness", rec.get("properties_inferred", {}).get("hardness", 1.0))
        derived = not isinstance(hard, (int, float))
        if derived:
            hard = derived_hardness(n, by_name)
        res = rec.get("explosion_resistance_inferred")
        if derived or res is None and False:
            res = 6.0 if hard >= 1.5 else 3.0
        if res is None:
            r = pr.get("resistance")
            res = round(r * 0.6, 3) if isinstance(r, (int, float)) else hard
        lv = pr.get("light_value")
        light = int(round(lv * 15)) if isinstance(lv, (int, float)) else 0
        opac = pr.get("light_opacity")
        opaque = kind in ("full", "falling", "machine", "log") and (opac is None or (isinstance(opac, int) and opac >= 255))
        te = rec.get("tools_effective") or {}
        tool = next((t for t in ("pickaxe", "axe", "shovel", "hoe") if te.get(t)), None)
        tl = rec.get("tool_levels") or {}
        lvl = tl.get("harvest_level") if isinstance(tl.get("harvest_level"), int) else None
        tk = pr.get("translation_key") if isinstance(pr.get("translation_key"), str) else None
        disp = lang.get("tile.%s.name" % tk) if tk else None
        if n.startswith("coloredCandle[") or not disp:
            disp = pretty(reg)
        fl = pr.get("flammability")
        ct = pr.get("creative_tab")
        spec = {
            "name": reg, "bw": n, "id16": rec["id"], "kind": kind, "hardness": hard, "resistance": res, "light": light,
            "opaque": bool(opaque), "sound": sound_of(rec, step_info), "tool": tool, "chisel": bool(te.get("chisel")),
            "level": lvl, "random_ticks": bool(pr.get("ticks_randomly")), "display": disp,
            "tab": TAB.get(ct["ref"].split(".")[-1]) if isinstance(ct, dict) and "ref" in ct else None,
            "hidden": bool((rec.get("flags") or {}).get("hidden_from_recipe_viewer")),
            "flammable": [fl["chanceToEncourageFire"], fl["abilityToCatchFire"]] if isinstance(fl, dict) and "chanceToEncourageFire" in fl else None,
            "drops_todo": bool(rec.get("drops")),
        }
        if kind in ("stairs", "slab"):
            spec["base"] = base_of(n, by_name)
        if n in own_item_for:
            spec["block_item"] = own_item_for[n]
        if tk:
            subs = sorted(k[len("tile.%s." % tk):-len(".name")] for k in lang
                          if k.startswith("tile.%s." % tk) and k.endswith(".name") and k != "tile.%s.name" % tk)
            if subs:
                spec["variants_todo"] = subs
        out.append(spec)
        by_rec[n] = spec
    out = expand_block_variants(out, by_rec, by_name)
    reg_of = {sp["bw"]: sp["name"] for sp in out if sp["bw"]}
    reg_of.update({e["bw"]: e["id"] for e in EXTERNAL_REPORT["blocks"]})
    for sp in out:
        if sp.get("base") and sp["base"].get("btcf"):
            sp["base"]["btcf"] = reg_of[sp["base"]["btcf"]]
    return out, skipped, merged, block_item_of


def item_block_links(ij, by_name):
    """item name -> block name, for items that place one block with metadata 0 (item is that block's item)."""
    res = {}
    for x in ij["items"]:
        chain = set(x["class_chain"]) | {x["class"]}
        ref = None
        meta = 0
        for a in x["ctor_args"]:
            if isinstance(a, dict):
                if a.get("block") in by_name:
                    ref = a["block"]
                elif str(a.get("ref", "")).startswith("BTWBlocks.") and a["ref"][10:] in by_name:
                    ref = a["ref"][10:]
            elif isinstance(a, int) and not isinstance(a, bool):
                meta = a
        if ref and meta == 0 and ("PlaceAsBlockItem" in chain or x["class"] == "class_1097") and \
                x["class"] not in ("BedItem",) and not (chain & {"BucketItem", "ClusterBlockItem"}):
            res[x["name"]] = ref
    return res


MOB_EFFECT = {"field_3182": "HUNGER", "field_3184": "POISON", "field_3174": "CONFUSION", "field_3183": "WEAKNESS",
              "field_3167": "MOVEMENT_SLOWDOWN", "field_3166": "MOVEMENT_SPEED", "field_3175": "REGENERATION",
              "field_3180": "BLINDNESS", "field_5316": "WITHER", "field_3187": "ABSORPTION"}
ARMOR_FAMILY = {"ArmorItemSteel": "plate", "ArmorItemGimpSuit": "gimp", "ArmorItemWool": "wool", "ArmorItemPadded": "padded",
                "ArmorItemTanned": "tanned_leather", "ArmorItemSpecial": "special"}
TOOL_MATERIAL = {"WOOD": "wood", "STONE": "stone", "IRON": "iron", "EMERALD": "diamond", "GOLD": "gold",
                 "SOULFORGED_STEEL": "soulforged_steel"}


ITEM_TEX_OF = {}


def build_items(ij, bj, lang, block_name_map, block_item_of):
    out = []
    src_specs = {}
    for x in ij["items"]:
        n = x["name"]
        if n in EXTERNAL_ITEMS or block_item_of.get(n) in EXTERNAL_BLOCKS:
            EXTERNAL_REPORT["items"].append({"bw": n, "id": EXTERNAL_ITEM_REG.get(n, snake(n)), "owner": EXTERNAL_ITEMS.get(n, "block")})
            continue
        reg = snake(n)
        pr = x["properties"]
        chain = set(x["class_chain"]) | {x["class"]}
        tk = pr.get("translation_key") if isinstance(pr.get("translation_key"), str) else None
        disp = lang.get("item.%s.name" % tk) if tk else None
        if not disp:
            disp = pretty(reg)
        ct = pr.get("creative_tab")
        spec = {"name": reg, "bw": n, "id16": x["id"], "display": disp,
                "tab": TAB.get(ct["ref"].split(".")[-1]) if isinstance(ct, dict) and "ref" in ct else None}
        ms = pr.get("max_stack_size")
        if isinstance(ms, int):
            spec["stack"] = ms
        md = pr.get("max_damage")
        if isinstance(md, int) and md > 0:
            spec["durability"] = md
        bt = pr.get("furnace_burn_time")
        if isinstance(bt, int):
            spec["burn"] = bt
        elif isinstance(bt, dict) and isinstance(bt.get("burnTime"), int):
            spec["burn"] = bt["burnTime"]
        kind = "item"
        if n in block_item_of and n != "urn":  # the urn item places btcf:urn_block through an override (BTW: a subtype of aestheticNonOpaque)
            kind = "block_item"
            spec["block"] = block_name_map.get(block_item_of[n])
        if x.get("tool"):
            tool = x["tool"]
            tc = tool.get("tool_class")
            spec["tool"] = {"class": tc or "chisel", "material": TOOL_MATERIAL[tool["material"]],
                            "damage": tool.get("damage_vs_entity", 1.0), "efficiency": tool.get("efficiency")}
            kind = "tool"
        if x.get("armor"):
            a = x["armor"]
            fam = next((ARMOR_FAMILY[c] for c in x["class_chain"] if c in ARMOR_FAMILY), "special")
            pts = a["damage_reduction_points"] if isinstance(a["damage_reduction_points"], int) else 0
            spec["armor"] = {"family": fam, "slot": a["slot"], "points": pts, "weight": a.get("weight", 0),
                             "knockback_resistance": a.get("knockback_resistance", 0.0),
                             "enchantability": a.get("material_enchantability", 0), "durability": a.get("durability", md or 0)}
            kind = "armor"
        if x.get("food"):
            f = x["food"]
            food = {"nutrition": f["hunger_healed"], "saturation": f["saturation_modifier"], "meat": bool(f.get("wolf_meat")),
                    "always_edible": bool(f.get("always_edible")), "effects": []}
            for e in f.get("effects", []):
                ref = str(e["potion"].get("ref", ""))
                parts = ref.split(".")
                eff = MOB_EFFECT.get(parts[1]) if len(parts) > 1 else None
                if eff:
                    food["effects"].append({"effect": eff, "ticks": int(e["duration"]) * 20, "amplifier": e["amplifier"],
                                            "chance": e["probability"]})
            if "setStandardFoodPoisoningEffect" in (x.get("other_calls") or {}):
                food["poisoning_todo"] = True
            sp = json.dumps(x.get("spawned_stacks") or {})
            if "field_4213" in sp:
                food["remainder"] = "BOWL"
            spec["food"] = food
            kind = "food"
        elif "ArrowItem" in chain:
            kind = "arrow"
        elif x["class"] == "CompositeBowItem":
            kind = "bow"
        elif "FishingRodItemBaited" in chain:
            kind = "fishing_rod"
        elif "ShearsItemDiamond" in chain:
            kind = "shears"
        spec["kind"] = kind
        spec["todo"] = sorted(set(x["dynamic_overrides"]))[:0]
        out.append(spec)
        src_specs[n] = spec
    for name, texbase, src in GV.item_variants():
        sp = copy.deepcopy(src_specs[src])
        sp.update({"name": name, "display": pretty(name), "extra": True})
        ITEM_TEX_OF[name] = texbase
        out.append(sp)
    out = [sp for sp in out if sp["bw"] not in GV.ITEM_REPLACED or sp.get("extra")]
    names = [sp["name"] for sp in out]
    dup = sorted({n for n in names if names.count(n) > 1})
    if dup:
        raise SystemExit("duplicate item names after expanding variants: %s" % dup)
    return out


def tex_name_for_item(x, tex, lang):
    t = x["properties"].get("texture")
    c = []
    if isinstance(t, str):
        c.append(t.split(":")[-1])
    c.append(snake(x["name"]))
    for k in c:
        if k in tex.items:
            return k
    a = ALIAS_ITEM.get(x["name"])
    if a and (a.startswith("minecraft:") or a in tex.items):
        return a
    return None


ALIAS_ITEM = {"rawWolfChop": "raw_wolfchop", "cookedWolfChop": "cooked_wolfchop", "compositeBow": "composite_bow_standby",
              "baitedFishingRod": "baited_fishing_rod_uncast", "bark": "oak_bark", "cocoaBeans": "cocoa_powder",
              "legacyGrate": "grate", "legacyWickerPane": "wicker_pane", "carrot": "minecraft:item/carrot"}


# --------------------------------------------------------------------------- licences of copied files

def mit_exceptions():
    """Parse the per-file MIT carve-outs from the jar's LICENSE.md. Returns {(sub, file): 'MIT, copyright ... (Name)'}."""
    res = {}
    p = os.path.join(JAR, "LICENSE.md")
    if not os.path.exists(p):
        return res
    holder, cur = None, None
    for l in open(p, encoding="utf8"):
        l = l.rstrip("\n")
        m = re.match(r"The following assets are licensed MIT, copyright \(c\) (.+?)\s*$", l)
        if m:
            holder, cur = "MIT, copyright (c) " + m.group(1), None
            continue
        m = re.match(r"\((.+)\)\s*$", l)
        if m and holder and not holder.endswith(")"):
            holder += " (" + m.group(1) + ")"
            continue
        m = re.match(r"- `assets/btw/textures/(.+?)/`:", l)
        if m:
            cur = m.group(1)
            continue
        m = re.match(r"\s+- (\S+\.png)\s*$", l)
        if m and cur and holder:
            res[(cur, m.group(1))] = holder
    return res


# --------------------------------------------------------------------------- json helpers

def merge_tag(path, vals, mine_names):
    """Write a tag file, keeping entries other threads added and replacing only our own btcf: entries."""
    old = []
    if os.path.exists(path):
        old = json.load(open(path, encoding="utf8")).get("values", [])
    keep = [v for v in old if not (isinstance(v, str) and v.startswith("btcf:") and v[5:] in mine_names)]
    if not vals and not keep and not os.path.exists(path):
        return
    wj(path, {"replace": False, "values": sorted(set(keep) | set(vals), key=lambda v: v if isinstance(v, str) else v.get("id", ""))})


GENERATED_LIST = os.path.join(SPEC_DIR, "generated_files.txt")


def previous_state():
    names = set()
    for f, key in (("blocks.json", "blocks"), ("items.json", "items")):
        p = os.path.join(SPEC_DIR, f)
        if os.path.exists(p):
            names |= {x["name"] for x in json.load(open(p))[key]}
    files = set()
    if os.path.exists(GENERATED_LIST):
        files = {l.strip() for l in open(GENERATED_LIST) if l.strip()}
    return {"names": names, "files": files}


def wj(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf8", newline="\n") as f:
        json.dump(obj, f, indent=1, sort_keys=False)
        f.write("\n")
    WRITTEN.add(os.path.relpath(path, ROOT).replace(os.sep, "/"))


# placed bucket blocks (hand-written classes in the bucket package): block name -> contents texture on top
GD_PLACED_BUCKETS = {"placed_bucket": "bucket_top", "placed_water_bucket": "bucket_water", "placed_milk_bucket": "milk",
                     "placed_cement_bucket": "cement", "placed_milk_chocolate_bucket": "chocolate_milk"}

ROT_Y = {"north": 0, "east": 90, "south": 180, "west": 270}


def cube_model(faces):
    s, t, b = faces["side"], faces["top"], faces["bottom"]
    if s == t == b:
        return {"parent": "minecraft:block/cube_all", "textures": {"all": s}}
    return {"parent": "minecraft:block/cube_bottom_top", "textures": {"side": s, "top": t, "bottom": b}}


def stairs_state(n):
    v = {}
    base = {"east": 0, "south": 90, "west": 180, "north": 270}
    for facing, by in base.items():
        for half in ("bottom", "top"):
            for shape in ("straight", "inner_left", "inner_right", "outer_left", "outer_right"):
                model = {"straight": "", "inner_left": "_inner", "inner_right": "_inner",
                         "outer_left": "_outer", "outer_right": "_outer"}[shape]
                left = shape.endswith("_left")
                right = shape.endswith("_right")
                if half == "bottom":
                    ry = (by - 90) % 360 if left else by
                else:
                    ry = (by + 90) % 360 if right else by
                e = {"model": "btcf:block/%s%s" % (n, model)}
                if half == "top":
                    e["x"] = 180
                if ry:
                    e["y"] = ry
                if half == "top" or ry:
                    e["uvlock"] = True
                v["facing=%s,half=%s,shape=%s" % (facing, half, shape)] = e
    return {"variants": v}


def main():
    check = "--check" in sys.argv
    bj = json.load(open(os.path.join(ROOT, "data", "blocks.json")))
    ij = json.load(open(os.path.join(ROOT, "data", "items.json")))
    lang = load_lang()
    step_info = {}
    for ss in bj["step_sounds"]:
        d = ss.get("sound")
        if d and d.startswith("btw:"):
            step_info[ss["name"]] = {"dir": d[4:], "volume": ss["args"][1], "pitch": ss["args"][2]}
    blocks, skipped, merged, block_item_of = build_blocks(bj, ij, lang, step_info)
    # Decision 4: the middle strata layer is vanilla deepslate, so BTW's mid-strata blocks and pieces are not registered
    all_bw = {b["bw"] for b in blocks if b["bw"]}
    blocks = apply_decision_4(blocks, TEX_OF, REC_OF)
    for sp in blocks:  # blocks renamed by decision 4 (mossy cobbled deepslate) get their drop rule under the new name
        bb = GD.bad_break_for(sp["name"], sp)
        if bb and not sp.get("bad_break"):
            sp["bad_break"] = [{"item": i, "count": c} for i, c in bb]
    dropped_records = sorted(all_bw - {b["bw"] for b in blocks if b["bw"]})
    bmap = {b["bw"]: b["name"] for b in blocks}
    items = apply_decision_4(build_items(ij, bj, lang, bmap, block_item_of), ITEM_TEX_OF)
    known = {i["name"] for i in items} | {e["id"] for e in EXTERNAL_REPORT["items"]} | {b["name"] for b in blocks} \
        | {e["id"] for e in EXTERNAL_REPORT["blocks"]}
    for b in blocks:
        for key in ("bad_break", "fixed_drops"):
            for d in b.get(key, []):
                if ":" not in d["item"] and d["item"] not in known:
                    raise SystemExit("drop rule of %s names unknown item %s" % (b["name"], d["item"]))
    for n in GD.BAD_BREAK:
        if n not in {b["name"] for b in blocks} | {e["id"] for e in EXTERNAL_REPORT["blocks"]}:
            raise SystemExit("bad-break rule for unknown block " + n)
    if check:
        cb = json.load(open(os.path.join(SPEC_DIR, "blocks.json")))
        ci = json.load(open(os.path.join(SPEC_DIR, "items.json")))
        ok = [b["name"] for b in cb["blocks"]] == [b["name"] for b in blocks] and \
             [i["name"] for i in ci["items"]] == [i["name"] for i in items]
        print("CHECK", "OK" if ok else "MISMATCH", len(blocks), "blocks", len(items), "items")
        sys.exit(0 if ok else 1)
    if not os.path.isdir(JAR):
        sys.exit("work/jar missing: run tools/decompile_btw.sh first")

    tex = Tex()
    by_name = {b["name"]: b for b in bj["blocks"]}
    prev = previous_state()
    mine_names = (prev["names"] - {e["id"] for e in EXTERNAL_REPORT["blocks"]} - {e["id"] for e in EXTERNAL_REPORT["items"]}) \
        | {b["name"] for b in blocks} | {i["name"] for i in items}
    mine_names |= {n + "_wall" for n in mine_names}
    write_png(os.path.join(ASSETS, "textures", "block", "placeholder.png"), (200, 60, 200))

    en = {}
    tags = {"pickaxe": [], "axe": [], "shovel": [], "hoe": [], "chisel": []}
    needs = {}
    unresolved = []
    ms = os.path.join(ASSETS, "models", "block")
    for spec in blocks:
        n = spec["name"]
        rec = REC_OF.get(n) or by_name[spec["bw"]]
        faces = faces_for(TEX_OF[n], tex) if n in TEX_OF else block_faces(rec, tex, by_name)
        if n in TEX_OF and not faces:
            faces = block_faces(rec, tex, by_name)
        if not faces:
            unresolved.append(spec["bw"] or n)
            ph = "btcf:block/placeholder"
            faces = {"side": ph, "top": ph, "bottom": ph, "front": None}
        spec["texture_resolved"] = faces["side"]
        en["block.btcf.%s" % n] = spec["display"]
        k = spec["kind"]
        bs = os.path.join(ASSETS, "blockstates", n + ".json")
        item_parent = "btcf:block/" + n
        item_generated = None
        if n == "cement":
            # BTW CementBlock render height: surface = 1 - (dist + 1) / 18 * (0.5 wet, 0.1 from dry time 8). (read)
            for tname in ("cement", "cement_drying"):
                if tname not in tex.blocks:
                    raise SystemExit("cement: no BTW texture " + tname)
                tex.copy_blocks.add(tname)
            cv = {}
            for dist in range(17):
                for dry in range(13):
                    wet = dry < 8
                    px = max(8, min(16, round(16 * (1.0 - (dist + 1) / 18.0 * (0.5 if wet else 0.1)))))
                    name = "cement_%d_%s" % (px, "wet" if wet else "dry")
                    cv["dist=%d,dry=%d" % (dist, dry)] = {"model": "btcf:block/" + name}
                    tn = "cement" if wet else "cement_drying"
                    wj(os.path.join(ms, name + ".json"), {"textures": {"all": "btcf:block/" + tn, "particle": "btcf:block/" + tn},
                       "elements": [{"from": [0, 0, 0], "to": [16, px, 16], "faces": {
                           f: {"texture": "#all", **({"cullface": f} if f in ("down",) else {})}
                           for f in ("down", "up", "north", "south", "west", "east")}}]})
            wj(bs, {"variants": cv})
            wj(os.path.join(ms, n + ".json"), {"parent": "btcf:block/cement_16_wet"})
        elif n == "nether_groth":
            # BTW NetherGrothBlock: height level 0..7, box height (level + 1) / 16, the mature top (level 7) has its own texture
            for tname in ("nether_groth", "nether_groth_top", "nether_groth_bottom", "nether_groth_top_mature"):
                if tname not in tex.blocks:
                    raise SystemExit("nether groth: no BTW texture " + tname)
                tex.copy_blocks.add(tname)
            gv = {}
            for lvl in range(8):
                top = "btcf:block/nether_groth_top_mature" if lvl == 7 else "btcf:block/nether_groth_top"
                wj(os.path.join(ms, "nether_groth_h%d.json" % lvl), {"textures": {
                    "side": "btcf:block/nether_groth", "top": top, "bottom": "btcf:block/nether_groth_bottom",
                    "particle": "btcf:block/nether_groth"},
                    "elements": [{"from": [0, 0, 0], "to": [16, lvl + 1, 16], "faces": {
                        "down": {"texture": "#bottom", "cullface": "down"}, "up": {"texture": "#top"},
                        "north": {"texture": "#side"}, "south": {"texture": "#side"},
                        "west": {"texture": "#side"}, "east": {"texture": "#side"}}}]})
                gv["height=%d" % lvl] = {"model": "btcf:block/nether_groth_h%d" % lvl}
            wj(os.path.join(ms, n + ".json"), {"parent": "btcf:block/nether_groth_h7"})
            wj(bs, {"variants": gv})
        elif n in GD_PLACED_BUCKETS:
            # BTW bucket blocks: a small bucket, open top shows the contents (btw bucket, bucket_top, contents)
            contents = GD_PLACED_BUCKETS[n]
            for tname in ("bucket", "bucket_top", contents):
                if tname not in tex.blocks:
                    raise SystemExit("placed bucket %s: no BTW texture %s" % (n, tname))
                tex.copy_blocks.add(tname)
            top = "btcf:block/" + (contents if contents != "bucket_top" else "bucket_top")
            wj(os.path.join(ms, n + ".json"), {"textures": {"side": "btcf:block/bucket", "top": top, "particle": "btcf:block/bucket"},
               "elements": [{"from": [4.5, 1, 4.5], "to": [11.5, 8, 11.5], "faces": {
                   "down": {"texture": "#side"}, "up": {"texture": "#top"}, "north": {"texture": "#side"},
                   "south": {"texture": "#side"}, "west": {"texture": "#side"}, "east": {"texture": "#side"}}}]})
            m = {"model": "btcf:block/" + n}
            wj(bs, {"variants": {"facing=up": m, "facing=down": {**m, "x": 180}, "facing=north": {**m, "x": 90},
                                 "facing=east": {**m, "x": 90, "y": 90}, "facing=south": {**m, "x": 90, "y": 180},
                                 "facing=west": {**m, "x": 90, "y": 270}}})
        elif n in GD.PLACED_STONES:
            # placed stone cluster (package cluster): 3 shape variants x 4 corners, multipart on the corner flags
            def _stone_model(name, boxes):
                wj(os.path.join(ms, name + ".json"), {"textures": {"all": faces["side"], "particle": faces["side"]},
                   "elements": [{"from": [round(v * 16, 3) for v in b[:3]], "to": [round(v * 16, 3) for v in b[3:]], "faces": {
                       d: {"texture": "#all"} for d in ("down", "up", "north", "south", "west", "east")}} for b in boxes]})
            parts = []
            for ci, corner in enumerate(GD.PLACED_STONE_CORNERS):
                variants = []
                for v, vm in enumerate(GD.PLACED_STONE_MODELS):
                    _stone_model("%s_%s_%d" % (n, corner, v), [vm[ci]])
                    variants.append({"model": "btcf:block/%s_%s_%d" % (n, corner, v)})
                parts.append({"when": {corner: "true"}, "apply": variants})
            wj(bs, {"multipart": parts})
            _stone_model(n, [vm for vm in GD.PLACED_STONE_MODELS[0]])
        elif n in GD.UNFIRED_ELEMENTS or n in GD.UNFIRED_AXIS_ELEMENTS:
            # wet pottery and uncooked food (package pottery): element models, bricks and loaves also per axis
            def _model(name, boxes):
                wj(os.path.join(ms, name + ".json"), {"textures": {"all": faces["side"], "top": faces["top"], "particle": faces["side"]},
                   "elements": [{"from": list(lo[:3]), "to": list(lo[3:]), "faces": {
                       d: {"texture": "#top" if d == "up" else "#all"} for d in ("down", "up", "north", "south", "west", "east")}} for lo in boxes]})
            if n in GD.UNFIRED_ELEMENTS:
                _model(n, GD.UNFIRED_ELEMENTS[n])
                wj(bs, {"variants": {"": {"model": "btcf:block/" + n}}})
            else:
                bx, bz = GD.UNFIRED_AXIS_ELEMENTS[n]
                _model(n + "_x", bx)
                _model(n + "_z", bz)
                wj(os.path.join(ms, n + ".json"), {"parent": "btcf:block/%s_x" % n})
                wj(bs, {"variants": {"axis=x": {"model": "btcf:block/%s_x" % n}, "axis=z": {"model": "btcf:block/%s_z" % n}}})
        elif n in GD.HYDRATED:
            dry, wet, side, bottom = GD.HYDRATED[n]
            def _ref(t):
                if t.startswith("minecraft:"):
                    return t
                if t not in tex.blocks:
                    raise SystemExit("hydrated block %s: no BTW texture %s" % (n, t))
                tex.copy_blocks.add(t)
                return "btcf:block/" + t
            for st, top in (("dry", dry), ("wet", wet)):
                wj(os.path.join(ms, "%s_%s.json" % (n, st)), {"parent": "minecraft:block/cube_bottom_top",
                   "textures": {"top": _ref(top), "side": _ref(side), "bottom": _ref(bottom)}})
            wj(os.path.join(ms, n + ".json"), {"parent": "btcf:block/%s_dry" % n})
            wj(bs, {"variants": {"hydrated=false": {"model": "btcf:block/%s_dry" % n}, "hydrated=true": {"model": "btcf:block/%s_wet" % n}}})
        elif n in ("milk_fluid", "chocolate_milk_fluid"):
            # BTW MilkBlock: a puddle 1/16 high with a decay level (mob/MilkPuddleBlock)
            side_uv = {"texture": "#all", "uv": [0, 15, 16, 16]}
            wj(os.path.join(ms, n + ".json"), {"textures": {"particle": faces["top"], "all": faces["top"]},
               "elements": [{"from": [0, 0, 0], "to": [16, 1, 16], "faces": {
                   "up": {"texture": "#all"}, "down": {"texture": "#all", "cullface": "down"},
                   "north": side_uv, "south": side_uv, "east": side_uv, "west": side_uv}}]})
            wj(bs, {"variants": {"decay=0": {"model": "btcf:block/" + n}, "decay=1": {"model": "btcf:block/" + n}}})
        elif n in ("wooden_detector_rail", "steel_detector_rail"):
            # BTW DetectorRailBlock (class in rail/DetectorRails): a straight or sloped rail with a powered texture
            variants = {}
            for powered, suffix in (("false", ""), ("true", "_powered")):
                # BTW's unpowered pictures are vanilla's own (texture_overrides), its powered ones are copied
                if suffix:
                    tex.copy_blocks.add(n + suffix)
                rail = "btcf:block/" + n + suffix if suffix else faces["side"]
                for model, parent in (("", "rail_flat"), ("_raised_ne", "template_rail_raised_ne"), ("_raised_sw", "template_rail_raised_sw")):
                    wj(os.path.join(ms, n + suffix + model + ".json"), {"parent": "minecraft:block/" + parent,
                       "render_type": "minecraft:cutout", "textures": {"rail": rail}})
                for shape, model, turn in (("north_south", "", 0), ("east_west", "", 90), ("ascending_east", "_raised_ne", 90),
                                           ("ascending_west", "_raised_sw", 90), ("ascending_north", "_raised_ne", 0),
                                           ("ascending_south", "_raised_sw", 0)):
                    entry = {"model": "btcf:block/" + n + suffix + model}
                    if turn:
                        entry["y"] = turn
                    variants["powered=%s,shape=%s" % (powered, shape)] = entry
            wj(bs, {"variants": variants})
            item_generated = faces["side"]
        elif k in ("full", "falling", "machine", "leaves"):
            wj(os.path.join(ms, n + ".json"), cube_model(faces))
            wj(bs, {"variants": {"": {"model": "btcf:block/" + n}}})
        elif k == "log":
            wj(os.path.join(ms, n + ".json"), {"parent": "minecraft:block/cube_column",
               "textures": {"end": faces["top"], "side": faces["side"]}})
            wj(bs, {"variants": {"axis=y": {"model": "btcf:block/" + n},
                                 "axis=z": {"model": "btcf:block/" + n, "x": 90},
                                 "axis=x": {"model": "btcf:block/" + n, "x": 90, "y": 90}}})
        elif k == "slab":
            t = {"bottom": faces["bottom"], "top": faces["top"], "side": faces["side"]}
            wj(os.path.join(ms, n + ".json"), {"parent": "minecraft:block/slab", "textures": t})
            wj(os.path.join(ms, n + "_top.json"), {"parent": "minecraft:block/slab_top", "textures": t})
            wj(os.path.join(ms, n + "_double.json"), cube_model(faces))
            wj(bs, {"variants": {"type=bottom": {"model": "btcf:block/" + n},
                                 "type=top": {"model": "btcf:block/" + n + "_top"},
                                 "type=double": {"model": "btcf:block/" + n + "_double"}}})
        elif k == "stairs":
            t = {"bottom": faces["bottom"], "top": faces["top"], "side": faces["side"]}
            wj(os.path.join(ms, n + ".json"), {"parent": "minecraft:block/stairs", "textures": t})
            wj(os.path.join(ms, n + "_inner.json"), {"parent": "minecraft:block/inner_stairs", "textures": t})
            wj(os.path.join(ms, n + "_outer.json"), {"parent": "minecraft:block/outer_stairs", "textures": t})
            wj(bs, stairs_state(n))
        elif k == "wall":
            t = {"wall": faces["side"]}
            wj(os.path.join(ms, n + "_post.json"), {"parent": "minecraft:block/template_wall_post", "textures": t})
            wj(os.path.join(ms, n + "_side.json"), {"parent": "minecraft:block/template_wall_side", "textures": t})
            wj(os.path.join(ms, n + "_side_tall.json"), {"parent": "minecraft:block/template_wall_side_tall", "textures": t})
            wj(os.path.join(ms, n + "_inventory.json"), {"parent": "minecraft:block/wall_inventory", "textures": t})
            # the base model file is not used by the state, but every block has one for tooling and tests
            wj(os.path.join(ms, n + ".json"), {"parent": "btcf:block/%s_post" % n})
            mp = [{"when": {"up": "true"}, "apply": {"model": "btcf:block/%s_post" % n}}]
            for d, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
                for h, suf in (("low", "side"), ("tall", "side_tall")):
                    a = {"model": "btcf:block/%s_%s" % (n, suf), "uvlock": True}
                    if y:
                        a["y"] = y
                    mp.append({"when": {d: h}, "apply": a})
            wj(bs, {"multipart": mp})
            item_parent = "btcf:block/%s_inventory" % n
        elif k == "pane":
            t = {"pane": faces["side"], "edge": faces["side"]}
            for suf in ("post", "side", "side_alt", "noside", "noside_alt"):
                wj(os.path.join(ms, "%s_%s.json" % (n, suf)), {"parent": "minecraft:block/template_glass_pane_" + suf, "textures": t})
            wj(os.path.join(ms, n + ".json"), {"parent": "btcf:block/%s_post" % n})
            mp = [{"apply": {"model": "btcf:block/%s_post" % n}}]
            for d, alt, y in (("north", "", 0), ("east", "", 90), ("south", "_alt", 0), ("west", "_alt", 90)):
                a = {"model": "btcf:block/%s_side%s" % (n, alt)}
                if y:
                    a["y"] = y
                mp.append({"when": {d: "true"}, "apply": a})
            for d, alt, y in (("north", "", 0), ("east", "_alt", 0), ("south", "_alt", 90), ("west", "", 270)):
                a = {"model": "btcf:block/%s_noside%s" % (n, alt)}
                if y:
                    a["y"] = y
                mp.append({"when": {d: "false"}, "apply": a})
            wj(bs, {"multipart": mp})
            item_generated = faces["side"]
        elif k == "torch":
            tx = faces["side"]
            wj(os.path.join(ms, n + ".json"), {"parent": "minecraft:block/template_torch", "textures": {"torch": tx}})
            wj(os.path.join(ms, n + "_wall.json"), {"parent": "minecraft:block/template_torch_wall", "textures": {"torch": tx}})
            wj(bs, {"variants": {"": {"model": "btcf:block/" + n}}})
            wj(os.path.join(ASSETS, "blockstates", n + "_wall.json"),
               {"variants": {"facing=%s" % d: {"model": "btcf:block/%s_wall" % n, **({"y": y} if y else {})}
                             for d, y in (("east", 0), ("south", 90), ("west", 180), ("north", 270))}})
            en["block.btcf.%s_wall" % n] = spec["display"]
            item_generated = tx
        elif k == "ladder":
            wj(os.path.join(ms, n + ".json"), {"parent": "minecraft:block/ladder",
               "textures": {"particle": faces["side"], "texture": faces["side"]}})
            wj(bs, {"variants": {"facing=%s" % d: {"model": "btcf:block/" + n, **({"y": y} if y else {})}
                                 for d, y in ROT_Y.items()}})
            item_generated = faces["side"]
        elif k == "pressure_plate":
            wj(os.path.join(ms, n + ".json"), {"parent": "minecraft:block/pressure_plate_up", "textures": {"texture": faces["side"]}})
            wj(os.path.join(ms, n + "_down.json"), {"parent": "minecraft:block/pressure_plate_down", "textures": {"texture": faces["side"]}})
            wj(bs, {"variants": {"powered=false": {"model": "btcf:block/" + n}, "powered=true": {"model": "btcf:block/%s_down" % n}}})
        elif n in GD.CROPS:
            c = GD.CROPS[n]
            for age, t in enumerate(c["tex"]):
                if t not in tex.blocks:
                    raise SystemExit("crop %s: no BTW texture %s" % (n, t))
                tex.copy_blocks.add(t)
                wj(os.path.join(ms, "%s_%d.json" % (n, age)), {"parent": "minecraft:block/cross", "textures": {"cross": "btcf:block/" + t}})
            prop = c.get("prop", "age")
            parts = [{"when": {prop: str(a)}, "apply": {"model": "btcf:block/%s_%d" % (n, a)}} for a in range(8)]
            if n in GD.WEEDY:  # weeds over the crop
                parts += [{"when": {"weeds": str(w)}, "apply": {"model": "btcf:block/weeds_%d" % w}} for w in range(1, 8)]
            wj(bs, {"multipart": parts})
            wj(os.path.join(ms, n + ".json"), {"parent": "btcf:block/%s_%d" % (n, c["full"])})
            item_generated = "btcf:block/" + c["tex"][-1]
            spec["crop"] = {"full": c["full"]}
        elif n in GD.SINGLE_PLANTS:
            t = GD.SINGLE_PLANTS[n]["tex"]
            if t not in tex.blocks:
                raise SystemExit("plant %s: no BTW texture %s" % (n, t))
            tex.copy_blocks.add(t)
            wj(os.path.join(ms, n + ".json"), {"parent": "minecraft:block/cross", "textures": {"cross": "btcf:block/" + t}})
            wj(bs, {"variants": {"": {"model": "btcf:block/" + n}}})
            item_generated = "btcf:block/" + t
        elif spec.get("bw") and (spec["bw"] == "plainCandle" or spec["bw"].startswith("coloredCandle[")):
            # BTW CandleBlock: 1 to 4 candles in a cell (metadata bits 0-1) and a lit bit; the boxes are BTW's `models` table
            # in sixteenths; the wick of a lit candle uses the *_lit texture. Shapes of the blocks are in extras/CandleBlock.
            unlit = faces["side"].split(":")[-1].split("/")[-1]
            for tname in (unlit, unlit + "_lit"):
                if tname not in tex.blocks:
                    raise SystemExit("candle %s: no BTW texture %s" % (n, tname))
                tex.copy_blocks.add(tname)
            boxes = [[[7, 0, 7, 9, 6, 9]],
                     [[9, 0, 7, 11, 6, 9], [5, 0, 6, 7, 5, 8]],
                     [[9, 0, 7, 11, 6, 9], [6, 0, 6, 8, 5, 8], [7, 0, 9, 9, 3, 11]],
                     [[9, 0, 5, 11, 6, 7], [6, 0, 5, 8, 5, 7], [8, 0, 8, 10, 3, 10], [5, 0, 8, 7, 4, 10]]]
            # the candle pictures are the game's own now (tools/vanilla_refs.py), so the faces use the vanilla candle's layout
            # (body at 0,8 to 2,14, wick at 0,5 to 1,6); the default layout fell on empty pixels and the candle was invisible
            def candle(b):
                x0, y0, z0, x1, y1, z1 = b
                side = {"texture": "#t", "uv": [0, 14 - y1, 2, 14]}
                body = {"from": b[:3], "to": b[3:], "faces": {
                    "down": {"texture": "#t", "uv": [0, 14, 2, 16]}, "up": {"texture": "#t", "uv": [0, 6, 2, 8]},
                    "north": side, "south": side, "west": side, "east": side}}
                cx, cz = (x0 + x1) / 2, (z0 + z1) / 2
                wick = {"texture": "#t", "uv": [0, 5, 1, 6]}
                turned = {"origin": [cx, y1, cz], "axis": "y", "angle": 45}
                return [body,
                        {"from": [cx - 0.5, y1, cz], "to": [cx + 0.5, y1 + 1, cz], "rotation": turned, "faces": {"north": wick, "south": wick}},
                        {"from": [cx, y1, cz - 0.5], "to": [cx, y1 + 1, cz + 0.5], "rotation": turned, "faces": {"west": wick, "east": wick}}]
            cv = {}
            for cnt in range(1, 5):
                for lit in (False, True):
                    tn = unlit + ("_lit" if lit else "")
                    els = [e for b in boxes[cnt - 1] for e in candle(b)]
                    mname = "%s_%d%s" % (n, cnt, "_lit" if lit else "")
                    wj(os.path.join(ms, mname + ".json"), {"textures": {"t": "btcf:block/" + tn, "particle": "btcf:block/" + tn}, "elements": els})
                    cv["count=%d,lit=%s" % (cnt, "true" if lit else "false")] = {"model": "btcf:block/" + mname}
            wj(os.path.join(ms, n + ".json"), {"parent": "btcf:block/%s_1" % n})
            wj(bs, {"variants": cv})
            item_generated = "minecraft:item/" + unlit  # the block picture flat in a slot is only stray pixels
        elif k in ("plant", "small"):
            wj(os.path.join(ms, n + ".json"), {"parent": "minecraft:block/cross", "textures": {"cross": faces["side"]}})
            wj(bs, {"variants": {"": {"model": "btcf:block/" + n}}})
            item_generated = faces["side"]
        elif k == "part":
            item_parent = part_models(spec, n, faces, tex, ms, bs)
        else:
            raise SystemExit("unknown kind " + k)
        im = {"parent": item_parent} if not item_generated else {"parent": "minecraft:item/generated", "textures": {"layer0": item_generated}}
        wj(os.path.join(ASSETS, "models", "item", n + ".json"), im)
        drop_item = spec.get("block_item", n)
        lt = loot_table(spec, n, drop_item, k)
        wj(os.path.join(DATA, "loot_tables", "blocks", n + ".json"), lt)
        if k == "torch":
            wj(os.path.join(DATA, "loot_tables", "blocks", n + "_wall.json"),
               {"type": "minecraft:block", "pools": [{"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:item", "name": "btcf:" + drop_item}],
                "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
        if spec["tool"]:
            tags[spec["tool"]].append("btcf:" + n)
        if spec["chisel"]:
            tags["chisel"].append("btcf:" + n)
        if spec["level"] is not None:
            lv = spec["level"]
            key = {1: "minecraft:needs_stone_tool", 2: "minecraft:needs_iron_tool", 3: "minecraft:needs_diamond_tool",
                   4: "btcf:needs_soulforged_steel_tool"}.get(lv, "btcf:needs_tool_level_1000" if lv >= 1000 else None)
            if key:
                needs.setdefault(key, []).append("btcf:" + n)
    for tname, vals in tags.items():
        path = (os.path.join(RES, "data", "minecraft", "tags", "blocks", "mineable", tname + ".json") if tname != "chisel"
                else os.path.join(DATA, "tags", "blocks", "mineable", "chisel.json"))
        merge_tag(path, vals, mine_names)
    for key, vals in needs.items():
        ns, nm = key.split(":")
        merge_tag(os.path.join(RES, "data", ns, "tags", "blocks", nm + ".json"), vals, mine_names)

    # ---- items
    unresolved_items = []
    ibt = {x["name"]: x for x in ij["items"]}
    for spec in items:
        x = ibt[spec["bw"]]
        en["item.btcf.%s" % spec["name"]] = spec["display"]
        t = ITEM_TEX_OF.get(spec["name"]) or tex_name_for_item(x, tex, lang)
        if t and not t.startswith("minecraft:") and t not in tex.items:
            t = None
        if not t:
            unresolved_items.append(spec["bw"])
            continue
        spec["texture"] = t
        if t.startswith("minecraft:"):
            layer = t  # a vanilla texture referenced by name, never copied
        else:
            tex.copy_items.add(t)
            layer = "btcf:item/" + t
        if spec["kind"] == "block_item":
            # the model is the block's own item model, written with the block
            if spec.get("block") and spec["block"] != spec["name"]:
                wj(os.path.join(ASSETS, "models", "item", spec["name"] + ".json"), {"parent": "btcf:item/" + spec["block"]})
            continue
        handheld = spec["kind"] == "tool" or "Club" in "".join(x["class_chain"]) or spec["bw"] == "battleaxe"
        wj(os.path.join(ASSETS, "models", "item", spec["name"] + ".json"),
           {"parent": "minecraft:item/handheld" if handheld else "minecraft:item/generated", "textures": {"layer0": layer}})

    TABN = {"building": "BTCF Building Blocks", "decoration": "BTCF Decoration", "mechanical": "BTCF Mechanical Power",
            "transport": "BTCF Transport", "misc": "BTCF Miscellaneous", "food": "BTCF Food", "tools": "BTCF Tools",
            "combat": "BTCF Combat", "materials": "BTCF Materials"}
    for k, v in TABN.items():
        en["itemGroup.btcf." + k] = v
    lp = os.path.join(ASSETS, "lang", "en_us.json")
    old = json.load(open(lp, encoding="utf8")) if os.path.exists(lp) else {}
    keep = {k: v for k, v in old.items() if not (k.split(".")[0] in ("block", "item") and k.startswith(("block.btcf.", "item.btcf."))
                                                and k.split(".", 2)[2] in mine_names) and not k.startswith("itemGroup.btcf.")}
    keep.update(en)
    # keep the file's existing key order (other threads append keys at the end); only new keys are added, sorted
    ordered = {k: keep[k] for k in old if k in keep}
    ordered.update(sorted((k, v) for k, v in keep.items() if k not in ordered))
    wj(lp, ordered)

    # ---- hand-modelled blocks: chewed logs and log spikes get element models and rotated blockstates (tools/gen_log_models.py)
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    import gen_log_models
    gen_log_models.main()
    import gen_automation_models
    gen_automation_models.main()
    import gen_lava_models
    tex.copy_blocks.update(gen_lava_models.OVERLAY_TEXTURES)
    gen_lava_models.main()
    import gen_misc_models
    gen_misc_models.main()
    import gen_block_shapes
    gen_block_shapes.main()

    # ---- sounds
    sdirs = sorted({b["sound"]["btcf"] for b in blocks if "btcf" in b["sound"]})
    sbase = os.path.join(JAR, "assets", "btw", "sound", "block")
    sounds_json, sound_spec, reg_rows = {}, [], []
    lic = mit_exceptions()
    for d in sdirs:
        files = sorted(os.listdir(os.path.join(sbase, d)))
        cnt = {}
        for kind in ("break", "step", "place"):
            fs = [f for f in files if re.fullmatch(kind + r"\d+\.ogg", f)]
            cnt[kind] = len(fs)
            for f in fs:
                dst = os.path.join(ASSETS, "sounds", "block", d, f)
                cp(os.path.join(sbase, d, f), dst)
                reg_rows.append(("assets/btcf/sounds/block/%s/%s" % (d, f), "CC BY 4.0", "assets/btw/sound/block/%s/%s" % (d, f)))
        for kind in ("break", "step", "place"):
            src = kind if cnt[kind] else "break"
            fs = [f[:-4] for f in files if re.fullmatch(src + r"\d+\.ogg", f)]
            sounds_json["block.%s.%s" % (d, kind)] = {"sounds": [{"name": "btcf:block/%s/%s" % (d, f)} for f in fs]}
        sound_spec.append({"dir": d, "break": cnt["break"], "step": cnt["step"], "place": cnt["place"]})
    wj(os.path.join(ASSETS, "sounds.json"), sounds_json)

    # ---- armour textures
    arm = os.path.join(JAR, "assets", "btw", "textures", "models", "armor")
    for f in sorted(os.listdir(arm)):
        if "overlay" in f:
            continue
        dst = os.path.join(ASSETS, "textures", "models", "armor", f)
        cp(os.path.join(arm, f), dst)
        reg_rows.append(("assets/btcf/textures/models/armor/" + f, lic.get(("models/armor", f), "CC BY 4.0"), "assets/btw/textures/models/armor/" + f))

    # ---- textures
    for sub, names, dstsub in (("blocks", tex.copy_blocks, "block"), ("items", tex.copy_items, "item")):
        for t in sorted(names):
            for ext in (".png", ".png.mcmeta"):
                src = os.path.join(JAR, "assets", "btw", "textures", sub, t + ext)
                if os.path.exists(src):
                    dst = os.path.join(ASSETS, "textures", dstsub, t + ext)
                    cp(src, dst)
                    reg_rows.append(("assets/btcf/textures/%s/%s%s" % (dstsub, t, ext),
                                     lic.get((sub, t + ".png"), "CC BY 4.0"), "assets/btw/textures/%s/%s%s" % (sub, t, ext)))
    # rows other generators wrote (tools/gen_brick_assets.py, tools/gen_*_assets.py, hand additions) stay while their file exists
    reg_path = os.path.join(ROOT, "docs", "assets-register.tsv")
    ours = {"src/main/resources/" + p for p, _, _ in reg_rows}
    kept_rows = []
    if os.path.exists(reg_path):
        for line in open(reg_path, encoding="utf8").read().splitlines()[1:]:
            cols = line.split("\t")
            if len(cols) == 4 and cols[0] not in ours and not cols[0].endswith("textures/block/placeholder.png") \
                    and os.path.exists(os.path.join(ROOT, cols[0])):
                kept_rows.append(cols)
    with open(reg_path, "w", encoding="utf8", newline="\n") as f:
        f.write("path_in_repo\tlicence\tsource_in_btw_ce_3.1.1_jar\tchanges\n")
        rows = [("src/main/resources/%s" % p, l, s, "none (file copied, folder renamed)") for p, l, s in reg_rows] + [tuple(c) for c in kept_rows]
        for r in sorted(rows):
            f.write("\t".join(r) + "\n")
        f.write("src/main/resources/assets/btcf/textures/block/placeholder.png\tMIT (ours)\tgenerated by tools/gen_registry.py\tn/a\n")

    meta = {"generated_by": "tools/gen_registry.py", "source": "data/blocks.json, data/items.json",
            "evidence": "(read) generated from our extracted data"}
    wj(os.path.join(SPEC_DIR, "blocks.json"), {**meta, "skipped_vanilla_overrides": skipped, "merged_double_slabs": merged,
                                               "dropped_records_decision_4": dropped_records,
                                               "count": len(blocks), "blocks": blocks})
    wj(os.path.join(SPEC_DIR, "items.json"), {**meta, "count": len(items), "items": items})
    wj(os.path.join(SPEC_DIR, "sounds.json"), {**meta, "dirs": sound_spec})
    wj(os.path.join(SPEC_DIR, "external.json"), {**meta, "note": "registered by other threads; this generator skips them",
                                                 "blocks": EXTERNAL_REPORT["blocks"], "items": EXTERNAL_REPORT["items"]})
    # delete files an earlier run wrote that this run did not (never touches files other threads wrote)
    gen = os.path.relpath(GENERATED_LIST, ROOT).replace(os.sep, "/")
    WRITTEN.add(gen)
    ext_ids = {e["id"] for e in EXTERNAL_REPORT["blocks"] + EXTERNAL_REPORT["items"]}

    def foreign(f):  # a file named after an id another thread owns is theirs, never delete it
        stem = os.path.basename(f).split(".")[0]
        return any(stem == i or stem.startswith(i + "_") for i in ext_ids)
    stale = sorted(f for f in prev["files"] if f not in WRITTEN and os.path.exists(os.path.join(ROOT, f)) and not foreign(f))
    for f in stale:
        os.remove(os.path.join(ROOT, f))
    skip_prefix = ("src/main/resources/data/minecraft/tags/", "src/main/resources/data/btcf/tags/", "src/main/resources/assets/btcf/lang/")
    with open(GENERATED_LIST, "w", newline="\n") as f:
        for w in sorted(WRITTEN):
            if not w.startswith(skip_prefix):
                f.write(w + "\n")
    print("removed stale files:", len(stale))
    print("blocks", len(blocks), "skipped", len(skipped), "merged", len(merged), "items", len(items))
    print("unresolved block textures (placeholder):", unresolved)
    print("unresolved item textures:", unresolved_items)
    import fix_block_display  # noqa: E402  (display transforms for parent-less block models)
    fix_block_display.fix()
    print("copied block textures", len(tex.copy_blocks), "item textures", len(tex.copy_items), "sound dirs", len(sdirs),
          "register rows", len(reg_rows))
    # BTW CE's jar carries Mojang files: delete the copies again and point at the vanilla resources (tools/vanilla_refs.py)
    import subprocess
    subprocess.run([sys.executable, "-I", os.path.join(ROOT, "tools", "vanilla_refs.py"), "apply"], check=True)


if __name__ == "__main__":
    main()
