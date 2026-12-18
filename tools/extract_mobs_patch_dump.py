#!/usr/bin/env python3 -I
"""Dump the BTW CE vanilla-patch entries of chosen classes as javap text (read-only reference, goes to work/).
Usage: extract_mobs_patch_dump.py <server|client> <out_dir> <intermediary class name> [...]
Output per class: <out_dir>/<class>.txt with added fields, then every added or changed method as javap -c -p output.
Nothing here is committed: work/ is gitignored."""
import gzip, json, subprocess, sys, tempfile, os
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
WORK = ROOT / "work"
JAVAP = os.environ.get("JAVAP", "/usr/lib/jvm/java-17-openjdk-amd64/bin/javap")


def javap(hexcode):
    with tempfile.TemporaryDirectory(dir=str(WORK)) as td:
        fp = Path(td) / "c.class"
        fp.write_bytes(bytes.fromhex(hexcode))
        return subprocess.run([JAVAP, "-c", "-p", "-constants", str(fp)], capture_output=True, text=True).stdout


def main():
    side, out_dir, classes = sys.argv[1], Path(sys.argv[2]), sys.argv[3:]
    data = json.load(gzip.open(WORK / "jar" / ("output-%s-release.patch" % side)))
    out_dir.mkdir(parents=True, exist_ok=True)
    for cname in classes:
        key = "net/minecraft/" + cname
        lines = []
        for e in data["differenceList"]:
            if e.get("className") != key:
                continue
            kind = e["CLASS_META_KEY"].rsplit(".", 1)[-1]
            if "fieldNode" in e:
                lines.append("## field %s: %s" % (kind, e["fieldNode"]))
            elif "methodNode" in e:
                lines.append("## method ADDED (%s)\n%s" % (kind, javap(e["methodNode"])))
            elif "content" in e and "methodName" in e:
                lines.append("## method CHANGED %s%s\n%s" % (e["methodName"], e.get("methodDesc", ""), javap(e["content"])))
            elif "methodName" in e:
                lines.append("## method %s %s%s" % (kind, e["methodName"], e.get("methodDesc", "")))
        (out_dir / (cname + ".txt")).write_text("\n".join(lines))
        print(cname, len(lines), "entries")


if __name__ == "__main__":
    main()
