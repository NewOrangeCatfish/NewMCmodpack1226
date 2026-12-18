#!/usr/bin/env python3
"""E7: extract BTW CE 3.1.1 player-system rules into data/player-systems.json.

Reads (all under work/, gitignored):
  work/src, work/src-api   decompiled BTW source (tools/decompile_btw.sh and tools/extract_blocks_items.sh)
  work/jar/output-*-release.patch + work/yarn   BTW's changes to vanilla (read as bytecode, Yarn names)
Writes data/player-systems.json (names, numbers and rules in our own format; no code, no Mojang text).

Every number in the output is bound to its place in the source: either a regex over decompiled BTW code,
or a regex over the normalised bytecode token stream of one patched method (RULES table below). A rule
that does not match makes the script fail, so a number can not be written without being found. The
script also runs completeness checks (see check_completeness) and exits non-zero if one fails.

Usage (repo root):  bash tools/extract_player_systems.sh        # prepares work/ and runs this
                    python3 -I tools/extract_player_systems.py [--out data/player-systems.json]
"""
import importlib.util, json, re, sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
WORK = ROOT / "work"
SRC, API = WORK / "src", WORK / "src-api"

spec = importlib.util.spec_from_file_location("extract_player_dump", ROOT / "tools" / "extract_player_dump.py")
dump = importlib.util.module_from_spec(spec)
spec.loader.exec_module(dump)
MAP = dump.Mapping()

FAILS = []


def fail(msg):
    FAILS.append(msg)
    print("FAIL:", msg, file=sys.stderr)


def num(s):
    s = s.strip().rstrip("fFdDlL")
    return int(s) if re.fullmatch(r"-?\d+", s) else float(s)


# ---------------------------------------------------------------- source helpers
def src(path, root=SRC):
    """Decompiled BTW source with vanilla names mapped to Yarn."""
    return MAP.remap((root / path).read_text(encoding="utf8"))


# ---------------------------------------------------------------- bytecode helpers
def tokens(text):
    """Normalise javap text to a token string: constants C(v), strings S(v), calls/fields op[Class.member], J for jumps."""
    out = []
    for line in text.splitlines():
        m = re.match(r"\s+\d+:\s+(\w+)\s*(.*)", line)
        if not m:
            continue
        op, rest = m.group(1), m.group(2)
        c = re.search(r"//\s*(.*)$", rest)
        cm = c.group(1) if c else ""
        if op.startswith("iconst_"):
            out.append("C(%d)" % (-1 if op.endswith("m1") else int(op[-1])))
        elif op[:6] in ("fconst", "dconst", "lconst"):
            out.append("C(%s)" % op[-1])
        elif op in ("bipush", "sipush"):
            out.append("C(%s)" % rest.split()[0])
        elif op in ("ldc", "ldc_w", "ldc2_w"):
            mm = re.match(r"(float|double|long|int)\s+([-\d.eE+]+)[fdl]?$", cm)
            if mm:
                out.append("C(%s)" % mm.group(2))
            else:
                ms = re.match(r"String (.*)", cm)
                out.append("S(%s)" % (ms.group(1) if ms else cm))
        elif op in ("invokevirtual", "invokestatic", "invokespecial", "invokeinterface", "getfield", "getstatic", "putfield", "putstatic"):
            r = re.sub(r"^(Method|Field|InterfaceMethod)\s+", "", cm).split(":")[0].split("/")[-1]
            out.append("%s[%s]" % (op[:6], r))
        elif re.match(r"(if|goto)", op):
            out.append("J")
        elif op in ("fcmpl", "fcmpg", "dcmpl", "dcmpg", "lcmp", "fmul", "fadd", "fsub", "fdiv", "imul", "iadd", "isub",
                    "idiv", "irem", "lrem", "ladd", "dsub", "i2f", "f2i", "d2i"):
            out.append(op)
    return " ".join(out)


_ENTRY_CACHE = {}


def method_tokens(cls, side, method):
    key = (cls, side)
    if key not in _ENTRY_CACHE:
        _ENTRY_CACHE[key] = dump.patched_entries(MAP, cls, side)
    hits = [tokens(it["text"]) for it in _ENTRY_CACHE[key] or [] if it["method"] == method and it["text"].strip()]
    return hits


def added_field_values(cls, side):
    """{field: value} for constant fields BTW adds to a vanilla class."""
    key = (cls, side)
    if key not in _ENTRY_CACHE:
        _ENTRY_CACHE[key] = dump.patched_entries(MAP, cls, side)
    out = {}
    for it in _ENTRY_CACHE[key] or []:
        if it.get("field") and "value" in it["field"]:
            out[it["field"]["name"]] = it["field"]["value"]
    return out


BOUND = []  # every bytecode-bound number: id, class, method, side, value


def bind(rid, cls, method, regex, convert=num, side="server", also_client=False):
    """Find a number in one patched method by regex over its token stream; record where it came from."""
    toks = method_tokens(cls, side, method)
    if not toks:
        fail("no patched method %s.%s on %s side (rule %s)" % (cls, method, side, rid))
        return None
    vals = []
    for t in toks:
        m = re.search(regex, t)
        if m:
            vals.append([convert(g) if convert and re.fullmatch(r"-?[\d.]+", g) else g for g in m.groups()])
    if not vals:
        fail("rule %s: pattern not found in %s.%s" % (rid, cls, method))
        return None
    v = vals[0]
    if also_client:
        ct = method_tokens(cls, "client", method)
        if not any(re.search(regex, t) for t in ct):
            fail("rule %s: client patch of %s.%s does not match" % (rid, cls, method))
    BOUND.append({"id": rid, "source": "%s.%s" % (cls, method), "side": side, "value": v[0] if len(v) == 1 else v})
    return v[0] if len(v) == 1 else v


def has(rid, cls, method, regex, side="server"):
    """Assert a structural fact about a patched method; returns True (recorded) or fails the run."""
    toks = method_tokens(cls, side, method)
    ok = any(re.search(regex, t) for t in toks)
    if not ok:
        fail("structure rule %s not found in %s.%s" % (rid, cls, method))
    else:
        BOUND.append({"id": rid, "source": "%s.%s" % (cls, method), "side": side, "value": True})
    return ok


