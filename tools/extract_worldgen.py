#!/usr/bin/env python3
"""E6: build data/worldgen.json from BTW CE 3.1.1 (CC BY 4.0).

Inputs (all under work/, gitignored, produced by tools/extract_worldgen.sh):
  work/wg/dump/*.java   BTW's patched vanilla methods, decompiled and renamed to Yarn 1.6.4 names
                        (tools/extract_worldgen_dump.py reads output-server-release.patch)
  work/src/**           BTW's own classes (tools/decompile_btw.sh)

What is automatic: every number in `ores`, `biomes`, `spawn.categories`, `loot_tables`, `trees.sapling_growers`
and the structure block usage tables is parsed from those files with regular expressions.
What is hand-written (the RULES section below): the shape of each generator step (strata, lakes, dungeons, caves,
Nether, structures). Every hand-written number carries a `witness`: a regular expression that must match the dump
of the named class, or this script stops. So a typo cannot reach the JSON unnoticed.

The script writes numbers, names and short descriptions in our own words. It never copies code into the output.

Usage: python3 -I tools/extract_worldgen.py [--check]
"""
import json, re, sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
W = ROOT / "work"
DUMP = W / "wg" / "dump"
SRC = W / "src"
OUT = ROOT / "data" / "worldgen.json"

TXT = {}


def dump(cls):
    """Text of the patched-method dump for a Yarn class path such as world/biome/Biome."""
    key = "net_minecraft_" + cls.replace("/", "_")
    if key not in TXT:
        p = DUMP / (key + ".java")
        TXT[key] = p.read_text() if p.exists() else ""
    return TXT[key]


witness_log = []


def witness(cls, rx, what):
    ok = re.search(rx, dump(cls), re.S) is not None
    witness_log.append((what, cls, ok))
    if not ok:
        sys.exit("WITNESS FAILED: %s (%s) /%s/" % (what, cls, rx))


def snake(name):
    name = re.sub(r"Entity$", "", name)
    return re.sub(r"(?<!^)(?=[A-Z])", "_", name).lower()


BTW_MOBS = {p.stem for p in (SRC / "entity" / "mob").glob("*.java")} if (SRC / "entity" / "mob").exists() else set()


def mob(cls):
    n = snake(cls)
    return ("btw:" if cls in BTW_MOBS else "") + n


def blk(const):
    return const.lower()


def num(s):
    s = s.strip().rstrip("fFdD")
    return float(s) if "." in s else int(s)


# ---------------------------------------------------------------- ores and decorator defaults
def parse_decorator():
    t = dump("world/biome/BiomeDecorator")
    ctor = t[t.index("public PATCHED(Biome"):t.index("// ==== REPLACED method_3848")]
    features = {}
    for m in re.finditer(r"super\.(\w+) = new OreFeature\(Block\.(\w+)\.id, (\d+)\)(\.setNeedsAirExposure\(\))?;", ctor):
        features[m.group(1)] = {"block": blk(m.group(2)), "vein_size": int(m.group(3)),
                                "air_exposure_ratio": 1.0 if m.group(4) else 0.0}
    for m in re.finditer(r"super\.(\w+) = new (Clay|Disk)Feature\((\d+)(?:, Block\.(\w+)\.id)?\)", ctor):
        features[m.group(1)] = {"kind": m.group(2).lower(), "size": int(m.group(3)), "block": blk(m.group(4)) if m.group(4) else "clay"}
    defaults = {m.group(1): int(m.group(2)) for m in re.finditer(r"super\.(\w+PerChunk) = (-?\d+);", ctor)}
    defaults["generate_lakes"] = "super.generateLakes = true;" in ctor
    gen = t[t.index("protected void generateOres()"):t.index("// ==== REPLACED <init>")]
    ores = []
    for m in re.finditer(r"this\.(generateOre|genModdedOre|method_3850)\((\d+), super\.(\w+), (\d+), (\d+)\);", gen):
        fn, count, fld, a, b = m.group(1), int(m.group(2)), m.group(3), int(m.group(4)), int(m.group(5))
        f = features[fld]
        row = {"block": f["block"], "vein_size": f["vein_size"], "attempts_per_chunk": count,
               "air_exposure_ratio": f["air_exposure_ratio"], "decorator_field": fld}
        if fn == "generateOre":
            row.update(y_shape="uniform", y_min=a, y_max_exclusive=b, rng="chunk random")
        elif fn == "genModdedOre":
            row.update(y_shape="uniform", y_min=a, y_max_exclusive=b, rng="forked random (own stream, does not shift later features)")
        else:
            row.update(y_shape="triangular", y_center=a, y_spread=b, rng="chunk random",
                       note="y = rand(spread) + rand(spread) + (center - spread), a triangle with peak at about y=%d, range %d..%d" % (a - 1, a - b, a + b - 2))
        ores.append(row)
    return features, defaults, ores


# ---------------------------------------------------------------- biomes
SPAWN_RX = re.compile(r"super\.(monsterEntries|passiveEntries|waterEntries|flyingEntries)\.add\(new SpawnEntry\((\w+)\.class, (\d+), (\d+), (\d+)\)\);")
LIST_NAME = {"monsterEntries": "monster", "passiveEntries": "creature", "waterEntries": "water_creature", "flyingEntries": "ambient"}


def ctor_ops(body):
    """Ordered list of operations a biome constructor performs (spawn list edits, decorator numbers, blocks)."""
    ops = []
    for line in body.splitlines():
        line = line.strip()
        m = SPAWN_RX.search(line)
        if m:
            ops.append({"op": "add_spawn", "list": LIST_NAME[m.group(1)], "mob": mob(m.group(2)),
                        "weight": int(m.group(3)), "min_group": int(m.group(4)), "max_group": int(m.group(5))})
            continue
        m = re.match(r"super\.(\w+)\.clear\(\);", line)
        if m and m.group(1) in LIST_NAME:
            ops.append({"op": "clear_spawns", "list": LIST_NAME[m.group(1)]})
            continue
        m = re.match(r"super\.biomeDecorator\.(\w+) = (-?\d+);", line)
        if m:
            ops.append({"op": "set_decorator", "field": m.group(1), "value": int(m.group(2))})
            continue
        m = re.match(r"super\.(topBlock|fillerBlock) = \(short\)Block\.(\w+)\.id;", line)
        if m:
            ops.append({"op": "set_" + ("top_block" if m.group(1) == "topBlock" else "filler_block"), "block": blk(m.group(2))})
            continue
        m = re.match(r"super\.waterColor = (\d+);", line)
        if m:
            ops.append({"op": "set_water_color", "value": int(m.group(1))})
            continue
        m = re.match(r"super\.biomeDecorator = new (\w+)\(this\);", line)
        if m:
            ops.append({"op": "set_decorator_class", "value": m.group(1)})
    return ops


def class_ctor(cls_path):
    t = dump(cls_path)
    m = re.search(r"// ==== REPLACED <init>\(I\)V ====(.*?)(?=// ====|\Z)", t, re.S)
    return ctor_ops(m.group(1)) if m else None


BIOME_CLASSES = {  # class name in clinit -> Yarn path; None = not patched by BTW (vanilla constructor applies)
    "OceanBiome": None, "PlainsBiome": None, "ForestBiome": None, "TaigaBiome": None, "NetherBiome": None,
    "DesertBiome": "world/biome/DesertBiome", "ExtremeHillsBiome": "world/biome/ExtremeHillsBiome",
    "SwampBiome": "world/biome/SwampBiome", "RiverBiome": "world/biome/RiverBiome", "IceBiome": "world/biome/IceBiome",
    "MushroomBiome": "world/biome/MushroomBiome", "BeachBiome": "world/biome/BeachBiome",
    "JungleBiome": "world/biome/JungleBiome", "EndBiome": "world/biome/EndBiome",
}


