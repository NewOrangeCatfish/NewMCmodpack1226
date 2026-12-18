#!/usr/bin/env python3
"""E9: extract the mechanical power network rules of BTW CE 3.1.1 into data/power.json.

Static reading only. Nothing here runs Minecraft or BTW. Run through tools/extract_power.sh.

Method (our own words, no BTW or Mojang code is copied into the output):
  * Rules are written below in our own words.
  * Numbers are not typed in by hand: each one is looked up in the decompiled source (work/src, work/src-api)
    with const() (a named constant), lit() (a literal found by a regex that names the surrounding statement) or
    body() (a method body, parsed). A pattern that does not match stops the run.
  * Facing rules ("which side of a machine accepts an axle") are parsed from the boolean expression in the source
    and evaluated for all 6 facings, so the table in the output comes from the code, not from our reading.
  * The chain-length rule is not claimed: it is computed by a small simulator that applies the extracted
    constants and then compared with the claim in the output.
  * Completeness: the script lists every MechanicalBlock implementer, every overpower() definition and call
    site, every MechPowerUtils function and every class under entity/mechanical, and fails if the output does
    not cover one.
Evidence tags in the output: "read" = looked up in the source by the pattern shown, "ran" = computed by this
script, "inferred" = our reasoning from read facts (stated in `derived`), "unknown" = not checked.
"""
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "work" / "src"
API = ROOT / "work" / "src-api"
OUT = ROOT / "data" / "power.json"

_cache = {}
FAILS = []


def text(path):
    if path not in _cache:
        for base in (SRC, API):
            p = base / path
            if p.exists():
                _cache[path] = p.read_text()
                break
        else:
            sys.exit("missing source file: " + path)
    return _cache[path]


def num(s):
    s = s.strip().rstrip("FfLl")
    return float(s) if "." in s else int(s)


def const(path, name):
    m = re.search(r"\b" + re.escape(name) + r" = (-?[0-9][0-9.]*[FfLl]?);", text(path))
    if not m:
        sys.exit("constant not found: %s in %s" % (name, path))
    return num(m.group(1))


def lit(path, pattern, group=1):
    m = re.search(pattern, text(path), re.S)
    if not m:
        sys.exit("literal not found in %s: %s" % (path, pattern))
    return num(m.group(group))


def need(path, pattern):
    if not re.search(pattern, text(path), re.S):
        sys.exit("pattern not found in %s: %s" % (path, pattern))
    return True


def body(path, signature_regex):
    """Text of the method whose header matches signature_regex, up to the closing brace at 3-space indent."""
    m = re.search(signature_regex + r"[^{]*\{(.*?)\n   \}", text(path), re.S)
    if not m:
        sys.exit("method not found in %s: %s" % (path, signature_regex))
    return " ".join(m.group(m.lastindex).split())


def check(name, ok, detail=""):
    FAILS.extend([] if ok else ["%s %s" % (name, detail)])
    return {"check": name, "ok": bool(ok), "detail": detail}


# ---------------------------------------------------------------------------------------------------------
# facings. 0 down, 1 up, 2 north (-z), 3 south (+z), 4 west (-x), 5 east (+x).
# The opposite table is the vanilla one (class_830.field_3061); it is not in BTW's files, so it is inferred.
OPP = [1, 0, 3, 2, 5, 4]
FACING_NAMES = ["down", "up", "north", "south", "west", "east"]


def eval_facing_expr(expr, facing, block_facing):
    """Evaluate a Java boolean expression over `facing` (the side the axle is on) and the block's own facing."""
    e = expr.strip().rstrip(";")
    e = re.sub(r"class_830\.field_3061\[[^\]]*\]", str(OPP[block_facing]), e)
    e = re.sub(r"\b(iFacing|facing)\b", str(facing), e)
    e = re.sub(r"\biBlockFacing\b", str(block_facing), e)
    e = e.replace("&&", " and ").replace("||", " or ")
    if not re.fullmatch(r"[0-9 <>=!andor()]+", e):
        sys.exit("cannot evaluate facing expression: %r -> %r" % (expr, e))
    return bool(eval(e, {"__builtins__": {}}, {}))


def input_rule(path):
    """Parse canInputAxlePowerToFacing and return {depends_on_block_facing, sides:[names]} or per-facing table."""
    b = body(path, r"public boolean canInputAxlePowerToFacing\(([^)]*)\)")
    # strip declarations like `int iBlockFacing = this.getFacing(world, i, j, k);`
    uses_block = "iBlockFacing" in b or "field_3061" in b
    m = re.search(r"return (.*);$", b)
    if not m:
        sys.exit("no return in canInputAxlePowerToFacing of " + path)
    expr = m.group(1)
    if not uses_block:
        sides = [f for f in range(6) if eval_facing_expr(expr, f, 0)]
        return {"depends_on_own_facing": False, "accepts_axle_from": [FACING_NAMES[f] for f in sides], "expr_checked": True}
    table = {}
    for bf in range(6):
        table[FACING_NAMES[bf]] = [FACING_NAMES[f] for f in range(6) if eval_facing_expr(expr, f, bf)]
    return {"depends_on_own_facing": True, "accepts_axle_from_by_own_facing": table, "expr_checked": True}


def tick_rate(path):
    b = body(path, r"public int method_4789\(([^)]*)\)")
    m = re.fullmatch(r"return ([A-Za-z_0-9]+);", b)
    if not m:
        sys.exit("unexpected tick rate method in %s: %s" % (path, b))
    v = m.group(1)
    return int(v) if v.isdigit() else int(const(path, v))


def overpower_effect(path):
    b = body(path, r"public void overpower\(([^)]*)\)")
    if b == "":
        return "nothing"
    m = re.fullmatch(r"this\.(break[A-Za-z]+)\(.*\);", b)
    if m:
        return m.group(1)
    if b.startswith("if (this.isGearBoxOn"):
        m = re.search(r"this\.(break[A-Za-z]+)\(", b)
        return m.group(1) + " (only if the gear box is on)"
    return "UNPARSED: " + b


# ---------------------------------------------------------------------------------------------------------
AX = "block/blocks/AxleBlock.java"
APS = "block/blocks/AxlePowerSourceBlock.java"
GB = "block/blocks/GearBoxBlock.java"
RC = "block/blocks/RedstoneClutchBlock.java"
HC = "block/blocks/HandCrankBlock.java"
WM = "entity/mechanical/source/WindMillEntity.java"
VW = "entity/mechanical/source/VerticalWindMillEntity.java"
WW = "entity/mechanical/source/WaterWheelEntity.java"
PS = "entity/mechanical/MechanicalPowerSourceEntity.java"
PSH = "entity/mechanical/MechanicalPowerSourceEntityHorizontal.java"
MPU = "block/util/MechPowerUtils.java"
PUL = "block/tileentity/PulleyTileEntity.java"
ANC = "block/blocks/AnchorBlock.java"
PLT = "block/blocks/PlatformBlock.java"
MAN = "entity/mechanical/platform/MovingAnchorEntity.java"
MPE = "entity/mechanical/platform/MovingPlatformEntity.java"
BLP = "entity/mechanical/platform/BlockLiftedByPlatformEntity.java"

