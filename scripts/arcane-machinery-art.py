"""Arcane machinery: the blocks that make, hold and carry mana, and the machines that run a Machine Core.

  textures/block/machine/*.png       every face, drawn here (the conduit's channel is animated)
  textures/item/machine_core.png     the blank a machine runs
  models/block/*.json                the conduit's core and arm, the cell, kiln, font, turret and its head, relay
  blockstates/*.json                 the conduit is a multipart; the rest turn to face whoever placed them
  items/*.json, models/item          what each looks like in the hand
  data/magical/loot_table/blocks     each drops itself (a cell keeps its mana)
  data/magical/recipe                shaped, from what an inscriber already has

Design: docs/superpowers/specs/2026-11-26-arcane-machinery-design.md. The inscription system these machines
run is Arcane Engineering by Gorilla of Destiny (@gorillaofdestiny_dnd).

Run from the repository root: python scripts/arcane-machinery-art.py
"""

import json
import math
import os

from PIL import Image

ASSETS = os.path.join("src", "main", "resources", "assets", "magical")
DATA = os.path.join("src", "main", "resources", "data", "magical")
BLOCKS = ["mana_conduit", "mana_cell", "mana_kiln", "ley_font", "arcane_turret", "arcane_relay"]

STEEL = (59, 66, 80)
STEEL_DARK = (36, 40, 50)
BRASS = (196, 158, 74)
GOLD = (214, 172, 66)
MANA = (99, 216, 255)
LAPIS = (38, 78, 160)
AMETHYST = (150, 100, 205)
STONE = (120, 118, 116)


def path(root, *parts):
    full = os.path.join(root, *parts)
    os.makedirs(os.path.dirname(full), exist_ok=True)
    return full


def write(data, root, *parts):
    with open(path(root, *parts), "w", encoding="utf-8", newline="\n") as file:
        json.dump(data, file, indent=2)
        file.write("\n")


def grain(x, y, salt=0):
    n = (x * 374761393 + y * 668265263 + salt * 1274126177) & 0xFFFFFFFF
    n = ((n ^ (n >> 13)) * 1103515245) & 0xFFFFFFFF
    return ((n >> 16) % 5) - 2


def shade(colour, by, alpha=255):
    return tuple(max(0, min(255, int(c + by))) for c in colour) + (alpha,)


def plate(colour, salt, bevel=True, size=16):
    """A metal or stone face: grain, and a lit top-left edge over a dark bottom-right one."""
    image = Image.new("RGBA", (size, size))
    for y in range(size):
        for x in range(size):
            by = grain(x, y, salt) * 4
            if bevel and (x == 0 or y == 0):
                by += 22
            elif bevel and (x == size - 1 or y == size - 1):
                by -= 26
            image.putpixel((x, y), shade(colour, by))
    return image


def rivets(image, colour, points):
    for x, y in points:
        image.putpixel((x, y), shade(colour, 40))
        if x + 1 < image.width and y + 1 < image.height:
            image.putpixel((x + 1, y + 1), shade(colour, -30))


def ring(image, cx, cy, radius, colour, width=0.6):
    for y in range(image.height):
        for x in range(image.width):
            d = math.hypot(x + 0.5 - cx, y + 0.5 - cy)
            if abs(d - radius) < width:
                image.putpixel((x, y), colour + (255,) if len(colour) == 3 else colour)


def save(image, *parts):
    image.save(path(ASSETS, "textures", *parts))


# ---------------------------------------------------------------- textures


def conduit():
    """Steel casing round a channel of mana, with a pulse running along it: eight frames."""
    frames = 8
    image = Image.new("RGBA", (16, 16 * frames))
    for frame in range(frames):
        for y in range(16):
            for x in range(16):
                colour = shade(STEEL_DARK, grain(x, y, 3) * 3)
                if y in (5, 10):
                    colour = shade(STEEL, 18)
                if 6 <= y <= 9:
                    pulse = 0.5 + 0.5 * math.cos((x - frame * 2) * math.pi / 8.0)
                    middle = 1.0 if y in (7, 8) else 0.55
                    colour = shade(MANA, -90 + 110 * pulse * middle)
                image.putpixel((x, y + 16 * frame), colour)
    save(image, "block", "machine", "conduit.png")
    with open(path(ASSETS, "textures", "block", "machine", "conduit.png.mcmeta"), "w", encoding="utf-8", newline="\n") as file:
        json.dump({"animation": {"frametime": 3}}, file, indent=2)
        file.write("\n")