def parse_biomes():
    t = dump("world/biome/Biome")
    clinit = t[t.index("Biome.BIOMES = new Biome[256];"):]
    base = t[t.index("protected PATCHED(int par1)"):t.index("// ==== REPLACED method_3823")]
    base_ops = ctor_ops(base)
    base_flags = {"rain_allowed_default": "super.field_4635 = true;" in base,
                  "default_temperature": 0.5, "default_downfall": 0.5, "default_depth": 0.1, "default_variation": 0.3,
                  "default_top_block": "grass_block", "default_filler_block": "dirt"}
    assert "super.temperature = 0.5F;" in base and "super.downfall = 0.5F;" in base
    assert "super.depth = 0.1F;" in base and "super.variationModifier = 0.3F;" in base
    biomes = []
    for m in re.finditer(r"Biome\.([A-Z_]+) = new (\w+)\((\d+)\)(.*?);", clinit, re.S):
        const, cls, bid, chain = m.group(1), m.group(2), int(m.group(3)), m.group(4)
        b = {"id": bid, "const": const, "class": cls, "name": None, "temperature": 0.5, "downfall": 0.5, "depth": 0.1,
             "variation": 0.3, "rain": True, "snow_enabled": False}
        for c in re.finditer(r"\.(\w+)\(([^()]*)\)", chain):
            fn, args = c.group(1), [a.strip() for a in c.group(2).split(",")] if c.group(2).strip() else []
            if fn == "setName":
                b["name"] = args[0].strip('"')
            elif fn == "method_3827":
                b["map_color"] = int(args[0])
            elif fn == "method_3820":
                b["tint_color"] = int(args[0])
            elif fn == "method_3826":
                b["depth"], b["variation"] = num(args[0]), num(args[1])
            elif fn == "setTemperatureAndDownfall":
                b["temperature"], b["downfall"] = num(args[0]), num(args[1])
            elif fn == "method_3839":
                b["rain"] = False
            elif fn == "setMutated":
                b["snow_enabled"] = True
        # Biome.canRainInBiome(): snow-enabled biomes never rain, others rain unless method_3839 turned it off.
        b["rain"] = (not b["snow_enabled"]) and b["rain"]
        path = BIOME_CLASSES.get(cls, "?")
        if path == "?":
            sys.exit("unknown biome class " + cls)
        b["constructor_patched_by_btw"] = path is not None
        b["constructor_ops"] = class_ctor(path) if path else None
        biomes.append(b)
    # post-clinit registrations: biome lists used by features and structures
    regs = [{"list": m.group(1), "biome": m.group(2).lower()} for m in
            re.finditer(r"(SugarcaneFeature|PumpkinFeature|class_50|class_3)\.(add\w+)\(Biome\.([A-Z_]+)\);", clinit)]
    regs = [{"target": m.group(1), "call": m.group(2), "biome": m.group(3).lower()} for m in
            re.finditer(r"(SugarcaneFeature|PumpkinFeature|class_50|class_3)\.(add\w+)\(Biome\.([A-Z_]+)\);", clinit)]
    return base_ops, base_flags, biomes, regs


# ---------------------------------------------------------------- spawn caps
def parse_caps():
    t = dump("entity/EntityCategory")
    rows = []
    for m in re.finditer(r'EntityCategory\.(\w+) = new EntityCategory\("(\w+)", \d+, (\w+)\.class, (\d+), Material\.(\w+), (\w+), (\w+)\);', t):
        rows.append({"category": m.group(2), "cap_per_256_active_chunks": int(m.group(4)), "medium": m.group(5).lower(),
                     "peaceful_flag_raw": m.group(6) == "true", "breeds_flag_raw": m.group(7) == "true",
                     "interface": m.group(3)})
    return rows


# ---------------------------------------------------------------- loot
ITEM_RX = r"new (WeightedRandomChestContent|RandomItemStack)\(((?:BTW\w+|Item|Block|BTWBlocks)\.\w+)\.id, (\d+), (\d+), (\d+), (\d+)\)"


def item_name(ref):
    ns, nm = ref.split(".")
    return ("btw:" + nm) if ns.startswith("BTW") else nm.lower()


def parse_loot():
    tables = []
    for p in sorted(DUMP.glob("*.java")):
        t = p.read_text()
        cls = p.stem.replace("net_minecraft_", "", 1)
        for m in re.finditer(r"(?:(\w+)\.(\w+)|(\w+)) = new (WeightedRandomChestContent|RandomItemStack)\[\]\{(.*?)\};", t, re.S):
            field = m.group(2) or m.group(3)
            entries = []
            for e in re.finditer(ITEM_RX, m.group(5)):
                entries.append({"item": item_name(e.group(2)), "damage": int(e.group(3)), "min": int(e.group(4)),
                                "max": int(e.group(5)), "weight": int(e.group(6))})
            if entries:
                tables.append({"class": cls, "field": field, "entries": entries,
                               "kind": "chest_loot" if m.group(4) == "WeightedRandomChestContent" else "random_stack"})
    return tables


# ---------------------------------------------------------------- trees (BTW saplings) and structure block usage
def parse_trees():
    t = (SRC / "world/feature/trees/grower/TreeGrowers.java").read_text()
    wood = {}
    for m in re.finditer(r"(\w+_WOOD_TYPE) = new TreeGrowers\.TreeWoodType\(\s*([^;]*?)\);", t, re.S):
        a = [x.strip() for x in m.group(2).split(",")]
        wood[m.group(1)] = {"log_metadata": int(a[1]), "stump_metadata": int(a[3]), "leaves_metadata": int(a[5])}
    growers = []
    for m in re.finditer(r'(\w+) = new (\w+)\("(btw:\w+)", ((?:\d+, \d+, )?)(\w+_WOOD_TYPE)((?:, (?:true|false)){0,2})\)', t):
        hs = re.findall(r"\d+", m.group(4))
        flags = re.findall(r"true|false", m.group(6))
        row = {"const": m.group(1), "class": m.group(2), "id": m.group(3), "wood_type": m.group(5).replace("_WOOD_TYPE", "").lower(),
               **wood[m.group(5)]}
        if hs:
            row["min_height"], row["max_height"] = int(hs[0]), int(hs[1])
        if flags:
            row["grows_vines"], row["grows_cocoa"] = flags[0] == "true", flags[1] == "true"
        growers.append(row)
    blocks = (SRC / "block/BTWBlocks.java").read_text()
    saplings = []
    for m in re.finditer(r"(\w*[sS]apling\w*) = new SaplingBlock\([^)]*\)((?:\s*\.add\w*TreeGrower\(TreeGrowers\.\w+, \d+\))+)", blocks):
        gr = [{"grower": g.group(2), "weight": int(g.group(3)), "needs_2x2": g.group(1) == "2x2"} for g in
              re.finditer(r"\.add(2x2)?TreeGrower\(TreeGrowers\.(\w+), (\d+)\)", m.group(2))]
        saplings.append({"sapling": m.group(1), "growers": gr})
    return wood, growers, saplings


def structure_block_usage():
    out = {}
    for p in sorted(DUMP.glob("net_minecraft_structure_*.java")):
        t = p.read_text()
        cls = p.stem.replace("net_minecraft_structure_", "")
        btw = {}
        for m in re.finditer(r"\b(BTWBlocks|BTWItems)\.(\w+)", t):
            k = ("block:" if m.group(1) == "BTWBlocks" else "item:") + m.group(2)
            btw[k] = btw.get(k, 0) + 1
        if btw:
            out[cls] = dict(sorted(btw.items()))
    return out