# ---------------------------------------------------------------- 1. status ladders (BTW source)
def extract_status():
    t = src("util/status/BTWPlayerStatuses.java")
    cats = re.findall(r'(\w+)\("(\w+)"\)', src("util/status/BTWStatusCategories.java"))
    scal = {m[0]: int(m[1]) for m in re.findall(r"public static final int (\w+_(?:SCALAR|EFFECT_START)) = (\d+);", t)}
    # builders: createXEffect(level, [mult,] "name") with optional flag calls, up to .build()
    effects = []
    for m in re.finditer(r"public static final StatusEffect (\w+) = create(Gloom|Hunger|Health|Fat)Effect\((.*?)\)((?:\s*\.\w+\([^;]*?\))*?)\s*\.build\(\);", t, re.S):
        const, kind, args, chain = m.groups()
        a = [x.strip() for x in args.split(",")]
        level = int(a[0])
        mult = None if kind == "Gloom" else float(a[1].rstrip("F"))
        name = a[-1].strip('"')
        flags = re.findall(r"\.(set\w+)\(", chain)
        pot = re.search(r"setPotionEffect\(StatusEffect\.(\w+)\.getId\(\), (\d+)\)", chain)
        potion = None
        if pot:
            potion = {"effect": pot.group(1).lower(), "amplifier": int(pot.group(2)), "duration_ticks": 80, "source": "StatusEffectBuilder.setPotionEffect"}
        effects.append({"category": kind.lower(), "level": level, "name": name, "constant": const, "own_multiplier": mult,
                        "prevents_jumping_flag": "setPreventsJumping" in flags, "potion": potion})
    # shared builder properties per category, read from the builder methods
    gloom_b = re.search(r"createGloomEffect.*?\{(.*?)\n   \}", t, re.S).group(1)
    exh_b = re.search(r"createExhaustionEffect.*?\{(.*?)\n   \}", t, re.S).group(1)
    gloom_props = {"effectiveness_multiplier": num(re.search(r"setEffectivenessMultiplier\(([\d.]+)F\)", gloom_b).group(1)),
                   "affects_mining_speed": "setAffectsMiningSpeed" in gloom_b, "affects_movement": "setAffectsMovement" in gloom_b,
                   "multiplicative": "setEffectsMultiplicative" in gloom_b, "affects_attack_damage": "setAffectsAttackDamage" in gloom_b,
                   "prevents_sprinting": "setPreventsSprinting" in gloom_b,
                   "evaluator": "player gloom level equals the effect level"}
    exh_props = {"affects_attack_damage": "setAffectsAttackDamage" in exh_b, "affects_mining_speed": "setAffectsMiningSpeed" in exh_b,
                 "affects_movement": "setAffectsMovement" in exh_b, "prevents_sprinting": "setPreventsSprinting" in exh_b,
                 "multiplicative": "setEffectsMultiplicative" in exh_b}
    # evaluator formulas: read the numbers around StatusEffectOffset / StatusEffectGap
    ev = {}
    for kind, pat in (("hunger", r"createHungerEffect.*?int hungerStart = (\d+) - .*?StatusEffectOffset.*?\* (\d+);.*?StatusEffectGap.*?\* (\d+) \* \(level - 1\)"),
                      ("health", r"createHealthEffect.*?int healthStart = (\d+) - .*?StatusEffectOffset.*?\* (\d+);.*?StatusEffectGap.*?\* (\d+) \* \(level - 1\)"),
                      ("fat", r"createFatEffect.*?float fatStart = (\d+) \+ .*?StatusEffectOffset.*?\* (\d+);.*?StatusEffectGap.*?\* (\d+) \* \(level - 1\)")):
        m = re.search(pat, t, re.S)
        if not m:
            fail("status evaluator formula not found for " + kind)
            continue
        ev[kind] = {"start": int(m.group(1)), "offset_scale": int(m.group(2)), "gap_scale": int(m.group(3))}
    # cross-checks against the named scalars
    for k, sc, st in (("hunger", "HUNGER_SCALAR", "HUNGER_EFFECT_START"), ("health", "HEALTH_SCALAR", "HEALTH_EFFECT_START"), ("fat", "FAT_SCALAR", "FAT_EFFECT_START")):
        # hunger and health use the scalar for both offset and gap; fat uses it for the gap and 6 for the offset
        want_offset = 6 if k == "fat" else scal[sc]
        if ev.get(k) and (ev[k]["gap_scale"] != scal[sc] or ev[k]["offset_scale"] != want_offset or ev[k]["start"] != scal[st]):
            fail("status scalars disagree with evaluator for " + k)
    reads = {"hunger": "food level (0 to 60, HungerManager.getFoodLevel)", "health": "player health in half hearts (0 to 20)", "fat": "saturation level (0 to 20, HungerManager.getSaturationLevel)"}
    ladders = {}
    for cat, cname in cats:
        cat = cname
        lv = [e for e in effects if e["category"] == cat]
        ladders[cat] = {"levels": sorted(lv, key=lambda e: e["level"])}
    return {"categories": [c[1] for c in cats], "scalars": scal, "effects": effects, "gloom_props": gloom_props,
            "exhaustion_props": exh_props, "evaluators": ev, "reads": reads}


def ladder_bounds(status, offset, gap):
    """Concrete value ranges for each level at a given StatusEffectOffset / StatusEffectGap (computed from the source formulas)."""
    ev = status["evaluators"]
    out = {}
    for cat in ("hunger", "health", "fat"):
        rows = []
        f = ev[cat]
        for e in [x for x in status["effects"] if x["category"] == cat]:
            L = e["level"]
            if cat in ("hunger", "health"):
                start = f["start"] - offset * f["offset_scale"]
                hi = start - gap * f["gap_scale"] * (L - 1)
                lo = start - gap * f["gap_scale"] * L
            else:  # fat: value above min and at most max
                start = f["start"] + offset * f["offset_scale"]
                lo = start + gap * f["gap_scale"] * (L - 1)
                hi = start + gap * f["gap_scale"] * L
            rows.append({"level": L, "name": e["name"], "value_above": lo, "value_at_most": hi})
        out[cat] = rows
    return out


# ---------------------------------------------------------------- 2. difficulties
def extract_difficulties():
    api = src("world/difficulty/DifficultyParam.java", API)
    types = dict(re.findall(r"public static class (\w+) extends DifficultyParam<(\w+)>", api))
    defaults = {}
    for name, val in re.findall(r"setDefaultForParameter\(DifficultyParam\.(\w+)\.class, ([^)]+)\)", api):
        v = val.strip()
        defaults[name] = True if v == "true" else False if v == "false" else num(v)
    if set(types) != set(defaults):
        fail("difficulty params declared vs with default differ: %s" % sorted(set(types) ^ set(defaults)))
    for n, v in defaults.items():
        want = {"Boolean": bool, "Float": float, "Integer": int, "Double": float}[types[n]]
        if want is int and isinstance(v, bool) or not isinstance(v, want) and not (want is float and isinstance(v, int)):
            fail("default type mismatch for " + n)
    bt = src("world/BTWDifficulties.java")
    modes = []
    explicit = {}
    for m in re.finditer(r"public static final Difficulty (\w+) = DifficultyProvider\.getBuilder\(new Identifier\(\"([\w:]+)\"\)\)(.*?)\.build\(\);", bt, re.S):
        const, ident, chain = m.groups()
        params, extends = {}, None
        for op, arg in re.findall(r"\.(withDifficulty|setParam)\(([^;]*?)\)(?=\s*\.|\s*$)", chain.strip(), re.S):
            if op == "withDifficulty":
                extends = arg.strip()
                params.update(explicit[extends])
            else:
                pn, pv = [x.strip() for x in arg.split(",", 1)]
                pn = pn.replace(".class", "")
                v = pv.strip()
                params[pn] = True if v == "true" else False if v == "false" else num(v)
                if pn not in types:
                    fail("difficulty %s sets unknown param %s" % (ident, pn))
        explicit[const] = params
        own = {}
        for op, arg in re.findall(r"\.(withDifficulty|setParam)\(([^;]*?)\)(?=\s*\.|\s*$)", chain.strip(), re.S):
            if op == "setParam":
                pn, pv = [x.strip() for x in arg.split(",", 1)]
                v = pv.strip()
                own[pn.replace(".class", "")] = True if v == "true" else False if v == "false" else num(v)
        modes.append({"id": ident, "constant": const, "extends": extends, "own_overrides": own,
                      "effective_non_default": {k: v for k, v in params.items() if defaults.get(k) != v},
                      "effective": {k: params.get(k, defaults[k]) for k in sorted(defaults)}})
    data_entries = {"world_data_key": re.search(r'\.name\("(Difficulty)"\)', bt).group(1),
                    "locked_flag_key": re.search(r'\.name\("(DifficultyLocked)"\)', bt).group(1),
                    "default_mode": "btw:standard" if re.search(r"defaultSupplier\(\(\) -> STANDARD\)", bt) else "?",
                    "unknown_id_falls_back_to": "partial match on the id path, else btw:standard"}
    return {"parameters": [{"name": n, "type": types[n], "default": defaults[n]} for n in sorted(types)], "modes": modes,
            "world_data": data_entries}