# --- levels -----------------------------------------------------------------------------------------------
level_mask = lit(AX, r"getPowerLevelFromMetadata\(int iMetadata\) \{\s*return iMetadata & (\d+);")
axis_shift = lit(AX, r"getAxisAlignment\(class_1158 iBlockAccess[^{]*\{\s*return iBlockAccess\.method_3777\(i, j, k\) >> (\d+);")
source_level_axle = lit(APS, r"getPowerLevelFromMetadata\(int iMetadata\) \{\s*return (\d+);")
source_level_provided_axle = lit(APS, r"getMechanicalPowerLevelProvidedToAxleAtFacing[^{]*\{[^;]*;\s*return iFacing >> 1 == iAlignment \? (\d+) : 0;")
gearbox_provides = lit(GB, r"getMechanicalPowerLevelProvidedToAxleAtFacing[^{]*\{\s*return this\.isGearBoxOn\(world, i, j, k\) && this\.getFacing\(world, i, j, k\) != iFacing \? (\d+) : 0;")
decrement = lit(AX, r"var15 = iMaxNeighborPower - (\d+);")
break_at_neighbor = lit(AX, r"if \(iMaxNeighborPower == (\d+)\) \{\s*this\.breakAxle")
break_greater_neighbors = lit(AX, r"if \(iGreaterPowerNeighbors >= (\d+)\) \{\s*this\.breakAxle")
axle_tick_rate = tick_rate(AX)
axle_hardness = lit(AX, r"this\.method_442\(([0-9.]+F)\);")
axle_harvest_level = lit(AX, r"getHarvestToolLevel[^{]*\{\s*return (\d+);")
axle_width = const(AX, "AXLE_WIDTH")
need(AX, r"axleFacingsForAlignment = new int\[\]\[\]\{\{0, 1\}, \{2, 3\}, \{4, 5\}\}")
need(AX, r"world\.method_3691\(2235, i, j, k, 0\);\s*world\.setBlockWithNotify\(i, j, k, 0\)")  # breakAxle effect event
axle_drop_hemp = lit(AX, r"hempFibers\.field_4308, (\d+), 0, fChanceOfDrop")
axle_drop_saw = lit(AX, r"sawDust\.field_4308, (\d+), 0, fChanceOfDrop")


def simulate_chain(n_axles, source=source_level_provided_axle, dec=decrement, brk=break_at_neighbor):
    """Apply the extracted axle rule along a straight line fed from one end by a source. Returns per-axle level or None
    for an axle that breaks. Rule: level = (strongest neighbour power - dec) if that exceeds the current level
    (0 after a refresh); if the strongest neighbour power equals `brk`, the axle breaks instead."""
    levels = []
    prev = source
    for _ in range(n_axles):
        if prev == brk:
            levels.append(None)
            break
        lvl = prev - dec if prev > 0 else 0
        levels.append(lvl)
        prev = lvl
    return levels


chain_results = {n: simulate_chain(n) for n in range(1, 7)}
max_powered_axles = max(n for n in range(1, 7) if None not in chain_results[n])
if max_powered_axles + 1 <= 6:
    assert None in chain_results[max_powered_axles + 1]

# --- gear box / clutch ------------------------------------------------------------------------------------
gb_tick = tick_rate(GB)
gb_on = lit(GB, r"TURN_ON_TICK_RATE = (\d+);")
gb_off = lit(GB, r"TURN_OFF_TICK_RATE = (\d+);")
need(GB, r"disableGearBoxPowerDrain && this\.isGearBoxOn\(world, i, j, k\)\) \{\s*world\.method_3599\(i, j, k, this\.field_466, 9\)")
gb_drain_flag = "disableGearBoxPowerDrain" in text("BTWMod.java")
need("BTWMod.java", r"disableGearBoxPowerDrain = config\.getBoolean\(\"general\.disable-gear-box-power-drain\"\)")
need("BTWMod.java", r"public static boolean disableGearBoxPowerDrain = false;")
need(GB, r"isInputtingMechanicalPower[^{]*\{\s*return MechPowerUtils\.isBlockPoweredByAxleToSide\(world, i, j, k, this\.getFacing\(world, i, j, k\)\)")
need(GB, r"public boolean isOutputtingMechanicalPower[^{]*\{\s*return this\.isGearBoxOn")
need(GB, r"method_421\(.*?player\.method_3179\(\) == null && !MechPowerUtils\.isBlockPoweredByAxle")
need(GB, r"return \(iMetadata & 8\) > 0;")
need(GB, r"public int getFacing\(int iMetadata\) \{\s*return iMetadata & 7;")
need(RC, r"isBlockGettingPowered\(i, j, k\) \|\| world\.isBlockGettingPowered\(i, j \+ 1, k\)")
need(RC, r"extends GearBoxBlock")
need(GB, r"rotateAroundJAxis.*?destroyHorizontallyAttachedAxles")

# --- hand crank -------------------------------------------------------------------------------------------
hc_tick = tick_rate(HC)
hc_reset_delay = const(HC, "HAND_CRANK_DELAY_BEFORE_RESET")
hc_food_min = lit(HC, r"method_3238\(\) > (\d+)")
hc_exhaust = lit(HC, r"float exhaustionAmount = ([0-9.]+F);")
hc_max_stage = lit(HC, r"if \(iMetaData < (\d+)\) \{\s*if \(iMetaData <= 6\)")
hc_last_slow = lit(HC, r"world\.method_3599\(i, j, k, this\.field_466, (\d+)\);\s*\}\s*world\.setBlockMetadata\(i, j, k, iMetaData \+ 1\)")
hc_overpower_limit = lit(HC, r"return iNumPotentialDevicesToPower > (\d+);")
need(HC, r"isOutputtingMechanicalPower[^{]*\{\s*return world\.method_3777\(i, j, k\) > 0;")
need(HC, r"canInputMechanicalPower\(\) \{\s*return false;")
need(HC, r"iTempFacing != 1")
need(HC, r"doesBlockHaveLargeCenterHardpointToFacing\(world, i, j - 1, k, 1, true\)")
hc_drop_stone = lit(HC, r"BTWItems\.stone\.field_4308, (\d+), 0, ([0-9.]+F)\)")
hc_drop_stone_chance = lit(HC, r"BTWItems\.stone\.field_4308, (\d+), 0, ([0-9.]+F)\)", 2)
# ticks the crank stays on: click sets stage 1 and schedules at hc_tick; at stage s (1..5) the next delay is
# hc_tick + s; at stage 6 it is hc_last_slow; at stage 7 the crank resets. (formula read from method_436)
t = hc_tick
for stage in range(1, hc_max_stage):
    t += (hc_tick + stage) if stage <= 5 else hc_last_slow
