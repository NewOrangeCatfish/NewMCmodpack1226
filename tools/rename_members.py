#!/usr/bin/env python3
"""Rename leftover intermediary members (field_123, method_456) in work/src to Yarn names.

Why: tiny-remapper renamed classes but not fields or methods, because the BTW jar does not carry the vanilla
classes it needs as a classpath. Intermediary member names are unique per id, so a textual swap from the Yarn
mappings file is safe enough for reading. Output is read-only reference material under work/ (never commit).
Usage: rename_members.py <mappings.tiny> <src_dir> [<src_dir> ...]
"""
import collections, pathlib, re, sys

tiny, srcs = sys.argv[1], [pathlib.Path(a) for a in sys.argv[2:]]
names = collections.defaultdict(set)
for line in open(tiny, encoding="utf-8"):
    p = line.rstrip("\n").split("\t")
    if len(p) >= 6 and p[0] == "" and p[1] in ("f", "m"):
        names[p[4]].add(p[5])
unique = {k: next(iter(v)) for k, v in names.items() if len(v) == 1}
pat = re.compile(r"\b(?:field|method)_\d+\b")
seen = collections.Counter(); missed = collections.Counter()
for f in (g for src in srcs for g in src.rglob("*.java")):
    t = f.read_text(encoding="utf-8")
    def sub(m):
        k = m.group(0)
        if k in unique:
            seen[k] += 1
            return unique[k]
        missed[k] += 1
        return k
    n = pat.sub(sub, t)
    if n != t:
        f.write_text(n, encoding="utf-8")
print(f"renamed {sum(seen.values())} references ({len(seen)} ids); left {sum(missed.values())} references ({len(missed)} ids) with no unique name")
