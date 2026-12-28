#!/usr/bin/env python3
"""Turns data/recipes/*.json (BTW CE 3.1.1 recipe rows, extracted by tools/extract_recipes.py) into 1.20.1 data pack JSON.

Output (all deterministic, committed):
  src/main/resources/data/btcf/recipes/<system>/<order>_<slug>.json   one file per recipe
  src/main/resources/data/minecraft/recipes/<id>.json                 vanilla recipes BTW removes, switched off with forge:false
  src/main/resources/data/btcf/recipe_manifest.json                   counts, skipped rows, referenced ids (read by the tests)

Run from the repo root:  python3 -I tools/generate_recipes.py        (write)
                         python3 -I tools/generate_recipes.py --check (fail if the committed output is out of date)
Id mapping lives in tools/recipes/idmap.py. Names only, no BTW or Mojang code, no assets.
"""
import json
import os
import re
import shutil
import sys
from collections import OrderedDict

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
sys.path.insert(0, os.path.join(HERE, "recipes"))
import idmap  # noqa: E402

DATA = os.path.join(ROOT, "data", "recipes")
OUT = os.path.join(ROOT, "src", "main", "resources", "data")
ANY = idmap.ANY
is_mid_strata = idmap.is_mid_strata

# system file -> (output folder, recipe type)
BULK = {"cauldron": "btcf:cauldron", "stoked-cauldron": "btcf:stoked_cauldron", "crucible": "btcf:crucible",
        "stoked-crucible": "btcf:stoked_crucible", "millstone": "btcf:mill_stone", "loom": "btcf:loom"}
FOLDER = {"cauldron": "cauldron", "stoked-cauldron": "stoked_cauldron", "crucible": "crucible",
          "stoked-crucible": "stoked_crucible", "millstone": "mill_stone", "loom": "loom", "kiln": "kiln",
          "saw": "saw", "turntable": "turntable", "piston-packing": "piston_packing",
          "hopper-filtering": "hopper_filtering", "soulforge": "soulforge", "log-chopping": "log_chopping",
          "shaped-crafting": "crafting/shaped", "shapeless-crafting": "crafting/shapeless",
          "smelting": "smelting", "campfire": "campfire", "custom-crafting": "crafting/custom"}
TYPE = {"kiln": "btcf:kiln", "saw": "btcf:saw", "turntable": "btcf:turntable", "piston-packing": "btcf:piston_packing",
        "hopper-filtering": "btcf:hopper_filtering", "soulforge": "btcf:soulforge", "log-chopping": "btcf:log_chopping",
        "shaped-crafting": "minecraft:crafting_shaped", "shapeless-crafting": "minecraft:crafting_shapeless",
        "smelting": "minecraft:smelting", "campfire": "minecraft:campfire_cooking",
        "custom-crafting": "btcf:custom_crafting"}
# custom grid classes: BTW class -> (btcf type, colour mode)
WOOL_SHAPED_MODE = {"WoolArmorRecipe": "armor", "WoolBlockRecipe": "block"}
TYPE.update(BULK)
FURNACE_BASE_COOK = 200      # BTW furnace is 400 << shift (read, data/machines.json furnace_vanilla_changes); halved on purpose (grind cut, owner 2026-12-20): 200 << shift
KILN_GRIND_DIVISOR = 2       # kiln recipes with multiplier 8 (ore, ore chunks, logs) take half as long (multiplier 4)
CAMPFIRE_COOK = 4800         # BTW campfire cook_ticks (read, data/machines.json campfire)
# Owner playtest 2 (2026-12-20): a carved pumpkin is made only with shears (seeds drop), never by hand in the grid.
NO_HAND_CARVING = {"btw:carvedPumpkin"}
# BTW had one fence gate, trapdoor, boat and button, made from any wood. 1.20 has one per wood, so a BTW recipe that takes any
# planks must leave a grid of one of these woods to that wood's own item (GameTest CraftingClashGameTests).
OWN_WOOD_PLANKS = ["minecraft:spruce_planks", "minecraft:birch_planks", "minecraft:jungle_planks"]
OAK_ITEMS_OF_ANY_PLANKS = {"minecraft:oak_fence_gate", "minecraft:oak_trapdoor", "minecraft:oak_boat"}
# Likewise the button, made from one corner: the other woods' corners give their own button (data/recipes_extra).
OAK_BUTTON_CORNERS = ["btcf:oak_corner", "btcf:blood_wood_corner"]


