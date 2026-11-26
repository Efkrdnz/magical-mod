"""Draws Floor 1's blocks (the Torn Firmament) and writes every file a block needs.

Run from the repository root:  python scripts/firmament_blocks.py [--sheet out.png]
then:                           python scripts/decor-blocks.py
The decor script owns the shared mining tag files: it rewrites them from scratch and reads TOOLS
from this file, so its run is the one that tags the Firmament's blocks.
"""
import json
import math
import os
import random
import sys
import zlib

from PIL import Image

RES = os.path.join("src", "main", "resources")
ASSETS = os.path.join(RES, "assets", "magical")
DATA = os.path.join(RES, "data")
TEXTURES = os.path.join(ASSETS, "textures", "block", "firmament")
LANG = os.path.join(ASSETS, "lang", "en_us.json")

STONE = (118, 116, 128)
CRUST = (104, 88, 112)
VEIN = (120, 245, 240)
VEIN_DEEP = (150, 120, 255)
MOSS = (70, 104, 150)
CRYSTAL = (190, 140, 255)
LIGHT = (150, 250, 245)
WATER = (90, 190, 255)
FROND = (230, 120, 220)


def rng(name):
    return random.Random(zlib.crc32(name.encode()))


def clamp(v):
    return max(0, min(255, int(round(v))))


def shade(c, f):
    return tuple(clamp(v * f) for v in c)


def mix(a, b, t):
    return tuple(clamp(a[i] + (b[i] - a[i]) * t) for i in range(3))


def canvas(c, size=(16, 16)):
    return Image.new("RGBA", size, tuple(c) + (255,))


def clear(size=(16, 16)):
    return Image.new("RGBA", size, (0, 0, 0, 0))


def put(img, x, y, c, a=255):
    w, h = img.size
    img.putpixel((x % w, y % h), tuple(c) + (a,))


def speckle(base, r, spread=0.1):
    img = canvas(base)
    for y in range(16):
        for x in range(16):
            put(img, x, y, shade(base, 1 + (r.random() - 0.5) * 2 * spread))
    return img


def wander(img, r, colour, halo, length=22, start=None, a=255):
    """A one-pixel vein that wanders across the tile, with a dim halo either side."""
    x, y = start if start else (r.randrange(16), r.randrange(16))
    dx, dy = r.choice([(1, 0), (0, 1), (1, 1), (1, -1)])
    for _ in range(length):
        for hx, hy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            px, py = (x + hx) % 16, (y + hy) % 16
            old = img.getpixel((px, py))
            if old[:3] != tuple(colour):
                put(img, px, py, mix(old[:3], halo, 0.45), old[3])
        put(img, x, y, colour, a)
        if r.random() < 0.35:
            dx, dy = r.choice([(1, 0), (0, 1), (1, 1), (1, -1), (-1, 1)])
        x, y = x + dx, y + dy


# ------------------------------------------------------------------------------------ painters

def veined_stone(r):
    img = speckle(STONE, r, 0.09)
    for _ in range(2):
        wander(img, r, VEIN, (60, 140, 150))
    return {"": img}


def veined_deepslate(r):
    img = speckle((62, 60, 72), r, 0.1)
    for y in range(0, 16, 4):
        for x in range(16):
            if r.random() < 0.5:
                put(img, x, y, (50, 48, 58))
    for _ in range(2):
        wander(img, r, VEIN_DEEP, (80, 60, 140))
    return {"": img}


def torn_crust(r):
    img = speckle(CRUST, r, 0.1)
    for _ in range(3):
        x, y = r.randrange(16), r.randrange(16)
        for _ in range(9):
            put(img, x, y, shade(CRUST, 0.55))
            put(img, x + 1, y, shade(CRUST, 1.25))
            x, y = x + r.choice((-1, 0, 1)), y + 1
    return {"": img}


