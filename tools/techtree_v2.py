"""Tech tree v2 rules for tools/gen_techtree.py (owner answers of 2026-12-19, see docs/MODPACK_TECH_TREE.md).

Everything here is derived from the mod jars unpacked in work/scan (gitignored) at generation time, so the committed pack
holds only the changed files. Without work/scan the generator keeps the committed files of these rules and only checks
that they are present.

Output goes to two packs:
  btcf_techtree            files that need a mod (conditions) or are orphans without it (a TiC data file with no TiC)
  btcf_techtree_tinkers    selected by TechTreePack only when Tinkers' Construct is loaded: unconditional removals of the
                           vanilla and btcf tool recipes (btcf alone keeps them) and the gravel to flint recipe
"""
import glob
import json
import os
import re

FALSE = [{"type": "forge:false"}]


def mod_loaded(mod):
    return [{"type": "forge:mod_loaded", "modid": mod}]


class V2:
    def __init__(self, root, scan, main, tinkers, problems, rows):
        self.root, self.scan, self.main, self.tinkers = root, scan, main, tinkers
        self.problems, self.rows = problems, rows
        self.transformed = set()  # keys of `main`/`tinkers` entries that need work/scan to regenerate

    # ---- helpers -----------------------------------------------------------------------------------------------------
    def original(self, ns, rel):
        """JSON of data/<ns>/<rel> in the unpacked mod jar of that namespace, or None."""
        for base in self.scan.get(ns, []):
            f = os.path.join(base, "data", ns, rel)
            if os.path.exists(f):
                with open(f, encoding="utf-8") as fh:
                    return json.load(fh)
        return None

    def have_scan(self, ns):
        return bool(self.scan.get(ns))

    def row(self, era, mod, rid, action, why):
        self.rows.append({"era": era, "mod": mod, "id": rid, "action": action, "why": why})

    def put(self, pack, path, obj, transformed=False):
        text = json.dumps(obj, indent=1, ensure_ascii=False) + "\n"
        pack[path] = text
        if transformed:
            self.transformed.add((id(pack), path))

    def recipe(self, pack, rid, obj, mod, era, action, why, transformed=False):
        ns, p = rid.split(":", 1)
        out = {"conditions": mod_loaded(mod)} if mod else {}
        out.update(obj)
        if mod and obj.get("conditions"):  # keep the mod's own conditions (Mantle tag checks) after ours
            out["conditions"] = mod_loaded(mod) + obj["conditions"]
        self.put(pack, f"data/{ns}/recipes/{p}.json", out, transformed)
        self.row(era, mod or "btcf", rid, action, why)

    def disable(self, pack, rid, mod, era, why):
        ns, p = rid.split(":", 1)
        self.put(pack, f"data/{ns}/recipes/{p}.json", {"conditions": FALSE})
        self.row(era, mod, rid, "disable", why)

    # ---- the rules ---------------------------------------------------------------------------------------------------
    def run(self):
        self.tinkers_tools_only()
        self.tinkers_core()
        self.tinkers_ores()
        self.tinkers_beginner()
        self.iceandfire()
        self.create_theme()
        self.mekanism()
        self.mekanism_ore_cap()
        self.create_machines()
        self.ladder_shortcuts()

    def tinkers_tools_only(self):
        """No vanilla, BTW or Ice and Fire tools from the crafting grid. Found tools keep working and melt as before."""
        why = "Tools come from Tinkers' Construct only. Found tools still work and can be melted."
        verbs = r"(pickaxe|axe|shovel|hoe|sword)"
        vanilla = [f"{m}_{k}" for m in ("wooden", "stone", "iron", "golden", "diamond") for k in ("pickaxe", "axe", "shovel", "hoe", "sword")]
        vanilla += [f"netherite_{k}_smithing" for k in ("pickaxe", "axe", "shovel", "hoe", "sword")]
        for n in vanilla:
            self.disable(self.tinkers, f"minecraft:{n}", "minecraft", "T0", why)
        # btcf recipes whose result is one of those vanilla tools (BTW rewrote them), by path in our resources
        res = os.path.join(self.root, "src/main/resources/data")
        tool = re.compile(r"^minecraft:(wooden|stone|iron|golden|diamond)_" + verbs + "$")
        for f in sorted(glob.glob(os.path.join(res, "btcf", "recipes", "**", "*.json"), recursive=True)):
            with open(f, encoding="utf-8") as fh:
                j = json.load(fh)
            r = j.get("result")
            r = r.get("item") if isinstance(r, dict) else r
            if isinstance(r, str) and tool.match(r) and j.get("type", "").startswith("minecraft:crafting"):
                rel = os.path.relpath(f, os.path.join(res, "btcf", "recipes"))[:-5]
                self.disable(self.tinkers, f"btcf:{rel}", "btcf", "T0", why)
            elif j.get("type") == "btcf:conditional":  # the BTW stone tools are wrapped in a difficulty condition
                inner = j.get("recipe", {}).get("result")
                inner = inner.get("item") if isinstance(inner, dict) else inner
                if isinstance(inner, str) and tool.match(inner):
                    rel = os.path.relpath(f, os.path.join(res, "btcf", "recipes"))[:-5]
                    self.disable(self.tinkers, f"btcf:{rel}", "btcf", "T0", why)
        self.tinkers_tool_advancements()

    # the Tinkers tools that stand for each vanilla tool kind (hoe: the ones that till, from the tool definitions)
    TINKERS_TOOLS = {
        "pickaxe": ["tconstruct:pickaxe", "tconstruct:pickadze", "tconstruct:sledge_hammer", "tconstruct:vein_hammer"],
        "axe": ["tconstruct:hand_axe", "tconstruct:broad_axe", "tconstruct:mattock"],
        "shovel": ["btcf:shovel", "tconstruct:mattock", "tconstruct:excavator"],
        "hoe": ["tconstruct:kama", "tconstruct:mattock", "tconstruct:scythe"],
        "sword": ["tconstruct:sword", "tconstruct:cleaver", "tconstruct:dagger"],
    }

    def tinkers_tool_advancements(self):
        """An achievement that asks for a vanilla tool also takes the Tinkers tool of the same tier. Without this the whole
        chain behind the stone tools is stuck, because with Tinkers no vanilla tool can be crafted."""
        res = os.path.join(self.root, "src/main/resources/data")
        tool = re.compile(r"^minecraft:(wooden|stone|iron|golden|diamond)_(pickaxe|axe|shovel|hoe|sword)$")
        for f in sorted(glob.glob(os.path.join(res, "btcf*", "advancements", "**", "*.json"), recursive=True)):
            with open(f, encoding="utf-8") as fh:
                j = json.load(fh)
            changed = None
            for c in j.get("criteria", {}).values():
                if c.get("trigger") != "btcf:item_obtained":
                    continue
                cond = c.get("conditions", {})
                matches = [tool.match(i) for i in cond.get("items", [])]
                if not matches or not all(matches):
                    continue
                tier, kind = matches[0].group(1), matches[0].group(2)
                cond["items"] = cond["items"] + self.TINKERS_TOOLS[kind]
                if tier in ("iron", "diamond"):
                    cond["min_tier"] = f"minecraft:{tier}"
                changed = (tier, kind)
            if changed:
                ns, rel = os.path.relpath(f, res).replace(os.sep, "/").split("/advancements/")
                self.put(self.tinkers, f"data/{ns}/advancements/{rel}", j)
                self.row("T0", "tconstruct", f"{ns}:{rel[:-5]}", "advancement",
                         f"Also earned with a Tinkers {changed[1]}" + (f" of {changed[0]} tier or better." if changed[0] in ("iron", "diamond") else "."))

    def tinkers_core(self):
        mod, T = "tconstruct", "tconstruct"
        want = "Tinkers' tables"
        # --- foundry stays off (T2, needs scorched bricks and 1000 mB molten obsidian anyway): controller and scorched tanks
        for rid in ("smeltery/casting/scorched/foundry_controller", "smeltery/scorched/fuel_tank",
                    "smeltery/scorched/ingot_tank", "smeltery/scorched/proxy_tank"):
            if self.have_scan(T) and self.original(T, f"recipes/{rid}.json") is None:
                self.problems.append(f"tconstruct:{rid}: no such recipe in the mod jar")
            self.disable(self.main, f"tconstruct:{rid}", mod, "T1", "The foundry cannot be crafted yet (Nether metals gate). The seared smeltery can.")
        # --- no cast Eye of Ender (owner, 2026-12-25): the librarian's trade must not be skipped
        self.disable(self.main, "tconstruct:smeltery/casting/ender/eye", mod, "T3", "No Eye of Ender from molten ender: it comes from the librarian's trade, as in BTW.")
        # --- seared bricks before the Nether (owner, 2026-12-25): the brick oven cooks grout, one by one or four pressed into a block
        T1 = "Seared bricks come before the Nether: the brick oven cooks grout (owner, 2026-12-25). The stoked crucible still does too."
        grout = {"item": "tconstruct:grout"}
        for rid, obj in (
                ("seared_brick_oven", {"type": "minecraft:smelting", "category": "blocks", "ingredient": grout,
                                       "result": "tconstruct:seared_brick", "experience": 0.0, "cookingtime": 800}),
                ("grout_block", {"type": "minecraft:crafting_shaped", "category": "building", "pattern": ["GG", "GG"],
                                 "key": {"G": grout}, "result": {"item": "btcf:grout_block"}}),
                ("grout_from_block", {"type": "minecraft:crafting_shapeless", "category": "building",
                                      "ingredients": [{"item": "btcf:grout_block"}], "result": {"item": "tconstruct:grout", "count": 4}}),
                ("seared_bricks_oven", {"type": "minecraft:smelting", "category": "blocks", "ingredient": {"item": "btcf:grout_block"},
                                        "result": "tconstruct:seared_bricks", "experience": 0.0, "cookingtime": 3200}),
                ("seared_bricks_crucible", {"type": "btcf:stoked_crucible", "order": 1000, "inputs": [{"item": "btcf:grout_block"}],
                                            "outputs": [{"item": "tconstruct:seared_bricks"}], "btcf": {"source": "techtree"}})):
            self.recipe(self.main, f"btcf_techtree:tconstruct/{rid}", obj, mod, "T1", "add", T1)
        # --- the seared smeltery (controller, tanks) is allowed but slow and lava hungry, so the BTW crucible stays the early tool
        o = self.original(T, "recipes/smeltery/melting/fuel/lava.json")
        if o is not None:
            r = json.loads(json.dumps(o))
            r["rate"] = 6        # was 10: items melt at 60% speed
            r["duration"] = 50   # was 100 ticks per 50 mB: 3.3x the lava per ingot in total
            self.recipe(self.main, "tconstruct:smeltery/melting/fuel/lava", r, mod, "T1", "replace",
                        "Smeltery lava fuel: melting rate 6 (was 10) and 50 ticks per 50 mB (was 100). About 1.7x slower and 3.3x the lava per ingot. Solid fuel in the melter is unchanged.", True)
        # --- melter: no iron ingot. Copper, tin and bronze come before iron on the pickaxe ladder (owner, 2027-01-02)
        o = self.original(T, "recipes/smeltery/seared/melter.json")
        if o is not None:
            r = dict(o)
            r["pattern"] = ["BGB", "BBB"]
            # a gauge needs glass, and BTW glass comes from the stoked crucible: a block of seared bricks stands in for it
            # (owner, 2026-12-25; to undo, drop this line)
            r["key"] = {"B": o["key"]["B"], "G": {"item": "tconstruct:seared_bricks"}}
            self.recipe(self.main, "tconstruct:smeltery/seared/melter", r, mod, "T1", "replace",
                        "The melter takes seared bricks only (no iron, no glass), so copper, tin and bronze can be cast first.", True)
        # --- the alloyer from seared bricks: its own recipe needs scorched bricks from the Nether, and bronze comes before iron
        self.recipe(self.main, "tconstruct:smeltery/scorched/alloyer",
                    {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": ["B B", "BGB", "BBB"],
                     "key": {"B": {"item": "tconstruct:seared_brick"}, "G": {"item": "tconstruct:seared_bricks"}},
                     "result": {"item": "tconstruct:scorched_alloyer"}},
                    mod, "T1", "replace", "The alloyer is made from seared bricks, before the Nether: it mixes bronze.")
        # --- patterns from flint and sticks, no planks in the Stone Age
        o = self.original(T, "recipes/tables/pattern.json")
        if o is not None:
            r = dict(o)
            r["key"] = {"p": {"item": "minecraft:flint"}, "s": {"tag": "forge:rods/wooden"}}
            r["result"] = {"item": "tconstruct:pattern", "count": 3}
            self.recipe(self.main, "tconstruct:tables/pattern", r, mod, "T0", "replace",
                        "Patterns from two flint and two sticks (BTW has no planks before the iron axe or the saw). Crafted in the 2x2 grid.", True)
        # --- tables may be made from logs (planklike tag), part builder is 2x2, tinker station needs the 3x3 bench
        for kind in ("items", "blocks"):
            self.put(self.main, f"data/tconstruct/tags/{kind}/planklike.json",
                     {"replace": False, "values": [{"id": "#minecraft:logs", "required": False}]})
        self.row("T0", mod, "tconstruct:tags/planklike", "tag", "Logs count as planks for the Tinkers' tables, so the part builder (2x2) and tinker station (3x3, needs the stump bench) exist before planks do.")
        # --- no wooden heads
        # Tinkers MERGES stat files from all packs key by key (MaterialStatsManager.parse), so leaving the head out of a copy
        # removes nothing (ran: a wood head shovel still had 60 durability). A null value removes the entry.
        self.put(self.main, "data/tconstruct/tinkering/materials/stats/wood.json", {"stats": {"tconstruct:head": None}})
        self.row("T0", mod, "tconstruct:tinkering/materials/stats/wood", "data", "Wood has no head stats: no wooden pickaxe, axe or shovel heads. Wood stays good for handles and bindings.")
        # --- copper and cactus cannot be crafted into parts
        for m in ("copper", "cactus"):
            o = self.original(T, f"tinkering/materials/definition/{m}.json")
            if o is not None:
                o = json.loads(json.dumps(o))
                o["craftable"] = False
                if m == "cactus":  # owner: cactus parts are gone entirely, not craftable and not castable
                    o["hidden"] = True
                self.put(self.main, f"data/tconstruct/tinkering/materials/definition/{m}.json", o, True)
                self.row("T0", mod, f"tconstruct:tinkering/materials/definition/{m}", "data",
                         "Cactus parts are removed entirely (hidden, no part builder)." if m == "cactus" else "Copper cannot be crafted into parts at the part builder. Casting from molten copper stays.")
        for base in self.scan.get(T, []):
            mats = os.path.join(base, "data", "tconstruct", "recipes", "tools", "materials")
            for m in ("copper", "cactus"):
                for f in sorted(glob.glob(os.path.join(mats, m + ".json")) + glob.glob(os.path.join(mats, m, "*.json"))):
                    rel = os.path.relpath(f, os.path.join(base, "data", "tconstruct", "recipes"))[:-5]
                    self.disable(self.main, f"tconstruct:{rel}", mod, "T0", f"No {m} tools: material recipe off.")
        # --- the part builder takes BTW stone as a stone part: loose cobblestone, sharp stone, stone pieces (two make one)
        for rid, item, needed in (("loose_cobblestone", "btcf:loose_cobblestone", 1), ("sharp_stone", "btcf:sharp_stone", 1), ("stone_piece", "btcf:stone_piece", 2)):
            self.recipe(self.main, f"btcf_techtree:tconstruct/material_rock_{rid}",
                        {"type": "tconstruct:material", "ingredient": {"item": item}, "material": "tconstruct:rock#stone", "needed": needed, "value": 1},
                        mod, "T0", "add", f"The part builder takes {item} as stone ({needed} per unit).")
        # --- diamond and emerald upgrades cost three
        o = self.original(T, "recipes/tools/modifiers/upgrade/diamond.json")
        if o is not None:
            r = dict(o)
            r["inputs"] = [{"tag": "forge:gems/diamond", "amount_needed": 3}, {"tag": "forge:ingots/iron", "amount_needed": 3},
                           {"item": "btcf:creeper_oysters", "amount_needed": 3}]
            self.recipe(self.main, "tconstruct:tools/modifiers/upgrade/diamond", r, mod, "T3", "replace",
                        "Diamond upgrade: 3 diamonds, 3 iron ingots and 3 creeper oysters.", True)
        o = self.original(T, "recipes/tools/modifiers/upgrade/emerald.json")
        if o is not None:
            r = dict(o)
            r["inputs"] = [{"tag": "forge:gems/emerald", "amount_needed": 3}]
            self.recipe(self.main, "tconstruct:tools/modifiers/upgrade/emerald", r, mod, "T3", "replace",
                        "Emerald upgrade: 3 emeralds.", True)

    def tinkers_ores(self):
        """1:1 as in BTW: one ore chunk is one nugget (10 mB), dense ore 3 nuggets, no byproducts."""
        T, mod = "tconstruct", "tconstruct"
        amounts = {"ore_sparse": 10, "ore_singular": 10, "ore_dense": 30, "raw": 10, "raw_block": 90}
        for metal in ("iron", "gold"):
            for kind, amt in amounts.items():
                rel = f"smeltery/melting/metal/{metal}/{kind}"
                o = self.original(T, f"recipes/{rel}.json")
                if o is None:
                    if self.have_scan(T) and not (metal == "gold" and kind == "ore_sparse"):
                        self.problems.append(f"tconstruct:{rel}: no such recipe in the mod jar")
                    continue
                r = json.loads(json.dumps(o))
                old = r["result"]["amount"]
                r["result"]["amount"] = amt
                r.pop("byproducts", None)
                if "time" in r:
                    r["time"] = max(20, round(r["time"] * amt / old))
                self.recipe(self.main, f"tconstruct:{rel}", r, mod, "T1", "replace", f"{metal} ore melts 1:1 as in BTW ({amt} mB), no byproducts.", True)
        # BTW chunks: 1 chunk is a nugget, 9 chunks (the storage block) an ingot
        for metal, temp in (("iron", 800), ("gold", 700)):
            self.recipe(self.main, f"btcf_techtree:tconstruct/melt_{metal}_ore_chunk",
                        {"type": "tconstruct:melting", "ingredient": {"item": f"btcf:{metal}_ore_chunk"},
                         "result": {"amount": 10, "tag": f"forge:molten_{metal}"}, "temperature": temp, "time": 20},
                        mod, "T1", "add", f"One {metal} ore chunk melts to one nugget (10 mB).")
            self.recipe(self.main, f"btcf_techtree:tconstruct/melt_{metal}_ore_chunk_storage",
                        {"type": "tconstruct:melting", "ingredient": {"item": f"btcf:{metal}_ore_chunk_storage"},
                         "result": {"amount": 90, "tag": f"forge:molten_{metal}"}, "temperature": temp, "time": 100},
                        mod, "T1", "add", f"Nine chunks (the storage block) melt to one ingot (90 mB).")

    def tinkers_beginner(self):
        """2x2 beginner tools in the inventory, flint or stone heads and stick handle and binding (no wood heads)."""
        mod = "tconstruct"
        heads = {"flint": ({"item": "minecraft:flint"}, "tconstruct:flint"), "stone": ({"item": "btcf:stone_piece"}, "tconstruct:rock#stone")}
        shapes = {"pickaxe": ["XX", "SS"], "hand_axe": ["XS", "SS"], "shovel": ["X", "S"]}
        for tool, pat in shapes.items():
            for hname, (ing, mat) in heads.items():
                nbt = '{tic_materials:["%s","tconstruct:wood","tconstruct:wood"]}' % mat
                self.recipe(self.main, f"btcf_techtree:tconstruct/beginner_{hname}_{tool}",
                            {"type": "minecraft:crafting_shaped", "category": "equipment", "pattern": pat,
                             "key": {"X": ing, "S": {"tag": "forge:rods/wooden"}},
                             "result": {"item": f"{'btcf' if tool == 'shovel' else 'tconstruct'}:{tool}", "nbt": nbt}},  # the shovel is btcf's own Tinkers tool (btcf.tinkers)
                            mod, "T0", "add", f"Beginner {hname} {tool.replace('_', ' ')} in the 2x2 grid. Result carries its material list (untested in game).")
        # 3 gravel to a flint (BTW has no such recipe)
        self.recipe(self.tinkers, "btcf_techtree:gravel_to_flint",
                    {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [{"item": "minecraft:gravel"}] * 3,
                     "result": {"item": "minecraft:flint"}},
                    None, "T0", "add", "Three gravel make one flint, so a flint-and-stick start works without finding flint by luck.")

    def iceandfire(self):
        I, mod = "iceandfire", "iceandfire"
        # tools
        names = []
        for base in self.scan.get(I, []):
            for f in sorted(glob.glob(os.path.join(base, "data", I, "recipes", "*.json"))):
                n = os.path.basename(f)[:-5]
                if re.match(r"^(copper|silver|dragonbone|dragonsteel_(fire|ice|lightning)|myrmex_(desert|jungle))_(pickaxe|axe|shovel|hoe|sword)(_.*)?$", n) \
                        or n in ("ghost_sword", "hippogryph_sword") or re.match(r"^myrmex_sword_venom_", n) or re.match(r"^dragonbone_sword", n):
                    names.append(n)
        for n in sorted(set(names)):
            self.disable(self.main, f"iceandfire:{n}", mod, "T5", "No separate tool lines: tools come from Tinkers' Construct.")
        # dragon lairs only after the Ender Dragon. In Ice and Fire CE lairs are structures: two structure sets that
        # use random_spread. We keep their JSON and swap the placement type for btcf:dragon_defeated_spread.
        for kind in ("cave", "roost"):
            rel = f"worldgen/structure_set/dragon_{kind}.json"
            o = self.original(I, rel)
            if o is None:
                if self.have_scan(I):
                    self.problems.append(f"iceandfire:{rel}: no such structure set in the mod jar")
                continue
            o = json.loads(json.dumps(o))
            if o["placement"].get("type") != "minecraft:random_spread":
                self.problems.append(f"iceandfire:{rel}: placement is {o['placement'].get('type')}, expected minecraft:random_spread")
                continue
            o["placement"]["type"] = "btcf:dragon_defeated_spread"
            # "forge:conditions" on a datapack registry entry skips the file when Ice and Fire is absent
            o = {"forge:conditions": mod_loaded(I), **o}
            self.put(self.main, f"data/{I}/{rel}", o, True)
            self.row("T5", mod, f"iceandfire:{rel[:-5]}", "data", f"Dragon {kind}s generate only after the Ender Dragon has been killed (placement type btcf:dragon_defeated_spread).")
        # Playtest 2 (owner): Ice and Fire creatures were flying over the first night. The other creature structures and the
        # spawn features wait for the dragon too. Natural spawns of its entities are refused in code (worldgen_gate/IceAndFireSpawnGate).
        for name in ("cyclops_cave", "hydra_cave", "gorgon_temple", "siren_island", "pixie_village", "graveyard", "mausoleum"):
            rel = f"worldgen/structure_set/{name}.json"
            o = self.original(I, rel)
            if o is None:
                if self.have_scan(I):
                    self.problems.append(f"iceandfire:{rel}: no such structure set in the mod jar")
                continue
            o = json.loads(json.dumps(o))
            if o["placement"].get("type") != "minecraft:random_spread":
                self.problems.append(f"iceandfire:{rel}: placement is {o['placement'].get('type')}, expected minecraft:random_spread")
                continue
            o["placement"]["type"] = "btcf:dragon_defeated_spread"
            o = {"forge:conditions": mod_loaded(I), **o}
            self.put(self.main, f"data/{I}/{rel}", o, True)
            self.row("T5", mod, f"iceandfire:{rel[:-5]}", "data", f"{name.replace('_', ' ').capitalize()} generates only after the Ender Dragon has been killed (placement type btcf:dragon_defeated_spread).")
        for name in ("spawn_death_worm", "spawn_dragon_skeleton_fire", "spawn_dragon_skeleton_ice", "spawn_dragon_skeleton_lightning",
                     "spawn_hippocampus", "spawn_sea_serpent", "spawn_stymphalian_bird", "spawn_wandering_cyclops"):
            rel = f"worldgen/placed_feature/{name}.json"
            o = self.original(I, rel)
            if o is None:
                if self.have_scan(I):
                    self.problems.append(f"iceandfire:{rel}: no such placed feature in the mod jar")
                continue
            o = json.loads(json.dumps(o))
            o["placement"] = [{"type": "btcf:dragon_defeated"}] + o["placement"]
            o = {"forge:conditions": mod_loaded(I), **o}
            self.put(self.main, f"data/{I}/{rel}", o, True)
            self.row("T5", mod, f"iceandfire:{rel[:-5]}", "data", f"{name.replace('_', ' ').capitalize()} happens only after the Ender Dragon has been killed (placement modifier btcf:dragon_defeated first).")

    def create_theme(self):
        C, mod = "create", "create"
        why = "BTW theme: hemp and BTW gears instead of plain planks and dried kelp."
        edits = {
            "crafting/kinetics/water_wheel": lambda r: (r.update(pattern=["SRS", "RCR", "SRS"]), r["key"].update(R={"item": "btcf:rope"})),
            "crafting/kinetics/windmill_bearing": lambda r: r["key"].update(B={"item": "btcf:gear"}),
            "crafting/kinetics/belt_connector": lambda r: r["key"].update(D={"item": "btcf:hemp_fibers"}),
            "crafting/kinetics/white_sail": lambda r: r["key"].update(W={"item": "btcf:hemp_fibers"}),
        }
        for rel, fn in edits.items():
            o = self.original(C, f"recipes/{rel}.json")
            if o is None:
                if self.have_scan(C):
                    self.problems.append(f"create:{rel}: no such recipe in the mod jar")
                continue
            r = json.loads(json.dumps(o))
            fn(r)
            era = "T1"
            self.recipe(self.main, f"create:{rel}", r, mod, era, "replace", why, True)

    def mekanism(self):
        """The energy core blueprint (our item) is the key of Mekanism: one goes into the metallurgic infuser."""
        self.recipe(self.main, "btcf_techtree:mekanism/energy_core_blueprint",
                    {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": ["SRS", "SNE", "SRS"],
                     "key": {"S": [{"tag": "forge:ingots/steel"}, {"item": "btcf:soulforged_steel_ingot"}], "R": {"item": "minecraft:redstone_block"},
                             "N": {"item": "minecraft:nether_star"}, "E": {"item": "minecraft:ender_eye"}},
                     "result": {"item": "btcf:energy_core_blueprint"}},
                    "mekanism", "T3", "add", "Blueprint: nether star, four steel ingots (soulforged steel works too), two redstone blocks and an eye of ender. Needs the Wither.")
        # Mekanism Generators is in the pack for its fission chain (MekaSuit, Meka-Tool, QIO, antimatter); its cheap power is not.
        # The two armour modules are built around one of these generators, so they go with them.
        why = "Power comes from Create until late in the game (owner, 2026-12-25): no cheap Mekanism generator. Fission, turbine and fusion stay."
        for rid in ("generator/heat", "generator/solar", "generator/advanced_solar", "generator/wind", "generator/bio",
                    "generator/gas_burning", "module_geothermal_generator_unit", "module_solar_recharging_unit"):
            self.disable(self.main, f"mekanismgenerators:{rid}", "mekanismgenerators", "T3", why)

    # Mekanism ore chains: purifying (ore to clumps, 3x), injecting (ore to shards, 4x) and dissolution (ore to slurry, 5 crystals) are cut
    # to 2 ingots per ore, the same as the enrichment chamber. (Owner 2026-12-20: no ore multiplying beyond 2x.)
    ORE_CAP = 2
    CRYSTAL_MB = 200  # slurry per crystal in Mekanism's crystallizer recipes

    @staticmethod
    def _ore_units(item_input):
        """Ores one recipe eats: a raw ore block counts as 9 raw ores."""
        tag = item_input.get("ingredient", {}).get("tag", "")
        return item_input.get("amount", 1) * (9 if tag.startswith("forge:storage_blocks/raw_") else 1)

    def mekanism_ore_cap(self):
        mod = "mekanism"
        if not self.have_scan(mod):
            return
        base = os.path.join(self.scan[mod][0], "data", mod, "recipes", "processing")
        kinds = {"clump": "mekanism:purifying", "shard": "mekanism:injecting", "slurry/dirty": "mekanism:dissolution"}
        for kind, rtype in kinds.items():
            for f in sorted(glob.glob(os.path.join(base, "*", *kind.split("/"), "from_*.json"))):
                rel = os.path.relpath(f, os.path.join(self.scan[mod][0], "data", mod, "recipes"))[:-5].replace(os.sep, "/")
                if not re.search(r"from_(ore|raw_ore|raw_block)$", rel):
                    continue
                with open(f, encoding="utf-8") as fh:
                    j = json.load(fh)
                if j.get("type") != rtype:
                    self.problems.append(f"mekanism:{rel}: type {j.get('type')}, expected {rtype}")
                    continue
                units = self._ore_units(j["itemInput"])
                out = dict(j["output"])
                if "count" in out:
                    new = min(out["count"], self.ORE_CAP * units)
                    if new == out["count"]:
                        continue
                    out["count"] = new
                else:
                    new = min(out["amount"], self.ORE_CAP * self.CRYSTAL_MB * units)
                    if new == out["amount"]:
                        continue
                    out["amount"] = new
                r = dict(j)
                r["output"] = out
                self.recipe(self.main, f"mekanism:{rel}", r, mod, "T3", "replace",
                            f"Ore multiplying is capped at 2 ingots per ore: {units} ore(s) give at most {self.ORE_CAP * units} (chain {kind}).", True)

    def create_machines(self):
        """The BTW saw and mill stone recipes also run on the Create mechanical saw and millstone (the BTW machines stay)."""
        res = os.path.join(self.root, "src/main/resources/data/btcf/recipes")
        cut = skipped = 0
        # the woods BTW never had keep their saw recipes next to the others, not in saw/
        modern = glob.glob(os.path.join(res, "modern_*_saw_planks.json"))
        for f in sorted(glob.glob(os.path.join(res, "saw", "*.json"))) + sorted(modern):
            j = json.load(open(f, encoding="utf-8"))
            blocks = j.get("input", {}).get("blocks", [])
            if not blocks:
                skipped += 1
                continue
            name = os.path.basename(f)[:-5]
            self.recipe(self.main, f"btcf_techtree:create/cutting/{name}",
                        {"type": "create:cutting", "ingredients": [blocks[0] and {"item": blocks[0]} if len(blocks) == 1 else [{"item": b} for b in blocks]],
                         "results": [{k: v for k, v in o.items() if k in ("item", "count")} for o in j["outputs"]], "processingTime": 50},
                        "create", "T1", "add", "The BTW saw recipe on the Create mechanical saw.")
            cut += 1
        # not a BTW saw recipe: the BTW saw cuts a placed companion cube into slabs (CompanionCubeBlock), which Create's saw
        # cannot do to a block, so it gets the same result as a cutting recipe
        self.recipe(self.main, "btcf_techtree:create/cutting/companion_slab",
                    {"type": "create:cutting", "ingredients": [{"item": "btcf:companion_cube"}],
                     "results": [{"item": "btcf:companion_slab", "count": 2}], "processingTime": 50},
                    "create", "T1", "add", "The BTW saw cuts the companion cube into two slabs.")
        # the mill stone recipes live in tools/gen_create_pack.py (merged to 4 result lines, processing time 100); mirroring them here
        # as well gave every input two create:milling recipes, so the result depended on load order
        self.row("T1", "create", "btcf_techtree:create/cutting", "summary", f"{cut} saw recipes mirrored, {skipped} skipped (several inputs). Mill stone recipes: see gen_create_pack.py.")

    # ---- pickaxe ladder: the shortcuts (owner, 2027-01-02) ------------------------------------------------------------
    # Everything here goes into the Tinkers pack: without Tinkers there are no ladder pickaxes, and btcf alone keeps BTW.

    # False puts the soulforged mattock (a full soulforged pickaxe) back to BTW's recipe without an adamantium head
    MATTOCK_TAKES_HEAD = True

    # items no chest, mob or barter hands out any more (loot modifier btcf:remove_tagged; block drops are not touched)
    LADDER_NO_LOOT = (
        ["#forge:ingots/iron", "#forge:nuggets/iron", "#forge:raw_materials/iron", "#forge:storage_blocks/iron",
         "#forge:storage_blocks/raw_iron", "#forge:ores/iron", "btcf:iron_nugget", "btcf:iron_ore_chunk", "btcf:iron_ore_chunk_storage"]
        + [f"minecraft:{m}_pickaxe" for m in ("iron", "diamond", "netherite")]
        + [f"iceandfire:{m}_pickaxe" for m in ("copper", "silver", "dragonbone", "dragonsteel_fire", "dragonsteel_ice", "dragonsteel_lightning")]
        + [f"minecraft:netherite_{k}" for k in ("ingot", "scrap", "block", "sword", "axe", "shovel", "hoe", "helmet", "chestplate", "leggings", "boots")]
        + ["minecraft:ancient_debris", "minecraft:lodestone"])

    # Tinkers melting of iron things that stand around in the world or come as loot (Tinkers' own recipe ids, then btcf's)
    FOUND_IRON_MELTING = (
        [f"metal/iron/{n}" for n in (
            "anvil", "axes", "boots", "bucket", "cauldron", "chain", "chain_boots", "chain_chestplate", "chain_helmet",
            "chain_leggings", "chestplate", "crossbow", "helmet", "horse_armor", "ingot_1", "ingot_2", "ingot_4", "ingot_5",
            "lantern", "leggings", "nugget_3", "shovel", "sword", "tools_complement_hammer", "tools_costing_11", "tripwire")]
        + [f"btcf/{n}" for n in ("compass", "detector_rail", "flint_and_steel", "rail")])

    # blocks no pickaxe-less digger may take: everything that needs more than an iron pickaxe
    ABOVE_IRON = ["btcf:needs_ladder_deep_iron", "minecraft:needs_diamond_tool", "btcf:needs_ladder_cobalt", "btcf:needs_ladder_mithril",
                  "btcf:needs_ladder_manyullyn", "forge:needs_netherite_tool", "btcf:needs_ladder_adamantium", "btcf:needs_soulforged_steel_tool"]

    # ores the BTW Block Dispenser leaves in the world instead of picking them up whole
    LADDER_ORES = ["#forge:ores/iron", "#forge:ores/cobalt", "#forge:ores/netherite_scrap", "minecraft:ancient_debris", "tconstruct:cobalt_ore"] + [
        f"btcf:{n}_ore" for n in ("tin", "deepslate_tin", "deep_iron", "manganese", "mithril", "ardite", "adamantium")]

    STEEL_ORES = ("nm_steel_ore", "nm_deepslate_steel_ore", "nm_deep_strata_steel_ore")

    @staticmethod
    def _optional(values):
        return [{"id": v, "required": False} for v in values]

    def ladder_shortcuts(self):
        self.ladder_loot()
        self.ladder_melting()
        self.ladder_mining()
        self.ladder_recipes()
        self.ladder_trades()

    def ladder_data(self, path, obj, mod, rid, why, transformed=False, action="data"):
        self.put(self.tinkers, path, obj, transformed)
        self.row("T1", mod, rid, action, why)

    def ladder_loot(self):
        """No pickaxe, iron or netherite from loot; no Tinkers pickaxe, metal armour or metal parts either."""
        T, mod = "tconstruct", "tconstruct"
        # chests, mobs and barter of every mod
        self.ladder_data("data/btcf/tags/items/ladder_no_loot.json", {"replace": False, "values": self._optional(self.LADDER_NO_LOOT)},
                         "btcf", "btcf:tags/ladder_no_loot", "No iron, netherite or iron-and-better pickaxes from chests, mobs or barter.")
        self.put(self.tinkers, "data/forge/loot_modifiers/global_loot_modifiers.json", {"replace": False, "entries": ["btcf:ladder_no_loot"]})
        self.put(self.tinkers, "data/btcf/loot_modifiers/ladder_no_loot.json",
                 {"type": "btcf:remove_tagged", "conditions": [], "tag": "btcf:ladder_no_loot"})
        # Tinkers' own loot: the war pick (a pickaxe), random tier 3 and 4 plate armour and barter tool parts (both melt into metal)
        # the Battlesign is a shield, and the owner wants no shields (2027-01-02)
        gone = lambda table, e: (e.get("name") in ("tconstruct:war_pick", "tconstruct:battlesign") or e.get("type") == "tconstruct:tool_part"
                                 or (table == "bastion_treasure" and str(e.get("name", "")).startswith("tconstruct:plate_")))
        seen = set()
        for base in self.scan.get(T, []):
            for f in sorted(glob.glob(os.path.join(base, "data", T, "mantle", "loot_injectors", "*.json"))):
                table = os.path.basename(f)[:-5]
                with open(f, encoding="utf-8") as fh:
                    j = json.load(fh)
                pools, cut = [], False
                for pool in j["pools"]:
                    keep = [e for e in pool["entries"] if not gone(table, e)]
                    cut |= len(keep) != len(pool["entries"])
                    if keep:
                        pools.append(dict(pool, entries=keep))
                if not cut:
                    continue
                seen.add(table)
                out = dict(j, pools=pools) if pools else {"conditions": FALSE, "name": j["name"], "pools": j["pools"]}
                self.ladder_data(f"data/{T}/mantle/loot_injectors/{table}.json", out, mod, f"tconstruct:mantle/loot_injectors/{table}",
                                 "No Tinkers pickaxe, metal armour, metal tool part or shield from this loot table.", True)
        if self.have_scan(T):
            for table in ("abandoned_mineshaft", "bastion_treasure", "hero_of_the_weaponsmith", "piglin_bartering", "pillager_outpost", "woodland_mansion"):
                if table not in seen:
                    self.problems.append(f"tconstruct:mantle/loot_injectors/{table}: expected something to remove")
        if self.original(T, "tinkering/mob_equipment/war_pick.json") is not None:
            self.ladder_data(f"data/{T}/tinkering/mob_equipment/war_pick.json", {"conditions": FALSE}, mod,
                             "tconstruct:tinkering/mob_equipment/war_pick", "Zombie villagers and vindicators no longer hold a war pick.", True, "disable")
        # steel and cobalt crystals: out of the geodes, out of the metal sky slime, and the ones already in old chunks drop nothing
        for name, metal, why in (("earth_geode", "steel", "steel comes from deep iron"), ("sky_geode", "steel", "steel comes from deep iron"),
                                 ("ichor_geode", "cobalt", "cobalt comes from its ore, mined with a steel pickaxe")):
            rel = f"worldgen/configured_feature/{name}.json"
            o = self.original(T, rel)
            if o is None:
                continue
            o = json.loads(json.dumps(o))
            inner = o["config"]["blocks"]["inner_placements"]
            keep = [s for s in inner if s["Name"] != f"tconstruct:{metal}_cluster"]
            if len(keep) == len(inner):
                self.problems.append(f"tconstruct:{rel}: no {metal} cluster to remove")
            o["config"]["blocks"]["inner_placements"] = keep
            self.ladder_data(f"data/{T}/{rel}", o, mod, f"tconstruct:{rel[:-5]}", f"No {metal} crystals in this geode: {why}.", True)
        o = self.original(T, "loot_tables/entities/sky_slime.json")
        if o is not None:
            o = json.loads(json.dumps(o))
            cut = 0
            for pool in o["pools"]:
                keep = [e for e in pool["entries"] if e.get("name") != "tconstruct:steel_shard"]
                cut += len(pool["entries"]) - len(keep)
                pool["entries"] = keep
            o["pools"] = [pool for pool in o["pools"] if pool["entries"]]
            if not cut:
                self.problems.append("tconstruct:loot_tables/entities/sky_slime: no steel shard to remove")
            self.ladder_data(f"data/{T}/loot_tables/entities/sky_slime.json", o, mod, "tconstruct:loot_tables/entities/sky_slime",
                             "Metal sky slimes drop no steel shards.", True)
        for metal in ("steel", "cobalt"):
            if self.original(T, f"loot_tables/blocks/{metal}_cluster.json") is not None:
                self.ladder_data(f"data/{T}/loot_tables/blocks/{metal}_cluster.json", {"type": "minecraft:block", "pools": []}, mod,
                                 f"tconstruct:loot_tables/blocks/{metal}_cluster", f"A {metal} crystal left in an old chunk drops nothing.", True)

    def ladder_melting(self):
        """Found iron blocks and gear do not melt or smelt back into iron."""
        T = "tconstruct"
        why = "Found iron blocks and iron gear do not melt back: iron comes from ore (pickaxe ladder)."
        res = os.path.join(self.root, "src/main/resources/data")
        for n in self.FOUND_IRON_MELTING:
            rel = f"recipes/smeltery/melting/{n}.json"
            if self.have_scan(T) and self.original(T, rel) is None and not os.path.exists(os.path.join(res, T, rel)):
                self.problems.append(f"tconstruct:{rel}: no such melting recipe")
            self.disable(self.tinkers, f"tconstruct:smeltery/melting/{n}", T, "T1", why)
        # a live zombie or iron golem in a smeltery, and a melted zombie head, would give iron before the bronze pickaxe
        for n in ("zombie", "iron_golem", "heads/zombie"):
            rel = f"recipes/smeltery/entity_melting/{n}.json"
            if self.have_scan(T) and self.original(T, rel) is None:
                self.problems.append(f"tconstruct:{rel}: no such melting recipe")
            self.disable(self.tinkers, f"tconstruct:smeltery/entity_melting/{n}", T, "T1",
                         "Zombies, iron golems and zombie heads do not melt into iron: iron comes from ore (pickaxe ladder).")
        # btcf's own copy of the powered rail recipe gives iron as a byproduct
        with open(os.path.join(res, T, "recipes/smeltery/melting/metal/gold/powered_rail.json"), encoding="utf-8") as fh:
            r = json.load(fh)
        r.pop("byproducts")
        r.pop("conditions")
        self.recipe(self.tinkers, "tconstruct:smeltery/melting/metal/gold/powered_rail", r, T, "T1", "replace", why)
        # vanilla's furnace recipes that turn iron gear into a nugget (the BTW brick oven runs them)
        for n in ("iron_nugget_from_smelting", "iron_nugget_from_blasting"):
            self.disable(self.tinkers, f"minecraft:{n}", "minecraft", "T1", why)

    def ladder_mining(self):
        """Machines that dig without a pickaxe leave the higher steps alone."""
        self.ladder_data("data/create/tags/blocks/non_breakable.json",
                         {"replace": False, "values": self._optional("#" + t for t in self.ABOVE_IRON)},
                         "create", "create:tags/blocks/non_breakable", "Create drills and saws break only what an iron pickaxe can mine.")
        self.ladder_data("data/btcf/tags/blocks/ladder_ores.json", {"replace": False, "values": self._optional(self.LADDER_ORES)},
                         "btcf", "btcf:tags/blocks/ladder_ores", "The BTW Block Dispenser does not pick ladder ores up whole.")
        self.put(self.tinkers, "data/btcf/tags/blocks/block_dispenser_keeps.json", {"replace": False, "values": ["#btcf:ladder_ores"]})
        # Nightmare Mode's steel ore: its nuggets need a pickaxe that can harvest the ore, so TNT and creepers give nothing
        for n in self.STEEL_ORES:
            with open(os.path.join(self.root, "src/main/resources/data/btcf/loot_tables/blocks", n + ".json"), encoding="utf-8") as fh:
                j = json.load(fh)
            for pool in j["pools"]:
                pool["conditions"] = pool.get("conditions", []) + [{"condition": "btcf:tool_can_harvest", "block": f"btcf:{n}"}]
            self.ladder_data(f"data/btcf/loot_tables/blocks/{n}.json", j, "btcf", f"btcf:loot_tables/blocks/{n}",
                             "Steel ore drops only to a pickaxe that can harvest it (adamantium), not to explosions.")

    def _btcf_recipe(self, rel):
        with open(os.path.join(self.root, "src/main/resources/data/btcf/recipes", rel + ".json"), encoding="utf-8") as fh:
            return json.load(fh)

    def ladder_recipes(self):
        # the iron bucket, saw, cauldron and chisel also take bronze, so they do not wait for the iron pickaxe. The same
        # amounts as BTW (the bucket and chisel take nuggets; bronze nuggets come from Mekanism)
        bronze = [("crafting/shaped/0265_bucket", "#", {"tag": "forge:nuggets/bronze"}),
                  ("crafting/shaped/0011_iron_chisel", "X", {"tag": "forge:nuggets/bronze"}),
                  ("crafting/shaped/0173_saw", "Y", {"tag": "forge:ingots/bronze"}),
                  ("crafting/shaped/0176_cauldron", "#", {"tag": "forge:ingots/bronze"})]
        for rel, key, alt in bronze:
            r = self._btcf_recipe(rel)
            r["key"][key] = [r["key"][key], alt]
            if rel.endswith("0173_saw"):  # the Create pack switches the BTW saw off, and this copy must not bring it back
                r["conditions"] = r["conditions"] + [{"type": "forge:not", "value": mod_loaded("create")[0]}]
            self.recipe(self.tinkers, f"btcf:{rel}", r, None, "T1", "replace", "Bronze works in place of iron (owner, 2027-01-02).")
        # the soulforged pickaxe (and the mattock, which is one too) takes an adamantium pick head: rung 11 cannot be skipped
        head = {"item": "tconstruct:pick_head", "nbt": '{Material:"btcf:adamantium"}'}
        tools = [("soulforge/0044_steel_pickaxe", 1)] + ([("soulforge/0045_mattock", 1)] if self.MATTOCK_TAKES_HEAD else [])
        for rel, row in tools:
            r = self._btcf_recipe(rel)
            line = r["pattern"][row]
            i = line.index("X") + 1
            r["pattern"][row] = line[:i] + "A" + line[i + 1:]
            r["key"]["A"] = head
            self.recipe(self.tinkers, f"btcf:{rel}", r, None, "T5", "replace", "Takes an adamantium pick head (owner, 2027-01-02).")
        # Mekanism's Atomic Disassembler mines everything: it waits for adamantium
        o = self.original("mekanism", "recipes/atomic_disassembler.json")
        if o is not None:
            r = json.loads(json.dumps(o))
            if r["pattern"] != ["AEA", "A#A", " I "]:
                self.problems.append("mekanism:atomic_disassembler: pattern changed")
            r["pattern"] = ["AEA", "A#A", "MIM"]
            r["key"]["M"] = {"tag": "forge:ingots/adamantium"}
            self.recipe(self.tinkers, "mekanism:atomic_disassembler", r, "mekanism", "T3", "replace",
                        "The Atomic Disassembler takes two adamantium ingots.", True)

    def ladder_trades(self):
        """The BTW blacksmith sells no pickaxe that is iron or better."""
        with open(os.path.join(self.root, "src/main/resources/data/btcf/btcf_trades/blacksmith.json"), encoding="utf-8") as fh:
            j = json.load(fh)
        picks = {"minecraft:iron_pickaxe", "minecraft:diamond_pickaxe", "btcf:steel_pickaxe"}
        cut = set()
        for trade in j["trades"]:
            if "variants" in trade:
                keep = [v for v in trade["variants"] if v.get("output", {}).get("item") not in picks]
                cut |= {v["output"]["item"] for v in trade["variants"] if v not in keep}
                if not keep:
                    self.problems.append("blacksmith: a trade lost all its variants")
                trade["variants"] = keep
        if cut != picks or any(t.get("output", {}).get("item") in picks for t in j["trades"]):
            self.problems.append(f"blacksmith: pickaxe trades changed, removed {sorted(cut)}")
        self.ladder_data("data/btcf/btcf_trades/blacksmith.json", j, "btcf", "btcf:btcf_trades/blacksmith",
                         "The blacksmith sells no iron, diamond or soulforged pickaxe.")
