"""Draws the Torn Firmament's sky: the broken world overhead, its flaking shards, the seam of light
and the stars. Every texture is drawn on black, because the sky is added onto the dark (the way the
vanilla sun and moon are), so black is see-through and only light shows.

Run from the repository root:  python scripts/firmament_sky.py
"""
import math
import os
import random

from PIL import Image

OUT = os.path.join("src", "main", "resources", "assets", "magical", "textures", "environment")
CRACK = (130, 255, 245)


def clamp(v):
    return max(0, min(255, int(round(v))))


class ValueNoise:
    def __init__(self, seed, size=64):
        r = random.Random(seed)
        self.size = size
        self.grid = [[r.random() for _ in range(size)] for _ in range(size)]

    def at(self, x, y):
        s = self.size
        x0, y0 = int(math.floor(x)), int(math.floor(y))
        fx, fy = x - x0, y - y0
        fx, fy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)
        g = self.grid
        a = g[y0 % s][x0 % s] + (g[y0 % s][(x0 + 1) % s] - g[y0 % s][x0 % s]) * fx
        b = g[(y0 + 1) % s][x0 % s] + (g[(y0 + 1) % s][(x0 + 1) % s] - g[(y0 + 1) % s][x0 % s]) * fx
        return a + (b - a) * fy

    def fbm(self, x, y, octaves=4):
        total, amp, norm = 0.0, 1.0, 0.0
        for i in range(octaves):
            total += self.at(x * 2 ** i, y * 2 ** i) * amp
            norm += amp
            amp *= 0.5
        return total / norm


def planet():
    """The broken world: lit from below by the rift, its night side dark but for glowing cracks,
    and a bite torn out of its rim where the shards came from."""
    size = 256
    img = Image.new("RGB", (size, size), (0, 0, 0))
    land = ValueNoise(11)
    cracks = ValueNoise(12, 32)
    cx = cy = size / 2
    radius = 116
    light = (-0.35, 0.75, 0.55)
    norm = math.sqrt(sum(v * v for v in light))
    light = tuple(v / norm for v in light)
    bite_x, bite_y, bite_r = cx + radius * 0.72, cy - radius * 0.62, 46
    for py in range(size):
        for px in range(size):
            dx, dy = (px - cx) / radius, (py - cy) / radius
            d2 = dx * dx + dy * dy
            if d2 > 1:
                continue
            bite = math.hypot(px - bite_x, py - bite_y) / bite_r
            if bite < 1 + 0.18 * (land.at(px / 9.0, py / 9.0) - 0.5):
                continue
            dz = math.sqrt(1 - d2)
            lit = max(0.0, dx * light[0] + dy * light[1] + dz * light[2])
            terrain = land.fbm(px / 40.0, py / 40.0)
            base = (70, 80, 120) if terrain < 0.5 else (150, 140, 170)
            rim = 0.25 * (1 - dz) ** 3
            r, g, b = (c * (0.08 + 0.92 * lit ** 1.4) + 120 * rim for c in base)
            crack = abs(cracks.fbm(px / 30.0, py / 30.0, 3) - 0.5)
            if crack < 0.018:
                glow = 1 - crack / 0.018
                r, g, b = (r + (CRACK[0] - r) * glow, g + (CRACK[1] - g) * glow, b + (CRACK[2] - b) * glow)
            img.putpixel((px, py), (clamp(r), clamp(g), clamp(b)))
    # The bite's torn edge glows where the crust broke open.
    for py in range(size):
        for px in range(size):
            if (px - cx) ** 2 + (py - cy) ** 2 > radius * radius:
                continue
            bite = math.hypot(px - bite_x, py - bite_y) / bite_r
            edge = 1 + 0.18 * (land.at(px / 9.0, py / 9.0) - 0.5)
            if edge <= bite < edge + 0.06:
                old = img.getpixel((px, py))
                img.putpixel((px, py), tuple(clamp(o + (c - o) * 0.8) for o, c in zip(old, CRACK)))
    return img


def shards():
    """Four fragments of the broken world, 32 x 32 each, rim-lit, with a glowing broken face."""
    img = Image.new("RGB", (64, 64), (0, 0, 0))
    r = random.Random(13)
    for k in range(4):
        ox, oy = (k % 2) * 32, (k // 2) * 32
        points = []
        n = 6 + r.randrange(3)
        for i in range(n):
            a = i / n * math.tau + r.random() * 0.4
            d = 8 + r.random() * 6
            points.append((16 + math.cos(a) * d, 16 + math.sin(a) * d))
        for py in range(32):
            for px in range(32):
                inside = False
                j = n - 1
                for i in range(n):
                    xi, yi = points[i]
                    xj, yj = points[j]
                    if (yi > py) != (yj > py) and px < (xj - xi) * (py - yi) / (yj - yi) + xi:
                        inside = not inside
                    j = i
                if inside:
                    lit = max(0.15, (px + (32 - py)) / 64)
                    c = (clamp(140 * lit), clamp(130 * lit), clamp(165 * lit))
                    if abs(px - py) < 2:
                        c = CRACK
                    img.putpixel((ox + px, oy + py), c)
    return img


def seam():
    """A crack across the sky: a white-hot core, a cyan glow, and a ragged edge along its length."""
    w, h = 256, 32
    img = Image.new("RGB", (w, h), (0, 0, 0))
    wobble = ValueNoise(14, 32)
    for px in range(w):
        centre = h / 2 + (wobble.fbm(px / 18.0, 0.5, 3) - 0.5) * 10
        width = 1.2 + 2.5 * wobble.fbm(px / 9.0, 3.5, 2)
        fade = min(1.0, px / 24.0, (w - 1 - px) / 24.0)
        for py in range(h):
            d = abs(py - centre)
            core = max(0.0, 1 - d / width)
            glow = math.exp(-d / (width * 2.4))
            r = 255 * core + 70 * glow
            g = 255 * core + 230 * glow
            b = 255 * core + 225 * glow
            img.putpixel((px, py), (clamp(r * fade), clamp(g * fade), clamp(b * fade)))
    return img


def star():
    img = Image.new("RGB", (8, 8), (0, 0, 0))
    for py in range(8):
        for px in range(8):
            d = math.hypot(px - 3.5, py - 3.5)
            v = max(0.0, 1 - d / 3.6) ** 2
            img.putpixel((px, py), (clamp(255 * v), clamp(250 * v), clamp(255 * v)))
    return img


def main():
    os.makedirs(OUT, exist_ok=True)
    planet().save(os.path.join(OUT, "firmament_planet.png"))
    shards().save(os.path.join(OUT, "firmament_shards.png"))
    seam().save(os.path.join(OUT, "firmament_seam.png"))
    star().save(os.path.join(OUT, "firmament_star.png"))
    print("Firmament sky written to " + OUT)


if __name__ == "__main__":
    main()