def seam_stone(r):
    img = speckle(shade(STONE, 0.92), r, 0.08)
    for col in (r.randrange(3, 7), r.randrange(9, 14)):
        x = col
        for y in range(16):
            put(img, x, y, shade(STONE, 0.5))
            put(img, x + 1, y, shade(STONE, 1.12))
            if r.random() < 0.3:
                x += r.choice((-1, 1))
    return {"": img}


def rift_crystal(r):
    img = clear()
    for y in range(16):
        for x in range(16):
            t = ((x + y) % 8) / 8.0
            c = mix(CRYSTAL, (140, 230, 255), t * 0.6)
            put(img, x, y, shade(c, 0.85 + r.random() * 0.3), 190)
    for i in range(16):
        put(img, i, i, (250, 235, 255), 230)
        put(img, (i + 8) % 16, i, (230, 210, 255), 215)
    for x in range(16):
        put(img, x, 0, (240, 225, 255), 235)
        put(img, 0, x, (240, 225, 255), 235)
    return {"": img}


def starmoss(r):
    top = canvas(MOSS)
    for y in range(16):
        for x in range(16):
            put(top, x, y, shade(mix(MOSS, (90, 80, 160), r.random() * 0.4), 0.85 + r.random() * 0.3))
    for _ in range(7):
        x, y = r.randrange(16), r.randrange(16)
        put(top, x, y, (230, 250, 255))
        if r.random() < 0.5:
            put(top, x + 1, y, (150, 200, 240))
    side = canvas((221, 223, 215))
    for y in range(16):
        for x in range(16):
            put(side, x, y, shade((221, 223, 215), 0.9 + r.random() * 0.15))
    for x in range(16):
        depth = 3 + r.randrange(3)
        for y in range(depth):
            put(side, x, y, top.getpixel((x, y))[:3])
    return {"_top": top, "_side": side}


def rift_light(r, frames=16):
    sheet = canvas(LIGHT, (16, 16 * frames))
    seeds = [(r.random() * 16, r.random() * 16, r.random() * math.tau) for _ in range(5)]
    for f in range(frames):
        phase = f / frames * math.tau
        for y in range(16):
            for x in range(16):
                v = 0.0
                for sx, sy, sp in seeds:
                    v += math.sin((x - sx) * 0.7 + phase + sp) * math.cos((y - sy) * 0.6 - phase + sp)
                v = 0.5 + v / 10.0
                c = mix((70, 200, 220), (240, 255, 255), max(0, min(1, v)))
                put(sheet, x, f * 16 + y, c)
    return {"": sheet}


def upfall(r, frames=32):
    sheet = clear((16, 16 * frames))
    streaks = [(r.randrange(16), r.randrange(32), 3 + r.randrange(6)) for _ in range(14)]
    for f in range(frames):
        for y in range(16):
            for x in range(16):
                ripple = 0.5 + 0.5 * math.sin(x * 0.9 + (y + f) * 0.4)
                put(sheet, x, f * 16 + y, shade(mix(WATER, (60, 120, 230), ripple * 0.5), 0.95), 150)
        for sx, sy, length in streaks:
            # Streaks climb: each frame moves them one pixel up.
            for k in range(length):
                y = (sy - f - k) % 32
                if y < 16:
                    put(sheet, sx, f * 16 + y, mix(WATER, (235, 250, 255), 1 - k / length), 210)
    return {"": sheet}


def glimmer_grass(r):
    img = clear()
    for _ in range(7):
        x = r.randrange(2, 14)
        h = r.randrange(6, 13)
        for k in range(h):
            y = 15 - k
            put(img, x, y, mix((60, 110, 160), (140, 200, 240), k / h))
            if r.random() < 0.15:
                x = max(1, min(14, x + r.choice((-1, 1))))
        put(img, x, 15 - h, (230, 255, 255))
    return {"": img}


