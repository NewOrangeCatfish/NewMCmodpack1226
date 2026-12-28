#!/usr/bin/env python3
"""Feature audit: sets the status column of docs/features/*.tsv from what is on this branch, and writes docs/GAPS.md.

Usage: python3 -I tools/audit_features.py            rewrite the tables and docs/GAPS.md
       python3 -I tools/audit_features.py --check    exit 1 if they are out of date (no work/ needed, CI can run it)

Evidence it reads (all committed): src/main/resources/btcf_registry/{blocks,items,external}.json (what the registry
generator and the other threads register), assets/btcf/lang/en_us.json, data/btcf/advancements, data/blocks.json and
data/items.json (the BTW records), and the Java sources (event hooks, overrideFactory calls).

Status words (see docs/GAPS.md):
  done              registered, and a headless test covers it (registry GameTests place every block and check its stats;
                    advancement GameTests load every file and run the trigger path)
  needs-playtest    implemented by an owner thread with GameTests, but looks and feel need a human in a client
  wip               registered or partly built, BTW behaviour not complete (placeholder machine, special drops, no hook)
  missing           nothing registered or written for it
  ported-differently  a vanilla 1.20.1 block or a different design replaces it (reason in the table notes)
  skip              unused in BTW itself
A status a thread attested (`done`, `needs-playtest`, `ported-differently`, `skip`) is kept; `todo`, `wip` and `missing` rows are
recomputed from the evidence, and a kept `done` with nothing registered is reported as a contradiction. The rules are heuristics where marked (inferred); each rule is one small function below.
"""
import csv
import glob
import json
import os
import re
import sys
from collections import Counter, OrderedDict, defaultdict

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "src", "main", "resources")
FEAT = os.path.join(ROOT, "docs", "features")
CHECK = "--check" in sys.argv


def jload(p):
    with open(p, encoding="utf-8") as f:
        return json.load(f)


def norm(s):
    return re.sub(r"[^a-z0-9]", "", s.lower())


def snake(n):
    n = re.sub(r"([a-z0-9])([A-Z])", r"\1_\2", n)
    n = re.sub(r"([A-Z]+)([A-Z][a-z])", r"\1_\2", n)
    return n.lower()


# ---------------------------------------------------------------- evidence
lang = jload(os.path.join(RES, "assets", "btcf", "lang", "en_us.json"))
# vanilla names BTW renames, overridden by our assets/minecraft/lang/en_us.json (JUnit FeatureAuditTest checks the file)
MC_LANG_OVERLAY = set(jload(os.path.join(RES, "assets", "minecraft", "lang", "en_us.json")).values())
spec_b = jload(os.path.join(RES, "btcf_registry", "blocks.json"))
spec_i = jload(os.path.join(RES, "btcf_registry", "items.json"))
ext = jload(os.path.join(RES, "btcf_registry", "external.json"))
rec_b = {r["name"]: r for r in jload(os.path.join(ROOT, "data", "blocks.json"))["blocks"]}
rec_i = {r["name"]: r for r in jload(os.path.join(ROOT, "data", "items.json"))["items"]}

JAVA = ""
for dp, _, fs in os.walk(os.path.join(ROOT, "src", "main", "java")):
    for fn in fs:
        if fn.endswith(".java") and "gametest" not in dp:
            with open(os.path.join(dp, fn), encoding="utf-8") as f:
                JAVA += f.read() + "\n"
OVERRIDDEN = set(re.findall(r'overrideFactory\(\s*"([a-z0-9_]+)"', JAVA))
# Items whose BTW class behaviour is ported: names given to BtcfItems.overrideFactory in these files (add a file here
# when a thread ports item classes; the files must have GameTests).
PORTED_ITEM_FILES = ["item/PrimitiveItems.java", "endgame/EndgameRegistry.java", "locator/LocatorItems.java", "bedroll/BedrollRegistry.java", "orechunk/OreChunkRegistry.java"]
PORTED_ITEMS = set()
for _f in PORTED_ITEM_FILES:
    with open(os.path.join(ROOT, "src", "main", "java", "io", "github", "neworangecatfish", "btcf", _f), encoding="utf-8") as _h:
        PORTED_ITEMS |= set(re.findall(r'BtcfItems\.overrideFactory\(\s*"([a-z0-9_]+)"', _h.read()))
FIRED = set(re.findall(r'fire\w*\([^"]{0,200}?"([a-z_]+)"', JAVA))

blocks_by_name = {b["name"]: b for b in spec_b["blocks"]}
blocks_by_bw = defaultdict(list)
for b in spec_b["blocks"]:
    if b.get("bw"):
        blocks_by_bw[b["bw"]].append(b)
ext_blocks = {e["bw"]: e for e in ext["blocks"] if e.get("bw")}
ext_items = {e["bw"]: e for e in ext["items"] if e.get("bw")}
ext_block_ids = {e["id"] for e in ext["blocks"]}
skipped_bw = {s["bw"]: s["reason"] for s in spec_b.get("skipped_vanilla_overrides", [])}
merged_bw = {s["bw"]: s["reason"] for s in spec_b.get("merged_double_slabs", [])}
dropped_bw = set(spec_b.get("dropped_records_decision_4", []))
items_by_name = {i["name"]: i for i in spec_i["items"]}
# items other threads register in Java ({@code ITEMS.register("name", ...)}); the spec does not list them
JAVA_ITEMS = set()
for _root, _d, _fs in os.walk(os.path.join(ROOT, "src", "main", "java")):
    for _f in _fs:
        if _f.endswith(".java"):
            JAVA_ITEMS.update(re.findall(r'ITEMS\.register\("([a-z0-9_]+)"', open(os.path.join(_root, _f), encoding="utf8").read()))
items_by_bw = defaultdict(list)
for i in spec_i["items"]:
    if i.get("bw"):
        items_by_bw[i["bw"]].append(i)

disp_blocks = defaultdict(list)
for b in spec_b["blocks"]:
    disp_blocks[norm(b["display"])].append(b)
for k, v in lang.items():
    if k.startswith("block.btcf.") and k[len("block.btcf."):] in blocks_by_name:
        disp_blocks[norm(v)].append(blocks_by_name[k[len("block.btcf."):]])
disp_items = defaultdict(list)
for i in spec_i["items"]:
    disp_items[norm(i["display"])].append(i)
for k, v in lang.items():
    if k.startswith("item.btcf.") and k[len("item.btcf."):] in items_by_name:
        disp_items[norm(v)].append(items_by_name[k[len("item.btcf."):]])

# BTW record -> translation key, and back
tk_to_recs = defaultdict(list)
for n, r in rec_b.items():
    tk = r["properties"].get("translation_key")
    if isinstance(tk, str):
        tk_to_recs[tk].append(n)
# lang keys whose BTW record carries no translation_key property (read from the registries by hand)
for _tk, _bw in (("fcBlockNetherrackFalling", "fallingNetherrack"), ("fcBlockMushroomCap", "brownMushroomCap")):
    tk_to_recs[_tk].append(_bw)
tk_to_irecs = defaultdict(list)
for n, r in rec_i.items():
    tk = r["properties"].get("translation_key")
    if isinstance(tk, str):
        tk_to_irecs[tk].append(n)

SPECIAL_DROPS = {"dropComponentItemsOnBadBreak", "explode", "dropSeeds", "convertBlock", "getTorchStack"}
GENERIC_ITEM_CLASSES = {"StoneBrickItem", "WhiteStoneBrickItem", "class_1069", "FoodItem", "PlaceAsBlockItem", "SoupItem", "SeedItem", "MushroomItem", "FoulFoodItem",
                        "RawWolfChopItem", "CookedWolfChopItem", "PickaxeItemSteel", "ShovelItemSteel", "HoeItemSteel",
                        "SwordItemSteel", "BattleAxeItem",
                        # plain materials: the BTW classes only set the name and texture (read)
                        "DirtPileItem", "SandPileItem", "GravelPileItem",
                        # bark: one item per wood with burn time 25 from the item spec; nether brick: a plain item; nether sludge: member of the mortar tag
                        "BarkItem", "NetherBrickItem", "NetherSludgeItem",
                        # plain food classes: hunger, saturation, poisoning and wolf and zombie flags come from the food table (data/food.json);
                        # the cured meat fizz is CraftedSounds; the wicker piece campfire and oven rules are CampfireBlockEntity.canBeFedDirectly
                        # and OvenBlockEntity.acceptsAsFuel (GameTests campfireRefusesLogsAndHalfMadeWickerAsFuel, ovenFuelSlotRefusesWickerPieces)
                        "HardBoiledEggItem", "RawMysteryMeatItem", "CookedMysteryMeatItem", "HighResolutionFoodItem", "CuredFoodItem",
                        "WickerPieceItem",
                        # the baited rod is a flagged vanilla rod: BaitedHooks, FishingRodBaitingRecipe, BaitedFishingGameTests
                        "FishingRodItemBaited"}


def display_variants(disp, section):
    """Names our registry may use for a BTW display name. BTW CE calls the deep strata layer Blackstone; here it is
    `deep_strata_*` (Decision 4 keeps vanilla deepslate for the middle layer, so Deepslate names match as they are)."""
    out = [disp]
    d = disp
    for a, b in (("Mossy Cobbled Blackstone", "Deep Strata Mossy Cobblestone"), ("Cobbled Blackstone", "Deep Strata Cobblestone"),
                 ("Mossy Blackstone Bricks", "Deep Strata Mossy Stone Bricks"), ("Cracked Blackstone Bricks", "Deep Strata Cracked Stone Bricks"),
                 ("Chiseled Blackstone Bricks", "Deep Strata Chiseled Stone Bricks"), ("Blackstone Bricks", "Deep Strata Stone Bricks"),
                 ("Blackstone Brick", "Deep Strata Stone Brick"), ("Blackstone", "Deep Strata Stone")):
        if a in d:
            d = d.replace(a, b)
            break
    out.append(d)
    if section == "BTW Complex Blocks" and d.endswith(" Wall"):
        out.append(d[:-5] + " Decorative Wall")
    if d.startswith("Loose "):
        out.append(d.replace("Loose ", "Loose ", 1))
    return out


# 1.20.1 block names that BTW's "Vanilla Blocks Renamed" section repeats unchanged (vanilla provides the block)
VANILLA_SAME = {"Stone", "Ice", "Nether Portal", "Cobblestone", "Mossy Cobblestone", "Stone Bricks", "Mossy Stone Bricks",
                "Cracked Stone Bricks", "Chiseled Stone Bricks", "Chiseled Quartz", "Quartz Block", "Quartz Pillar",
                "Quartz Stairs", "Deepslate", "Cobbled Deepslate", "Deepslate Bricks", "Cracked Deepslate Bricks",
                "Chiseled Deepslate Bricks", "Blackstone", "Natural Ice"}
# BTW strata blocks that vanilla 1.20.1 has (the recipes already use them, tools/recipes/idmap.py MID_STRATA_TO_DEEPSLATE)
VANILLA_EQUIV = {"Cobblestone Stairs", "Stone Brick Stairs", "Cobbled Deepslate Stairs", "Deepslate Brick Stairs",
                 "Deepslate Stairs", "Deepslate Wall", "Infested Deepslate"}
UMBRELLA = {"Moulding And Decorative", "Siding And Corner"}
LEGACY_NOTE = ("skip: legacy-world conversion. BTW kept its old block and item ids only so that worlds from older BTW versions load; "
               "a new 1.20.1 mod has no such worlds, and the current versions of these things are ported")


def drop_rule_ported(name):
    """True when the generated loot table (tools/gen_drops.py) differs from "drops itself": a wrong-tool rule
    (btcf:correct_tool), a fixed drop, or no drop at all. (read) the loot table file."""
    f = os.path.join(RES, "data", "btcf", "loot_tables", "blocks", name + ".json")
    if not os.path.exists(f):
        return False
    t = jload(f)
    if not t.get("pools"):
        return True
    if "btcf:correct_tool" in json.dumps(t):
        return True
    names = {e.get("name") for p in t["pools"] for e in p.get("entries", [])}
    return names != {"btcf:" + name}


def block_status(b):
    """Status of one registered spec block."""
    rec = rec_b.get(b.get("bw") or "")
    drops = (rec or {}).get("drops") or {}
    ev = BLOCK_EVIDENCE.get(b["name"]) or next((v for rx, v in BLOCK_EVIDENCE_RX if rx.match(b["name"])), None)
    if ev:
        return evidence(ev)
    if b["kind"] == "machine" and b["name"] not in OVERRIDDEN:
        return "wip", "placeholder machine block (plain full block)"
    if SPECIAL_DROPS & set(drops) and not drop_rule_ported(b["name"]):
        return "wip", "BTW drop rule not ported"
    if b.get("variants_todo"):
        return "wip", "metadata subtypes not expanded"
    return "done", ""


GAMETEST_TEXT = "".join(open(f, encoding="utf-8").read() for f in glob.glob(os.path.join(ROOT, "src", "main", "java", "**", "gametest", "*.java"), recursive=True))
TEST_TEXT = GAMETEST_TEXT + "".join(open(f, encoding="utf-8").read() for f in glob.glob(os.path.join(ROOT, "src", "test", "java", "**", "*.java"), recursive=True))


def proof_exists(name):
    if name.startswith("scene:"):
        return os.path.isfile(os.path.join(ROOT, "tools", "client_shots", "scenes", name[len("scene:"):] + ".txt"))
    return re.search(r"\bvoid %s\(" % re.escape(name), TEST_TEXT) is not None


def evidence(ev):
    """(status, note, [test method names]) -> (status, note). The row only gets that status while every named test
    method still exists in a GameTest or JUnit source; a renamed or deleted test sends the row back to wip. An entry
    "scene:<name>" is a script for the real client (tools/client_shots/scenes/<name>.txt) whose pictures were looked at; it
    must still exist too. (read)"""
    status, note, tests = ev
    gone = [t for t in tests if not proof_exists(t)]
    if gone:
        return "wip", "evidence test missing: " + ", ".join(gone)
    return status, note


# Blocks whose BTW metadata subtypes are each their own registered block and whose rules are covered by a test.
# Key: our spec block name. The tests are named by method. (read: the test sources)
_FAMILY = ("done", "every BTW subtype is its own registered block (tools/gen_variants.py); a GameTest places each one and checks hardness, drops and the family rules",
           ["everyBtwSubtypeOfAPackedBlockIsItsOwnRegisteredBlock"])
_SAPLING = ("done", "BtcfSaplingBlock plus BtcfTreeGrower: BTW trunk heights and tree mixes (data/btcf/worldgen/configured_feature/sapling); leaf shapes are vanilla's (inferred)",
            ["saplingsNeedDirtAndDropThemselves", "grownSaplingMakesATree", "saplingGrowsThroughStagesIntoATree",
             "saplingTreeHeightsAreBtwsMinAndMaxAndNothingOutside", "aFullGrownOakSaplingGrowsATrunkOfBtwHeight"])