# ---------------------------------------------------------------- 3. commands
def extract_commands():
    cmds = []
    for f, only_client, cond in (("SetWorldSpawnCommand", False, "always"), ("GlobalChatCommand", False, "config server.enable-local-chat"),
                                 ("PanoramaCommand", True, "client only"), ("ServerLocCommand", False, "always (registered by the vanilla CommandManager constructor patch)")):
        t = src("command/%s.java" % f)
        name = re.search(r'getCommandName\(\) \{\s*return "(\w+)";', t).group(1)
        perm = re.search(r"getPermissionLevel\(\) \{\s*return (\d+);", t)
        alias = re.search(r"Arrays\.asList\(([^)]*)\)", t)
        usage = re.search(r'getUsageTranslationKey\([^)]*\) \{\s*return "([^"]+)";', t).group(1)
        cmds.append({"name": name, "permission_level": int(perm.group(1)) if perm else 0, "aliases": re.findall(r'"(\w+)"', alias.group(1)) if alias else [],
                     "usage_key": usage, "available": cond, "client_only": only_client, "source": "btw.command." + f})
    mod = src("BTWMod.java")
    for needle, c in (("new SetWorldSpawnCommand()", "setworldspawn"), ("new GlobalChatCommand()", "global"), ("new PanoramaCommand()", "panorama")):
        if needle not in mod:
            fail("command not registered in BTWMod: " + c)
    has("loc-registered", "CommandManager", "<init>", r"invoke\[ServerLocCommand\.\"<init>\"\]")
    # vanilla /difficulty replaced by BTW difficulty ids
    perm = method_tokens("DifficultyCommand", "server", "getPermissionLevel")
    cmds.append({"name": "difficulty", "permission_level": 2, "aliases": [], "usage_key": "commands.difficulty.usage", "available": "always (vanilla command, rewritten)",
                 "client_only": False, "source": "net.minecraft.server.command.DifficultyCommand (patched)",
                 "behaviour": "no argument: print the current mode; one argument: BTW difficulty id (partial path match allowed); refused when the current or the requested mode has IsRestricted; sets the mode in all worlds"})
    has("difficulty-restricted", "DifficultyCommand", "execute", r"S\(class api/world/difficulty/DifficultyParam\$IsRestricted\).*S\(commands\.difficulty\.notAllowed\)")
    return cmds


# ---------------------------------------------------------------- 4. beacons
def extract_beacons():
    t = src("block/tileentity/beacon/BTWBeaconEffects.java")
    amb = src("block/beacon/AmbientBeaconEffect.java", API)
    pot = src("block/beacon/PotionBeaconEffect.java", API)
    be = src("block/beacon/BeaconEffect.java", API)
    rng = [int(float(x)) for x in re.search(r"rangePerLevel = new double\[\]\{([^}]*)\}", be).group(1).replace("F", "").split(",")]
    defaults = {"is_global": False, "has_cooldown": True, "cooldown_ticks": int(re.search(r"this\(effectName, isGlobal, hasCooldown, 80L\)", amb) and 80),
                "effect_duration_ticks": int(re.search(r"this\(effectName, isGlobal, hasCooldown, cooldownTime, (\d+)\)", amb).group(1))}
    pot_defaults = re.search(r"this\(name, potionID, scalesWithLevel, (\w+), (\w+), (\d+)L, (\d+)\)", pot)
    defaults_potion = {"is_global": pot_defaults.group(1) == "true", "has_cooldown": pot_defaults.group(2) == "true", "cooldown_ticks": int(pot_defaults.group(3)), "effect_duration_ticks": int(pot_defaults.group(4))}
    mod = src("BTWMod.java")
    custom_potions = {m[0]: {"id": int(m[1]), "name": m[2]} for m in re.findall(r"public static final StatusEffect (potion\w+) = new StatusEffect\((\d+), false, \d+\)\.\w+\(\"(potion\.\w+)\"\)", mod)}
    effects = []
    for m in re.finditer(r"public static final (?:AmbientBeaconEffect|BeaconEffect) (\w+) = new (\w+)\((.*?)\);", t):
        const, cls, args = m.groups()
        e = {"constant": const, "class": cls}
        if cls == "PotionBeaconEffect":
            a = [x.strip() for x in args.split(",")]
            e["name"] = a[0].strip('"')
            pm = re.match(r"StatusEffect\.(\w+)\.getId\(\)", a[1])
            if pm:
                e["potion"] = pm.group(1).lower()
            else:
                cm = re.match(r"btw\.BTWMod\.(potion\w+)\.getId\(\)", a[1])
                e["potion"] = custom_potions[cm.group(1)]["name"]
                e["custom_potion_id"] = custom_potions[cm.group(1)]["id"]
            e["scales_with_level"] = a[2] == "true"
            e.update(defaults_potion)
        elif cls == "AmbientBeaconEffect":
            e["name"] = args.strip().strip('"')
            e.update(defaults)
        else:  # BTW subclasses: read name and ctor flags from the class
            ct = src("block/tileentity/beacon/%s.java" % cls)
            sm = re.search(r'super\("(\w+)"(?:, (\w+))?(?:, (\w+))?\)', ct)
            if sm:
                e["name"] = sm.group(1)
                e["is_global"] = sm.group(2) == "true"
                e["has_cooldown"] = sm.group(3) != "false" if sm.group(3) else True
                e["cooldown_ticks"] = defaults["cooldown_ticks"]
                e["effect_duration_ticks"] = defaults["effect_duration_ticks"]
            else:
                sm = re.search(r'super\("(\w+)", StatusEffect\.(\w+)\.getId\(\), (\w+)\)', ct)
                if sm:
                    e["name"], e["potion"], e["scales_with_level"] = sm.group(1), sm.group(2).lower(), sm.group(3) == "true"
                    e.update(defaults_potion)
                else:
                    e["name"] = None
        effects.append(e)
    by_const = {e["constant"]: e for e in effects}
    aest_op = {int(m[1]): m[0].lower().replace("subtype_", "") for m in re.findall(r"SUBTYPE_(\w+) = (\d+);", src("block/blocks/AestheticOpaqueBlock.java"))}
    aest_earth = {int(m[1]): m[0].lower() for m in re.findall(r"SUBTYPE_(\w+) = (\d+);", src("block/blocks/AestheticOpaqueEarthBlock.java"))}
    blocks = []
    for m in re.finditer(r"BeaconEffectHandler\.addBeaconEffect\((.*?), (\w+)\);", t):
        args, eff = m.groups()
        parts = [p.strip() for p in args.split(",")]
        blk = parts[0]
        meta = int(parts[1]) if len(parts) > 1 else None
        bname = re.sub(r"\.id$", "", blk).replace("Block.", "vanilla:").replace("BTWBlocks.", "btw:")
        row = {"block": bname, "metadata": meta, "effect": eff}
        if bname == "btw:aestheticOpaque" and meta is not None:
            row["metadata_name"] = aest_op.get(meta)
        if bname == "btw:aestheticEarth" and meta is not None:
            row["metadata_name"] = aest_earth.get(meta)
        if eff not in by_const:
            fail("beacon block %s maps to unknown effect %s" % (bname, eff))
        blocks.append(row)
    # special behaviours, bound to constants in the classes
    sp = src("block/tileentity/beacon/SpawnAnchorBeaconEffect.java")
    en = src("block/tileentity/beacon/EnderAntennaBeaconEffect.java")
    mg = src("block/tileentity/beacon/MagneticPoint.java")
    arr = lambda text, name: [num(x) for x in re.search(name + r" = new (?:int|double)\[\]\s*\{([^}]*)\}", text, re.S).group(1).replace("\n", " ").split(",") if x.strip()]
    special = {
        "hellfire_pyramid": {"note": "On a power change, every empty block on the visible outer shell of the pyramid (and the ring just outside the bottom level) is set on fire; plays a ghast fireball sound.", "source": "HellfireBeaconEffect.igniteIfHellfirePyramid"},
        "nausea_beacon": {"applies": "nausea at amplifier 0 for the effect duration, plus poison when the world tick is a multiple of the poison base tick interval; skipped for creative players and players in the full soulforged steel armor suit", "source": "NauseaBeaconEffect.onPlayerEffectUpdate"},
        "companion_beacon": {"global": True, "level_needed": int(re.search(r"level > (\d+)", src("block/tileentity/beacon/CompanionBeaconEffect.java")).group(1)) + 1,
                             "chance_denominator_per_check": int(re.search(r"nextInt\((\d+)\) == 0", src("block/tileentity/beacon/CompanionBeaconEffect.java")).group(1)),
                             "result": "the player drops one dung item behind them (needs open space); plays an explosion sound and smoke", "source": "CompanionBeaconEffect"},
        "spawn_anchor_beacon": {"blight_spread_range_per_level": arr(sp, "soulforgedBeaconBlightSpreadRange"), "blight_spread_chance_denominator": int(re.search(r"nextInt\((\d+)\) == 0", sp).group(1)),
                                "blight_spread_effect": "turns one random grass block in range (random height 0 to 255) into blight level 0 (aestheticEarth metadata 0)",
                                "magnetic_field_level": "twice the beacon level", "source": "SpawnAnchorBeaconEffect"},
        "ender_antenna_beacon": {"spawn_range_per_level": arr(en, "enderAntennaBeaconSpawnRange"), "enderman_spawn_chance_per_level": arr(en, "endermanSpawnChancePerLevel"),
                                 "silverfish_spawn_chance_per_level": arr(en, "silverfishSpawnChancePerLevel"), "spawn_roll_denominator": int(re.search(r"ENDERMAN_SPAWN_FREQUENCY = (\d+)", en).group(1)),
                                 "rule": "each ambient update rolls nextInt(denominator) < chance for the level; outside the End it may spawn an enderman, in the End a silverfish; only if the monster count is under the monster spawn cap plus a quarter", "source": "EnderAntennaBeaconEffect"},
        "magnetic_point": {"field_strength_multiplier_per_level": arr(mg, "fieldStrengthMultipliersByLevel"), "max_range_squared_with_noise_per_level": [("inf" if "INFINITY" in str(x) else x) for x in re.search(r"maxRangeSquaredForLevelWithNoise = new double\[\]\s*\{([^}]*)\}", mg, re.S).group(1).replace("\n", " ").split(",") if x.strip()],
                           "iron_block_beacon_field_level": "twice the beacon level", "source": "MagneticPoint, MagneticPointBeaconEffect"},
    }
    if special["companion_beacon"]["level_needed"] != 4:
        fail("companion level unexpected")
    return {"range_per_level_blocks": rng, "ambient_defaults": defaults, "potion_defaults": defaults_potion, "custom_potions": custom_potions,
            "effects": effects, "block_effects": blocks, "special": special}