def frond(r):
    lower = clear()
    upper = clear()
    stems = [r.randrange(5, 11) for _ in range(3)]
    for x0 in stems:
        x = x0
        for y in range(15, -1, -1):
            put(lower, x, y, mix((60, 80, 120), (140, 100, 170), (15 - y) / 15))
            if r.random() < 0.2:
                x = max(2, min(13, x + r.choice((-1, 1))))
        for y in range(15, 3, -1):
            put(upper, x, y, (150, 100, 180))
            if r.random() < 0.25:
                x = max(2, min(13, x + r.choice((-1, 1))))
        for dx, dy in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)):
            put(upper, x + dx, 3 + dy, FROND if (dx, dy) != (0, 0) else (255, 220, 255))
    return {"_bottom": lower, "_top": upper}


def crystal_shrub(r):
    img = clear()
    for x0, h in ((4, 7), (8, 11), (11, 6)):
        for k in range(h):
            w = 1 if k > h - 3 else 2
            for dx in range(w):
                put(img, x0 + dx, 15 - k, mix(CRYSTAL, (200, 240, 255), k / h))
        put(img, x0, 15 - h, (250, 240, 255))
    return {"": img}


def veil_vine(r):
    img = clear()
    for x0 in (6, 9):
        x = x0
        for y in range(16):
            put(img, x, y, (80, 150, 150))
            if y % 5 == r.randrange(5):
                put(img, x, y, (170, 255, 240))
                put(img, x + 1, y, (120, 220, 210))
    return {"": img}


# ------------------------------------------------------------------------------------ catalogue

# (id, name, shape, tool, painter)
BLOCKS = [
    ("starmoss", "Starmoss", "turf", "hoe", starmoss),
    ("rift_veined_stone", "Rift-Veined Stone", "cube", "pickaxe", veined_stone),
    ("rift_veined_deepslate", "Rift-Veined Deepslate", "cube", "pickaxe", veined_deepslate),
    ("torn_crust", "Torn Crust", "cube", "pickaxe", torn_crust),
    ("seam_stone", "Seam Stone", "cube", "pickaxe", seam_stone),
    ("rift_crystal", "Rift Crystal", "crystal", "pickaxe", rift_crystal),
    ("rift_light", "Rift Light", "light", None, rift_light),
    ("upfall", "Upfall", "upfall", None, upfall),
    ("glimmer_grass", "Glimmer Grass", "cross", None, glimmer_grass),
    ("lumen_frond", "Lumen Frond", "double", None, frond),
    ("crystal_shrub", "Crystal Shrub", "cross", None, crystal_shrub),
    ("veil_vine", "Veil Vine", "cross", None, veil_vine),
]
TOOLS = {block_id: tool for block_id, _name, _shape, tool, _paint in BLOCKS}
NO_LOOT = {"rift_light", "upfall"}
SHEARS = {"glimmer_grass", "lumen_frond", "crystal_shrub", "veil_vine"}
ANIMATED = {"rift_light": 3, "upfall": 1}


def write_json(path, value):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as out:
        json.dump(value, out, indent=2)
        out.write("\n")


def tex(block_id, suffix=""):
    return "magical:block/firmament/" + block_id + suffix


def model_path(name):
    return os.path.join(ASSETS, "models", "block", name + ".json")


def write_models(block_id, shape):
    full = "magical:block/" + block_id
    if shape == "turf":
        write_json(model_path(block_id), {"parent": "minecraft:block/cube_bottom_top", "textures": {
            "top": tex(block_id, "_top"), "side": tex(block_id, "_side"), "bottom": "minecraft:block/calcite"}})
        return {"variants": {"": {"model": full}}}
    if shape == "cross":
        write_json(model_path(block_id), {"parent": "minecraft:block/cross", "textures": {"cross": tex(block_id)},
                                          "render_type": "minecraft:cutout"})
        return {"variants": {"": {"model": full}}}
    if shape == "double":
        for half in ("_bottom", "_top"):
            write_json(model_path(block_id + half), {"parent": "minecraft:block/cross",
                                                     "textures": {"cross": tex(block_id, half)},
                                                     "render_type": "minecraft:cutout"})
        return {"variants": {"half=lower": {"model": full + "_bottom"}, "half=upper": {"model": full + "_top"}}}
    model = {"parent": "minecraft:block/cube_all", "textures": {"all": tex(block_id)}}
    if shape in ("crystal", "upfall"):
        model["render_type"] = "minecraft:translucent"
    write_json(model_path(block_id), model)
    return {"variants": {"": {"model": full}}}


