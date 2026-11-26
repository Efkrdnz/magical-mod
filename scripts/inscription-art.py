"""The three blanks of the Inscription Table: their pictures, models, item definitions and the slab's blockstate.

  textures/item/inscribed_<shell|slab|charm>.png   16x16 sprites, left plain in the middle: what is cut
                                                   into one is drawn over its picture by the game
  textures/block/inscribed_slab.png                the placed slab's dressed face and its edges
  models/item, items                               flat pictures, so the cutting shows on them
  models/block/inscribed_slab.json, blockstates    a plate two sixteenths thick on any face

Run from the repository root: python scripts/inscription-art.py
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


def save(image, *parts):
    image.save(out(*parts))


def grain(x, y, salt=0):
    """A fixed, even speckle: -1, 0 or 1."""
    n = (x * 374761393 + y * 668265263 + salt * 1274126177) & 0xFFFFFFFF
    n = ((n ^ (n >> 13)) * 1103515245) & 0xFFFFFFFF
    return ((n >> 16) % 3) - 1


def shade(colour, by):
    return tuple(max(0, min(255, int(c + by))) for c in colour) + (255,)


# ------------------------------------------------------------------ the shell: an iron ball with a brass neck and a lug

def shell():
    image = Image.new("RGBA", (16, 16))
    iron = (112, 116, 126)
    brass = (176, 136, 66)
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 8.5
            r = math.hypot(dx, dy)
            if r > 6.55:
                continue
            by = (-dx * 0.55 - dy * 0.85) * 5.2 + grain(x, y, 3) * 3
            if r > 5.7:
                by -= 42
            image.putpixel((x, y), shade(iron, by))
    for x in range(5, 11):
        image.putpixel((x, 2), shade(brass, -46 if x in (5, 10) else 18 - abs(x - 7) * 10))
        image.putpixel((x, 3), shade(brass, -60 if x in (5, 10) else -10))
    for x in (7, 8):
        image.putpixel((x, 1), shade(brass, 40 if x == 7 else 4))
        image.putpixel((x, 0), shade(brass, -46))
    save(image, "textures", "item", "inscribed_shell.png")


# ------------------------------------------------------------------ the slab

STONE = (134, 130, 122)


def slab_pixel(x, y, low, high):
    """A dressed face with a drafted margin."""
    edge = min(x - low, y - low, high - x, high - y)
    upper = min(x - low, y - low) <= min(high - x, high - y)
    by = grain(x, y, 7) * 4 + (high - y - (high - low) / 2) * 0.8
    if edge == 0:
        by += 26 if upper else -38
    elif edge == 1:
        by += -22 if upper else 14
    return shade(STONE, by)


def slab_item():
    image = Image.new("RGBA", (16, 16))
    for y in range(1, 15):
        for x in range(1, 15):
            if (x in (1, 14)) and (y in (1, 14)):
                continue
            image.putpixel((x, y), slab_pixel(x, y, 1, 14))
    save(image, "textures", "item", "inscribed_slab.png")


def slab_block():
    image = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            image.putpixel((x, y), slab_pixel(x, y, 1, 14) if 1 <= x <= 14 and 1 <= y <= 14
                           else shade(STONE, -20 + grain(x, y, 11) * 5))
    save(image, "textures", "block", "inscribed_slab.png")


def slab_model():
    def face(uv, cull=None):
        made = {"uv": uv, "texture": "#face"}
        if cull:
            made["cullface"] = cull
        return made

    write({
        "parent": "minecraft:block/block",
        "textures": {"face": "magical:block/inscribed_slab", "particle": "magical:block/inscribed_slab"},
        "elements": [{
            "from": [1, 0, 1], "to": [15, 2, 15],
            "faces": {
                "up": face([1, 1, 15, 15]),
                "down": face([1, 1, 15, 15], "down"),
                "north": face([1, 14, 15, 16]), "south": face([1, 14, 15, 16]),
                "east": face([1, 14, 15, 16]), "west": face([1, 14, 15, 16]),
            },
        }],
    }, "models", "block", "inscribed_slab.json")
    turns = {"up": {}, "down": {"x": 180}, "north": {"x": 90}, "south": {"x": 90, "y": 180},
             "west": {"x": 90, "y": 270}, "east": {"x": 90, "y": 90}}
    write({"variants": {"facing=" + way: {"model": "magical:block/inscribed_slab", **turn}
                        for way, turn in turns.items()}}, "blockstates", "inscribed_slab.json")


# ------------------------------------------------------------------ the charm: a bronze medal on a cord

def charm():
    image = Image.new("RGBA", (16, 16))
    bronze = (156, 116, 72)
    for y in range(16):
        for x in range(16):
            dx, dy = abs(x - 7.5), abs(y - 8.5)
            # an octagon
            r = max(dx, dy, (dx + dy) * 0.68)
            if r > 6.3:
                continue
            by = (-(x - 7.5) * 0.5 - (y - 8.5)) * 4.0 + grain(x, y, 5) * 3
            if r > 5.2:
                by += -40 if y > 8 else -18
            elif r > 4.3:
                by += 24 if y < 9 else -12
            image.putpixel((x, y), shade(bronze, by))
    cord = (92, 62, 120)
    for x, y, by in ((6, 2, 0), (6, 1, 20), (7, 0, 26), (8, 0, 10), (9, 1, -4), (9, 2, -16)):
        image.putpixel((x, y), shade(cord, by))
    save(image, "textures", "item", "inscribed_charm.png")


def items():
    for name in ("inscribed_shell", "inscribed_slab", "inscribed_charm"):
        write({"parent": "minecraft:item/generated", "textures": {"layer0": "magical:item/" + name}},
              "models", "item", name + ".json")
        write({"model": {"type": "minecraft:model", "model": "magical:item/" + name}}, "items", name + ".json")


if __name__ == "__main__":
    shell()
    slab_item()
    slab_block()
    slab_model()
    charm()
    items()