def port_skip(system, body):
    """Why a BTW row is left out: in this port two BTW blocks of the row are one block, or a hand-written recipe covers it."""
    result = body.get("result", body.get("output_block"))
    result = result if isinstance(result, dict) else {"item": result}
    out = result.get("item")
    ing = body.get("ingredients", body.get("inputs"))
    if system == "shapeless-crafting" and isinstance(ing, list):
        if len(ing) == 1 and ing[0] == {"item": out} and result.get("count", 1) == 1 and "nbt" not in result:
            return "legacy block turned into the block that replaced it: the two are one block here"
        if out == "btcf:rope" and ing == [{"item": "btcf:rope"}]:
            return "BTW's rope coil block is not in the mod; with rope in its place the recipe multiplied rope"
        if out == "minecraft:dragon_head":
            return "BTW's Infused Skull (skull 5), hand-written in data/recipes_extra/btcf/infused_skull.json"
    if system == "piston-packing" and out == "btcf:rope":
        return "BTW's rope coil block is not in the mod; with rope in its place nine rope packed into one"
    if system == "shaped-crafting" and out == "btcf:white_stone_stairs" \
            and list(body["key"].values()) == [{"item": "btcf:white_cobblestone"}]:
        return "legacy white cobble stairs: the same grid as btcf:white_cobble_stairs"
    return None
SKIP_SOURCES = {"addLegacyConversionRecipes": "legacy world-format conversion, hidden in recipe viewers, meaningless in a new world format"}


def jload(path):
    with open(path, encoding="utf-8") as f:
        return json.load(f, object_pairs_hook=OrderedDict)


def slug(s):
    return re.sub(r"[^a-z0-9_]+", "_", s.lower()).strip("_")[:48] or "recipe"


# progressive crafting items count their damage down; BTW's recipe list creates them at max damage - 1
PROGRESS_DAMAGE = {"btcf:bone_carving": 599, "btcf:web_untangling": 599, "btcf:sinew_extracting_beef": 599,
                   "btcf:sinew_extracting_wolf": 599, "btcf:wicker_weaving": 299}

# recipe book categories, by result item id (inferred from the name; the book only groups tabs)
_EQUIP = ("pickaxe", "axe", "shovel", "hoe", "sword", "helmet", "chestplate", "leggings", "boots", "bow",
          "shears", "fishing_rod", "flint_and_steel", "club", "mattock", "chisel", "armor", "cap", "tunic",
          "pants", "arrow", "compass", "clock", "bucket")
_REDSTONE = ("piston", "rail", "redstone", "dispenser", "dropper", "hopper", "lever", "button",
             "pressure_plate", "repeater", "comparator", "observer", "tnt", "door", "trapdoor", "fence_gate",
             "note_block", "daylight_detector", "axle", "gear", "clutch", "detector", "lamp", "torch_lever")
_BUILDING = ("slab", "stairs", "wall", "siding", "corner", "moulding", "column", "pedestal", "bench", "planks",
             "bricks", "brick", "stone", "glass", "wool", "carpet", "log", "fence", "sandstone", "quartz",
             "terracotta", "deepslate", "cobble", "table")


def book_category(result_id):
    """Crafting recipe book tab for a result item id."""
    name = result_id.split(":")[-1]
    if name == "crafting_table":
        return "building"
    for words, cat in ((_EQUIP, "equipment"), (_REDSTONE, "redstone"), (_BUILDING, "building")):
        if any(w in name for w in words):
            return cat
    return "misc"


def cooking_category(result_id, campfire):
    """Cooking recipe book tab: food, blocks or misc."""
    if campfire:
        return "food"
    name = result_id.split(":")[-1]
    if any(w in name for w in ("cooked", "baked", "bread", "meat", "steak", "chop", "fish", "potato", "cake", "cookie")):
        return "food"
    if any(w in name for w in ("brick", "stone", "glass", "terracotta", "cobble", "deepslate", "block")):
        return "blocks"
    return "misc"


# 1.20 has its own iron nugget next to BTW's (an ingot crafts into the vanilla one), so ingredients take either
SHARED_TAGS = {"btcf:iron_nugget": "forge:nuggets/iron"}


