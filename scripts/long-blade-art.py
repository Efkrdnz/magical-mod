#!/usr/bin/env python
"""Draws the steel of the Long Cut: textures/entity/swordhand/long_blade.png, 128x128.

The left half is the blade across its width, from the edge on the left to the edge on the right, and repeats down its
length; the next quarter is the guard, the last the grip. All of it is pale grey: the swords in the blade tint it.

    python scripts/long-blade-art.py
"""

import os
import random

from PIL import Image

OUT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "magical", "textures",
                   "entity", "swordhand", "long_blade.png")
SIZE = 128
rng = random.Random(41)


def grey(value, warm=0.0):
    v = max(0, min(255, int(value)))
    return (min(255, int(v + 14 * warm)), v, max(0, min(255, int(v + 6 - 26 * warm))), 255)


def blade(px):
    # Streaks run along the length and meet themselves where the picture repeats.
    streak = [rng.gauss(0.0, 7.0) for _ in range(64)]
    for x in range(64):
        across = abs(x - 31.5) / 31.5
        for y in range(SIZE):
            if across > 0.93:
                base = 250
            elif across > 0.36:
                base = 196 + 26 * (across - 0.36)
            elif across > 0.31:
                base = 120
            else:
                base = 168 - 22 * (1.0 - across / 0.31)
            base += streak[x] * (0.4 if across > 0.93 else 1.0)
            base += 4.0 * ((x * 7 + y * 13) % 5 - 2) * (0.25 if across > 0.36 else 0.5)
            px[x, y] = grey(base)
    # Nicks at the edges.
    for _ in range(26):
        y = rng.randrange(SIZE)
        side = rng.choice((0, 1))
        for i in range(rng.randrange(1, 4)):
            x = i if side == 0 else 63 - i
            px[x, y] = grey(150 + 30 * i)
    # A line of marks down the fuller, one for every sword that can be in it.
    marks = ["..#..", ".#.#.", "#...#", ".###.", "#.#.#", "..#..", "#####"]
    for n in range(8):
        top = n * 16 + 4
        for j in range(7):
            row = marks[(j * 3 + n * 5) % len(marks)]
            for i, cell in enumerate(row):
                if cell == "#":
                    px[29 + i, top + j] = grey(112)
                    if px[29 + i, top + j + 1] != grey(112):
                        px[29 + i, top + j + 1] = grey(196)


def guard(px):
    for x in range(64, 96):
        for y in range(SIZE):
            edge = min(x - 64, 95 - x, y % 32, 31 - y % 32)
            base = 92 + 14 * min(edge, 4) + rng.gauss(0.0, 5.0)
            if edge == 0:
                base = 58
            elif edge == 1:
                base = 176
            px[x, y] = grey(base, 0.5)


def grip(px):
    for x in range(96, 128):
        for y in range(SIZE):
            wrap = (y + (x - 96) // 2) % 16
            base = 74 if wrap > 2 else 34
            base += 10 * (1.0 - abs(x - 111.5) / 16.0) + rng.gauss(0.0, 4.0)
            px[x, y] = grey(base, 1.0)


def main():
    image = Image.new("RGBA", (SIZE, SIZE))
    px = image.load()
    blade(px)
    guard(px)
    grip(px)
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    image.save(OUT)


main()
