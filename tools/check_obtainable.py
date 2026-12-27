#!/usr/bin/env python3
"""Walks from an empty inventory in a new world and reports every item that can never be reached.

Facts come from build/obtainable/dump.json, which the GameTest batch `obtainDump` writes from the running server
(recipes after their load conditions, what every block and mob really drops, spawns, world generation). What the server
cannot tell (machine stations, in-world conversions, code drops, the portal/Wither/dragon gates) is in
tools/obtainable/rules.json.

    python3 -I tools/check_obtainable.py                      check the dump (exit 1 on a new fault)
    python3 -I tools/check_obtainable.py --dump other.json
    python3 -I tools/check_obtainable.py --why btcf:hopper    how an item is reached, or what is missing
"""
import argparse
import collections
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
STAGES = ["overworld", "nether", "wither", "end", "dragon"]
GATES = ["dim:nether", "stage:wither", "dim:end", "stage:dragon"]  # opened one by one, in this order
WOODS = ["oak", "spruce", "birch", "jungle", "acacia", "dark_oak", "mangrove", "cherry"]
COLOURS = ["white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray", "cyan", "purple",
           "blue", "brown", "green", "red", "black"]


class Rule:
    __slots__ = ("gives", "needs", "src")

    def __init__(self, gives, needs, src):
        self.gives = gives
        self.needs = needs  # list of frozensets: one fact of every set is required
        self.src = src


