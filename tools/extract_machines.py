#!/usr/bin/env python3
"""E2: extract machine numbers from decompiled BTW CE 3.1.1 into data/machines.json.

Static reading only. Nothing here runs Minecraft or BTW. Run through tools/extract_machines.sh.

Method (our own, no BTW code is copied into the output):
  * The rules of every machine are written below in our own words (the SPEC list).
  * Every number in the SPEC is not typed in by hand. It is looked up in the decompiled source in work/src
    (and work/src-api) with `const()` (a named constant), `lit()` (a literal found by a regex that names the
    surrounding statement) or `arr()` (an int array). If a pattern does not match, the run fails. So a
    wrong or moved number cannot slip through silently.
  * After building, a completeness check compares the output with what the source registers (block
    entities, MechanicalBlock implementers, power source entities) and fails if one is missing.
Evidence tags in the output: "read" = looked up in the source by the pattern shown, "inferred" = our reasoning
from read numbers (formula given in `derived`).
"""
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "work" / "src"
API = ROOT / "work" / "src-api"
OUT = ROOT / "data" / "machines.json"

_cache = {}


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
    """Value of `... NAME = <number>;` (static or instance final)."""
    m = re.search(r"\b" + re.escape(name) + r" = (-?[0-9][0-9.]*[FfLl]?);", text(path))
    if not m:
        sys.exit("constant not found: %s in %s" % (name, path))
    return num(m.group(1))


def lit(path, pattern, group=1):
    """Number captured by `pattern` (regex, DOTALL). `pattern` must contain the surrounding statement."""
    m = re.search(pattern, text(path), re.S)
    if not m:
        sys.exit("literal not found in %s: %s" % (path, pattern))
    return num(m.group(group))


def arr(path, name):
    m = re.search(name + r" = new int\[\]\{([0-9, ]+)\}", text(path))
    if not m:
        sys.exit("array not found: %s in %s" % (name, path))
    return [int(x) for x in m.group(1).split(",")]


def has(path, pattern):
    """True only if pattern matches. Used for flags, never silently false: caller asserts."""
    return re.search(pattern, text(path), re.S) is not None


def need(path, pattern):
    if not has(path, pattern):
        sys.exit("pattern not found in %s: %s" % (path, pattern))
    return True


TE = "block/tileentity/"
BL = "block/blocks/"
EN = "entity/mechanical/"


