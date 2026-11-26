"""Draws First Clay, the block Before turns the world into, and writes the files the block needs.

First Clay is what a block is once nothing has named it: pale, faintly warm grey and smooth, with
hairline seams where names used to be. The sprite is nearly flat - a whisper of grain so it is not a
paint swatch - and two short seams wander across it, each a one-pixel line a shade darker with a lit
pixel under it, the way a crack in glaze does, half erased and never reaching an edge. A seam that
crossed the tile drew a ruled grid across every floor, so they stop short, and the blockstate turns
each block at random so no two neighbours line up. Run from the repo root:

    python scripts/first-clay-art.py

and it rewrites:
    assets/magical/textures/block/first_clay.png
    assets/magical/blockstates/first_clay.json
    assets/magical/models/block/first_clay.json
    assets/magical/items/first_clay.json

It writes no loot table on purpose: First Clay is placed matter and drops nothing.
"""
import json
import os
import random

from PIL import Image

RES = os.path.join("src", "main", "resources")
ASSETS = os.path.join(RES, "assets", "magical")
BLOCK_ID = "first_clay"
SIZE = 16

# Ash white, #E0DFDB, the colour Before is drawn in; the clay sits a little under it so the dome reads.
BASE = (214, 211, 204)
SEAM = (199, 196, 189)
LIP = (222, 220, 214)


def clamp(v):
    return max(0, min(255, round(v)))


def seam(rng, pixels, x, y, length):
    """A short wandering crack, a shade darker with a lit pixel under it, never reaching an edge."""
    dx, dy = rng.choice(((1, 0), (0, 1), (1, 1), (1, -1)))
    for _ in range(length):
        if not (1 <= x <= SIZE - 2 and 1 <= y <= SIZE - 2):
            return
        if rng.random() > 0.2:
            pixels[x, y] = SEAM + (255,)
            if y + 1 <= SIZE - 1:
                pixels[x, y + 1] = LIP + (255,)
        if rng.random() < 0.4:
            x += dx if dy == 0 else rng.choice((0, 1))
            y += dy if dx == 0 else rng.choice((0, dy))
        else:
            x += dx
            y += dy


def draw():
    rng = random.Random(0xC1A7)
    image = Image.new("RGBA", (SIZE, SIZE))
    pixels = image.load()
    for y in range(SIZE):
        for x in range(SIZE):
            grain = 1.0 + (rng.random() - 0.5) * 0.035
            # the faintest warm drift across the face, so it is not a flat swatch
            drift = 1.0 + 0.012 * ((x + y) / (2 * SIZE) - 0.5)
            r, g, b = BASE
            pixels[x, y] = (clamp(r * grain * drift), clamp(g * grain * drift), clamp(b * grain * drift * 0.995), 255)
    seam(rng, pixels, 3, 4, 7)
    seam(rng, pixels, 9, 10, 5)
    return image


def write_json(path, value):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as out:
        json.dump(value, out, indent=2)
        out.write("\n")


def main():
    texture = os.path.join(ASSETS, "textures", "block", BLOCK_ID + ".png")
    os.makedirs(os.path.dirname(texture), exist_ok=True)
    draw().save(texture)
    # Every turn of the cube, picked at random per block, so no seam lines up with its neighbour's.
    turns = [{"model": "magical:block/" + BLOCK_ID, **({"x": x} if x else {}), **({"y": y} if y else {})}
             for x in (0, 90, 180, 270) for y in (0, 90, 180, 270)]
    write_json(os.path.join(ASSETS, "blockstates", BLOCK_ID + ".json"), {"variants": {"": turns}})
    write_json(os.path.join(ASSETS, "models", "block", BLOCK_ID + ".json"),
               {"parent": "minecraft:block/cube_all", "textures": {"all": "magical:block/" + BLOCK_ID}})
    write_json(os.path.join(ASSETS, "items", BLOCK_ID + ".json"),
               {"model": {"type": "minecraft:model", "model": "magical:block/" + BLOCK_ID}})
    print("wrote", texture)


if __name__ == "__main__":
    main()
