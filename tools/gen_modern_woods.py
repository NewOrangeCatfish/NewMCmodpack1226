#!/usr/bin/env python3
"""Assets and data for the woods 1.7 to 1.20 added (acacia, dark oak, mangrove, cherry) and the saw / chop / plank rules of all
non-BTW woods (those three nether and bamboo kinds included).

BTW 1.6.4 has four woods. The other woods must not be a shortcut around the log chewing and sawing progression (owner playtest 2:
acacia dropped a full log by hand and turned into planks in the grid). The four modern tree woods get the whole oak system: a stump
base, chewed logs, log spikes and a bark item, each with its OWN textures. Crimson, warped and bamboo only get the plank rules.

Textures are ours: the BTW CE oak stump / bark art (CC BY 4.0, CREDITS.md) recoloured through a three-stop palette per wood, so every
wood has its own bark, its own inner wood and its own bark item. Run from the repo root, needs Pillow:  python3 -I tools/gen_modern_woods.py
Check without writing:  python3 -I tools/gen_modern_woods.py --check   (the unit test WoodTexturesTest does the same on the committed files)
"""
import json
import os
import sys
from collections import OrderedDict

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_log_models as glm  # element models and rotation tables of the four BTW woods
import gen_chipped_textures as gct

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "src", "main", "resources")
ASSETS = os.path.join(RES, "assets", "btcf")
DATA = os.path.join(RES, "data")
TEX = os.path.join(ASSETS, "textures")
EXTRA = os.path.join(ROOT, "data", "recipes_extra")  # tools/generate_recipes.py copies these into src/main/resources/data (run it after this)

WOODS = ["acacia", "dark_oak", "mangrove", "cherry"]
NICE = {"acacia": "Acacia", "dark_oak": "Dark Oak", "mangrove": "Mangrove", "cherry": "Cherry"}
# three-stop palettes (dark, mid, light): bark side, ring top, chipped (inner wood) base colour
PAL = {
    "acacia": dict(bark=((70, 63, 56), (104, 97, 88), (142, 134, 121)), top=((139, 72, 40), (168, 90, 50), (198, 117, 68)), chipped=(172, 94, 52)),
    "dark_oak": dict(bark=((36, 25, 12), (60, 45, 25), (86, 67, 41)), top=((52, 36, 18), (76, 55, 31), (100, 75, 46)), chipped=(70, 48, 25)),
    "mangrove": dict(bark=((82, 38, 34), (112, 59, 51), (142, 82, 70)), top=((108, 48, 48), (131, 60, 57), (155, 82, 76)), chipped=(128, 59, 55)),
    "cherry": dict(bark=((46, 30, 37), (76, 54, 62), (108, 84, 92)), top=((200, 140, 138), (226, 176, 170), (241, 203, 198)), chipped=(224, 172, 167)),
}
# bark item tannin class (BTW: birch low, oak medium, spruce high, jungle very high)
TANNIN = {"acacia": "medium_tannin", "dark_oak": "high_tannin", "mangrove": "high_tannin", "cherry": "low_tannin"}
# non-BTW woods whose log-to-planks crafting is replaced by sawing and axe chopping: (wood, log item, planks item, bark item or None)
PLANK_WOODS = [("acacia", "acacia_log", "acacia_planks", "acacia_bark"), ("dark_oak", "dark_oak_log", "dark_oak_planks", "dark_oak_bark"),
               ("mangrove", "mangrove_log", "mangrove_planks", "mangrove_bark"), ("cherry", "cherry_log", "cherry_planks", "cherry_bark"),
               ("crimson", "crimson_stem", "crimson_planks", None), ("warped", "warped_stem", "warped_planks", None),
               ("bamboo", "bamboo_block", "bamboo_planks", None)]
files = OrderedDict()  # absolute path -> text or bytes (png)