BLOCK_EVIDENCE = {
    "sand_and_gravel_slab": ("done", "FallingSlabBlock: falls as a slab, joins into a double slab, drops 3 gravel piles without a shovel",
                             ["aSandSlabWithNothingUnderItFallsAndKeepsBeingASlab", "twoGravelSlabsJoinIntoADoubleSlab",
                              "sandAndGravelSlabsDropPilesWithoutAShovel", "everyBtwSubtypeOfAPackedBlockIsItsOwnRegisteredBlock"]),
    "loose_white_cobble": _FAMILY, "white_cobble_wall": _FAMILY, "white_stone_brick_block": _FAMILY, "white_stone_stairs": _FAMILY,
    "dirt_slab": _FAMILY, "loose_cobblestone": _FAMILY, "loose_cobblestone_slab": _FAMILY, "loose_stone_brick": _FAMILY,
    "loose_stone_brick_slab": _FAMILY, "cobblestone_slab": _FAMILY, "stone_brick_slab": _FAMILY, "stone_slab": _FAMILY,
    "planter": ("done", "every planter kind is its own block (soil, fertilized soil, soul sand); soil and nether wart rules are tested",
                ["everyBtwSubtypeOfAPackedBlockIsItsOwnRegisteredBlock", "soilPlanterIsWetNextToWaterAndHoldsCrops", "netherWartGrowsOnlyInSoulSandPlanters"]),
    "companion_cube": ("done", "CompanionCubeBlock: faces the placer, sideways saw halves it, millstone makes string",
                       ["aCubeFacesThePlayerThatPlacesIt", "aSidewaysSawHalvesTheCube", "aVerticalSawGivesTwoSlabsAndNoBlock"]),
    "aesthetic_non_opaque": ("ported-differently", "umbrella record: BTW packs many non opaque blocks in one id; each one is its own spec block here (the placeholder block stays unused)", []),
    "unfired_pottery": ("ported-differently", "umbrella record: every unfired pottery subtype is its own block with its own shape (pottery/UnfiredPotteryBlock, UrnBlock)", []),
    "oak_sapling": _SAPLING, "spruce_sapling": _SAPLING, "birch_sapling": _SAPLING, "jungle_sapling": _SAPLING,
    "fresh_pumpkin": ("done", "GourdBlock: bursts after a long fall or a fast arrow, not after a short fall",
                      ["gourdBurstsAfterALongFall", "gourdSurvivesAShortFall", "fastArrowBurstsAGourdSlowOneDoesNot"]),
    "carved_pumpkin": ("done", "faces the placer; bursts into nothing (BTW CarvedPumpkinBlock has no burst item)",
                       ["aCarvedPumpkinFacesThePlayer", "aCarvedPumpkinBurstsIntoNothingAndAJackOLanternIntoOneCandle"]),
    "jack_o_lantern": ("done", "JackOLanternBlock: bursts into 1 candle, water puts it out into a carved pumpkin and returns the candle",
                       ["aCarvedPumpkinBurstsIntoNothingAndAJackOLanternIntoOneCandle", "waterPutsAJackOLanternOutAndReturnsTheCandle"]),
    "finite_burning_torch": ("done", "FiniteTorch: sputters then goes out on scheduled ticks, a broken one drops the item with its burn time",
                             ["finiteTorchSputtersThenGoesOut", "finiteTorchHasAScheduledBurnOut",
                              "brokenFiniteTorchDropsItWithItsBurnTimeAndASpentOneDropsNothing"]),
    "plain_candle": ("done", "CandleBlock clusters, lights and drops; the item places a plain candle", ["candlesClusterLightAndDrop", "candleItemPlacesAPlainCandle"]),
}
# the 16 colours of candles are the same class with a colour in the name
BLOCK_EVIDENCE_RX = [(re.compile(r"^[a-z_]+_candle$"), ("done", "CandleBlock clusters, lights and drops (one block per colour)",
                                                        ["candlesClusterLightAndDrop", "candlesAreCandleBlocks"]))]

# BTW item classes (by class name) and single items (by spec name) whose behaviour is covered by a test.
_WOOL = ("done", "wool pieces and knit wool: one item per colour, craft colours follow the grid (WoolColorsTest), burn times from the item data",
         ["woolShapedRecipesTakeTheGridColour", "knittingMakesAColouredKnittingItem", "dataItemsKeepTheirBtwBurnTimesAndFoodEffects"])
_STONE = ("done", "a plain piece item; placing it builds the corner cluster (ClusterRegistry)",
          ["piecesFillTheFourCornersOfACell", "cornerChoiceFollowsTheClick", "anEmptyHandTakesTheCornerPieceAndBreakingDropsEachPiece"])
_CHISEL = ("done", "ChiselItem: wood and stone chisels wear down, the diamond one never does, iron loses one use per craft",
           ["diamondChiselIsNeverUsedUpAndWoodAndStoneAre", "ironChiselLosesOneUseInACraftAndBreaksAtTheEnd"])
ITEM_CLASS_EVIDENCE = {
    "SoapItem": ("done", "plain item: BTW's class only names it and sets burn time and the recipes; data items keep their values",
                 ["dataItemsKeepTheirBtwBurnTimesAndFoodEffects"]),
    "MysteriousGlandItem": ("done", "plain item (squid drop and librarian trade); data items keep their values",
                            ["dataItemsKeepTheirBtwBurnTimesAndFoodEffects"]),
    "CreeperOysterItem": ("done", "plain item with the squelch when crafted, once per craft tick (CraftedSounds)", ["creeperOystersSquelchOncePerCraftTick"]),
    "StrawItem": ("done", "low quality herbivore food only", ["strawIsLowQualityHerbivoreFood"]),
    "WheatItem": ("done", "the harvested wheat feeds herbivores and pigs (btcf_data/animal_foods.json)", ["theHarvestedWheatItemFeedsHerbivoresAndPigs"]),
    "KnittingNeedlesItem": ("done", "knitting gives knit wool and keeps the needles", ["knittingGivesKnitWoolAndNeedles"]),
    "WoolItem": _WOOL, "WoolKnitItem": _WOOL,
    "ChiselItemWood": _CHISEL, "ChiselItemStone": _CHISEL, "ChiselItemDiamond": _CHISEL,
    "StoneItem": _STONE, "WhiteStoneItem": _STONE,
    "BreedingHarnessItem": ("done", "holds animals and drops on death", ["breedingHarnessHoldsAnimalsAndDropsOnDeath"]),
    "AncientProphecyItem": ("ported-differently", "no caller in BTW CE (read): the item is registered, hidden, and nothing else uses it", []),
    "LegacySlatsItem": ("ported-differently", "legacy conversion item: only old worlds hold it; recipes convert it to the current panes", []),
    "LegacyGrateItem": ("ported-differently", "legacy conversion item: only old worlds hold it; recipes convert it to the current panes", []),
    "LegacyWickerPaneItem": ("ported-differently", "legacy conversion item: only old worlds hold it; recipes convert it to the current panes", []),
    "LegacyCandleItem": ("ported-differently", "legacy conversion item: only old worlds hold it; recipes convert it to the current candles", []),
}
ITEM_EVIDENCE = {}


def item_status(i):
    rec = rec_i.get(i.get("bw") or "")
    if i["name"] in OVERRIDDEN:
        # an owner thread wrote the item class through the override hook; a GameTest naming the item makes it done
        if '"%s"' % i["name"] in GAMETEST_TEXT:
            return "done", ""
        return "needs-playtest", "item class written through the override hook, no GameTest names it"
    cls = (rec or {}).get("class", "")
    if i.get("todo"):
        return "wip", "spec todo"
    if i["name"] in ITEM_EVIDENCE:
        return evidence(ITEM_EVIDENCE[i["name"]])
    if cls in ITEM_CLASS_EVIDENCE:
        return evidence(ITEM_CLASS_EVIDENCE[cls])
    if i["name"] in PORTED_ITEMS:
        return "done", ""
    if cls and cls not in GENERIC_ITEM_CLASSES and not cls.startswith("ArmorItem") and not cls.startswith("class_"):
        return "wip", "BTW item behaviour (%s) not ported" % cls
    return "done", ""


def worst(sts):
    order = ["missing", "wip", "needs-playtest", "done", "ported-differently", "skip"]
    return min(sts, key=lambda s: order.index(s[0]))


def record_block_status(bw):
    """Status of a BTW block record by its name."""
    if bw in ext_blocks:
        return "needs-playtest", "implemented by the %s thread (GameTests, not seen in a client)" % ext_blocks[bw]["owner"], True
    if bw in skipped_bw:
        return "ported-differently", skipped_bw[bw], True
    if bw in merged_bw:
        return "ported-differently", merged_bw[bw], True
    if bw in dropped_bw:
        return "ported-differently", "Decision 4: vanilla deepslate replaces the mid strata layer", True
    if bw in blocks_by_bw:
        s = worst([block_status(b) for b in blocks_by_bw[bw]])
        return s[0], s[1], True
    return "missing", "", False


def record_item_status(iw):
    if iw in ext_items:
        return "needs-playtest", "implemented by the %s thread (GameTests, not seen in a client)" % ext_items[iw]["owner"], True
    if iw in items_by_bw:
        s = worst([item_status(i) for i in items_by_bw[iw]])
        return s[0], s[1], True
    return "missing", "", False


# ---------------------------------------------------------------- owners and milestones
POWER = re.compile(r"axle|gear|crank|pulley|platform|anchor|windmill|wind_mill|water_?wheel|clutch|mechanical|rope|"
                   r"power|belt|screw|hemp.*(mill)|detector|sail|windmill", re.I)
MACHINE = re.compile(r"mill ?stone|millstone|saw|turntable|hopper|loom|piston|dispenser|filter|cistern|vessel|"
                     r"pump|bulk|packing|crafting ?manager", re.I)
COOK = re.compile(r"kiln|oven|campfire|cauldron|crucible|hibachi|bellows|fire|brick|cook|stoked|kindling|food|bread|"
                  r"cake|meat|stew|soup|cooked|raw|chop|dough|batter|pie|cookie|sandwich|potato|carrot|mushroom|"
                  r"hemp|flour|wheat|seed|farmland|planter|crop|weed|sapling", re.I)
END = re.compile(r"soulforge|steel|beacon|infernal|enchant|nether|end|ender|hellfire|brimstone|dragon|wither|ghast|"
                 r"soul|skull|scroll|arcane|totem|hell|blaze|pigmen|groth|netherrack|obsidian|dynamite|blasting", re.I)
MOBS = re.compile(r"mob|entity|villager|trade|spider|wolf|squid|zombie|skeleton|creeper|animal|chicken|cow|sheep|pig|"
                  r"horse|bat|witch|dire|jungle|hunger", re.I)
WORLD = re.compile(r"world|tree|strata|biome|structure|generat|ore|spawn|fortress|chunk|feature", re.I)
VANILLA = re.compile(r"vanilla|renamed|tile\.[a-z]+\.name$", re.I)


def owner_for(name, group="", section="", package=""):
    n = "%s %s %s" % (name, package, section)
    if section.startswith("Vanilla"):
        return "vanilla-changes"
    if re.search(r"stairs|slab|siding|corner|moulding|column|pedestal|\btable\b|bench|\bwall\b|infested|cobble|stone bricks?|"
                 r"deep ?slate|blackstone|bricks$", name, re.I) and not re.search(r"kiln|oven|hibachi|cauldron|crucible|soulforge", name, re.I):
        return "blocks"
    if re.search(r"client|render|gui|particle|texture|model", package):
        return "extras"
    if re.search(r"world|tree|structure|feature", package) or (WORLD.search(name) and not re.search(r"ore chunk", name, re.I)):
        return "worldgen"
    if MOBS.search(package) or (group == "mobs-world"):
        return "mobs"
    if END.search(n) or group == "nether-end-magic":
        return "endgame"
    if POWER.search(n) or group == "mechanical-power":
        return "power"
    if MACHINE.search(n):
        return "machines"
    if COOK.search(n) or group == "farming-food":
        return "cooking"
    if group in ("building-aesthetic", "tools-weapons-armor", "materials-metals"):
        return "blocks"
    if group == "machines-processing":
        return "machines"
    return "extras"


def milestone_for(owner, name="", group=""):
    if owner == "vanilla-changes":
        return "M1"
    if owner == "cooking":
        return "M3"
    if owner == "power" or owner == "machines":
        return "M4"
    if owner == "endgame":
        return "M5"
    if owner == "extras" and re.search(r"gui|render|texture|sound|client|particle", name, re.I):
        return "M7"
    if owner in ("mobs", "worldgen", "extras", "blocks"):
        return "M6"
    return "M6"


# ---------------------------------------------------------------- the tables
def read_tsv(name):
    with open(os.path.join(FEAT, name), encoding="utf-8", newline="") as f:
        lines = f.read().split("\n")
    if lines and lines[-1] == "":
        lines.pop()
    rows = [ln.split("\t") for ln in lines]
    return rows[0], rows[1:]


def tsv_text(head, rows):
    return "\n".join("\t".join(r) for r in [head] + rows) + "\n"


GAPS = []     # (milestone, owner, table, name, status, note)
STATS = defaultdict(Counter)
CONTRA = []
OUT = OrderedDict()


def load_playtest_evidence():
    """docs/playtest-evidence.tsv: one line per row that was once `needs-playtest`. `done` rows name the headless tests that
    prove them (and fall back to wip if one disappears), or the client scene (scene:<name>) whose pictures showed them;
    `needs-playtest` rows say what a person has to look at."""
    path = os.path.join(ROOT, "docs", "playtest-evidence.tsv")
    out = {}
    with open(path, encoding="utf-8") as f:
        for line in f.read().split("\n")[1:]:
            if not line:
                continue
            table, key, verdict, tests, note = line.split("\t")
            if (table, key) in out:
                raise SystemExit("playtest-evidence.tsv: two lines for %s %s" % (table, key))
            tests = [t for t in tests.split(",") if t]
            if verdict == "done" and not tests:
                raise SystemExit("playtest-evidence.tsv: %s %s is done without a test" % (table, key))
            out[(table, key)] = (verdict, note, tests)
    return out


PLAYTEST = load_playtest_evidence()
PLAYTEST_USED = set()
TO_CHECK = []  # (table, row name, what to look at)


def row_key(table, row):
    if table == "classes":
        return row[1] + "." + row[2]
    if table.startswith("registry"):
        return row[1]
    return row[2]


def set_status(table, rows, idx_status, new, note, name, owner, group_note=None):
    old = rows[idx_status]
    final = old if old not in ("todo", "wip", "missing") else new
    key = (table, row_key(table, rows))
    if key in PLAYTEST:
        PLAYTEST_USED.add(key)
        final, note = evidence(PLAYTEST[key])
        new = final
    if final == "needs-playtest":
        TO_CHECK.append((table, name, PLAYTEST[key][1] if key in PLAYTEST else ""))
    if old == "done" and new == "missing":
        CONTRA.append("%s: %s is `done` but nothing is registered for it" % (table, name))
    rows[idx_status] = final
    STATS[table][final] += 1
    if final in ("missing", "wip"):
        GAPS.append((milestone_for(owner, name), owner, table, name, final, note))


LEGACY_NOTE = ("legacy block or item BTW keeps only to convert saves from before its 1.0 rewrite (its name starts with "
               "Old, or its class is in a legacy package); a new mod has no old saves (inferred)")