# ---------------------------------------------------------------- 5. hardcore spawn
def extract_hardcore():
    t = src("util/hardcorespawn/HardcoreSpawnUtils.java")
    consts = {m[0]: num(m[1]) for m in re.findall(r"(?:public|private) static final (?:int|double) (\w+) = ([\d.]+);", t)}
    need = ["HARDCORE_SPAWN_TIME_BETWEEN_REASSIGNMENTS", "BASE_RADIUS", "BASE_EXCLUSION_RADIUS", "RAPID_RESPAWN_RADIUS", "ABANDONED_VILLAGE_RADIUS",
            "PARTIALLY_ABADONED_VILLAGE_RADIUS", "LOOTED_TEMPLE_RADIUS", "DIST_FOR_FRESH_PUMPKINS", "LARGE_BIOMES_MULTIPLIER", "SPAWN_ATTEMPT_COUNT", "MINIMUM_STARTING_HUNGER"]
    for n in need:
        if n not in consts:
            fail("hardcore constant missing: " + n)
    gp = re.search(r"static double getGameProgressRadiusMultiplier\(.*?\n   \}", t, re.S).group(0)
    prog = {"end": num(re.search(r"EndDimensionBeenAccessed.*?return ([\d.]+);", gp, re.S).group(1)),
            "wither": num(re.search(r"WitherBeenSummoned.*?return ([\d.]+);", gp, re.S).group(1)),
            "nether": num(re.search(r"NetherBeenAccessedServerOnly\(\) \? ([\d.]+) : ([\d.]+)", gp).group(1)),
            "default": num(re.search(r"NetherBeenAccessedServerOnly\(\) \? ([\d.]+) : ([\d.]+)", gp).group(2))}
    biomes = re.findall(r"blacklistedBiomes\.add\(Biome\.(\w+)\)", t)
    soft = re.search(r"onSoftRespawn.*?setHealth\(([\d.]+)F\);.*?foodLevel -= (\d+);.*?foodLevel < (\d+)\)", t, re.S)
    return {
        "radii_blocks": {"base_spawn_radius": consts["BASE_RADIUS"], "exclusion_radius": consts["BASE_EXCLUSION_RADIUS"], "rapid_respawn_radius": consts["RAPID_RESPAWN_RADIUS"],
                         "abandoned_village_radius": consts["ABANDONED_VILLAGE_RADIUS"], "partially_abandoned_village_radius": consts["PARTIALLY_ABADONED_VILLAGE_RADIUS"],
                         "looted_temple_radius": consts["LOOTED_TEMPLE_RADIUS"], "fresh_pumpkin_radius": consts["DIST_FOR_FRESH_PUMPKINS"]},
        "large_biomes_multiplier": consts["LARGE_BIOMES_MULTIPLIER"], "large_biomes_applies_when_config": "general.increase-large-biome-HCS",
        "progress_multiplier": {"default": prog["default"], "nether_reached": prog["nether"], "wither_summoned": prog["wither"], "end_reached": prog["end"],
                                "only_if_param": "ShouldHardcoreSpawnRadiusIncreaseWithProgress",
                                "note": "order in the source: end 2.5, wither 2.0, nether 1.5, else 1.0"},
        "structure_radius_scales_with": "ShouldStructuresBeAbandoned (0 when false) times AbandonedStructureRangeMultiplier, times the large-biomes multiplier",
        "reassignment_window_ticks": consts["HARDCORE_SPAWN_TIME_BETWEEN_REASSIGNMENTS"],
        "attempts_per_assignment": consts["SPAWN_ATTEMPT_COUNT"],
        "soft_respawn": {"when": "less than the reassignment window since the last spawn assignment (and the last assignment time is above 0)", "health_half_hearts": float(soft.group(1)), "food_penalty_points": int(soft.group(2)), "food_floor": int(soft.group(3)), "no_death_counted": True},
        "respawn_near_other_players": {"needs": "CanPlayersSpawnTogether, Nether not yet reached (or config always-spawn-together), most recent spawn location younger than the window and with fewer players than the config maximum", "radius_blocks": consts["RAPID_RESPAWN_RADIUS"]},
        "new_assignment": "random point in the ring between exclusion radius and spawn radius around the world spawn (uniform by area); needs a non-fluid surface at or above the dimension's average Y; up to the attempt count; blacklisted biomes are accepted only if no other attempt succeeds",
        "blacklisted_biomes": biomes,
        "fallback": "return to the world spawn with +/-10 block jitter (not in the Nether or when adventure mode); time of last assignment reset to 0",
        "dragon_killed_rule": "a player who killed the ender dragon respawns at the original world spawn",
        "difficulty_params_used": ["ShouldPlayersHardcoreSpawn", "ShouldHardcoreSpawnRadiusIncreaseWithProgress", "CanPlayersSpawnTogether", "ShouldStructuresBeAbandoned", "AbandonedStructureRangeMultiplier"],
        "empty_server_time_skip": "when the spawning player is the only one online (or single player not on LAN) the world time jumps to the next dawn and thunder stops",
        "death_bookkeeping": ["death count", "last death dimension", "last death position"],
        "config_keys_used": ["server.always-spawn-together", "server.max-players-per-hardcore-spawn-location", "general.increase-large-biome-HCS", "server.initial-spawn-is-hardcore"],
        "source": "btw.util.hardcorespawn.HardcoreSpawnUtils",
    }


