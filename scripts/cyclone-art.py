"""Draws the Cyclone's wind: one 64x32 sheet of greyscale pixel-art streaks on transparency.

Like the other apex sprites it is white-to-grey with alpha and nothing else, because the renderer
tints it - grey when the storm is calm, the element's colour when it is fed, darker with every stack.
Three bands, top to bottom, which the renderer picks by v:

    rows  0-15  band   dense streaks for the turning sections of the funnel's wall
    rows 16-23  wisp   thin broken streaks for the looser outer wisps
    rows 24-31  shelf  a soft flat smear for the slabs of the crown shelf

Streaks run along u, so a cube turning round the axis reads as wind going round. Seeded, so a rerun
writes the same file. Run from the repo root:

    python scripts/cyclone-art.py

and it rewrites assets/magical/textures/entity/apex/cyclone_streak.png.
"""
import os
import random

from PIL import Image

OUT = os.path.join("src", "main", "resources", "assets", "magical", "textures", "entity", "apex", "cyclone_streak.png")
W, H = 64, 32


def streaks(img, top, rows, count, alpha, length, gap, seed):
    rnd = random.Random(seed)
    for _ in range(count):
        y = top + rnd.randrange(rows)
        x0 = rnd.randrange(W)
        n = rnd.randint(*length)
        grey = rnd.randint(170, 255)
        a = rnd.randint(*alpha)
        for i in range(n):
            if gap and rnd.random() < gap:
                continue
            x = (x0 + i) % W
            fade = 1.0 - abs(i - n / 2.0) / (n / 2.0 + 1.0)
            old = img.getpixel((x, y))
            na = max(old[3], int(a * (0.45 + 0.55 * fade)))
            img.putpixel((x, y), (grey, grey, grey, na))


def main():
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    # band: a dim body under dense streaks, so the wall is never see-through holes
    for y in range(16):
        for x in range(W):
            img.putpixel((x, y), (200, 200, 200, 70))
    streaks(img, 0, 16, 90, (150, 240), (8, 30), 0.0, 11)
    # wisp: thin and broken
    streaks(img, 16, 8, 26, (110, 210), (6, 22), 0.25, 23)
    # shelf: a soft smear, densest in the middle rows
    for y in range(24, 32):
        weight = 1.0 - abs(y - 27.5) / 4.5
        for x in range(W):
            img.putpixel((x, y), (220, 220, 220, int(40 + 90 * weight)))
    streaks(img, 25, 6, 30, (90, 170), (10, 34), 0.1, 37)
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    img.save(OUT)
    print("wrote", OUT)


if __name__ == "__main__":
    main()