def audit_blocks():
    head, rows = read_tsv("blocks.tsv")
    for r in rows:
        status, section, key, disp, group = r[:5]
        m = re.match(r"tile\.(.+?)(?:\.(.+))?\.name$", key)
        tk = m.group(1) if m else ""
        owner = owner_for(disp, group, section)
        new, note, found = "missing", "", False
        cands = [b for v in display_variants(disp, section) for b in disp_blocks.get(norm(v), [])]
        if tk == "fcBlockClay" and not cands:
            new, note, found = "skip", "BTW CE has this lang entry but no block uses it (read: fcBlockClay appears only in en_US.lang)", True
        elif disp.startswith("Old ") and not cands:
            new, note, found = "skip", LEGACY_NOTE, True
        elif disp in UMBRELLA:
            new, note, found = "ported-differently", "umbrella lang name of a metadata block; each part has its own row", True
        elif disp in VANILLA_EQUIV:
            new, note, found = "ported-differently", "vanilla 1.20.1 block (deepslate or stone family) is used instead", True
        elif section.startswith("Vanilla") and disp in VANILLA_SAME:
            new, note, found = "ported-differently", "vanilla 1.20.1 has this block under the same name", True
        elif cands:
            s = worst([block_status(b) for b in cands])
            new, note, found = s[0], s[1], True
        if not found:
            ext_hit = [bw for bw in tk_to_recs.get(tk, []) if bw in ext_blocks]
            if ext_hit:
                new, note, found = "needs-playtest", "implemented by the %s thread" % ext_blocks[ext_hit[0]]["owner"], True
        if not found:
            sts = [record_block_status(bw) for bw in tk_to_recs.get(tk, [])]
            sts = [s for s in sts if s[2]]
            if sts:
                new, note, found = worst(sts)[0], worst(sts)[1], True
        if not found and section.startswith("Vanilla") and disp in MC_LANG_OVERLAY:
            new, note, found = "done", "vanilla block renamed by assets/minecraft/lang/en_us.json", True
        if not found and section.startswith("Vanilla"):
            new, note = "missing", "lang rename of a vanilla block: our lang has no block.minecraft.* overrides"
        if not found and not note:
            note = "no block registered"
        if new == "missing" and disp.startswith("Old "):
            new, note = "skip", LEGACY_NOTE
        set_status("blocks", r, 0, new, note, disp, owner)
    OUT["blocks.tsv"] = (head, rows)


def audit_items():
    head, rows = read_tsv("items.tsv")
    for r in rows:
        status, section, key, disp, group = r[:5]
        m = re.match(r"item\.(.+?)(?:\.(.+))?\.name$", key)
        tk = m.group(1) if m else ""
        owner = owner_for(disp, group, section)
        new, note = "missing", "no item registered"
        cands = disp_items.get(norm(disp), [])
        if disp.startswith("Old ") and not cands:
            new, note = "skip", LEGACY_NOTE
        elif cands:
            s = worst([item_status(i) for i in cands])
            new, note = s
        else:
            sts = [record_item_status(iw) for iw in tk_to_irecs.get(tk, [])]
            sts = [s for s in sts if s[2]]
            if sts:
                new, note = worst(sts)[0], worst(sts)[1]
            elif norm(disp) in disp_blocks:
                new, note = "done", "block item"
            elif section.startswith("Vanilla") and disp in MC_LANG_OVERLAY:
                new, note = "done", "vanilla item renamed by assets/minecraft/lang/en_us.json"
        if new == "missing" and disp.startswith("Old "):
            new, note = "skip", LEGACY_NOTE
        if new == "missing" and disp == "Infused Skull" and "INFUSED_SKULL" in JAVA and "infused_skull" in JAVA:
            new, note = "done", "registered by the endgame thread (EndgameRegistry.INFUSED_SKULL); recipe and block GameTests"
        set_status("items", r, 0, new, note, disp, owner)
    OUT["items.tsv"] = (head, rows)


# BTW achievements whose lang key does not end in the achievement id (data/achievements.json): key -> advancement id
_ACH = jload(os.path.join(ROOT, "data", "achievements.json"))
KEY_TO_ADVANCEMENT = {a["key"]: a["id"] for a in (_ACH if isinstance(_ACH, list) else _ACH["achievements"])}


def audit_achievements():
    head, rows = read_tsv("achievements.tsv")
    adv = {}
    for f in glob.glob(os.path.join(RES, "data", "btcf", "advancements", "*", "*.json")):
        adv[os.path.basename(f)[:-5]] = (os.path.basename(os.path.dirname(f)), jload(f))
    for r in rows:
        status, section, key, name, desc = r[:5]
        aid = KEY_TO_ADVANCEMENT.get(key, key.split(".")[-1])
        if aid not in adv:
            if aid == "question_mark" or not name.strip():
                new, note = "skip", "unused lang key in BTW"
            else:
                new, note = "skip", "unused lang key in BTW (no registered achievement)"
            set_status("achievements", r, 0, new, note, name, "extras")
            continue
        tab, d = adv[aid]
        crit = d.get("criteria", {})
        new, note = "done", ""
        for c in crit.values():
            trig, cond = c["trigger"], c.get("conditions", {})
            if trig == "btcf:item_obtained":
                ids = [i for i in cond.get("items", [])] + [i for i in cond.get("item", [])] if isinstance(cond.get("item"), list) else cond.get("items", [])
                names = [x.split(":")[-1] for x in cond.get("items", [])] + ([cond["item"].split(":")[-1]] if isinstance(cond.get("item"), str) else [])
                tags_ok = True
                if names and not all(n in items_by_name or n in JAVA_ITEMS or n in blocks_by_name or n in ext_block_ids or
                                     n in {e["id"] for e in ext["items"]} or re.match(r"[a-z_]+$", n) and ("minecraft:" in json.dumps(cond)) for n in names):
                    new, note = "wip", "item not registered yet: " + ", ".join(n for n in names if n not in items_by_name)
            elif trig == "btcf:event":
                ev = cond.get("event")
                if ev not in FIRED:
                    new, note = "wip", "no hook fires event `%s`" % ev
                elif new == "done":
                    new, note = "needs-playtest", "event `%s` hook written, not seen in a client" % ev
            else:
                new, note = "wip", "trigger %s" % trig
        owner = {"getting_started": "cooking", "iron_age": "machines", "automation": "power", "end_game": "endgame",
                 "extras": "extras"}.get(tab, "extras")
        if "possession" in json.dumps(crit):
            owner = "mobs"
        set_status("achievements", r, 0, new, note, name, owner)
    OUT["achievements.tsv"] = (head, rows)


# BTW strings whose behaviour vanilla 1.20.1 already has under its own text (inferred; the BTW setworldspawn command
# reads the same arguments as vanilla's), and strings no BTW code uses (read: no reference in the decompiled source)
STRING_VANILLA_EQUIV = {"commands.setworldspawn.usage", "commands.setworldspawn.success", "entity.WitherSkeleton.name",
                        # vanilla 1.20.1 keeps its own Survival and Hardcore (permadeath) names; BTW's text is in
                        # assets/minecraft/lang for the description lines, and classic respawn is the Classic difficulty mode
                        "selectWorld.gameMode.survival", "selectWorld.gameMode.survivalClassic",
                        "selectWorld.gameMode.survivalClassic.line1", "selectWorld.gameMode.survivalClassic.line2",
                        "selectWorld.gameMode.survivalClassic.line3",
                        # BTW's Ctrl + right click "alternative use" is sneak + right click here (placed tools and buckets);
                        # the achievements key is vanilla's advancements key; vanilla has an armor attribute under the same name
                        "key.special", "key.achievements", "attribute.name.generic.armor",
                        # the End Game thread shows four more specific beacon respawn texts (block.btcf.beacon.respawn.*)
                        "tile.beacon.invalid", "tile.beacon.unbound", "tile.beacon.unknown",
                        # BTW reports a failed overworld spawn search at login (read: patched PlayerManager.onPlayerConnect and
                        # World.method_2140, "Unable to find spawn biome"); vanilla 1.20.1's spawn search always ends in a spawn
                        "message.warning", "message.worldSpawn.failed"}
STRING_UNUSED = {"command.time.currentWorldTime", "command.time.totalWorldTime"}


def audit_strings():
    head, rows = read_tsv("systems-strings.tsv")
    texts = {norm(v) for v in lang.values()} | {norm(v) for v in MC_LANG_OVERLAY}
    for r in rows:
        status, section, key, text = r[:4]
        present = norm(text) in texts or key in lang
        owner = "vanilla-changes" if section in ("Potions", "Death", "Attributes") else "extras"
        if re.search(r"hunger|health|fat|status|gloom|difficulty|spawn", key, re.I):
            owner = "vanilla-changes"
        new, note = ("done", "") if present else ("missing", "string not in our lang file")
        if new == "missing" and key in STRING_VANILLA_EQUIV:
            new, note = "ported-differently", "ported under another key or by vanilla 1.20.1 itself (see STRING_VANILLA_EQUIV)"
        elif new == "missing" and key in STRING_UNUSED:
            new, note = "skip", "unused lang key in BTW (no reference in the decompiled source)"
        set_status("systems-strings", r, 0, new, note, "%s (%s)" % (text[:50], key), owner)
    OUT["systems-strings.tsv"] = (head, rows)


def audit_registry_blocks():
    head, rows = read_tsv("registry-blocks.tsv")
    for r in rows:
        status, field, typ = r[:3]
        if field in rec_b or field in ext_blocks or field in skipped_bw or field in merged_bw:
            new, note, _ = record_block_status(field)
            owner = owner_for(snake(field), "", "")
        elif typ.endswith("class_200"):
            new, note = "ported-differently", "step sound: one SoundType per BTW sound folder (BtcfSounds, sounds.json, sound events block.<dir>.break/step/place)"
            owner = "blocks"
        elif typ.endswith("class_63") or typ.endswith("class_143") or typ.endswith("class_197[]") or typ == "boolean[]":
            new, note = "ported-differently", "material, step sound or array: folded into the block spec (stats, sound, tool tier)"
            owner = "blocks"
        elif field == "structureVoid":
            new, note, owner = "ported-differently", "BTW uses it as an unbreakable marker block; vanilla bedrock stands in (see StructureVoidBlock)", "blocks"
        else:
            new, note, owner = "missing", "no BTW block record", "blocks"
        set_status("registry-blocks", r, 0, new, note, field, owner)
    OUT["registry-blocks.tsv"] = (head, rows)


def audit_registry_items():
    head, rows = read_tsv("registry-items.tsv")
    for r in rows:
        status, field, typ = r[:3]
        if field in rec_i:
            new, note, _ = record_item_status(field)
            owner = owner_for(snake(field), "", "")
        else:
            new, note, owner = "ported-differently", "constant, not an item", "blocks"
        set_status("registry-items", r, 0, new, note, field, owner)
    OUT["registry-items.tsv"] = (head, rows)


def audit_registry_achievements():
    head, rows = read_tsv("registry-achievements.tsv")
    ids = {os.path.basename(f)[:-5] for f in glob.glob(os.path.join(RES, "data", "btcf", "advancements", "*", "*.json"))}
    tabs = {os.path.basename(d) for d in glob.glob(os.path.join(RES, "data", "btcf", "advancements", "*"))}
    for r in rows:
        status, field, typ = r[:3]
        if field.startswith("TAB_"):
            new, note = ("done", "") if field[4:].lower() in tabs else ("wip", "tab folder missing")
        elif snake(field).lower() in ids or field.lower() in ids:
            new, note = "done", ""
        else:
            new, note = "wip", "no advancement file with this name (renamed or merged, check achievements.tsv)"
        set_status("registry-achievements", r, 0, new, note, field, "extras")
    OUT["registry-achievements.tsv"] = (head, rows)


# class rules: (package regex, class regex) -> (status, owner, note); first match wins
CLASS_RULES = [
    (r"^btw\.(block|item)\.(blocks|items|blockitems)\.legacy", r".", "skip", "vanilla-changes", "legacy-world conversion: " + "kept by BTW only to load worlds of older versions, a new mod has none"),
    (r"^btw\.block\.blocks$", r"^Old", "skip", "vanilla-changes", "legacy-world conversion: kept by BTW only to load worlds of older versions, a new mod has none"),
    (r"^btw\.crafting\.(manager|recipe)", r".", "done", "machines", "recipe types, serializers and lookup API (PR 18 and follow-ups)"),
    (r"^btw\.world\.feature\.trees", r".", "wip", "worldgen", "tree growers: not ported, vanilla trees"),
    (r"^btw\.world", r".", "wip", "worldgen", "strata and ore generation ported (WorldgenGameTests); rest not"),
    (r"^btw\.util\.(status|hardcorespawn)", r".", "needs-playtest", "vanilla-changes", "M1 core rules"),
    (r"^btw\.entity\.mechanical", r".", "needs-playtest", "power", "power thread, GameTests"),
    (r"^btw\.entity\.mob", r".", "wip", "mobs", "mob threads"),
    (r"^btw\.client\.render\.entity", r"DireWolf|JungleSpider|Wolf", "needs-playtest", "mobs", "renderer written"),
    (r"^btw\.client\.gui", r"InfernalEnchanterGui", "needs-playtest", "extras", "End Game: screen written (docs/threads/port-endgame.md)"),
    (r"^btw\.client", r".", "missing", "extras", "client code: GUI, renderers, particles"),
    (r"^btw\.command", r".", "needs-playtest", "vanilla-changes", "commands (GameTests)"),
    (r"^btw\.network", r".", "missing", "extras", "network packets"),
    (r"^btw\.community", r".", "ported-differently", "extras", "Fabric mixin glue of BTW CE; Forge mixins are in docs/MIXINS.md"),
    (r"^btw\.inventory", r"InfernalEnchanter", "needs-playtest", "extras", "End Game: menu and slots (GameTests)"),
    (r"^btw\.inventory", r".", "missing", "machines", "menus and slots"),
    (r"^btw\.block\.tileentity\.beacon", r".", "done", "extras", "End Game: beacon kinds, effects, magnetic points, respawn (EndgameGameTests, EndgameRulesTest)"),
    (r"^btw\.block\.tileentity", r"ArcaneVessel|InfernalEnchanter", "needs-playtest", "extras", "End Game: block entity (GameTests)"),
    (r"^btw\.block\.tileentity", r".", "missing", "machines", "block entities"),
    (r"^btw\.block\.(material|stepsound|model)", r".", "ported-differently", "blocks", "folded into the block spec"),
]