class Book:
    def __init__(self, dump, mode, spec):
        self.dump = dump
        self.items = dump["items"]
        self.mode = dump["modes"][mode]
        self.nightmare = mode == "nightmare"
        self.spec = spec
        self.rules = []
        self.problems = []

    # ---- helpers
    def add(self, gives, needs, src):
        gives = [g for g in ([gives] if isinstance(gives, str) else gives or []) if g]
        if not gives:
            return
        groups = []
        for n in needs:
            group = frozenset([n] if isinstance(n, str) else n)
            if None in group:
                self.problems.append(f"{src}: an ingredient could not be read")
                group = frozenset(group - {None})
            if not group:  # an ingredient nothing matches: the rule can never fire
                group = frozenset(["nothing"])
            groups.append(group)
        self.rules.append(Rule(gives, groups, src))

    def tag(self, name, kind="itemTags"):
        return self.dump[kind].get(name, [])

    def ing(self, x):
        """Item ids (or fluid:/gas: facts) that satisfy one ingredient written in any of the mods' JSON forms."""
        if x is None:
            return set()
        if isinstance(x, str):
            return {x}
        if isinstance(x, list):
            out = set()
            for y in x:
                out |= self.ing(y)
            return out
        kind = x.get("type", "")
        if kind == "forge:difference":
            return self.ing(x.get("base")) - self.ing(x.get("subtracted"))
        if kind == "forge:intersection":
            sets = [self.ing(c) for c in x.get("children", [])]
            return set.intersection(*sets) if sets else set()
        if "children" in x:
            return self.ing(x["children"])
        if "ingredient" in x:
            return self.ing(x["ingredient"])
        for key, prefix in (("gas", "gas:"), ("infuse_type", "infuse:"), ("pigment", "pigment:"), ("slurry", "slurry:")):
            if key in x:
                return {prefix + x[key]}
        if "fluid" in x:
            return {"fluid:" + x["fluid"]}
        if "item" in x:
            return {x["item"]}
        if "block" in x:
            return {x["block"]}
        if "tag" in x:
            return set(self.tag(x["tag"]))
        return set()

    def fluids(self, x):
        """fluid: facts for a fluid ingredient or output ({"fluid": id} or {"tag": fluid tag})."""
        if x is None:
            return set()
        if isinstance(x, list):
            out = set()
            for y in x:
                out |= self.fluids(y)
            return out
        if "fluid" in x:
            return {"fluid:" + x["fluid"]}
        if "tag" in x:
            return {"fluid:" + f for f in self.tag(x["tag"], "fluidTags")} or {"fluid:#" + x["tag"]}
        if "name" in x:
            return {"fluid:" + x["name"]}
        return set()

    def chem(self, x, kind):
        """gas:/infuse:/pigment:/slurry: facts. Mekanism chemical tags used by its recipes share the chemical's name."""
        if x is None:
            return set()
        if isinstance(x, list):
            out = set()
            for y in x:
                out |= self.chem(y, kind)
            return out
        for key in ("gas", "infuse_type", "pigment", "slurry"):
            if key in x:
                return {{"infuse_type": "infuse"}.get(key, key) + ":" + x[key]}
        if "tag" in x:
            return {kind + ":" + x["tag"]}
        if "ingredient" in x:
            return self.chem(x["ingredient"], kind)
        return set()

    @staticmethod
    def stack(x):
        if x is None:
            return None
        if isinstance(x, str):
            return x
        if isinstance(x, list):
            return Book.stack(x[0]) if x else None
        return x.get("item") or x.get("id")

    def outputs(self, x):
        """Item ids and fluid/chemical facts of an output entry or list."""
        out = []
        for y in x if isinstance(x, list) else [x]:
            if y is None:
                continue
            if isinstance(y, str):
                out.append(y)
            elif "item" in y:
                out.append(y["item"])
            elif "id" in y:
                out.append(y["id"])
            elif "gas" in y:
                out.append("gas:" + y["gas"])
            elif "infuse_type" in y:
                out.append("infuse:" + y["infuse_type"])
            elif "pigment" in y:
                out.append("pigment:" + y["pigment"])
            elif "slurry" in y:
                out.append("slurry:" + y["slurry"])
            elif "fluid" in y:
                out.append("fluid:" + y["fluid"])
            elif "tag" in y:
                out.extend(self.tag(y["tag"]))
                out.extend("fluid:" + f for f in self.tag(y["tag"], "fluidTags"))
        return out

    # ---- recipes
    def recipes(self):
        stations = {k: v for k, v in self.spec["stations"].items() if not k.startswith("//")}
        unknown = collections.Counter()
        for rid, r in self.mode["recipes"].items():
            kind = r["type"]
            if kind not in stations:
                unknown[kind] += 1
                continue
            station = list(stations[kind])
            j = self.unwrap(r)
            if self.removed(kind, r, j):
                continue
            if kind.startswith("minecraft:"):
                self.vanilla(rid, r, j, station)
            elif kind.startswith("btcf:"):
                self.btw(rid, kind, j, station)
            elif kind.startswith("create:"):
                self.create(rid, r, j, station)
            elif kind.startswith("mekanism:"):
                self.mekanism(rid, kind, j, station)
            elif kind.startswith("tconstruct:"):
                # casts name their item by tag; the game says which item that is (a melting result is a fluid, keep it)
                res = j.get("result")
                if isinstance(res, dict) and "tag" in res and r.get("result") and not kind.endswith(("melting", "alloying")):
                    j = dict(j, result=r["result"])
                self.tinkers(rid, r.get("serializer", kind), kind, j, station)
            elif kind == "iceandfire:dragonforge":
                self.add(self.stack(j.get("result")), [self.ing(j.get("input")), self.ing(j.get("blood"))] + station, rid)
        for fact in {g for r in self.rules for g in r.gives if g.startswith("material:")}:
            self.add("cap:part_material", [fact], "a material for the part builder")
        for kind, n in unknown.items():
            self.problems.append(f"recipe type {kind} ({n} recipes) has no station in tools/obtainable/rules.json")

    @staticmethod
    def unwrap(r):
        """The branch of a forge:conditional file that was loaded (matched by serializer and result)."""
        j = r.get("json") or {}
        if j.get("type") != "forge:conditional":
            return j
        branches = [b["recipe"] for b in j["recipes"]]
        same = [b for b in branches if b.get("type", r["serializer"]) == r["serializer"]] or branches
        return next((b for b in same if Book.stack(b.get("result")) in (None, r.get("result"))), same[0])

    def removed(self, kind, r, j):
        """Recipes the mod's code refuses in this mode although they are loaded (rules.json "removed")."""
        for e in self.spec["removed"]:
            if e["type"] != kind or self.mode is not self.dump["modes"][e["mode"]]:
                continue
            made = self.outputs(j.get("outputs", []))
            used = {i for x in j.get("inputs", []) for i in self.ing(x)}
            if e["output"] in made and e["with"] in used:
                return True
        return False

    def vanilla(self, rid, r, j, station):
        kind = r["type"]
        if j.get("type") == "btcf:conditional":
            j = j["recipe"]
        result = r.get("result")
        if not result:
            return  # special recipes (dyeing, repairing, copying) make nothing new
        groups = [set(g) for g in r.get("ingredients", [])]
        if kind == "minecraft:smithing":
            groups = [self.ing(j.get(k)) for k in ("template", "base", "addition") if k in j]
        if not groups:
            return
        if kind == "minecraft:crafting":
            pattern = j.get("pattern")
            if pattern:
                big = len(pattern) > 2 or max(len(row) for row in pattern) > 2
            else:
                big = len(groups) > 4
            if big:
                station = station + ["cap:grid3"]
            # mantle and Tinkers shaped-material recipes and Mekanism data recipes use these too
        self.add(result, groups + station, rid)

    def btw(self, rid, kind, j, station):
        groups = []
        for x in j.get("inputs", []):
            groups.append(self.ing(x))
        if "input" in j:
            x = j["input"]
            if "blocks" in x:
                groups.append({"block:" + b for b in x["blocks"]})
            else:
                groups.append(self.ing(x))
        if "pattern" in j:
            used = {c for row in j["pattern"] for c in row if c != " "}
            groups = [self.ing(j["key"][c]) for c in sorted(used)]
        if "ingredients" in j:
            groups = [self.ing(x) for x in j["ingredients"]]
        out = []
        for key in ("outputs", "result", "secondary_outputs", "hopper_output", "filtered_output", "ejected_items"):
            if j.get(key):
                out += self.outputs(j[key])
        if j.get("output_block"):
            out.append("block:" + j["output_block"])
        if j.get("output_blocks"):
            out += ["block:" + b for b in j["output_blocks"]]
        if j.get("filter"):
            station = station + [{b for b in j["filter"].get("blocks", [])} or self.ing(j["filter"])]
        if j.get("soul_recipe"):
            station = station + ["cap:soul_sand_filter"]
        if not groups or not out:
            self.problems.append(f"{rid}: no {'inputs' if not groups else 'outputs'} read from this {kind} recipe")
            return
        self.add(out, groups + station, rid)

    def create(self, rid, r, j, station):
        kind = r["type"]
        out = self.outputs(j.get("results") or j.get("result") or [])
        groups = []
        if kind == "create:mechanical_crafting":
            used = {c for row in j["pattern"] for c in row if c != " "}
            groups = [self.ing(j["key"][c]) for c in sorted(used)]
        elif kind == "create:sequenced_assembly":
            groups.append(self.ing(j.get("ingredient")))
            for step in j.get("sequence", []):
                for x in step.get("ingredients", [])[1:]:
                    groups.append(self.fluids(x) if ("fluid" in x or "amount" in x) else self.ing(x))
                groups += self.spec["create_steps"].get(step.get("type"), [])
        else:
            for x in j.get("ingredients", []):
                if isinstance(x, dict) and ("fluid" in x or "fluidTag" in x):
                    groups.append(self.fluids({"tag": x["fluidTag"]} if "fluidTag" in x else x))
                else:
                    groups.append(self.ing(x))
            if kind == "create:item_application" and groups:
                groups[0] = groups[0] | {"block:" + i for i in groups[0]}  # used on the placed block
        if j.get("heatRequirement") in ("heated", "superheated"):
            station = station + ["create:blaze_burner"]
        if j.get("heatRequirement") == "superheated":
            station = station + ["create:blaze_cake"]
        if groups and out:
            self.add(out, groups + station, rid)

    def mekanism(self, rid, kind, j, station):
        groups = []
        # which chemical a tag or a bare chemical input means depends on the recipe type
        chemical = {"mekanism:metallurgic_infusing": "infuse", "mekanism:painting": "pigment",
                    "mekanism:washing": "slurry"}.get(kind, "gas")
        for key in ("itemInput", "mainInput", "extraInput"):
            if key in j:
                groups.append(self.ing(j[key]))
        if "input" in j:
            x = j["input"]
            if isinstance(x, list) or "ingredient" in x or "item" in x:
                groups.append(self.ing(x))
            elif kind in ("mekanism:evaporating",):
                groups.append(self.fluids(x))
            elif any(k in x for k in ("gas", "infuse_type", "pigment", "slurry")):
                groups.append(self.chem(x, "gas"))
            elif kind in ("mekanism:separating",):
                groups.append(self.fluids(x))
            else:
                groups.append(self.chem(x, "gas"))
        if "chemicalInput" in j:
            groups.append(self.chem(j["chemicalInput"], chemical))
        for key in ("leftInput", "rightInput"):
            if key in j:
                groups.append(self.chem(j[key], "pigment" if kind == "mekanism:pigment_mixing" else "gas"))
        if "gasInput" in j and kind != "mekanism:rotary":
            groups.append(self.chem(j["gasInput"], "gas"))
        if "slurryInput" in j:
            groups.append(self.chem(j["slurryInput"], "slurry"))
        if "fluidInput" in j and kind != "mekanism:rotary":
            groups.append(self.fluids(j["fluidInput"]))
        out = []
        for key in ("output", "mainOutput", "secondaryOutput", "itemOutput", "gasOutput", "leftGasOutput", "rightGasOutput",
                    "fluidOutput"):
            if isinstance(j.get(key), (dict, list)) and kind != "mekanism:rotary":
                out += self.outputs(j[key])
        if kind == "mekanism:rotary":
            # fluid to gas and gas to fluid are two separate ways
            if "fluidInput" in j and "gasOutput" in j:
                self.add(self.outputs(j["gasOutput"]), [self.fluids(j["fluidInput"])] + station, rid)
            if "gasInput" in j and "fluidOutput" in j:
                self.add(self.outputs(j["fluidOutput"]), [self.chem(j["gasInput"], "gas")] + station, rid)
            return
        if kind == "mekanism:energy_conversion":
            return
        if not groups or not out:
            if kind != "minecraft:crafting":
                self.problems.append(f"{rid}: no {'inputs' if not groups else 'outputs'} read from this {kind} recipe")
            return
        self.add(out, groups + station, rid)

    def tinkers(self, rid, serializer, kind, j, station):
        s = serializer.split(":", 1)[1]
        out_fluid = []
        if j.get("result") and kind in ("tconstruct:melting", "tconstruct:alloying", "tconstruct:entity_melting"):
            out_fluid = self.outputs_fluid(j["result"])
        if s in ("melting", "ore_melting", "damagable_melting"):
            self.add(out_fluid, [self.ing(j["ingredient"])] + station, rid)
            if s == "ore_melting":
                by = []
                for b in j.get("byproducts", []):
                    by += self.outputs_fluid(b)
                self.add(by, [self.ing(j["ingredient"]), "tconstruct:smeltery_controller"] + station, rid)
        elif s == "alloy":
            self.add(out_fluid, [self.fluids(x) for x in j["inputs"]] + station, rid)
        elif s == "entity_melting":
            types = self.entity_types(j.get("entity"))
            self.add(out_fluid, [{"entity:" + t for t in types}] + station, rid)
        elif s == "material":
            self.add("material:" + j["material"], [self.ing(j["ingredient"])], rid)
        elif s == "material_fluid":
            if "output" in j:
                groups = [self.fluids(j["fluid"])]
                if "input" in j:
                    groups.append("material:" + j["input"])
                self.add("material:" + j["output"], groups + station, rid)
        elif s == "item_part_builder":
            groups = [self.ing(j["pattern_item"])] if "pattern_item" in j else []
            self.add(self.stack(j.get("result")), groups + station, rid)
        elif s == "part_builder":
            # a tool part from a pattern and any material the part builder takes
            self.add(self.stack(j.get("result")), ["cap:part_material"] + station, rid)
        elif s in ("table_casting_material", "basin_casting_material"):
            groups = [self.ing(j["cast"])] if j.get("cast") else []
            self.add(self.stack(j.get("result")), groups + ["cap:casting_metal"] + station, rid)
        elif s in ("casting_table", "casting_basin", "retextured_casting_basin", "table_duplication",
                   "table_tool_casting", "basin_tool_casting"):
            groups = [self.fluids(j["fluid"])] if "fluid" in j else ["cap:casting_metal"]
            cast = j.get("cast")
            if cast:
                groups.append(self.ing(cast))
            if s != "table_duplication":
                self.add(self.stack(j.get("result")), groups + station, rid)
        elif s == "molding_table":
            groups = [self.ing(j["material"])]
            if j.get("pattern"):
                groups.append(self.ing(j["pattern"]))
            self.add(self.stack(j.get("result")), groups + station, rid)
        elif s in ("table_filling", "basin_filling"):
            pass  # filling buckets and gauges is covered by the fluid rules
        elif s == "tool_building":
            tool = j.get("result")
            parts = self.parts(tool)
            anvil = ["cap:anvil"] if len(parts) > 3 else []
            self.add(tool, [{p} for p in parts] + anvil + station, rid)
        elif s in ("severing", "ageable_severing"):
            types = self.entity_types(j.get("entity"))
            result = j.get("result") or j.get("adult_result")
            self.add(self.stack(result), [{"entity:" + t for t in types}, "cap:severing"], rid)
        elif s == "casting_table_potion":
            self.add("minecraft:potion", [self.fluids(j["fluid"]), self.ing(j["bottle"])] + station, rid)
        # modifiers, salvaging, swapping, repairing and recycling give no item a player could not already have

    def entity_types(self, x):
        if isinstance(x, list):
            return [t for y in x for t in self.entity_types(y)]
        if not x:
            return []
        if isinstance(x, str):
            return [x]
        if "types" in x:
            return x["types"]
        if "type" in x:
            return [x["type"]]
        return self.dump.get("entityTags", {}).get(x.get("tag")) or self.spec["entity_tags"].get(x.get("tag"), [])

    def outputs_fluid(self, x):
        if "fluid" in x:
            return ["fluid:" + x["fluid"]]
        if "tag" in x:
            return ["fluid:" + f for f in self.tag(x["tag"], "fluidTags")] or ["fluid:#" + x["tag"]]
        return []

    def parts(self, tool):
        """Tool part items a Tinkers tool is built from, out of its tool definition."""
        d = self.dump.get("toolDefinitions", {}).get(tool)
        found = []

        def walk(x):
            if isinstance(x, dict):
                for k, v in x.items():
                    if k == "parts" and isinstance(v, list):
                        found.extend(y if isinstance(y, str) else y.get("part") or y.get("item") for y in v)
                    elif k == "part" and isinstance(v, str):
                        found.append(v)
                    else:
                        walk(v)
            elif isinstance(x, list):
                for v in x:
                    walk(v)

        walk(d)
        if not found:
            self.problems.append(f"tool {tool}: no parts found in its tool definition")
            return ["nothing"]
        return found

    # ---- the world
    def world(self, with_structures=True):
        need = {"overworld": [], "nether": ["dim:nether"], "end": ["dim:end"]}
        for dim, data in self.dump["world"].items():
            gated = data["nightmare_blocks"] if self.nightmare else []
            for block in data["blocks"] + gated:
                self.add("block:" + block, need[dim], f"worldgen ({dim})")
            for entity in data["spawns"]:
                self.add("entity:" + entity, need[dim], f"spawns ({dim})")
            for feature in data["features"]:
                extra = self.spec["features"].get(feature)
                if extra:
                    self.add(extra, need[dim], f"feature {feature} ({dim})")
        # buildings stand in the world, so their blocks are there to mine or use (their chests are luck, see chests())
        for name, s in self.dump["structures"].items() if with_structures else []:
            if name.startswith(tuple(self.spec["not_worldgen"])):
                continue
            need = ["dim:nether"] if re.search(r":(bastion|nether|islands/blood)", name) \
                else ["dim:end", "stage:dragon"] if re.search(r":(end_city|islands/ender)", name) else []
            for block in s["blocks"]:
                self.add("block:" + block, need, f"structure {name}")

    def blocks(self):
        for block, data in self.mode["blocks"].items():
            self.block_drops(block, data)
        # Nightmare Mode was only re-run for the game's and this mod's blocks: take the other mods' from the plain run.
        if self.mode is not self.dump["modes"]["plain"]:
            for block, data in self.dump["modes"]["plain"]["blocks"].items():
                if block not in self.mode["blocks"]:
                    self.block_drops(block, data)
        for block, used in self.dump.get("uses", {}).items():
            self.add(used["drops"], ["block:" + block, "cap:hoe"], f"hoeing {block}")
        for item, info in self.items.items():
            if "block" in info:
                self.add("block:" + info["block"], [item], f"placing {item}")

    def tool_fact(self, key):
        if not key:
            return []
        if key.startswith("silk:"):
            return ["tool:silk"] + self.tool_fact(key[5:])
        if key.startswith("tconstruct:"):
            return [key.split("[")[0]]
        return ["tool:" + key]

    def block_drops(self, block, data):
        for key, drops in data.get("drops", {}).items():
            self.add(drops, ["block:" + block] + self.tool_fact(key), f"breaking {block} with {key or 'a bare hand'}")
        for target, keys in data.get("becomes", {}).items():
            for key in keys:
                self.add("block:" + target, ["block:" + block] + self.tool_fact(key),
                         f"hitting {block} with {key or 'a bare hand'}")

    def mobs(self):
        kills = self.mode["entities"]
        for entity, drops in kills["early"].items():
            self.add(drops, ["entity:" + entity], f"killing {entity}")
        for entity, drops in kills["late"].items():
            late = sorted(set(drops) - set(kills["early"].get(entity, [])))
            self.add(late, ["entity:" + entity, "dim:nether"], f"killing {entity} in hardmode")

    def trades(self):
        """A trade of level N needs a villager raised that far: the level-up trade of each level below it."""
        level_ups = collections.defaultdict(set)

        def walk(x, src):
            if isinstance(x, dict):
                if "output" in x:
                    level = x.get("level", 1)
                    groups = [self.ing(x[k]) for k in ("input", "input2") if x.get(k)] + ["entity:btcf:villager"]
                    if level > 1:
                        groups.append(f"villager:{src}:{level}")
                    self.add(self.stack(x["output"]), groups, f"trade {src} {x.get('id')}")
                    if x.get("level_up"):
                        self.add(f"villager:{src}:{level + 1}", groups, f"level-up trade {src} {x.get('id')}")
                        level_ups[src].add(level)
                for v in x.values():
                    walk(v, src)
            elif isinstance(x, list):
                for v in x:
                    walk(v, src)

        for name, table in self.dump["trades"].items():
            # Nightmare adds trades of its own and takes some BTW ones away, only while it is on
            removed = set(table.get("nightmare_removed", [])) if self.nightmare else set()
            walk([t for t in table["trades"] if t["id"] not in removed], name)
            if self.nightmare:
                walk(table.get("nightmare_trades", []), name)
            # a level without a level-up trade is passed by trading alone
            for level in range(1, 5):
                if level not in level_ups[name]:
                    self.add(f"villager:{name}:{level + 1}", [f"villager:{name}:{level}"] if level > 1 else
                             ["entity:btcf:villager"], f"trading {name} past level {level}")

    def loot_entries(self, table, seen):
        out = set()
        if table in seen:
            return out
        seen.add(table)

        def walk(x):
            if isinstance(x, dict):
                t = x.get("type", "")
                if t.endswith("item") and "name" in x:
                    name = x["name"]
                    out.add("minecraft:enchanted_book" if name == "minecraft:book" and "enchant" in json.dumps(x) else name)
                    out.add(name)
                elif t.endswith("loot_table") and "name" in x:
                    out.update(self.loot_entries(x["name"], seen))
                elif t.endswith("tag") and "name" in x:
                    out.update(self.tag(x["name"]))
                for v in x.values():
                    walk(v)
            elif isinstance(x, list):
                for v in x:
                    walk(v)

        walk(self.dump["lootTables"].get(table))
        return out

    def chests(self):
        """Structure chests and fishing. Kept apart: an item that only comes from luck is worth knowing about."""
        for table in self.dump["lootTables"]:
            path = table.split(":", 1)[1]
            if not (path.startswith("chests/") or path.startswith("gameplay/fishing") or path.startswith("archaeology/")
                    or path == "gameplay/piglin_bartering"):
                continue
            need = []
            if re.search(r"nether|bastion|piglin", path):
                need = ["dim:nether"]
            elif "end_city" in path:
                need = ["dim:end", "stage:dragon"]
            self.add(sorted(self.loot_entries(table, set())), need, f"loot {table}")

    # ---- hand written
    def hand_rules(self):
        items = set(self.items)
        mods = set(self.dump["mods"])

        def expand(rule):
            text = json.dumps(rule)
            if "{wood}" in text:
                return [json.loads(text.replace("{wood}", w)) for w in WOODS]
            if "{colour}" in text:
                return [json.loads(text.replace("{colour}", c)) for c in COLOURS]
            return [rule]

        for raw in self.spec["rules"]:
            if "//" in raw and "gives" not in raw:
                continue
            for r in expand(raw):
                if r.get("mod") and r["mod"] not in mods:
                    continue
                if r.get("mode") == "nightmare" and self.mode is self.dump["modes"]["plain"]:
                    continue
                needs = [frozenset(self.resolve(n)) for n in r.get("needs", [])]
                self.add(r["gives"], needs, "rule: " + r["why"])
                for fact in r["gives"]:
                    if re.fullmatch(r"(btcf|create|mekanism|tconstruct|iceandfire):[a-z0-9_/]+", fact) and fact not in items \
                            and fact.split(":")[0] in mods | {"btcf"}:
                        self.problems.append(f"rules.json gives {fact}, which is not an item")

    def resolve(self, n):
        out = set()
        for x in n if isinstance(n, list) else [n]:
            if x.startswith("#"):
                out |= set(self.tag(x[1:]))
            else:
                out.add(x)
        return out or {"nothing"}

    def fluid_rules(self):
        for item, info in self.items.items():
            fluid = info.get("fluid")
            if fluid:
                self.add("fluid:" + fluid, [item], f"emptying {item}")
                if item.endswith("_bucket"):
                    self.add(item, ["fluid:" + fluid, "minecraft:bucket"], f"bucket of {fluid}")
        for fact in {f for r in self.rules for g in r.needs for f in g if f.startswith("tool:")}:
            self.add(fact, [fact[5:]], "holding the tool")

    def build(self, with_loot, with_structures=True):
        self.recipes()
        self.world(with_structures)
        self.blocks()
        self.mobs()
        self.trades()
        self.hand_rules()
        if with_loot:
            self.chests()
        self.fluid_rules()