def ramp(stops, t):
    t = max(0.0, min(1.0, t))
    a, b, u = (stops[0], stops[1], t * 2) if t < 0.5 else (stops[1], stops[2], (t - 0.5) * 2)
    return tuple(int(round(a[i] + (b[i] - a[i]) * u)) for i in range(3))


def recolour(src, stops):
    im = Image.open(src).convert("RGBA")
    lum = [0.299 * r + 0.587 * g + 0.114 * b for r, g, b, a in im.getdata() if a]
    lo, hi = min(lum), max(lum)
    out = Image.new("RGBA", im.size)
    for y in range(im.height):
        for x in range(im.width):
            r, g, b, a = im.getpixel((x, y))
            if not a:
                out.putpixel((x, y), (0, 0, 0, 0))
                continue
            l = 0.299 * r + 0.587 * g + 0.114 * b
            out.putpixel((x, y), ramp(stops, (l - lo) / (hi - lo) if hi > lo else 0.5) + (a,))
    return out


def png(path, im):
    import io
    b = io.BytesIO()
    im.save(b, "PNG")
    files[path] = b.getvalue()


def js(path, obj):
    """Our own new files use indent 1; an existing file keeps its indent, ASCII escaping and final newline (small diffs)."""
    indent, ascii_, nl = 1, True, "\n"
    if os.path.exists(path):
        old = open(path, encoding="utf8").read()
        lines = old.split("\n")
        if len(lines) > 1 and lines[1].startswith(" "):
            indent = len(lines[1]) - len(lines[1].lstrip(" "))
        ascii_ = not any(ord(ch) > 127 for ch in old)
        nl = "\n" if old.endswith("\n") else ""
    files[path] = json.dumps(obj, indent=indent, ensure_ascii=ascii_) + nl


def tags(rel, add, replace=False):
    """Merge values into an existing tag file (ours stay, new ones are appended once)."""
    path = os.path.join(DATA, rel)
    old = json.load(open(path)) if os.path.exists(path) else {"replace": False, "values": []}
    have = {v if isinstance(v, str) else v["id"] for v in old["values"]}
    for v in add:
        if (v if isinstance(v, str) else v["id"]) not in have:
            old["values"].append(v)
    js(path, old)


def elem(m):
    """Element models get the block parent (display transforms), like tools/fix_block_display.py does for the BTW woods."""
    return dict([("parent", "minecraft:block/block")] + list(m.items()))