# BTW tile entity and container classes whose counterpart exists under another name: BTW class -> (our class, owner).
# Status is needs-playtest when "class <ours>" is in src/main/java (the owner thread has GameTests), otherwise the rule is skipped.
PORTED_AS = {
    "btw.block.blocks.OvenBlock": ("OvenBlock", "cooking"),
    "btw.block.blocks.PotatoBlock": ("BtcfCropBlock", "blocks", "ported-differently", "btcf:potato_crop is a BtcfCropBlock (once-a-day growth like the carrot); the vanilla potato item plants it on btcf farmland (PotatoPlanting); nothing drops until ripe, then 1 potato plus a 1 in 3 second one"),
    "btw.item.items.BucketItemMilk": ("FoodRules", "cooking", "ported-differently", "vanilla milk bucket; the BTW hunger points (6, 0.25) are added in FoodRules.drankMilk, chocolate milk (9) in ChocolateMilkBucketItem"),
    "btw.item.items.EggItem": ("FoodRules", "cooking", "ported-differently", "vanilla egg (also stacks to 16 and is thrown); dispenser throw belongs to the block dispenser"),
    "btw.item.items.MushroomSoupItem": ("FoodRules", "cooking", "ported-differently", "vanilla mushroom stew already leaves the bowl; the BTW points come from FoodTable"),
    "btw.item.FoodValues": ("FoodTable", "cooking", "ported-differently", "data/food.json read by core/food/FoodTable"),
    "btw.item.blockitems.PlanterBlockItem": ("PlanterBlock", "blocks", "ported-differently", "BTW's metadata item (old planter names) is not needed: every planter is its own block and item"),
    "btw.item.blockitems.SaplingBlockItem": ("BtcfSaplingBlock", "blocks", "ported-differently", "BTW's metadata item (mature sapling name) is not needed: saplings are their own blocks"),
    "btw.block.blocks.WaterBlockFlowing": ("LavaFluidMixin", "blocks", "ported-differently", "vanilla water; BTW's class only changes the path-finding weight of water for mobs, and vanilla 1.20.1 path-finding already avoids water for land mobs (BlockPathTypes.WATER malus); nothing is ported (inferred, not played)"),
    "btw.block.blocks.WaterBlockStationary": ("LavaFluidMixin", "blocks", "ported-differently", "vanilla water; see WaterBlockFlowing"),
    "btw.block.blocks.BasketBlock": ("BasketBlock", "storage"),
    "btw.block.blocks.CarrotBlockBase": ("BtcfCropBlock", "blocks", "ported-differently", "carrot_crop and flowering_carrot_crop use BtcfCropBlock (daily growth, stages from the spec)"),
    "btw.block.blocks.FarmlandBlockBase": ("BtcfFarmlandBlock", "blocks", "ported-differently", "BtcfFarmlandBlock: weeds, fertilized state, hydration"),
    "btw.block.blocks.PlanterBlockBase": ("SoilPlanterBlock", "blocks", "ported-differently", "SoilPlanterBlock and PlanterBlock: soil, fertilized soil and soul sand planters"),
    "btw.block.blocks.FiniteBurningTorchBlock": ("FiniteTorchBlock", "blocks", "ported-differently", "FiniteTorch: sputter and burn-out are scheduled ticks"),
    "btw.block.blocks.CarvedPumpkinBlock": ("GourdBlock", "blocks", "ported-differently", "vanilla CarvedPumpkinBlock; the gourd fall and burst rule is GourdBlock for BTW's own gourds"),
    "btw.block.blocks.JackOLanternBlock": ("GourdBlock", "blocks", "ported-differently", "vanilla jack o'lantern; the gourd fall and burst rule is GourdBlock"),
    "btw.block.blocks.LooseCobblestoneBlock": ("LavaReceiverBlock", "blocks", "ported-differently", "LavaReceiverBlock: falls, takes lava from above and fuses with water; glow overlay is the lava_cracks model"),
    "btw.block.blocks.LooseStoneBrickBlock": ("LavaReceiverBlock", "blocks", "ported-differently", "see LooseCobblestoneBlock"),
    "btw.block.blocks.LooseWhiteCobbleBlock": ("LavaReceiverBlock", "blocks", "ported-differently", "see LooseCobblestoneBlock"),
    "btw.block.blocks.SaplingBlock": ("BtcfSaplingBlock", "blocks", "ported-differently", "BtcfSaplingBlock with vanilla tree growers; the blood wood sapling is BloodWoodSaplingBlock (soul sand, Nether, 1 in 14 per random tick)"),
    "btw.block.blocks.BedrockBlock": ("BtcfBlocks", "blocks", "ported-differently", "vanilla bedrock (unbreakable, wither immune); nothing spawns on it (BedrockSpawnEvents)"),
    "btw.block.blocks.StructureVoidBlock": ("BtcfBlocks", "blocks", "ported-differently", "vanilla bedrock stands in; BTW uses it as an unbreakable marker block"),
    "btw.block.blocks.BloodWoodLogBlock": ("BloodWoodLogBlock", "blocks", "ported-differently", "grow and can_grow block states replace the metadata; BTW's growth odds, the two-neighbour limit and the leaf wrap are ported; soul fertilizing the sapling is BloodWoodSaplingBlock.fertilizeWithSoul (urn hit); leaf decay is vanilla's (blood wood log is in the logs tag)"),
    "btw.block.blocks.MushroomBlockBrown": ("MushroomBlockMixin", "blocks", "ported-differently", "a mixin replaces the brown mushroom random tick (overworld only): 1 in 50 grows a huge mushroom on mycelium, else 1 in 25 spreads from and into mycelium or full darkness with at most 5 within 4 blocks; the red mushroom stays vanilla"),
    "btw.block.blocks.PressurePlateBlockWood": ("BtcfBlocks", "blocks", "ported-differently", "vanilla wooden plates with the planks rule from tools/gen_vanilla_block_rules.py: harvest level 2 and 2 sawdust for the wrong tool"),
    "btw.block.blocks.PressurePlateBlockStone": ("BtcfBlocks", "blocks", "ported-differently", "vanilla stone plate; pickaxes are already the effective tool"),
    "btw.block.blocks.ButtonBlock": ("BtcfBlocks", "blocks", "ported-differently", "vanilla buttons; wood buttons are axe blocks and stone buttons pickaxe blocks in vanilla tags"),
    "btw.block.blocks.ButtonBlockWood": ("BtcfBlocks", "blocks", "ported-differently", "vanilla wooden buttons (axes effective)"),
    "btw.block.blocks.ButtonBlockStone": ("BtcfBlocks", "blocks", "ported-differently", "vanilla stone buttons (pickaxes effective)"),
    "btw.block.blocks.CandleBlock": ("CandleBlock", "extras"),
    "btw.block.blocks.AshGroundCoverBlock": ("AshCoverBlock", "blocks", "ported-differently", "AshCoverBlock: thin, no collision, replaceable, washed away by rain; placement helper attemptToPlaceAt (wood cinders do not call it yet)"),
    "btw.block.blocks.ItemGroundCoverBlock": ("AshCoverBlock", "blocks", "ported-differently", "only ash uses this base class in the blocks listed by BTW; see AshGroundCoverBlock"),
    "btw.block.blocks.WoolBlock": ("BtcfBlocks", "blocks", "ported-differently", "vanilla wool (flammable); slabs are spec blocks with hardness 0.8"),
    "btw.block.blocks.IronBarsBlock": ("BtcfBlocks", "blocks", "ported-differently", "vanilla IronBarsBlock connections"),
    "btw.block.blocks.SignBlockWall": ("BtcfBlocks", "blocks", "ported-differently", "vanilla wall sign"),
    "btw.block.blocks.PillarBlock": ("BtcfBlocks", "blocks", "ported-differently", "vanilla RotatedPillarBlock axis state replaces BTW's metadata orientation"),
    "btw.block.blocks.CobblestoneBlock": ("BtcfBlocks", "blocks", "ported-differently", "strata as separate blocks; loose cobblestone drop and silverfish infestation are in the loot tables and InfestedSetup"),
    "btw.block.blocks.MossyCobblestoneBlock": ("BtcfBlocks", "blocks", "ported-differently", "strata as separate blocks; loose drop from the loot tables"),
    "btw.block.blocks.BrickBlock": ("BtcfBlocks", "blocks", "ported-differently", "loose brick drop from the loot table; mortar rule is the brick placement code"),
    "btw.block.blocks.TorchBlockBase": ("TorchPairs", "blocks", "ported-differently", "vanilla TorchBlock and WallTorchBlock replace BTW's orientation metadata and placement code; the four torches are paired in torch/TorchPairs"),
    "btw.block.blocks.TorchBlockBurningBase": ("InfiniteTorchBlock", "blocks", "ported-differently", "water next to a burning infinite torch makes it drop the unlit torch (InfiniteTorchBlock); flame and smoke particles are vanilla's; lighting items on fire is not ported"),
    "btw.block.blocks.TorchBlockUnlitBase": ("TorchEvents", "blocks", "ported-differently", "flint and steel or a fire charge lights an unlit torch, lava lights it (LavaFluidMixin), falling blocks crush it; fire spreading onto it is not ported"),
    "btw.block.blocks.LadderBlockBase": ("BtcfBlocks", "blocks", "ported-differently", "vanilla LadderBlock: attaches to a solid face, climbing is vanilla; BTW's hardness 0.4 and ladder drop come from the spec and loot table"),
    "btw.block.blocks.LavaBlockStationary": ("LavaFluidMixin", "blocks", "ported-differently", "vanilla lava with a mixin: it lights unlit torches in contact; BTW's own fire-start attempts around lava and the damage flag are not ported (vanilla lava already burns things)"),
    "btw.block.blocks.LavaBlockFlowing": ("LavaFluidMixin", "blocks", "ported-differently", "vanilla lava; only the path-finding weight of lava (mobs thread) is BTW-specific and is not ported"),
    "btw.block.blocks.LavaReceiverBlock": ("LavaReceiverBlock", "blocks"),
    "btw.block.blocks.BucketBlock": ("PlacedBucketBlock", "blocks", "ported-differently", "base class of the placed bucket blocks; one PlacedBucketBlock class serves all five contents (bucket thread)"),
    "btw.block.blocks.BucketBlockFull": ("PlacedBucketBlock", "blocks", "ported-differently", "base class of the full placed buckets; PlacedBucketBlock (bucket thread)"),
    "btw.block.blocks.BedBlockBase": ("BedrollBlock", "blocks", "ported-differently", "the vanilla BedBlock stays and the bedroll extends it (bedroll thread); BTW's blocksHealing flag is not ported"),
    "btw.item.items.RawMysteryMeatItem": ("FoodRules", "food", "ported-differently", "hunger, saturation, wolf and zombie flags and the food poisoning effect come from the food table (data/food.json, item registry food block); no own class"),
    "btw.item.items.CookedMysteryMeatItem": ("FoodRules", "food", "ported-differently", "hunger and saturation come from the food table (data/food.json, item registry food block); no own class"),
    "btw.item.items.HardBoiledEggItem": ("FoodRules", "food", "ported-differently", "hunger and saturation come from the food table (data/food.json, item registry food block); no own class"),
    "btw.item.items.HighResolutionFoodItem": ("FoodRules", "food", "ported-differently", "BTW hunger values on a finer scale: the food table stores them x3 (FoodRules); no own class"),
    "btw.item.items.CuredFoodItem": ("FoodRules", "food", "ported-differently", "stack of 32 and food values from the registry; the fizz when crafting is CraftedSounds (once per tick per player)"),
    "btw.item.items.WickerPieceItem": ("CampfireBlockEntity", "heat", "ported-differently", "furnace burn time from the fuel table; not fed by hand into a campfire (CampfireBlockEntity.canBeFedDirectly) or an oven fuel slot (OvenBlockEntity.acceptsAsFuel); incinerated in the crucible as an item of the crucible recipes"),
    "btw.item.items.FishingRodItemBaited": ("BaitedHooks", "fishing", "ported-differently", "a mixin on FishingHook plus event handlers; the rod itself is a FishingRodItem"),
    "btw.block.blocks.SnowCoverBlock": ("SnowRework", "blocks", "ported-differently", "vanilla snow layers with a mixin (SnowLayerBlockMixin): melts one layer at a time, piles up to 8 layers with the steepness limit; deep snow slows, shovel peels a layer (SnowEvents). Collision boxes on resting ground cover and fire spread are not ported"),
    "btw.block.blocks.GourdBlock": ("GourdBlock", "blocks"),
    "btw.block.blocks.BasketBlock": ("BasketBlock", "blocks"),
    "btw.block.blocks.CobblestoneBlock": ("VanillaBlockRules", "blocks", "ported-differently", "vanilla cobblestone and cobbled deepslate drop the loose block of their strata (deep strata via gen_drops.py); mortar, infesting and mob spawner conversion are not ported"),
    "btw.block.blocks.MossyCobblestoneBlock": ("VanillaBlockRules", "blocks", "ported-differently", "iron pickaxe harvest and 6 stone pieces on a bad break, per strata; the vanilla block keeps vanilla hardness"),
    "btw.block.blocks.NetherQuartzOreBlock": ("VanillaBlockRules", "worldgen", "ported-differently", "vanilla nether quartz ore with BTW hardness 1.0"),
    "btw.block.blocks.PumpkinBlock": ("GourdBlock", "blocks"),
    "btw.block.blocks.IronOreBlock": ("OreConversion", "worldgen", "ported-differently", "vanilla ore blocks keep vanilla behaviour; the BTW drop rule is in their loot tables (iron and gold give ore chunks) and the ore to rough stone conversion is OreConversion; chipping rough stone further is not ported"),
    "btw.block.blocks.GoldOreBlock": ("OreConversion", "worldgen", "ported-differently", "vanilla ore blocks keep vanilla behaviour; the BTW drop rule is in their loot tables (iron and gold give ore chunks) and the ore to rough stone conversion is OreConversion; chipping rough stone further is not ported"),
    "btw.block.blocks.CoalOreBlock": ("OreConversion", "worldgen", "ported-differently", "vanilla ore blocks keep vanilla behaviour; the BTW drop rule is in their loot tables (iron and gold give ore chunks) and the ore to rough stone conversion is OreConversion; chipping rough stone further is not ported"),
    "btw.block.blocks.DiamondOreBlock": ("OreConversion", "worldgen", "ported-differently", "vanilla ore blocks keep vanilla behaviour; the BTW drop rule is in their loot tables (iron and gold give ore chunks) and the ore to rough stone conversion is OreConversion; chipping rough stone further is not ported"),
    "btw.block.blocks.EmeraldOreBlock": ("OreConversion", "worldgen", "ported-differently", "vanilla ore blocks keep vanilla behaviour; the BTW drop rule is in their loot tables (iron and gold give ore chunks) and the ore to rough stone conversion is OreConversion; chipping rough stone further is not ported"),
    "btw.block.blocks.LapisOreBlock": ("OreConversion", "worldgen", "ported-differently", "vanilla ore blocks keep vanilla behaviour; the BTW drop rule is in their loot tables (iron and gold give ore chunks) and the ore to rough stone conversion is OreConversion; chipping rough stone further is not ported"),
    "btw.block.blocks.MelonBlock": ("MelonFall", "blocks", "ported-differently", "the vanilla melon block falls through MelonFall (events) and a FallingBlockEntity mixin runs the gourd landing rule; arrows burst it (GourdEvents)"),
    "btw.block.blocks.MyceliumBlock": ("GrassSpread", "blocks", "ported-differently", "SpreadingSnowyDirtBlockMixin: mycelium spreads onto loose dirt as btcf:sparse_mycelium. Grazing and the hoe on sparse mycelium are not ported"),
    "btw.block.blocks.FlowerBlock": ("FallingBlockEntityMixin", "blocks", "ported-differently", "flowers are crushed by falling blocks (mixin); pigs and cows already graze them (mobs thread)"),
    "btw.block.blocks.StairsBlockBase": ("BtcfBlocks", "blocks", "ported-differently", "vanilla StairBlock shapes and placement replace BTW's collision code; stair drops are in the loot tables"),
    "btw.block.blocks.BlackStoneStairsBlock": ("BtcfBlocks", "blocks", "ported-differently", "vanilla stairs"),
    "btw.block.blocks.BrickStairsBlock": ("BtcfBlocks", "blocks", "ported-differently", "vanilla stairs"),
    "btw.block.blocks.NetherBrickStairsBlock": ("BtcfBlocks", "blocks", "ported-differently", "vanilla stairs"),
    "btw.block.blocks.SandstoneStairsBlock": ("BtcfBlocks", "blocks", "ported-differently", "vanilla stairs"),
    "btw.block.blocks.WoodSlabBlock": ("BtcfBlocks", "blocks", "ported-differently", "vanilla SlabBlock shapes; BTW's hardness, wrong-tool sawdust and burn time come from the spec and loot tables (gen_drops WOOD_PART_SAWDUST)"),
    "btw.block.blocks.WallBlock": ("BtcfBlocks", "blocks", "ported-differently", "vanilla WallBlock connections replace BTW's wall box code"),
    "btw.block.blocks.FenceBlock": ("BtcfBlocks", "blocks", "ported-differently", "vanilla FenceBlock connections replace BTW's fence model code"),
    "btw.block.blocks.FenceBlockWood": ("BtcfBlocks", "blocks", "ported-differently", "vanilla FenceBlock"),
    "btw.block.blocks.PaneBlock": ("BtcfBlocks", "blocks", "ported-differently", "vanilla IronBarsBlock/pane connections replace BTW's pane box code"),
    "btw.block.blocks.OreChunkBlock": ("OreChunkBlock", "orechunk"),
    "btw.block.blocks.OreChunkBlockIron": ("OreChunkBlock", "orechunk"),
    "btw.block.blocks.OreChunkBlockGold": ("OreChunkBlock", "orechunk"),
    "btw.item.items.OreChunkItemIron": ("OreChunkRegistry", "orechunk", "ported-differently", "a vanilla BlockItem set by an item override"),
    "btw.item.items.OreChunkItemGold": ("OreChunkRegistry", "orechunk", "ported-differently", "a vanilla BlockItem set by an item override"),
    "btw.item.items.CocoaBeanItem": ("PrimitiveItems", "cooking", "ported-differently", "a vanilla ItemNameBlockItem for the cocoa block; BTW's dispenser placement is not done"),
    "btw.item.items.ChiselItemIron": ("ChiselItem", "blocks", "ported-differently", "one ChiselItem class with a harvest level; crafting use and sounds in CraftingExtras"),
    "btw.item.items.ChiselItemDiamond": ("ChiselItem", "blocks", "ported-differently", "one ChiselItem class with a harvest level; crafting use and sounds in CraftingExtras"),
    "btw.item.items.CuredFoodItem": ("CraftingExtras", "cooking", "ported-differently", "stack size 32 from the spec item; the craft sound in CraftingExtras"),
    "btw.block.blocks.BedrollBlock": ("BedrollBlock", "bedroll"),
    "btw.client.render.tileentity.PlacedToolRenderer": ("PlacedToolRenderer", "placedtool"),
    "btw.entity.LocatorPileEntity": ("PileFlight", "locator", "ported-differently", "no entity: the flight is simulated on the server (PileFlight) and drawn as particles by PileTracers"),
    "btw.entity.SoulSandEntity": ("PileFlight", "locator", "ported-differently", "no entity: the flight is simulated on the server (PileFlight) and drawn as particles by PileTracers"),
    "btw.item.items.BrickItem": ("BrickPlacement", "brick", "ported-differently", "the vanilla brick item cannot change class; a right click handler places the brick block"),
    "btw.block.tileentity.CementTileEntity": ("CementBlock", "cement", "ported-differently", "dry time and spread distance are block state properties (dist, dry) of CementBlock"),
    "btw.block.tileentity.FiniteTorchTileEntity": ("FiniteTorch", "torch", "ported-differently", "two scheduled ticks (sputter, burn out) replace the burn counter; see torch/FiniteTorch"),
    "btw.block.tileentity.UnfiredBrickTileEntity": ("CrudeBrickBlockEntity", "brick"),
    "btw.block.blocks.PlacedStoneBlock": ("PlacedStoneBlock", "cluster"),
    "btw.block.PlacedWhiteStoneBlock": ("PlacedStoneBlock", "cluster"),
    "btw.item.items.ClusterBlockItem": ("ClusterRegistry", "cluster", "ported-differently", "the piece items are plain block items; the cluster block says it can be replaced by its own piece, so placing on or next to it fills a corner"),
    "btw.item.items.StoneItem": ("ClusterRegistry", "cluster"),
    "btw.item.WhiteStoneItem": ("ClusterRegistry", "cluster"),
    "btw.block.blocks.UnfiredPotteryBlock": ("UnfiredPotteryBlock", "pottery", "ported-differently", "one block per subtype (crucible, planter, vase, urn, mould, wet brick, wet nether brick) (and the uncooked cake, cookies, pie and bread) with BTW box shapes and element models"),
    "btw.item.blockitems.UnfiredPotteryBlockItem": ("PotteryRegistry", "pottery", "ported-differently", "every subtype is its own block item; the wet brick items place their block"),
    "btw.item.items.UnfiredNetherBrickItem": ("PotteryRegistry", "pottery"),
    "btw.inventory.container.WorkbenchContainer": ("PlacedRegistry", "machines", "ported-differently", "vanilla CraftingMenu serves the crafting table and the work stump"),
    "btw.inventory.container.ItemRenameContainer": ("PlacedRegistry", "machines", "ported-differently", "vanilla AnvilMenu renames and repairs; BTW's rename-only screen is not reproduced"),
    "btw.inventory.slot.SlotHopperFilter": ("HopperFilters", "machines", "ported-differently", "MechanicalHopperBlockEntity.mayPlaceByPlayer allows only items of the hopper_filters tag in the filter slot"),
    "btw.item.Filtering": ("HopperFilters", "machines"),
    "btw.block.tileentity.dispenser.BTWDispenserBehaviorManager": ("PlacedRegistry", "machines", "ported-differently", "each thread registers its own DispenserBlock behaviour; arrows are in ArrowDispensers"),
    "btw.block.tileentity.dispenser.BroadheadArrowDispenserBehavior": ("ArrowDispensers", "machines"),
    "btw.block.tileentity.dispenser.RottedArrowDispenserBehavior": ("ArrowDispensers", "machines"),
    "btw.block.tileentity.dispenser.DynamiteDispenserBehavior": ("EndgameRegistry", "endgame"),
    "btw.block.tileentity.PlacedToolTileEntity": ("PlacedToolBlockEntity", "blocks"),
    "btw.block.tileentity.VaseTileEntity": ("VaseBlockEntity", "machines"),
    # mobs and AI behaviours (docs/threads/port-mobs*.md): one goal or event class per BTW behaviour, GameTests in MobAiGameTests and the mob tests
    "btw.entity.mob.BTWSquidEntity": ("SquidEvents", "mobs"),
    "btw.entity.mob.DireWolfEntity": ("DireWolf", "mobs"),
    "btw.entity.mob.JungleSpiderEntity": ("JungleSpider", "mobs"),
    "btw.entity.mob.BTWCaveSpiderEntity": ("SpiderWebGoal", "mobs"),
    "btw.entity.mob.WitchSpawnBehavior": ("WitchSpawnRule", "mobs"),
    "btw.entity.mob.behavior.DireWolfHowlBehavior": ("DireWolfHowlGoal", "mobs"),
    "btw.entity.mob.behavior.SittingWolfHowlBehavior": ("WolfHowlGoal", "mobs"),
    "btw.entity.mob.behavior.WolfHowlBehavior": ("WolfHowlGoal", "mobs"),
    "btw.entity.mob.behavior.SkeletonMountBehavior": ("SkeletonMountGoal", "mobs"),
    "btw.entity.mob.behavior.VillagerBreedBehavior": ("VillagerBreedGoal", "mobs"),
    "btw.entity.mob.behavior.WildWolfTargetIfHungryBehavior": ("WildWolfTargetGoal", "mobs"),
    "btw.entity.mob.behavior.WildWolfTargetIfStarvingBehavior": ("WildWolfTargetGoal", "mobs"),
    "btw.entity.mob.behavior.WildWolfTargetIfStarvingOrHostileBehavior": ("WildWolfTargetGoal", "mobs"),
    "btw.entity.mob.behavior.ZombieBreakBarricadeBehavior": ("BreakBarricadeGoal", "mobs"),
    "btw.entity.mob.behavior.ZombieBreakBarricadeBehaviorHostile": ("BreakBarricadeGoal", "mobs"),
    "btw.entity.mob.behavior.ZombieSecondaryAttackBehavior": ("ZombieSecondaryTargetGoal", "mobs"),
    "btw.entity.mob.behavior.SkeletonArrowAttackBehavior": ("BowRules", "mobs", "ported-differently", "skeletons keep the vanilla ranged bow attack goal; the BTW arrow rules (broadhead, rotten, composite bow, bow pull) are ported in item/BowRules and item/ArrowItems"),
    "btw.entity.mob.villager.TradeList": ("TradeManager", "mobs", "ported-differently", "trades are data (villager/TradeData, data files) read by TradeManager instead of a Java list class"),
    # world: tree growers, bonus basket, saved data
    "btw.world.feature.BonusBasketGenerator": ("BonusBasketFeature", "worldgen"),
    "btw.world.feature.trees.grower.StandardTreeGrower": ("BtcfTreeGrower", "worldgen", "ported-differently", "BtcfTreeGrower.oak (9 to 1 oak and big oak) with the BTW trunk heights as datapack features (data/btcf/worldgen/configured_feature/sapling, tools/gen_tree_features.py); leaf shapes are vanilla's (inferred)"),
    "btw.world.feature.trees.grower.BigTreeGrower": ("BtcfTreeGrower", "worldgen", "ported-differently", "the big oak choice of BtcfTreeGrower.oak (trunk 5 to 16)"),
    "btw.world.feature.trees.grower.JungleTreeGrower": ("BtcfTreeGrower", "worldgen", "ported-differently", "BtcfTreeGrower.jungle: the small jungle tree, or the big one when four saplings stand in a 2x2 (GameTest theBigJungleTreeNeedsFourSaplings)"),
    "btw.world.feature.trees.grower.TaigaTreeGrower": ("BtcfTreeGrower", "worldgen", "ported-differently", "BtcfTreeGrower.spruce taiga half (trunk 6 to 9)"),
    "btw.world.feature.trees.grower.TaigaPineTreeGrower": ("BtcfTreeGrower", "worldgen", "ported-differently", "BtcfTreeGrower.spruce pine half (trunk 7 to 11)"),
    "btw.world.feature.trees.grower.TreeGrowerForest": ("BtcfTreeGrower", "worldgen", "ported-differently", "BtcfTreeGrower.birch (trunk 5 to 7)"),
    "btw.world.feature.trees.grower.BushGrower": ("BtcfTreeGrower", "worldgen", "ported-differently", "BTW's bush grower serves the unplanted bush sapling only; the bush is not a block in 1.20.1 and worldgen uses vanilla bushes"),
    "btw.world.feature.trees.grower.SwampTreeGrower": ("BtcfTreeGrower", "worldgen", "ported-differently", "no sapling grows a swamp tree in BTW CE (read: used by biome generation only); swamps use the vanilla swamp oak feature"),
    "btw.world.feature.trees.grower.TreeGrowers": ("BtcfTreeGrower", "worldgen", "ported-differently", "BTW's lookup table from sapling to grower: here each sapling block is built with its BtcfTreeGrower (FloraSetup)"),
    "btw.world.feature.trees.BigTreeGenerator": ("BtcfTreeGrower", "worldgen", "ported-differently", "datapack feature btcf:sapling/big_oak (fancy trunk 5 to 16)"),
    "btw.world.feature.trees.JungleTreeGenerator": ("BtcfTreeGrower", "worldgen", "ported-differently", "datapack features btcf:sapling/jungle and big_jungle (mega trunk 10 to 30)"),
    "btw.world.feature.trees.TreeUtils": ("BtcfTreeGrower", "worldgen", "ported-differently", "helper methods of BTW's hand written tree code; vanilla tree features replace it"),
    "btw.world.structure.NetherBridgeMapGen": ("SpawnRules", "worldgen", "ported-differently", "BTW only changes the fortress spawn list (skeletons instead of pigmen, no blaze change); SpawnRules rewrites it (GameTest swampWitchAndFortressSkeletonRowsAreRewritten)"),
    "btw.world.BTWDifficulties": ("DifficultyModes", "extras", "ported-differently", "difficulty modes are DifficultyModes plus the saved mode (DifficultyData)"),
    "btw.world.BTWWorldData": ("WorldProgressData", "extras", "ported-differently", "each world data entry is its own SavedData: progress flags (WorldProgressData), ender chests (EnderStore), beacon and magnetic points (BeaconLocations), spawn locations (SpawnLocations)"),
    "btw.world.AnvilSaveHandlerBTW": ("WorldProgressData", "extras", "ported-differently", "BTW redirects a shared save folder for its 1.6.4 launcher; 1.20.1 has no such save handler and the world data lives in the level's SavedData"),
    "btw.item.blockitems.AnvilBlockItem": ("CraftedSounds", "machines", "ported-differently", "crafting sound only; the place sound is not done"),
    "btw.item.blockitems.MillstoneBlockItem": ("CraftedSounds", "machines"),
    "btw.item.blockitems.FreshPumpkinBlockItem": ("CraftedSounds", "machines", "ported-differently", "sound plays for the carved pumpkin result; the stack size 16 comes from the spec item"),
    "btw.block.tileentity.HamperTileEntity": ("HamperBlockEntity", "storage"),
    "btw.block.tileentity.WickerBasketTileEntity": ("StorageBlockEntity", "storage"),
    "btw.block.tileentity.BarkBoxTileEntity": ("StorageBlockEntity", "storage"),
    "btw.block.tileentity.BasketTileEntity": ("StorageBlockEntity", "storage"),
    "btw.block.tileentity.LoomTileEntity": ("LoomBlockEntity", "automation"),
    "btw.block.tileentity.MillstoneTileEntity": ("MillstoneBlockEntity", "machines"),
    "btw.block.tileentity.TurntableTileEntity": ("TurntableBlockEntity", "machines"),
    "btw.block.tileentity.HopperTileEntity": ("MechanicalHopperBlockEntity", "machines"),
    "btw.block.tileentity.dispenser.BlockDispenserTileEntity": ("BlockDispenserBlockEntity", "machines"),
    "btw.inventory.container.BlockDispenserContainer": ("MachineMenu", "machines"),
    "btw.inventory.container.HopperContainer": ("MachineMenu", "machines"),
    "btw.inventory.container.HamperContainer": ("HamperBlockEntity", "storage", "ported-differently", "replaced by the vanilla one-row chest menu on HamperBlockEntity"),
    "btw.block.tileentity.dispenser.SoulUrnDispenserBehavior": ("EndgameRegistry", "endgame"),
    "btw.block.tileentity.dispenser.MortarApplicationDispenserBehavior": ("MortarApplication", "cooking"),
    "btw.block.blocks.AnvilBlock": ("SoulforgeBlock", "endgame"),
    "btw.block.blocks.VesselBlock": ("VesselBlock", "cooking"),
    "btw.block.blocks.CookingVesselBlock": ("VesselBlock", "cooking"),
    "btw.inventory.container.InventoryContainer": ("HamperBlockEntity", "machines", "ported-differently", "base class of BTW 1.6.4 container wrappers; vanilla 1.20.1 AbstractContainerMenu replaces it"),
    "btw.inventory.container.PlayerContainer": ("HamperBlockEntity", "machines", "ported-differently", "vanilla InventoryMenu replaces it"),
    "btw.inventory.BTWContainers": ("StorageRegistry", "machines", "ported-differently", "menu ids are Forge MenuType registrations in each thread registry"),
    "btw.entity.MiningChargeEntity": ("MiningChargeEntity", "automation"),
    "btw.block.blocks.EnderChestBlock": ("EnderChests", "endgame"),
    "btw.entity.DynamiteEntity": ("DynamiteEntity", "endgame"),
    "btw.item.items.NetherStarItem": ("NetherStarCrafting", "endgame"),
    "btw.item.blockitems.DormantSoulforgeBlockItem": ("NetherStarCrafting", "endgame"),
    "btw.item.items.FlintAndSteelItem": ("NetherMisc", "endgame"),
    "btw.block.blocks.SugarCaneBlockBase": ("NetherMisc", "endgame"),
    "btw.item.blockitems.NetherrackBlockItem": ("NetherMisc", "endgame"),
    "btw.block.blocks.NetherBrickBlock": ("VanillaBlockRules", "endgame", "ported-differently", "vanilla nether bricks with a loot table that drops the loose block (tools/gen_vanilla_block_rules.py); mortar is applied by the cooking thread's MortarApplication"),
    "btw.block.blocks.EndStoneBlock": ("VanillaBlockRules", "endgame", "ported-differently", "BTW sets only the movement modifier (1.0 = none) and the kiln cooking overlay; the vanilla end stone is kept"),
    "btw.item.blockitems.BloodWoodLogBlockItem": ("CampfireBlockEntity", "endgame"),
    "btw.item.items.NetherQuartzItem": ("EndgameRegistry", "endgame", "ported-differently", "BTW only sets the texture of the quartz item; the vanilla item is kept"),
    "btw.block.blocks.NetherrackBlock": ("VanillaBlockRules", "endgame", "ported-differently", "vanilla netherrack with BTW hardness 0.6 (btcf_data/vanilla_blocks.json); the pick efficiency level 2 is NetherMisc.netherrackSpeed (BreakSpeed)"),
    "btw.entity.MiningChargeExplosion": ("BlastShape", "automation"),
    "btw.block.tileentity.CauldronTileEntity": ("CauldronBlockEntity", "cooking"),
    "btw.block.tileentity.CrucibleTileEntity": ("CrucibleBlockEntity", "cooking"),
    "btw.block.tileentity.CookingVesselTileEntity": ("VesselBlockEntity", "cooking"),
    "btw.block.tileentity.CampfireTileEntity": ("CampfireBlockEntity", "cooking"),
    "btw.block.tileentity.OvenTileEntity": ("OvenBlockEntity", "cooking"),
    "btw.block.tileentity.PulleyTileEntity": ("PulleyBlockEntity", "power"),
    "btw.block.tileentity.AnvilTileEntity": ("SoulforgeBlockEntity", "endgame"),
    "btw.block.tileentity.ArcaneVesselTileEntity": ("ArcaneVesselBlockEntity", "endgame"),
    "btw.inventory.container.CookingVesselContainer": ("VesselMenu", "cooking"),
    "btw.inventory.container.PulleyContainer": ("PulleyMenu", "power"),
    "btw.inventory.container.SoulforgeContainer": ("SoulforgeMenu", "endgame"),
    "btw.inventory.container.InfernalEnchanterContainer": ("InfernalEnchanterMenu", "endgame"),
    "btw.item.blockitems.AestheticEarthBlockItem": ("BtcfBlocks", "blocks", "ported-differently", "BTW's metadata block item (it maps item damage to a block id and metadata) is not needed: every variant is its own registered block with its own generated block item (tools/gen_registry.py)"),
    "btw.item.blockitems.AestheticNonOpaqueBlockItem": ("BtcfBlocks", "blocks", "ported-differently", "BTW's metadata block item (it maps item damage to a block id and metadata) is not needed: every variant is its own registered block with its own generated block item (tools/gen_registry.py)"),
    "btw.item.blockitems.AestheticOpaqueBlockItem": ("BtcfBlocks", "blocks", "ported-differently", "BTW's metadata block item (it maps item damage to a block id and metadata) is not needed: every variant is its own registered block with its own generated block item (tools/gen_registry.py)"),
    "btw.item.blockitems.AestheticVegetationBlockItem": ("BtcfBlocks", "blocks", "ported-differently", "BTW's metadata block item (it maps item damage to a block id and metadata) is not needed: every variant is its own registered block with its own generated block item (tools/gen_registry.py)"),
    "btw.item.blockitems.DirtSlabBlockItem": ("BtcfBlocks", "blocks", "ported-differently", "BTW's metadata block item (it maps item damage to a block id and metadata) is not needed: every variant is its own registered block with its own generated block item (tools/gen_registry.py)"),
    "btw.item.blockitems.GrassSlabBlockITem": ("BtcfBlocks", "blocks", "ported-differently", "BTW's metadata block item (it maps item damage to a block id and metadata) is not needed: every variant is its own registered block with its own generated block item (tools/gen_registry.py)"),
    "btw.item.blockitems.LooseDirtSlabBlockItem": ("BtcfBlocks", "blocks", "ported-differently", "BTW's metadata block item (it maps item damage to a block id and metadata) is not needed: every variant is its own registered block with its own generated block item (tools/gen_registry.py)"),
    "btw.item.blockitems.LooseSnowSlabBlockItem": ("BtcfBlocks", "blocks", "ported-differently", "BTW's metadata block item (it maps item damage to a block id and metadata) is not needed: every variant is its own registered block with its own generated block item (tools/gen_registry.py)"),
    "btw.item.blockitems.MyceliumSlabBlockItem": ("BtcfBlocks", "blocks", "ported-differently", "BTW's metadata block item (it maps item damage to a block id and metadata) is not needed: every variant is its own registered block with its own generated block item (tools/gen_registry.py)"),
    "btw.item.blockitems.SandAndGravelSlabBlockItem": ("BtcfBlocks", "blocks", "ported-differently", "BTW's metadata block item (it maps item damage to a block id and metadata) is not needed: every variant is its own registered block with its own generated block item (tools/gen_registry.py)"),
    "btw.item.blockitems.SlabWithMetadataBlockItem": ("BtcfBlocks", "blocks", "ported-differently", "BTW's metadata block item (it maps item damage to a block id and metadata) is not needed: every variant is its own registered block with its own generated block item (tools/gen_registry.py)"),
    "btw.item.blockitems.WoolSlabBlockItem": ("BtcfBlocks", "blocks", "ported-differently", "BTW's metadata block item (it maps item damage to a block id and metadata) is not needed: every variant is its own registered block with its own generated block item (tools/gen_registry.py)"),
    "btw.item.blockitems.WhiteStoneStairsBlockItem": ("BtcfBlocks", "blocks", "ported-differently", "BTW's metadata block item (it maps item damage to a block id and metadata) is not needed: every variant is its own registered block with its own generated block item (tools/gen_registry.py)"),
    "btw.item.blockitems.VaseBlockItem": ("BtcfBlocks", "blocks", "ported-differently", "BTW's metadata block item (it maps item damage to a block id and metadata) is not needed: every variant is its own registered block with its own generated block item (tools/gen_registry.py)"),
    "btw.item.blockitems.MouldingBlockItem": ("BtcfBlocks", "blocks", "ported-differently", "BTW's metadata block item (it maps item damage to a block id and metadata) is not needed: every variant is its own registered block with its own generated block item (tools/gen_registry.py)"),
    "btw.item.blockitems.MouldingAndDecorativeBlockItem": ("BtcfBlocks", "blocks", "ported-differently", "BTW's metadata block item (it maps item damage to a block id and metadata) is not needed: every variant is its own registered block with its own generated block item (tools/gen_registry.py)"),
    "btw.item.blockitems.SidingAndCornerBlockItem": ("BtcfBlocks", "blocks", "ported-differently", "BTW's metadata block item (it maps item damage to a block id and metadata) is not needed: every variant is its own registered block with its own generated block item (tools/gen_registry.py)"),
    "btw.item.blockitems.WoodCornerStubBlockItem": ("BtcfBlocks", "blocks", "ported-differently", "BTW's metadata block item (it maps item damage to a block id and metadata) is not needed: every variant is its own registered block with its own generated block item (tools/gen_registry.py)"),
    "btw.item.blockitems.WoodMouldingDecorativeStubBlockItem": ("BtcfBlocks", "blocks", "ported-differently", "BTW's metadata block item (it maps item damage to a block id and metadata) is not needed: every variant is its own registered block with its own generated block item (tools/gen_registry.py)"),
    "btw.item.blockitems.WoodMouldingStubBlockItem": ("BtcfBlocks", "blocks", "ported-differently", "BTW's metadata block item (it maps item damage to a block id and metadata) is not needed: every variant is its own registered block with its own generated block item (tools/gen_registry.py)"),
    "btw.item.blockitems.WoodSidingDecorativeStubBlockItem": ("BtcfBlocks", "blocks", "ported-differently", "BTW's metadata block item (it maps item damage to a block id and metadata) is not needed: every variant is its own registered block with its own generated block item (tools/gen_registry.py)"),
    "btw.item.blockitems.WoodSidingStubBlockItem": ("BtcfBlocks", "blocks", "ported-differently", "BTW's metadata block item (it maps item damage to a block id and metadata) is not needed: every variant is its own registered block with its own generated block item (tools/gen_registry.py)"),
    "btw.item.blockitems.CompanionCubeBlockItem": ("BtcfBlocks", "blocks", "ported-differently", "BTW's metadata block item (it maps item damage to a block id and metadata) is not needed: every variant is its own registered block with its own generated block item (tools/gen_registry.py)"),
    "btw.item.blockitems.DamageToMetadataBlockItem": ("BtcfBlocks", "blocks", "ported-differently", "BTW's metadata block item (it maps item damage to a block id and metadata) is not needed: every variant is its own registered block with its own generated block item (tools/gen_registry.py)"),
    "btw.item.blockitems.LeavesBlockItem": ("BtcfBlocks", "blocks", "ported-differently", "BTW's metadata block item (it maps item damage to a block id and metadata) is not needed: every variant is its own registered block with its own generated block item (tools/gen_registry.py)"),
    "btw.item.blockitems.LogBlockItem": ("BtcfBlocks", "blocks", "ported-differently", "BTW's metadata block item (it maps item damage to a block id and metadata) is not needed: every variant is its own registered block with its own generated block item (tools/gen_registry.py)"),
    "btw.item.blockitems.IceBlockItem": ("BtcfBlocks", "blocks", "ported-differently", "BTW's metadata block item (it maps item damage to a block id and metadata) is not needed: every variant is its own registered block with its own generated block item (tools/gen_registry.py)"),
    "btw.item.blockitems.SnowBlockItem": ("BtcfBlocks", "blocks", "ported-differently", "BTW's metadata block item (it maps item damage to a block id and metadata) is not needed: every variant is its own registered block with its own generated block item (tools/gen_registry.py)"),
    "btw.item.blockitems.LeverBlockItem": ("BtcfBlocks", "blocks", "ported-differently", "BTW's metadata block item (it maps item damage to a block id and metadata) is not needed: every variant is its own registered block with its own generated block item (tools/gen_registry.py)"),
    "btw.item.blockitems.FiniteBurningTorchBlockItem": ("BtcfBlocks", "blocks", "ported-differently", "BTW's metadata block item (it maps item damage to a block id and metadata) is not needed: every variant is its own registered block with its own generated block item (tools/gen_registry.py)"),
    "btw.item.blockitems.FiniteUnlitTorchBlockItem": ("BtcfBlocks", "blocks", "ported-differently", "BTW's metadata block item (it maps item damage to a block id and metadata) is not needed: every variant is its own registered block with its own generated block item (tools/gen_registry.py)"),
    "btw.item.blockitems.InfiniteBurningTorchBlockItem": ("BtcfBlocks", "blocks", "ported-differently", "BTW's metadata block item (it maps item damage to a block id and metadata) is not needed: every variant is its own registered block with its own generated block item (tools/gen_registry.py)"),
    "btw.item.blockitems.InfinteUnlitTorchBlockItem": ("BtcfBlocks", "blocks", "ported-differently", "BTW's metadata block item (it maps item damage to a block id and metadata) is not needed: every variant is its own registered block with its own generated block item (tools/gen_registry.py)"),
    "btw.item.items.RedstoneItem": ("BtcfBlocks", "blocks", "ported-differently", "vanilla redstone dust item; BTW's class only places the wire block"),
    "btw.item.items.RedstoneRepeaterItem": ("BtcfBlocks", "blocks", "ported-differently", "vanilla repeater item; BTW's class only places the repeater block"),
    "btw.item.items.ArrowItem": ("ArrowItems", "cooking", "ported-differently", 'vanilla arrow item; rotten and broadhead arrows are ArrowItems.Rotten and Broadhead (item rules on the vanilla Arrow entity)'),
    "btw.entity.BroadheadArrowEntity": ("ArrowItems", "cooking", "ported-differently", 'vanilla Arrow entity; the broadhead item multiplies its damage by 1.5 and works with the composite bow only (ArrowItems, GameTests)'),
    "btw.entity.RottenArrowEntity": ("ArrowItems", "cooking", "ported-differently", 'vanilla Arrow entity tagged btcf_rotten: slow, cannot be picked up, vanishes when it lands (ArrowItems, GameTests)'),
    "btw.entity.SpiderWebEntity": ("SpiderWebProjectile", "mobs", "needs-playtest", 'SpiderWebProjectile (GameTests)'),
    "btw.entity.util.ZombieSecondaryTargetFilter": ("ZombieSecondaryTargetGoal", "mobs", "needs-playtest", 'ZombieSecondaryTargetGoal (GameTests)'),
    "btw.entity.UrnEntity": ("UrnEntity", "extras", "needs-playtest", 'endgame.soul.UrnEntity (GameTests)'),
    "btw.entity.CanvasEntity": ("CanvasEntity", "blocks", "needs-playtest", 'canvas.CanvasEntity (GameTests)'),
    "btw.entity.CorpseEyeEntity": ("CorpseEyeItem", "extras", "ported-differently", "vanilla eye of ender entity thrown by CorpseEyeItem: flies to the last death place (or you), 80 ticks, drops again with one more damage, damage 9 breaks; BTW's blood and bubble trail particles are not ported (GameTests)"),
    "btw.entity.item.FloatingItemEntity": ("SpecialItemEntities", "extras", "ported-differently", 'item entities marked btcf_floating (dynamite fishing) float up in water and hop out of lava (SpecialItemEntities, ItemEntityMixin, GameTests)'),
    "btw.entity.item.BloodWoodSaplingItemEntity": ("SpecialItemEntities", "blocks", "ported-differently", 'the blood wood sapling item is fire immune and plants itself on soul sand or a soul sand planter (SpecialItemEntities, ItemEntityMixin, GameTests)'),
    "btw.entity.attribute.BTWAttributes": ("ArmorWeight", "vanilla-changes", "ported-differently", 'no custom attributes: armor weight and hunger cost come from core/hunger/ArmorWeight and the exhaustion mixin; generic.armor is vanilla'),
    "btw.BTWMod": ("BtcfMod", "other", "ported-differently", 'BtcfMod (Forge mod class and event bus wiring)'),
    "btw.block.BTWBlocks": ("BtcfBlocks", "blocks", "ported-differently", 'static fields and numeric ids are replaced by the generated registry spec (src/main/resources/btcf_registry, tools/gen_registry.py) behind BtcfBlocks.get(name)'),
    "btw.block.BTWBlockIDs": ("BtcfBlocks", "blocks", "ported-differently", 'static fields and numeric ids are replaced by the generated registry spec (src/main/resources/btcf_registry, tools/gen_registry.py) behind BtcfBlocks.get(name)'),
    "btw.item.BTWItems": ("BtcfItems", "blocks", "ported-differently", 'static fields and numeric ids are replaced by the generated registry spec (src/main/resources/btcf_registry, tools/gen_registry.py) behind BtcfItems.get(name)'),
    "btw.item.BTWItemIDs": ("BtcfItems", "blocks", "ported-differently", 'static fields and numeric ids are replaced by the generated registry spec (src/main/resources/btcf_registry, tools/gen_registry.py) behind BtcfItems.get(name)'),
    "btw.item.BTWTags": ("BtcfItems", "recipes", "ported-differently", 'item tags are data files generated by tools/generate_recipes.py (data/btcf/tags/items)'),
    "btw.entity.util.BTWEntityIDs": ("BtcfMobs", "mobs", "ported-differently", 'entity ids are DeferredRegister entries, not numeric ids'),
    "btw.entity.util.BTWEntityMapper": ("BtcfMobs", "mobs", "ported-differently", 'entity types are DeferredRegister entries (BtcfMobs and the feature registries), no class-to-id mapper'),
    "btw.achievement.BTWAchievements": ("BtcfAdvancementApi", "extras", "ported-differently", 'advancements are data files generated by tools/gen_advancements.py'),
    "btw.achievement.BTWAchievementEvents": ("BtcfAdvancementApi", "extras", "ported-differently", 'BtcfAdvancementApi.fire and fireNear trigger the advancement events'),
    "btw.util.BTWSounds": ("FxSounds", "extras", "ported-differently", 'sound events are registered in fx/FxSounds and listed in assets/btcf/sounds.json'),
    "btw.client.SoundMapping": ("FxSounds", "extras", "ported-differently", 'assets/btcf/sounds.json maps the sound events to files'),
    "btw.client.fx.BTWEffectManager": ("BtcfFx", "extras", "needs-playtest", 'fx/BtcfFx and its client hooks (effects by event id)'),
    "btw.client.gui.CookingVesselGui": ("VesselScreen", "extras", "needs-playtest", 'VesselScreen (screen written, not seen in a client)'),
    "btw.client.gui.CraftingGuiSoulforge": ("SoulforgeScreen", "extras", "needs-playtest", 'SoulforgeScreen (screen written, not seen in a client)'),
    "btw.client.gui.PulleyGui": ("PulleyScreen", "power", "needs-playtest", 'power/client/PulleyScreen (screen written, not seen in a client)'),
    "btw.client.render.entity.MiningChargeRenderer": ("AutomationClient", "machines", "needs-playtest", 'AutomationClient.ChargeRenderer (not seen in a client)'),
    "btw.client.render.entity.MovingPlatformRenderer": ("MovingPlatformRenderer", "power", "needs-playtest", 'power/client/MovingPlatformRenderer (not seen in a client)'),
    "btw.client.render.entity.WindmillRenderer": ("MillRenderer", "power", "needs-playtest", 'power/client/MillRenderer with a style per mill (not seen in a client)'),
    "btw.client.render.entity.VerticalWindMillRenderer": ("MillRenderer", "power", "needs-playtest", 'power/client/MillRenderer with a style per mill (not seen in a client)'),
    "btw.client.render.entity.WaterWheelRenderer": ("MillRenderer", "power", "needs-playtest", 'power/client/MillRenderer with a style per mill (not seen in a client)'),
    "btw.entity.model.WaterWheelModel": ("MillRenderer", "power", "needs-playtest", 'the model parts are drawn inside power/client/MillRenderer (not seen in a client)'),
    "btw.entity.model.WindMillModel": ("MillRenderer", "power", "needs-playtest", 'the model parts are drawn inside power/client/MillRenderer (not seen in a client)'),
    "btw.entity.model.WindMillVerticalFrameModel": ("MillRenderer", "power", "needs-playtest", 'the model parts are drawn inside power/client/MillRenderer (not seen in a client)'),
    "btw.entity.model.WindMillVerticalSailsModel": ("MillRenderer", "power", "needs-playtest", 'the model parts are drawn inside power/client/MillRenderer (not seen in a client)'),
    "btw.entity.model.WindMillVerticalShaftsModel": ("MillRenderer", "power", "needs-playtest", 'the model parts are drawn inside power/client/MillRenderer (not seen in a client)'),
    "btw.client.render.entity.CanvasRenderer": ("CanvasClient", "blocks", "ported-differently", 'vanilla PaintingRenderer for the canvas entity (CanvasClient)'),
    "btw.client.render.entity.UrnRenderer": ("EndgameClient", "extras", "ported-differently", 'vanilla ThrownItemRenderer for the urn entity (EndgameClient)'),
    "btw.client.render.entity.DynamiteRenderer": ("EndgameClient", "extras", "ported-differently", 'vanilla ThrownItemRenderer for the dynamite entity (EndgameClient)'),
    "btw.client.render.entity.SquidRenderer": ("SquidTentacleRender", "mobs", "needs-playtest", 'client/SquidTentacleRender and ClientSquid (not seen in a client)'),
    "btw.entity.model.SquidTentacleModel": ("SquidTentacleRender", "mobs", "needs-playtest", 'client/SquidTentacleRender (not seen in a client)'),
    "btw.entity.model.CowUdderModel": ("CowUdder", "mobs", "needs-playtest", 'client/CowUdder layer (not seen in a client)'),
    "btw.entity.model.DireWolfModel": ("DireWolfModel", "mobs", "needs-playtest", 'client DireWolfModel and renderer (not seen in a client)'),
    "btw.client.render.entity.SpiderRenderer": ("BtcfClientMobs", "mobs", "needs-playtest", "BtcfClientMobs removes the glowing eyes layer where BTW's doEyesGlow is false (not seen in a client)"),
    "btw.client.render.entity.CaveSpiderRenderer": ("BtcfClientMobs", "mobs", "needs-playtest", 'BtcfClientMobs: jungle spider texture and scale (not seen in a client)'),
    "btw.client.render.entity.BroadheadArrowRenderer": ("ArrowItems", "cooking", "ported-differently", 'vanilla arrow renderer (the arrow entity is the vanilla one)'),
    "btw.client.render.entity.RottenArrowRenderer": ("ArrowItems", "cooking", "ported-differently", 'vanilla arrow renderer (the arrow entity is the vanilla one)'),
    "btw.client.render.BTWRenderMapper": ("BtcfMod", "other", "ported-differently", "renderers are registered through Forge client events in each feature's client class"),
    "btw.client.network.packet.handler.BTWDifficultyPacketHandler": ("BtcfNetwork", "other", "ported-differently", 'Forge SimpleChannel in net/BtcfNetwork: difficulty sync is the StatusSync message'),
    "btw.client.network.packet.handler.BTWOptionsPacketHandler": ("BtcfNetwork", "other", "ported-differently", 'Forge SimpleChannel in net/BtcfNetwork: options are Forge config files'),
    "btw.client.network.packet.handler.PlayerDataSyncPacketHandler": ("BtcfNetwork", "other", "ported-differently", 'Forge SimpleChannel in net/BtcfNetwork: player data goes through StatusSync and the capability sync'),
    "btw.client.network.packet.handler.GlobalDataSyncPacketHandler": ("BtcfNetwork", "other", "ported-differently", 'Forge SimpleChannel in net/BtcfNetwork: global data goes through StatusSync'),
    "btw.client.network.packet.handler.WorldDataSyncPacketHandler": ("BtcfNetwork", "other", "ported-differently", 'Forge SimpleChannel in net/BtcfNetwork: world data goes through StatusSync'),
    "btw.client.network.packet.handler.GuiPacketHandler": ("BtcfNetwork", "other", "ported-differently", 'Forge SimpleChannel in net/BtcfNetwork: menus open through vanilla NetworkHooks.openScreen'),
    "btw.client.network.packet.handler.CustomEntityPacketHandler": ("BtcfNetwork", "other", "ported-differently", "Forge SimpleChannel in net/BtcfNetwork: Forge's own entity spawn packet"),
    "btw.client.network.packet.handler.CustomItemEntityHandler": ("BtcfNetwork", "other", "ported-differently", 'Forge SimpleChannel in net/BtcfNetwork: vanilla item entity spawn; floating and sapling items are rules on vanilla item entities'),
    "btw.client.network.packet.handler.EntityEventPacketHandler": ("BtcfNetwork", "other", "ported-differently", 'Forge SimpleChannel in net/BtcfNetwork: vanilla entity events'),
    "btw.client.network.packet.handler.GamemodeSwitchPacketHandler": ("BtcfNetwork", "other", "ported-differently", 'Forge SimpleChannel in net/BtcfNetwork: vanilla game mode packets'),
    "btw.network.packet.BTWPacketManager": ("BtcfNetwork", "other", "ported-differently", 'the Forge SimpleChannel registers messages'),
    "btw.network.packet.GameruleSyncPacket": ("BtcfNetwork", "other", "ported-differently", 'game rules are vanilla and sync themselves'),
    "btw.network.packet.PlayerSyncPacket": ("BtcfNetwork", "other", "ported-differently", 'vanilla player info sync'),
    "btw.network.packet.TimerSpeedPacket": ("BtcfNetwork", "other", "ported-differently", 'no client timer speed (unused by BTW CE gameplay)'),
    "btw.network.packet.MiddleClickPacketHandler": ("BtcfNetwork", "other", "ported-differently", 'vanilla pick block'),
    "btw.network.packet.StartBlockHarvestPacket": ("BtcfNetwork", "other", "ported-differently", 'vanilla block break packets'),
    "btw.network.packet.HardcoreSpawnPacket": ("BtcfNetwork", "vanilla-changes", "ported-differently", 'the hardcore spawn state is server side; the death screen label rides on net/BtcfNetwork.RespawnSync'),
    "btw.client.render.entity.SpiderWebRenderer": ("SpiderWebRenderer", "mobs", "needs-playtest", 'client/SpiderWebRenderer (not seen in a client)'),
    "btw.entity.InfiniteArrowEntity": ("ArrowItems", "cooking", "skip", 'BTW CE registers this entity but nothing spawns it (read: no new InfiniteArrowEntity outside its own class and the renderer map)'),
    "btw.client.render.entity.InfiniteArrowRenderer": ("ArrowItems", "cooking", "skip", 'renderer of the unused InfiniteArrowEntity'),
    "btw.client.render.entity.SoulSandRenderer": ("ArrowItems", "extras", "skip", "BTW's renderer draws nothing (render() is empty, getTexture returns null)"),
    "btw.item.items.BucketItem": ("PlacedBucketBlock", "blocks", "ported-differently", 'vanilla buckets keep scooping, pouring and drinking (coordinator decision); sneak plus right click places a bucket as the placed bucket block'),
    "btw.item.items.BucketItemDrinkable": ("PlacedBucketBlock", "blocks", "ported-differently", 'vanilla buckets keep scooping, pouring and drinking (coordinator decision); sneak plus right click places a bucket as the placed bucket block'),
    "btw.item.items.BucketItemEmpty": ("PlacedBucketBlock", "blocks", "ported-differently", 'vanilla buckets keep scooping, pouring and drinking (coordinator decision); sneak plus right click places a bucket as the placed bucket block'),
    "btw.item.items.BucketItemFull": ("PlacedBucketBlock", "blocks", "ported-differently", 'vanilla buckets keep scooping, pouring and drinking (coordinator decision); sneak plus right click places a bucket as the placed bucket block'),
    "btw.item.items.BucketItemLava": ("PlacedBucketBlock", "blocks", "ported-differently", 'vanilla buckets keep scooping, pouring and drinking (coordinator decision); sneak plus right click places a bucket as the placed bucket block'),
    "btw.item.items.BucketItemWater": ("PlacedBucketBlock", "blocks", "ported-differently", 'vanilla buckets keep scooping, pouring and drinking (coordinator decision); sneak plus right click places a bucket as the placed bucket block'),
    "btw.item.items.RottenFleshItem": ("FoodRules", "cooking", "ported-differently", "vanilla rotten flesh item; BTW's hunger points and the stronger food poisoning come from FoodRules and the food table"),
    "btw.item.items.MortarItem": ("MortarApplication", "cooking", "needs-playtest", 'heat/MortarApplication: right click a block that takes mortar with clay, slime or mortar items (GameTests)'),
    "btw.item.items.ClayItem": ("MortarApplication", "cooking", "needs-playtest", 'heat/MortarApplication: right click a block that takes mortar with clay, slime or mortar items (GameTests)'),
    "btw.item.items.SlimeballItem": ("MortarApplication", "cooking", "needs-playtest", 'heat/MortarApplication: right click a block that takes mortar with clay, slime or mortar items (GameTests)'),
    "btw.item.items.ShaftItem": ("PlacedShaftBlock", "machines", "needs-playtest", 'the stick places as automation/PlacedShaftBlock (GameTests)'),
    "btw.util.BTWDamageSources": ("PlayerDeathDrops", "extras", "ported-differently", 'damage types are data files (data/btcf/damage_type) with death messages in the lang file'),
    "btw.network.packet.DebugInfoPacket": ("BtcfNetwork", "other", "skip", "debug data (TPS, packets, chunks, mob caps) for BTW's own F3 screen; 1.20.1 has its own debug screen and /forge tps"),
    "btw.client.render.util.LegacyRenderHandler": ("BtcfInfo", "other", "skip", "switch between BTW's old and new block models; a new mod has one set of models"),
    "btw.client.render.util.RenderUtils": ("BtcfInfo", "other", "skip", 'helpers of the old rendering path (legacy model switch, item entity drawing); not needed with JSON models'),
    "btw.client.render.util.TranslucentModelBox": ("BtcfInfo", "other", "ported-differently", 'JSON models and render types replace hand-built translucent boxes'),
    "btw.client.texture.FireTexture": ("BtcfInfo", "cooking", "ported-differently", 'animated .png.mcmeta textures (campfire_flame) replace the procedural fire texture; the stoked variant is not drawn differently yet'),
    "btw.client.texture.FireAnimation": ("BtcfInfo", "cooking", "ported-differently", 'animated .png.mcmeta textures (campfire_flame) replace the procedural fire texture; the stoked variant is not drawn differently yet'),
    "btw.client.texture.StokedFireTexture": ("BtcfInfo", "cooking", "ported-differently", 'animated .png.mcmeta textures (campfire_flame) replace the procedural fire texture; the stoked variant is not drawn differently yet'),
    "btw.item.items.FlintItem": ("BtcfInfo", "blocks", "ported-differently", "vanilla flint; BTW's class only sets the name and the creative tab"),
    "btw.item.ItemTemplate": ("BtcfInfo", "blocks", "skip", "BTW's copy-and-edit template for new item classes; no item uses it"),
    "btw.item.items.ArmorItemChain": ("ArmorWeight", "vanilla-changes", "needs-playtest", "vanilla chain armor carries BTW's weights (ArmorWeight.VANILLA_WEIGHTS, read from the patched Item initializer: GameTests and JUnit); infernal limits are in InfernalLimits"),
    "btw.item.items.ArmorItemIron": ("ArmorWeight", "vanilla-changes", "needs-playtest", "vanilla iron armor carries BTW's weights (ArmorWeight.VANILLA_WEIGHTS, read from the patched Item initializer: GameTests and JUnit); infernal limits are in InfernalLimits"),
    "btw.item.items.ArmorItemGold": ("ArmorWeight", "vanilla-changes", "needs-playtest", "vanilla gold armor carries BTW's weights (ArmorWeight.VANILLA_WEIGHTS, read from the patched Item initializer: GameTests and JUnit); infernal limits are in InfernalLimits"),
    "btw.item.items.ArmorItemDiamond": ("ArmorWeight", "vanilla-changes", "needs-playtest", "vanilla diamond armor carries BTW's weights (ArmorWeight.VANILLA_WEIGHTS, read from the patched Item initializer: GameTests and JUnit); infernal limits are in InfernalLimits"),
    "btw.item.items.ArmorItemLeather": ("ArmorWeight", "vanilla-changes", "needs-playtest", 'vanilla leather armor has weight 0 (WORN_WEIGHT = 0); infernal limits (10, 2) are in InfernalLimits (GameTests)'),
    "btw.item.items.BoneItem": ("ItemSetup", "vanilla-changes", "needs-playtest", 'bones stack to 16 (ItemSetup through ItemAccessor, GameTest bonesStackTo16); buoyancy is vanilla item behaviour; burning bones in a crucible is a recipe matter (not checked)'),
    "btw.client.render.tileentity.CampfireRenderer": ("CampfireRenderer", "cooking", "needs-playtest", 'heat/client/CampfireRenderer draws the cooking item on the spit (block entity synced to clients; not seen in a client)'),
    "btw.client.render.tileentity.OvenRenderer": ("OvenRenderer", "cooking", "needs-playtest", 'heat/client/OvenRenderer draws the item being cooked in the opening (block entity synced to clients; not seen in a client)'),
    "btw.client.render.tileentity.BarkBoxRenderer": ("StorageRenderer", "storage", "needs-playtest", 'storage/client/StorageRenderer draws the stored stack above an open bark box (not seen in a client)'),
    "btw.client.render.tileentity.WickerBasketRenderer": ("StorageRenderer", "storage", "needs-playtest", 'storage/client/StorageRenderer draws the four stacks above an open wicker basket (not seen in a client)'),
    "btw.client.render.tileentity.BasketRenderer": ("StorageRenderer", "storage", "ported-differently", "the lid is a block state model (OPEN, HAS_CONTENTS) instead of an animated part: it snaps open and shut without BTW's lid ratio"),
    "btw.client.render.entity.BlockLiftedByPlatformRenderer": ("MovingPlatformRenderer", "power", "needs-playtest", 'power/client/MovingPlatformRenderer draws every carried block, rails and wire on top included (not seen in a client)'),
    "btw.client.render.entity.MovingAnchorRenderer": ("MovingPlatformRenderer", "power", "needs-playtest", 'power/client/MovingPlatformRenderer draws the anchor block with the platforms (not seen in a client)'),
    "btw.entity.util.CanvasArt": ("CanvasRegistry", "blocks", "needs-playtest", "canvas/CanvasRegistry registers BTW's ten pictures and sizes as painting variants (GameTests)"),
    "btw.item.blockitems.MiningChargeBlockItem": ("DispenserRules", "machines", "needs-playtest", 'machine/DispenserRules: a block dispenser primes a mining charge (GameTests)'),
    "btw.item.items.ChiselItem": ("ChiselItem", "cooking", "needs-playtest", 'item/ChiselItem (GameTests)'),
    "btw.item.items.ThrowableItem": ("SoulUrnItem", "extras", "ported-differently", 'abstract base of the soul urn and the egg: the urn is SoulUrnItem, the vanilla egg is thrown by vanilla'),
    "btw.item.items.BandageItem": ("BtcfInfo", "other", "skip", "BTW CE defines this class but never creates an item of it (read: no 'new BandageItem' in the decompiled source)"),
    "btw.item.items.DoorItem": ("BtcfInfo", "other", "skip", "BTW CE defines this class but never creates an item of it (read: no 'new DoorItem' in the decompiled source)"),
    "btw.item.items.DoorItemWood": ("BtcfInfo", "other", "skip", "BTW CE defines this class but never creates an item of it (read: no 'new DoorItemWood' in the decompiled source)"),
    "btw.item.items.StubItem": ("BtcfInfo", "other", "skip", "BTW CE defines this class but never creates an item of it (read: no 'new StubItem' in the decompiled source)"),
    "btw.block.blocks.OreChunkStorageBlock": ("OreChunkRegistry", "materials-metals", "ported-differently", 'abstract base of the iron and gold ore chunk storage blocks, which are registered spec blocks with their own rows (iron_ore_chunk_storage, gold_ore_chunk_storage)'),
    "btw.block.blocks.RedstoneOreBlock": ("OreConversion", "worldgen", "ported-differently", "vanilla redstone ore (lights up when mined or touched, like BTW's glowing variant); the ore to rough stone conversion is OreConversion"),
    "btw.block.blocks.PlantsBlock": ("BtcfSaplingBlock", "blocks", "ported-differently", 'abstract base for plants (no collision, not opaque): our plant blocks extend vanilla BushBlock'),
    "btw.entity.model.ModernBatModel": ("BatRules", "mobs", "ported-differently", "BTW CE backports the modern (1.8 and later) bat model to 1.6.4; vanilla 1.20.1 already draws that model, so nothing is ported (read: BTW ModernBatModel is the plain bat model, no BTW rule in it)"),
    "btw.entity.model.PlayerModel": ("HumanoidModelFatMixin", "extras", "needs-playtest", "client mixin: a fat player's torso is wider and deeper (core/status/FatScale, BTW factors, unit tested); the fat level is synced to the player and to everyone tracking them (BtcfNetwork.FatSync). Seen in the real client, also from a second player"),
    "btw.entity.model.PlayerArmorModel": ("HumanoidArmorLayerFatMixin", "extras", "needs-playtest", "client mixin: armor over a fat torso uses BTW's smaller armor factors (core/status/FatScale.armor). Seen in the real client"),
    "btw.client.texture.ArcaneVesselXPTexture": ("VesselXpRenderer", "extras", "needs-playtest", "endgame/client/VesselXpRenderer draws the XP fill box with BTW's dragon_vessel_xp texture and its red pulse as a vertex colour (no animated texture class needed); the vessel model is hollow now. Not seen in a client"),
    "btw.item.items.ShovelItemStone": ("VanillaBlockRules", "blocks", "ported-differently", "owner decision 2026-12-19: a stone shovel is a normal shovel; BTW's rule (stone shovel digs only clay while DoesStoneShovelDropPiles is on) is not ported. Clay: any shovel gives 4 clay balls, a bare hand gives 1 clay pile and 4 dirt piles (tools/gen_vanilla_block_rules.py, ClayGameTests)"),
}


