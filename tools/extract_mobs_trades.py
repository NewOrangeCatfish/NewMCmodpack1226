#!/usr/bin/env python3 -I
"""E5 part 1: villager trades -> data/trades.json.

Reads work/src/entity/mob/villager/TradeList.java (decompiled BTW CE 3.1.1, gitignored) and the builder semantics in
work/src-api/entity/mob/villager/TradeProvider.java. Resolves vanilla Fabric intermediary names with the Legacy Fabric
Yarn 1.6.4+build.604 mapping (work/yarn/mappings/mappings.tiny). Also reads villager system constants out of the vanilla
patch dump (work/pd/class_985.txt, made by tools/extract_mobs_patch_dump.py). Output holds numbers and names only, no code.
"""
import json, re, sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
W = ROOT / "work"
SRC = W / "src/entity/mob/villager/TradeList.java"
TINY = W / "yarn/mappings/mappings.tiny"

# ---------------------------------------------------------------- Yarn lookup (intermediary -> named)
FIELDS, CLASSES = {}, {}
for ln in TINY.read_text().splitlines():
    p = ln.split("\t")
    if p[0] == "c":
        CLASSES[p[2].split("/")[-1]] = p[3].split("/")[-1]
    elif len(p) >= 5 and p[1] == "f":
        FIELDS[p[4]] = p[5] if len(p) > 5 else p[4]


def snake(n):
    return n.lower()


def camel_to_snake(n):
    return re.sub(r"(?<!^)(?=[A-Z])", "_", n).lower()


# ---------------------------------------------------------------- tiny Java expression tools
def split_args(s):
    out, depth, cur, instr = [], 0, "", False
    i = 0
    while i < len(s):
        c = s[i]
        if instr:
            cur += c
            if c == "\\":
                cur += s[i + 1]; i += 1
            elif c == '"':
                instr = False
        elif c == '"':
            instr = True; cur += c
        elif c in "([{":
            depth += 1; cur += c
        elif c in ")]}":
            depth -= 1; cur += c
        elif c == "," and depth == 0:
            out.append(cur.strip()); cur = ""
        else:
            cur += c
        i += 1
    if cur.strip():
        out.append(cur.strip())
    return out


def parse_chain(s, i):
    """s[i:] starts at 'TradeProvider.getBuilder()'. Return (calls, end_index). calls = [(name, [args...])]."""
    assert s.startswith("TradeProvider.getBuilder()", i)
    i += len("TradeProvider.getBuilder()")
    calls = []
    n = len(s)
    while i < n:
        while i < n and s[i] in " \n\t\r":
            i += 1
        if i >= n or s[i] != ".":
            break
        m = re.compile(r"\.(\w+)\(").match(s, i)
        if not m:
            break
        name = m.group(1)
        j = m.end()
        depth, instr = 1, False
        k = j
        while depth:
            c = s[k]
            if instr:
                if c == "\\":
                    k += 1
                elif c == '"':
                    instr = False
            elif c == '"':
                instr = True
            elif c == "(":
                depth += 1
            elif c == ")":
                depth -= 1
            k += 1
        calls.append((name, split_args(s[j:k - 1])))
        i = k
    return calls, i


# ---------------------------------------------------------------- name resolution
def int_or_color(e):
    e = e.strip()
    m = re.fullmatch(r"Color\.(\w+)\.colorID", e)
    if m:
        return {"color": m.group(1).lower(), "meta": COLOR[m.group(1)]}
    if re.fullmatch(r"-?\d+", e):
        return int(e)
    return {"unresolved": e}


COLOR = {}
for ln in (W / "src-api/util/color/Color.java").read_text().splitlines():
    m = re.match(r"\s+(\w+)\((\d+),", ln)
    if m:
        COLOR[m.group(1)] = int(m.group(2))