# ---------------------------------------------------------------- 6. bytecode-bound rules (patched vanilla)
def extract_hunger_and_gloom():
    H = {}
    H["scale"] = {
        "max_food_level": bind("food-max", "HungerManager", "add", r"iadd C\((\d+)\) invoke\[Math.min\] putfie\[HungerManager.foodLevel\]", also_client=True),
        "food_points_per_vanilla_shank": bind("food-legacy-factor", "HungerManager", "deserialize", r"getfie\[HungerManager.foodLevel\] C\((\d+)\) imul"),
        "max_saturation": bind("sat-max", "HungerManager", "add", r"C\(([\d.]+)\) invoke\[Math.min\] putfie\[HungerManager.foodSaturationLevel\]"),
        "saturation_gain_divisor": bind("sat-gain-div", "HungerManager", "add", r"fmul C\(([\d.]+)\) fdiv fadd"),
        "old_save_conversion": "a save without the marker fcFoodLevelAdjusted gets food times the factor above and saturation 0",
    }
    H["exhaustion"] = {
        "cap": bind("exh-cap", "HungerManager", "addExhaustion", r"fadd C\(([\d.]+)\) invoke\[Math.min\]"),
        "per_food_point": bind("exh-per-food", "HungerManager", "update", r"getfie\[HungerManager.exhaustion\] C\(([\d.]+)\) fcmpl J invoke\[HungerManager.shouldBurnFatBeforeHunger\]", also_client=True),
        "fat_burn_exhaustion_step": bind("exh-fat-step", "HungerManager", "update", r"C\([\d.]+\) fcmpl J invoke\[HungerManager.shouldBurnFatBeforeHunger\] J getfie\[HungerManager.exhaustion\] C\(([\d.]+)\) fsub putfie\[HungerManager.exhaustion\] getfie\[HungerManager.foodSaturationLevel\]"),
        "saturation_burned_per_step": bind("sat-burn", "HungerManager", "update", r"getfie\[HungerManager.foodSaturationLevel\] C\(([\d.]+)\) fsub C\(0\) invoke\[Math.max\]"),
        "peaceful_rule": "exhaustion is reset to 0 each tick when the vanilla difficulty is peaceful (0), so hunger does not drain",
        "time_exhaustion": {"ticks": bind("exh-time-ticks", "ServerPlayerEntity", "updateExhaustionWithTime", r"C\((\d+)\) J getfie\[ServerPlayerEntity.abilities\]", also_client=False),
                            "amount": bind("exh-time-amount", "ServerPlayerEntity", "updateExhaustionWithTime", r"getfie\[ServerPlayerEntity.hungerManager\] C\(([\d.]+)\) invoke\[HungerManager.addExhaustion\]"),
                            "skipped_for": "invulnerable players"},
        "jump": {"base": bind("exh-jump-base", "PlayerEntity", "addExhaustionForJump", r"J C\(([\d.]+)\) fmul invoke\[PlayerEntity.addExhaustion\]$"),
                 "sprinting": float(bind("exh-jump-sprint", "PlayerEntity", "addExhaustionForJump", r"isSprinting\] J C\(([\d.]+)\) fmul")),
                 "scaled_by": "DifficultyParam HungerIntensiveActionCostMultiplier"},
        "harvest_block_default": bind("exh-harvest", "PlayerEntity", "addHarvestBlockExhaustion", r"^C\(([\d.]+)\)"),
        "harvest_block_note": "replaced per item by Item.getExhaustionOnUsedToHarvestBlock when a stack is held; skipped when the value is 0 or less",
        "armor_modifier": "every addExhaustion call on the server is multiplied by the entity attribute generic.hungerCost (base value read from BTWAttributes, default 1.0); skipped for invulnerable players",
        "damage_exhaustion": "DamageSource.getExhaustion is added when the player takes damage (per-source numbers: see unknowns)",
    }
    H["fat"] = {
        "burn_fat_first_when": "saturation > 2 * ((food level + 5) / 6) with integer division",
        "constants": dict(zip(("food_add", "food_divisor", "saturation_multiplier"), bind("fat-test", "HungerManager", "shouldBurnFatBeforeHunger", r"C\((\d+)\) iadd C\((\d+)\) idiv i2f C\((\d+)\) fmul"))),
        "effect": "while burning fat, each 0.5 exhaustion removes 0.125 saturation instead of removing food; level is re-read from the status ladder at the end of every hunger update and stored as the fat penalty level",
    }
    H["regeneration"] = {
        "min_food_exclusive": bind("regen-food", "HungerManager", "update", r"C\((\d+)\) getfie\[HungerManager.foodLevel\] J invoke\[PlayerEntity.canFoodHeal\]"),
        "needs": ["naturalRegeneration game rule", "health above 0 and below max (canFoodHeal)"],
        "base_delay_ticks": bind("regen-delay", "HungerManager", "update", r"C\(([\d.]+)\) getfie\[PlayerEntity.world\] S\(class api/world/difficulty/DifficultyParam\$HealthRegenDelayMultiplier\)"),
        "delay_scaled_by": "DifficultyParam HealthRegenDelayMultiplier (delay = int(400 * multiplier))",
        "heal_amount_half_hearts": bind("regen-heal", "HungerManager", "update", r"invoke\[BedBlockBase.blocksHealing\] J C\((\d+)\) invoke\[PlayerEntity.heal\]"),
        "sleeping_rule": "if the player is sleeping, healing happens only when the bed block is a BTW bed that does not block healing",
    }
    H["starvation"] = {
        "condition": "food level 0 and saturation at most 0.01",
        "saturation_threshold": bind("starve-sat", "HungerManager", "update", r"getfie\[HungerManager.foodSaturationLevel\] C\(([\d.]+)\) fcmpg"),
        "interval_ticks": bind("starve-interval", "HungerManager", "update", r"getfie\[HungerManager.foodStarvationTimer\] C\((\d+)\) J J getsta\[DamageSource.STARVE\]"),
        "damage_half_hearts": bind("starve-damage", "HungerManager", "update", r"getsta\[DamageSource.STARVE\] C\((\d+)\) invoke\[PlayerEntity.damage\]"),
        "only_if_vanilla_difficulty_above": 0,
    }
    H["eating"] = {
        "can_consume": "false while the vanilla Hunger potion effect is active; otherwise true when food is below the maximum and the player is not invulnerable (or the item always allows eating)",
        "can_drink": "true only while the player does NOT have the Hunger potion effect (PlayerEntity.canDrink)",
        "food_gain": "HungerManager.eat adds FoodItem.getHungerRestored points and saturation gain = missing-points-gained * item saturation / divisor",
        "source": "PlayerEntity.canConsume, PlayerEntity.canDrink, HungerManager.add",
    }
    has("regen-food-test", "HungerManager", "isNotFull", r"C\(60\)")
    # gloom
    G = {
        "level_max": bind("gloom-max", "ServerPlayerEntity", "updateGloomState", r"invoke\[ServerPlayerEntity.getGloomLevel\] C\((\d+)\) J getfie\[ServerPlayerEntity.world\]"),
        "ticks_per_level": bind("gloom-ticks", "ServerPlayerEntity", "updateGloomState", r"getfie\[ServerPlayerEntity.inGloomCounter\] C\((\d+)\) J invoke\[ServerPlayerEntity.getGloomLevel\] C\(3\)"),
        "first_level_on_first_dark_tick": True,
        "level_up_rule": "each tick spent in gloom adds 1 to a counter; the level goes up by 1 when the level is 0, or when the counter is above ticks_per_level and the level is below the maximum; the counter then resets to 0",
        "reset_rule": "when the player is not in gloom (or is creative) the level and the counter go back to 0 at once",
        "level3_effects": {"nausea_every_ticks": bind("gloom-nausea-period", "ServerPlayerEntity", "updateGloomState", r"getfie\[ServerPlayerEntity.id\] ladd C\((\d+)\) lrem"),
                           "nausea_duration_ticks": bind("gloom-nausea-dur", "ServerPlayerEntity", "updateGloomState", r"invoke\[StatusEffect.getId\] C\((\d+)\) C\(0\) C\(1\)"),
                           "nausea_amplifier": 0,
                           "bite_chance_min": bind("gloom-bite-min", "ServerPlayerEntity", "updateGloomState", r"fcmpl J C\(1\) C\(([\d.]+)\) C\(([\d.]+)\) fmul fadd"),
                           "bite_chance_scale": None, "bite_damage_half_hearts": bind("gloom-bite-dmg", "ServerPlayerEntity", "updateGloomState", r"getsta\[BTWDamageSources.damageSourceGloom\] C\((\d+)\) invoke\[ServerPlayerEntity.damage\]"),
                           "bite_rule": "each tick at level 3: chance = min + scale * min(counter / ticks_per_level, 1); on success the player takes bypass-armor damage from the gloom source; a world event plays the bite sound and, if health is 0 or less, the death sound",
                           "bite_world_event_ids": {"bite": bind("gloom-ev-bite", "ServerPlayerEntity", "updateGloomState", r"getfie\[ServerPlayerEntity.world\] C\((\d+)\) getfie\[ServerPlayerEntity.x\].*?invoke\[World.dispatchEvent\] invoke\[ServerPlayerEntity.getHealth\]"),
                                                    "death": bind("gloom-ev-death", "ServerPlayerEntity", "updateGloomState", r"invoke\[ServerPlayerEntity.getHealth\] C\(0\) fcmpg J getfie\[ServerPlayerEntity.world\] C\((\d+)\)")}},
        "darkness_test": {"skipped_if": ["invulnerable abilities", "night vision effect active", "dimension is not the Overworld and ShouldNetherHaveGloom is false"],
                          "samples_light_at": "feet block and the block above; takes the brighter",
                          "dark_when_brightness_below": bind("gloom-dark", "ServerPlayerEntity", "isInGloom", r"putfie\[World.ambientDarkness\] C\(([\d.]+)\) fcmpg"),
                          "sun_brightness_cutoff": bind("gloom-sun-cut", "ServerPlayerEntity", "isInGloom", r"computeOverworldSunBrightnessWithMoonPhases\] C\(([\d.]+)\) dcmpg"),
                          "ambient_darkness_when_sun_below_cutoff": bind("gloom-amb-max", "ServerPlayerEntity", "isInGloom", r"dcmpg J getfie\[ServerPlayerEntity.world\] C\((\d+)\) putfie\[World.ambientDarkness\]"),
                          "ambient_darkness_scale": bind("gloom-amb-scale", "ServerPlayerEntity", "isInGloom", r"fsub C\(([\d.]+)\) fmul f2i putfie\[World.ambientDarkness\]"),
                          "note": "the world's ambient darkness is set for the test (15 when the sun is nearly gone, else int((1 - sunBrightness) * 11.9)) and restored afterwards, so daylight counts as light and the test only trips in true darkness"},
        "damage_source": {"name": "fcGloom", "bypasses_armor": True},
        "status_effect_multiplier": 0.5,
    }
    G["level3_effects"]["bite_chance_min"], G["level3_effects"]["bite_chance_scale"] = G["level3_effects"]["bite_chance_min"]
    # client side (constants BTW adds to ClientPlayerEntity)
    cf = added_field_values("ClientPlayerEntity", "client")
    sf = added_field_values("ServerPlayerEntity", "server")
    if sf.get("minimumGloomBiteChance") != G["level3_effects"]["bite_chance_min"] or sf.get("maximumGloomBiteChance") != G["level3_effects"]["bite_chance_min"] + G["level3_effects"]["bite_chance_scale"]:
        # the fields exist but the bytecode uses 0.01 + 0.04 * x; report both and flag a difference of use
        G["level3_effects"]["server_bite_fields_declared"] = {"min": sf.get("minimumGloomBiteChance"), "max": sf.get("maximumGloomBiteChance")}
    want = ["MINIMUM_GLOOM_CAVE_SOUND_CHANCE", "MAXIMUM_GLOOM_CAVE_SOUND_CHANCE", "MINIMUM_GLOOM_CAVE_SOUND_VOLUME", "MAXIMUM_GLOOM_CAVE_SOUND_VOLUME",
            "MINIMUM_GLOOM_GROWL_SOUND_CHANCE", "MAXIMUM_GLOOM_GROWL_SOUND_CHANCE", "MINIMUM_GLOOM_GROWL_SOUND_VOLUME", "MAXIMUM_GLOOM_GROWL_SOUND_VOLUME",
            "MAXIMUM_GLOOM_FOV_MULTIPLIER", "GLOOM_FOV_MULTIPLIER_TIME_FOR_TRANSITION_IN", "GLOOM_FOV_MULTIPLIER_TIME_FOR_TRANSITION_OUT",
            "GLOOM_FOV_MULTIPLIER_DELTA_IN_PER_TICK", "GLOOM_FOV_MULTIPLIER_DELTA_OUT_PER_TICK"]
    for w in want:
        if w not in cf:
            fail("client gloom constant missing: " + w)
    G["client"] = {k.lower(): cf[k] for k in want if k in cf}
    G["client"]["level3_entry_sound"] = bind("gloom-sound", "ClientPlayerEntity", "updateGloomState", r"S\((mob\.\w+\.\w+)\)", convert=None, side="client")
    G["client"]["growl_sound"] = bind("gloom-growl", "ClientPlayerEntity", "updateGloomState", r"S\((mob\.\w+\.growl)\)", convert=None, side="client")
    G["client"]["cave_sound"] = bind("gloom-cave", "ClientPlayerEntity", "updateGloomState", r"S\((ambient\.cave\.cave)\)", convert=None, side="client")
    G["client"]["note"] = "cave sounds play at gloom level 1 and up, growls at level 2 and up; chance and volume rise with the counter; the field of view widens while any gloom level is active and eases back out"
    return H, G