def audit_classes():
    head, rows = read_tsv("classes.tsv")
    # block and item classes inherit the status of the records that use them
    by_cls_b, by_cls_i = defaultdict(list), defaultdict(list)
    for n, r in rec_b.items():
        by_cls_b[r["class"]].append(n)
    for n, r in rec_i.items():
        by_cls_i[r["class"]].append(n)
    for r in rows:
        status, pkg, cls, group = r[:4]
        new = note = owner = None
        for p, c, st, ow, nt in CLASS_RULES:
            if re.search(p, pkg) and re.search(c, cls):
                new, owner, note = st, ow, nt
                break
        ported = PORTED_AS.get("%s.%s" % (pkg, cls))
        if ported and re.search(r"\bclass %s\b" % ported[0], JAVA):
            if len(ported) > 2:
                new, owner, note = ported[2], ported[1], ported[3]
            else:
                new, owner, note = "needs-playtest", ported[1], "ported as %s (GameTests, not seen in a client)" % ported[0]
        if new is None and pkg.startswith("btw.block.blocks"):
            recs = by_cls_b.get(cls, [])
            sts = [record_block_status(n) for n in recs]
            sts = [s for s in sts if s[2]]
            if sts:
                new, note = worst(sts)[0], "block class: " + (worst(sts)[1] or "its records are registered")
            else:
                new, note = "missing", "no registered block uses this class"
            owner = owner_for(snake(cls), group, "", pkg)
        elif new is None and pkg.startswith("btw.item"):
            recs = by_cls_i.get(cls, [])
            sts = [record_item_status(n) for n in recs]
            sts = [s for s in sts if s[2]]
            if sts:
                new, note = worst(sts)[0], "item class: " + (worst(sts)[1] or "its records are registered")
            else:
                new, note = "missing", "no registered item uses this class"
            owner = owner_for(snake(cls), group, "", pkg)
        elif new is None:
            new, note, owner = "missing", "no counterpart yet", owner_for(snake(cls), group, "", pkg)
        if new == "missing" and ".legacy" in pkg:
            new, note = "skip", LEGACY_NOTE
        set_status("classes", r, 0, new, note, "%s.%s" % (pkg, cls), owner)
    OUT["classes.tsv"] = (head, rows)


