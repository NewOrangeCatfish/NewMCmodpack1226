#!/usr/bin/env python3
"""Generate the advancement layout: where every node sits in its tab, and which extra prerequisite lines the screen draws.

Usage (repo root):
  python3 -I tools/gen_advancement_layout.py            write both files
  python3 -I tools/gen_advancement_layout.py --check    fail if the committed files differ from a fresh run

Inputs : data/achievements.json (BTW CE 3.1.1 x/y positions per achievement, CC BY 4.0),
         src/main/resources/data/btcf/advancements/**        (written by tools/gen_advancements.py),
         src/main/resources/data/btcf_nightmare/advancements/** (written by tools/gen_nightmare_advancements.py),
         techtree/pack/btcf_techtree/data/btcf_techtree/advancements/** (written by tools/gen_techtree.py).
Outputs: src/main/resources/data/btcf/advancement_layout.json   server side: id -> [x, y] (applied after vanilla's tree layout,
             see advancement/AdvancementLayout and mixin/ServerAdvancementManagerMixin)
         src/main/resources/assets/btcf/advancement_links.json  client side: tab order and, per node, the prerequisites that are
             not its tree parent (vanilla draws one line per node; BTW draws one per prerequisite, see client/AdvancementTabs).
BTW places every achievement by hand, so BTW nodes keep their position. The Nightmare Mode nodes and the tech tree nodes have no BTW position: each
one is put on the free cell next to its tree parent (preferring the cell on its right), nodes without a parent in a column left
of the BTW area. Tab roots are hidden nodes: they sit on top of the first node of their tab and are never drawn.
Written new; BTW CE is only the specification of the positions.
"""
import json, sys, pathlib

ROOT = pathlib.Path(__file__).resolve().parent.parent
BTW = ROOT / "data" / "achievements.json"
ADV_DIRS = {"btcf": ROOT / "src/main/resources/data/btcf/advancements",
            "btcf_nightmare": ROOT / "src/main/resources/data/btcf_nightmare/advancements",
            # Tech tree (Tinkers' Construct, Create, Mekanism, Ice and Fire): a built-in pack, every file loads only with its mod.
            # Its nodes hang under BTW nodes, so they show in the BTW tabs. Positions are in the table for every node; a node
            # whose mod is missing is simply not there and its cell stays empty.
            "btcf_techtree": ROOT / "techtree/pack/btcf_techtree/data/btcf_techtree/advancements",
            # Pickaxe ladder (tools/gen_ladder_hints.py), loaded only with Tinkers' Construct.
            "btcf_ladder": ROOT / "src/main/resources/btcf_techtree_tinkers_ladder/data/btcf_ladder/advancements"}
LAYOUT = ROOT / "src/main/resources/data/btcf/advancement_layout.json"
LINKS = ROOT / "src/main/resources/assets/btcf/advancement_links.json"
# namespaces without BTW positions, in the order they are placed
ADDED = ("btcf_nightmare:", "btcf_techtree:", "btcf_ladder:")
TAB_ORDER = ["getting_started", "iron_age", "automation", "end_game", "extras"]


def load_nodes():
    """id -> {"parent": id or None, "requires": [ids]} for every generated advancement."""
    nodes = {}
    for ns, d in ADV_DIRS.items():
        for p in sorted(d.rglob("*.json")):
            rel = p.relative_to(d).as_posix()[:-5]
            j = json.loads(p.read_text())
            req = []
            for c in j.get("criteria", {}).values():
                req = c.get("conditions", {}).get("requires", req)
            nodes[f"{ns}:{rel}"] = {"parent": j.get("parent"), "requires": req, "tab": rel.split("/")[0]}
    # The tab a node is shown in is the tab of its tree root, which is not always the folder it is in
    # (a Nightmare node in end_game/ can hang under an automation node).
    for i, n in nodes.items():
        cur = i
        while nodes[cur]["parent"] and nodes[cur]["parent"] in nodes:
            cur = nodes[cur]["parent"]
        n["tab"] = cur.split(":")[1].split("/")[0]
    return nodes


