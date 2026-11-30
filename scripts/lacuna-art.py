"""Art for the Lacuna's globe.

The floor is 128 pixels a side, eight times a vanilla block's texture, because the eye that walks
on it is shrunk to an eighth: each of its texels is the size of a vanilla texel to that eye, and
the giveaway the first capture found (the ground's pixels eight times too big) is gone.

Run from the repository root: python scripts/lacuna-art.py
"""
import random
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
TEXTURES = ROOT / "src/main/resources/assets/magical/textures/block"
SIZE = 128
TILE = 16


def clamp(v):
    return max(0, min(255, int(v)))


def floor():
    rng = random.Random(1123)
    img = Image.new("RGBA", (SIZE, SIZE))
    px = img.load()
    # Each 16-pixel tile is a slab of night stone, a little lighter or darker than its neighbours.
    tone = {(tx, ty): rng.uniform(-10, 10) for tx in range(SIZE // TILE) for ty in range(SIZE // TILE)}
    for y in range(SIZE):
        for x in range(SIZE):
            tx, ty = x // TILE, y // TILE
            lx, ly = x % TILE, y % TILE
            base = tone[(tx, ty)] + rng.uniform(-7, 7)
            r, g, b = 34 + base, 30 + base, 52 + base * 1.2
            # Bevel: the top and left edges of a slab catch light, the bottom and right are in shade.
            if lx == 0 or ly == 0:
                r, g, b = r + 14, g + 14, b + 18
            elif lx == TILE - 1 or ly == TILE - 1:
                r, g, b = r - 14, g - 14, b - 12
            px[x, y] = (clamp(r), clamp(g), clamp(b), 255)
    # Seams of faint violet light run along some joints, never all of them.
    for t in range(SIZE // TILE):
        if rng.random() < 0.5:
            y = t * TILE
            for x in range(SIZE):
                if rng.random() < 0.85:
                    r, g, b, _ = px[x, y]
                    px[x, y] = (clamp(r + 50), clamp(g + 30), clamp(b + 80), 255)
        if rng.random() < 0.5:
            x = t * TILE
            for y in range(SIZE):
                if rng.random() < 0.85:
                    r, g, b, _ = px[x, y]
                    px[x, y] = (clamp(r + 50), clamp(g + 30), clamp(b + 80), 255)
    # A few specks of light, like dust that has caught a star.
    for _ in range(60):
        x, y = rng.randrange(SIZE), rng.randrange(SIZE)
        px[x, y] = (200, 190, 255, 255)
    img.save(TEXTURES / "lacuna_floor.png")


if __name__ == "__main__":
    floor()