def write_item(block_id, shape):
    if shape in ("cross", "double"):
        layer = tex(block_id, "_top" if shape == "double" else "")
        write_json(os.path.join(ASSETS, "models", "item", block_id + ".json"),
                   {"parent": "minecraft:item/generated", "textures": {"layer0": layer}})
        model = "magical:item/" + block_id
    else:
        model = "magical:block/" + block_id
    write_json(os.path.join(ASSETS, "items", block_id + ".json"), {"model": {"type": "minecraft:model", "model": model}})


def write_loot(block_id):
    if block_id in NO_LOOT:
        return
    pool = {"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:item", "name": "magical:" + block_id}],
            "conditions": [{"condition": "minecraft:survives_explosion"}]}
    if block_id in SHEARS:
        pool["conditions"] = [{"condition": "minecraft:match_tool", "predicate": {"items": "minecraft:shears"}}]
        if block_id == "lumen_frond":
            pool["conditions"].append({"condition": "minecraft:block_state_property", "block": "magical:" + block_id,
                                       "properties": {"half": "lower"}})
    write_json(os.path.join(DATA, "magical", "loot_table", "blocks", block_id + ".json"),
               {"type": "minecraft:block", "pools": [pool], "random_sequence": "magical:blocks/" + block_id})


def contact_sheet(sprites, columns, path):
    rows = (len(sprites) + columns - 1) // columns
    sheet = Image.new("RGBA", (columns * 68 - 4, rows * 68 - 4), (30, 30, 34, 255))
    for i, img in enumerate(sprites):
        sheet.alpha_composite(img.crop((0, 0, 16, 16)).resize((64, 64), Image.NEAREST), ((i % columns) * 68, (i // columns) * 68))
    sheet.save(path)


def write_names(names):
    """Rewrites our keys in place in en_us.json, after the armoury's, the way decor-blocks.py does."""
    with open(LANG, encoding="utf-8", newline="") as source:
        lines = source.read().split("\n")
    keys = {'"' + key + '"' for key in names}
    kept = [line for line in lines if line.strip().split(":", 1)[0] not in keys]
    anchor = next(i for i, line in enumerate(kept) if line.strip().startswith('"itemGroup.magical.armoury"'))
    kept[anchor + 1:anchor + 1] = ["  " + json.dumps(k) + ": " + json.dumps(v) + "," for k, v in names.items()]
    with open(LANG, "w", encoding="utf-8", newline="") as out:
        out.write("\n".join(kept))
    json.loads("\n".join(kept))


def main():
    sheet_path = sys.argv[sys.argv.index("--sheet") + 1] if "--sheet" in sys.argv else None
    os.makedirs(TEXTURES, exist_ok=True)
    names = {"itemGroup.magical.torn_firmament": "The Torn Firmament"}
    sprites = []
    for block_id, name, shape, _tool, paint in BLOCKS:
        for suffix, img in paint(rng(block_id)).items():
            path = os.path.join(TEXTURES, block_id + suffix + ".png")
            img.save(path)
            sprites.append(img)
            if block_id in ANIMATED:
                write_json(path + ".mcmeta", {"animation": {"frametime": ANIMATED[block_id], "interpolate": True}})
        write_json(os.path.join(ASSETS, "blockstates", block_id + ".json"), write_models(block_id, shape))
        write_item(block_id, shape)
        write_loot(block_id)
        names["block.magical." + block_id] = name
    write_json(os.path.join(DATA, "minecraft", "tags", "block", "climbable.json"),
               {"replace": False, "values": ["magical:veil_vine"]})
    write_names(names)
    if sheet_path:
        contact_sheet(sprites, 7, sheet_path)
    print(f"{len(BLOCKS)} Firmament blocks written; now run scripts/decor-blocks.py for the mining tags")


if __name__ == "__main__":
    main()