def resolve_id(e):
    """expression for an item or block id -> {'kind': item|block, 'name': ...} or None"""
    e = e.strip()
    m = re.fullmatch(r"(class_1069)\.(field_\d+)\.field_4308", e)
    if m:
        return {"kind": "item", "name": snake(FIELDS.get(m.group(2), m.group(2))), "vanilla": True}
    m = re.fullmatch(r"(class_197)\.(field_\d+)\.field_466", e)
    if m:
        return {"kind": "block", "name": snake(FIELDS.get(m.group(2), m.group(2))), "vanilla": True}
    m = re.fullmatch(r"BTWItems\.(\w+)\.field_4308", e)
    if m:
        return {"kind": "item", "name": m.group(1), "vanilla": False}
    m = re.fullmatch(r"BTWBlocks\.(\w+)\.field_466", e)
    if m:
        return {"kind": "block", "name": m.group(1), "vanilla": False}
    return None


def stack(idexpr, meta=0, mn=1, mx=1):
    r = resolve_id(idexpr)
    d = dict(r) if r else {"unresolved": idexpr}
    if meta not in (0, None):
        d["meta"] = meta
    d["min"], d["max"] = mn, mx
    return d


def trade_item(expr):
    if expr.strip() == "TradeItem.EMPTY":
        return None
    m = re.fullmatch(r"TradeItem\.(fromID|fromIDAndMetadata)\((.*)\)", expr.strip(), re.S)
    a = split_args(m.group(2))
    if m.group(1) == "fromID":
        mn = mx = 1
        if len(a) == 2:
            mn = mx = int(a[1])
        elif len(a) == 3:
            mn, mx = int(a[1]), int(a[2])
        return stack(a[0], 0, mn, mx)
    meta = int_or_color(a[1])
    mn = mx = 1
    if len(a) == 3:
        mn = mx = int(a[2])
    elif len(a) == 4:
        mn, mx = int(a[2]), int(a[3])
    return stack(a[0], meta, mn, mx)


EMERALD = "class_1069.field_4295.field_4308"
PROFESSION = {0: "farmer", 1: "librarian", 2: "priest", 3: "blacksmith", 4: "butcher"}
ENCH = {}
for ln in (W / "src-api/entity/mob/villager/TradeProvider.java").read_text().splitlines():
    pass