def cell():
    side = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            frame = x < 2 or x > 13 or y < 2 or y > 13
            if frame:
                side.putpixel((x, y), shade(GOLD, grain(x, y, 5) * 4 + (18 if x == 0 or y == 0 else 0)))
            elif (x + y) % 9 == 0 and 3 < x < 12:
                side.putpixel((x, y), shade((200, 240, 255), 0, 150))
    rivets(side, GOLD, [(0, 0), (14, 0), (0, 14), (14, 14)])
    save(side, "block", "machine", "cell_side.png")
    top = plate(GOLD, 6)
    ring(top, 8, 8, 4.5, (120, 90, 30))
    ring(top, 8, 8, 2.0, MANA)
    save(top, "block", "machine", "cell_top.png")


def kiln():
    side = plate(STONE, 7)
    for y in (5, 10):
        for x in range(16):
            side.putpixel((x, y), shade(STONE, -30))
    for x in range(1, 15):
        side.putpixel((x, 1), shade(LAPIS, 20))
        side.putpixel((x, 14), shade(LAPIS, -10))
    save(side, "block", "machine", "kiln_side.png")
    top = plate(STONE, 8)
    for y in range(5, 11):
        for x in range(5, 11):
            top.putpixel((x, y), shade(STEEL_DARK, -10 if (x + y) % 2 else 10))
    save(top, "block", "machine", "kiln_top.png")
    for lit in (False, True):
        front = plate(STONE, 9)
        for y in range(16):
            for x in range(16):
                arch = 4 <= x <= 11 and y >= 6 and (y >= 8 or abs(x - 7.5) < 3.5)
                if arch:
                    if lit:
                        heat = (y - 6) / 9.0
                        flicker = grain(x, y, 11) * 8
                        front.putpixel((x, y), shade((70, 170, 255), -60 + 140 * heat + flicker))
                    else:
                        front.putpixel((x, y), shade(STEEL_DARK, -20 + grain(x, y, 12) * 2))
        for x in range(3, 13):
            front.putpixel((x, 5), shade(LAPIS, 30))
        save(front, "block", "machine", "kiln_front_lit.png" if lit else "kiln_front.png")


def font():
    top = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            top.putpixel((x, y), shade((226, 222, 214), grain(x, y, 13) * 3))
    ring(top, 8, 8, 6.3, AMETHYST, 0.7)
    ring(top, 8, 8, 3.2, shade(AMETHYST, -30)[:3], 0.55)
    for i in range(6):
        angle = i * math.pi / 3
        x = int(round(8 + math.cos(angle) * 4.8 - 0.5))
        y = int(round(8 + math.sin(angle) * 4.8 - 0.5))
        top.putpixel((x, y), shade(AMETHYST, 50))
    save(top, "block", "machine", "font_top.png")


def turret():
    metal = plate(STEEL, 14)
    rivets(metal, STEEL, [(2, 2), (12, 2), (2, 12), (12, 12)])
    save(metal, "block", "machine", "turret_metal.png")
    socket = plate(STEEL, 15)
    for y in range(3, 13):
        for x in range(3, 13):
            socket.putpixel((x, y), shade(STEEL_DARK, -15 + grain(x, y, 16) * 2))
    for x in range(3, 13):
        socket.putpixel((x, 2), shade(BRASS, 20))
        socket.putpixel((x, 13), shade(BRASS, -20))
    save(socket, "block", "machine", "turret_socket.png")
    save(plate(BRASS, 17), "block", "machine", "turret_brass.png")
    head = plate(STEEL_DARK, 18)
    for x in range(16):
        head.putpixel((x, 3), shade(BRASS, 0))
        head.putpixel((x, 12), shade(BRASS, -25))
    save(head, "block", "machine", "turret_head.png")
    lens = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5) / 8.0
            lens.putpixel((x, y), shade(MANA, 80 - 160 * d))
    save(lens, "block", "machine", "turret_lens.png")