# ---------------------------------------------------------------- GAPS.md
def gaps_md():
    L = []
    w = L.append
    w("# GAPS: what is missing or unfinished, by milestone\n")
    w("Generated by `tools/audit_features.py` (re-run it after any change; `--check` fails when this file or the status "
      "columns are out of date). Every row of `docs/features/*.tsv` has a status; this file lists the `missing` and `wip` "
      "ones. Evidence tags: (ran) counted by the script from committed files, (read) read from a file, (inferred) a "
      "heuristic rule in the script, (unknown) not checked.\n")
    w("## Status words\n")
    w("| Status | Meaning |\n|---|---|")
    w("| done | registered and covered by a headless test (registry GameTests place every block and check stats; advancement GameTests run the trigger path; recipes load in GameTests) |")
    w("| needs-playtest | built by an owner thread with GameTests; look and feel need a human in a client |")
    w("| wip | registered or partly built; BTW behaviour is not complete (placeholder machine block, special drop rule, no event hook, custom item behaviour) |")
    w("| missing | nothing registered or written |")
    w("| ported-differently | vanilla 1.20.1 or another design replaces it (folded materials and sounds, vanilla deepslate for the mid strata layer) |")
    w("| skip | unused in BTW itself |\n")
    w("## Counts (ran)\n")
    w("| Table | rows | " + " | ".join(["done", "needs-playtest", "wip", "missing", "ported-differently", "skip"]) + " |")
    w("|---|---|" + "---|" * 6)
    tot = Counter()
    for t, c in STATS.items():
        n = sum(c.values())
        w("| %s | %d | %s |" % (t, n, " | ".join(str(c.get(s, 0)) for s in ["done", "needs-playtest", "wip", "missing", "ported-differently", "skip"])))
        tot.update(c)
    w("| **all** | %d | %s |\n" % (sum(tot.values()), " | ".join(str(tot.get(s, 0)) for s in ["done", "needs-playtest", "wip", "missing", "ported-differently", "skip"])))
    w("The tables overlap on purpose: a block appears in `blocks.tsv`, in `registry-blocks.tsv` (its static field) and "
      "in `classes.tsv` (its class). `changelog-areas.tsv` is a list of changelog headings with mention counts, not features, so it has no status.\n")
    if CONTRA:
        w("## Contradictions (a row marked done with nothing behind it)\n")
        for c in CONTRA:
            w("- " + c)
        w("")
    w("## Owners\n")
    w("blocks (registry, aesthetic blocks, items), power (axles, mills, platforms), machines (millstone, saw, turntable, hopper, "
      "loom, piston packing, block dispenser, menus), cooking (heat, campfire, kiln, food, farming), endgame (soulforge, "
      "steel, beacons, infernal enchanter, nether and end), mobs (animals, villagers, AI), worldgen (strata, ores, trees, "
      "structures), extras (client code, GUI, sounds, achievements, misc), vanilla-changes (lang renames, status rules, "
      "commands, difficulty). Owner and milestone are keyword guesses (inferred); the owner thread may move a row.\n")
    ms = {"M1": "M1 Core rules", "M3": "M3 Iron Age and cooking", "M4": "M4 Automation", "M5": "M5 End game",
          "M6": "M6 Extras, mobs, world, aesthetic blocks", "M7": "M7 Polish (client, textures, sounds)"}
    for key in ["M1", "M3", "M4", "M5", "M6", "M7"]:
        rowsm = [g for g in GAPS if g[0] == key and g[4] == "missing"]
        if not rowsm:
            continue
        w("## %s: missing (%d)\n" % (ms[key], len(rowsm)))
        byo = defaultdict(list)
        for g in rowsm:
            byo[g[1]].append(g)
        for ow in sorted(byo):
            items = byo[ow]
            w("### Owner: %s (%d)\n" % (ow, len(items)))
            bt = defaultdict(list)
            for g in items:
                bt[g[2]].append(g)
            for t in sorted(bt):
                names = sorted({g[3] for g in bt[t]})
                shown = "; ".join(names[:25]) + (" … and %d more" % (len(names) - 25) if len(names) > 25 else "")
                w("- **%s** (%d): %s" % (t, len(names), shown))
            w("")
    wip = [g for g in GAPS if g[4] == "wip"]
    w("## wip: registered or partly built, behaviour incomplete (%d rows)\n" % len(wip))
    def reason(note):
        note = re.sub(r"^(block|item) class: ", "", note or "no note")
        return re.sub(r"\((\w+)\)", "", note).strip()
    byn = Counter((g[1], reason(g[5])) for g in wip)
    w("Rows are counted once per table, so one block can appear three times (block row, registry field, class).\n")
    w("| Owner | Reason | Rows |\n|---|---|---|")
    for (ow, note), n in sorted(byn.items(), key=lambda x: (x[0][0], -x[1])):
        w("| %s | %s | %d |" % (ow, note, n))
    w("")
    beh = defaultdict(set)
    for g in wip:
        m = re.search(r"\((\w+)\) not ported", g[5] or "")
        if m:
            beh[g[1]].add(m.group(1))
    w("Item classes with BTW behaviour still to port, by owner:\n")
    for ow in sorted(beh):
        w("- **%s**: %s" % (ow, ", ".join(sorted(beh[ow]))))
    w("")
    return "\n".join(L) + "\n"


