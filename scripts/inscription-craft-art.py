"""The craft of the Inscription Table: its block, the etching dust, caster stones and slot crystals I to V.

  textures/block/inscription_table_*.png     the desk: top, sides, base and the plate in its vice
  models/block/inscription_table.json        a desk on a pillar with the plate and a chisel on top
  blockstates/inscription_table.json         turned to face whoever placed it
  textures/item/<material>.png, models/item, items

Run from the repository root: python scripts/inscription-craft-art.py
"""

import json
import math
import os

from PIL import Image

ASSETS = os.path.join("src", "main", "resources", "assets", "magical")


def out(*parts):
    path = os.path.join(ASSETS, *parts)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    return path


def write(data, *parts):
    with open(out(*parts), "w", encoding="utf-8", newline="\n") as file:
        json.dump(data, file, indent=2)
        file.write("\n")


def grain(x, y, salt=0):
    n = (x * 374761393 + y * 668265263 + salt * 1274126177) & 0xFFFFFFFF
    n = ((n ^ (n >> 13)) * 1103515245) & 0xFFFFFFFF
    return ((n >> 16) % 3) - 1


def shade(colour, by, alpha=255):
    return tuple(max(0, min(255, int(c + by))) for c in colour) + (alpha,)


WOOD = (92, 62, 40)
BRASS = (184, 146, 72)
STONE = (120, 124, 132)
LIGHT = (120, 190, 255)


def wood(x, y, salt):
    ring = math.sin(x * 0.9 + math.sin(y * 0.45 + salt) * 1.6)
    return shade(WOOD, ring * 7 + grain(x, y, salt) * 5)


def table_top():
    image = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            edge = min(x, y, 15 - x, 15 - y)
            image.putpixel((x, y), shade(BRASS, 24 - (x + y) * 1.5 + grain(x, y, 2) * 4) if edge == 0 else wood(x, y, 1))
    image.save(out("textures", "block", "inscription_table_top.png"))


def table_side():
    image = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            px = wood(y, x, 3)
            if y in (0, 15) or x in (0, 15):
                px = shade(WOOD, -26 + grain(x, y, 4) * 4)
            elif 3 <= x <= 12 and 3 <= y <= 12 and (x in (3, 12) or y in (3, 12)):
                px = shade(WOOD, -18 if x == 12 or y == 12 else 14)
            image.putpixel((x, y), px)
    image.save(out("textures", "block", "inscription_table_side.png"))


def table_base():
    image = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            image.putpixel((x, y), shade((70, 70, 78), grain(x, y, 6) * 6 + (8 if (x + y) % 7 == 0 else 0)))
    image.save(out("textures", "block", "inscription_table_base.png"))


def table_plate():
    """A small engraving with charge in it: a source, a line, a battery and a caster."""
    image = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            image.putpixel((x, y), shade(STONE, grain(x, y, 8) * 5 - y * 0.8))
    lit = [(2, 8), (3, 8), (4, 8), (5, 8), (6, 8), (10, 8), (11, 8), (12, 8), (13, 8), (6, 5), (6, 6), (6, 7), (6, 9), (6, 10), (6, 11)]
    for x, y in lit:
        image.putpixel((x, y), shade(LIGHT, 40))
    for x in range(7, 10):
        image.putpixel((x, 6), shade(LIGHT, 10))
        image.putpixel((x, 10), shade(LIGHT, 10))
    for y in range(6, 11):
        image.putpixel((9, y), shade(LIGHT, 10))
    for x, y in ((13, 7), (14, 8), (13, 9), (12, 8)):
        image.putpixel((x, y), shade((255, 220, 140), 0))
    image.save(out("textures", "block", "inscription_table_plate.png"))


def box(start, end, textures, rotation=None):
    faces = {}
    for face, texture in textures.items():
        faces[face] = {"texture": texture}
    element = {"from": start, "to": end, "faces": faces}
    if rotation:
        element["rotation"] = rotation
    return element