# ---------------------------------------------------------------- hand-written rules (each number has a witness)
def rules():
    R = {}
    # witnesses first: these fail loudly if the dump does not contain what the text below says
    S = "world/chunk/SurfaceChunkGenerator"
    witness(S, r"24 \+ world\.random\.nextInt\(2\)", "strata: deep boundary 24 + rand(2)")
    witness(S, r"48 \+ world\.random\.nextInt\(2\)", "strata: mid boundary 48 + rand(2)")
    witness(S, r"chunk\.method_3900\(iTempI, iTempJ, iTempK, 2\)", "strata: deep layer metadata 2")
    witness(S, r"chunk\.method_3900\(iTempI, iTempJ, iTempK, 1\)", "strata: mid layer metadata 1")
    witness(S, r"dimensionType == 0\)\s*\{\s*this\.generateStrata", "strata: overworld only")
    witness(S, r"nextInt\(4\) == 0\)\s*\{\s*Feature mushroomBrownGen", "extra brown mushrooms 1 in 4")
    witness(S, r"nextInt\(25\)", "extra brown mushrooms y rand(25)")
    witness(S, r"byte var6 = 63;", "sea level 63")
    witness(S, r"684\.412", "terrain noise scale")
    witness(S, r"var16 <= 0 \+ super\.random\.nextInt\(5\)", "bedrock 0-4")
    witness(S, r"var11 < 0\.15F", "ice cap under sea level when temperature < 0.15")
    witness(S, r"new LakesFeature\(Block\.WATER\.id\)", "water lakes")
    witness(S, r"nextInt\(4\) == 0\) \{\s*int var12 = var4", "water lake chance 1/4")
    witness(S, r"nextInt\(8\) == 0\) \{", "lava lake chance 1/8")
    witness(S, r"var13 < 63 \|\| super\.random\.nextInt\(10\) == 0", "lava lake height rule")
    witness(S, r"for \(int var12 = 0; var12 < 8; var12\+\+\)", "8 dungeon attempts")
    witness(S, r"var6 != Biome\.DESERT && var6 != Biome\.DESERT_HILLS", "no water lakes in desert biomes")
    witness(S, r"new NoiseGenerator\(super\.random, 16\);\s*super\.field_4833 = new NoiseGenerator\(super\.random, 16\);\s*super\.field_4834 = new NoiseGenerator\(super\.random, 8\);\s*super\.field_4835 = new NoiseGenerator\(super\.random, 4\);\s*super\.field_4821 = new NoiseGenerator\(super\.random, 10\);", "overworld noise octaves 16,16,8,4,10,16,8")
    R["overworld_terrain"] = {
        "source": "net.minecraft SurfaceChunkGenerator (patched by BTW): generateTerrain, replaceBlocksForBiome, decorateChunk, btwPostProcessChunk, generateStrata",
        "chunk_height": 128, "sea_level": 63,
        "noise_octaves": [16, 16, 8, 4, 10, 16, 8],
        "noise_scale_xz": 684.412, "noise_scale_y": 684.412,
        "cell_size_xz": 4, "cell_size_y": 8, "note_terrain": "Block ids became 16-bit and metadata a separate array; the terrain noise shape is the vanilla 1.6.4 shape as far as the constants show. (inferred: equal to vanilla; the BTW patch replaces the method, vanilla source was not available to diff)",
        "bedrock": "y <= rand(5), so layers 0 to 4 with a ragged top",
        "surface": "top and filler block come from the biome (with metadata); depth about noise/3 + 3 + rand*0.25; below sea level in a cold column (temperature < 0.15) the top is ice (metadata 1) instead of water; sand filler gets a sandstone layer under it after the sand",
        "decoration_order": [
            "structures: mineshaft, village, stronghold, scattered feature (witch hut and temples)",
            "water lake: chance 1 in 4 per chunk, y rand(128), skipped in desert and desert hills and when a village starts here",
            "lava lake: chance 1 in 8 per chunk, y rand(rand(120)+8); only placed if y < 63 or 1 in 10, skipped when a village starts here",
            "dungeons: 8 attempts per chunk, y rand(128)",
            "biome decorate (ores, disks, clay, trees, plants, springs, see ores and biomes)",
            "passive animal spawning for the chunk (see spawn)",
            "freeze water to ice and place snow layers by biome",
            "BTW post pass (overworld only): strata, then extra brown mushrooms",
        ],
        "tags": "(read) numbers from decompiled patch; (inferred) vanilla equality",
    }
    R["strata"] = {
        "source": "SurfaceChunkGenerator.generateStrata, OreFeature.generate, ExtremeHillsBiome.addEmeralds",
        "layers": [
            {"metadata": 0, "name": "top strata (plain stone)", "y_from": 49, "y_to": 127},
            {"metadata": 1, "name": "mid strata", "y_from": 25, "y_to": 48, "note": "upper limit is 48 plus rand(2), chosen per column"},
            {"metadata": 2, "name": "deep strata", "y_from": 0, "y_to": 24, "note": "upper limit is 24 plus rand(2), chosen per column"},
        ],
        "rule": "after a chunk is decorated, every plain stone block (block id stone, metadata 0) from y=0 up to 24+rand(2) gets metadata 2, then up to 48+rand(2) gets metadata 1. Only the overworld. Ore veins and hill emeralds set the same metadata themselves when the block type has strata (Block.hasStrata), so an ore in the mid or deep layer is the mid or deep variant.",
        "ore_rule": "OreFeature: for each block of the vein, if the block there is stone and block.hasStrata and y <= 48+rand(2) then level 1; if y <= 24+rand(2) then level 2; metadata = block.getMetadataConversionForStrataLevel(level, 0)",
        "tags": "(read)",
    }
    # springs and misc decorator constants
    B = "world/biome/BiomeDecorator"
    witness(B, r"for \(int var25 = 0; var25 < 50; var25\+\+\)", "50 water springs")
    witness(B, r"for \(int var26 = 0; var26 < 20; var26\+\+\)", "20 lava springs")
    witness(B, r"nextInt\(super\.random\.nextInt\(120\) \+ 8\)", "water spring y")
    witness(B, r"nextInt\(super\.random\.nextInt\(super\.random\.nextInt\(112\) \+ 8\) \+ 8\)", "lava spring y")
    witness(B, r"nextInt\(10\) == 0\) \{\s*var9\+\+", "10% chance of one extra tree")
    witness(B, r"for \(int var22 = 0; var22 < 10; var22\+\+\)", "10 extra sugarcane attempts")
    witness(B, r"nextInt\(32\) == 0\)", "pumpkin patch 1 in 32")
    witness(B, r"AddonHandler\.decorateWorld", "add-on decoration hook")
    R["decorator_steps"] = {
        "source": "BiomeDecorator.decorate (method_3846), generateOre, genModdedOre, method_3850",
        "order": [
            "ores (see ores)",
            "sand disks: sandDisksPerChunk, y = surface",
            "clay: clayPerChunk, y = surface",
            "gravel disks: gravelDisksPerChunk (BTW code, like the vanilla code it replaces, reuses the sand disk generator for these, so no gravel disk is made; (inferred) vanilla quirk kept)",
            "trees: treesPerChunk plus 1 with chance 1 in 10; the biome picks the tree feature",
            "huge mushrooms: hugeMushroomsPerChunk",
            "flowers: flowersPerChunk yellow, each with 1 in 4 chance of a red one, y rand(128)",
            "tall grass: grassPerChunk, feature chosen by biome, y rand(128)",
            "dead bushes: deadBushesPerChunk",
            "lily pads: lilyPadsPerChunk, dropped down to the first non-air block",
            "mushrooms: mushroomsPerChunk times: brown 1 in 4 at surface, red 1 in 8 at y rand(128)",
            "one extra brown mushroom 1 in 4 and one extra red mushroom 1 in 8 per chunk, y rand(128)",
            "sugar cane: sugarcanePerChunk, plus 10 more attempts per chunk in every biome",
            "pumpkin patch: 1 in 32 chunks",
            "cactus: cactusPerChunk",
            "water springs 50 per chunk, y rand(rand(120)+8); lava springs 20 per chunk, y rand(rand(rand(112)+8)+8); only when generateLakes is true",
            "add-on decoration hook (AddonHandler.decorateWorld)",
        ],
        "sugarcane_note": "BTW's SugarcaneFeature only places cane in biomes registered by BTW (swamp, jungle, jungle hills); the 10 extra tries run in all biomes but only place if the biome is listed. Cane is the BTW sugarCaneRoots block at the bottom and sugarCane above, height 2 + rand(rand(3)+1).",
        "pumpkin_note": "PumpkinFeature places at most 3 pumpkins per patch and only in biomes registered by BTW (plains). Near the world spawn (inside the 'carved pumpkin radius' of the hardcore spawn system, see E7) they are already carved; elsewhere they are BTW freshPumpkin.",
        "tags": "(read)",
    }
    R["lakes_and_springs"] = {
        "source": "LakesFeature, SpringFeature, NetherSpringFeature",
        "lake": "blob of 4 to 7 ellipsoids inside a 16x8x16 box, placed 4 below the first solid block found going down from the chosen y; liquid fills the lower half (y offset < 4), the upper half becomes air; grass is put on exposed dirt; for lava lakes the border is made stone (always below, half the time above); water lakes freeze at the top in cold biomes (BTW-unchanged logic as far as the code shows)",
        "water_spring": "needs stone above and below and stone on exactly 3 sides with 1 air side; places flowing water and ticks it at once",
        "nether_spring": "lava spring in the Nether; needs netherrack above; 4 netherrack sides and 1 air side, or 5 netherrack sides; the 'deny surface spawn' flag (true for the second batch) forbids the 4+1 case",
        "tags": "(read)",
    }
    # carvers
    C = "world/gen/carver/CaveCarver"
    witness(C, r"nextInt\(15\) != 0\)", "cave chance 1 in 15")
    witness(C, r"nextInt\(super\.random\.nextInt\(super\.random\.nextInt\(40\) \+ 1\) \+ 1\)", "cave count")
    witness(C, r"var56 < 1", "cave min y 1")
    witness(C, r"var38 > 120", "cave max y 120")
    witness("world/gen/carver/Carver", r"super\.complexity = 8", "carver range 8 chunks")
    witness("world/gen/carver/RavineCarver", r"nextInt\(50\) == 0", "ravine chance 1 in 50")
    witness("world/gen/carver/RavineCarver", r"nextInt\(super\.random\.nextInt\(40\) \+ 8\) \+ 20", "ravine y")
    witness("world/gen/carver/NetherCaveCarver", r"nextInt\(5\) != 0\)", "nether cave chance 1 in 5")
    witness("world/gen/carver/NetherCaveCarver", r"nextInt\(super\.random\.nextInt\(super\.random\.nextInt\(10\) \+ 1\) \+ 1\)", "nether cave count")
    R["carvers"] = {
        "source": "Carver, CaveCarver, RavineCarver, NetherCaveCarver (all rewritten by BTW for 16-bit block ids)",
        "range_chunks": 8,
        "overworld_caves": {"chance_per_source_chunk": "1 in 15", "starts_per_chunk": "rand(rand(rand(40)+1)+1)", "start_y": "rand(rand(120)+8)",
                            "big_cave_chance": "1 in 4 (radius factor 1 + rand*6, vertical squash 0.5)", "min_y": 1, "max_y": 120, "lava_below_y": 10,
                            "replaces": ["stone", "dirt", "grass_block"], "skips_column_with_water": True},
        "overworld_ravines": {"chance_per_source_chunk": "1 in 50", "start_y": "rand(rand(40)+8)+20", "vertical_squash": 3.0, "lava_below_y": 10},
        "nether_caves": {"chance_per_source_chunk": "1 in 5", "starts_per_chunk": "rand(rand(rand(10)+1)+1)", "start_y": "rand(128)",
                         "replaces": ["netherrack", "dirt", "grass_block"], "skips_column_with_lava": True, "vertical_squash": 0.5},
        "note": "These are the vanilla 1.6.4 numbers as far as memory of vanilla goes (inferred); BTW only changed the data types. (unknown) whether any constant differs. A port can use vanilla 1.20.1 carver settings and lose nothing BTW-specific, except that strata stone is carved like plain stone.",
        "tags": "(read) numbers; (inferred) equal to vanilla",
    }
    # dungeons
    D = "world/gen/feature/DungeonFeature"
    witness(D, r"par4 <= 24", "dungeon: chest vs hamper depth 24")
    witness(D, r"iChestJ > 36", "dungeon: iron and gunpowder cut-off 36")
    witness(D, r"iItemID == Item\.REDSTONE\.id && iChestJ > 24", "dungeon: redstone cut-off 24")
    witness(D, r"var2 == 0 \? \"Skeleton\" : \(var2 == 1 \? \"Zombie\" : \(var2 == 2 \? \"Zombie\" : \(var2 == 3 \? \"Spider\"", "dungeon mob odds")
    witness(D, r"nextInt\(4\);\s*return var2 == 0", "dungeon mob roll rand(4)")
    witness(D, r"var6 = 3;\s*int var7 = par2Random\.nextInt\(2\) \+ 2", "dungeon size")
    R["dungeon"] = {
        "source": "DungeonFeature (patched), 8 attempts per chunk",
        "size": "room half-width 2 or 3 on each axis, 3 high; a dungeon needs 1 to 5 doorway gaps; floor is mossy cobblestone 3 in 4 else the block Yarn names STONE_BRICKS (that is cobblestone in vanilla dungeons, (inferred); the same constant is the village wall block), walls the same block",
        "chests": "2 passes of up to 3 tries; a chest spot must have exactly 1 solid side; at y <= 24 the container is a BTW chest, above it a BTW hamper (basket)",
        "spawner_mob_odds": {"skeleton": "1 in 4", "zombie": "2 in 4", "spider": "1 in 4"},
        "loot_rolls": 8,
        "depth_filter": "after loot is rolled, iron ingots and gunpowder are removed if the chest is above y=36 and reduced to 1 if below; redstone is removed above y=24; the enchanted book entry is added to the base table",
        "loot_table": "loot_tables entry world/gen/feature/DungeonFeature (static base table) plus one enchanted book",
        "tags": "(read)",
    }
    # Nether
    N = "world/chunk/NetherChunkGenerator"
    witness(N, r"byte var5 = 32;", "nether lava sea level 32")
    witness(N, r"NETHER_QUARTZ_ORE\.id, 13, Block\.NETHERRACK\.id\)", "quartz vein size 13")
    witness(N, r"nextInt\(108\) \+ 10", "quartz y 10..117")
    witness(N, r"for \(int var8 = 0; var8 < 16; var8\+\+\)\s*\{\s*int var9 = var4 \+ super\.random\.nextInt\(16\);\s*int var10 = super\.random\.nextInt\(108\) \+ 10", "quartz 16 attempts")
    witness(N, r"for \(int var6 = 0; var6 < 8; var6\+\+\)", "8 nether springs batch 1")
    witness(N, r"new NetherSpringFeature\(Block\.FLOWING_LAVA\.id, false\)", "nether spring batch 1 deny=false")
    witness(N, r"new NetherSpringFeature\(Block\.FLOWING_LAVA\.id, true\)", "nether spring batch 2 deny=true")
    witness(N, r"for \(int var17 = 0; var17 < 10; var17\+\+\)", "10 glowstone cluster attempts")
    witness(N, r"SOULSAND", "soul sand patches")
    witness(N, r"var15 < 127 - super\.random\.nextInt\(5\)", "nether ceiling bedrock")
    witness("world/gen/feature/GlowstoneFeature", r"var6 < 1500", "glowstone 1500 tries")
    witness("structure/NetherFortressStructure", r"nextInt\(3\) != 0", "fortress 1 in 3")
    witness("structure/NetherFortressStructure", r"getCheckRange\(\) \{\s*return 16;", "fortress range 16")
    R["nether"] = {
        "source": "NetherChunkGenerator (patched), NetherFortressStructure, btw.world.structure.NetherBridgeMapGen, NetherSpringFeature, Glowstone features, NetherCaveCarver",
        "chunk_height": 128, "lava_sea_level": 32,
        "noise_octaves": [16, 16, 8, 4, 4, 10, 16], "noise_scale_xz": 684.412, "noise_scale_y": 2053.236,
        "surface": "netherrack everywhere; in the layers around y=64 a noise test makes gravel patches (one noise) and soul sand patches (the other noise); bedrock at y 0..4 (ragged) and a ragged ceiling 123..127",
        "decoration": [
            "fortress start check for the chunk",
            "8 lava springs at y rand(120)+4 (surface spawning allowed)",
            "fire patches: n = rand(rand(10)+1)+1 per chunk, y rand(120)+4, each tries 64 spots and lights netherrack tops",
            "glowstone blobs: n per chunk (same n), y rand(120)+4, 1500 growth attempts each",
            "glowstone clusters: 10 per chunk, y rand(128)",
            "brown mushroom patch: always (rand(1)==0), y rand(128); red mushroom patch: always, y rand(128)",
            "nether quartz ore: 16 attempts, vein size 13 in netherrack, y rand(108)+10",
            "16 more lava springs at y rand(108)+10 with the deny-surface-spawn flag",
        ],
        "fortress": {"chance_per_16x16_chunk_cell": "1 in 3", "position_in_cell": "(4 + rand(8), 4 + rand(8)) blocks from the cell corner", "check_range_chunks": 16,
                     "spawn_list": [
                         {"mob": "blaze", "weight": 10, "min_group": 2, "max_group": 3},
                         {"mob": "zombie_pigman", "weight": 5, "min_group": 4, "max_group": 4},
                         {"mob": "skeleton", "weight": 10, "min_group": 4, "max_group": 4},
                         {"mob": "magma_cube", "weight": 3, "min_group": 4, "max_group": 4}],
                     "btw_class_spawn_list_note": "btw.world.structure.NetherBridgeMapGen (BTW's own subclass) declares the same four-entry list with intermediary class names; the patched vanilla constructor is the list the biome code reads. Both agree on weights and group sizes for the four rows. (read)",
                     "lava_room": "the 13x13 hall piece with a lava source in the middle gets a BTW dormant soulforge block placed at local (5,6,6); fortress loot is in loot_tables",
                     "tags": "(read)"},
        "difficulty_hooks": "ShouldNetherHaveGloom (hostile difficulty) turns on gloom in the Nether; ShouldWitherSkeletonsSpawnUnderground (hostile) lets wither skeletons spawn outside the Nether; both belong to E7 (player and difficulty systems), not here.",
        "tags": "(read)",
    }
    # End
    witness("world/biome/EndBiome", r"EndermanEntity\.class, 10, 4, 4", "end enderman 10,4,4")
    witness("world/gen/feature/FillerBlockFeature", r"OBSIDIAN", "end pillars from obsidian")
    R["end"] = {
        "source": "EndChunkGenerator (patched), EndBiome, FillerBlockFeature (obsidian pillar with end crystal)",
        "chunk_height": 128, "noise_octaves": [16, 16, 8, 10, 16], "cell": "2 x 4 (33 samples vertical)",
        "decorate": "the End chunk generator just calls Biome.decorate; the End biome uses a separate decorator class (EndBiomeDecorator, vanilla, not patched) that builds the obsidian pillars",
        "pillar": "FillerBlockFeature: radius 1 to 4, height 6 to 37 in obsidian, an end crystal on top of a bedrock block (vanilla behaviour kept; code patched only for 16-bit ids)",
        "end_biome": {"top_block": "dirt", "filler_block": "dirt", "spawns_only": [{"list": "monster", "mob": "enderman", "weight": 10, "min_group": 4, "max_group": 4}]},
        "tags": "(read)",
    }
    # Surface feature rules that BTW changed
    witness("world/gen/feature/DesertWellFeature", r"nextInt\(3\)", "desert well loot basket count 0..2")
    witness("world/gen/feature/DesertWellFeature", r"nextInt\(2\) == 0 \? -2 : 2", "desert well basket corners")
    witness("world/biome/DesertBiome", r"nextInt\(1000\) == 0", "desert well 1 in 1000")
    witness("world/gen/feature/DesertWellFeature", r"BTWItems\.hempSeeds\.id, 0, 1, 4, 5", "desert well loot hemp seeds")
    witness("world/gen/feature/DesertWellFeature", r"GLASS_BOTTLE\.id, 0, 2, 8, 10", "desert well loot bottles")
    R["features"] = {
        "source": "world/gen/feature/* patched classes plus BTW's own btw.world.feature.*",
        "desert_well": {"chance": "1 in 1000 per desert-class chunk (desert and desert hills run Biome.decorate then the well roll)", "extra": "0 to 2 BTW oak bark boxes (baskets) on the well top corners (x,z = +-2 from centre, 2 above the sand), each holding one random stack: hemp seeds 1-4 (weight 5) or glass bottles 2-8 (weight 10)", "tags": "(read)"},
        "bonus_basket": {"class": "btw.world.feature.BonusBasketGenerator", "behaviour": "BTW's replacement of the bonus chest, called by ServerWorld.placeBonusChest (see world_spawn): drops to the first solid block under the start point, then tries 4 spots (+-3 xz, +-2 y) and puts a BTW oak bark box (basket) holding one golden dung item on the first free spot with solid floor", "tags": "(read)"},
        "silverfish": {"where": "extreme hills and extreme hills edge biome decorate", "rule": "7 attempts per chunk, y rand(64), vein size 8; block depends on depth: y <= 48+rand(2) mid-strata infested stone, y <= 24+rand(2) deep-strata infested stone, otherwise infested stone", "tags": "(read)"},
        "emeralds": {"where": "extreme hills and extreme hills edge", "rule": "3 + rand(6) single-block attempts per chunk, y rand(28)+4, only replaces plain stone; strata variant by the same 48 / 24 rule as ores", "tags": "(read)"},
        "jungle": {"extra": "100 extra sugar cane tries per chunk (jungle and jungle hills)", "tree_pick": "1 in 10 big tree; else 1 in 2 jungle bush; else 1 in 3 giant jungle tree (height 10 + rand(20)); else standard jungle tree (4 + rand(7) tall, vines and cocoa)", "tags": "(read)"},
        "swamp": {"tree": "always oak", "extra": "slimes may spawn on the surface (canSlimesSpawnOnSurface); grass and foliage colour is darker (mix of the climate colour and 0x4E0E4E-style constant 5115470)", "tags": "(read)"},
        "desert": {"extra": "lightning can strike here even though it never rains (canLightningStrikeInBiome)", "tags": "(read)"},
        "snow_and_rain": {"rule": "Biome.canSnowAt returns the biome's 'snow enabled' flag only (no temperature or height test); canRainInBiome is false for snow-enabled biomes; lightning needs rain, except in deserts", "tags": "(read)"},
        "giant_trees": {"rule": "after a 2x2 giant tree is built, up to four stump blocks are made by setting log metadata |= 12 (all-bark) at the four trunk bases when the log already has the tree's own metadata", "tags": "(read)"},
        "oak_tree_note": "worldgen trees (oak, birch, spruce, pine, big oak, jungle) use the vanilla feature classes patched only for block ids and height 128 or 256; BTW's own grower classes below are what saplings use. (read)",
        "tags": "(read)",
    }
    # Structures
    V = "structure/VillageStructure"
    witness(V, r"super\.distance = 32;\s*super\.field_4973 = 8;", "village spacing 32 / min 8")
    witness(V, r"10387312", "village seed salt")
    witness("structure/TempleStructure", r"14357617", "temple seed salt")
    witness("structure/TempleStructure", r"super\.distance = 32;\s*super\.field_4960 = 8;", "temple spacing 32 / min 8")
    witness("structure/StrongholdStructure", r"super\.count = new ChunkPos\[3\];\s*super\.distance = 32\.0;\s*super\.spread = 3;", "stronghold 3 rings 32 spread 3")
    witness("structure/MineshaftStructure", r"super\.chance = 0\.01;", "mineshaft chance 0.01")
    witness("structure/MineshaftStructure", r"nextInt\(80\) < Math\.max", "mineshaft distance ramp")
    witness("structure/class_50", r"BTWBlocks\.carrotCrop\.id", "village crops")
    witness("structure/class_50", r"case 1:\s*super\.secondaryCropBlockID = Block\.POTATOES\.id", "village potato crop")
    witness("structure/class_50", r"super\.abandonmentLevel = 2", "village abandonment 2")
    witness("structure/class_50", r"super\.abandonmentLevel = 1", "village abandonment 1")
    witness("world/gen/class_3", r"swampBiomeList\.contains\(biome\)", "temple biome lists")
    witness("structure/class_1254", r"0\.6F, 0, 0, 0, 2, 1, var8, BTWBlocks\.web\.id", "mineshaft cobwebs 0.6")
    witness("structure/StructurePiece", r"damageContainerItems", "damaged container loot")
    R["structures"] = {
        "source": "structure/* patched classes (Yarn names where they exist, intermediary class_NN otherwise)",
        "village": {"spacing_chunks": 32, "min_separation_chunks": 8, "seed_salt": 10387312,
                    "biomes": "set by vanilla static list (plains, desert); BTW does not change it (unknown exact list: unpatched static)",
                    "crops": "primary crop is always BTW wheat; secondary crop is rolled per village: rand(N) where N = difficulty parameter VillageSecondaryCropChance; 1 = potatoes, 2 = BTW carrots, otherwise wheat",
                    "abandonment": "level 2 (abandoned) inside the hardcore-spawn 'abandoned village radius' of the world spawn, level 1 (partly abandoned, secondary crop forced to wheat) inside the larger partial radius, else 0; radii come from HardcoreSpawnUtils (E7). Hostile difficulty: ShouldStructuresBeAbandoned and AbandonedStructureRangeMultiplier 0.6666",
                    "piece_swaps": "doors become BTW wooden doors, torches become BTW finite unlit torches, ladders become BTW ladders, farmland and soil become BTW farmland and loose dirt, crops become BTW wheat or carrot, cobwebs become BTW webs, the blacksmith chest becomes a BTW hamper with BTW loot (see loot_tables class_49), bookshelves and fences unchanged",
                    "tags": "(read)"},
        "scattered_features": {"spacing_chunks": 32, "min_separation_chunks": 8, "seed_salt": 14357617,
                               "kinds": ["desert temple", "jungle temple", "witch hut"],
                               "pick": "BTW's start class (class_3) builds one piece: a witch hut if the biome is in its swamp list, a desert temple if in the desert list, a jungle temple if in the jungle list; in flat worlds the choice follows the flat-world flags. Lists are filled in Biome clinit: desert, desert hills; jungle, jungle hills; swampland.",
                               "witch_hut": "2 extra persistent witches when built (3 until one has been placed in this hut), 20 position tries each inside the hut's 16x16 chunk square, using BTW's worldgen spawn behaviour for witches; plus one BTW wicker basket holding one random stack: hemp seeds 1-4 (weight 5), glass bottles 2-8 (weight 10), red mushrooms 5-16 (weight 5)",
                               "temple_loot": "desert temple (class_5) and jungle temple (class_6) use BTW hampers (damaged items) and BTW loot lists; jungle temple also gets a BTW dragon vessel, hand crank and aesthetic block",
                               "tags": "(read)"},
        "stronghold": {"count": 3, "distance": 32.0, "spread": 3, "biomes": ["desert", "forest", "extreme_hills", "swampland", "taiga", "ice_plains", "ice_mountains", "desert_hills", "forest_hills", "extreme_hills_edge", "jungle", "jungle_hills"], "check_range_chunks": 16,
                       "pieces": "library (class_19) uses BTW ladders; stone-brick selector (class_25) can place infested stone brick, infested mossy and cracked infested brick; other pieces use BTW ladders", "tags": "(read)"},
        "mineshaft": {"chance_per_chunk": 0.01, "distance_rule": "also requires rand(80) < max(|chunkX|, |chunkZ|), so none within about 0 to 80 chunks of the origin and more further away", "corridor_changes": "cobwebs: 0.6 chance per cell in the side strip, 0.1 and 0.05 on pillar tops, BTW web block; torches are BTW finite unlit torches (metadata 8)", "tags": "(read)"},
        "fortress": "see nether.fortress",
        "all_structures": "StructurePiece container helper: chest becomes the BTW hamper or chest named by the piece, and every damageable item rolled into it gets random damage (damageContainerItems)",
        "tags": "(read)",
    }
    # Spawn engine
    witness("entity/MobSpawnerHelper", r"var6 = 24\.0|getClosestPlayer\(var26, var27, var28, 24\.0\)", "no spawn within 24 of a player")
    witness("entity/MobSpawnerHelper", r"getMaxSpawnLimit\(\)", "worldgen spawn loop uses biome spawn probability")
    witness("world/biome/Biome", r"getMaxSpawnLimit\(\) \{\s*return 0\.1F", "spawn probability 0.1 per loop")
    witness("entity/MobSpawnerHelper", r"canMobsSpawnOn", "spawn floor uses block.canMobsSpawnOn")
    witness("entity/MobSpawnerHelper", r"WitchSpawnBehavior", "witch worldgen spawn behaviour")
    witness("entity/MobSpawnerHelper", r"countEntitiesThatApplyToSpawnCap", "spawn cap counting")
    R["spawn"] = {
        "source": "MobSpawnerHelper (patched), EntityCategory, Biome.getSpawnEntries, structure spawn lists",
        "worldgen_animals": "while rand < Biome.getMaxSpawnLimit() (0.1 for every biome here) a creature group is spawned in the chunk: entry by weight from the biome 'creature' list, group size min + rand(1 + max - min); each member tries 4 jitters of +-4; placement needs the entry's worldgen spawn behaviour to allow it (BTW hook: SpawnBehavior; default allows, witches use WitchSpawnBehavior)",
        "ticking_spawner": "runs over the active-chunk list (BTW's own list, not vanilla 'loaded chunks'); a category is only tried if its entity count <= cap * activeChunks / 256; one random position per chunk (y up to the highest non-empty section); a spawn needs: not solid, right medium (water creatures need fluid with fluid below and a free block above), and the block below says canMobsSpawnOn; no player within 24 blocks; up to 3 groups of 4 jitters of +-5 horizontally; vertical offset comes from the block below (mobSpawnOnVerticalOffset)",
        "light_and_other_checks": "the light level, difficulty and mob-specific checks are in each entity's canSpawn, which belongs to E5 (mobs); not read here (unknown)",
        "tags": "(read)",
    }
    # world spawn point and bonus basket (ServerWorld, patched)
    SW = "server/world/ServerWorld"
    witness(SW, r"getBiomes\(\);", "world spawn: biome list from the biome source")
    witness(SW, r"method_3855\(x, z, 1024, var3, var4\)", "world spawn: search radius 1024")
    witness(SW, r"var4\.nextInt\(64\) - var4\.nextInt\(64\)", "world spawn: random walk +-63")
    witness(SW, r"\+\+var9 == 1000", "world spawn: 1000 tries")
    witness(SW, r"BonusBasketGenerator\(\);\s*for \(int var2 = 0; var2 < 10; var2\+\+\)", "bonus basket: 10 tries")
    witness(SW, r"nextInt\(6\) - super\.random\.nextInt\(6\)", "bonus basket: +-5 around spawn")
    witness("world/gen/feature/BonusChestFeature", r"Block\.CHEST\.id", "vanilla bonus chest still patched")
    R["world_spawn"] = {
        "source": "ServerWorld.createSpawnPositionLocked, placeBonusChest (patched), LayeredBiomeSource",
        "world_spawn_search": "asks the biome source for a random spot within 1024 blocks of the origin whose biome is in the biome source's spawn biome list, then random-walks up to 1000 times (+-63 blocks per step in x and z) until the biome is in the list and the dimension says the block is spawnable. If none is found it logs 'Unable to find spawn biome' and uses the walk end point. The spawn y is the dimension's average y level. (read) The spawn biome list itself is the vanilla list (initialised outside the patched constructor), (unknown) exact members; vanilla 1.6.4 uses forest, plains, taiga, taiga hills, forest hills, jungle, jungle hills. (inferred)",
        "bonus_chest": "with the bonus-chest option the BTW basket generator runs instead of the vanilla chest: up to 10 tries at spawn +-5 blocks, start y = surface + 1; see features.bonus_basket for what it places. The vanilla BonusChestFeature class is still patched but no longer called by this code path. (read)",
        "lightning": "ServerWorld also has a BTW method that picks the highest block of given types within a radius as the lightning strike target (used by lightning rods); numbers not read, belongs to E8. (unknown)",
        "tags": "(read)",
    }
    # per-feature table: every patched class in world/gen/feature, with the role it has in the code
    GF = "world/gen/feature/"
    witness(GF + "CactusFeature", r"var6 < 10", "cactus 10 tries")
    witness(GF + "CactusFeature", r"1 \+ var2\.nextInt\(var2\.nextInt\(3\) \+ 1\)", "cactus height 1 + rand(rand(3)+1)")
    witness(GF + "DeadbushFeature", r"var7 < 4", "dead bush 4 tries")
    witness(GF + "TallGrassFeature", r"var7 < 128", "tall grass 128 tries")
    witness(GF + "FlowerPatchFeature", r"var6 < 64", "flower patch 64 tries")
    witness(GF + "LilyPadFeature", r"var6 < 10", "lily pad 10 tries")
    witness(GF + "NetherFireFeature", r"var6 < 64", "nether fire 64 tries")
    witness(GF + "PumpkinFeature", r"var6 < 64", "pumpkin 64 tries")
    witness(GF + "SugarcaneFeature", r"var6 < 20", "sugar cane 20 tries")
    witness(GF + "OakTreeFeature", r"nextInt\(4\) \+ 5", "swamp tree height 5-8")
    witness(GF + "BirchTreeFeature", r"nextInt\(3\) \+ 5", "birch height 5-7")
    witness(GF + "PineTreeFeature", r"nextInt\(5\) \+ 7", "pine height 7-11")
    witness(GF + "SpruceTreeFeature", r"nextInt\(4\) \+ 6", "spruce height 6-9")
    witness(GF + "AbstractGiantTreeFeature", r"iTrunkMetadata \| 12", "giant tree stump")
    witness(GF + "FillerBlockFeature", r"nextInt\(32\) \+ 6", "end pillar height 6-37")
    witness(GF + "LakesFeature", r"nextInt\(4\) \+ 4", "lake 4-7 blobs")
    witness(GF + "NetherSpringFeature", r"denySurfaceSpawn", "nether spring flag")
    witness(GF + "SpringFeature", r"var6 == 3 && var7 == 1", "spring 3 stone 1 air")
    witness(GF + "DungeonFeature", r"nextInt\(2\) \+ 2", "dungeon half sizes 2-3")
    witness(GF + "OreFeature", r"airExposureRatio", "ore air exposure")
    witness(GF + "VineFeature", r"var4 < 128", "vine feature scans to y 128")
    R["feature_table"] = [
        {"class": "OreFeature", "role": "ore or dirt or gravel vein", "btw_change": "air-exposure ratio (diamond), strata metadata for strata-aware blocks, 16-bit ids", "see": "ores, terrain.strata"},
        {"class": "LakesFeature", "role": "lake blob", "btw_change": "none visible beyond 16-bit ids (inferred)", "see": "terrain.lakes_and_springs"},
        {"class": "SpringFeature", "role": "water or lava spring in stone", "btw_change": "none visible beyond 16-bit ids (inferred)", "rule": "needs stone above and below, 3 stone sides and 1 air side", "see": "terrain.lakes_and_springs"},
        {"class": "NetherSpringFeature", "role": "lava spring in netherrack", "btw_change": "extra flag 'deny surface spawn' (BTW, so a second batch of springs cannot sit on open surfaces)", "see": "nether"},
        {"class": "NetherFireFeature", "role": "fire patch on netherrack", "rule": "64 tries, +-7 in x and z, +-3 in y", "btw_change": "none visible (inferred)"},
        {"class": "GlowstoneFeature", "role": "glowstone blob under a netherrack ceiling", "rule": "1500 growth tries within 7 in x and z and 11 down; a cell grows only if it has exactly 1 glowstone neighbour", "btw_change": "none visible (inferred)"},
        {"class": "GlowstoneClusterFeature", "role": "same code as GlowstoneFeature (Yarn names the two classes; both patched bodies are identical)", "btw_change": "none visible (inferred)"},
        {"class": "DungeonFeature", "role": "monster room", "btw_change": "stone-brick walls, BTW chest or hamper, depth-filtered loot, mob odds", "see": "terrain.dungeon"},
        {"class": "DesertWellFeature", "role": "desert well", "btw_change": "0 to 2 baskets with seeds or bottles", "see": "features.desert_well"},
        {"class": "BonusChestFeature", "role": "vanilla bonus chest (chest plus torches)", "btw_change": "no longer called; BTW basket generator replaces it", "see": "world_spawn"},
        {"class": "CactusFeature", "role": "cactus patch", "rule": "10 tries, +-7 xz, +-3 y; stack height 1 + rand(rand(3)+1)", "btw_change": "none visible (inferred)"},
        {"class": "DeadbushFeature", "role": "dead bush patch", "rule": "4 tries, +-7 xz, +-3 y", "btw_change": "uses the block's own 'can stay' test (BTW blocks decide)"},
        {"class": "TallGrassFeature", "role": "tall grass or fern patch", "rule": "128 tries, +-7 xz, +-3 y", "btw_change": "uses the block's own 'can stay' test"},
        {"class": "FlowerPatchFeature", "role": "flower or mushroom patch", "rule": "64 tries, +-7 xz, +-3 y; no flower at y 127 in a dimension without sky light", "btw_change": "uses 'can block stay during generate' of the block"},
        {"class": "LilyPadFeature", "role": "lily pad patch", "rule": "10 tries, +-7 xz, +-3 y", "btw_change": "none visible (inferred)"},
        {"class": "VineFeature", "role": "vine column spreader", "rule": "walks up from the start y to 128, jittering +-3 in x and z whenever the cell is not air", "btw_change": "none visible (inferred)"},
        {"class": "SugarcaneFeature", "role": "sugar cane", "rule": "20 tries; needs water next to the block below; height 2 + rand(rand(3)+1)", "btw_change": "BTW roots block at the bottom, BTW cane above; only in registered biomes"},
        {"class": "PumpkinFeature", "role": "pumpkin patch", "rule": "64 tries, +-7 xz, +-3 y, grass below; at most 3 placed", "btw_change": "BTW fresh or carved pumpkin; only in registered biomes"},
        {"class": "FillerBlockFeature", "role": "End obsidian pillar with crystal", "rule": "radius 1-4, height 6-37", "btw_change": "none visible (inferred)"},
        {"class": "AbstractGiantTreeFeature", "role": "2x2 giant jungle tree", "btw_change": "stump blocks (log metadata |= 12 at the four bases)"},
        {"class": "BigTreeFeature", "role": "big oak (branching tree)", "btw_change": "none visible beyond 16-bit ids (inferred)"},
        {"class": "BirchTreeFeature", "role": "birch tree", "rule": "height 5 to 7, log and leaf metadata 2, build limit 256", "btw_change": "none visible (inferred)"},
        {"class": "OakTreeFeature", "role": "swamp tree (this Yarn name is a swamp tree in the code: stands in shallow water)", "rule": "height 5 to 8, vines on the canopy, build limit 128", "btw_change": "none visible (inferred)"},
        {"class": "PineTreeFeature", "role": "tall pine (taiga)", "rule": "height 7 to 11, build limit 128", "btw_change": "none visible (inferred)"},
        {"class": "SpruceTreeFeature", "role": "spruce (taiga)", "rule": "height 6 to 9, build limit 256", "btw_change": "none visible (inferred)"},
        {"class": "JungleTreeFeature", "role": "standard tree with optional vines and cocoa (the biome base class uses the 1-argument form as the default oak; jungle uses the 5-argument form)", "btw_change": "none visible beyond 16-bit ids (inferred)"},
    ]
    return R


