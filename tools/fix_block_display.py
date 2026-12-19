#!/usr/bin/env python3
"""Give every block model that has its own elements but no parent the vanilla `minecraft:block/block` parent.

Why: an item model that points at such a block model gets no display transforms, so the block is drawn flat, huge and
unrotated in the inventory, JEI, the hand and on the ground (owner playtest 2026-12-19, siding and plank parts looked
bad). `block/block` holds only display transforms and the default gui light, nothing else, so placed blocks look the
same. Idempotent. Run `python3 -I tools/fix_block_display.py` (add --check to only list). Also called by
tools/gen_registry.py after it writes models; a JUnit (BlockModelDisplayTest) fails on any model left without a parent.
"""
import glob
import json
import os
import sys

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
MODELS = os.path.join(ROOT, "src", "main", "resources", "assets", "btcf", "models", "block")


def fix(check=False):
    changed = []
    for f in sorted(glob.glob(os.path.join(MODELS, "*.json"))):
        with open(f) as fh:
            raw = fh.read()
        m = json.loads(raw)
        if "parent" in m or "elements" not in m:
            continue
        changed.append(os.path.basename(f))
        if not check:
            m = {"parent": "minecraft:block/block", **m}
            with open(f, "w") as fh:
                json.dump(m, fh, indent=1)
                fh.write("\n")
    return changed


if __name__ == "__main__":
    c = fix("--check" in sys.argv)
    print("%s %d models" % ("would fix" if "--check" in sys.argv else "fixed", len(c)))
    sys.exit(1 if c and "--check" in sys.argv else 0)