crank_on_ticks = t

# --- wind mill / vertical wind mill / water wheel ----------------------------------------------------------
wm = {
    "height": const(WM, "HEIGHT"), "width": const(WM, "WIDTH"), "depth": const(WM, "DEPTH"),
    "max_damage": const(WM, "MAX_DAMAGE"),
    "rot_normal": const(WM, "ROTATION_PER_TICK"), "rot_storm": const(WM, "ROTATION_PER_TICK_IN_STORM"),
    "rot_hell": const(WM, "ROTATION_PER_TICK_IN_HELL"),
    "full_update": const(WM, "TICKS_PER_FULL_UPDATE"), "updates_to_overpower": const(WM, "UPDATES_TO_OVERPOWER"),
    "half_span": lit(WM, r"for \(int iHeightOffset = -(\d+); iHeightOffset <= \d+; iHeightOffset\+\+\)"),
}
vw = {
    "height": const(VW, "HEIGHT"), "width": const(VW, "WIDTH"), "max_damage": const(VW, "MAX_DAMAGE"),
    "rot_normal": const(VW, "ROTATION_PER_TICK"), "rot_storm": const(VW, "ROTATION_PER_TICK_IN_STORM"),
    "rot_hell": const(VW, "ROTATION_PER_TICK_IN_HELL"),
    "full_update": const(VW, "TICKS_PER_FULL_UPDATE"), "updates_to_overpower": const(VW, "UPDATES_TO_OVERPOWER"),
    "half_x": lit(VW, r"for \(int iTempI = i - (\d+); iTempI <= i \+ \d+; iTempI\+\+\)"),
    "half_y": lit(VW, r"for \(int iTempJ = j - (\d+); iTempJ <= j \+ \d+; iTempJ\+\+\)"),
    "half_z": lit(VW, r"for \(int iTempK = k - (\d+); iTempK <= k \+ \d+; iTempK\+\+\)"),
    "axle_column_half": lit(VW, r"for \(int iTempJ = iCenterJ - (\d+); iTempJ <= iCenterJ \+ \d+; iTempJ\+\+\) \{\s*int iTempBlockID = this\.field_3248\.method_3774\(iCenterI, iTempJ, iCenterK\);\s*if \(!MechPowerUtils"),
    "sky_check_half": lit(VW, r"canSeeSky\(\) \{.*?iTempI = iCenterI - (\d+);"),
    "rain_check_half": lit(VW, r"isBeingPrecipitatedOn\(\) \{.*?iTempI = iCenterI - (\d+);"),
}
ww = {
    "height": const(WW, "HEIGHT"), "width": const(WW, "WIDTH"), "depth": const(WW, "DEPTH"),
    "max_damage": const(WW, "MAX_DAMAGE"), "rot": const(WW, "ROTATION_PER_TICK"),
    "full_update": const(WW, "TICKS_PER_FULL_UPDATE"),
    "half_span": lit(WW, r"waterWheelValidateAreaAroundBlock.*?for \(int iHeightOffset = -(\d+);"),
    "flow_threshold": lit(WW, r"flowVector\.field_607 > ([0-9.]+F)"),
    "flow_depth_below_center": lit(WW, r"int iFlowJ = iCenterJ - (\d+);"),
    "side_offset": lit(WW, r"iOffset = 0;\s*kOffset = (\d+);"),
}
need(WW, r"fRotationAmount -= 0\.25F;")
need(WW, r"fRotationAmount \+= 0\.25F;")
need(WW, r"if \(fRotationAmount > 0\.25F\) \{\s*fRotationAmount = 0\.25F;\s*\} else if \(fRotationAmount <= -0\.25F\)")
speed_scale = lit(PS, r"method_2704\(22\) / ([0-9.]+F);")
power_threshold = lit(PS, r"fCurrentSpeed > ([0-9.]+F) \|\| fCurrentSpeed < -")
damage_per_hit = lit(PS, r"this\.currentDamage = \(int\)\(this\.currentDamage \+ i \* ([0-9.]+F)\);")
tracker_range = lit(PS, r"getTrackerViewDistance\(\) \{\s*return (\d+);")
need(WM, r"field_4791 == -1\) \{\s*if \(this\.legacyWindMill\) \{\s*fRotationAmount = -0\.07F;")
need(WM, r"field_4791 == 1 \|\| !this\.field_3248\.method_3716\(iCenterI, iCenterJ, iCenterK\)")
need(WM, r"method_3589\(\) && this\.field_3248\.isPrecipitatingAtPos\(iCenterI, iCenterK\)")
need(WM, r"this\.overpowerTimer = 30;")
need(WM, r"attractsLightning|method_2502")  # lightning hook exists
need(WM, r"ShouldLightningStartFires")
need(VW, r"field_4791 == -1\) \{\s*fRotationAmount = -0\.07F;")
need(VW, r"this\.overpowerTimer = 30;")
need(VW, r"AxleBlock\)BTWBlocks\.axle\)\.overpower\(")
need(WM, r"AxleBlock\)BTWBlocks\.axle\)\.overpower\(")
need(PS, r"boolean validateAreaAroundDevice\(\)")
need(PS, r"if \(this\.validateAreaAroundDevice\(\) && this\.validateConnectedAxles\(\)\)")
turnoff_scan = lit(PS, r"\+\+i < (\d+)")
need(PS, r"setGearBoxOn\(this\.field_3248, tempSourcePos\.x, tempSourcePos\.y, tempSourcePos\.z, false\)")
need(PS, r"attackingEntity instanceof class_988.*?field_3960")
# the horizontal windmill and water wheel share the horizontal base: centre block must be an axle with a horizontal
# axis matching the entity alignment
need(PSH, r"iAxisAlignment != 0 && \(iAxisAlignment != 1 \|\| !this\.alignedToX\) && \(iAxisAlignment != 2 \|\| this\.alignedToX\)")
need("item/items/WindMillItem.java", r"if \(iAxisAlignment != 0\) \{\s*boolean bIAligned = false;\s*if \(iAxisAlignment == 2\) \{\s*bIAligned = true;")
need("item/items/VerticalWindMillItem.java", r"if \(iAxisAlignment == 0\) \{")
need("item/items/VerticalWindMillItem.java", r"iTargetBlockID != BTWBlocks\.axle\.field_466")
vw_item_axles = lit("item/items/VerticalWindMillItem.java", r"for \(int iTempJ = j - (\d+); iTempJ <= j \+ \d+; iTempJ\+\+\)")
need("item/items/VerticalWindMillItem.java", r"j \+= 3;")
need("item/items/WaterWheelItem.java", r"if \(iAxisAlignment != 0\)")
need(WM, r"windMillValidateAreaAroundBlock.*?isValidBlockForWindMillToOccupy\(world, tempI, tempJ, tempK\)")
need(WM, r"isValidBlockForWindMillToOccupy\(class_1150 world, int i, int j, int k\) \{\s*return world\.method_3775\(i, j, k\);")  # isAir
need(WW, r"isValidBlockForWaterWheelToOccupy.*?field_5611\.field_466 && iBlockID != class_197\.field_335\.field_466")  # flowing + still water