def relay():
    for on in (False, True):
        top = plate((88, 90, 96), 19)
        glow = shade((255, 120, 90) if on else (110, 60, 50), 0)
        for i in range(4):
            for x in range(7 - i, 9 + i):
                top.putpixel((x, 1 + i), glow)
        for x in range(1, 15):
            top.putpixel((x, 15), shade((88, 90, 96), -35))
        save(top, "block", "machine", "relay_top_on.png" if on else "relay_top.png")
    side = plate((88, 90, 96), 20)
    for x in range(16):
        side.putpixel((x, 11), shade(BRASS, 0))
    save(side, "block", "machine", "relay_side.png")


def core_item():
    image = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            corner = min(x, 15 - x) + min(y, 15 - y)
            if corner < 4:
                continue
            rim = corner < 6 or x in (1, 14) or y in (1, 14)
            colour = shade(GOLD, grain(x, y, 21) * 4) if rim else shade((70, 82, 98), grain(x, y, 22) * 4)
            image.putpixel((x, y), colour)
    for y in range(6, 10):
        for x in range(6, 10):
            image.putpixel((x, y), shade(MANA, 40 if (x, y) in ((6, 6), (7, 6), (6, 7)) else -20))
    for x, y in ((4, 8), (11, 7), (8, 4), (7, 11)):
        image.putpixel((x, y), shade(GOLD, 30))
    save(image, "item", "machine_core.png")


# ---------------------------------------------------------------- models


def face(texture, uv, cull=None):
    out = {"texture": texture, "uv": uv}
    if cull:
        out["cullface"] = cull
    return out


def cube(start, end, textures, skip=()):
    x0, y0, z0 = start
    x1, y1, z1 = end
    uv = {"north": [16 - x1, 16 - y1, 16 - x0, 16 - y0], "south": [x0, 16 - y1, x1, 16 - y0],
          "east": [16 - z1, 16 - y1, 16 - z0, 16 - y0], "west": [z0, 16 - y1, z1, 16 - y0],
          "up": [x0, z0, x1, z1], "down": [x0, 16 - z1, x1, 16 - z0]}
    faces = {}
    for side, coords in uv.items():
        if side in skip:
            continue
        texture = textures.get(side, textures.get("all"))
        faces[side] = face(texture, [max(0, min(16, c)) for c in coords])
    return {"from": list(start), "to": list(end), "faces": faces}


def model(name, textures, elements, render_type=None, parent="minecraft:block/block"):
    data = {"parent": parent, "textures": textures, "elements": elements}
    if render_type:
        data["render_type"] = render_type
    write(data, ASSETS, "models", "block", name + ".json")


