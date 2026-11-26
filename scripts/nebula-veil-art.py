"""Draws the Nebula Veil's still sprite and writes the files the block needs besides its shader.

In the world the veil is drawn by NebulaVeilRenderer on rendertype_nebula_veil and its block model
is never meshed; the sprite is what the item, the breaking particles and the creative tab show, so
it is a 16x16 still of the same nebula - deep navy, a band of azure and cyan cloud, a few stars, a
pale rim. Run from the repo root:

    python scripts/nebula-veil-art.py

and it rewrites:
    assets/magical/textures/block/nebula_veil.png
    assets/magical/blockstates/nebula_veil.json
    assets/magical/models/block/nebula_veil.json
    assets/magical/items/nebula_veil.json
    data/magical/loot_table/blocks/nebula_veil.json
"""
import json
import math
import os
import random

from PIL import Image

RES = os.path.join("src", "main", "resources")
ASSETS = os.path.join(RES, "assets", "magical")
DATA = os.path.join(RES, "data", "magical")
BLOCK_ID = "nebula_veil"
SIZE = 16

# The shader's palette (rendertype_nebula_veil.fsh), in 8-bit.
NAVY = (2, 6, 26)
INDIGO = (11, 31, 92)
AZURE = (30, 107, 255)
CYAN = (63, 211, 255)
FROST = (199, 242, 255)


def lerp(a, b, t):
    t = max(0.0, min(1.0, t))
    return tuple(round(x + (y - x) * t) for x, y in zip(a, b))


def value_noise(rng, cells):
    """A tiling value-noise field over the sprite, `cells` lattice cells a side."""
    lattice = [[rng.random() for _ in range(cells)] for _ in range(cells)]

    def sample(x, y):
        fx, fy = x * cells / SIZE, y * cells / SIZE
        ix, iy = int(math.floor(fx)), int(math.floor(fy))
        tx, ty = fx - ix, fy - iy
        tx, ty = tx * tx * (3 - 2 * tx), ty * ty * (3 - 2 * ty)
        a = lattice[iy % cells][ix % cells]
        b = lattice[iy % cells][(ix + 1) % cells]
        c = lattice[(iy + 1) % cells][ix % cells]
        d = lattice[(iy + 1) % cells][(ix + 1) % cells]
        return (a + (b - a) * tx) + ((c + (d - c) * tx) - (a + (b - a) * tx)) * ty

    return sample


def draw():
    rng = random.Random(BLOCK_ID)
    coarse = value_noise(rng, 4)
    fine = value_noise(rng, 8)
    img = Image.new("RGBA", (SIZE, SIZE))
    for y in range(SIZE):
        for x in range(SIZE):
            # A diagonal band of cloud, broken up by the noise, over a navy-to-indigo field.
            band = 1.0 - abs((x + y) / (2 * SIZE - 2) - 0.5) * 2.4
            density = 0.55 * coarse(x, y) + 0.45 * fine(x, y) + 0.35 * band - 0.35
            colour = lerp(NAVY, INDIGO, coarse(x + 5, y + 3) * 1.4)
            colour = lerp(colour, AZURE, (density - 0.15) * 2.2)
            colour = lerp(colour, CYAN, (density - 0.45) * 3.0)
            img.putpixel((x, y), colour + (255,))
    for _ in range(7):
        x, y = rng.randrange(1, SIZE - 1), rng.randrange(1, SIZE - 1)
        img.putpixel((x, y), FROST + (255,))
    # The rim the shader lights along an open edge, one pixel in.
    for i in range(SIZE):
        for x, y in ((i, 0), (i, SIZE - 1), (0, i), (SIZE - 1, i)):
            r, g, b, _ = img.getpixel((x, y))
            img.putpixel((x, y), lerp((r, g, b), lerp(CYAN, FROST, 0.5), 0.55) + (255,))
    return img


def write_json(path, value):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as out:
        json.dump(value, out, indent=2)
        out.write("\n")


def main():
    texture = os.path.join(ASSETS, "textures", "block", BLOCK_ID + ".png")
    os.makedirs(os.path.dirname(texture), exist_ok=True)
    draw().save(texture)
    full = "magical:" + BLOCK_ID
    write_json(os.path.join(ASSETS, "blockstates", BLOCK_ID + ".json"),
               {"variants": {"": {"model": "magical:block/" + BLOCK_ID}}})
    write_json(os.path.join(ASSETS, "models", "block", BLOCK_ID + ".json"),
               {"parent": "minecraft:block/cube_all", "textures": {"all": "magical:block/" + BLOCK_ID}})
    write_json(os.path.join(ASSETS, "items", BLOCK_ID + ".json"),
               {"model": {"type": "minecraft:model", "model": "magical:block/" + BLOCK_ID}})
    write_json(os.path.join(DATA, "loot_table", "blocks", BLOCK_ID + ".json"), {
        "type": "minecraft:block",
        "pools": [{
            "rolls": 1,
            "bonus_rolls": 0,
            "entries": [{"type": "minecraft:item", "name": full}],
            "conditions": [{"condition": "minecraft:survives_explosion"}],
        }],
        "random_sequence": "magical:blocks/" + BLOCK_ID,
    })
    print("wrote", texture)


if __name__ == "__main__":
    main()
