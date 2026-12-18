#!/usr/bin/env python3
"""E6 step 1: turn every method BTW patches or adds in vanilla world/structure/biome classes into readable Java text.

Reads work/jar/output-server-release.patch (gzip JSON, asm-delta format; method bodies are tiny class files in hex)
and the Legacy Fabric Yarn 1.6.4 mapping (work/yarn/mappings/mappings.tiny).  Each method body is given a unique
class name, decompiled with Vineflower (work/dl/vineflower-1.12.0.jar), renamed with Yarn names, and written to
work/wg/dump/<yarn class path>.java.  Everything under work/ is gitignored reading material; nothing is committed.

Usage: python3 -I tools/extract_worldgen_dump.py [yarn-prefix ...]
Default prefixes: net/minecraft/world/ net/minecraft/structure/ net/minecraft/entity/ net/minecraft/server/world/
Also writes work/wg/dump/_index.json (file name -> Yarn class path) so the extractor can account for every class.
"""
import gzip, json, re, subprocess, sys, shutil
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
W = ROOT / "work"
JAVA = "/usr/lib/jvm/java-17-openjdk-amd64/bin/java"
VF = W / "dl" / "vineflower-1.12.0.jar"
MARK = "000461736466"  # utf8 entry "asdf": the placeholder class name BTW's patch tool gave every method holder


def load_map(p):
    cls, mem = {}, {}
    for line in open(p, encoding="utf8"):
        t = line.rstrip("\n").split("\t")
        if t[0] == "c":
            cls[t[1].split("/")[-1]] = t[2]
        elif t[0] == "" and t[1] in ("m", "f"):
            mem.setdefault(t[3], t[4])
    return cls, mem


def main():
    prefixes = sys.argv[1:] or ["net/minecraft/world/", "net/minecraft/structure/", "net/minecraft/entity/", "net/minecraft/server/world/"]
    cls, mem = load_map(W / "yarn/mappings/mappings.tiny")
    data = json.load(gzip.open(W / "jar/output-server-release.patch"))

    def rename(txt):
        txt = re.sub(r"net\.minecraft\.(class_\d+)", lambda m: cls.get(m.group(1), m.group(0)).replace("/", "."), txt)
        txt = re.sub(r"\b(class_\d+)\b", lambda m: cls.get(m.group(1), m.group(0)).split("/")[-1], txt)
        txt = re.sub(r"\b((?:method|field)_\d+)\b", lambda m: mem.get(m.group(1), m.group(0)), txt)
        return txt

    base = W / "wg"
    shutil.rmtree(base / "cls", ignore_errors=True)
    shutil.rmtree(base / "src", ignore_errors=True)
    (base / "cls").mkdir(parents=True)
    (base / "src").mkdir(parents=True)
    index = {}
    n = 0
    for e in data["differenceList"]:
        k = e["CLASS_META_KEY"].split(".")[-1]
        if k == "MethodInstructionDifference":
            cn, hexc, label = e["className"], e["content"], "REPLACED " + e["methodName"] + e["methodDesc"]
        elif k == "AddMethodDifference":
            cn, hexc, label = e["className"], e["methodNode"], "ADDED"
        else:
            continue
        ycn = cls.get(cn.split("/")[-1], cn)
        if not any(ycn.startswith(p) for p in prefixes):
            continue
        name = "a" + format(n, "04d")
        n += 1
        assert MARK in hexc
        (base / "cls" / (name + ".class")).write_bytes(bytes.fromhex(hexc.replace(MARK, "0005" + name.encode().hex(), 1)))
        index[name] = (ycn, label)
    subprocess.run([JAVA, "-jar", str(VF), "-dgs=1", str(base / "cls"), str(base / "src")], capture_output=True)
    per = {}
    for name, (ycn, label) in index.items():
        f = base / "src" / (name + ".java")
        body = f.read_text() if f.exists() else "// DECOMPILE FAILED\n"
        body = re.sub(r"\b" + name + r"\b", "PATCHED", body)
        per.setdefault(ycn, []).append("// ==== %s ====\n%s" % (label, rename(body)))
    out = base / "dump"
    shutil.rmtree(out, ignore_errors=True)
    out.mkdir()
    manifest = {}
    for ycn, parts in per.items():
        (out / (ycn.replace("/", "_") + ".java")).write_text("\n".join(parts))
        manifest[ycn.replace("/", "_")] = ycn
    (out / "_index.json").write_text(json.dumps(manifest, indent=0, sort_keys=True))
    print("classes dumped:", len(per), "methods:", len(index))


main()