def models():
    t = "magical:block/machine/"
    conduit_tex = {"particle": t + "conduit", "c": t + "conduit"}
    core = cube((5.5, 5.5, 5.5), (10.5, 10.5, 10.5), {"all": "#c"})
    arm = cube((6, 6, 0), (10, 10, 5.5), {"all": "#c"}, skip=("south",))
    model("mana_conduit_core", conduit_tex, [core])
    model("mana_conduit_arm", conduit_tex, [arm])
    model("mana_conduit_inventory", conduit_tex, [core, arm, cube((6, 6, 10.5), (10, 10, 16), {"all": "#c"}, skip=("north",))])

    model("mana_cell", {"particle": t + "cell_side", "side": t + "cell_side", "top": t + "cell_top"},
          [cube((2, 0, 2), (14, 16, 14), {"all": "#side", "up": "#top", "down": "#top"})], render_type="minecraft:cutout")

    for lit in (False, True):
        write({"parent": "minecraft:block/orientable",
               "textures": {"top": t + "kiln_top", "front": t + ("kiln_front_lit" if lit else "kiln_front"), "side": t + "kiln_side"}},
              ASSETS, "models", "block", "mana_kiln" + ("_lit" if lit else "") + ".json")

    model("ley_font", {"particle": "minecraft:block/calcite", "stone": "minecraft:block/calcite", "top": t + "font_top",
                       "crystal": "minecraft:block/amethyst_block"},
          [cube((1, 0, 1), (15, 4, 15), {"all": "#stone", "up": "#top"}),
           cube((6, 4, 6), (10, 10, 10), {"all": "#crystal"}),
           cube((3, 4, 7), (5, 7, 9), {"all": "#crystal"}), cube((11, 4, 7), (13, 6, 9), {"all": "#crystal"})])

    turret_tex = {"particle": t + "turret_metal", "metal": t + "turret_metal", "socket": t + "turret_socket", "brass": t + "turret_brass"}
    pedestal = [cube((1, 0, 1), (15, 3, 15), {"all": "#metal"}),
                cube((3, 3, 3), (13, 9, 13), {"all": "#metal", "north": "#socket"}),
                cube((4, 9, 4), (12, 10.5, 12), {"all": "#brass"})]
    model("arcane_turret", turret_tex, pedestal)
    head_tex = {"particle": t + "turret_head", "head": t + "turret_head", "brass": t + "turret_brass", "lens": t + "turret_lens"}

    def head(dy):
        def at(start, end, textures):
            return cube((start[0], start[1] + dy, start[2]), (end[0], end[1] + dy, end[2]), textures)
        return [at((4.5, 6, 4.5), (11.5, 11, 11.5), {"all": "#head"}),
                at((7, 7, 11.5), (9, 9, 16.5), {"all": "#brass"}),
                at((6.5, 6.5, 16), (9.5, 9.5, 17), {"all": "#brass", "south": "#lens"}),
                at((3.5, 7, 6), (4.5, 10, 10), {"all": "#brass"}),
                at((11.5, 7, 6), (12.5, 10, 10), {"all": "#brass"}),
                at((7, 11, 6), (9, 12, 9), {"all": "#lens"})]
    model("arcane_turret_head", head_tex, head(0))
    inventory = dict(turret_tex)
    inventory.update(head_tex)
    model("arcane_turret_inventory", inventory, pedestal + head(4.5))

    for on in (False, True):
        model("arcane_relay" + ("_on" if on else ""),
              {"particle": t + "relay_side", "side": t + "relay_side", "top": t + ("relay_top_on" if on else "relay_top"),
               "bottom": "minecraft:block/smooth_stone"},
              [cube((0, 0, 0), (16, 4, 16), {"all": "#side", "up": "#top", "down": "#bottom"})])


def blockstates():
    arm = "magical:block/mana_conduit_arm"
    parts = [{"apply": {"model": "magical:block/mana_conduit_core"}}]
    for side, turn in (("north", {}), ("east", {"y": 90}), ("south", {"y": 180}), ("west", {"y": 270}), ("up", {"x": 270}), ("down", {"x": 90})):
        apply = {"model": arm}
        apply.update(turn)
        parts.append({"when": {side: "true"}, "apply": apply})
    write({"multipart": parts}, ASSETS, "blockstates", "mana_conduit.json")
    write({"variants": {"": {"model": "magical:block/mana_cell"}}}, ASSETS, "blockstates", "mana_cell.json")
    write({"variants": {"": {"model": "magical:block/ley_font"}}}, ASSETS, "blockstates", "ley_font.json")
    write({"variants": {"": {"model": "magical:block/arcane_turret_head"}}}, ASSETS, "blockstates", "arcane_turret_head.json")
    turns = {"north": 0, "east": 90, "south": 180, "west": 270}
    kiln = {}
    for facing, y in turns.items():
        for lit in ("false", "true"):
            variant = {"model": "magical:block/mana_kiln" + ("_lit" if lit == "true" else "")}
            if y:
                variant["y"] = y
            kiln[f"facing={facing},lit={lit}"] = variant
    write({"variants": kiln}, ASSETS, "blockstates", "mana_kiln.json")
    for name, on_model in (("arcane_turret", None), ("arcane_relay", "magical:block/arcane_relay_on")):
        variants = {}
        for facing, y in turns.items():
            for powered in ("false", "true"):
                chosen = on_model if powered == "true" and on_model else "magical:block/" + name
                variant = {"model": chosen}
                if y:
                    variant["y"] = y
                variants[f"facing={facing},powered={powered}"] = variant
        write({"variants": variants}, ASSETS, "blockstates", name + ".json")