def build():
    tb = os.path.join(TEX, "block")
    oak_stump, oak_top, oak_bark = os.path.join(tb, "oak_stump.png"), os.path.join(tb, "oak_stump_top.png"), os.path.join(TEX, "item", "oak_bark.png")
    for w in WOODS:
        p = PAL[w]
        png(os.path.join(tb, w + "_stump.png"), recolour(oak_stump, p["bark"]))
        png(os.path.join(tb, w + "_stump_top.png"), recolour(oak_top, p["top"]))
        png(os.path.join(TEX, "item", w + "_bark.png"), recolour(oak_bark, p["bark"]))
        png(os.path.join(tb, w + "_chipped_log.png"), chipped(w, p["chipped"]))
        # models and blockstates (same BTW boxes as the four BTW woods)
        variants = {}
        for d in range(4):
            combos = [(False, False)] if d == 0 else [(False, False), (False, True), (True, False), (True, True)]
            for jn, jp in combos:
                name = "%s_chewed_log_d%d%s" % (w, d, "" if d == 0 else "_%s%s" % ("n" if jn else "o", "p" if jp else "o"))
                js(os.path.join(ASSETS, "models", "block", name + ".json"), elem(glm.model(w, glm.chewed_elements(d, jn, jp), True)))
                for axis, rot in glm.ROT.items():
                    key = "axis=%s,damage=%d" % (axis, d)
                    if d:
                        key += ",join_neg=%s,join_pos=%s" % (str(jn).lower(), str(jp).lower())
                    variants[key] = dict({"model": "btcf:block/" + name}, **rot)
        js(os.path.join(ASSETS, "blockstates", w + "_chewed_log.json"), {"variants": variants})
        js(os.path.join(ASSETS, "models", "block", w + "_chewed_log.json"), {
            "parent": "minecraft:block/cube_bottom_top", "textures": {
                "side": "btcf:block/%s_chipped_log" % w, "top": "btcf:block/%s_stump_top" % w, "bottom": "btcf:block/%s_stump_top" % w}})
        js(os.path.join(ASSETS, "models", "block", w + "_log_spike_model.json"), elem(glm.model(w, glm.spike_elements())))
        js(os.path.join(ASSETS, "blockstates", w + "_log_spike.json"),
           {"variants": {"facing=" + f: dict({"model": "btcf:block/%s_log_spike_model" % w}, **r) for f, r in glm.SPIKE_ROT.items()}})
        js(os.path.join(ASSETS, "models", "block", w + "_stump.json"), {
            "parent": "minecraft:block/cube_bottom_top", "textures": {
                "side": "btcf:block/%s_stump" % w, "top": "btcf:block/%s_stump_top" % w, "bottom": "btcf:block/%s_stump_top" % w}})
        js(os.path.join(ASSETS, "blockstates", w + "_stump.json"), {"variants": {"": {"model": "btcf:block/%s_stump" % w}}})
        js(os.path.join(ASSETS, "models", "item", w + "_bark.json"), {"parent": "minecraft:item/generated", "textures": {"layer0": "btcf:item/%s_bark" % w}})
        # loot: chewed log one saw dust (a second from a stump), spike saw dust only, stump the plain log
        surv = {"condition": "minecraft:survives_explosion"}
        dust = {"type": "minecraft:item", "name": "btcf:saw_dust", "functions": [{"function": "minecraft:set_count", "count": 1, "add": False}]}
        js(os.path.join(DATA, "btcf", "loot_tables", "blocks", w + "_chewed_log.json"), {"type": "minecraft:block", "pools": [
            {"rolls": 1, "bonus_rolls": 0, "entries": [dust], "conditions": [surv]},
            {"rolls": 1, "bonus_rolls": 0, "entries": [dust], "conditions": [surv, {"condition": "minecraft:block_state_property",
                                                                                      "block": "btcf:" + w + "_chewed_log", "properties": {"stump": "true"}}]}]})
        js(os.path.join(DATA, "btcf", "loot_tables", "blocks", w + "_log_spike.json"), {"type": "minecraft:block", "pools": [
            {"rolls": 1, "bonus_rolls": 0, "entries": [dust], "conditions": [surv]}]})
        js(os.path.join(DATA, "btcf", "loot_tables", "blocks", w + "_stump.json"), {"type": "minecraft:block", "pools": [
            {"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:item", "name": "minecraft:" + w + "_log"}], "conditions": [surv]}]})
    chew = ["btcf:%s_chewed_log" % w for w in WOODS]
    spikes = ["btcf:%s_log_spike" % w for w in WOODS]
    stumps = ["btcf:%s_stump" % w for w in WOODS]
    tags("btcf/tags/blocks/needs_tool_level_1000.json", chew + spikes)
    tags("btcf/tags/blocks/stump_removable.json", stumps)
    tags("btcf/tags/blocks/mineable/chisel.json", chew + spikes)
    tags("minecraft/tags/blocks/logs_that_burn.json", stumps)
    tags("minecraft/tags/blocks/mineable/axe.json", chew + spikes + stumps)
    tags("minecraft/tags/blocks/logs.json", stumps)
    for w in WOODS:
        tags("minecraft/tags/blocks/%s_logs.json" % w, ["btcf:%s_stump" % w])
        # the bark tannin tags are generated: tools/generate_recipes.py EXTRA_TAG_MEMBERS (keep TANNIN in step)
    # lang
    lp = os.path.join(ASSETS, "lang", "en_us.json")
    lang = json.load(open(lp, encoding="utf8"))
    for w in WOODS:
        n = NICE[w]
        lang["block.btcf.%s_chewed_log" % w] = "Chewed %s Log" % n
        lang["block.btcf.%s_log_spike" % w] = "%s Log Spike" % n
        lang["block.btcf.%s_stump" % w] = "%s Stump" % n
        lang["item.btcf.%s_bark" % w] = "%s Bark" % n
    js(lp, lang)
    recipes()