def solve(rules, closed):
    """Forward chaining. Returns fact -> (rule that first gave it, round). Facts in `closed` are never granted."""
    waiting = collections.defaultdict(list)
    missing = []
    queue = []
    for i, r in enumerate(rules):
        missing.append(len(r.needs))
        for gi, group in enumerate(r.needs):
            for fact in group:
                waiting[fact].append((i, gi))
        if not r.needs:
            queue.append(i)
    have = {}
    done = set()
    depth = 0
    while queue:
        depth += 1
        fired, queue = queue, []
        new = []
        for i in fired:
            for fact in rules[i].gives:
                if fact not in have and fact not in closed:
                    have[fact] = (i, depth)
                    new.append(fact)
        for fact in new:
            for i, gi in waiting.get(fact, ()):
                if (i, gi) not in done:
                    done.add((i, gi))
                    missing[i] -= 1
                    if missing[i] == 0:
                        queue.append(i)
    return have


def stages(rules):
    """fact -> the first stage (index into STAGES) at which it can be had."""
    first = {}
    for n in range(len(STAGES)):
        for fact in solve(rules, set(GATES[n:])):
            first.setdefault(fact, n)
    return first


def chain(rules, have, fact, lines, seen, indent=0, limit=120):
    if len(lines) >= limit:
        return
    if fact in seen:
        lines.append("  " * indent + f"{fact} (above)")
        return
    seen.add(fact)
    i, _ = have[fact]
    rule = rules[i]
    lines.append("  " * indent + f"{fact}  <- {rule.src}")
    for group in rule.needs:
        options = [f for f in group if f in have and have[f][1] < have[fact][1]]
        if options:
            best = min(options, key=lambda f: (have[f][1], f))
            chain(rules, have, best, lines, seen, indent + 1, limit)