class Gen:
    def __init__(self):
        blocks = [b["name"] for b in jload(os.path.join(ROOT, "data", "blocks.json"))["blocks"]]
        items = [i["name"] for i in jload(os.path.join(ROOT, "data", "items.json"))["items"]]
        self.ids = idmap.IdMap(blocks, items)
        self.files = OrderedDict()      # relative path under OUT -> json
        self.crafting_secondary = OrderedDict()
        self.manifest_systems = OrderedDict()
        self.deferred = []              # rows that need code, not data
        self.notes = []
        with open(os.path.join(HERE, "recipes", "vanilla_recipe_ids_1_20_1.txt"), encoding="utf-8") as f:
            self.vanilla_ids = set(x.strip() for x in f if x.strip())

    # ---------- ref helpers
    def ref(self, r):
        return self.ids.resolve(r)

    def ing_json(self, ref):
        """vanilla Ingredient json"""
        if "tag" in ref:
            return {"tag": ref["tag"]}
        if "any" in ref:
            return [{"item": i} for i in ref["any"]]
        if "nbt" in ref:
            return {"type": "forge:nbt", "item": ref["id"], "nbt": ref["nbt"]}
        if ref["id"] in SHARED_TAGS:
            return {"tag": SHARED_TAGS[ref["id"]]}
        return {"item": ref["id"]}

    def stack_json(self, r):
        ref = self.ref(r)
        if "tag" in ref:   # a tag cannot be an output: take the first member later; flag
            self.notes.append(f"tag used as output: {ref['tag']}")
            return {"tag": ref["tag"], "count": r.get("count", 1)}
        out = {"item": ref["id"]}
        c = r.get("count", 1)
        if c != 1:
            out["count"] = c
        if "nbt" in ref:
            out["nbt"] = ref["nbt"]
        elif ref["id"] in PROGRESS_DAMAGE:
            out["nbt"] = "{Damage:%d}" % PROGRESS_DAMAGE[ref["id"]]   # BTW recipes create these at max damage - 1
        return out

    def custom_ing(self, r):
        """ingredient for btcf custom recipe types"""
        ref = self.ref(r)
        out = OrderedDict()
        if "tag" in ref:
            out["tag"] = ref["tag"]
        elif "any" in ref:
            out["any"] = ref["any"]
        elif ref["id"] in SHARED_TAGS:
            out["tag"] = SHARED_TAGS[ref["id"]]
        else:
            out["item"] = ref["id"]
            if "nbt" in ref:
                out["nbt"] = ref["nbt"]
        c = r.get("count", 1)
        if c != 1:
            out["count"] = c
        return out

    def custom_stack(self, r):
        return self.stack_json(r)

    def block_ref(self, block, metas, tagmeta=True):
        """BlockRef json {"blocks":[...], "tags":[...]} for a block + list of metas"""
        ids, tags = [], []
        seen_meta = set()
        for m in metas:
            key = ("tag" if False else m)
            ref = self.ids.resolve({"block": block, "meta": m})
            if "tag" in ref:
                if ref["tag"] not in tags:
                    tags.append(ref["tag"])
            elif "any" in ref:
                for i in ref["any"]:
                    if i not in ids:
                        ids.append(i)
            elif ref["id"] not in ids:
                ids.append(ref["id"])
        # a mid-strata id with no deepslate equivalent is left out when other blocks remain; a recipe that names only
        # such ids keeps them and is dropped by emit (Decision 4)
        kept = [i for i in ids if not is_mid_strata(i)]
        if kept:
            ids = kept
        out = OrderedDict()
        if ids:
            out["blocks"] = ids
        if tags:
            out["tags"] = tags
        return out

    # ---------- needs (conditions) for vanilla-typed recipes
    def needs(self, jsonobj):
        items, tags = set(), set()

        def walk(o):
            if isinstance(o, dict):
                if "item" in o and isinstance(o["item"], str) and o["item"].startswith("btcf:"):
                    items.add(o["item"])
                if "tag" in o and isinstance(o["tag"], str) and o["tag"].startswith("btcf:"):
                    tags.add(o["tag"])
                for k, v in o.items():
                    if k != "btcf":
                        walk(v)
            elif isinstance(o, list):
                for v in o:
                    walk(v)
        walk(jsonobj)
        return sorted(items), sorted(tags)

    def conditions(self, items, tags):
        c = []
        for i in items:
            c.append({"type": "forge:item_exists", "item": i})
        for t in tags:
            c.append({"type": "forge:not", "value": {"type": "forge:tag_empty", "tag": t}})
        return c

    def meta(self, row):
        m = OrderedDict()
        for k in ("unlock", "condition", "hidden_in_recipe_viewer", "custom_class"):
            if k in row:
                m[k] = row[k]
        m["source"] = row["source"].split("btw.crafting.recipe.")[-1]
        return m

    # ---------- emit
    def dropped(self, system, body):
        """True (and counted) when the recipe still names a mid-strata block that Decision 4 removed."""
        if is_mid_strata(json.dumps(body)):
            self.skip(system, "names a mid-strata block; the middle layer is vanilla deepslate (Decision 4) and has no equivalent")
            return True
        return False

    def emit(self, system, order, row, body, needs_from=None):
        why = port_skip(system, body)
        if why:
            self.skip(system, why)
            return
        if self.dropped(system, body):
            return
        hint = ""
        for key in ("result", "filtered_output", "output_block", "output", "hopper_output"):
            v = body.get(key)
            if isinstance(v, str) and v:
                hint = v
            elif isinstance(v, dict) and v:
                hint = v.get("item", v.get("tag", ""))
            if hint:
                break
        if not hint:
            for key in ("outputs", "ejected_items", "secondary_outputs"):
                v = body.get(key)
                if v:
                    hint = v[0].get("item", v[0].get("tag", ""))
                    break
        if not hint:
            hint = "recipe"
        name = f"{order:04d}_{slug(hint.split(':')[-1])}"
        rel = f"btcf/recipes/{FOLDER[system]}/{name}.json"
        body = OrderedDict(body)
        if TYPE[system].startswith("minecraft:"):
            items, tags = self.needs(body)
            conds = self.conditions(items, tags)
            if conds:
                body["conditions"] = conds
            self.manifest_systems[system]["needs"][f"btcf:{FOLDER[system]}/{name}"] = {"items": items, "tags": tags}
        self.files[rel] = body
        if row.get("secondary_output_indicator") and TYPE[system].startswith("minecraft:crafting"):
            # BTW hands extra items back when this grid recipe is crafted; the client draws a "+" by the result slot
            self.crafting_secondary[f"btcf:{FOLDER[system]}/{name}"] = [self.stack_json(x) for x in row["secondary_output_indicator"]]
        self.manifest_systems[system]["ids"].append(f"btcf:{FOLDER[system]}/{name}")

    # ---------- systems
    def run(self):
        for system in FOLDER:
            data = jload(os.path.join(DATA, system + ".json"))
            self.manifest_systems[system] = OrderedDict(
                type=TYPE[system], source_rows=data["row_count"], generated=0, skipped=OrderedDict(),
                ids=[], needs=OrderedDict())
            getattr(self, "sys_" + system.replace("-", "_"))(system, data["rows"])
            ms = self.manifest_systems[system]
            ms["generated"] = len(ms["ids"])
        recipe_tags = dict(self.ids.tags_used)
        self.gen_tags(jload(os.path.join(ROOT, "data", "tags.json")))
        self.ids.tags_used = recipe_tags
        self.removed_vanilla(jload(os.path.join(DATA, "removed-vanilla.json"))["rows"])
        self.custom_deferred(jload(os.path.join(DATA, "custom-crafting.json")))

    def skip(self, system, reason, n=1):
        sk = self.manifest_systems[system]["skipped"]
        sk[reason] = sk.get(reason, 0) + n

    # bulk
    def sys_bulk(self, system, rows):
        for n, row in enumerate(rows):
            # BTW has two lightning rods; only the real one (fcBlockLightningRod) exists here. The old decorative one
            # melts into 12 steel nuggets, which must not pass to the rod anyone can craft from gold.
            if any(i.get("block") == "btw:aestheticNonOpaque" and i.get("meta") == 12 for i in row["inputs"]):
                self.skip(system, "melts BTW's old decorative lightning rod, which has no equivalent (the craftable rod gives gold)")
                continue
            body = OrderedDict(type=TYPE[system], order=n)
            body["inputs"] = [self.custom_ing(i) for i in row["inputs"]]
            body["outputs"] = [self.custom_stack(o) for o in row["outputs"]]
            m = self.meta(row)
            body["btcf"] = m
            self.emit(system, n, row, body)

    sys_cauldron = sys_stoked_cauldron = sys_crucible = sys_stoked_crucible = sys_loom = sys_bulk

    def sys_millstone(self, system, rows):
        self.sys_bulk(system, rows)

    @staticmethod
    def kiln_mult(m):
        return m // KILN_GRIND_DIVISOR if m >= 8 else m

    def sys_kiln(self, system, rows):
        for n, row in enumerate(rows):
            body = OrderedDict(type="btcf:kiln", order=n,
                               input=self.block_ref(row["input_block"], row["metas"]),
                               outputs=[self.custom_stack(o) for o in row["outputs"]],
                               cook_time_multiplier=self.kiln_mult(row.get("cook_time_multiplier", 1)), btcf=self.meta(row))
            self.emit(system, n, row, body)

    def sys_saw(self, system, rows):
        for n, row in enumerate(rows):
            body = OrderedDict(type="btcf:saw", order=n,
                               input=self.block_ref(row["input_block"], row["metas"]),
                               outputs=[self.custom_stack(o) for o in row["outputs"]], btcf=self.meta(row))
            self.emit(system, n, row, body)

    def sys_turntable(self, system, rows):
        for n, row in enumerate(rows):
            body = OrderedDict(type="btcf:turntable", order=n,
                               input=self.block_ref(row["input_block"], row["metas"]))
            if row.get("output_block"):
                ob = self.ids.resolve({"block": row["output_block"], "meta": row.get("output_meta", 0)})
                body["output_block"] = ob.get("id")
            body["rotations"] = row["rotations"]
            body["ejected_items"] = [self.custom_stack(o) for o in row.get("ejected_items", [])]
            body["btcf"] = self.meta(row)
            if row.get("effect"):
                body["btcf"]["effect"] = row["effect"]
            self.emit(system, n, row, body)

    def sys_piston_packing(self, system, rows):
        for n, row in enumerate(rows):
            ob = self.ids.resolve({"block": row["output"]["block"], "meta": row["output"].get("meta", 0)})
            body = OrderedDict(type="btcf:piston_packing", order=n,
                               inputs=[self.custom_ing(i) for i in row["inputs"]],
                               output_block=ob.get("id"),
                               secondary_outputs=[self.custom_stack(o) for o in row.get("secondary_outputs", [])],
                               btcf=self.meta(row))
            self.emit(system, n, row, body)

    def sys_hopper_filtering(self, system, rows):
        for n, row in enumerate(rows):
            f = row["filter"]
            body = OrderedDict(type="btcf:hopper_filtering", order=n, input=self.custom_ing(row["input"]),
                               filter=self.block_ref(f["block"], [f.get("meta", 0)]))
            if row.get("hopper_output"):
                body["hopper_output"] = self.custom_stack(row["hopper_output"])
            if row.get("filtered_output"):
                body["filtered_output"] = self.custom_stack(row["filtered_output"])
            body["soul_recipe"] = bool(row.get("soul_recipe", False))
            body["btcf"] = self.meta(row)
            self.emit(system, n, row, body)

    def grid_body(self, row, typ):
        body = OrderedDict(type=typ)
        if row["shape"] == "shaped":
            body["pattern"] = row["pattern"]
            body["key"] = OrderedDict((k, v) for k, v in ((k, row["key"][k]) for k in row["key"]))
        else:
            body["inputs"] = row["inputs"]
        return body

    def sys_soulforge(self, system, rows):
        for n, row in enumerate(rows):
            body = OrderedDict(type="btcf:soulforge", order=n)
            if row["shape"] == "shaped":
                body["shaped"] = True
                body["pattern"] = row["pattern"]
                body["key"] = OrderedDict((k, self.custom_ing(v)) for k, v in row["key"].items())
            else:
                body["shaped"] = False
                body["ingredients"] = [self.custom_ing(v) for v in row["inputs"]]
            body["result"] = self.custom_stack(row["output"])
            body["btcf"] = self.meta(row)
            self.emit(system, n, row, body)

    def sys_log_chopping(self, system, rows):
        for n, row in enumerate(rows):
            body = OrderedDict(type="btcf:log_chopping", order=n, input=self.custom_ing(row["input"]),
                               result=self.custom_stack(row["output"]),
                               secondary_outputs=[self.custom_stack(o) for o in row.get("secondary_outputs", [])])
            if "output_low_quality" in row:
                body["result_low_quality"] = self.custom_stack(row["output_low_quality"])
                body["secondary_outputs_low_quality"] = [self.custom_stack(o) for o in row.get("secondary_outputs_low_quality", [])]
            body["btcf"] = self.meta(row)
            self.emit(system, n, row, body)

    # vanilla-typed grids
    def key_ingredient(self, v, notes):
        ref = self.ref(v)
        if v.get("count", 1) > 1:
            notes.append(f"slot count {v['count']} ignored")
        return self.ing_json(ref)

    def grid(self, system, rows, shaped):
        for n, row in enumerate(rows):
            src = row["source"].split(".")[-1]
            if src in SKIP_SOURCES:
                self.skip(system, SKIP_SOURCES[src])
                continue
            if (row["output"].get("block") or row["output"].get("item")) in NO_HAND_CARVING and not any(
                    "jack" in str(v) or "candle" in str(v) for v in row.get("inputs", [])):
                self.skip(system, "carving a pumpkin by hand (owner rule: shears only)")
                continue
            notes = []
            body = OrderedDict(type=TYPE[system], category=book_category(self.stack_json(row["output"]).get("item", "")))
            if shaped:
                body["pattern"] = row["pattern"]
                body["key"] = OrderedDict((k, self.key_ingredient(v, notes)) for k, v in row["key"].items())
            else:
                ing = []
                for v in row["inputs"]:
                    ing += [self.key_ingredient(v, notes)] * 1
                body["ingredients"] = ing
            body["result"] = self.stack_json(row["output"])
            out = body["result"].get("item")
            if out == "minecraft:nether_brick_fence" and body.get("pattern") == ["###"]:
                # BTW itself gives this grid to its own nether brick fence too (btcf:nether_brick_wall); two rows of it here.
                body["pattern"] = ["###", "###"]
                body["result"]["count"] *= 2
            if out == "minecraft:oak_button" and body.get("key", {}).get("#") == {"tag": "btcf:wooden_corners"}:
                body["key"]["#"] = [OrderedDict(item=i) for i in OAK_BUTTON_CORNERS]
            m = self.meta(row)
            if notes:
                m["notes"] = notes
            body["btcf"] = m
            if row.get("condition"):
                # conditional rows: wrap as btcf:conditional
                inner = OrderedDict(body)
                inner.pop("btcf")
                wrapped = OrderedDict(type="btcf:conditional", condition=row["condition"]["difficulty_parameter"],
                                      must_be=row["condition"]["must_be"], recipe=inner, btcf=m)
                self.manifest_systems[system]["wrapped"] = self.manifest_systems[system].get("wrapped", 0) + 1
                self.emit_conditional(system, n, row, wrapped)
                continue
            if out in OAK_ITEMS_OF_ANY_PLANKS and any(k.get("tag") in ("btcf:planks", "btcf:high_efficiency_wood_sidings")
                                                     for k in body.get("key", {}).values() if isinstance(k, dict)):
                inner = OrderedDict(body)
                inner.pop("btcf")
                wrapped = OrderedDict(type="btcf:conditional", unless_only=OWN_WOOD_PLANKS, recipe=inner, btcf=m)
                self.manifest_systems[system]["wrapped"] = self.manifest_systems[system].get("wrapped", 0) + 1
                self.emit_conditional(system, n, row, wrapped)
                continue
            if row.get("custom_class"):
                mode = WOOL_SHAPED_MODE[row["custom_class"]]    # KeyError = a new custom class needs code
                body["type"] = "btcf:wool_shaped"
                body["colour_mode"] = mode
                self.deferred.append({"system": system, "class": row["custom_class"], "type": "btcf:wool_shaped",
                                      "colour_mode": mode})
            self.emit(system, n, row, body)

    # custom grid recipes that are registered directly (no pattern): data in code, so the JSON names the parts
    def sys_custom_crafting(self, system, rows):
        specs = {
            "KnittingRecipe": ("knitting", OrderedDict(
                type="btcf:knitting",
                needles=self.custom_ing({"item": "btw:knittingNeedles"}),
                wool=self.custom_ing({"tag": "wools"}),
                result=self.custom_ing({"item": "btw:knitting"}), damage=599)),
            "FishingRodBaitingRecipe": ("fishing_rod_baiting", OrderedDict(
                type="btcf:fishing_rod_baiting",
                rod=self.custom_ing({"item": "vanilla:fishing_rod"}),
                bait=self.custom_ing({"tag": "fishingBait"}),
                result=self.custom_ing({"item": "btw:baitedFishingRod"}))),
        }
        for n, row in enumerate(rows):
            name, body = specs[row["class"]]
            body["btcf"] = self.meta(row)
            items, tags = self.needs(body)
            body["conditions"] = self.conditions(items, tags)
            rel = f"btcf/recipes/crafting/custom/{name}.json"
            self.files[rel] = body
            self.manifest_systems[system]["needs"][f"btcf:crafting/custom/{name}"] = {"items": items, "tags": tags}
            self.manifest_systems[system]["ids"].append(f"btcf:crafting/custom/{name}")

    def emit_conditional(self, system, order, row, wrapped):
        if self.dropped(system, wrapped):
            return
        hint = wrapped["recipe"]["result"].get("item", "x")
        name = f"{order:04d}_{slug(hint.split(':')[-1])}"
        rel = f"btcf/recipes/{FOLDER[system]}/{name}.json"
        items, tags = self.needs(wrapped["recipe"])
        conds = self.conditions(items, tags)
        if conds:
            wrapped["conditions"] = conds
        self.manifest_systems[system]["needs"][f"btcf:{FOLDER[system]}/{name}"] = {"items": items, "tags": tags}
        self.files[rel] = wrapped
        self.manifest_systems[system]["ids"].append(f"btcf:{FOLDER[system]}/{name}")

    def sys_shaped_crafting(self, system, rows):
        self.grid(system, rows, True)

    def sys_shapeless_crafting(self, system, rows):
        self.grid(system, rows, False)

    def cooking(self, system, rows, time_fn):
        for n, row in enumerate(rows):
            ing = self.ref(row["inputs"][0])
            out = row["outputs"][0]
            res = self.stack_json(out)
            body = OrderedDict(type=TYPE[system],
                               category=cooking_category(res.get("item", ""), system == "campfire"),
                               ingredient=self.ing_json(ing))
            body["result"] = res["item"] if list(res.keys()) == ["item"] else res
            body["experience"] = row.get("xp", 0.0)
            body["cookingtime"] = time_fn(row)
            body["btcf"] = self.meta(row)
            self.emit(system, n, row, body)

    def sys_smelting(self, system, rows):
        self.cooking(system, rows, lambda r: FURNACE_BASE_COOK << (r.get("extra_int") or 0))

    def sys_campfire(self, system, rows):
        self.cooking(system, rows, lambda r: CAMPFIRE_COOK)

    # ---------- item tags (members of BTWTags)
    # modern wood barks (tools/gen_modern_woods.py, LogRegistry) by tannin class
    EXTRA_TAG_MEMBERS = {"tools/weapons/melee/clubs": ["btcf:dragon_bone_club"],
                         "barks/low_tannin": ["btcf:cherry_bark"],
                         "barks/medium_tannin": ["btcf:acacia_bark"],
                         "barks/high_tannin": ["btcf:dark_oak_bark", "btcf:mangrove_bark"]}

    def gen_tags(self, data):
        self.tag_files = []
        for t in data["tags"]:
            values, seen = [], set()

            def add(v):
                key = v if isinstance(v, str) else v["id"]
                if key not in seen:
                    seen.add(key)
                    values.append(v)

            for e in t["entries"]:
                if "tag" in e:
                    ref = {"tag": self.ids.tag(e["tag"] if "[" in e["tag"] else e["tag"])}
                    ref = {"tag": self.ids.tag_ids().get(e["tag"]) or self.ids.tag(e["tag"])}
                else:
                    ref = self.ids.resolve(e)
                members = []
                if "tag" in ref:
                    members.append("#" + ref["tag"])
                elif "any" in ref:
                    members += ref["any"]
                else:
                    members.append(ref["id"])
                for m in members:
                    # our own ids and tags may not exist yet: optional entries
                    add({"id": m, "required": False} if "btcf:" in m else m)
            for m in self.EXTRA_TAG_MEMBERS.get(t["id"], []):  # btcf-only items (tech tree) that belong in a BTW tag
                add({"id": m, "required": False})
            rel = f"btcf/tags/items/{t['id']}.json"
            body = OrderedDict(values=values)
            if t.get("note"):
                body["btcf"] = {"note": t["note"]}
            self.files[rel] = body
            self.tag_files.append("btcf:" + t["id"])

    # ---------- removed vanilla recipes
    REMOVE_IDS = {
        "red_bed": [c + "_bed" for c in idmap.WOOL],
        "bone_meal": ["bone_meal"], "yellow_dye": ["yellow_dye_from_dandelion"],
        "red_dye": ["red_dye_from_poppy"], "sugar": ["sugar_from_sugar_cane"],
        "white_wool": ["white_wool_from_string"], "map": ["map"],
    }
    SMELT_REMOVE = {
        "block:iron_ore": ["iron_ingot_from_smelting_iron_ore", "iron_ingot_from_blasting_iron_ore",
                           "iron_ingot_from_smelting_deepslate_iron_ore", "iron_ingot_from_blasting_deepslate_iron_ore"],
        "block:gold_ore": ["gold_ingot_from_smelting_gold_ore", "gold_ingot_from_blasting_gold_ore",
                           "gold_ingot_from_smelting_deepslate_gold_ore", "gold_ingot_from_blasting_deepslate_gold_ore"],
        "block:diamond_ore": ["diamond_from_smelting_diamond_ore", "diamond_from_blasting_diamond_ore",
                              "diamond_from_smelting_deepslate_diamond_ore", "diamond_from_blasting_deepslate_diamond_ore"],
        "block:emerald_ore": ["emerald_from_smelting_emerald_ore", "emerald_from_blasting_emerald_ore",
                              "emerald_from_smelting_deepslate_emerald_ore", "emerald_from_blasting_deepslate_emerald_ore"],
        "block:coal_ore": ["coal_from_smelting_coal_ore", "coal_from_blasting_coal_ore",
                           "coal_from_smelting_deepslate_coal_ore", "coal_from_blasting_deepslate_coal_ore"],
        "block:redstone_ore": ["redstone_from_smelting_redstone_ore", "redstone_from_blasting_redstone_ore",
                               "redstone_from_smelting_deepslate_redstone_ore", "redstone_from_blasting_deepslate_redstone_ore"],
        "block:lapis_ore": ["lapis_lazuli_from_smelting_lapis_ore", "lapis_lazuli_from_blasting_lapis_ore",
                            "lapis_lazuli_from_smelting_deepslate_lapis_ore", "lapis_lazuli_from_blasting_deepslate_lapis_ore"],
        "block:nether_quartz_ore": ["quartz", "quartz_from_blasting"],
        "block:sand_block": ["glass"], "block:stone_bricks": ["stone"], "item:clay": ["brick"],
        "block:log": ["charcoal"], "block:netherrack": ["nether_brick"], "block:clay": ["terracotta"],
        "block:glass_block": [],
    }

    def removed_vanilla(self, rows):
        ids = []
        unknown = []
        for row in rows:
            if row["kind"] == "smelting":
                key = ("block:" + row["block"][8:]) if "block" in row else ("item:" + row["item"][8:])
                cand = self.SMELT_REMOVE.get(key)
                if cand is None:
                    unknown.append(key)
                    continue
            else:
                out = self.ids.resolve(row["output"])
                if "id" not in out or not out["id"].startswith("minecraft:"):
                    unknown.append(json.dumps(row["output"]))
                    continue
                p = out["id"][len("minecraft:"):]
                cand = self.REMOVE_IDS.get(p, [p])
            for c in cand:
                if c not in ids:
                    ids.append(c)
        present = [i for i in ids if i in self.vanilla_ids]
        absent = [i for i in ids if i not in self.vanilla_ids]
        for i in present:
            self.files[f"minecraft/recipes/{i}.json"] = OrderedDict(conditions=[{"type": "forge:false"}])
        self.removed = OrderedDict(source_rows=len(rows), disabled_recipe_ids=present, candidate_ids_not_in_vanilla=absent,
                                   unknown_rows=unknown)

    def custom_deferred(self, data):
        # what each custom class became (the rows of WoolArmor/WoolBlock were recorded where they were emitted)
        for c in data["classes"]:
            self.deferred.append({"class": c["class"], "kind": c["kind"], "behaviour": c["behaviour"]})

    # ---------- manifest
    def manifest(self):
        m = OrderedDict()
        m["generated_by"] = "tools/generate_recipes.py"
        m["note"] = "Do not edit. Counts and ids of the generated recipe files; read by tests."
        m["systems"] = self.manifest_systems
        m["removed_vanilla"] = self.removed
        m["custom_classes"] = self.deferred
        m["tags"] = OrderedDict(count=len(self.tag_files), ids=self.tag_files)
        m["unresolved_ids"] = OrderedDict(sorted(self.ids.unresolved.items()))
        m["notes"] = sorted(set(self.notes))
        used = OrderedDict(sorted(self.ids.used.items()))
        m["btcf_ids_referenced"] = used
        m["btcf_tags_referenced"] = OrderedDict(sorted(self.ids.tags_used.items()))
        m["totals"] = OrderedDict(
            recipe_files=sum(1 for p in self.files if p.startswith("btcf/recipes/")),
            tag_files=len(self.tag_files),
            vanilla_overrides=sum(1 for p in self.files if p.startswith("minecraft/recipes/")),
            source_rows=sum(s["source_rows"] for s in self.manifest_systems.values()) + self.removed["source_rows"],
            skipped_rows=sum(sum(s["skipped"].values()) for s in self.manifest_systems.values()))
        return m