LOOT_LABELS = {
    ("world/gen/feature/DungeonFeature", "field_6231"): "monster room (dungeon) base table; the generator adds one enchanted book entry",
    ("structure/class_49", "field_89"): "village blacksmith hamper",
    ("structure/class_5", "lootListArray"): "desert temple chests (BTW hampers, items damaged)",
    ("structure/class_5", "lootedLootListArray"): "desert temple, reduced table used inside the hardcore looted-temple radius (bones, rotten flesh, skull)",
    ("structure/class_6", "field_12"): "jungle temple dispenser arrows",
    ("structure/class_6", "lootListArray"): "jungle temple treasure chest",
    ("structure/class_6", "lootedLootListArray"): "jungle temple, reduced table used inside the hardcore looted-temple radius",
    ("structure/class_1274", "field_6234"): "Nether fortress chest",
    ("structure/class_1284", "lootBasketContents"): "witch hut wicker basket (one random stack)",
    ("world/gen/feature/DesertWellFeature", "lootBasketContents"): "desert well bark box (one random stack)",
}

STRUCT_LABELS = {
    "class_19": "stronghold library (inferred from bookshelves)", "class_24": "stronghold piece with stone brick, slab and ladder (inferred)",
    "class_25": "stronghold stone brick selector (infested bricks)", "class_40": "village church (inferred)", "class_41": "village field, type 1 (inferred)",
    "class_42": "village field, type 2 (inferred)", "class_43": "village lamp post (inferred)", "class_45": "village house (inferred)",
    "class_46": "village house (inferred)", "class_47": "village house with logs (inferred)", "class_48": "village house with glass and stairs (inferred)",
    "class_49": "village blacksmith (BTW loot)", "class_50": "village start piece", "class_52": "village house (inferred)", "class_53": "structure base piece (unclear)",
    "class_56": "village well (inferred)", "class_5": "desert temple", "class_6": "jungle temple", "class_1254": "mineshaft corridor",
    "class_1266": "Nether fortress piece", "class_1267": "Nether fortress lava hall (soulforge added)", "class_1269": "Nether fortress piece",
    "class_1271": "Nether fortress piece", "class_1274": "Nether fortress base piece (holds the chest loot)", "class_1284": "witch hut", "StructurePiece": "base class for all pieces",
}

