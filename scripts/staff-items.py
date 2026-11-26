"""Staff item sprites (16x16, vanilla-style pixel art), models, item definitions and recipes.

A staff is a rod held like a vanilla tool, its shaft and collar in its tier's material and an
amethyst crystal at its head. Five tiers (StaffTier): wooden, iron, golden, diamond, netherite.

  textures/item/<tier>_staff.png       the sprite
  models/item/<tier>_staff.json        item/handheld over it
  items/<tier>_staff.json              the plain item definition
  data/magical/recipe/<tier>_staff.json  a shaped recipe (amethyst over the material over a stick);
                                       netherite is the vanilla smithing upgrade of the diamond staff

Run from the repository root: python scripts/staff-items.py
"""

import json
import os

from PIL import Image

RES = os.path.join("src", "main", "resources")
ASSETS = os.path.join(RES, "assets", "magical")
TEXTURES = os.path.join(ASSETS, "textures", "item")
MODELS = os.path.join(ASSETS, "models", "item")
ITEMS = os.path.join(ASSETS, "items")
RECIPES = os.path.join(RES, "data", "magical", "recipe")

#   a crystal edge   A crystal face   W crystal glint
#   c collar shade   C collar light   s shaft shade   S shaft light   e end cap
STAFF = [
    "................",
    "............aW..",
    "...........aAWa.",
    "...........aAAa.",
    "............aa..",
    "..........cC....",
    ".........cCc....",
    "........Ss......",
    ".......Ss.......",
    "......Ss........",
    ".....Ss.........",
    "....Ss..........",
    "...Ss...........",
    "..Ss............",
    ".ee.............",
    "................",
]

CRYSTAL = {
    "a": (112, 64, 168, 255),
    "A": (168, 118, 230, 255),
    "W": (236, 216, 255, 255),
}

# Per tier: shaft shade, shaft light, collar shade, collar light, end cap.
TIERS = {
    "wooden": ((104, 78, 44), (160, 126, 76), (74, 54, 30), (128, 98, 58), (74, 54, 30)),
    "iron": ((118, 118, 122), (196, 196, 200), (84, 84, 90), (226, 226, 230), (84, 84, 90)),
    "golden": ((176, 124, 24), (248, 212, 78), (140, 92, 14), (255, 240, 150), (140, 92, 14)),
    "diamond": ((34, 132, 140), (104, 222, 214), (22, 96, 104), (178, 250, 244), (22, 96, 104)),
    "netherite": ((46, 40, 42), (88, 80, 82), (34, 28, 30), (122, 110, 112), (34, 28, 30)),
}

MATERIALS = {
    "wooden": "#minecraft:planks",
    "iron": "minecraft:iron_ingot",
    "golden": "minecraft:gold_ingot",
    "diamond": "minecraft:diamond",
}


def sprite(tier):
    shaft_dark, shaft_light, collar_dark, collar_light, cap = TIERS[tier]
    palette = dict(CRYSTAL)
    palette.update({
        "s": shaft_dark + (255,),
        "S": shaft_light + (255,),
        "c": collar_dark + (255,),
        "C": collar_light + (255,),
        "e": cap + (255,),
    })
    image = Image.new("RGBA", (16, 16))
    for y, row in enumerate(STAFF):
        for x, ch in enumerate(row):
            if ch in palette:
                image.putpixel((x, y), palette[ch])
    return image


def write_json(path, data):
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, indent=2)
        f.write("\n")
    print("wrote", path)


if __name__ == "__main__":
    for folder in (TEXTURES, MODELS, ITEMS, RECIPES):
        os.makedirs(folder, exist_ok=True)
    for tier in TIERS:
        name = tier + "_staff"
        path = os.path.join(TEXTURES, name + ".png")
        sprite(tier).save(path)
        print("wrote", path)
        write_json(os.path.join(MODELS, name + ".json"),
                   {"parent": "minecraft:item/handheld", "textures": {"layer0": "magical:item/" + name}})
        write_json(os.path.join(ITEMS, name + ".json"),
                   {"model": {"type": "minecraft:model", "model": "magical:item/" + name}})
        if tier in MATERIALS:
            write_json(os.path.join(RECIPES, name + ".json"), {
                "type": "minecraft:crafting_shaped",
                "category": "equipment",
                "key": {"A": "minecraft:amethyst_shard", "M": MATERIALS[tier], "S": "minecraft:stick"},
                "pattern": ["  A", " M ", "S  "],
                "result": {"count": 1, "id": "magical:" + name},
            })
        else:
            write_json(os.path.join(RECIPES, name + "_smithing.json"), {
                "type": "minecraft:smithing_transform",
                "addition": "minecraft:netherite_ingot",
                "base": "magical:diamond_staff",
                "result": {"count": 1, "id": "magical:" + name},
                "template": "minecraft:netherite_upgrade_smithing_template",
            })