def build_trade(calls, flavor_ok=True):
    t = {"name": None, "profession_id": None, "level": None, "weight": 1.0, "mandatory": False, "default": False,
         "effect": False, "condition": False}
    mode = None
    buying = None
    item = None
    meta = 0
    inp = sec = out = None
    variants = []
    ench_item = None
    for name, a in calls:
        if name == "name":
            t["name"] = a[0].strip('"')
        elif name == "profession":
            t["profession_id"] = int(a[0]); t["profession"] = PROFESSION[int(a[0])]
        elif name == "level":
            t["level"] = int(a[0])
        elif name in ("buy", "sell"):
            mode = "villager_buys" if name == "buy" else "villager_sells"
            buying = name == "buy"
        elif name == "convert":
            mode = "convert"
        elif name == "enchant":
            mode = "enchant"
        elif name == "arcaneScroll":
            mode = "arcane_scroll"
        elif name == "skullConversion":
            mode = "skull_conversion"
        elif name == "variants":
            mode = "variants"
        elif name == "item":
            item = a[0]
            meta = int_or_color(a[1]) if len(a) > 1 else 0
        elif name in ("itemCount", "emeraldCost", "buySellSingle"):
            if name == "itemCount":
                mn, mx = int(a[0]), int(a[1])
                isl, osl = stack(item, meta, mn, mx), stack(EMERALD, 0, 1, 1)
            elif name == "emeraldCost":
                mn, mx = int(a[0]), int(a[1])
                isl, osl = stack(item, meta, 1, 1), stack(EMERALD, 0, mn, mx)
            else:
                isl, osl = stack(item, meta, 1, 1), stack(EMERALD, 0, 1, 1)
            if buying:
                inp, out = isl, osl
            else:
                inp, out = osl, isl
        elif name == "itemToEnchant":
            ench_item = stack(a[0], 0, 1, 1)
            inp = ench_item
        elif name == "secondaryEmeraldCost":
            sec = stack(EMERALD, 0, int(a[0]), int(a[1]))
        elif name == "input":
            inp = trade_item(a[0])
        elif name == "secondInput":
            sec = trade_item(a[0])
        elif name == "conversionCost":
            sec = stack(EMERALD, 0, int(a[0]), int(a[1]))
        elif name == "output":
            out = trade_item(a[0])
        elif name == "scrollEnchant":
            en = a[0].strip()
            mm = re.fullmatch(r"class_1127\.(field_\d+)", en)
            ench = snake(FIELDS.get(mm.group(1), mm.group(1))) if mm else en
            inp = stack("class_1069.field_4245.field_4308", 0, 1, 1)
            out = {"kind": "item", "name": "arcaneScroll", "vanilla": False, "enchantment": ench, "min": 1, "max": 1}
        elif name == "inputSkullType":
            inp = {"kind": "item", "name": snake(FIELDS.get("field_5438", "skull")), "vanilla": True, "meta": int(a[0]), "min": 1, "max": 1}
        elif name == "outputSkullType":
            out = {"kind": "item", "name": snake(FIELDS.get("field_5438", "skull")), "vanilla": True, "meta": int(a[0]), "min": 1, "max": 1}
        elif name == "addTradeVariant":
            sub, _ = parse_chain(a[0], a[0].index("TradeProvider.getBuilder()"))
            variants.append(build_trade(sub))
        elif name == "weight":
            t["weight"] = float(a[0].rstrip("fF"))
        elif name == "mandatory":
            t["mandatory"] = True
        elif name == "defaultTrade":
            t["default"] = True
        elif name == "effect":
            t["effect"] = True
            t["effect_raw_sounds"] = re.findall(r'"([a-z.]+)"', a[0])
        elif name == "condition":
            t["condition"] = True
        elif name in ("finishVariants", "build", "addToTradeList", "addAsLevelUpTrade"):
            if name == "addAsLevelUpTrade":
                t["level_up_trade"] = True
            if name == "addToTradeList":
                t["level_up_trade"] = False
        else:
            raise SystemExit("unhandled builder call " + name)
    t["mode"] = mode
    if mode == "variants":
        t["variants"] = variants
    else:
        t["villager_input"] = inp
        if sec:
            t["villager_input2"] = sec
        t["villager_output"] = out
        if mode == "enchant":
            t["villager_output"] = {"kind": "item", "name": ench_item["name"], "note": "the input item, randomly enchanted (level 10 to 19 equivalent)", "min": 1, "max": 1}
    return t


EFFECT_NOTES = {
    "btw:buy_soap": "plays a slime sound and clears the villager's dirty-peasant state (condition: only offered while the farmer is dirty)",
    "btw:convert_soulforge": "plays an anvil landing sound and a world event (id 2288)",
    "btw:convert_infused_skull_level_up": "extra effect on use (see source), same trade as convert_infused_skull",
    "btw:convert_infused_skull": "extra effect on use (see source)",
    "btw:buy_companion_cube": "plays a loud wolf hurt sound",
    "btw:buy_lightning_rod_and_soap": "plays a villager hurt sound",
}

