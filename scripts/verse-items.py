"""Verse item sprites (16x16, vanilla-style pixel art), their models and the item definition.

A found verse is a small stone tablet with a glyph carved into its face; the glyph says the verse's
type and is inked in that type's colour (VerseType.color()). One tablet per type, and a blank one
for a stack whose verse is unknown. The item definition selects among them by the client property
magical:verse_type.

  textures/item/verse_<type>.png   eight tablets and verse_blank.png
  models/item/verse_<type>.json    item/generated over each
  items/verse.json                 minecraft:select on magical:verse_type, falling back to the blank

Run from the repository root: python scripts/verse-items.py
"""

import json
import os

from PIL import Image

ASSETS = os.path.join("src", "main", "resources", "assets", "magical")
TEXTURES = os.path.join(ASSETS, "textures", "item")
MODELS = os.path.join(ASSETS, "models", "item")
ITEMS = os.path.join(ASSETS, "items")

# The tablet: a rounded-top slab, lit from the upper left as vanilla items are.
#   o outline   h highlight   s face   d face shade   b bottom edge
TABLET = [
    "................",
    ".....oooooo.....",
    "....ohhhhhso....",
    "...ohhsssssdo...",
    "...ohssssssdo...",
    "...ohssssssdo...",
    "...ohssssssdo...",
    "...ohssssssdo...",
    "...ohssssssdo...",
    "...ohssssssdo...",
    "...ohssssssdo...",
    "...ohssssssdo...",
    "...ohsssssddo...",
    "...obbbbbbbbo...",
    "....oooooooo....",
    "................",
]

STONE = {
    "o": (40, 38, 44, 255),
    "h": (168, 166, 160, 255),
    "s": (128, 126, 122, 255),
    "d": (98, 96, 94, 255),
    "b": (72, 70, 70, 255),
}

# The glyphs, 6x6, carved at x 5..10, y 4..9 of the tablet face. '#' is a carved stroke.
GLYPHS = {
    "projectile": [  # a bolt in flight, up and to the right
        "....##",
        "...###",
        "..###.",
        ".###..",
        "##....",
        "#.....",
    ],
    "static": [  # a mark that stays: a ring round a point
        ".####.",
        "#....#",
        "#.##.#",
        "#.##.#",
        "#....#",
        ".####.",
    ],
    "modifier": [  # what changes the next: a plus
        "..##..",
        "..##..",
        "######",
        "######",
        "..##..",
        "..##..",
    ],
    "multicast": [  # many from one: a fan of three
        "#.##.#",
        "#.##.#",
        ".#..#.",
        "..##..",
        "..##..",
        "..##..",
    ],
    "material": [  # matter: a stacked block
        "######",
        "#..#.#",
        "######",
        "#.#..#",
        "######",
        "......",
    ],
    "control": [  # the order of the deck: a turning arrow
        ".###..",
        "#...#.",
        "#...##",
        "#..###",
        "#.....",
        ".####.",
    ],
    "utility": [  # a means: a key
        ".##...",
        "#..#..",
        ".##...",
        "..#...",
        "..###.",
        "..#.#.",
    ],
    "passive": [  # what is always on: an open eye
        "......",
        ".####.",
        "#.##.#",
        "#.##.#",
        ".####.",
        "......",
    ],
}

# VerseType.color(), mirrored here; the carving is inked in it.
COLORS = {
    "projectile": 0x5FD4FF,
    "static": 0x7FE0A8,
    "modifier": 0xF7D774,
    "multicast": 0xB48AFF,
    "material": 0xC8A878,
    "control": 0xFF9E6B,
    "utility": 0x9FE7E7,
    "passive": 0xD0D0D0,
}

GLYPH_X = 5
GLYPH_Y = 4


def rgb(color):
    return (color >> 16) & 0xFF, (color >> 8) & 0xFF, color & 0xFF


def shade(c, f):
    return tuple(max(0, min(255, round(v * f))) for v in c)


def tablet():
    image = Image.new("RGBA", (16, 16))
    for y, row in enumerate(TABLET):
        for x, ch in enumerate(row):
            if ch in STONE:
                image.putpixel((x, y), STONE[ch])
    return image


def glyph_at(glyph, gx, gy):
    if 0 <= gy < len(glyph) and 0 <= gx < len(glyph[gy]):
        return glyph[gy][gx] == "#"
    return False


def carve(image, glyph, color):
    """A carved stroke is the ink; the face just below and right of it is the cut's shadow."""
    ink = rgb(color)
    deep = shade(ink, 0.55)
    for gy, row in enumerate(glyph):
        for gx, ch in enumerate(row):
            if ch != "#":
                continue
            x, y = GLYPH_X + gx, GLYPH_Y + gy
            image.putpixel((x, y), ink + (255,))
            if not glyph_at(glyph, gx + 1, gy + 1) and x + 1 <= 10 and y + 1 <= 11:
                image.putpixel((x + 1, y + 1), deep + (255,))


def write_json(path, data):
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, indent=2)
        f.write("\n")
    print("wrote", path)


def write_model(name):
    write_json(os.path.join(MODELS, name + ".json"),
               {"parent": "minecraft:item/generated", "textures": {"layer0": "magical:item/" + name}})


if __name__ == "__main__":
    for folder in (TEXTURES, MODELS, ITEMS):
        os.makedirs(folder, exist_ok=True)

    blank = tablet()
    blank.save(os.path.join(TEXTURES, "verse_blank.png"))
    print("wrote", os.path.join(TEXTURES, "verse_blank.png"))
    write_model("verse_blank")

    cases = []
    for kind, glyph in GLYPHS.items():
        image = tablet()
        carve(image, glyph, COLORS[kind])
        name = "verse_" + kind
        image.save(os.path.join(TEXTURES, name + ".png"))
        print("wrote", os.path.join(TEXTURES, name + ".png"))
        write_model(name)
        cases.append({"when": kind, "model": {"type": "minecraft:model", "model": "magical:item/" + name}})

    write_json(os.path.join(ITEMS, "verse.json"), {
        "model": {
            "type": "minecraft:select",
            "property": "magical:verse_type",
            "cases": cases,
            "fallback": {"type": "minecraft:model", "model": "magical:item/verse_blank"},
        }
    })
