#!/usr/bin/env python3 -I
"""Decompile the added or changed methods of chosen vanilla classes from the BTW CE ASM-delta patch (read-only reference, work/ only).
Each patch entry is a one-method stub class named 'asdf'. This script gives each stub a unique 4-letter class name,
then runs Vineflower once over the folder. Output: <out>/<class>/<id>_<method>.java plus <out>/<class>/index.tsv.
Usage: extract_mobs_patch_decompile.py <server|client> <out_dir> <intermediary class> [...]
Never commit the output (Mojang code context)."""
import gzip, json, os, subprocess, sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
W = ROOT / "work"
JAVA = os.environ.get("JAVA17", "/usr/lib/jvm/java-17-openjdk-amd64/bin/java")
VF = W / "dl" / "vineflower-1.12.0.jar"
ALPH = "abcdefghijklmnopqrstuvwxyz0123456789"


def uid(n):
    # 4 chars, first a letter
    s = ""
    for _ in range(3):
        s = ALPH[n % 36] + s
        n //= 36
    return "q" + s


def main():
    side, out_dir, classes = sys.argv[1], Path(sys.argv[2]), sys.argv[3:]
    data = json.load(gzip.open(W / "jar" / ("output-%s-release.patch" % side)))
    for cname in classes:
        cdir_in = out_dir / "in" / cname
        cdir_out = out_dir / "out" / cname
        cdir_in.mkdir(parents=True, exist_ok=True)
        cdir_out.mkdir(parents=True, exist_ok=True)
        for f in cdir_in.glob("*.class"):
            f.unlink()
        idx = []
        n = 0
        for e in data["differenceList"]:
            if e.get("className") != "net/minecraft/" + cname:
                continue
            h = e.get("methodNode") or (e.get("content") if "methodName" in e else None)
            if not h:
                continue
            raw = bytearray(bytes.fromhex(h))
            u = uid(n)
            i = raw.find(b"\x00\x04asdf")
            if i < 0:
                continue
            raw[i + 2:i + 6] = u.encode()
            (cdir_in / (u + ".class")).write_bytes(bytes(raw))
            idx.append("%s\t%s\t%s\t%s" % (u, "ADDED" if "methodNode" in e else "CHANGED", e.get("methodName", ""), e.get("methodDesc", "")))
            n += 1
        (cdir_out / "index.tsv").write_text("\n".join(idx))
        subprocess.run([JAVA, "-jar", str(VF), str(cdir_in), str(cdir_out)], capture_output=True, text=True)
        print(cname, n, "stubs ->", len(list(cdir_out.glob("*.java"))), "java files")


if __name__ == "__main__":
    main()