SYSTEM = {
    "professions": {"0": "farmer", "1": "librarian", "2": "priest", "3": "blacksmith", "4": "butcher"},
    "profession_classes": {"0": "btw.entity.mob.villager.FarmerVillagerEntity", "1": "btw.entity.mob.villager.LibrarianVillagerEntity",
                           "2": "btw.entity.mob.villager.PriestVillagerEntity", "3": "btw.entity.mob.villager.BlacksmithVillagerEntity",
                           "4": "btw.entity.mob.villager.ButcherVillagerEntity"},
    "castes": {"0": {"name": "peasant", "professions": ["farmer"]}, "1": {"name": "manufacturer", "professions": ["blacksmith", "butcher"]},
               "2": {"name": "erudite", "professions": ["librarian", "priest"]}},
    "levels": {"count": 5, "xp_needed_to_level_up_by_level": {"1": 5, "2": 7, "3": 10, "4": 15, "5": 20}, "note": "index 0 of the table is 0; level 5 is the cap. (read: class_985.<clinit> in the vanilla patch)"},
    "rules": [
        "A villager has trade level 1 to 5 and trade experience. Using a normal trade of the villager's current level or higher adds 1 experience, capped at the level's maximum. Mandatory trades give none. (read: class_985.method_3542)",
        "When experience equals the level's maximum, the villager is ready to level up. Using the level-up trade of the current level (a trade marked as level-up) raises the level by 1, resets experience to 0 and plays the level-up effect. Levels stop at 5. (read: class_985.method_3542, checkForLevelUpTrade)",
        "Each profession has exactly one level-up trade per level 1 to 4; the game throws an error if one is missing. (read: getProfessionLevelUpTrade)",
        "When trades are refreshed, mandatory trades with level at or below the current level are added first, each only if not already offered. (read: checkForProfessionMandatoryTrades)",
        "Remaining slots are filled by picking, with weights, from the non-mandatory trades with level at or below the current level that pass their condition. Weight used = trade weight x trade level / current level, so higher-level trades are favoured. Up to 50 attempts; a trade already in the list is skipped. The picked list is shuffled. (read: checkForProfessionTrades, getRandomTradeFromAdjustedWeight)",
        "Number of offers a villager has = min(current level + number of mandatory trades at or below the current level, 8). (read: getCurrentMaxNumTrades)",
        "If no trade could be generated, the profession's default trade is offered instead (marked defaultTrade below, one per profession). (read: checkForNewTrades, getProfessionDefaultTrade)",
        "A trade with variants offers exactly one of its variants, picked when the offer is generated by weight x level; every variant has weight 1.0 and the same level, so the pick is uniform. All variants of a mandatory variants-trade are mandatory. (read: VariantsVillagerTrade, TradeProvider.build)",
        "Enchant trades take the item plus emeralds and return the same item enchanted (random enchantment, 10 to 19 level equivalent). (read: EnchantmentVillagerTrade)",
        "Trade counts are rolled per generation with the vanilla helper nextInt(random, min, max) (yarn name of class_837.method_2341); uniform between min and max inclusive. (inferred: vanilla 1.6.4 behaviour, helper body not read)",
    ],
    "gaps": [
        "Effect lambdas (sounds, world event 2288 for the soulforge and infused-skull trades) are summarised in effect_note, not decoded further. (unknown)",
        "World event 2288 meaning was not traced. (unknown)",
        "Villager spawn, ageing, breeding (VillagerBreedBehavior) and possession into a witch are not part of this file; see data/mobs.json. (read elsewhere)",
    ],
}


def finalize(trades):
    """attach level-up flag for the one statement that is finished through a variable, tag effects."""
    src = SRC.read_text()
    for t in trades:
        if t.get("level_up_trade") is None:
            m = re.search(r'TradeBuilder (\w+) = .*?\.name\("%s"\)' % re.escape(t["name"]), src, re.S)
            if m and re.search(r"\b%s\.addAsLevelUpTrade\(\)" % m.group(1), src):
                t["level_up_trade"] = True
            else:
                t["level_up_trade"] = False
                t["level_up_unknown"] = True
        if t["effect"]:
            t["effect_note"] = EFFECT_NOTES.get(t["name"], "has an effect lambda (see source)")
        t.pop("effect_raw_sounds", None)
        for v in t.get("variants", []):
            v.pop("effect_raw_sounds", None)
            v["level_up_trade"] = t["level_up_trade"]
        t["source"] = "btw.entity.mob.villager.TradeList"
    return trades


