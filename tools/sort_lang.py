#!/usr/bin/env python3
"""Sort src/main/resources/assets/btcf/lang/en_us.json by key (stable one-key-per-line form).

Run after resolving a merge conflict in the shared lang file: keep BOTH sides' lines, fix commas by running this.
If the file does not parse yet (conflict markers), pass --merge to drop the marker lines and keep both sides first.
"""
import json, re, sys
from pathlib import Path

LANG = Path(__file__).resolve().parent.parent / "src/main/resources/assets/btcf/lang/en_us.json"

def main():
    text = LANG.read_text()
    if "--merge" in sys.argv:
        lines = [l for l in text.splitlines() if not re.match(r"^(<<<<<<<|=======|>>>>>>>)", l)]
        entries = [l.strip().rstrip(",") for l in lines if l.strip().startswith('"')]
        text = "{" + ",".join(entries) + "}"
    data = json.loads(text)
    LANG.write_text(json.dumps(dict(sorted(data.items())), indent=1, ensure_ascii=False) + "\n")
    print(f"{len(data)} keys sorted")

if __name__ == "__main__":
    main()