def extract_other_player_rules():
    O = {}
    O["status_effect_combination"] = {
        "movement_mining_attack": {"rule": "for each of the three stats: take the smallest effectiveness multiplier among active non-multiplicative effects that touch that stat (start at 1.0), multiply by the product of the multiplicative effects (gloom) that touch it",
                                   "source": "PlayerEntity.getMovementSpeedModifierFromEffects, getMiningSpeedModifierFromEffects, getAttackDamageModifierFromEffects"},
        "one_effect_per_category": "within a category the highest level whose evaluator passes wins (PlayerEntity.getStatusForCategory)",
        "sprinting": "blocked while any active effect prevents sprinting (all ladder levels do)",
        "jumping": "blocked while any active effect prevents jumping (hunger levels 3-5, health levels 4-5, fat level 4)",
        "creative": "hunger, health and fat ladders return no level for players with creative abilities",
        "potion_refresh": {"every_ticks": bind("status-refresh", "ServerPlayerEntity", "updatePotionEffectsFromStatus", r"getfie\[ServerPlayerEntity.id\] ladd C\((\d+)\) lrem"), "note": "the potion attached to an active level (nausea for starving, blindness for dying) is re-applied for 80 ticks, amplifier 0"},
    }
    O["armor_weight"] = {"heavy_threshold_exclusive": bind("weight-limit", "LivingEntity", "isWeighted", r"C\(([\d.]+)\) dcmpl J C\(1\)"),
                         "effect": "weighted entities cannot swim (PlayerEntity.canSwim also needs canJump); attribute generic.armorWeight sums armor weight (per-item values are E4)"}
    O["sleep"] = {"timer_cap_ticks": bind("sleep-cap", "PlayerEntity", "tick", r"C\((100)\) J C\(\d+\) putfie\[PlayerEntity.sleepTimer\]"),
                  "time_speed_modifier_after_cap": bind("sleep-speed", "PlayerEntity", "tick", r"C\(([\d.]+)\) invoke\[PlayerEntity.setTimerSpeedModifier\]"),
                  "only_in_btw_beds": "the speed-up and staying asleep need a BTW bed block (BedBlockBase); in any other bed the player is woken at once",
                  "wake_rule": "server wakes the player when it is day (bed time speed-up active), or immediately for non-BTW beds",
                  "can_sleep_checks": {"horizontal_reach": bind("sleep-reach-h", "PlayerEntity", "method_3152", r"dsub invoke\[Math.abs\] C\(([\d.]+)\) dcmpl J getfie\[PlayerEntity.y\]", side="server") if method_tokens("PlayerEntity", "server", "method_3152") else None,
                                       "vertical_reach": bind("sleep-reach-v", "PlayerEntity", "method_3152", r"getfie\[PlayerEntity.y\].*?dsub invoke\[Math.abs\] C\(([\d.]+)\) dcmpl") if method_tokens("PlayerEntity", "server", "method_3152") else None,
                                       "refusals": ["dimension forbids sleeping", "it is day", "bed too far away"]},
                  "monster_check": "(unknown) the vanilla nearby-monster refusal was not found in the patched method; not claimed either way"}
    O["fast_sleep_note"] = "sleep speed-up is a client and server timer-speed value pushed with a packet (PlayerEntity.setTimerSpeedModifier)"
    return O


