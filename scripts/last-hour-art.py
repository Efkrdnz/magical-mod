"""Draws The Last Hour's dial: pale greyscale on transparency, tinted by the renderer.

Four drawings, all white-to-grey with alpha and nothing else, because the renderer tints them - the
dial brass, the armed sector hot, the struck one pale, the tolling red with the safe hour gold:

- band: the rim, the hub circle and the spokes - a dark lip at both edges across v and a white body;
- fill: a sector's floor, faint grain with a darker lip toward the rim (v 1);
- hand: a hand from its base (v 0) to its tip (v 1), tapering, outlined dark;
- numerals: the twelve Roman hours, four across and three down, 64 pixels a cell, read left to right
  and top to bottom as I to XII, each stroked white over a dark backing so it reads on any ground.

Each drawing is made at twice its size and filtered down. Run from the repo root:

    python scripts/last-hour-art.py

and it rewrites assets/magical/textures/entity/apex/last_hour_{band,fill,hand,numerals}.png.
"""
import os

from PIL import Image, ImageDraw, ImageFilter

ROOT = os.path.join("src", "main", "resources", "assets", "magical")
OUT = os.path.join(ROOT, "textures", "entity", "apex")
SCALE = 2
INK = (255, 255, 255, 255)
BACKING = 22
CELL = 64
COLUMNS = 4
ROWS = 3
ROMAN = ["I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI", "XII"]
# letter widths and the gap between letters, in cell units of 64
WIDTH = {"I": 6, "V": 15, "X": 15}
GAP = 3
HEIGHT = 30
STROKE = 4


def grain(x, y):
    h = (x * 374761393 + y * 668265263) & 0xFFFFFFFF
    h = ((h ^ (h >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((h ^ (h >> 16)) & 0xFF) / 255.0


def band():
    side = 16
    image = Image.new("RGBA", (side, side), (0, 0, 0, 0))
    for y in range(side):
        edge = y < 3 or y >= side - 3
        grey = BACKING if edge else 255
        for x in range(side):
            image.putpixel((x, y), (grey, grey, grey, 235 if edge else 215))
    return image


def fill():
    side = 32
    image = Image.new("RGBA", (side, side), (0, 0, 0, 0))
    for y in range(side):
        for x in range(side):
            n = grain(x, y)
            if y >= side - 3:
                image.putpixel((x, y), (BACKING, BACKING, BACKING, 150))
            else:
                grey = int(215 + 40 * n)
                image.putpixel((x, y), (grey, grey, grey, int(70 + 50 * n)))
    return image


def outline(image, spread):
    alpha = image.split()[3].filter(ImageFilter.MaxFilter(spread * 2 + 1)).filter(ImageFilter.GaussianBlur(SCALE))
    backing = Image.new("RGBA", image.size, (BACKING, BACKING, BACKING, 0))
    backing.putalpha(alpha.point(lambda v: int(v * 0.86)))
    backing.alpha_composite(image)
    return backing


def hand():
    w, h = 16 * SCALE, 64 * SCALE
    image = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    draw = ImageDraw.Draw(image)
    c = w / 2.0
    base = 5.0 * SCALE
    tip = 0.8 * SCALE
    # v 0 is the base, at the top of the image; v 1 the tip, at the bottom
    points = [(c - base, 2 * SCALE), (c + base, 2 * SCALE), (c + tip, h - 4 * SCALE), (c, h - 1), (c - tip, h - 4 * SCALE)]
    draw.polygon(points, fill=INK)
    return outline(image, 2 * SCALE).resize((16, 64), Image.LANCZOS)


def letter(draw, kind, x, top, s):
    w = WIDTH[kind] * s
    hgt = HEIGHT * s
    t = STROKE * s
    if kind == "I":
        draw.line(((x + w / 2, top), (x + w / 2, top + hgt)), fill=INK, width=t)
    elif kind == "V":
        draw.line(((x, top), (x + w / 2, top + hgt)), fill=INK, width=t)
        draw.line(((x + w, top), (x + w / 2, top + hgt)), fill=INK, width=t)
    else:
        draw.line(((x, top), (x + w, top + hgt)), fill=INK, width=t)
        draw.line(((x + w, top), (x, top + hgt)), fill=INK, width=t)


def numeral(text):
    s = SCALE
    size = CELL * s
    image = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    draw = ImageDraw.Draw(image)
    total = sum(WIDTH[k] for k in text) + GAP * (len(text) - 1)
    x = (CELL - total) / 2.0 * s
    top = (CELL - HEIGHT) / 2.0 * s
    for k in text:
        letter(draw, k, x, top, s)
        x += (WIDTH[k] + GAP) * s
    # a bar over and under, as a clock's numerals are cut
    draw.line(((size * 0.18, top - 4 * s), (size * 0.82, top - 4 * s)), fill=INK, width=2 * s)
    draw.line(((size * 0.18, top + HEIGHT * s + 4 * s), (size * 0.82, top + HEIGHT * s + 4 * s)), fill=INK, width=2 * s)
    return outline(image, 3 * s)


def numerals():
    size = CELL * SCALE
    sheet = Image.new("RGBA", (COLUMNS * size, ROWS * size), (0, 0, 0, 0))
    for i, text in enumerate(ROMAN):
        sheet.alpha_composite(numeral(text), ((i % COLUMNS) * size, (i // COLUMNS) * size))
    return sheet.resize((COLUMNS * CELL, ROWS * CELL), Image.LANCZOS)


def coverage(image):
    alpha = image.split()[3]
    return sum(alpha.getdata()) / (255.0 * image.width * image.height)


def main():
    os.makedirs(OUT, exist_ok=True)
    for name, image in (("band", band()), ("fill", fill()), ("hand", hand()), ("numerals", numerals())):
        image.save(os.path.join(OUT, "last_hour_" + name + ".png"))
        print("%s %dx%d coverage %.3f" % (name, image.width, image.height, coverage(image)))


if __name__ == "__main__":
    main()
