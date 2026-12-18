#!/usr/bin/env python3
"""Read BTW CE's patched vanilla methods as readable bytecode (javap), for local reading and for extractors.

BTW CE's two `.patch` files are gzip JSON (asm-delta). Each method body is a tiny class file in hex.
This helper turns them into `javap -c -p` text with Fabric intermediary names replaced by Legacy Fabric
Yarn 1.6.4 names. Output goes only to work/ (gitignored). It is Mojang-derived bytecode: never commit it.
Our data files hold only the facts we wrote down.

Setup (repo root): tools/decompile_btw.sh, then the Yarn mapping:
  curl -sSL -o work/yarn.jar https://repo.legacyfabric.net/legacyfabric/net/legacyfabric/yarn/1.6.4+build.604/yarn-1.6.4+build.604-v2.jar
  unzip -o -q work/yarn.jar -d work/yarn

CLI:
  python3 -I tools/extract_player_dump.py HungerManager PlayerEntity      # writes work/patchdump/<Class>.<side>.txt
  python3 -I tools/extract_player_dump.py --list-matching Gloom           # Yarn class names containing a word
  python3 -I tools/extract_player_dump.py --src work/src/world/BTWDifficulties.java   # decompiled BTW source with Yarn names

As a module (used by tools/extract_player_systems.py): Mapping, patched_entries.
"""
import gzip, json, re, subprocess, sys, tempfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
WORK = ROOT / "work"
JAVAP = "/usr/lib/jvm/java-17-openjdk-amd64/bin/javap"
TINY = WORK / "yarn" / "mappings" / "mappings.tiny"
SIDES = {"client": WORK / "jar" / "output-client-release.patch", "server": WORK / "jar" / "output-server-release.patch"}


class Mapping:
    def __init__(self, path=TINY):
        self.cls, self.mth, self.fld = {}, {}, {}
        for line in open(path, encoding="utf8"):
            p = line.rstrip("\n").split("\t")
            if p[0] == "c":
                self.cls[p[1]] = p[2]
            elif p[0] == "" and p[1] == "m":
                self.mth[p[3]] = p[4]
            elif p[0] == "" and p[1] == "f":
                self.fld[p[3]] = p[4]
        self.y2i = {v.split("/")[-1]: k for k, v in self.cls.items()}
        self.y2i.update({v: k for k, v in self.cls.items()})

    def remap(self, text):
        text = re.sub(r"net/minecraft/(class_\d+)", lambda m: self.cls.get("net/minecraft/" + m.group(1), m.group(0)), text)
        text = re.sub(r"\bclass_\d+(?:\$class_\d+)?\b", lambda m: self.cls.get("net/minecraft/" + m.group(0), m.group(0)).split("/")[-1], text)
        text = re.sub(r"\bmethod_\d+\b", lambda m: self.mth.get(m.group(0), m.group(0)), text)
        text = re.sub(r"\bfield_\d+\b", lambda m: self.fld.get(m.group(0), m.group(0)), text)
        return text


_PATCH_CACHE = {}


def load_patch(side):
    if side not in _PATCH_CACHE:
        _PATCH_CACHE[side] = json.load(gzip.open(SIDES[side]))["differenceList"]
    return _PATCH_CACHE[side]


def patched_entries(mapping, name, side):
    """List of dicts for every patch entry of one vanilla class (Yarn short or full name):
    {kind, method, desc, text, field}. text is javap output (Yarn names) for method bodies.
    field is the added-field record (name, desc, value) for AddFieldDifference entries."""
    inter = mapping.y2i.get(name)
    if inter is None:
        return None
    items = []
    for e in load_patch(side):
        if e.get("className") != inter:
            continue
        kind = e["CLASS_META_KEY"].split(".")[-1]
        hexcode = e.get("content") or e.get("methodNode")
        it = {"kind": kind, "method": mapping.mth.get(e.get("methodName", ""), e.get("methodName", "")),
              "desc": e.get("methodDesc", ""), "hex": None, "text": "", "field": None}
        if hexcode and hexcode.startswith("cafebabe"):
            it["hex"] = hexcode
        elif "fieldNode" in e:
            fn = e["fieldNode"]
            it["text"] = json.dumps(fn) if isinstance(fn, dict) else str(fn)
            it["field"] = fn if isinstance(fn, dict) else None
        elif "fieldName" in e:
            it["text"] = json.dumps({k: v for k, v in e.items() if k in ("fieldName", "newAccess", "oldAccess", "value")})
        items.append(it)
    with tempfile.TemporaryDirectory(dir=str(WORK)) as td:
        files = []
        for i, it in enumerate(items):
            if it["hex"]:
                fp = Path(td) / ("c%05d.class" % i)
                fp.write_bytes(bytes.fromhex(it["hex"]))
                files.append(str(fp))
        txt = subprocess.run([JAVAP, "-c", "-p", "-constants"] + files, capture_output=True, text=True).stdout if files else ""
    chunks = [c for c in re.split(r"(?m)^(?=class asdf)", txt) if c.strip()]
    ci = 0
    for it in items:
        if it["hex"]:
            it["text"] = mapping.remap(chunks[ci]) if ci < len(chunks) else ""
            ci += 1
            if not it["method"]:  # added methods carry their name only inside the stub class
                m = re.search(r"\n\s+(?:[\w.<>$\[\]?, ]+?\s)?(\w+|<init>)\([^)]*\)(?: throws [\w.,\s]+)?;", it["text"])
                it["method"] = m.group(1) if m else ""
        del it["hex"]
    return items


def main(argv):
    mapping = Mapping()
    if argv and argv[0] == "--src":
        for f in argv[1:]:
            print("// ---- " + f)
            print(mapping.remap(Path(f).read_text(encoding="utf8")))
        return 0
    if argv and argv[0] == "--list-matching":
        for k, v in sorted(mapping.cls.items(), key=lambda kv: kv[1]):
            if argv[1] in v:
                print(v, k)
        return 0
    out = WORK / "patchdump"
    out.mkdir(exist_ok=True)
    for name in argv:
        for side in SIDES:
            items = patched_entries(mapping, name, side)
            if items is None:
                print("unknown class", name)
                break
            parts = ["// ===== %s %s %s\n%s" % (it["kind"], it["method"], it["desc"], it["text"]) for it in items]
            (out / ("%s.%s.txt" % (name, side))).write_text("\n".join(parts), encoding="utf8")
            print(name, side, len(items), "entries")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
