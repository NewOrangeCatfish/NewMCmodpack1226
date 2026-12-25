#!/usr/bin/env python3
"""Keeps Mojang files out of the repo. Run: python3 -I tools/vanilla_refs.py [apply|--check]

BTW CE's jar carries Mojang textures and sounds next to its own art. Generators such as tools/gen_registry.py copy the whole
folders, so those files would come back. tools/vanilla_refs.json lists, by name only, every copied resource that equals (or is a
close edit of) a Mojang file, and the vanilla resource to use instead.

apply   deletes any listed file that a generator brought back (and its .mcmeta), rewrites the references in all JSON under
        src/main/resources (models, sounds.json, registry spec) to the vanilla name, and drops the asset-register rows of deleted files.
--check exits 1 when a listed file exists or a reference still points at one. No Mojang data is read or stored here; the
        hash guard for the whole repo is src/test/.../MojangAssetGuardTest (uses tools/mojang_asset_hashes.txt).
"""
import json
import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "src", "main", "resources")
ASSETS = os.path.join(RES, "assets")
REG = os.path.join(ROOT, "docs", "assets-register.tsv")
M = json.load(open(os.path.join(ROOT, "tools", "vanilla_refs.json"), encoding="utf8"))


def listed_files():
    """(repo-relative path, resource token) of every file the manifest replaces."""
    out = []
    for key in M["textures"]:
        out.append(("src/main/resources/assets/btcf/textures/%s.png" % key, "btcf:" + key))
    for key in M["sounds"]:
        ns, rest = key.split(":", 1)
        out.append(("src/main/resources/assets/%s/sounds/%s.ogg" % (ns, rest), key))
    return out


def texture_map():
    """'btcf:block/x' -> 'minecraft:block/y' for textures, and the sound names."""
    return {"btcf:" + k: v for k, v in M["textures"].items()}


def rewrite_value(obj, tex, snd):
    """Rewrites texture values inside "textures" objects and sound names; model and blockstate ids are never touched (a model and a
    texture can share the id btcf:block/loom)."""
    changed = False
    if isinstance(obj, dict):
        for k, v in list(obj.items()):
            if k == "textures" and isinstance(v, dict):
                for tk, tv in list(v.items()):
                    if isinstance(tv, str) and tv in tex:
                        v[tk] = tex[tv]
                        changed = True
            elif k == "texture_resolved" and isinstance(v, str) and v in tex:
                obj[k] = tex[v]
                changed = True
            elif k == "name" and isinstance(v, str) and v in snd:
                obj[k] = snd[v]
                changed = True
            else:
                changed |= rewrite_value(v, tex, snd)
    elif isinstance(obj, list):
        for i, v in enumerate(obj):
            if isinstance(v, str) and v in snd:
                obj[i] = snd[v]
                changed = True
            else:
                changed |= rewrite_value(v, tex, snd)
    return changed


def json_files():
    for base in (ASSETS, os.path.join(RES, "btcf_registry")):
        for dp, _, fs in os.walk(base):
            for f in fs:
                if f.endswith(".json"):
                    yield os.path.join(dp, f)


def main():
    check = "--check" in sys.argv
    problems = []
    removed = []
    for rel, _ in listed_files():
        for ext in ("", ".mcmeta"):
            p = os.path.join(ROOT, rel + ext)
            if os.path.exists(p):
                problems.append("file back: " + rel + ext)
                if not check:
                    os.remove(p)
                    removed.append(rel + ext)
    for key in M.get("delete", []):
        p = os.path.join(ASSETS, "btcf", "textures", key + ".png")
        if os.path.exists(p):
            problems.append("file back: " + key)
            if not check:
                os.remove(p)
                removed.append("src/main/resources/assets/btcf/textures/%s.png" % key)
    tex = texture_map()
    snd = dict(M["sounds"])
    item_tex = {k.split("/", 1)[1]: v for k, v in M["textures"].items() if k.startswith("item/")}
    for p in json_files():
        rel = os.path.relpath(p, RES)
        if rel.startswith("assets" + os.sep) and os.sep + "blockstates" + os.sep in rel:
            continue
        s = open(p, encoding="utf8").read()
        d = json.loads(s)
        changed = rewrite_value(d, tex if os.sep + "models" + os.sep in rel or rel.startswith("btcf_registry") else {}, snd if rel.endswith("sounds.json") else {})
        if p.endswith(os.path.join("btcf_registry", "items.json")):
            for it in d["items"]:
                if it.get("texture") in item_tex:
                    it["texture"] = item_tex[it["texture"]]
                    changed = True
        if changed:
            problems.append("reference: " + rel)
            if not check:
                first = re.search(r"\n( +)\S", s)  # keep the file's own indent
                text = json.dumps(d, indent=len(first.group(1)) if first else 1, ensure_ascii=False)
                open(p, "w", encoding="utf8", newline="\n").write(text + ("\n" if s.endswith("\n") else ""))
    if not check:
        sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
        import gen_own_art
        gen_own_art.main()
    if os.path.exists(REG) and not check:
        import gen_own_art
        own = {"src/main/resources/assets/btcf/textures/" + k for k in gen_own_art.own_files()}
        lines = open(REG, encoding="utf8").read().split("\n")
        keep = [l for l in lines if l.startswith("path_in_repo")
                or (l.strip() and l.split("\t", 1)[0] not in own and os.path.exists(os.path.join(ROOT, l.split("\t", 1)[0])))]
        for o in sorted(own):
            if o.endswith("gui/pulley.png"):
                why = "the pulley screen, BTW CE's layout"
            else:
                why = "replaces a %s edit of a Mojang texture" % ("Nightmare Mode" if "/nm_" in o else "BTW CE")
            keep.append("%s\tMIT (own drawing, tools/gen_own_art.py)\tnone (drawn here; %s)\tn/a" % (o, why))
        open(REG, "w", encoding="utf8", newline="\n").write("\n".join(keep).rstrip("\n") + "\n")
    if check:
        print("vanilla_refs CHECK", "OK" if not problems else "MISMATCH")
        for x in problems[:30]:
            print("  ", x)
        sys.exit(1 if problems else 0)
    print("vanilla_refs apply: removed %d files, %d JSON files rewritten" % (len(removed), sum(1 for x in problems if x.startswith("reference"))))


if __name__ == "__main__":
    main()
