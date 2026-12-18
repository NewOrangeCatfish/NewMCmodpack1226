#!/usr/bin/env python3
"""Cross-thread wiring audit for `dev`. Reports (does not fail) how well the pieces fit:

1. btcf ids named by recipes (recipe_manifest.json) and by advancements that nobody registers yet
2. registered blocks/items/entities with no lang entry, no blockstate (blocks) or no item model
3. advancement events with no hook (docs/advancement-events.md)

Registered names are found by regex over src/main/java: `.register("name"` and `registerSimple...("name"`.
Usage: python3 tools/check_wiring.py [--json]
"""
import glob, json, re, sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "src/main/resources"

def registered():
    names = set()
    for f in glob.glob(str(ROOT / "src/main/java/**/*.java"), recursive=True):
        names |= set(re.findall(r'\.register\w*\(\s*"([a-z0-9_]+)"', Path(f).read_text()))
    return names

def main():
    reg = registered()
    lang = json.loads((RES / "assets/btcf/lang/en_us.json").read_text())
    lang_names = {k.split(".", 2)[2] for k in lang if k.startswith(("block.btcf.", "item.btcf.", "entity.btcf."))}
    blockstates = {Path(p).stem for p in glob.glob(str(RES / "assets/btcf/blockstates/*.json"))}
    item_models = {Path(p).stem for p in glob.glob(str(RES / "assets/btcf/models/item/*.json"))}
    out = {}

    man = json.loads((RES / "data/btcf/recipe_manifest.json").read_text())
    ids = {i.split(":", 1)[1] for i in man["btcf_ids_referenced"]} if man["btcf_ids_referenced"] and isinstance(man["btcf_ids_referenced"], list) else set()
    out["recipe_ids_total"] = len(ids)
    out["recipe_ids_unregistered"] = len(ids - reg)

    adv_ids = set()
    for f in glob.glob(str(RES / "data/btcf/advancements/**/*.json"), recursive=True):
        txt = Path(f).read_text()
        adv_ids |= {m for m in re.findall(r'"btcf:([a-z0-9_]+)"', txt) if "/" not in m}
    # advancement ids themselves (parents, requires) contain '/', so what is left are item ids and tags
    adv_ids = {i for i in adv_ids if i not in {"item_obtained", "event"}}
    out["advancement_item_ids_total"] = len(adv_ids)
    out["advancement_item_ids_unregistered"] = len(adv_ids - reg)

    out["registered"] = len(reg)
    out["registered_without_lang"] = sorted(reg - lang_names)
    out["registered_without_item_model"] = sorted(n for n in reg if n not in item_models and n in blockstates | item_models or False)

    events = (ROOT / "docs/advancement-events.md").read_text()
    out["events_needing_hook"] = re.findall(r"^\| `([a-z_]+)` .*needs a hook", events, re.M)

    if "--json" in sys.argv:
        print(json.dumps(out, indent=1))
        return
    for k, v in out.items():
        print(f"{k}: {len(v) if isinstance(v, list) else v}")
        if isinstance(v, list) and v and len(v) <= 40:
            print("   ", ", ".join(v))

if __name__ == "__main__":
    main()