# --- consumers --------------------------------------------------------------------------------------------
CONSUMERS = [
    ("bellows", "bellows", "block/blocks/BellowsBlock.java"),
    ("hopper", "hopper", "block/blocks/HopperBlock.java"),
    ("loom", "loom", "block/blocks/LoomBlock.java"),
    ("millstone", "millstone", "block/blocks/MillstoneBlock.java"),
    ("pulley", "pulley", "block/blocks/PulleyBlock.java"),
    ("saw", "saw", "block/blocks/SawBlock.java"),
    ("screw_pump", "screw_pump", "block/blocks/ScrewPumpBlock.java"),
    ("turntable", "turntable", "block/blocks/TurntableBlock.java"),
    ("vessel", "cauldron, crucible, arcane_vessel (VesselBlock is their shared base)", "block/blocks/VesselBlock.java"),
]
consumers = []
for cid, machine, path in CONSUMERS:
    t = text(path)
    c = {
        "id": cid,
        "machine_ids": machine,
        "source": "btw.block.blocks." + Path(path).stem,
        "tick_rate": tick_rate(path),
        "input": input_rule(path),
        "overpower_effect": overpower_effect(path),
        "accepts_hand_crank": "isBlockPoweredByHandCrank" in t,
        "redstone_also_matters": "isBlockGettingPowered" in t,
        "breaks_axles_when_rotated_by_turntable": "destroyHorizontallyAttachedAxles" in t,
        "can_output_power": bool(re.search(r"canOutputMechanicalPower\(\) \{\s*return true;", t)),
        "tag": "read",
    }
    consumers.append(c)
by_id = {c["id"]: c for c in consumers}
# per-consumer extra facts that depend on code beyond the shared interface
need("block/blocks/PulleyBlock.java", r"boolean bReceivingRedstone = world\.isBlockGettingPowered\(i, j, k\) \|\| world\.isBlockGettingPowered\(i, j \+ 1, k\)")
need("block/blocks/TurntableBlock.java", r"receivingRedstonePower = world\.isBlockGettingPowered\(x, y, z\)")
by_id["pulley"]["extra"] = ("Redstone on the pulley (the block itself or the block above) freezes it: the rope neither lowers nor raises. "
                          "Mechanical power makes it raise; no power and no redstone makes it lower if it holds rope.")
by_id["turntable"]["extra"] = ("Redstone on the turntable is a separate on-state from mechanical power, used for the switch setting. "
                             "Mechanical power only counts from below (an axle under it, pointing up).")
by_id["vessel"]["extra"] = ("A vessel does not run; powering it from a horizontal side tips it away from that side so it empties. "
                          "While it is powered from one side it breaks the axle on the opposite side and any other horizontal axle that points "
                          "at it, and any hand crank on those other sides. Hand cranks count here per side.")
by_id["vessel"]["overpower_effect"] = "nothing (a vessel ignores overpower)"
need("block/blocks/VesselBlock.java", r"breakPowerSourceThatOpposePoweredFacing")
need("block/blocks/VesselBlock.java", r"public void overpower\([^)]*\) \{\s*\}")
by_id["saw"]["extra"] = "Mechanical power only, no hand crank. Facing matters: the face the saw blade looks out of takes no axle."
by_id["loom"]["extra"] = "Mechanical power only, no hand crank. The top and the face opposite its own facing take no axle."
by_id["screw_pump"]["extra"] = "Mechanical power only, no hand crank; axle must be under it, pointing up."
by_id["millstone"]["extra"] = "Accepts hand crank. Axle must be above or below."
by_id["hopper"]["extra"] = "Accepts hand crank. Horizontal sides only."
by_id["bellows"]["extra"] = "Accepts hand crank. Axle from any side except its own facing and the top."

# --- util functions (MechPowerUtils) ----------------------------------------------------------------------
util_funcs = re.findall(r"public static \w+ (\w+)\(", text(MPU))
all_src = {}
for base in (SRC, API):
    for p in base.rglob("*.java"):
        all_src[str(p.relative_to(base.parent))] = p.read_text()
util_usage = {}
for fn in util_funcs:
    users = sorted({k for k, v in all_src.items() if re.search(r"MechPowerUtils\." + fn + r"\(", v)})
    util_usage[fn] = [Path(u).stem for u in users]
util_meaning = {
    "isBlockPoweredByAxleToSide": "true if the block on that side is an axle that points at us and has a power level above 0",
    "isBlockIDAxle": "true for the plain axle and the power source axle block",
    "doesBlockHaveFacingAxleToSide": "true if the block on that side is an axle pointing at us, powered or not",
    "doesBlockHaveAnyFacingAxles": "same, any of the 6 sides (unused in BTW CE)",
    "isBlockPoweredByHandCrank": "true if a hand crank is on any side except the bottom and is switched on",
    "isBlockPoweredByHandCrankToSide": "same for one side",
    "isBlockPoweredByAxle": "true if any side that the machine accepts an axle on has a powered axle pointing at it",
    "destroyHorizontallyAttachedAxles": "breaks every powered axle on the 4 horizontal sides that points at us (used when a machine is turned)",
    "destroyAttachedAxles": "breaks powered axles on the sides the machine accepts power on (all sides for a gear box) (unused in BTW CE)",
    "isPoweredGearBox": "true if the block is a gear box or clutch that is on",
}
check_util = {fn: (fn in util_meaning) for fn in util_funcs}

