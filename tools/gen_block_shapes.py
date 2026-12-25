#!/usr/bin/env python3
"""Block models that are not plain cubes: vases, baskets, half-high blocks, the grass slab, loose sparse grass and its slab. Run by tools/gen_registry.py after the cube models; also runs
on its own (needs nothing from work/). The grass faces carry tintindex 0: client/BlockTints gives them the biome colour."""
import json
import os

RES = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "btcf", "models", "block")
DIRT = "minecraft:block/dirt"
LOOSE = "btcf:block/loose_dirt"
SPARSE = "btcf:block/sparse_loose_grass"
SIDES = ("north", "south", "west", "east")


def face(tex, uv, cull=None, tint=False):
    f = {"uv": uv, "texture": tex}
    if cull:
        f["cullface"] = cull
    if tint:
        f["tintindex"] = 0
    return f


def box(y0, y1, faces):
    return {"from": [0, y0, 0], "to": [16, y1, 16], "faces": faces}


def cuboid(y0, y1, top, side, bottom="#bottom", top_tint=False):
    """A full-width box from y0 to y1; faces on the block's edge are culled."""
    faces = {"down": face(bottom, [0, 0, 16, 16], "down" if y0 == 0 else None),
             "up": face(top, [0, 0, 16, 16], "up" if y1 == 16 else None, top_tint)}
    for s in SIDES:
        faces[s] = face(side, [0, 16 - y1, 16, 16 - y0], s)
    return box(y0, y1, faces)


def side_overlay(y0, y1, tex):
    return box(y0, y1, {s: face(tex, [0, 16 - y1, 16, 16 - y0], s, True) for s in SIDES})


def top_overlay(y0, y1, tex):
    return box(y0, y1, {"up": face(tex, [0, 0, 16, 16], "up" if y1 == 16 else None, True)})


def write(name, textures, elements=None, parent="minecraft:block/block"):
    model = {"parent": parent, "textures": textures}
    if elements:
        model["elements"] = elements
    with open(os.path.join(RES, name + ".json"), "w", encoding="utf-8", newline="\n") as f:
        json.dump(model, f, indent=1)
        f.write("\n")


VASE_COLOURS = ("white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray", "cyan", "purple",
                "blue", "brown", "green", "red", "black")


def vases():
    """Fired vases take the unfired vase's five boxes (BTW gives both the same shape); btcf:vase is the white one."""
    for colour in VASE_COLOURS:
        tex = "btcf:block/%s_vase" % colour
        name = "vase" if colour == "white" else colour + "_vase"
        write(name, {"particle": tex, "all": tex, "top": tex}, parent="btcf:block/unfired_vase")


FACINGS = (("north", 0), ("east", 90), ("south", 180), ("west", 270))


def state(name, variants):
    path = os.path.join(RES, "..", "..", "blockstates", name + ".json")
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump({"variants": variants}, f, indent=1)
        f.write("\n")


def part(frm, to, faces):
    return {"from": frm, "to": to, "faces": faces}


def all_sides(tex, uv):
    return {s: face(tex, uv) for s in SIDES}


def lidded(body_top, rim_row):
    """A wicker or bark container as BTW's side picture draws it: a body inset by one pixel, a rim that sticks out, and a lid.
    body_top is the body's height; rim_row is the picture row of the rim (the lid is the row above it)."""
    top = face("#top", [1, 1, 15, 15])

    def layer(x0, y0, x1, y1, row, up=None, down=None):
        faces = {s: face("#side", [x0, row, x1, row + y1 - y0]) for s in SIDES}
        if up:
            faces["up"] = up
        if down:
            faces["down"] = down
        return part([x0, y0, x0], [x1, y1, x1], faces)

    body = layer(1, 0, 15, body_top, 16 - body_top, down=face("#bottom", [1, 1, 15, 15], "down"))
    return [body, layer(0, body_top, 16, body_top + 1, rim_row, up=top, down=top),
            layer(1, body_top + 1, 15, body_top + 2, rim_row - 1, up=top)]