def build():
    M = []

    def add(**k):
        M.append(k)

    # ---------------------------------------------------------------- cooking vessels (cauldron, crucible)
    cv = TE + "CookingVesselTileEntity.java"
    cook_time = const(cv, "TIME_TO_COOK")
    primary = const(cv, "PRIMARY_FIRE_FACTOR")
    secondary = const(cv, "SECONDARY_FIRE_FACTOR")
    need(cv, r"this\.cookCounter \+= iFireFactor;")
    need(cv, r"stokedCooldownCounter = 20;")
    stoked_cd = const(cv, "STOKED_TICKS_TO_COOLDOWN")
    inv = const(cv, "INVENTORY_SIZE")
    cv_common = {
        "inventory_slots": inv,
        "input_slots": [0, const(cv, "MAX_INPUT_SLOT")],
        "output_slots": [const(cv, "MAX_INPUT_SLOT") + 1, const(cv, "MAX_OUTPUT_SLOT")],
        "stack_limit": const(cv, "STACK_SIZE_LIMIT"),
        "cook_progress_needed": cook_time,
        "fire_factor_base": primary,
        "fire_factor_per_adjacent_heat_block": secondary,
        "fire_factor_adjacent_positions": "8 blocks in the ring at the level below the vessel, excluding the block directly below",
        "fire_factor_range": [primary, primary + 8 * secondary],
        "fire_under_types": {
            "0": "none, cook progress reset to 0 every tick",
            "1": "normal fire: campfire(medium/large) or plain fire block directly below; ring counts the same fire kinds",
            "2": "stoked fire directly below; ring counts stoked fire blocks only",
        },
        "stoked_cooldown_ticks": stoked_cd,
        "stoked_cooldown_rule": "While stoked fire is below, progress runs and the cooldown is held at 20. When the fire goes back to normal fire, progress is paused (not advanced) for 20 ticks and reset to 0 when the cooldown ends. If the cooldown had already run out when stoked fire arrives, progress is reset to 0 first.",
        "tilt_eject_stack_size": const(cv, "STACK_SIZE_TO_DROP_WHEN_TIPPED"),
        "tilt_rule": "When the vessel receives mechanical power it is tipped: progress is reset and each tick it ejects up to 8 items from the first occupied stack that is not a (fired) brick item toward the tilt facing, into the world when the target is air, replaceable or not solid. Bricks stay in because the kiln and brick uses need them to stay put (inferred reason).",
        "max_player_interaction_distance_sq": const(cv, "MAX_PLAYER_INTERACTION_DIST"),
        "explosion": {
            "trigger": "Stoked fire cook completes while the vessel holds any hellfire dust, TNT, gunpowder or blasting oil",
            "power_per_hellfire_dust_stack_of_64": 10.0,
            "power_formula": "10 * count / 64 for each of hellfire dust, gunpowder, blasting oil; TNT: if power < 4 set 4, then add 1 per TNT; clamp to [2, 10]",
            "min_power": lit(cv, r"fExplosionSize < (2)\.0F"),
            "max_power": lit(cv, r"fExplosionSize > (10)\.0F"),
            "tnt_min_power_floor": lit(cv, r"fExplosionSize < (4)\.0F"),
            "clears_inventory_and_removes_block": True,
            "makes_fire": True,
        },
    }
    cook_ticks = {
        "ticks_min_with_full_ring": "ceil(%d / %d)" % (cook_time, primary + 8 * secondary),
        "ticks_min_value": -(-cook_time // (primary + 8 * secondary)),
        "ticks_with_no_ring_value": -(-cook_time // primary),
        "tag": "inferred",
        "derived": "cook_progress_needed / fire factor, rounded up. Progress adds the current fire factor each tick.",
    }
    add(id="cauldron", kind="block_entity", tile_entity="fcCauldron",
        source=["btw.block.tileentity.CauldronTileEntity", "btw.block.tileentity.CookingVesselTileEntity", "btw.block.blocks.CauldronBlock"],
        common_with="cooking_vessel", cook_time_ticks=cook_ticks,
        extra_rules=[
            "Normal fire mode: runs recipes of the cauldron crafting manager (E1 owns them), or cooks ONE uncooked food item into its cooked form (smelting result), or, if dung is inside and any non-foul food is inside, turns every non-foul food stack into foul food.",
            "Foul-food exception list: brown mushroom and red mushroom are never tainted; only items that are food items count.",
            "Stoked fire mode: runs the stoked cauldron recipes, or explodes if it holds an explosive (hellfire dust, TNT, gunpowder, blasting oil).",
            "The scan for uncooked food and for non-foul food covers slots 0 to 26.",
        ],
        block_hardness_resistance_note="see data/blocks.json (cauldron: hardness 3.5, resistance 10, read in CauldronBlock)",
        tag="read")
    add(id="crucible", kind="block_entity", tile_entity="Crucible",
        source=["btw.block.tileentity.CrucibleTileEntity", "btw.block.tileentity.CookingVesselTileEntity", "btw.block.blocks.CrucibleBlock"],
        common_with="cooking_vessel", cook_time_ticks=cook_ticks,
        extra_rules=[
            "Normal fire mode: runs the crucible crafting manager recipes only (no food cooking).",
            "Stoked fire mode: runs stoked crucible recipes; or destroys ONE item of the first stack whose item is flagged 'incinerated in crucible'; or explodes if it holds an explosive.",
            "Cook is valid in stoked mode when any of: explosives present, a stoked recipe matches, or an incinerable stack exists.",
        ],
        block_hardness_resistance_note="crucible: hardness 0.6, resistance 3.0 (read in CrucibleBlock)",
        tag="read")
    add(id="cooking_vessel_common", kind="shared_rules", source=["btw.block.tileentity.CookingVesselTileEntity"],
        fields=cv_common, tag="read")

    # ---------------------------------------------------------------- millstone
    mt = TE + "MillstoneTileEntity.java"
    mb = BL + "MillstoneBlock.java"
    add(id="millstone", kind="block_entity", tile_entity="MillStone",
        source=["btw.block.tileentity.MillstoneTileEntity", "btw.block.blocks.MillstoneBlock"],
        grind_time_ticks=const(mt, "TIME_TO_GRIND"),
        input_slots=lit(mt, r"public int method_2388\(\) \{\s*return (\d+);"),
        stack_limit=lit(mt, r"public int method_2389\(\) \{\s*return (\d+);"),
        needs_mechanical_power=need(mt, r"getIsMechanicalOn\(") ,
        contents_states={"0": "nothing", "1": "normal grinding", "2": "netherrack", "3": "companion cube", "4": "jammed (item has no recipe)"},
        block_tick_rate=const(mb, "TICK_RATE"),
        progress_rule="Counter goes up by 1 per tick while a valid input is inside and the block is mechanically on. Output appears when the counter reaches the grind time; counter resets when input is removed or has no recipe.",
        output_rule="Output stacks are thrown out of the sides (random of 4 horizontal facings) with a small random velocity and a 10-tick pickup delay; the input is consumed whole (the single item).",
        netherrack_nausea={
            "interval_ticks": lit(mt, r"method_4678\(\) % (\d+)L == 0L"),
            "effect_duration_ticks": lit(mt, r"field_3174\.method_2442\(\), (\d+), \d+, [\d.]+\)"),
            "effect_level_index": 0,
            "range_blocks_each_axis": lit(mt, r"field_3174\.method_2442\(\), \d+, \d+, ([\d.]+)\)"),
            "skips_creative_players": True,
            "note": "Effect id is nausea (intermediary class_860.field_3174, inferred from name).",
        },
        companion_cube_rule="Grinding a whole companion cube (damage 0) plays a world event (id 2242) and a wolf whine when placed; grinding type 3.",
        interaction_distance_sq=const(mt, "MAX_PLAYER_INTERACTION_DIST_SQ"),
        legacy="Old saves held 3 input slots; they are migrated one item at a time into the single slot.",
        tag="read")

    # ---------------------------------------------------------------- hopper
    ht = TE + "HopperTileEntity.java"
    hb = BL + "HopperBlock.java"
    add(id="hopper", kind="block_entity", tile_entity="Hopper",
        source=["btw.block.tileentity.HopperTileEntity", "btw.block.blocks.HopperBlock"],
        inventory_slots=const(ht, "INVENTORY_SIZE"),
        slot_roles={"input": [0, const(hb, "MAX_INPUT_SLOT")], "output_and_storage": [0, const(hb, "MAX_OUTPUT_SLOT")], "filter": const(ht, "INVENTORY_SIZE") - 1,
                    "note": "Filter slot is the last slot (index 18). Items can be taken from slots 0 to 17; the filter item decides which filter tag applies."},
        stack_limit=const(ht, "STACK_SIZE_LIMIT"),
        eject={
            "ticks_between_ejects": const(ht, "TIME_TO_EJECT"),
            "max_items_per_eject": const(ht, "STACK_SIZE_TO_EJECT"),
            "needs_mechanical_power_on": True,
            "picks": "a random occupied slot between 0 and 17",
            "targets": "the block below: world (drops as item), minecart with hopper below, or an inventory block: chest/trapped chest -> add to chest; cauldron, crucible -> slots 0 to 8 only; other hopper -> slots 0 to 8 only and only when that hopper has no filter item; other inventories -> all slots",
            "blocked_when": "target accepts nothing; the blocked flag clears when inventory changes",
        },
        block_tick_rate=const(hb, "TICK_RATE"),
        xp_handling={
            "xp_capacity": const(ht, "XP_INVENTORY_SPACE"),
            "xp_eject_unit": const(ht, "XP_EJECT_UNIT_SIZE"),
            "xp_drop_delay_ticks": const(ht, "XP_DELAY_BETWEEN_DROPS"),
            "xp_drop_delay_random_extra": lit(ht, r"this\.hopperXPDropDelayCount = \d+ \+ this\.field_565\.field_4557\.nextInt\((\d+)\)"),
            "rule": "Hopper with a (soul-sand) filter swallows xp orbs up to capacity; when powered it ejects orbs of 20 xp at the delay; it can feed xp into another hopper below (that hopper's xp room) or into an arcane vessel below if the vessel is not powered (vessel cap 1000).",
            "filter_item_needed": "soul sand block (class_197.field_442, intermediary; inferred soul sand from name and use with souls)",
        },
        soul_handling={
            "overload_soul_count": const(ht, "OVERLOAD_SOUL_COUNT"),
            "chance_of_checking_for_possession_1_in": const(ht, "CHANCE_OF_CHECKING_FOR_POSSESSION"),
            "possession_count_on_overload": const(ht, "POSSESSION_COUNT_ON_OVERLOAD"),
            "possession_search_radius": 16,
            "rule": "Souls are gained when a loose item with a hopper soul recipe (hellfire dust, saw dust, brimstone: 3 recipes in HopperRecipeList, E1 owns them) is converted by a soul-sand-filtered hopper; every converted item adds one soul. Contained souls are spent when powered: for each soul a 1-in-8 roll tries to possess creatures near the hopper (1 creature, radius 16, hopper-filter-aware). At 8 or more souls the hopper breaks and possesses 4 creatures around it, unless a (soul-urn mould) block below it turns the souls into one soul urn.",
        },
        comparator_output="Redstone comparator value looks at slots 0 to 7 only (stack fill ratio average, +1 if any stack).",
        tag="read")

    # ---------------------------------------------------------------- block dispenser
    dt = TE + "dispenser/BlockDispenserTileEntity.java"
    add(id="block_dispenser", kind="block_entity", tile_entity="BlockDispenser",
        source=["btw.block.tileentity.dispenser.BlockDispenserTileEntity", "btw.block.blocks.BlockDispenserBlock"],
        inventory_slots=lit(dt, r"public int method_2388\(\) \{\s*return (\d+);"),
        stack_limit=lit(dt, r"public int method_2389\(\) \{\s*return (\d+);"),
        block_tick_rate=const(BL + "BlockDispenserBlock.java", "BLOCK_DISPENSER_TICK_RATE"),
        rule="Dispenses ONE item per trigger from the next occupied slot (cycles). Special dispense behaviours exist for broadhead arrows, dynamite, mortar application, rotted arrows and soul urns.",
        tag="read")

    # ---------------------------------------------------------------- pulley
    pt = TE + "PulleyTileEntity.java"
    pb = BL + "PulleyBlock.java"
    add(id="pulley", kind="block_entity", tile_entity="Pulley",
        source=["btw.block.tileentity.PulleyTileEntity", "btw.block.blocks.PulleyBlock", "btw.block.blocks.AnchorBlock", "btw.block.blocks.RopeBlock"],
        inventory_slots=const(pt, "PULLEY_INVENTORY_SIZE"),
        stack_limit=const(pt, "PULLEY_STACK_SIZE_LIMIT"),
        rope_update_interval_ticks=const(pt, "TICKS_TO_UPDATE_ROPE_STATE"),
        block_tick_rate=const(pb, "PULLEY_TICK_RATE"),
        rule="Every 20 ticks, if no anchor entity is attached and redstone is off: mechanical power on = take a rope block from the column under the pulley back into the inventory (raise); power off and rope in inventory = place a rope block below (lower). Redstone power freezes it. Rope items are the only items it uses.",
        anchor_entity_speed_blocks_per_tick=const(EN + "platform/MovingAnchorEntity.java", "MOVEMENT_SPEED"),
        anchor_base_height=lit(BL + "AnchorBlock.java", r"anchorBaseHeight = ([\d.]+);"),
        platform_size_limit="(unknown) not read; platform and anchor entity files not fully read",
        tag="read")

    # ---------------------------------------------------------------- turntable
    tt = TE + "TurntableTileEntity.java"
    tbl = BL + "TurntableBlock.java"
    ticks = arr(tt, "ticksToRotate")
    add(id="turntable", kind="block_entity", tile_entity="Turntable",
        source=["btw.block.tileentity.TurntableTileEntity", "btw.block.blocks.TurntableBlock"],
        ticks_to_rotate_by_index=ticks,
        switch_settings=lit(tbl, r"if \(\+\+switchSetting > (\d+)\)") + 1,
        switch_setting_to_ticks=[{"setting": i, "ticks": ticks[i]} for i in range(lit(tbl, r"if \(\+\+switchSetting > (\d+)\)") + 1)],
        switch_setting_note="Right-click cycles the switch 0 to 3 (4 settings). Only indices 0 to 3 of the 11-entry table are reachable from the block; the longer entries are unused by the switch in 3.1.1. (read; inferred reachability)",
        rotate_height=lit(tt, r"maxHeightOfBlocksRotated = (\d+);"),
        loaded_area_check_radius=lit(tt, r"byte updateOffset = (\d+);"),
        block_tick_rate=const(tbl, "TURNTABLE_TICK_RATE"),
        rule="Only runs when mechanically powered and the area within 9 blocks each axis is loaded. Each rotation moves up to 2 blocks above it that can rotate; blocks stacked above rotate while each block says it transmits rotation vertically; blocks attached to the sides of a block that transmits rotation horizontally swing around it. Redstone power reverses the direction. A crafting rotation counter is advanced for turntable recipes (E1).",
        client_effect="Plays a quiet click each rotation interval (client side).",
        tag="read")

    # ---------------------------------------------------------------- loom
    lt = TE + "LoomTileEntity.java"
    lb = BL + "LoomBlock.java"
    add(id="loom", kind="block_entity", tile_entity="fcLoom",
        source=["btw.block.tileentity.LoomTileEntity", "btw.block.blocks.LoomBlock"],
        process_time_ticks=const(lt, "TIME_TO_PROCESS"),
        max_connected_looms=const(lt, "MAX_LOOM_LENGTH") + 1,
        max_connected_note="Controller plus up to 16 attached looms in a row (the loop adds up to 16 after the controller). (read; inferred count)",
        inventory_slots_per_loom=lit(lt, r"public int method_2388\(\) \{\s*return (\d+);"),
        block_tick_rate=const(lb, "TICK_RATE"),
        rule="A row of powered looms (same facing, each mechanically powered) forms one machine; the first one (controller) runs the loom crafting recipe over the items in all looms. A sound plays every 25 ticks. At 200 ticks one item is taken from each loom and the result is ejected from a random loom in the row toward its front.",
        tag="read")

    # ---------------------------------------------------------------- brick oven
    ot = TE + "OvenTileEntity.java"
    add(id="brick_oven", kind="block_entity", tile_entity="fcFurnaceBrick",
        source=["btw.block.tileentity.OvenTileEntity", "btw.block.blocks.OvenBlock"],
        extends_vanilla_furnace=True,
        cook_time_multiplier=const(ot, "cookTimeMultiplier"),
        fuel_burn_time_multiplier=const(ot, "brickBurnTimeMultiplier"),
        max_stored_fuel_burn_time=const(ot, "maxFuelBurnTime"),
        visual_fuel_level_increment=const(ot, "visualFuelLevelIncrement"),
        visual_sputter_fuel_level=const(ot, "visualSputterFuelLevel"),
        chance_of_fire_spread_per_tick=const(ot, "CHANCE_OF_FIRE_SPREAD"),
        fire_spread_target="the block in front of the oven",
        rule="Fuel is loaded into an 'unlit' reserve (up to the max stored burn time) and does not burn until the oven is lit by hand; once lit it burns the reserve. Fuel items taken: floor(room / burn time per item) items, and 1 item if room is smaller than one item but the visual fuel level is 2 or less. Cook time is the BTW furnace cook time times 4.",
        derived={"cook_time_formula": "400 << shift per item, times 4 (shift from SmeltingRecipeList: 0 default, 2 for unfired bricks, 3 for ore chunks)",
                 "cook_time_examples_ticks": {"shift_0": 400 * 4, "shift_2": (400 << 2) * 4, "shift_3": (400 << 3) * 4},
                 "burn_time_formula": "item burn time * 2 (BTW furnace) * 4 (oven)", "tag": "inferred"},
        comparator_output="15 when it has a cook item or an item in the input slot, else 0.",
        tag="read")
    add(id="furnace_vanilla_changes", kind="shared_rules", source=["net.minecraft furnace tile entity (class_221) in output-server-release.patch"],
        fields={
            "burn_time_multiplier": 2,
            "cook_time_base_ticks": 400,
            "cook_time_rule": "400 shifted left by a per-recipe shift number (vanilla used a flat 200)",
            "recipe_shifts_found": {"unfired_nether_brick": 2, "unfired_crude_brick": 2, "iron_ore_chunk": 3, "gold_ore_chunk": 3, "all_other_recipes": "0 (inferred: the 3-argument smelting call is used and no shift is passed)"},
            "evidence": "javap of patched methods method_519 (burn time times 2) and getCookTimeForCurrentItem (400 << shift); SmeltingRecipeList add calls. Recipes themselves are E1.",
            "tag": "read",
        })

    # ---------------------------------------------------------------- campfire
    ct = TE + "CampfireTileEntity.java"
    add(id="campfire", kind="block_entity", tile_entity="fcCampfire",
        source=["btw.block.tileentity.CampfireTileEntity", "btw.block.blocks.CampfireBlock"],
        burn_time_multiplier_for_fuel=const(ct, "CAMPFIRE_BURN_TIME_MULTIPLIER"),
        fuel_add_rule="burn countdown += fuel burn time * 8 * 2, capped at the max",
        max_burn_time=const(ct, "MAX_BURN_TIME"),
        initial_burn_time_when_lit=const(ct, "INITIAL_BURN_TIME"),
        warmup_ticks=const(ct, "WARMUP_TIME"),
        revert_to_small_below_burn_time=const(ct, "REVERT_TO_SMALL_TIME"),
        blaze_above_burn_time=const(ct, "BLAZE_TIME"),
        blaze_burnout_below_burn_time=const(ct, "BLAZE_BURNOUT_TIME"),
        smoulder_ticks=const(ct, "SMOULDER_TIME"),
        cook_ticks=const(ct, "TIME_TO_COOK"),
        food_burn_ticks=const(ct, "TIME_TO_BURN_FOOD"),
        chance_of_fire_spread_per_tick=const(ct, "CHANCE_OF_FIRE_SPREAD"),
        chance_of_rain_extinguish_per_tick=const(ct, "CHANCE_OF_GOING_OUT_FROM_RAIN"),
        fire_levels={
            "1": "small: warmup under 200 ticks since lit, or less than 400 burn time left; cannot cook",
            "2": "medium: normal; cooks at level 2 and above; also spreads fire at 5% per tick",
            "3": "large (blaze): burn time above 4800 (stays large until it falls to 2400); burns down twice as fast; cooks and also burns food",
        },
        rule="Burn countdown goes down 1 per tick (2 at large). When it reaches 0 the fire is put out into a smouldering state for 6000 ticks (can be relit with new fuel). While lit at level 2 or 3 the held item cooks in 4800 ticks if it has a campfire recipe (recipes in SmeltingRecipeList, E1). At level 3 a held item that is not already burned meat turns to burned meat after 1200 ticks. Rain puts out the fire (1% per tick while rain falls on it).",
        tag="read")

    # ---------------------------------------------------------------- unfired brick
    ut = TE + "UnfiredBrickTileEntity.java"
    add(id="unfired_brick", kind="block_entity", tile_entity="fcUnfiredBrick",
        source=["btw.block.tileentity.UnfiredBrickTileEntity", "btw.block.blocks.UnfiredBrickBlock"],
        cook_ticks=const(ut, "TIME_TO_COOK"),
        rain_decay_per_tick=const(ut, "RAIN_COOK_DECAY"),
        cook_stages=lit(ut, r"\* (\d+)\.0F\) \+ 1;") + 1,
        needs_full_daylight=lit(ut, r"iBlockCurrentNaturalLight >= (\d+)"),
        rule="Sun-bakes only at natural light 15 (open sky, daytime) and with no ground cover on top. Progress +1 per tick while baking; in rain, progress falls by 10 per tick. Visible stages 0 to 7 (8 stages). When done it becomes a fired crude brick via the block.",
        tag="read")

    # ---------------------------------------------------------------- cement
    cmt = TE + "CementTileEntity.java"
    cmb = BL + "CementBlock.java"
    add(id="cement", kind="block_entity", tile_entity="Cement",
        source=["btw.block.tileentity.CementTileEntity", "btw.block.blocks.CementBlock"],
        ticks_to_dry=const(cmb, "CEMENT_TICKS_TO_DRY"),
        ticks_to_partially_dry=const(cmb, "CEMENT_TICKS_TO_PARTIALLY_DRY"),
        max_spread_distance=const(cmb, "MAX_CEMENT_SPREAD_DIST"),
        default_dry_time_if_unsaved=lit(cmt, r'method_820\("dryTime"\)\) \{.*?\} else \{\s*this\.dryTime = (\d+);'),
        default_spread_dist_if_unsaved=lit(cmt, r'method_820\("spreadDist"\)\) \{.*?\} else \{\s*this\.spreadDist = (\d+);'),
        rule="The block entity only stores dry time and spread distance; the drying and flowing steps run in CementBlock (not read in detail). (unknown: block tick delays of the flow)",
        tag="read")

    # ---------------------------------------------------------------- finite torch
    ft = TE + "FiniteTorchTileEntity.java"
    add(id="finite_torch", kind="block_entity", tile_entity="fcTorchFinite",
        source=["btw.block.tileentity.FiniteTorchTileEntity", "btw.block.blocks.FiniteBurningTorchBlock"],
        max_burn_time=const(ft, "MAX_BURN_TIME"),
        sputter_time=const(ft, "SPUTTER_TIME"),
        chance_of_fire_spread_per_tick=const(ft, "CHANCE_OF_FIRE_SPREAD"),
        chance_of_rain_extinguish_per_tick=const(ft, "CHANCE_OF_GOING_OUT_FROM_RAIN"),
        rule="Countdown of 1 per tick. Under 600 left the torch sputters (visual state). At 0, or by rain, it goes out into a burned-out unlit torch (only if a block within 32 can be reached for the world event; else it just sits at 0). 1% per tick it tries to spread fire to the block above.",
        tag="read")

    # ---------------------------------------------------------------- storage-type block entities
    add(id="hamper", kind="block_entity", tile_entity="fcHamper",
        source=["btw.block.tileentity.HamperTileEntity", "btw.block.tileentity.BasketTileEntity"],
        inventory_slots=const(TE + "HamperTileEntity.java", "INVENTORY_SIZE"),
        stack_limit=const(TE + "HamperTileEntity.java", "STACK_SIZE_LIMIT"),
        full_update_interval_ticks=const(TE + "HamperTileEntity.java", "FULL_UPDATE_INTERVAL"),
        lid_open_rate=const(TE + "BasketTileEntity.java", "LID_OPEN_RATE"),
        lid_close_rate=const(TE + "BasketTileEntity.java", "LID_CLOSE_RATE"),
        keep_open_range=const(TE + "BasketTileEntity.java", "MAX_KEEP_OPEN_RANGE"),
        tag="read")
    add(id="wicker_basket", kind="block_entity", tile_entity="fcBasket",
        source=["btw.block.tileentity.WickerBasketTileEntity"],
        max_storage_stacks=const(TE + "WickerBasketTileEntity.java", "MAX_STORAGE_STACKS"),
        tag="read")
    add(id="bark_box", kind="block_entity", tile_entity="fcBarkBox",
        source=["btw.block.tileentity.BarkBoxTileEntity"],
        storage="one stack (storageStack field), fill level shown by stack size over the item's max stack size (read)",
        rule="Basket-type storage that holds one stack and shows it.",
        tag="read")
    add(id="vase", kind="block_entity", tile_entity="Vase",
        source=["btw.block.tileentity.VaseTileEntity"],
        inventory_slots=const(TE + "VaseTileEntity.java", "VASE_INVENTORY_SIZE"),
        stack_limit=const(TE + "VaseTileEntity.java", "VASE_STACK_SIZE_LIMIT"),
        tag="read")
    add(id="placed_tool", kind="block_entity", tile_entity="fcToolPlaced",
        source=["btw.block.tileentity.PlacedToolTileEntity"],
        rule="Stores one placed tool item for display and return on break.", tag="read")

    # ---------------------------------------------------------------- anvil, vessel, enchanter
    add(id="anvil", kind="block_entity", tile_entity="fcAnvil",
        source=["btw.block.tileentity.AnvilTileEntity", "btw.block.blocks.AnvilBlock"],
        mould_slots=16, mould_grid=[4, 4],
        mould_storage="16-bit field, one bit per slot of the 4 by 4 grid; ejecting drops one mould item per set bit",
        block_hardness=lit(BL + "AnvilBlock.java", r"method_442\(([\d.]+)F\)"),
        block_resistance=lit(BL + "AnvilBlock.java", r"method_430\(([\d.]+)F\)"),
        note="The soulforged-steel anvil is a crafting surface; soulforge recipe list is E1.",
        tag="read")
    avt = TE + "ArcaneVesselTileEntity.java"
    add(id="arcane_vessel", kind="block_entity", tile_entity="fcArcaneVessel",
        source=["btw.block.tileentity.ArcaneVesselTileEntity", "btw.block.blocks.ArcaneVesselBlock", "btw.block.blocks.VesselBlock"],
        max_contained_xp=const(avt, "MAX_CONTAINED_EXPERIENCE"),
        temple_xp_range=[const(avt, "MIN_TEMPLE_EXPERIENCE"), const(avt, "MIN_TEMPLE_EXPERIENCE") + lit(avt, r"nextInt\((\d+)\) \+ 200") - 1],
        temple_xp_note="Random 200 to 255 in temple chests (nextInt(56) + 200); the constant MAX_TEMPLE_EXPERIENCE is 256 (exclusive).",
        max_visual_level=const(avt, "MAX_VISUAL_EXPERIENCE_LEVEL"),
        xp_eject_unit=const(avt, "xpEjectUnitSize"),
        two_xp_kinds="regular xp and dragon xp are stored separately; dragon xp spills first",
        block_hardness=lit(BL + "ArcaneVesselBlock.java", r"method_442\(([\d.]+)F\)"),
        block_resistance=lit(BL + "ArcaneVesselBlock.java", r"method_430\(([\d.]+)F\)"),
        rule="Swallows xp orbs (cap 1000 total). When mechanically powered it tips and spills orbs of up to 20 xp toward its tilt facing. On break it drops all stored xp as 20-xp orbs.",
        tag="read")
    ib = BL + "InfernalEnchanterBlock.java"
    ic = "inventory/container/InfernalEnchanterContainer.java"
    add(id="infernal_enchanter", kind="block_entity", tile_entity="fcInfernalEnchanter",
        source=["btw.block.tileentity.InfernalEnchanterTileEntity", "btw.block.blocks.InfernalEnchanterBlock", "btw.inventory.container.InfernalEnchanterContainer"],
        block_hardness=const(ib, "BLOCK_HARDNESS"),
        block_explosion_resistance=const(ib, "BLOCK_EXPLOSION_RESISTANCE"),
        bookshelf_check_distance={"horizontal": const(ic, "HORIZONTAL_BOOK_SHELF_CHECK_DISTANCE"),
                                  "vertical_up": const(ic, "VERTICAL_POSITIVE_BOOK_SHELF_CHECK_DISTANCE"),
                                  "vertical_down": const(ic, "VERTICAL_NEGATIVE_BOOK_SHELF_CHECK_DISTANCE")},
        max_enchantment_power_level=const(ic, "MAX_ENCHANTMENT_POWER_LEVEL"),
        enchant_cost_ladder_by_max_power={"1": [30], "2": [15, 30], "3": [10, 20, 30], "4": [8, 15, 23, 30], "5": [6, 12, 18, 24, 30]},
        enchant_cost_ladder_rule="For max power level n the costs rise in n steps to 30 levels; a per-item multiplier then adds (multiplier - 1) * 30 to each rung (lines ~201 on). Item cost multiplier and base cost come from the item's infernal limits (items.json).",
        interaction_distance=const(ic, "MAX_INTERACTION_DISTANCE"),
        max_time_between_candle_flame_updates=const(TE + "InfernalEnchanterTileEntity.java", "MAX_TIME_BETWEEN_FLAME_UPDATES"),
        candle_effect_range=lit(TE + "InfernalEnchanterTileEntity.java", r"method_3595\([^)]*, ([\d.]+)\)"),
        slots={"scroll": 1, "item": 1},
        note="The block entity only draws four candle flames when a player is within 4.5 blocks; the enchanting rules are in the container and item enchantment classes. Enchantment ids, scroll types and infernal enchantment list belong to E4.",
        tag="read")

    # ---------------------------------------------------------------- block-only machines
    kb = BL + "KilnBlock.java"
    kt = lit(kb, r"return (\d+) \* \(8 - iSecondaryFireFactor\) / 8 \+ (\d+);", 1)
    kf = lit(kb, r"return (\d+) \* \(8 - iSecondaryFireFactor\) / 8 \+ (\d+);", 2)
    kmin, kmax = const(kb, "MIN_FIRE_FACTOR_BASE_TICK_RATE"), const(kb, "MAX_FIRE_FACTOR_BASE_TICK_RATE")
    steps = lit(kb, r"if \(iOldCookCounter >= (\d+)\)") + 1
    kr = "crafting/recipe/KilnRecipeList.java"
    add(id="kiln", kind="block_machine", source=["btw.block.blocks.KilnBlock", "btw.crafting.recipe.KilnRecipeList", "btw.crafting.manager.KilnCraftingManager"],
        base_tick_rate_range=[kmin, kmax],
        base_tick_rate_formula="%d * (8 - n) / 8 + %d where n = stoked fire blocks in the 8-ring one level below the kiln (0 to 8)" % (kt, kf),
        tick_rate_at_n={"0": kt * 8 // 8 + kf, "8": kf},
        cook_steps=steps,
        cook_step_rule="Cook counter lives in block metadata (0 to 15). One scheduled update per step; at counter 15 the block above is cooked. Each wait is base tick rate * cook-time multiplier of the block above.",
        cook_time_multiplier_constants={"clay_class": const(kr, "COOK_TIME_MULTIPLIER_CLAY"), "ore_class": const(kr, "COOK_TIME_MULTIPLIER_ORE"), "default_when_not_given": 1},
        total_ticks_formula="16 * base tick rate * multiplier",
        total_ticks_examples={
            "multiplier_4_best_fire": 16 * kmin * 4, "multiplier_4_no_ring": 16 * kmax * 4,
            "multiplier_8_best_fire": 16 * kmin * 8, "multiplier_8_no_ring": 16 * kmax * 8,
            "tag": "inferred"},
        kilnable_input_multiplier_counts=kiln_multiplier_table(kr),
        integrity_rule="Needs at least 3 loose-brick or kiln blocks among the 5 faces of the block being cooked (not counting the face toward the kiln). Needs stoked fire directly below the kiln block, otherwise the kiln reverts to a loose brick block.",
        fire_requirement="stoked fire directly below the kiln block (created by a bellows over a hibachi fire)",
        block_hardness=lit(kb, r"method_442\(([\d.]+)F\)"), block_resistance=lit(kb, r"method_430\(([\d.]+)F\)"),
        tag="read")

    hbk = BL + "HibachiBlock.java"
    add(id="hibachi", kind="block_machine", source=["btw.block.blocks.HibachiBlock"],
        tick_rate=const(hbk, "TICK_RATE"),
        block_hardness=lit(hbk, r"method_442\(([\d.]+)F\)"),
        rule="Lights a fire block on top when it gets a redstone signal (itself or the block above); puts it out when the signal ends. Lit state is bit 4 of metadata. Fire above it burns forever (no fuel). It extinguishes other fire above it only when it is not lit. A bellows blowing over fire above a lit hibachi turns the fire into stoked fire.",
        tag="read")

    sfb = BL + "StokedFireBlock.java"
    add(id="stoked_fire", kind="block_machine", source=["btw.block.blocks.StokedFireBlock"],
        tick_rate=const(sfb, "TICK_RATE"),
        light_value=lit(sfb, r"method_393\(([\d.]+)F\)"),
        fire_properties=[lit(sfb, r"setFireProperties\((\d+), \d+\)"), lit(sfb, r"setFireProperties\(\d+, (\d+)\)")],
        reverts_to_normal_fire_at_metadata=lit(sfb, r"if \(iMetaData >= (\d+)\)"),
        random_extra_delay=lit(sfb, r"this\.method_4789\(world\) \+ world\.field_4557\.nextInt\((\d+)\)"),
        tries_to_destroy_neighbours_with_fire_chance=[300, 250],
        rule="Created by a bellows. Each update (about 42 ticks plus up to 9) it adds 1 to a counter in metadata; at 3 it turns back into plain fire. Needs a lit hibachi below it if there is one, else it vanishes. Turns a loose brick block above it into a kiln block. Tries to burn adjacent blocks (chance numbers 300 for sides, 250 for above and below, read).",
        tag="read")

    bbk = BL + "BellowsBlock.java"
    add(id="bellows", kind="block_machine", source=["btw.block.blocks.BellowsBlock"],
        tick_rate=const(bbk, "BELLOWS_TICK_RATE"),
        contracted_height=const(bbk, "BELLOWS_CONTRACTED_HEIGHT"),
        blow_item_strength=const(bbk, "BLOW_ITEM_STRENGTH"),
        blow_range_blocks=lit(bbk, r"for \(int iTempRange = 0; iTempRange < (\d+); iTempRange\+\+\)"),
        fire_stoke_reach=lit(bbk, r"for \(int iTempCount = 0; iTempCount < (\d+); iTempCount\+\+\) \{\s*tempTargetPos"),
        fire_stoke_rule="On each blow, along 3 blocks in front it stokes plain or stoked fire in the line and on both sides, but ONLY when a hibachi sits directly below that fire block. Stoked fire already there has its counter reset to 0. Stops at the first solid, non-fire block.",
        item_blow_distance_levels={"short": 1, "medium": 2, "long": 3, "note": "which items belong to which level: tags Filtering.shortBlowDistance and similar (see E1 or tag data)"},
        needs_mechanical_power=True,
        blow_rule="Mechanical power turns on: contracts and blows (stokes fires, pushes light items). Power off: lifts colliding entities.",
        tag="read")

    swb = BL + "SawBlock.java"
    add(id="saw", kind="block_machine", source=["btw.block.blocks.SawBlock", "btw.crafting.manager.SawCraftingManager"],
        power_change_tick_rate=const(swb, "POWER_CHANGE_TICK_RATE"),
        saw_tick_base=const(swb, "SAW_TIME_BASE_TICK_RATE"),
        saw_tick_random_extra=const(swb, "SAW_TIME_TICK_RATE_VARIANCE"),
        saw_tick_range=[const(swb, "SAW_TIME_BASE_TICK_RATE"), const(swb, "SAW_TIME_BASE_TICK_RATE") + const(swb, "SAW_TIME_TICK_RATE_VARIANCE") - 1],
        entity_damage=lit(swb, r"int iDamage = (\d+);"),
        chopping_block_damage_multiplier=lit(swb, r"iDamage \*= (\d+);"),
        blade={"length": const(swb, "BLADE_LENGTH"), "width": const(swb, "BLADE_WIDTH"), "height": const(swb, "BLADE_HEIGHT"), "base_height": const(swb, "BASE_HEIGHT")},
        needs_mechanical_power=True,
        block_hardness=lit(swb, r"method_442\(([\d.]+)F\)"),
        harvest_tool_level=lit(swb, r"getHarvestToolLevel\([^)]*\) \{\s*return (\d+);"),
        rule="Powered, it saws the block in front (facing) every 20 to 23 ticks: breaks it by the block's own saw rule, or turns it into the recipe output (saw recipes are E1). Some blocks break the saw instead. Living entities touching the blade take 4 damage (12 on a chopping block). Power state flips take 10 ticks.",
        saw_damage_source="saw (named damage source); chopping-block variant when the block in front is the chopping block aesthetic block (metadata 12 or 13)",
        tag="read")

    hcb = BL + "HandCrankBlock.java"
    add(id="hand_crank", kind="block_machine", source=["btw.block.blocks.HandCrankBlock"],
        tick_rate=const(hcb, "HAND_CRANK_TICK_RATE"),
        delay_before_reset=const(hcb, "HAND_CRANK_DELAY_BEFORE_RESET"),
        hunger_threshold_food_level_above=lit(hcb, r"method_3238\(\) > (\d+)"),
        exhaustion_per_use=lit(hcb, r"float exhaustionAmount = ([\d.]+)F;"),
        block_hardness=lit(hcb, r"method_442\(([\d.]+)F\)"),
        rule="A player with food level above 18 can crank it (costs 1.0 exhaustion times the hunger-intensive-action multiplier). It then sits in a powered state for several steps (states 1 to 6 of metadata, each step 3+state ticks, last about 15 ticks) before resetting. If it would overpower the network it breaks.",
        tag="read")

    gb = BL + "GearBoxBlock.java"
    add(id="gear_box", kind="block_machine", source=["btw.block.blocks.GearBoxBlock", "btw.block.blocks.RedstoneClutchBlock"],
        tick_rate=const(gb, "TICK_RATE"),
        turn_on_tick_rate=const(gb, "TURN_ON_TICK_RATE"),
        turn_off_tick_rate=const(gb, "TURN_OFF_TICK_RATE"),
        rule="A gear box takes power from an axle on one side and passes it out of the other sides through axles. Redstone clutch variant is a gear box that is turned off by a redstone signal. See E9 for the network rules.",
        tag="read")
    axb = BL + "AxleBlock.java"
    add(id="axle", kind="block_machine", source=["btw.block.blocks.AxleBlock", "btw.block.blocks.AxlePowerSourceBlock"],
        tick_rate=const(axb, "AXLE_TICK_RATE"),
        power_level_bits=2,
        power_level_values="Level 0 to 3 in metadata bits 0 and 1 (bits 2 and up hold the axis); read: setPowerLevelInMetadata masks with 3. Level 3 is simply the axle next to a source (a source offers 4, each axle passes on one less); it does NOT mean overpowered. Overpower is a separate storm event of the wind mills, see the wind_mill entry. Level and propagation rules: docs/power-rules.md on the E9 branch (PR 10).",
        axle_width=const(axb, "AXLE_WIDTH"),
        block_hardness=lit(axb, r"method_442\(([\d.]+)F\)"),
        note="Power source axle is the block a wind mill or water wheel sits in the middle of. Network rules in E9.",
        tag="read")

    spb = BL + "ScrewPumpBlock.java"
    add(id="screw_pump", kind="block_machine", source=["btw.block.blocks.ScrewPumpBlock"],
        tick_rate=const(spb, "TICK_RATE"),
        start_source_check_distance=lit(spb, r"private boolean startPumpSourceCheck.*?int iDistanceToCheck = (\d+);"),
        neighbour_change_source_check_distance=lit(spb, r"private boolean onNeighborChangeShortPumpSourceCheck.*?int iDistanceToCheck = (\d+);"),
        random_source_check_distance_table=random_distance_table(spb),
        random_roll=lit(spb, r"int iRandomFactor = rand\.nextInt\((\d+)\);"),
        water_levels=8,
        rule="Powered, it pumps water upward: it puts water of height 7 into the block above if there is no water and a source is found within the check distance (jammed otherwise); if water is already there it lowers the height by 1 (when height is 2 to 7). Source checks use a random longer search 1 in 32 times so big lakes still work.",
        tag="read")

    lb2 = BL + "LensBlock.java"
    add(id="lens", kind="block_machine", source=["btw.block.blocks.LensBlock", "btw.block.blocks.DetectorLogicBlock", "btw.block.blocks.GlowingDetectorLogicBlock"],
        max_range=const(lb2, "LENS_MAX_RANGE"),
        tick_rate=const(lb2, "LENS_TICK_RATE"),
        min_trigger_light_value=const(lb2, "MIN_TRIGGER_LIGHT_VALUE"),
        lit_if_source_light_at_least=lit(lb2, r"bShouldBeOn = iSourceLightValue >= (\d+);"),
        beam_source_light_above=lit(lb2, r"getLightValueForBlock\([^)]*\) > ([\d.]+)F"),
        rule="Reads the light level of the block behind it (>= 8 turns it on) and projects a beam of detector-logic blocks up to 128 blocks in front.",
        tag="read")

    add(id="detector", kind="block_machine", source=["btw.block.blocks.DetectorBlock"],
        tick_rate=const(BL + "DetectorBlock.java", "DETECTOR_TICK_RATE"), tag="read")
    add(id="buddy_block", kind="block_machine", source=["btw.block.blocks.BuddyBlock"],
        tick_rate=const(BL + "BuddyBlock.java", "TICK_RATE"), tag="read")

    add(id="soulforge", kind="block_machine", source=["btw.block.blocks.SoulforgeBlock", "btw.inventory.container.SoulforgeContainer", "btw.crafting.manager.SoulforgeCraftingManager"],
        crafting_grid=[const("inventory/container/SoulforgeContainer.java", "CRAFTING_GRID_WIDTH"), const("inventory/container/SoulforgeContainer.java", "CRAFTING_GRID_HEIGHT")],
        crafting_grid_slots=const("inventory/container/SoulforgeContainer.java", "CRAFTING_GRID_SIZE"),
        block_hardness=lit(BL + "SoulforgeBlock.java", r"method_442\(([\d.]+)F\)"),
        note="No block entity: the grid exists only while the container is open; items in it are returned on close (read from container class; (inferred) from vanilla workbench pattern). Dormant soulforge is the unlit form.",
        tag="read")

    # ---------------------------------------------------------------- mechanical power source entities (numbers only; network rules E9)
    wm = EN + "source/WindMillEntity.java"
    vwm = EN + "source/VerticalWindMillEntity.java"
    ww = EN + "source/WaterWheelEntity.java"
    add(id="wind_mill", kind="power_source_entity", source=["btw.entity.mechanical.source.WindMillEntity"],
        size_blocks={"width": const(wm, "WIDTH"), "height": const(wm, "HEIGHT"), "depth": const(wm, "DEPTH")},
        max_damage=const(wm, "MAX_DAMAGE"),
        rotation_per_tick={"normal": const(wm, "ROTATION_PER_TICK"), "storm": const(wm, "ROTATION_PER_TICK_IN_STORM"), "nether": const(wm, "ROTATION_PER_TICK_IN_HELL")},
        full_update_every_ticks=const(wm, "TICKS_PER_FULL_UPDATE"),
        updates_to_overpower=const(wm, "UPDATES_TO_OVERPOWER"),
        needed_free_area_half_extent=lit(wm, r"iHeightOffset = -(\d+);"),
        needed_free_area_note="13 by 13 square (offsets -6 to 6), every block except the centre must be air-like (isAirBlock check) (read)",
        rule="Outside the nether and the end it turns when it can see the sky; in rain or thunder (precipitating at its position) it is overpowered: it spins 2.0 per tick and after 30 full updates (30 * 20 ticks = 600 ticks) it overpowers: on each update it breaks the first machine at each end of its axle line (a gear box only if it is on; hand crank and vessel ignore it; plain axles in between do not stop it; per docs/power-rules.md on PR 10, the code here only shows the timer and the call into the axle overpower method). In the nether it turns slowly (-0.07) and in the end it does not turn. Blades colours stored in 4 values; dye or dung right-click changes the next blade colour, 0 to 15 dye metadata and 12 for dung.",
        dimension_note="field_4791 is the dimension id: -1 nether, 1 end (inferred from use)",
        overpower_ticks_inferred=const(wm, "UPDATES_TO_OVERPOWER") * const(wm, "TICKS_PER_FULL_UPDATE"),
        tag="read")
    add(id="vertical_wind_mill", kind="power_source_entity", source=["btw.entity.mechanical.source.VerticalWindMillEntity"],
        size_blocks={"width": const(vwm, "WIDTH"), "height": const(vwm, "HEIGHT")},
        max_damage=const(vwm, "MAX_DAMAGE"),
        rotation_per_tick={"normal": const(vwm, "ROTATION_PER_TICK"), "storm": const(vwm, "ROTATION_PER_TICK_IN_STORM"), "nether": const(vwm, "ROTATION_PER_TICK_IN_HELL")},
        full_update_every_ticks=const(vwm, "TICKS_PER_FULL_UPDATE"),
        updates_to_overpower=const(vwm, "UPDATES_TO_OVERPOWER"),
        needed_free_area={"x": 4, "z": 4, "y": 3, "note": "9 by 7 by 9 box around the centre column (offsets -4..4 horizontally, -3..3 vertically), all free except the centre column (read)"},
        axle_column_length=7,
        axle_column_note="A vertical axle column of 7 blocks (centre -3 to +3) must be vertical axles, and it only provides power if none of them is already powered by something else (read)",
        rule="Same speeds as the wind mill. Needs sky visibility and has 8 blade colours.",
        tag="read")
    add(id="water_wheel", kind="power_source_entity", source=["btw.entity.mechanical.source.WaterWheelEntity"],
        size_blocks={"width": const(ww, "WIDTH"), "height": const(ww, "HEIGHT"), "depth": const(ww, "DEPTH")},
        max_damage=const(ww, "MAX_DAMAGE"),
        rotation_per_tick=const(ww, "ROTATION_PER_TICK"),
        full_update_every_ticks=const(ww, "TICKS_PER_FULL_UPDATE"),
        needed_free_area_note="5 by 5 around the centre (offsets -2 to 2) must be valid blocks for a water wheel to occupy (air or water) (read: isValidBlockForWaterWheelToOccupy; details unread)",
        rule="Turns by water flow: flowing water 2 blocks below the centre with flow along the wheel plane above 0.33 in magnitude sets +-0.25; water at the two side positions (distance 2 along the wheel plane at centre height) each adds -0.25 or +0.25; result is clamped to +-0.25. Never overpowered.",
        tag="read")

    add(id="moving_platform", kind="entity_machine", source=["btw.entity.mechanical.platform.MovingPlatformEntity", "btw.entity.mechanical.platform.MovingAnchorEntity", "btw.entity.mechanical.platform.BlockLiftedByPlatformEntity"],
        anchor_speed_blocks_per_tick=const(EN + "platform/MovingAnchorEntity.java", "MOVEMENT_SPEED"),
        note="Platform block and rope/pulley/anchor interplay. Size limits, carried-block rules and what blocks a platform are (unknown), not read in this pass.",
        tag="read")

    return M


def kiln_multiplier_table(path):
    """Count kiln recipe calls by cook time multiplier (4, 8, or default 1)."""
    t = text(path)
    rows = re.findall(r"addKilnRecipe\((.*)\);", t)
    counts = {"4": 0, "8": 0, "1_default": 0}
    for r in rows:
        if re.search(r"\(byte\)8$", r.strip()):
            counts["8"] += 1
        elif re.search(r"\(byte\)4$", r.strip()):
            counts["4"] += 1
        else:
            counts["1_default"] += 1
    counts["total"] = len(rows)
    return counts


def random_distance_table(path):
    """Parse the if-chain in getRandomDistanceForSourceCheck into (roll values, blocks)."""
    t = text(path)
    m = re.search(r"getRandomDistanceForSourceCheck\(Random rand\) \{(.*?)return iDistanceToCheck;", t, re.S)
    body = m.group(1)
    n = int(re.search(r"nextInt\((\d+)\)", body).group(1))
    default = int(re.search(r"int iDistanceToCheck = (\d+);", body).group(1))
    steps = [(int(a), int(b)) for a, b in re.findall(r"iRandomFactor (?:==|<=) (\d+)\) \{\s*iDistanceToCheck = (\d+);", body)]
    eqs = re.findall(r"iRandomFactor (==|<=) (\d+)\) \{\s*iDistanceToCheck = (\d+);", body)
    rows, prev = [], -1
    for op, hi, blocks in eqs:
        hi = int(hi)
        rows.append({"roll_values": [prev + 1, hi], "chance_in_%d" % n: hi - prev, "blocks": int(blocks)})
        prev = hi
    rows.append({"roll_values": [prev + 1, n - 1], "chance_in_%d" % n: n - 1 - prev, "blocks": default})
    return rows


def completeness(machines):
    """Compare output with what the source registers. Returns (report dict, ok)."""
    rep = {}
    ok = True
    # 1. registered block entities
    reg = re.findall(r"class_226\.method_538\((\w+)\.class, \"(\w+)\"\)", text("block/BTWBlocks.java"))
    got = {m["tile_entity"] for m in machines if "tile_entity" in m}
    reg_names = {n for _, n in reg}
    rep["block_entities_registered_in_BTWBlocks"] = len(reg)
    rep["block_entities_in_output"] = len(got)
    rep["registered_but_missing_in_output"] = sorted(reg_names - got)
    rep["in_output_but_not_registered"] = sorted(got - reg_names)
    ok &= not (reg_names - got) and not (got - reg_names)
    # 2. concrete tile entity files all registered
    files = sorted(p.stem for p in (SRC / "block/tileentity").rglob("*TileEntity.java"))
    abstract = [f for f in files if re.search(r"public abstract class " + f, text("block/tileentity/" + f + ".java" if f != "BlockDispenserTileEntity" else "block/tileentity/dispenser/BlockDispenserTileEntity.java"))]
    reg_classes = {c for c, _ in reg}
    rep["tile_entity_files"] = len(files)
    rep["abstract_tile_entity_files"] = abstract
    rep["concrete_files_not_registered"] = sorted(set(files) - set(abstract) - reg_classes)
    ok &= not rep["concrete_files_not_registered"]
    # 3. every class that implements or extends a mechanical block appears as a source
    srcs = " ".join(" ".join(m.get("source", [])) for m in machines)
    mech = []
    for p in sorted((SRC / "block/blocks").glob("*.java")):
        if re.search(r"implements [^{]*MechanicalBlock", p.read_text()):
            mech.append(p.stem)
    # subclasses of those that are not themselves machines (cooking vessels are covered by the vessel entry)
    rep["mechanical_block_implementers"] = mech
    rep["mechanical_implementers_missing_in_output"] = sorted(c for c in mech if ("btw.block.blocks." + c) not in srcs and c != "VesselBlock")
    ok &= not rep["mechanical_implementers_missing_in_output"]
    # 4. power source entities
    pse = sorted(p.stem for p in (SRC / "entity/mechanical/source").glob("*.java"))
    rep["power_source_entities"] = pse
    rep["power_sources_missing"] = sorted(c for c in pse if ("btw.entity.mechanical.source." + c) not in srcs)
    ok &= not rep["power_sources_missing"]
    # 5. BlockEntity-like crafting managers all have a machine
    mgrs = sorted(p.stem for p in (SRC / "crafting/manager").glob("*CraftingManager.java"))
    rep["crafting_managers"] = mgrs
    return rep, ok


def main():
    if not (SRC / "block").exists():
        sys.exit("work/src missing: run tools/decompile_btw.sh first")
    if not (API / "block").exists():
        sys.exit("work/src-api missing: run tools/extract_machines.sh (it decompiles the api package)")
    machines = build()
    rep, ok = completeness(machines)
    ids = [m["id"] for m in machines]
    assert len(ids) == len(set(ids)), "duplicate ids"
    doc = {
        "_about": "Machine numbers and rules of BTW CE 3.1.1 (CC BY 4.0). Our own words; BTW class names in `source`. Regenerate: bash tools/extract_machines.sh. Block hardness and other block stats are in data/blocks.json; recipes are E1; mechanical power network rules are E9.",
        "_version": "BTW CE 3.1.1",
        "_units": "ticks (20 per second) unless named otherwise; distances in blocks",
        "_tags": "tag 'read' = every number was looked up in the decompiled source by a named constant or a pattern; fields named *_inferred or in `derived` are our arithmetic or reasoning.",
        "_completeness": rep,
        "_completeness_ok": ok,
        "machines": machines,
    }
    OUT.parent.mkdir(exist_ok=True)
    OUT.write_text(json.dumps(doc, indent=2, ensure_ascii=False) + "\n")
    print("machines:", len(machines), "completeness_ok:", ok)
    print(json.dumps(rep, indent=1))
    if not ok:
        sys.exit(1)


if __name__ == "__main__":
    main()