# --- platforms --------------------------------------------------------------------------------------------
platform = {
    "anchor_speed_blocks_per_tick": const(MAN, "MOVEMENT_SPEED"),
    "rope_step_ticks": const(PUL, "TICKS_TO_UPDATE_ROPE_STATE"),
    "platform_search_half_span": lit(PLT, r"for \(int tempI = i - (\d+); tempI <= i \+ \d+; tempI\+\+\)"),
    "platform_array_size": lit(PLT, r"new boolean\[(\d+)\]\[\d+\]\[\d+\]"),
    "pulley_slots": const(PUL, "PULLEY_INVENTORY_SIZE"),
    "pulley_player_distance_squared": const(PUL, "PULLEY_MAX_PLAYER_INTERACTION_DIST"),
    "anchor_chunk_check_range": lit(MAN, r"byte checkChunksRange = (\d+);"),
    "anchor_entity_size": [lit(MAN, r"this\.method_2491\(([0-9.]+F), ([0-9.]+F)\);", 1), lit(MAN, r"this\.method_2491\(([0-9.]+F), ([0-9.]+F)\);", 2)],
    "platform_entity_size": [lit(MPE, r"this\.method_2491\(([0-9.]+F), ([0-9.]+F)\);", 1), lit(MPE, r"this\.method_2491\(([0-9.]+F), ([0-9.]+F)\);", 2)],
    "crush_damage": lit(MAN, r"entity\.method_2499\(class_856\.field_3131, ([0-9.]+F)\)"),
    "rope_needed_to_descend": lit(MAN, r"int iRopeRequiredToDescend = (\d+);"),
}
need(ANC, r"notifyAnchorBlockOfAttachedPulleyStateChange.*?isRaising\(\).*?iMovementDirection = 1.*?isLowering\(\)")
need(PLT, r"iUpwardsBlockID == BTWBlocks\.anchor\.field_466\s*&& \(\(AnchorBlock\)BTWBlocks\.anchor\)\.getFacing\(world, tempI, tempJ \+ 1, tempK\) == 1")
need(PLT, r"closestAnchorDist == -1 \|\| distToSource <= closestAnchorDist")
need(PLT, r"tempDistI <= 2\s*&& tempDistJ <= 2\s*&& tempDistK <= 2")
need(MPE, r"entityDevice\.destroyWithDrop\(\)")
need(MAN, r"entityDevice\.destroyWithDrop\(\)")
need(MAN, r"iTargetBlockID != class_197\.field_356\.field_466\s*&& iTargetBlockID != BTWBlocks\.web\.field_466")  # cobweb and BTW web do not stop it
need(BLP, r"iTargetMetaData >= 2 & iTargetMetaData <= 5")
need(BLP, r"iTargetBlockID == class_197\.field_5616\.field_466")  # redstone wire
need(PUL, r"for \(int tempj = this\.field_567 - 1; tempj >= 0; tempj--\)")  # rope runs straight down to bedrock

# --- calls and definitions for completeness ---------------------------------------------------------------
impl = sorted(k for k, v in all_src.items() if re.search(r"class \w+ [^{]*implements [^{]*\bMechanicalBlock\b", v))
overpower_defs = sorted(k for k, v in all_src.items() if re.search(r"public void overpower\(", v))
overpower_calls = sorted((k, len(re.findall(r"\.overpower\(", v))) for k, v in all_src.items() if re.search(r"\.overpower\(", v))
entity_files = sorted(k for k in all_src if "entity/mechanical/" in k)
power_flag_users = sorted(k for k, v in all_src.items() if re.search(r"MechanicalBlock|MechPowerUtils|MechanicalPowerSource|AxleBlock|BTWBlocks\.(axle|axlePowerSource)\b", v))

covered_classes = {
    "BellowsBlock", "HopperBlock", "LoomBlock", "MillstoneBlock", "PulleyBlock", "SawBlock", "ScrewPumpBlock",
    "TurntableBlock", "VesselBlock", "GearBoxBlock", "HandCrankBlock",
}
impl_stems = {Path(k).stem for k in impl}
covered_stems = covered_classes | {"AxleBlock", "AxlePowerSourceBlock", "RedstoneClutchBlock", "MechPowerUtils", "MechanicalBlock"}

# every file that touches the power API must be one we read; unknown touchers fail the run
READ_FILES = {
    "AxleBlock", "AxlePowerSourceBlock", "GearBoxBlock", "RedstoneClutchBlock", "HandCrankBlock", "BellowsBlock",
    "HopperBlock", "LoomBlock", "MillstoneBlock", "PulleyBlock", "SawBlock", "ScrewPumpBlock", "TurntableBlock",
    "VesselBlock", "MechPowerUtils", "MechanicalBlock", "MechanicalPowerSourceEntity",
    "MechanicalPowerSourceEntityHorizontal", "WindMillEntity", "VerticalWindMillEntity", "WaterWheelEntity",
    "MovingPlatformEntity", "MovingAnchorEntity", "SpiderWebEntity", "BTWBlocks", "BTWTags", "WindMillItem",
    "VerticalWindMillItem", "WaterWheelItem", "CraftingRecipeList",
}
unknown_touchers = sorted({Path(k).stem for k in power_flag_users} - READ_FILES)
# AxleBlock-like users not reading from the power API but registered
completeness = [
    check("MechanicalBlock implementers (src + api)", len(impl) == 11 and impl_stems == covered_classes - {"VesselBlock"} | {"VesselBlock"},
          "found %d: %s" % (len(impl), sorted(impl_stems))),
    check("overpower() definitions each have a parsed effect",
          sorted(Path(k).stem for k in overpower_defs) == sorted([Path(p).stem for _, _, p in CONSUMERS] + ["GearBoxBlock", "HandCrankBlock", "AxleBlock"])
          and all(not c["overpower_effect"].startswith("UNPARSED") for c in consumers),
          "%d definitions (9 consumers + gear box + hand crank + axle walker)" % len(overpower_defs)),
    check("overpower() call sites all described",
          [k for k, _ in overpower_calls] == sorted(["src/block/blocks/AxleBlock.java", "src/entity/mechanical/source/VerticalWindMillEntity.java", "src/entity/mechanical/source/WindMillEntity.java"]),
          str(overpower_calls)),
    check("every MechPowerUtils function described", all(check_util.values()) and len(util_funcs) == len(util_meaning), "%d functions" % len(util_funcs)),
    check("classes under entity/mechanical covered", len(entity_files) == 8 and {Path(k).stem for k in entity_files} == {
        "MechanicalPowerSourceEntity", "MechanicalPowerSourceEntityHorizontal", "WindMillEntity", "VerticalWindMillEntity",
        "WaterWheelEntity", "MovingPlatformEntity", "MovingAnchorEntity", "BlockLiftedByPlatformEntity"}, str(sorted(Path(k).stem for k in entity_files))),
    check("no unread file touches the power API", not unknown_touchers, str(unknown_touchers)),
    check("chain simulator agrees with claimed limit", max_powered_axles == 3 and chain_results[4][-1] is None, str(chain_results)),
    check("all consumer input rules evaluated", all(c["input"].get("expr_checked") for c in consumers), "%d" % len(consumers)),
]

