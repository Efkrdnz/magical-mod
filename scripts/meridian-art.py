"""Draws Celestial Meridian's sun, moon and twelve hour glyphs: pale greyscale on transparency.

Like the seals and the particle sprites, every sprite is white-to-grey with alpha and nothing else,
because the renderer tints it - the sun gold, the moon pale blue, the glyphs gold on the Day face and
blue on the Night face - and a sprite that carried its own hue would fight the tint. Each is drawn at
twice its size and filtered down. Run from the repo root:

    python scripts/meridian-art.py

and it rewrites assets/magical/textures/entity/apex/meridian_{sun,moon,glyphs,band}.png. The sun and the
moon carry a dark outline baked under their strokes, the way the Judgement seals do: the renderer
multiplies the texture by the tint, so the outline stays near black and the moon's pale blue reads
against a noon sky that is nearly the same colour. The band is the ribbon's strip: a dark lip at both
edges across v and a see-through body between. The glyph sheet is
four across and three down, 64 pixels a cell, read left to right and top to bottom as the hours one to
twelve. The first eight hours are the eight runes of scripts/particle-sprites.py, read from there so
the two never drift; the last four are the sun, the moon, a star and the meridian itself.
"""
import importlib.util
import math
import os

from PIL import Image, ImageDraw, ImageFilter

ROOT = os.path.join("src", "main", "resources", "assets", "magical")
OUT = os.path.join(ROOT, "textures", "entity", "apex")
SCALE = 2
INK = (255, 255, 255, 255)
SOFT = (226, 226, 226, 190)
CELL = 64
COLUMNS = 4
ROWS = 3
BACKING = 22
OUTLINE = 4 * SCALE
BAND_BODY = 190


def runes():
    spec = importlib.util.spec_from_file_location("particle_sprites", os.path.join("scripts", "particle-sprites.py"))
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module.RUNES


RUNES = runes()


def glow(image, blur, share):
    halo = image.filter(ImageFilter.GaussianBlur(blur))
    r, g, b, a = halo.split()
    a = a.point(lambda v: int(v * share))
    halo = Image.merge("RGBA", (r, g, b, a))
    halo.alpha_composite(image)
    return halo


def outline(image):
    """A dark backing a few pixels wider than the strokes, under them."""
    spread = image.split()[3].filter(ImageFilter.MaxFilter(OUTLINE * 2 + 1)).filter(ImageFilter.GaussianBlur(SCALE))
    backing = Image.new("RGBA", image.size, (BACKING, BACKING, BACKING, 0))
    backing.putalpha(spread.point(lambda v: int(v * 0.86)))
    backing.alpha_composite(image)
    return backing


def sun():
    side = 128 * SCALE
    c = side / 2.0
    image = Image.new("RGBA", (side, side), (0, 0, 0, 0))
    draw = ImageDraw.Draw(image)
    r = 26 * SCALE
    draw.ellipse((c - r, c - r, c + r, c + r), fill=INK)
    r = 32 * SCALE
    draw.ellipse((c - r, c - r, c + r, c + r), outline=SOFT, width=2 * SCALE)
    for i in range(16):
        a = math.radians(i * 22.5)
        reach = 58 if i % 2 == 0 else 46
        inner = 37
        w = 3 if i % 2 == 0 else 2
        draw.line(((c + math.cos(a) * inner * SCALE, c + math.sin(a) * inner * SCALE),
                   (c + math.cos(a) * reach * SCALE, c + math.sin(a) * reach * SCALE)), fill=INK, width=w * SCALE)
    return outline(image).resize((128, 128), Image.LANCZOS)