def why(book, have, fact):
    if fact in have:
        lines = []
        chain(book.rules, have, fact, lines, set())
        return "\n".join(lines)
    makers = makers_of(book.rules)
    lines = []

    printed = set()

    def down(f, stack, indent):
        if len(lines) > 60:
            return
        pad = "  " * indent
        if f not in makers:
            lines.append(f"{pad}{f}: nothing gives it (no recipe, drop, trade or rule)")
            return
        if f in printed or indent > 7:
            lines.append(f"{pad}{f}: missing")
            return
        printed.add(f)
        stack = stack | {f}
        lacking = [[g for g in r.needs if not g & have.keys()] for r in makers[f]]
        # a way that only leads back to something already being explained says nothing
        ways = [(r, groups) for r, groups in zip(makers[f], lacking) if not any(g <= stack for g in groups)]
        if not ways:
            lines.append(f"{pad}{f}: only from itself")
        for r, groups in ways[:3]:
            lines.append(f"{pad}{f}: {r.src} lacks")
            for group in groups:
                down(sorted(group - stack)[0], stack, indent + 1)

    down(fact, frozenset(), 0)
    return "\n".join(lines)


def makers_of(rules):
    makers = collections.defaultdict(list)
    for r in rules:
        for g in r.gives:
            makers[g].append(r)
    return makers