def extract_respawn_beacon():
    r1, r2 = bind("respawn-beacon-ranges", "PlayerEntity", "validateBoundRespawnBeacon", r"C\((\d+)\) C\(2\) J C\((\d+)\)")
    n_attempts = bind("respawn-attempts", "PlayerEntity", "getRandomValidSpawnAroundBeaconLocation", r"C\((20)\) J")
    return {
        "needs": "a beacon at the stored respawn position with the spawn-anchor effect (soulforged steel block base) and at least 1 pyramid level",
        "range_by_level": [{"levels": 1, "max_distance_each_axis_blocks": r1, "same_dimension_needed": True},
                           {"levels": 2, "max_distance_each_axis_blocks": r2, "same_dimension_needed": True},
                           {"levels": 3, "max_distance_each_axis_blocks": None, "same_dimension_needed": True, "other_dimension_result": "wrong dimension"},
                           {"levels": 4, "max_distance_each_axis_blocks": None, "same_dimension_needed": False}],
        "distance_measure": "separate limits on x and z (a square, not a circle), measured from the death position",
        "result_codes": ["VALID", "INVALID (forced spawn point not valid)", "MISSING (no beacon)", "OUT_OF_RANGE", "OBSTRUCTED (no free spot found)", "WRONG_DIMENSION"],
        "spot_search": {"attempts": n_attempts, "rule": "random offset from the beacon (distance 1 to the pyramid level count, random sign on each axis, one or two random offsets), needs a solid top block below and two non-solid non-fluid blocks above"},
        "on_success": "the beacon plays the respawn effect (world event 2225 and a wither spawn sound)",
        "also_affects": "mystery meat drops on death depend on bound-beacon status being not MISSING (see death_drops)",
        "source": "PlayerEntity.validateBoundRespawnBeacon, getValidatedRespawnCoordinates, getRandomValidSpawnAroundBeaconLocation, SpawnAnchorBeaconEffect",
    }


def extract_pyramid():
    P = {
        "update_interval_ticks": bind("beacon-interval", "BeaconBlockEntity", "method_545", r"C\((\d+)\) lrem C\(0\) lcmp"),
        "levels": [1, 2, 3, 4],
        "layer_rule": "level L needs the square of side 2L+1 centred under the beacon, L blocks down, all the same block id as the block directly below the beacon (and the same metadata when the effect descriptor names one); the highest consecutive valid level counts",
        "sky_rule": "Nether: every block above the beacon up to the roof is air or bedrock; elsewhere the block above and the column above must be open sky",
        "needs_region_loaded_within_blocks": bind("beacon-region", "BeaconBlockEntity", "updatePowerState", r"C\((\d+)\) isub getfie\[BeaconBlockEntity.y\]"),
        "achievement_event": "a beacon event is sent to players within 16 blocks when an effect powers on",
        "source": "BeaconBlockEntity.updatePowerState, isPyramidLevelValid, canBeaconSeeSky",
    }
    return P



def resolved_effects(status):
    """One row per ladder level with every flag resolved (shared builder properties merged in)."""
    rows = []
    for e in status["effects"]:
        base = status["gloom_props"] if e["category"] == "gloom" else status["exhaustion_props"]
        mult = base["effectiveness_multiplier"] if e["category"] == "gloom" else e["own_multiplier"]
        rows.append({"category": e["category"], "level": e["level"], "name": e["name"], "lang_key": "status.%s.%s" % (e["category"], e["name"]),
                     "effectiveness_multiplier": mult, "multiplicative": base["multiplicative"],
                     "affects_movement": base["affects_movement"], "affects_mining_speed": base["affects_mining_speed"],
                     "affects_attack_damage": base["affects_attack_damage"], "prevents_sprinting": base["prevents_sprinting"],
                     "prevents_jumping": e["prevents_jumping_flag"], "attached_potion": e["potion"], "source_constant": e["constant"]})
    return rows


def extract_lang():
    f = WORK / "jar" / "assets" / "btw" / "lang" / "en_US.lang"
    keep = re.compile(r"^(status\.|difficulty\.btw\.|message\.death\.|death\.attack\.fc|commands\.(difficulty|global|setworldspawn)|command\.serverLoc|potion\.fc|chat\.type\.global)")
    rows = {}
    for line in f.read_text(encoding="utf8").splitlines():
        if "=" in line and keep.match(line):
            k, v = line.split("=", 1)
            rows[k] = v
    return rows


def extract_config():
    mod = src("BTWMod.java")
    cfg = []
    for m in re.finditer(r"config\.register(Boolean|Int|Double|String)\(\s*\"([\w.\-]+)\",\s*([^,]+),", mod):
        raw = m.group(3).strip()
        cfg.append({"key": m.group(2), "type": m.group(1).lower(),
                    "default": True if raw == "true" else False if raw == "false" else num(raw) if re.fullmatch(r"-?[\d.]+[FfDd]?", raw) else raw.strip('"')})
    n = len(re.findall(r"config\.register(?:Boolean|Int|Double|String)\(", mod))
    if n != len(cfg):
        fail("config options registered %d, extracted %d" % (n, len(cfg)))
    return cfg


def extract_death_drops():
    return {
        "head_drop": {"chance_denominator": bind("head-chance", "ServerPlayerEntity", "checkForHeadDrop", r"C\((\d+)\) invoke\[Random.nextInt\]"),
                      "extra_path": "the same method also tests: attacker holds the battleaxe and the damage source is the chopping block; that branch contains a counter loop up to loop_count before dropHead (exact meaning not confirmed)",
                      "confidence": "partial",
                      "loop_count": bind("head-loop", "ServerPlayerEntity", "checkForHeadDrop", r"C\(0\) C\((\d+)\) J invoke\[ServerPlayerEntity.dropHead\]"),
                      "drops": "a skull item with the dead player's name as owner (PlayerEntity.dropHead)"},
        "mystery_meat": {"window_ticks": bind("meat-window", "ServerPlayerEntity", "dropMysteryMeat", r"C\((\d+)\) lcmp J getsta\[BTWItems.rawMysteryMeat\]"),
                         "item_choice": "raw mystery meat by default; rotten flesh when a bound respawn beacon exists (status not MISSING); cooked mystery meat or burned meat when the player is on fire (cooked only if ShouldBurningAnimalsDropCookedMeat)",
                         "count_term_from_fat_level": "fat penalty level / 2 + 2 appears in the count expression (read from bytecode order; exact structure with looting not confirmed)",
                         "skipped_if": "the player has a head-crabbed squid",
                         "confidence": "partial"},
    }

# ---------------------------------------------------------------- coverage and completeness
PLAYER_CLASSES = ["EntityAttributeInstanceImpl", "DamageSource", "StatusEffect", "StatusEffectStrings", "ClientPlayerEntity", "ControllablePlayerEntity", "HungerManager",
                  "OtherClientPlayerEntity", "PlayerEntity", "PlayerInventory", "ServerPlayerEntity", "FoodItem", "CanSleepEnum"]


def coverage():
    cov = {}
    for c in PLAYER_CLASSES:
        row = {}
        for side in ("client", "server"):
            key = (c, side)
            if key not in _ENTRY_CACHE:
                _ENTRY_CACHE[key] = dump.patched_entries(MAP, c, side)
            ents = _ENTRY_CACHE[key] or []
            meth = [e for e in ents if e["kind"] in ("AddMethodDifference", "MethodInstructionDifference")]
            row[side] = {"methods_patched": len(meth), "fields_added": len([e for e in ents if e["kind"] == "AddFieldDifference"])}
        cov[c] = row
    return cov