def main():
    s = SRC.read_text()
    trades = []
    pos = 0
    while True:
        i = s.find("TradeProvider.getBuilder()", pos)
        if i < 0:
            break
        calls, end = parse_chain(s, i)
        pos = end
        trades.append(build_trade(calls))
    # One builder (convert_soulforge, librarian) is reused: it is first added as the level-3 level-up trade, then
    # re-levelled to 4, made mandatory and added again as an ordinary trade. Split it into two entries. (read)
    out_t = []
    for t in trades:
        if t["name"] == "btw:convert_soulforge":
            t["level_up_trade"] = True
            second = json.loads(json.dumps(t))
            second["level"] = 4
            second["mandatory"] = True
            second["level_up_trade"] = False
            second["note"] = "same builder reused: re-levelled to 4, made mandatory, added as an ordinary trade"
            out_t.extend([t, second])
        else:
            out_t.append(t)
    trades = finalize(out_t)
    flat = [v for t in trades for v in (t.get("variants") or [t])]
    chk = {
        "name_calls_in_source": len(re.findall(r'\.name\("btw:', s)),
        "top_level_trades": len(trades),
        "variant_trades": sum(len(t.get("variants", [])) for t in trades),
        "terminal_calls_addToTradeList": len(re.findall(r"\.addToTradeList\(\)", s)),
        "terminal_calls_addAsLevelUpTrade": len(re.findall(r"\.addAsLevelUpTrade\(\)", s)),
        "build_calls": len(re.findall(r"\.build\(\)", s)),
        "unresolved_item_refs": sum(json.dumps(t).count("unresolved") for t in trades),
    }
    chk["names_match"] = chk["name_calls_in_source"] == chk["top_level_trades"] - 1 + chk["variant_trades"]  # -1: soulforge entry is split in two
    chk["terminals_match"] = chk["terminal_calls_addToTradeList"] + chk["terminal_calls_addAsLevelUpTrade"] == chk["top_level_trades"]  # soulforge builder is finished twice (level-up and mandatory), so 145 terminal calls = 145 entries
    chk["variants_match_build_calls"] = chk["build_calls"] == chk["variant_trades"]
    levelup = {}
    for t in trades:
        if t["level_up_trade"]:
            levelup.setdefault(t["profession"], []).append(t["level"])
    chk["level_up_trades_by_profession"] = {k: sorted(v) for k, v in levelup.items()}
    chk["every_profession_has_level_up_1_to_4"] = all(sorted(levelup.get(p, [])) == [1, 2, 3, 4] for p in PROFESSION.values())
    chk["defaults"] = sorted(t["profession"] for t in trades if t["default"])
    by = {}
    for t in trades:
        by.setdefault(t["profession"], {}).setdefault(str(t["level"]), []).append(t["name"])
    chk["trades_per_profession_level"] = {p: {l: len(v) for l, v in sorted(ls.items())} for p, ls in by.items()}
    return trades, chk


if __name__ == "__main__":
    trades, chk = main()
    out = {
        "_meta": {
            "what": "Every BTW CE 3.1.1 villager trade by profession and level, plus the trade system rules",
            "license": "Facts extracted from BTW Community Edition 3.1.1 (CC BY 4.0), own format",
            "extractor": "tools/extract_mobs_trades.py",
            "item_names": "BTW items and blocks use BTW field names (camelCase). Vanilla ones use Legacy Fabric Yarn 1.6.4 constant names lower-cased (vanilla: true). Mapping to 1.20.1 ids is a later step.",
            "slots": "villager_input is the first slot the player fills, villager_input2 the optional second slot, villager_output is what the player receives. 'villager_buys' means the villager buys the item (player gets emeralds); 'villager_sells' means the villager sells the item.",
            "counts": "min and max are the inclusive range rolled each time the trade is generated.",
            "level_up_trade": "true = this is the level-up trade of its level (see system.rules); false = ordinary pool trade.",
            "tags": "(read) from TradeList.java and TradeProvider.java; (inferred) where marked",
        },
        "system": SYSTEM,
        "trades": trades,
        "completeness_check": chk,
    }
    dst = ROOT / "data" / "trades.json"
    dst.parent.mkdir(exist_ok=True)
    json.dump(out, open(dst, "w"), indent=1)
    print(json.dumps(chk, indent=1))