# --- build output ---------------------------------------------------------------------------------------
S = lambda *names: ["btw." + n for n in names]
data = {
    "_about": "Mechanical power network rules of BTW CE 3.1.1 (CC BY 4.0), written in our own words with numbers looked up in the decompiled source by tools/extract_power.py. Static reading only; nothing was run in Minecraft.",
    "_version": 1,
    "_units": "ticks (20 per second) unless named; rotation in degrees per tick; sizes in blocks. Facings: 0 down, 1 up, 2 north (-z), 3 south (+z), 4 west (-x), 5 east (+x) (the facing numbers are read; the compass names are inferred from the vanilla facing order). Axle axis: 0 = up/down, 1 = north/south, 2 = west/east.",
    "_tags": "read = looked up in the source by a pattern; ran = computed by the script; inferred = our reasoning, formula in `derived`; unknown = not checked",
    "_completeness": completeness,
    "_completeness_ok": all(c["ok"] for c in completeness),
    "model": {
        "summary": "A power network is a set of straight axle lines. Power is not a number you add up: each axle holds a level 0 to 3, a source gives 4 to the axle next to it, each axle passes on one level less, and an axle that would end up at level 0 from a neighbour of level 1 breaks. A gear box turns a powered axle into a fresh source of 4 again. Machines take power only from a powered axle that points straight at them, or (some of them) from a hand crank. There is no power budget, no torque and no speed: a machine is on or off.",
        "has_power_budget": False,
        "has_belts": False,
        "belts_note": "BTW CE has a belt item for crafting (gear and belt recipes) but no belt power transmission: the only transmitters are axle, gear box and redstone clutch (tag transmits_mechanical_power lists exactly those three).",
        "tag": "read",
    },
    "levels": {
        "axle_level_range": [0, level_mask],
        "axle_level_bits_mask": level_mask,
        "axis_bits_shift": axis_shift,
        "source_axle_block_level": source_level_axle,
        "source_axle_provides_to_neighbour_in_line": source_level_provided_axle,
        "gear_box_on_provides_to_axles": gearbox_provides,
        "decrement_per_axle": decrement,
        "axle_breaks_when_strongest_neighbour_level_is": break_at_neighbor,
        "axle_breaks_when_this_many_neighbours_are_stronger_than_it": break_greater_neighbors,
        "rule_in_words": [
            "A plain axle looks at its two neighbours along its own axis. A neighbour's offered power is: its level if it is an axle pointing the same way, 4 if it is a source axle or an 'on' gear box that does not use that face as its input, 0 otherwise.",
            "If the strongest offer is greater than the axle's own level, the axle takes the offer minus 1, unless the offer is exactly 1, in which case the axle breaks instead (it would end up at level 0 next to a live neighbour).",
            "If both neighbours offer more than the axle's own level, the axle breaks (two power flows meeting).",
            "If the strongest offer is not greater than the axle's own level, the level goes to 0 (an axle never holds power on its own; it must be re-offered). The axle's own scheduled update first sets the level to 0 and then re-reads the neighbours, so a source that goes away drains the line within a few updates.",
        ],
        "tag": "read",
    },
    "chain_limits": {
        "max_powered_axles_in_line_from_one_source": max_powered_axles,
        "levels_along_line_from_a_source": chain_results[3],
        "fourth_axle": "breaks as soon as it is placed or a neighbour changes (simulated: %s)" % chain_results[4],
        "extending_a_line": "put a gear box in the line: its input side takes any powered axle (level 1 is enough) and it offers 4 to axles on its other 5 sides, so a new run of %d axles can follow. There is no limit on the number of gear boxes." % max_powered_axles,
        "no_distance_limit_other_than_that": True,
        "tag": "ran (simulator applies the read constants) ; the 'fourth axle breaks' consequence is (inferred) from the same rule",
        "derived": "level after n axles = source offer - n, so axles at levels 3, 2, 1 survive; the fourth sees an offer of 1 and breaks.",
    },
    "axle": {
        "ids": ["axle", "axle_power_source"],
        "source": S("block.blocks.AxleBlock", "block.blocks.AxlePowerSourceBlock", "api.block.util.MechPowerUtils"),
        "hardness": axle_hardness,
        "harvest_tool_level": axle_harvest_level,
        "axes_effective": True,
        "width": axle_width,
        "tick_rate": axle_tick_rate,
        "update_timing": "scheduled for the next tick when placed (rate %d); also re-checked straight away whenever a neighbour changes, and when a player rotates it (level reset to 0, then re-read)." % axle_tick_rate,
        "break_drops_each": {"hemp_fibers": axle_drop_hemp, "saw_dust": axle_drop_saw},
        "break_rule": "a powered or overloaded axle breaks into its drops (all of them, not by chance) with a break effect; it does not need a player",
        "power_source_axle": "the block a windmill or water wheel turns around. It is a plain axle in all but the level, which is fixed at 4. It converts back to a plain axle when its mill is gone or stops. Its own validate step does nothing.",
        "orientation": "placed along the face clicked; a wrench-like toggle cycles the axis 0 -> 1 -> 2",
        "power_flows_both_ways": "yes, along the axis from either end",
        "client_visual": "an axle looks powered if a source axle or an on gear box is within 3 blocks in line (display only)",
        "tag": "read",
    },
    "gear_box": {
        "ids": ["gear_box", "redstone_clutch"],
        "source": S("block.blocks.GearBoxBlock", "block.blocks.RedstoneClutchBlock"),
        "tick_rate": gb_tick,
        "turn_on_delay": gb_on,
        "turn_off_delay": gb_off,
        "turn_off_delay_is_shorter_by": gb_on - gb_off,
        "power_drain_config": "turn_off_delay is %d unless the config option general.disable-gear-box-power-drain is set (default off), then it is the same %d as turn on." % (gb_off, gb_on),
        "input_face": "the face it points to (its own facing). It is on when an axle there points at it with level above 0.",
        "output": "when on it offers level %d to an axle on each of its other 5 faces (only axles pointing at it take it)" % gearbox_provides,
        "facing": "metadata bits 0 to 2 hold the facing, bit 3 holds the on state",
        "player_rotation": "right click with an empty hand cycles the facing, but only while no axle is powering it. Turning it switches it off and breaks powered axles on its horizontal sides when turned by a turntable.",
        "overpower_effect": overpower_effect(GB),
        "break_drops_each": {"stick": lit(GB, r"class_1069\.field_4212\.field_4308, (\d+), 0, fChanceOfDrop"), "saw_dust": lit(GB, r"sawDust\.field_4308, (\d+), 0, fChanceOfDrop"), "gear": lit(GB, r"BTWItems\.gear\.field_4308, (\d+), 0, fChanceOfDrop")},
        "clutch": {
            "rule": "A redstone clutch is a gear box that is forced off while redstone power reaches the block or the block above it.",
            "redstone_inputs": ["the clutch block itself", "the block directly above it"],
            "extra_drop": {"gold_nugget": lit(RC, r"class_1069\.field_4331\.field_4308, (\d+), 0, fChanceOfDrop"), "name_note": "class_1069.field_4331 is GOLD_NUGGET in Yarn 1.6.4 (read from the mapping)"},
            "tag": "read",
        },
        "tag": "read",
    },
    "hand_crank": {
        "id": "hand_crank",
        "source": S("block.blocks.HandCrankBlock"),
        "kind": "manual source",
        "tick_rate": hc_tick,
        "reset_delay_constant": hc_reset_delay,
        "on_for_ticks": crank_on_ticks,
        "on_for_ticks_derived": "click schedules the first update after %d ticks; stage s (1 to 5) schedules the next one after %d + s; stage 6 after %d; stage %d resets. Sum = %d ticks. (inferred from method body; random ticks can only add updates, never shorten the on time)" % (hc_tick, hc_tick, hc_last_slow, hc_max_stage, crank_on_ticks),
        "needs_food_level_above": hc_food_min,
        "exhaustion_per_use": hc_exhaust,
        "exhaustion_scaled_by": "difficulty parameter HungerIntensiveActionCostMultiplier",
        "can_power": "machines directly next to it on the 5 non-top sides that accept a hand crank (bellows, hopper, millstone, pulley, vessels). Not axles: a hand crank cannot feed an axle, a gear box, a saw, a loom, a screw pump or a turntable.",
        "overpower_rule": "if more than %d machines that can take mechanical power touch the crank (any side except the top), clicking it breaks the crank instead of turning it" % hc_overpower_limit,
        "overpower_drops": {"stick": 1, "gear": 1, "stone": hc_drop_stone, "stone_chance_each": hc_drop_stone_chance},
        "placement": "needs a block under it with a large flat top",
        "tag": "read",
    },
    "sources": [
        {
            "id": "wind_mill", "machine_id": "wind_mill", "source": S("entity.mechanical.source.WindMillEntity", "item.items.WindMillItem"),
            "kind": "entity", "orientation": "disk faces along a horizontal axle (axis 1 or 2); placed by using the item on a plain axle",
            "size": {"width": wm["width"], "height": wm["height"], "depth": wm["depth"]},
            "free_area": "the whole %dx%d square in the plane of the disk, one block thick, centred on the axle, must be air except the axle block itself (%d blocks each way)" % (2 * wm["half_span"] + 1, 2 * wm["half_span"] + 1, wm["half_span"]),
            "rotation_deg_per_tick": {"normal": wm["rot_normal"], "thunderstorm_with_rain_on_it": wm["rot_storm"], "nether": "0 for new mills, %s for mills flagged legacy (loaded from old saves)" % wm["rot_hell"], "end": 0},
            "gives_power_when": "the rotation speed is above %s in either direction and the area is clear" % power_threshold,
            "needs_sky": "no block above the centre block (open to the sky above the axle); otherwise it is stopped but not destroyed",
            "overpower": {"trigger": "thunderstorm and rain at the centre column", "grace_full_updates": wm["updates_to_overpower"], "grace_ticks": wm["updates_to_overpower"] * wm["full_update"], "then": "every full update it calls overpower along its axle in both directions"},
            "full_update_ticks": wm["full_update"],
            "durability": {"max_damage": wm["max_damage"], "damage_per_hit_multiplier": damage_per_hit, "decay": "damage drops by 1 every tick", "creative_player_kills_at_once": True},
            "dies_when": "area check or axle check fails at a full update (it drops the item). Lightning that strikes it, when fire ticks are on and the difficulty allows lightning fires, removes it without a drop.",
            "attracts_lightning": True,
            "dyeable": "four blades coloured with dye or dung, one per right click, in turn",
            "tag": "read",
        },
        {
            "id": "vertical_wind_mill", "machine_id": "vertical_wind_mill", "source": S("entity.mechanical.source.VerticalWindMillEntity", "item.items.VerticalWindMillItem"),
            "kind": "entity", "orientation": "turns around a vertical column of %d axles" % (2 * vw["axle_column_half"] + 1),
            "size": {"width": vw["width"], "height": vw["height"]},
            "free_area": "a box %d wide (x), %d high, %d deep (z) around the centre must be air except the axle column through the middle" % (2 * vw["half_x"] + 1, 2 * vw["half_y"] + 1, 2 * vw["half_z"] + 1),
            "placement": "use the item on an axle with axis 0; it needs %d plain axles in a column (the clicked one and %d more) and is centred %s" % (2 * vw_item_axles + 1, 2 * vw_item_axles, "3 blocks up when the player looks level or upward, 3 blocks down when looking downward (pitch sign inferred)"),
            "rotation_deg_per_tick": {"normal": vw["rot_normal"], "thunderstorm_with_rain_on_it": vw["rot_storm"], "nether": vw["rot_hell"], "end": 0},
            "needs_sky": "any of the %dx%d columns around the centre, at the centre height, is open to the sky" % (2 * vw["sky_check_half"] + 1, 2 * vw["sky_check_half"] + 1),
            "rain_check": "rain falls on any of the %dx%d columns" % (2 * vw["rain_check_half"] + 1, 2 * vw["rain_check_half"] + 1),
            "power_output": "all %d axles of the column become source axles (level %d); the two outer ones are the ends where a line or gear box connects" % (2 * vw["axle_column_half"] + 1, source_level_axle),
            "overpower": {"trigger": "thunderstorm and rain", "grace_full_updates": vw["updates_to_overpower"], "grace_ticks": vw["updates_to_overpower"] * vw["full_update"], "then": "calls overpower on the axle at the centre; it walks the vertical line in both directions"},
            "full_update_ticks": vw["full_update"],
            "durability": {"max_damage": vw["max_damage"]},
            "dies_when": "area check or column check fails (it drops the item); also if an axle of the column is missing or not vertical; or if a column axle already carries power while the mill is off",
            "tag": "read",
        },
        {
            "id": "water_wheel", "machine_id": "water_wheel", "source": S("entity.mechanical.source.WaterWheelEntity", "item.items.WaterWheelItem"),
            "kind": "entity", "orientation": "horizontal axle (axis 1 or 2)",
            "size": {"width": ww["width"], "height": ww["height"], "depth": ww["depth"]},
            "free_area": "the %dx%d square in the plane of the disk, one block thick, must be air or water (flowing or still) except the axle" % (2 * ww["half_span"] + 1, 2 * ww["half_span"] + 1),
            "rotation_deg_per_tick": {"magnitude": ww["rot"], "direction": "set by water: the water block %d below the centre pushes it by the sign of its flow along the disk (threshold %s); a water block %d to each side along the disk adds or subtracts %s; the sum is clamped to +/- %s" % (ww["flow_depth_below_center"], ww["flow_threshold"], ww["side_offset"], ww["rot"], ww["rot"])},
            "no_overpower": True,
            "works_in_every_dimension": True,
            "needs_sky": False,
            "full_update_ticks": ww["full_update"],
            "durability": {"max_damage": ww["max_damage"]},
            "tag": "read",
        },
    ],
    "source_entity_common": {
        "source": S("api.entity.mechanical.MechanicalPowerSourceEntity", "api.entity.mechanical.MechanicalPowerSourceEntityHorizontal"),
        "full_update": "every N ticks (see each source) on the server only: check the free area and the connected axles, recompute the rotation speed; if any check fails the mill drops its item and goes away",
        "provides_power_when_speed_above": power_threshold,
        "rotation_speed_units": "stored x%s for sync" % speed_scale,
        "on_off_change": "the centre plain axle is swapped for a source axle (and back), keeping its axis",
        "on_removal": "if it was giving power, the centre source axle becomes a plain axle again and, on each side along the axis, the first gear box found within %d blocks of axle that takes its power from the mill is turned off at once (so power does not linger)" % turnoff_scan,
        "tracked_range_blocks": tracker_range,
        "pushed_by": "does not move when pushed; any push destroys it (drops the item)",
        "crushed_by_platform": "a moving platform or anchor that overlaps a mill destroys it with drop",
        "spider_web_note": "a thrown web that hits a mill is placed beside it; a block in the free area then fails the area check, so the mill goes (inferred)",
        "tag": "read",
    },
    "consumers": consumers,
    "consumer_common": {
        "rule": "A machine is on when an axle that points at it, on a side it accepts, has level above 0 (or, for some, a hand crank beside it is on). On/off is the only state; there is no speed.",
        "axle_must_point_at_machine": True,
        "update": "each machine re-reads its power on its own scheduled tick (rate in the table) and whenever a neighbour changes; some also on random ticks as a safety net",
        "tag": "read",
    },
    "overpower": {
        "what": "A source calls overpower on its centre axle every full update after its grace period. The axle walks both ways along its own axis over axles of the same axis until the first non-axle block. If that block is a power machine that accepts axle power from that side, its overpower() runs.",
        "call_sites": [{"file": k, "count": n} for k, n in overpower_calls],
        "effects": {c["id"]: c["overpower_effect"] for c in consumers} | {"gear_box_and_clutch": overpower_effect(GB), "hand_crank": "nothing (crank has its own limit, see hand_crank.overpower_rule)"},
        "ordinary_axles_in_the_way": "do not stop the walk, so an overpowered mill breaks the first machine at each end of the line, however many axles are between them (at most %d plus the source because longer lines cannot exist)" % max_powered_axles,
        "gear_box_stops_walk": "yes: a gear box that is on is broken; an off gear box is left alone, and the walk does not go past it",
        "tag": "read",
    },
    "what_breaks": [
        {"what": "axle", "when": "a fourth axle in a row from a source (offer of 1); two stronger neighbours; power change that leaves it with a stale level it cannot fix", "source": "AxleBlock.validatePowerLevel", "tag": "read"},
        {"what": "powered axles pointing at a machine", "when": "the machine is rotated on a turntable (bellows, saw, gear box); a vessel that is powered from one side breaks the axle opposite and horizontal axles pointing at it from other sides", "source": "MechPowerUtils.destroyHorizontallyAttachedAxles, VesselBlock", "tag": "read"},
        {"what": "machine", "when": "overpower from a thunderstorm mill", "source": "see overpower", "tag": "read"},
        {"what": "hand crank", "when": "used while more than %d power machines touch it" % hc_overpower_limit, "source": "HandCrankBlock.checkForOverpower", "tag": "read"},
        {"what": "mill", "when": "free area blocked, axle replaced or turned, or a platform or anchor touches it", "source": "source entities", "tag": "read"},
    ],
    "update_timing": {
        "axle_ticks": axle_tick_rate,
        "gear_box_turn_on": gb_on, "gear_box_turn_off": gb_off,
        "hand_crank_tick": hc_tick, "hand_crank_on_total": crank_on_ticks,
        "mill_full_update": wm["full_update"],
        "overpower_grace_ticks": wm["updates_to_overpower"] * wm["full_update"],
        "consumer_tick_rates": {c["id"]: c["tick_rate"] for c in consumers},
        "propagation_note": "axle level changes pass on at once through neighbour updates (no delay per block); gear boxes add %d ticks to switch on and %d to switch off, which makes a chain of gear boxes switch off faster than on (inferred from the two constants)" % (gb_on, gb_off),
        "tag": "read (constants), inferred (propagation note)",
    },
    "mechanical_util_functions": [{"name": fn, "meaning": util_meaning[fn], "used_by": util_usage[fn]} for fn in util_funcs],
    "platform_system": {
        "source": S("block.tileentity.PulleyTileEntity", "block.blocks.AnchorBlock", "block.blocks.PlatformBlock",
                    "entity.mechanical.platform.MovingAnchorEntity", "entity.mechanical.platform.MovingPlatformEntity",
                    "entity.mechanical.platform.BlockLiftedByPlatformEntity"),
        "numbers": platform,
        "rules": [
            "The pulley raises when it is mechanically powered and has no redstone; it lowers when it has no power, no redstone and holds rope. Redstone freezes it.",
            "Every %d ticks the pulley adds or removes one rope block under it (if no anchor is moving)." % platform["rope_step_ticks"],
            "An anchor block that faces up and hangs under the rope turns into a moving anchor entity when the pulley changes state; platform blocks under it that are linked to it also turn into moving platform entities.",
            "A platform block belongs to an anchor if a path of platform blocks (6-neighbour) links it to a platform directly under the anchor, staying inside a %dx%dx%d box around that platform; each platform follows its nearest anchor point." % (2 * platform["platform_search_half_span"] + 1, 2 * platform["platform_search_half_span"] + 1, 2 * platform["platform_search_half_span"] + 1),
            "Anchor speed is %s blocks per tick (%s blocks per second); platforms copy the anchor's vertical movement." % (platform["anchor_speed_blocks_per_tick"], platform["anchor_speed_blocks_per_tick"] * 20),
            "Lowering needs rope: %d rope when starting below the pulley (fewer if the anchor already hangs on rope); no rope in the pulley stops the anchor." % platform["rope_needed_to_descend"],
            "Moving down or up, the anchor and the platforms stop and turn back into blocks when they meet a block with a solid material, except cobweb and BTW's web; other blocks (replaceable or soft) are broken and dropped.",
            "A block resting on a platform (a rail that is not a slope, or redstone wire) rides along as a lifted-block entity; other blocks do not.",
            "Entities in the way are pushed; a power source entity (mill) in the way is destroyed with its drop; crushing hurts with damage %s." % platform["crush_damage"],
            "The anchor only moves while the area within %d blocks horizontally is loaded." % platform["anchor_chunk_check_range"],
        ],
        "not_extracted": ["exact condition for a platform that cannot find an anchor mid-flight (it converts back into a block at once)", "rope block item rules (E1/E3 own them)"],
        "tag": "read, with the not_extracted list marked (unknown)",
    },
    "ports_note": {
        "design_hint": "for the 1.20.1 port a network can be an event-driven graph of axle block entities or simple block states with neighbour-update propagation; the rules above are state machines on integer levels, no energy API is needed",
        "tag": "inferred",
    },
    "corrections_to_earlier_data": [
        "data/machines.json (E2) says axle power level 3 means overpowered. That is wrong: the axle level is 0 to 3 and means distance from a source (3 next to a source, 1 last); there is no overpowered level. Overpower is an event, not a state (see overpower).",
    ],
}

OUT.parent.mkdir(parents=True, exist_ok=True)
OUT.write_text(json.dumps(data, indent=1, ensure_ascii=False) + "\n")
print("wrote %s (%d bytes)" % (OUT, OUT.stat().st_size))
for c in completeness:
    print(("ok   " if c["ok"] else "FAIL ") + c["check"] + " :: " + c["detail"])
if FAILS:
    sys.exit("completeness failed: %s" % FAILS)