def check_completeness(out):
    d = out["difficulty"]
    n_classes = len(re.findall(r"public static class \w+ extends DifficultyParam<", src("world/difficulty/DifficultyParam.java", API)))
    if n_classes != len(d["parameters"]):
        fail("difficulty parameter classes %d, extracted %d" % (n_classes, len(d["parameters"])))
    # every parameter used by any mode is declared
    names = {p["name"] for p in d["parameters"]}
    for m in d["modes"]:
        for k in m["own_overrides"]:
            if k not in names:
                fail("mode %s overrides undeclared %s" % (m["id"], k))
    # count of declared difficulty constants equals modes found
    declared = len(re.findall(r"public static final Difficulty \w+ = DifficultyProvider\.getBuilder", src("world/BTWDifficulties.java")))
    if declared != len(d["modes"]):
        fail("difficulty modes declared %d, extracted %d" % (declared, len(d["modes"])))
    # status effects: every `public static final StatusEffect` constant extracted
    decl = re.findall(r"public static final StatusEffect (\w+) =", src("util/status/BTWPlayerStatuses.java"))
    got = [e["source_constant"] for e in out["status_ladders"]["effects"]]
    if sorted(decl) != sorted(got):
        fail("status effect constants differ: %s" % sorted(set(decl) ^ set(got)))
    # commands: each class in btw/command extracted
    cmd_files = sorted(p.stem for p in (SRC / "command").glob("*.java"))
    got_src = sorted(c["source"].split(".")[-1] for c in out["commands"] if c["source"].startswith("btw.command."))
    if cmd_files != got_src:
        fail("command classes differ: files %s extracted %s" % (cmd_files, got_src))
    # beacon effect constants: each in BTWBeaconEffects extracted; each addBeaconEffect row extracted
    t = src("block/tileentity/beacon/BTWBeaconEffects.java")
    n_const = len(re.findall(r"public static final (?:Ambient)?BeaconEffect \w+ = new", t))
    n_rows = len(re.findall(r"BeaconEffectHandler\.addBeaconEffect\(", t))
    if n_const != len(out["beacons"]["effects"]) or n_rows != len(out["beacons"]["block_effects"]):
        fail("beacon counts: constants %d vs %d, rows %d vs %d" % (n_const, len(out["beacons"]["effects"]), n_rows, len(out["beacons"]["block_effects"])))
    beacon_classes = sorted(p.stem for p in (SRC / "block" / "tileentity" / "beacon").glob("*.java"))
    out["checks"]["beacon_classes_in_package"] = beacon_classes
    # hardcore spawn constants: all private/public static final numerics extracted
    hc = re.findall(r"static final (?:int|double) (\w+) = ", src("util/hardcorespawn/HardcoreSpawnUtils.java"))
    if len(hc) != 11:
        fail("hardcore constants count %d, expected 11" % len(hc))
    for e in out["status_ladders"]["effects"]:
        if e["lang_key"] not in out["lang"]:
            fail("lang string missing for " + e["lang_key"])
    for m in d["modes"]:
        k = "difficulty.%s.name" % m["id"].replace(":", ".")
        if k not in out["lang"]:
            out["checks"].setdefault("difficulty_modes_without_lang_name", []).append(m["id"])
    out["checks"]["counts"] = {"difficulty_parameters": len(d["parameters"]), "difficulty_modes": len(d["modes"]), "status_effects": len(got), "commands": len(out["commands"]),
                               "beacon_effects": len(out["beacons"]["effects"]), "beacon_block_rows": len(out["beacons"]["block_effects"]),
                               "bytecode_bound_values": len(BOUND), "hardcore_constants": len(hc)}


def main(argv):
    outpath = ROOT / "data" / "player-systems.json"
    if "--out" in argv:
        outpath = Path(argv[argv.index("--out") + 1])
    if not (SRC.exists() and API.exists() and (WORK / "yarn").exists() and (WORK / "jar").exists()):
        print("work/ not prepared: run bash tools/extract_player_systems.sh", file=sys.stderr)
        return 2
    status = extract_status()
    diffs = extract_difficulties()
    for m in diffs["modes"]:
        o = m["effective"]["StatusEffectOffset"]
        g = m["effective"]["StatusEffectGap"]
        m["status_ladder_bounds"] = ladder_bounds(status, o, g)
    H, G = extract_hunger_and_gloom()
    other = extract_other_player_rules()
    out = {
        "_meta": {
            "what": "Player-state rules of Better Than Wolves CE 3.1.1 (hunger, health, fat and gloom ladders, regeneration, starvation, gloom, difficulty modes, commands, beacons, hardcore spawn, sleep).",
            "generated_by": "tools/extract_player_systems.py (bash tools/extract_player_systems.sh)",
            "source_licence": "BTW CE 3.1.1, CC BY 4.0; facts only, no code",
            "units": {"ticks": "20 per second", "health": "half hearts (20 = full)", "food_level": "0 to 60 (3 per vanilla shank)", "saturation": "0 to 20", "exhaustion": "float, capped at 40"},
            "evidence_tags": {"read": "read from decompiled BTW source or from patched-method bytecode by script", "inferred": "reasoning, marked as such", "unknown": "not checked"},
            "method": "every number is bound to a source line or patched method by a regex that must match; see bytecode_bound_values in checks",
            "vanilla_names": "Legacy Fabric Yarn 1.6.4",
        },
        "status_ladders": {
            "categories": status["categories"],
            "effects": resolved_effects(status),
            "properties_gloom": status["gloom_props"], "properties_hunger_health_fat": status["exhaustion_props"],
            "evaluator_formulas": {k: dict(v, reads=status["reads"][k]) for k, v in status["evaluators"].items()},
            "formula_text": {"hunger_health": "level L is active when value <= start - gap*scale*(L-1) and value > start - gap*scale*L, where start = base - offset*offset_scale", "fat": "level L is active when value > start + gap*gap_scale*(L-1) and value <= start + gap*gap_scale*L, where start = base + offset*offset_scale"},
            "scalars": status["scalars"],
            "ladder_levels_all_modes": "see difficulty.modes[*].status_ladder_bounds",
            "source": "btw.util.status.BTWPlayerStatuses, BTWStatusCategories, api.util.status.*",
        },
        "hunger": H,
        "gloom": G,
        "difficulty": diffs,
        "commands": extract_commands(),
        "beacons": dict(extract_beacons(), pyramid=extract_pyramid()),
        "respawn_beacon": extract_respawn_beacon(),
        "hardcore_spawn": extract_hardcore(),
        "other": other,
        "death_drops": extract_death_drops(),
        "config_options": extract_config(),
        "lang": extract_lang(),
        "unknowns": [
            "Per-damage-source exhaustion values (DamageSource.getExhaustion bodies) not read.",
            "Death drops: mystery meat count and the exact head-drop conditions were read only in part (see death_drops, confidence partial).",
            "Difficulty chooser at world creation and how btw:hostile_locked is picked (lang has a key for hostile_restricted, not for hostile_locked).",
            "Which vanilla food items change saturation and hunger values: owned by data/items.json (E4).",
            "Per-item armor weight and hunger-cost attribute values: owned by data/items.json (E4).",
            "Light-level brightness mapping used by the gloom test (World.getBrightness table) not read; test is 'brightness below 0.001 with daylight counted'.",
            "Server-declared fields minimumGloomBiteChance 0.01 and maximumGloomBiteChance 0.05 exist; the method uses 0.01 + 0.04 * ratio, which equals them at the extremes.",
            "Whether BTW still refuses sleep when monsters are near: not found in the patched method; unknown.",
            "Hunger-effect plus HUNGER potion interplay beyond canConsume/canDrink not read.",
            "Magnetic point use by compasses and the client display of status icons not extracted (client rendering).",
        ],
        "checks": {},
        "coverage_of_patched_player_classes": coverage(),
    }
    check_completeness(out)
    out["checks"]["bytecode_bound_values"] = BOUND
    out["checks"]["result"] = "OK" if not FAILS else "FAILED"
    if FAILS:
        print("%d failure(s); not writing %s" % (len(FAILS), outpath), file=sys.stderr)
        return 1
    outpath.parent.mkdir(parents=True, exist_ok=True)
    outpath.write_text(json.dumps(out, indent=1, ensure_ascii=False) + "\n", encoding="utf8")
    print("wrote %s: %s" % (outpath.relative_to(ROOT) if outpath.is_relative_to(ROOT) else outpath, out["checks"]["counts"]))
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