def free_cell(anchor, taken):
    """Closest free cell to the cell right of the anchor: cost is the distance from (ax+1, ay), ties prefer going down, then right."""
    ax, ay = anchor
    best = None
    for dx in range(-14, 15):
        for dy in range(-14, 15):
            c = (ax + dx, ay + dy)
            if c in taken:
                continue
            cost = abs(dx - 1) + abs(dy)
            key = (cost, 0 if dy >= 0 else 1, abs(dy), -dx)
            if best is None or key < best[0]:
                best = (key, c)
    return best[1]


def build():
    btw = json.loads(BTW.read_text())["achievements"]
    nodes = load_nodes()
    pos = {}
    for a in btw:
        pos[f"btcf:{a['tab']}/{a['id']}"] = (a["x"], a["y"])
    for i, n in nodes.items():
        n["id"] = i
    missing = [i for i in nodes if not i.endswith("/root") and not i.startswith(ADDED) and i not in pos]
    assert not missing, missing
    # Nightmare nodes, then tech tree nodes, then the ladder (so earlier positions do not move when a later one changes): parents first, then by id,
    # so the result does not depend on directory order.
    def depth(i):
        d = 0
        while nodes[i]["parent"] and not nodes[i]["parent"].endswith("/root") and nodes[i]["parent"] in nodes:
            i = nodes[i]["parent"]; d += 1
        return d
    nm = sorted([i for i in nodes if i.startswith(ADDED)],
                key=lambda i: (ADDED.index(i.split(":")[0] + ":"), depth(i), i))
    strip_next = {}
    for i in nm:
        n = nodes[i]
        tab = n["tab"]
        taken = {c for k, c in pos.items() if nodes[k]["tab"] == tab}
        parent = n["parent"]
        anchor = pos.get(parent) if parent and not parent.endswith("/root") else None
        if anchor is None:
            for r in n["requires"]:
                if r in pos and nodes[r]["tab"] == tab:
                    anchor = pos[r]; break
        if anchor is None:
            btw_cells = [c for k, c in pos.items() if k.startswith("btcf:") and nodes[k]["tab"] == tab]
            xs = [c[0] for c in btw_cells]
            ys = [c[1] for c in btw_cells]
            y = strip_next.get(tab, min(ys))
            strip_next[tab] = y + 1
            pos[i] = (min(xs) - 3, y)
            continue
        pos[i] = free_cell(anchor, taken)
    # roots: on top of the first node of the tab (hidden, never drawn, not clickable)
    for t in TAB_ORDER:
        tab_cells = sorted(c for k, c in pos.items() if nodes[k]["tab"] == t)
        pos[f"btcf:{t}/root"] = tab_cells[0]
    # links: prerequisites in the same tab that are not the tree parent
    links = {}
    for i, n in sorted(nodes.items()):
        if i.endswith("/root"):
            continue
        extra = [r for r in n["requires"] if r != n["parent"] and r in nodes and nodes[r]["tab"] == n["tab"]]
        if extra:
            links[i] = sorted(set(extra))
    nodes_tab = {i: n["tab"] for i, n in nodes.items()}
    layout = {"positions": {k: list(v) for k, v in sorted(pos.items())}}
    out_links = {"order": TAB_ORDER, "links": links}
    cells = set()
    for k, v in pos.items():
        if not k.endswith("/root"):
            c = (nodes_tab[k], v)
            assert c not in cells, ("two nodes on one cell", k, c)
            cells.add(c)
    return layout, out_links


def text(o):
    return json.dumps(o, indent=1, sort_keys=False) + "\n"


def main():
    layout, links = build()
    files = {LAYOUT: text(layout), LINKS: text(links)}
    if "--check" in sys.argv:
        bad = [str(p) for p, t in files.items() if not p.exists() or p.read_text() != t]
        if bad:
            print("STALE:", bad); sys.exit(1)
        print("CHECK OK: %d positions, %d nodes with extra links" % (len(layout["positions"]), len(links["links"])))
        return
    for p, t in files.items():
        p.parent.mkdir(parents=True, exist_ok=True)
        p.write_text(t)
    print("wrote %d positions, %d nodes with extra links" % (len(layout["positions"]), len(links["links"])))


if __name__ == "__main__":
    main()