def dumps(o):
    return json.dumps(o, indent=1, ensure_ascii=False) + "\n"


def main():
    check = "--check" in sys.argv
    g = Gen()
    g.run()
    g.files["btcf/recipe_manifest.json"] = g.manifest()
    g.files["btcf/crafting_secondary.json"] = OrderedDict(sorted(g.crafting_secondary.items()))
    # Hand-written recipes of other features (not counted in the manifest; data/recipes_extra/<namespace>/<name>.json); they may not clash with generated ones.
    extra_dir = os.path.join(ROOT, "data", "recipes_extra")
    for ns in sorted(os.listdir(extra_dir)) if os.path.isdir(extra_dir) else []:
        for fn in sorted(os.listdir(os.path.join(extra_dir, ns))):
            rel = f"{ns}/recipes/{fn}"
            if rel in g.files:
                print("EXTRA RECIPE CLASH with a generated recipe:", rel)
                sys.exit(1)
            with open(os.path.join(extra_dir, ns, fn), encoding="utf-8") as f:
                g.files[rel] = json.load(f, object_pairs_hook=OrderedDict)
    rendered = {rel: dumps(js) for rel, js in g.files.items()}
    managed = [os.path.join(OUT, "btcf", "recipes"), os.path.join(OUT, "minecraft", "recipes")]
    # Tag files are shared with the other threads (they keep hand-written ones in the same folder), so the generator owns
    # only the tag files the previous manifest lists, and refuses to overwrite a hand-written tag that has members.
    mp = os.path.join(OUT, "btcf", "recipe_manifest.json")
    old_tags = set()
    if os.path.exists(mp):
        with open(mp, encoding="utf-8") as f:
            old_tags = {"btcf/tags/items/" + i.split(":", 1)[1] + ".json" for i in json.load(f).get("tags", {}).get("ids", [])}
    tag_rels = [r for r in rendered if r.startswith("btcf/tags/items/")]
    for rel in tag_rels:
        p = os.path.join(OUT, rel)
        if os.path.exists(p) and rel not in old_tags:
            with open(p, encoding="utf-8") as f:
                if json.load(f).get("values"):
                    print("TAG CLASH: a hand-written tag with members already exists:", rel)
                    sys.exit(1)
    if check:
        existing = {}
        for base in managed:
            for dp, _, fn in os.walk(base):
                for f in fn:
                    p = os.path.join(dp, f)
                    existing[os.path.relpath(p, OUT).replace(os.sep, "/")] = open(p, encoding="utf-8").read()
        for rel in set(tag_rels) | old_tags:
            p = os.path.join(OUT, rel)
            if os.path.exists(p):
                existing[rel] = open(p, encoding="utf-8").read()
        if os.path.exists(mp):
            existing["btcf/recipe_manifest.json"] = open(mp, encoding="utf-8").read()
        # single files outside the managed folders (crafting_secondary.json): compare the committed copy
        for rel in rendered:
            p = os.path.join(OUT, rel)
            if rel not in existing and os.path.exists(p):
                existing[rel] = open(p, encoding="utf-8").read()
        bad = [p for p in set(rendered) | set(existing) if rendered.get(p) != existing.get(p)]
        if bad:
            print("OUT OF DATE:", len(bad), "files, e.g.", sorted(bad)[:5])
            sys.exit(1)
        print("generated recipes are up to date:", len(rendered), "files")
        return
    for base in managed:
        shutil.rmtree(base, ignore_errors=True)
    for rel in old_tags:
        if os.path.exists(os.path.join(OUT, rel)):
            os.remove(os.path.join(OUT, rel))
    for rel, text in rendered.items():
        p = os.path.join(OUT, rel)
        os.makedirs(os.path.dirname(p), exist_ok=True)
        with open(p, "w", encoding="utf-8", newline="\n") as f:
            f.write(text)
    t = g.manifest()["totals"]
    print("wrote", len(rendered), "files;", dict(t))
    print("unresolved ids:", len(g.ids.unresolved), "(sum", sum(g.ids.unresolved.values()), "refs)")
    print("vanilla recipes switched off:", len(g.removed["disabled_recipe_ids"]),
          "| candidates not in vanilla:", g.removed["candidate_ids_not_in_vanilla"], "| unknown rows:", g.removed["unknown_rows"])
    for s, v in g.manifest_systems.items():
        print(f"  {s:20s} rows {v['source_rows']:5d} -> files {v['generated']:5d}  skipped {sum(v['skipped'].values())}")


if __name__ == "__main__":
    main()