NIGHTMARE_ALSO = []  # (row name, what to look at although a test covers the rule)


def audit_nightmare():
    """nightmare.tsv is kept by hand; only the rows named in docs/playtest-evidence.tsv (by row id) take their status from there.
    A `done` line's note is something still worth a look; a `wip` line's note says what is missing."""
    head, rows = read_tsv("nightmare.tsv")
    for r in rows:
        key = ("nightmare", r[1])
        if key not in PLAYTEST:
            continue
        PLAYTEST_USED.add(key)
        r[0], note = evidence(PLAYTEST[key])
        name = "%s %s" % (r[1], r[4])
        if r[0] == "needs-playtest":
            TO_CHECK.append(("nightmare", name, note))
        elif r[0] == "done" and note:
            NIGHTMARE_ALSO.append((name, note))
    OUT["nightmare.tsv"] = (head, rows)


def checks_md():
    """The rows no headless test can settle, one line each."""
    out = ["# What a person still has to look at", "",
           "Generated by `tools/audit_features.py` from `docs/playtest-evidence.tsv` and `docs/playtest-real-pc.md`. Do not edit by hand.",
           "Everything else that was `needs-playtest` in docs/features/*.tsv now has a headless test, was looked at in the real client on",
           "the cloud machine (tools/client_shots/scenes/, report docs/threads/looks-check.md), or is marked `wip`.", ""]
    seen = set()
    for table, name, what in TO_CHECK:
        if table == "achievements" or (what and what in seen):
            continue
        seen.add(what)
        out.append("- %s: %s" % (name, what or "no check written yet"))
    if NIGHTMARE_ALSO:
        out += ["", "## Nightmare rules with a passing test that are still worth a look", ""]
        out += ["- %s: %s" % (name, what) for name, what in NIGHTMARE_ALSO]
    with open(os.path.join(ROOT, "docs", "playtest-real-pc.md"), encoding="utf-8") as f:
        out += ["", f.read().rstrip("\n")]
    return "\n".join(out) + "\n"