def items():
    shown = {"mana_conduit": "magical:block/mana_conduit_inventory", "mana_cell": "magical:block/mana_cell",
             "mana_kiln": "magical:block/mana_kiln", "ley_font": "magical:block/ley_font",
             "arcane_turret": "magical:block/arcane_turret_inventory", "arcane_relay": "magical:block/arcane_relay",
             "machine_core": "magical:item/machine_core"}
    for name, shown_as in shown.items():
        write({"model": {"type": "minecraft:model", "model": shown_as}}, ASSETS, "items", name + ".json")
    write({"parent": "minecraft:item/generated", "textures": {"layer0": "magical:item/machine_core"}}, ASSETS, "models", "item", "machine_core.json")


# ---------------------------------------------------------------- data


def loot():
    for name in BLOCKS:
        entry = {"type": "minecraft:item", "name": "magical:" + name}
        if name == "mana_cell":
            entry["functions"] = [{"function": "minecraft:copy_components", "source": "block_entity", "include": ["magical:stored_mana"]}]
        write({"type": "minecraft:block",
               "pools": [{"bonus_rolls": 0.0, "conditions": [{"condition": "minecraft:survives_explosion"}], "entries": [entry], "rolls": 1.0}],
               "random_sequence": "magical:blocks/" + name}, DATA, "loot_table", "blocks", name + ".json")


def recipe(name, pattern, key, count=1):
    write({"type": "minecraft:crafting_shaped", "category": "redstone", "key": key, "pattern": pattern,
           "result": {"count": count, "id": "magical:" + name}}, DATA, "recipe", name + ".json")


def recipes():
    recipe("mana_conduit", ["IRI", "AAA", "IRI"], {"I": "minecraft:iron_ingot", "R": "minecraft:redstone", "A": "minecraft:amethyst_shard"}, 6)
    recipe("mana_cell", ["GLG", "LBL", "GLG"], {"G": "minecraft:gold_ingot", "L": "minecraft:glass", "B": "minecraft:amethyst_block"})
    recipe("mana_kiln", ["ALA", "LFL", "ALA"], {"A": "minecraft:amethyst_shard", "L": "minecraft:lapis_lazuli", "F": "minecraft:blast_furnace"})
    recipe("ley_font", [" C ", "ABA", "SSS"], {"C": "minecraft:amethyst_cluster", "A": "minecraft:amethyst_shard",
                                               "B": "minecraft:lapis_block", "S": "minecraft:calcite"})
    recipe("machine_core", [" D ", "GSG", " D "], {"D": "magical:etching_dust", "G": "minecraft:gold_ingot", "S": "magical:caster_stone"})
    recipe("arcane_turret", [" A ", "IDI", " B "], {"A": "minecraft:amethyst_shard", "I": "minecraft:iron_ingot",
                                                     "D": "minecraft:dispenser", "B": "minecraft:iron_block"})
    recipe("arcane_relay", [" E ", "QCQ", "SSS"], {"E": "magical:etching_dust", "Q": "minecraft:quartz", "C": "minecraft:comparator",
                                                   "S": "minecraft:smooth_stone"})


def main():
    conduit()
    cell()
    kiln()
    font()
    turret()
    relay()
    core_item()
    models()
    blockstates()
    items()
    loot()
    recipes()
    print("arcane machinery written")


if __name__ == "__main__":
    main()