def chipped(w, base):
    """The smooth chipped-log side: the wood's own inner colour with the same deterministic mottling as the BTW woods."""
    import random
    rng = random.Random("chipped:" + w)
    coarse = [[rng.uniform(-1, 1) for _ in range(5)] for _ in range(5)]
    streak = [rng.uniform(-0.5, 0.5) for _ in range(16)]
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            gx, gy = x / 4.0, y / 4.0
            x0, y0 = int(gx), int(gy)
            fx, fy = gx - x0, gy - y0
            v = (coarse[y0][x0] * (1 - fx) * (1 - fy) + coarse[y0][x0 + 1] * fx * (1 - fy)
                 + coarse[y0 + 1][x0] * (1 - fx) * fy + coarse[y0 + 1][x0 + 1] * fx * fy)
            v = v * 0.07 + streak[x] * 0.05 + rng.uniform(-0.025, 0.025)
            im.putpixel((x, y), tuple(max(0, min(255, int(c * (1 + v)))) for c in base) + (255,))
    return im


def recipes():
    """Sawing and axe chopping of every non-BTW wood, copied from the oak rows (same counts), and the vanilla log-to-planks recipes off."""
    for w, log, planks, bark in PLANK_WOODS:
        outs = [{"item": "minecraft:" + planks, "count": 4}, {"item": "btcf:saw_dust", "count": 2}]
        low_out = [{"item": "btcf:saw_dust", "count": 4}]
        sec = [{"item": "btcf:saw_dust", "count": 2}]
        if bark:
            outs.append({"item": "btcf:" + bark})
            sec = [{"item": "btcf:" + bark}] + sec
            low_out = [{"item": "btcf:" + bark}] + low_out
        js(os.path.join(EXTRA, "btcf", "modern_%s_saw_planks.json" % w), OrderedDict([
            ("type", "btcf:saw"), ("order", 0), ("input", {"blocks": ["minecraft:" + log]}), ("outputs", outs),
            ("btcf", {"unlock": {"default_after_achievement": "CRAFT_SAW"}, "source": "gen_modern_woods.py (oak rows of SawRecipeList.addRecipes)"})]))
        js(os.path.join(EXTRA, "btcf", "modern_%s_chop_planks.json" % w), OrderedDict([
            ("type", "btcf:log_chopping"), ("order", 1), ("input", {"item": "minecraft:" + log}),
            ("result", {"item": "minecraft:" + planks, "count": 2}), ("secondary_outputs", sec),
            ("result_low_quality", {"item": "minecraft:stick", "count": 2}), ("secondary_outputs_low_quality", low_out),
            ("btcf", {"unlock": {"default_until_achievement": "CRAFT_SAW"}, "source": "gen_modern_woods.py (oak rows of CraftingRecipeList.addLogChoppingRecipes)"})]))
        js(os.path.join(EXTRA, "minecraft", planks + ".json"), {"conditions": [{"type": "forge:false"}]})


def main():
    build()
    check = "--check" in sys.argv
    bad = 0
    for path, content in files.items():
        raw = content if isinstance(content, bytes) else content.encode("utf8")
        if os.path.exists(path) and open(path, "rb").read() == raw:
            continue
        if check:
            print("out of date:", os.path.relpath(path, ROOT))
            bad += 1
            continue
        os.makedirs(os.path.dirname(path), exist_ok=True)
        with open(path, "wb") as f:
            f.write(raw)
    print("modern woods: %d files %s" % (len(files), "checked" if check else "written"))
    sys.exit(1 if bad else 0)


if __name__ == "__main__":
    main()