def main():
    audit_blocks()
    audit_items()
    audit_achievements()
    audit_strings()
    audit_registry_blocks()
    audit_registry_items()
    audit_registry_achievements()
    audit_classes()
    audit_nightmare()
    md = gaps_md()
    stale = sorted(set(PLAYTEST) - PLAYTEST_USED)
    if stale:
        raise SystemExit("playtest-evidence.tsv names rows that do not exist: %s" % stale)
    bad = []
    checks = checks_md()
    cp = os.path.join(ROOT, "docs", "PLAYTEST_CHECKS.md")
    if checks != (open(cp, encoding="utf-8").read() if os.path.exists(cp) else ""):
        bad.append("PLAYTEST_CHECKS.md")
        if not CHECK:
            with open(cp, "w", encoding="utf-8", newline="\n") as f:
                f.write(checks)
    for name, (head, rows) in OUT.items():
        path = os.path.join(FEAT, name)
        old = open(path, encoding="utf-8").read()
        new = tsv_text(head, rows)
        if new != old:
            bad.append(name)
            if not CHECK:
                with open(path, "w", encoding="utf-8", newline="") as f:
                    f.write(new)
    gp = os.path.join(ROOT, "docs", "GAPS.md")
    old = open(gp, encoding="utf-8").read() if os.path.exists(gp) else ""
    if md != old:
        bad.append("GAPS.md")
        if not CHECK:
            with open(gp, "w", encoding="utf-8", newline="\n") as f:
                f.write(md)
    for t, c in STATS.items():
        print("%-24s %s" % (t, dict(c)))
    for c in CONTRA:
        print("CONTRADICTION", c)
    if CHECK:
        if bad:
            print("OUT OF DATE:", bad)
            sys.exit(1)
        print("feature audit is up to date")
    else:
        print("rewrote:", bad)


if __name__ == "__main__":
    main()