# Patched classes this file reads rules from, by section.
SECTION_OF = {
    "terrain.overworld, strata, decorator_steps, carvers": ["world/chunk/SurfaceChunkGenerator", "world/biome/BiomeDecorator", "world/gen/carver/Carver",
        "world/gen/carver/CaveCarver", "world/gen/carver/RavineCarver"],
    "nether": ["world/chunk/NetherChunkGenerator", "world/gen/carver/NetherCaveCarver", "structure/NetherFortressStructure",
        "structure/class_1266", "structure/class_1267", "structure/class_1269", "structure/class_1271", "structure/class_1274"],
    "end": ["world/chunk/EndChunkGenerator", "world/biome/EndBiome"],
    "biomes, spawn": ["world/biome/Biome", "world/biome/DesertBiome", "world/biome/ExtremeHillsBiome", "world/biome/SwampBiome", "world/biome/RiverBiome",
        "world/biome/IceBiome", "world/biome/MushroomBiome", "world/biome/BeachBiome", "world/biome/JungleBiome", "world/LayeredBiomeSource"],
    "structures": ["structure/MineshaftStructure", "structure/StrongholdStructure", "structure/TempleStructure", "structure/VillageStructure",
        "structure/StructurePiece", "world/gen/class_3", "structure/class_50", "structure/class_5", "structure/class_6", "structure/class_49",
        "structure/class_1254", "structure/class_1284", "structure/class_19", "structure/class_24", "structure/class_25", "structure/class_40",
        "structure/class_41", "structure/class_42", "structure/class_43", "structure/class_45", "structure/class_46", "structure/class_47",
        "structure/class_48", "structure/class_52", "structure/class_53", "structure/class_56"],
    "world_spawn, features.bonus_basket": ["server/world/ServerWorld"],
}
OUT_OF_SCOPE = {
    "E7 (player systems, difficulty, save data)": [
        "world/level/LevelInfo", "world/level/LevelProperties", "world/level/ReadOnlyLevelProperties", "world/level/storage/AnvilLevelStorage",
        "world/level/storage/LevelStorage", "world/level/storage/LevelStorageAccess", "world/SaveHandler", "world/WorldSaveHandler",
        "world/GameRuleManager", "world/class_1440", "world/chunk/RegionFileFormat", "world/chunk/ThreadedAnvilChunkStorage"],
    "E8 (vanilla changes: engine plumbing, dimension look, structure plumbing)": [
        "world/World", "world/BlockView", "world/DemoServerWorld", "world/chunk/Chunk", "world/chunk/ChunkCache", "world/chunk/ServerChunkProvider",
        "world/dimension/Dimension", "world/dimension/TheEndDimension", "world/dimension/TheNetherDimension", "world/explosion/Explosion",
        "world/biome/BiomeCache", "world/gen/GeneratorConfig", "structure/StructureFeature", "server/world/ServerWorldManager"],
    "later (flat world presets, not part of the BTW world type)": ["world/chunk/FlatChunkGenerator"],
}