def open_box(body_top):
    """The same container with its lid off: thin walls round a floor, and the lid standing at the back (front is north)."""
    row = 16 - body_top
    floor = face("#bottom", [1, 1, 15, 15])
    out = [part([1, 0, 1], [15, 1, 15], {"down": face("#bottom", [1, 1, 15, 15], "down"), "up": floor})]
    wall = face("#side", [1, row, 15, 16])
    narrow = face("#side", [2, row, 14, 16])
    cap = face("#side", [1, row, 15, row + 1])
    for z in (1, 14):
        out.append(part([1, 0, z], [15, body_top, z + 1], {"north": wall, "south": wall, "up": cap}))
    for x in (1, 14):
        out.append(part([x, 0, 2], [x + 1, body_top, 14], {"west": narrow, "east": narrow, "up": cap}))
    lid = face("#top", [1, 1, 15, 15])
    out.append(part([1, body_top, 14], [15, 12, 15], {s: lid for s in ("north", "south", "up", "down", "west", "east")}))
    return out


def baskets():
    """Wicker basket and bark boxes are half a block high and open; the hamper is a full block and opens as a screen."""
    def textures(texture):
        return {"particle": "btcf:block/" + texture, "side": "btcf:block/" + texture, "top": "btcf:block/%s_top" % texture,
                "bottom": "btcf:block/%s_bottom" % texture}

    def bark(wood):
        """The game's own bark, named and not copied, so the four boxes can be told apart."""
        picture = "minecraft:block/%s_log" % wood
        return {"particle": picture, "side": picture, "top": picture, "bottom": picture}

    for name, pictures, rim_row in [("wicker_basket", textures("wicker_basket"), 9)] + [
            (wood + "_bark_box", bark(wood), 2) for wood in ("oak", "spruce", "birch", "jungle")]:
        write(name, pictures, lidded(6, rim_row))
        write(name + "_open", pictures, open_box(6))
        state(name, {"facing=%s,open=%s" % (f, str(o).lower()): {"model": "btcf:block/" + name + ("_open" if o else ""), "y": y}
                     for f, y in FACINGS for o in (False, True)})
    crown = part([2, 15, 2], [14, 16, 14], dict({s: face("#side", [2, 0, 14, 1]) for s in SIDES}, up=face("#top", [2, 2, 14, 14])))
    write("hamper", textures("hamper"), lidded(13, 2) + [crown])


def half_blocks():
    """The infernal enchanter's table is half a block high, and a mining charge fills the half next to what it is stuck to."""
    write("infernal_enchanter", {"particle": "btcf:block/infernal_enchanter", "side": "btcf:block/infernal_enchanter",
                                 "top": "btcf:block/infernal_enchanter_top", "bottom": "minecraft:block/netherite_block"},
          [cuboid(0, 8, "#top", "#side")])
    charge = [cuboid(0, 8, "#top", "#side")]
    for s in SIDES:
        charge[0]["faces"][s]["uv"] = [0, 4, 16, 12]  # the fuse band sits in the middle of BTW's side picture
    write("mining_charge", {"particle": "btcf:block/mining_charge", "side": "btcf:block/mining_charge",
                            "top": "btcf:block/mining_charge_top", "bottom": "btcf:block/mining_charge_bottom"}, charge)
    turns = {"down": {}, "up": {"x": 180}, "south": {"x": 90}, "west": {"x": 90, "y": 90}, "north": {"x": 90, "y": 180},
             "east": {"x": 90, "y": 270}}
    state("mining_charge", {"facing=" + f: dict({"model": "btcf:block/mining_charge"}, **r) for f, r in turns.items()})


def main():
    vases()
    baskets()
    half_blocks()
    grass = {"particle": DIRT, "bottom": DIRT, "top": "minecraft:block/grass_block_top"}
    vanilla_side = dict(grass, side="minecraft:block/grass_block_side", overlay="minecraft:block/grass_block_side_overlay")
    # BTW's grass_slab texture has its grass fringe at half height, where the bottom slab's sides begin.
    write("grass_slab", dict(grass, side="btcf:block/grass_slab"), [cuboid(0, 8, "#top", "#side", top_tint=True)])
    write("grass_slab_top", vanilla_side, [cuboid(8, 16, "#top", "#side", top_tint=True), side_overlay(8, 16, "#overlay")])
    write("grass_slab_double", vanilla_side, parent="minecraft:block/grass_block")

    loose = {"particle": LOOSE, "bottom": LOOSE, "side": LOOSE, "top": LOOSE, "overlay": SPARSE}
    for name, y0, y1 in (("loose_sparse_grass", 0, 16), ("loose_sparse_grass_slab", 0, 8),
                         ("loose_sparse_grass_slab_top", 8, 16), ("loose_sparse_grass_slab_double", 0, 16)):
        write(name, loose, [cuboid(y0, y1, "#top", "#side"), top_overlay(y0, y1, "#overlay")])


if __name__ == "__main__":
    main()