def blockers(book, have, missing_items):
    """The facts that hold the most missing items back and that nothing at all gives: the roots to fix first."""
    makers = makers_of(book.rules)
    roots = collections.defaultdict(set)

    def walk(fact, origin, seen):
        if fact in seen or fact in have:
            return
        seen.add(fact)
        rs = makers.get(fact)
        if not rs:
            roots[fact].add(origin)
            return
        for r in rs:
            # picking a block back up after placing it leads nowhere
            if any(group <= seen for group in r.needs):
                continue
            for group in r.needs:
                if not group & have.keys():
                    for f in group:
                        walk(f, origin, seen)

    for item in missing_items:
        walk(item, item, set())
    return sorted(roots.items(), key=lambda kv: (-len(kv[1]), kv[0]))


def matches(entry, item, mods, mode):
    if entry.get("mods") == "alone" and mods or entry.get("mods") and entry["mods"] not in ("alone",) and entry["mods"] not in mods:
        return False
    if entry.get("mode") and entry["mode"] != mode:
        return False
    return re.fullmatch(entry["items"], item) is not None


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--dump", default=str(ROOT / "build/obtainable/dump.json"))
    ap.add_argument("--mode", choices=["nightmare", "plain", "both"], default="both",
                    help="nightmare = Nightmare Mode and M.E.A. on, as the playtest pack sets them; plain = mod defaults")
    ap.add_argument("--why", action="append", default=[])
    ap.add_argument("--update-known", action="store_true", help="rewrite the list of known gaps from this run")
    ap.add_argument("--report", default=str(ROOT / "build/obtainable/report.md"))
    args = ap.parse_args()

    dump = json.loads(Path(args.dump).read_text())
    spec = json.loads((ROOT / "tools/obtainable/rules.json").read_text())
    mods = set(dump["mods"])
    label = "with " + ", ".join(sorted(mods)) if mods else "btcf alone"
    report = [f"# Obtainability, {label}", ""]
    failures = []
    # items already known to have no source; the check fails only for one that is not on the list
    known_file = ROOT / "tools/obtainable" / ("known_with_mods.txt" if mods else "known_alone.txt")
    known = set()
    if known_file.exists():
        known = {tuple(line.split()) for line in known_file.read_text().splitlines() if line and not line.startswith("#")}
    gaps, fixed = set(), []

    for mode in ["nightmare", "plain"] if args.mode == "both" else [args.mode]:
        strict = Book(dump, mode, spec)
        strict.build(with_loot=False)
        have = solve(strict.rules, set())
        # the milestones must not depend on finding a building: walk again with the bare land only
        land = Book(dump, mode, spec)
        land.build(with_loot=False, with_structures=False)
        first = stages(land.rules)
        have_land = solve(land.rules, set())
        loot = Book(dump, mode, spec)
        loot.build(with_loot=True)
        have_loot = solve(loot.rules, set())

        for fact in args.why:
            print(f"== {fact} ({mode}; from the bare land: {'stage ' + STAGES[first[fact]] if fact in first else 'never'})")
            print(why(land, have_land, fact))
            if fact not in have_land and fact in have:
                print("With blocks of found buildings:")
                print(why(strict, have, fact))
            if fact not in have and fact in have_loot:
                print("With chest loot:")
                print(why(loot, have_loot, fact))

        unknown, lucky, excused = [], [], collections.Counter()
        for item in sorted(dump["items"]):
            if item in have:
                continue
            entry = next((e for e in spec["expected"] if matches(e, item, mods, mode)), None)
            if entry:
                excused[entry["why"]] += 1
            elif item in have_loot:
                lucky.append(item)
            else:
                unknown.append(item)
        stale = [i for i in sorted(dump["items"]) if i in have
                 and any(e.get("strict") and matches(e, i, mods, mode) for e in spec["expected"])]

        # each milestone from the poorest start that reaches it: bare land, then found buildings' blocks, then their chests
        ways = [("land", "", first), ("structures", ", with blocks of a found building", stages(strict.rules)),
                ("loot", ", needs chest loot", stages(loot.rules))]
        reached = []
        for name, goal in spec["milestones"].items():
            if goal.get("mods") and goal["mods"] not in mods or goal.get("not_mods") and goal["not_mods"] in mods:
                continue
            for kind, note, when in ways:
                got = [(when[f], f) for f in goal["any"] if f in when]
                if got:
                    break
            if not got:
                failures.append(f"[{mode}] milestone '{name}' cannot be reached: {goal['any']}")
                reached.append(f"- {name}: NEVER")
                continue
            stage, fact = min(got)
            reached.append(f"- {name}: {STAGES[stage]} ({fact}){note}")
            allowed = [w[0] for w in ways]
            if allowed.index(kind) > allowed.index(goal.get("from", "land")):
                failures.append(f"[{mode}] milestone '{name}' is no longer reachable from {goal.get('from', 'land')}{note}")
            elif stage > STAGES.index(goal["by"]):
                failures.append(f"[{mode}] milestone '{name}' now needs stage {STAGES[stage]}, expected by {goal['by']}")
        failures += [f"[{mode}] {p}" for p in strict.problems]
        gaps |= {(mode, i) for i in unknown}
        failures += [f"[{mode}] cannot be obtained: {i}" for i in unknown if (mode, i) not in known]
        fixed += [f"[{mode}] {i}" for m, i in sorted(known) if m == mode and i not in unknown]
        failures += [f"[{mode}] listed as expected-unobtainable but reachable, fix the list: {i}" for i in stale]

        reachable = sum(1 for i in dump["items"] if i in have)
        counts = collections.Counter(STAGES[first[i]] for i in dump["items"] if i in first)
        buildings = [i for i in sorted(dump["items"]) if i in have and i not in have_land]
        report += [f"## {'Nightmare Mode and M.E.A. on' if mode == 'nightmare' else 'Nightmare Mode off'}", "",
                   f"{len(dump['items'])} items, {reachable} reachable without luck, {reachable - len(buildings)} of them from the bare "
                   f"land ({', '.join(f'{counts[s]} at {s}' for s in STAGES)}).", ""]
        report += ["### Milestones", ""] + reached
        report += ["", "### Not obtainable, not expected", ""]
        report += [f"- {i}" for i in unknown] or ["- none"]
        report += ["", "### Only with blocks of a found building", ""]
        report += [f"- {i}" for i in buildings] or ["- none"]
        report += ["", "### Only from chest loot or fishing", ""]
        report += [f"- {i}" for i in lucky] or ["- none"]
        report += ["", "### Not obtainable on purpose", ""]
        report += [f"- {n} x {w}" for w, n in sorted(excused.items())] or ["- none"]
        report += ["", "### What blocks the unexpected ones", ""]
        report += [f"- {fact} blocks {len(v)}: {', '.join(sorted(v)[:6])}" for fact, v in blockers(strict, have, unknown)[:40]] or ["- none"]
        report.append("")

    if args.update_known:
        head = ["# Items tools/check_obtainable.py found no source for and that nothing in rules.json explains.",
                "# See docs/threads/obtainable.md. A line may be deleted once the item has a source.",
                "# Rewrite: python3 -I tools/check_obtainable.py --update-known"]
        known_file.write_text("\n".join(head + [f"{m} {i}" for m, i in sorted(gaps)]) + "\n")
        failures = [f for f in failures if "cannot be obtained" not in f]
    if fixed:
        print(f"check_obtainable: {len(fixed)} known gaps now have a source or a reason; remove them from {known_file.name}, e.g. {fixed[:3]}")
    Path(args.report).parent.mkdir(parents=True, exist_ok=True)
    Path(args.report).write_text("\n".join(report))
    if failures:
        print(f"check_obtainable ({label}): {len(failures)} faults; full report {args.report}")
        for f in failures[:80]:
            print("  " + f)
        return 1
    print(f"check_obtainable ({label}): no new unreachable item ({len(gaps)} known gaps); report {args.report}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