def main():
    check = "--check" in sys.argv
    features, defaults, ores = parse_decorator()
    base_ops, base_flags, biomes, regs = parse_biomes()
    caps = parse_caps()
    wood, growers, saplings = parse_trees()
    loot = parse_loot()
    R = rules()

    for t in loot:
        path = t["class"].replace("world_gen_feature_", "world/gen/feature/").replace("structure_", "structure/")
        t["class"] = path
        t["label"] = LOOT_LABELS.get((path, t["field"]), "")
        assert t["label"], ("unlabelled loot table", path, t["field"])

    ore_rows = list(ores)
    ore_rows.append({"block": "nether_quartz_ore", "vein_size": 13, "attempts_per_chunk": 16, "y_shape": "uniform", "y_min": 10, "y_max_exclusive": 118,
                     "air_exposure_ratio": 0.0, "dimension": "nether", "replaces": "netherrack", "decorator_field": "(NetherChunkGenerator.decorateChunk)"})
    for o in ore_rows:
        o.setdefault("dimension", "overworld")
        o.setdefault("replaces", "stone")
    ore_rows.append({"block": "emerald_ore", "vein_size": 1, "attempts_per_chunk": "3 + rand(6)", "y_shape": "uniform", "y_min": 4, "y_max_exclusive": 32,
                     "air_exposure_ratio": 0.0, "dimension": "overworld", "replaces": "stone", "biomes": ["extreme_hills", "extreme_hills_edge"],
                     "decorator_field": "(ExtremeHillsBiome.addEmeralds)", "strata_aware": True})
    ore_rows.append({"block": "infested_stone (strata variants by depth)", "vein_size": 8, "attempts_per_chunk": 7, "y_shape": "uniform", "y_min": 0, "y_max_exclusive": 64,
                     "air_exposure_ratio": 0.0, "dimension": "overworld", "replaces": "stone", "biomes": ["extreme_hills", "extreme_hills_edge"],
                     "decorator_field": "(ExtremeHillsBiome.addSilverfishBlocks)", "strata_aware": True,
                     "note": "block per y: <= 24+rand(2) deep-strata infested stone, <= 48+rand(2) mid-strata, else plain infested stone"})

    # ---- checks
    assert all(b["name"] for b in biomes) and len(biomes) == 23, len(biomes)
    srcs = ["world/biome/Biome"] + [v for v in BIOME_CLASSES.values() if v]
    expected_spawn_rows = sum(len(re.findall(r"new SpawnEntry\(", dump(p))) for p in srcs)
    got_spawn_rows = len([o for o in base_ops if o["op"] == "add_spawn"]) + sum(
        len([o for o in (class_ctor(v) or []) if o["op"] == "add_spawn"]) for v in BIOME_CLASSES.values() if v)
    assert expected_spawn_rows == got_spawn_rows, (expected_spawn_rows, got_spawn_rows)
    ore_calls = len(re.findall(r"this\.(?:generateOre|genModdedOre|method_3850)\(\d+, super\.", dump("world/biome/BiomeDecorator")))
    assert ore_calls == len(ores), (ore_calls, len(ores))
    feat_files = sorted(p for p in DUMP.glob("net_minecraft_world_gen_feature_*.java"))
    table_names = {r["class"] for r in R["feature_table"]}
    file_names = {p.stem.replace("net_minecraft_world_gen_feature_", "") for p in feat_files}
    assert table_names == file_names, (table_names ^ file_names)

    # ---- class accounting: every patched class under world/, structure/, server/world/ is read, a feature, or out of scope, exactly once
    index = json.loads((DUMP / "_index.json").read_text())
    patched = sorted(v.replace("net/minecraft/", "") for v in index.values()
                     if v.startswith(("net/minecraft/world/", "net/minecraft/structure/", "net/minecraft/server/world/")))
    assigned = {}
    for sec, items in SECTION_OF.items():
        for c in items:
            assigned.setdefault(c, []).append("read: " + sec)
    for sec, items in OUT_OF_SCOPE.items():
        for c in items:
            assigned.setdefault(c, []).append("out of scope: " + sec)
    for c in patched:
        if c.startswith("world/gen/feature/"):
            assigned.setdefault(c, []).append("read: feature_table")
    unassigned = [c for c in patched if c not in assigned]
    twice = [c for c, v in assigned.items() if len(v) > 1]
    stale = [c for c in assigned if c not in patched]
    assert not unassigned, ("patched but not assigned", unassigned)
    assert not twice, ("assigned twice", twice)
    assert not stale, ("assigned but not patched", stale)

    out = {
        "meta": {
            "kind": "worldgen", "generated_by": "tools/extract_worldgen.py (after tools/extract_worldgen_dump.py)", "source_version": "BTW CE 3.1.1 (CC BY 4.0)",
            "source": "BTW's patched vanilla world, biome, feature, structure and spawn classes (output-server-release.patch, names via Legacy Fabric Yarn 1.6.4) and btw.world.*",
            "evidence": "(read) static reading of decompiled code, no game run. Items marked (inferred) are reasoning, (unknown) were not checked.",
            "naming": "Yarn 1.6.4 constant STONE_BRICKS is cobblestone and STONE_BRICK the carved stone brick (inferred from village and dungeon use). Vanilla blocks and mobs in lowercase snake case from the 1.6.4 constant names (gravel_block, sand_block, stone_brick...); BTW mobs and items get a btw: prefix; BTW blocks keep their BTWBlocks field name (see data/blocks.json)",
            "units": "y is a block height in the 1.6.4 world (128 high, sea level 63). attempts_per_chunk counts feature tries per chunk",
            "note": "This file records what BTW does. For vanilla parts BTW did not patch (plains, forest, taiga, ocean and Nether biome constructors, the vanilla biome layers, vanilla village and stronghold piece layouts) the vanilla 1.20.1 data already exists and nothing here overrides it. Where a class was patched only to widen block ids (carvers, terrain noise, most tree features) the rules say so and the equality with vanilla is (inferred).",
            "yarn_caveat": "Yarn 1.6.4 names a few classes against their code (OakTreeFeature is a swamp tree, JungleTreeFeature the standard tree, EntityCategory 'hostile' flag is the peaceful flag). The roles in this file come from the code, not the names.",
        },
        "ores": ore_rows,
        "decorator_defaults": {"per_chunk": defaults, "features": features, "source": "BiomeDecorator constructor"},
        "biomes": {"base_constructor": {"ops": base_ops, **base_flags}, "list": biomes, "feature_registrations": regs,
                   "notes": ["snow_enabled is BTW's use of the vanilla 'enable snow' flag (Yarn 1.6.4 calls it 'mutated'); such biomes never rain; canSnowAt in BTW returns only this flag",
                             "map_color is the debug map colour; tint_color is an old colour field (grass and foliage colours come from temperature and rainfall, or the swamp mix)",
                             "constructor_ops run after the base constructor in order; clear_spawns empties the list built so far",
                             "classes whose constructor BTW did not patch (constructor_patched_by_btw=false) keep the vanilla 1.6.4 constructor; their decorator and spawn numbers are not in the patch (unknown here, use vanilla)",
                             "the registrations list is how BTW tells sugar cane, pumpkins, villages and scattered features which biomes they may use"]},
        "spawn": {"categories": caps, **R["spawn"]},
        "terrain": {"overworld": R["overworld_terrain"], "strata": R["strata"], "decorator_steps": R["decorator_steps"],
                    "lakes_and_springs": R["lakes_and_springs"], "carvers": R["carvers"], "dungeon": R["dungeon"]},
        "nether": R["nether"], "end": R["end"], "features": R["features"], "feature_table": R["feature_table"], "structures": R["structures"],
        "world_spawn": R["world_spawn"],
        "trees": {"worldgen": R["features"]["oak_tree_note"], "wood_types": wood, "sapling_growers": growers, "saplings": saplings,
                  "shapes": {
                      "StandardTreeGrower (oak, birch, jungle)": "trunk height h = min + rand(max-min+1); the lowest trunk block is the stump; leaves fill the top 4 layers, from the top down with radius 1, 1, 2, 2 (integer maths on 1 - offset/2); a corner cell is placed with 50% chance and never on the top layer; world-gen clearance check uses radius 2 around the top three layers; grass or dirt under the trunk becomes dirt; jungle variant adds vines (2 in 3 chance per trunk side per block, 1 in 4 per canopy edge, hanging up to 4) and cocoa pods (1 in 5 trees taller than 5)",
                      "TaigaTreeGrower (spruce)": "cone: leaf layers grow and shrink in rings of radius 0 to 3 from the top down; trunk is h minus rand(3) tall; lowest block stump",
                      "TaigaPineTreeGrower (pine)": "cone from the top down to a start layer set by the height, ring radius growing to at most 1 + rand(cone layers + 1) and shrinking once near the start layer; trunk h-1; build height limit 128",
                      "SwampTreeGrower": "like the standard tree with canopy radius 2 over 4 layers, can start in up to 1 block of water (world gen walks down through water), vines on the canopy",
                      "BigTreeGrower (big oak)": "branching tree: a seeded sub-random builds a trunk of the chosen height and radial leaf clusters on branches (same algorithm family as the vanilla big tree); height limit min..max as listed; not tabulated further (unknown details)",
                      "JungleTreeGrower (2x2 sapling)": "2x2 trunk with branches and vines, height min + rand(max-min); not tabulated further (unknown details)",
                      "BushGrower": "single log with a 3-layer leaf blob radius 2,1,0 (corners 50%); only runs where the sapling can stay"},
                  "grower_notes": [
                      "every BTW grower makes the lowest trunk block a stump (all-bark log metadata 12 to 15 for that wood)",
                      "world generation uses the vanilla tree feature classes (see feature_table); the BTW growers run when a sapling grows, with an 'is world gen' flag that widens the clearance check",
                      "a sapling picks one of its growers by the weights in `saplings`"],
                  "tags": "(read)"},
        "loot_tables": loot,
        "structure_block_usage": {"labels": STRUCT_LABELS, "btw_refs_per_class": structure_block_usage(),
                                  "note": "counts of BTWBlocks and BTWItems references inside each patched structure class; labels marked (inferred) come from the block palette"},
    }
    btw_world = {}
    for f in sorted((SRC / "world").rglob("*.java")):
        rel = str(f.relative_to(SRC / "world"))
        if "feature/trees/" in rel:
            sec = "trees (sapling growers; heights, wood types and sapling weights parsed, shapes summarised)"
        elif rel.startswith("structure/"):
            sec = "nether.fortress (spawn list and helper methods)"
        elif rel.startswith("feature/Bonus"):
            sec = "features.bonus_basket"
        elif rel in ("BTWDifficulties.java", "BTWWorldData.java", "BeaconRespawnValidationResult.java", "AnvilSaveHandlerBTW.java"):
            sec = "out of scope: E7 (difficulty parameters, world data, beacon respawn, save handler)"
        else:
            sec = "UNASSIGNED"
        btw_world[rel] = sec
    assert "UNASSIGNED" not in btw_world.values(), btw_world
    out["meta"]["completeness"] = {
        "btw_world_package_files": btw_world,
        "patched_classes_in_scope_prefixes": len(patched),
        "assigned_to_a_section": len([c for c in patched if any(a.startswith("read") for a in assigned[c])]),
        "assigned_out_of_scope": len([c for c in patched if any(a.startswith("out") for a in assigned[c])]),
        "unassigned": unassigned, "assigned_twice": twice,
        "out_of_scope": OUT_OF_SCOPE,
        "checks": {"biomes_found": len(biomes), "biomes_expected": 23, "spawn_rows_parsed": got_spawn_rows, "spawn_rows_in_source": expected_spawn_rows,
                   "ore_calls_parsed": len(ores), "ore_calls_in_source": ore_calls, "feature_classes": len(file_names), "feature_rows": len(table_names),
                   "witnesses_passed": len(witness_log), "witnesses_failed": 0},
        "tags": "(ran) the script asserts these; a mismatch stops it",
    }
    text = json.dumps(out, indent=1, ensure_ascii=False) + "\n"
    if check:
        cur = OUT.read_text() if OUT.exists() else ""
        print("up to date" if cur == text else "DIFFERS from data/worldgen.json")
        sys.exit(0 if cur == text else 1)
    OUT.parent.mkdir(exist_ok=True)
    OUT.write_text(text)
    print("wrote", OUT, len(text), "bytes; witnesses", len(witness_log), "ok; biomes", len(biomes), "ores", len(ore_rows), "loot tables", len(loot),
          "patched classes", len(patched))


main()