def moon():
    side = 128 * SCALE
    c = side / 2.0
    image = Image.new("RGBA", (side, side), (0, 0, 0, 0))
    disc = Image.new("L", (side, side), 0)
    d = ImageDraw.Draw(disc)
    r = 40 * SCALE
    d.ellipse((c - r, c - r, c + r, c + r), fill=255)
    bite = Image.new("L", (side, side), 0)
    b = ImageDraw.Draw(bite)
    off = 20 * SCALE
    b.ellipse((c - r + off, c - r - 6 * SCALE, c + r + off, c + r - 6 * SCALE), fill=255)
    crescent = Image.composite(Image.new("L", (side, side), 0), disc, bite)
    body = Image.new("RGBA", (side, side), (235, 235, 235, 0))
    body.putalpha(crescent)
    image.alpha_composite(body)
    draw = ImageDraw.Draw(image)
    # a few craters on the lit horn, a shade darker
    for (x, y, rr) in ((-22, -10, 5), (-26, 12, 4), (-12, 24, 3)):
        draw.ellipse((c + (x - rr) * SCALE, c + (y - rr) * SCALE, c + (x + rr) * SCALE, c + (y + rr) * SCALE),
                     fill=(196, 196, 196, 255))
    r2 = 50 * SCALE
    draw.ellipse((c - r2, c - r2, c + r2, c + r2), outline=SOFT, width=2 * SCALE)
    return outline(image).resize((128, 128), Image.LANCZOS)


def rune(index, size):
    rows = RUNES[index]
    cell = size // 9
    image = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    draw = ImageDraw.Draw(image)
    ox = (size - 5 * cell) // 2
    oy = (size - 7 * cell) // 2
    for y, row in enumerate(rows):
        for x, mark in enumerate(row):
            if mark == "#":
                draw.rectangle((ox + x * cell, oy + y * cell, ox + (x + 1) * cell - 1, oy + (y + 1) * cell - 1), fill=INK)
    return image


def emblem(kind, size):
    image = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    draw = ImageDraw.Draw(image)
    c = size / 2.0
    w = max(2, size // 16)
    if kind == "sun":
        r = size * 0.18
        draw.ellipse((c - r, c - r, c + r, c + r), fill=INK)
        for i in range(8):
            a = math.radians(i * 45)
            draw.line(((c + math.cos(a) * size * 0.27, c + math.sin(a) * size * 0.27),
                       (c + math.cos(a) * size * 0.4, c + math.sin(a) * size * 0.4)), fill=INK, width=w)
    elif kind == "moon":
        r = size * 0.34
        draw.ellipse((c - r, c - r, c + r, c + r), fill=INK)
        draw.ellipse((c - r + size * 0.18, c - r - size * 0.05, c + r + size * 0.18, c + r - size * 0.05), fill=(0, 0, 0, 0))
    elif kind == "star":
        points = []
        for i in range(16):
            a = math.radians(i * 22.5 - 90)
            rr = size * (0.4 if i % 2 == 0 else 0.15)
            points.append((c + math.cos(a) * rr, c + math.sin(a) * rr))
        draw.polygon(points, fill=INK)
    else:
        r = size * 0.36
        draw.ellipse((c - r, c - r, c + r, c + r), outline=INK, width=w)
        draw.line(((c, c - r), (c, c + r)), fill=INK, width=w)
        draw.line(((c - r, c), (c + r, c)), fill=SOFT, width=max(1, w // 2))
    return image


def glyphs():
    size = CELL * SCALE
    sheet = Image.new("RGBA", (COLUMNS * size, ROWS * size), (0, 0, 0, 0))
    marks = [rune(i, size) for i in range(8)] + [emblem(k, size) for k in ("sun", "moon", "star", "meridian")]
    for i, mark in enumerate(marks):
        x = (i % COLUMNS) * size
        y = (i // COLUMNS) * size
        sheet.alpha_composite(glow(mark, 3 * SCALE, 0.5), (x, y))
    return sheet.resize((COLUMNS * CELL, ROWS * CELL), Image.LANCZOS)


def band():
    """The ribbon's strip: across v a dark lip, a see-through white body and a dark lip."""
    side = 16
    image = Image.new("RGBA", (side, side), (0, 0, 0, 0))
    for y in range(side):
        edge = y < 3 or y >= side - 3
        grey = BACKING if edge else 255
        for x in range(side):
            image.putpixel((x, y), (grey, grey, grey, 235 if edge else BAND_BODY))
    return image


def coverage(image):
    alpha = image.split()[3]
    return sum(alpha.getdata()) / (255.0 * image.width * image.height)


def main():
    os.makedirs(OUT, exist_ok=True)
    for name, image in (("sun", sun()), ("moon", moon()), ("glyphs", glyphs()), ("band", band())):
        image.save(os.path.join(OUT, "meridian_" + name + ".png"))
        print("%s %dx%d coverage %.3f" % (name, image.width, image.height, coverage(image)))


if __name__ == "__main__":
    main()