def table_model():
    all_sides = lambda t, top, bottom: {"north": t, "south": t, "east": t, "west": t, "up": top, "down": bottom}
    write({
        "parent": "minecraft:block/block",
        "textures": {"top": "magical:block/inscription_table_top", "side": "magical:block/inscription_table_side",
                     "base": "magical:block/inscription_table_base", "plate": "magical:block/inscription_table_plate",
                     "particle": "magical:block/inscription_table_side"},
        "elements": [
            box([1, 0, 1], [15, 3, 15], all_sides("#base", "#base", "#base")),
            box([3, 3, 3], [13, 11, 13], all_sides("#side", "#base", "#base")),
            box([0, 11, 0], [16, 15, 16], all_sides("#side", "#top", "#base")),
            box([3, 15, 2.5], [13, 15.6, 11.5], all_sides("#base", "#plate", "#base")),
            box([12, 15, 12.5], [14, 16, 13.5], all_sides("#base", "#base", "#base")),
            box([4, 15, 12.75], [12, 15.5, 13.25], all_sides("#base", "#base", "#base"),
                {"angle": 22.5, "axis": "y", "origin": [8, 15, 13]}),
        ],
    }, "models", "block", "inscription_table.json")
    turns = {"north": 0, "east": 90, "south": 180, "west": 270}
    write({"variants": {"facing=" + way: {"model": "magical:block/inscription_table", **({"y": turn} if turn else {})}
                        for way, turn in turns.items()}}, "blockstates", "inscription_table.json")
    write({"model": {"type": "minecraft:model", "model": "magical:block/inscription_table"}}, "items", "inscription_table.json")


def item(name):
    write({"parent": "minecraft:item/generated", "textures": {"layer0": "magical:item/" + name}}, "models", "item", name + ".json")
    write({"model": {"type": "minecraft:model", "model": "magical:item/" + name}}, "items", name + ".json")


def dust():
    """A small heap of pale grit with blue glints."""
    image = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            dx, dy = (x - 7.5) / 6.5, (y - 12.0) / 6.0
            if dy > 0.55 or dx * dx + dy * dy * 1.6 > 1.0 or y < 5:
                continue
            g = grain(x, y, 21)
            colour = shade((196, 190, 210), g * 10 - (y - 8) * 3)
            if (x * 7 + y * 3) % 11 == 0:
                colour = shade(LIGHT, 60)
            image.putpixel((x, y), colour)
    for x, y in ((3, 13), (12, 14), (13, 12)):
        image.putpixel((x, y), shade((196, 190, 210), -20))
    image.save(out("textures", "item", "etching_dust.png"))
    item("etching_dust")


def caster_stone():
    """A smooth dark stone with a caster's diamond cut into it."""
    image = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            dx, dy = (x - 7.5) / 6.8, (y - 8.5) / 5.6
            r = dx * dx + dy * dy
            if r > 1.0:
                continue
            by = (-dx - dy) * 22 + grain(x, y, 23) * 4 - (30 if r > 0.78 else 0)
            image.putpixel((x, y), shade((86, 90, 102), by))
    for i in range(4):
        for x, y in ((7 - i, 5 + i), (8 + i, 5 + i), (7 - i, 12 - i), (8 + i, 12 - i)):
            image.putpixel((x, y), shade(LIGHT, 30 - i * 8))
    image.save(out("textures", "item", "caster_stone.png"))
    item("caster_stone")


CRYSTALS = [(86, 134, 230), (226, 226, 238), (240, 190, 70), (96, 226, 222), (150, 84, 196)]


def crystal(level):
    """A pointed crystal that grows with its level, with as many pips under it."""
    image = Image.new("RGBA", (16, 16))
    colour = CRYSTALS[level - 1]
    half = 1.6 + level * 0.55
    top = 7 - level
    for y in range(top, 13):
        for x in range(16):
            dx = x - 7.5
            width = half if y > top + 3 else half * (y - top + 0.5) / 3.5
            if abs(dx) > width:
                continue
            by = (34 if dx < 0 else -18) + grain(x, y, 30 + level) * 4 - (y - top) * 1.5
            if abs(dx) > width - 1:
                by -= 34
            image.putpixel((x, y), shade(colour, by))
    for i in range(level):
        x = 8 - level + i * 2
        image.putpixel((x, 14), shade(colour, 20))
    name = "slot_crystal_%d" % level
    image.save(out("textures", "item", name + ".png"))
    item(name)


if __name__ == "__main__":
    table_top()
    table_side()
    table_base()
    table_plate()
    table_model()
    dust()
    caster_stone()
    for level in range(1, 6):
        crystal(level)
