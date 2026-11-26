"""Draws Judgement's four sky seals: pale greyscale line art on a transparent 256x256 field.

Like the particle sprites, every seal is white-to-grey with alpha and nothing else, because the
renderer tints it with the travelling prism colours of PrismCircle - a seal that carried its own hue
would fight the tint. Each is drawn at twice its size and filtered down, so the strokes are smooth
where a seal hangs a hundred blocks across. Run from the repo root:

    python scripts/judgement-seals.py

and it rewrites assets/magical/textures/entity/apex/judgement_seal_{outer,star,inner,core}.png, the
rims' judgement_band.png and the pillar halo's judgement_beam.png. Every stroke carries a dark outline
baked under it, which the tint leaves dark, so the seals read against a daylight sky.

The runes are the eight of scripts/particle-sprites.py, read from there so the two never drift.
"""
import importlib.util
import math
import os

from PIL import Image, ImageDraw, ImageFilter

ROOT = os.path.join("src", "main", "resources", "assets", "magical")
OUT = os.path.join(ROOT, "textures", "entity", "apex")
SIDE = 256
SCALE = 2
BIG = SIDE * SCALE
C = BIG / 2.0
INK = (255, 255, 255, 255)
SOFT = (225, 225, 225, 170)
# the outline under every stroke: its grey and how far it spreads, in big-scale pixels
BACKING = 22
OUTLINE = 3 * SCALE


def runes():
    spec = importlib.util.spec_from_file_location("particle_sprites", os.path.join("scripts", "particle-sprites.py"))
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module.RUNES


RUNES = runes()


def canvas():
    return Image.new("RGBA", (BIG, BIG), (0, 0, 0, 0))


def ring(draw, radius, width, colour=INK):
    r = radius * SCALE
    draw.ellipse((C - r, C - r, C + r, C + r), outline=colour, width=int(width * SCALE))


def point(radius, degrees):
    a = math.radians(degrees)
    return (C + math.cos(a) * radius * SCALE, C + math.sin(a) * radius * SCALE)


def line(draw, a, b, width, colour=INK):
    draw.line((a, b), fill=colour, width=int(width * SCALE))


def rune_image(index, cell):
    """One rune as strokes, each of its 5x7 cells `cell` pixels square (at the big scale)."""
    rows = RUNES[index % len(RUNES)]
    image = Image.new("RGBA", (5 * cell, 7 * cell), (0, 0, 0, 0))
    draw = ImageDraw.Draw(image)
    for y, row in enumerate(rows):
        for x, mark in enumerate(row):
            if mark == "#":
                draw.rectangle((x * cell, y * cell, (x + 1) * cell - 1, (y + 1) * cell - 1), fill=INK)
    return image


def place(base, glyph, radius, degrees):
    """A glyph on a ring, turned so its foot points at the centre."""
    turned = glyph.rotate(-(degrees + 90.0), resample=Image.BICUBIC, expand=True)
    x, y = point(radius, degrees)
    base.alpha_composite(turned, (int(x - turned.width / 2), int(y - turned.height / 2)))


def finish(image, name):
    # a dark outline baked under the strokes, so a seal reads against a noon sky: the renderer
    # multiplies the texture by the prism colour, so the outline stays near black whatever the tint
    alpha = image.split()[3]
    spread = alpha.filter(ImageFilter.MaxFilter(OUTLINE * 2 + 1)).filter(ImageFilter.GaussianBlur(SCALE))
    backing = Image.new("RGBA", image.size, (BACKING, BACKING, BACKING, 0))
    backing.putalpha(spread.point(lambda v: int(v * 0.86)))
    backing.alpha_composite(image)
    small = backing.resize((SIDE, SIDE), Image.LANCZOS)
    small.save(os.path.join(OUT, "judgement_seal_" + name + ".png"))
    return small


def outer():
    image = canvas()
    draw = ImageDraw.Draw(image)
    ring(draw, 124, 3)
    ring(draw, 116, 1.5)
    ring(draw, 84, 1.5)
    for i in range(12):
        a = i * 30.0 + 15.0
        line(draw, point(84, a), point(96, a), 2)
    for i in range(24):
        place(image, rune_image(i, 3 * SCALE), 102, i * 15.0)
    return finish(image, "outer")


def star():
    image = canvas()
    draw = ImageDraw.Draw(image)
    ring(draw, 122, 2)
    points = [point(118, i * 30.0 - 90.0) for i in range(12)]
    for i in range(12):
        line(draw, points[i], points[(i + 5) % 12], 2)
    for offset in (-90.0, 90.0):
        tri = [point(76, offset + k * 120.0) for k in range(3)]
        for k in range(3):
            line(draw, tri[k], tri[(k + 1) % 3], 2)
    ring(draw, 58, 2)
    ring(draw, 20, 1.5, SOFT)
    return finish(image, "star")


def inner():
    image = canvas()
    draw = ImageDraw.Draw(image)
    ring(draw, 122, 2.5)
    ring(draw, 92, 2)
    ring(draw, 62, 1.5)
    for i in range(7):
        a = i * (360.0 / 7.0) - 90.0
        place(image, rune_image(i, 4 * SCALE), 107, a)
        line(draw, point(62, a + 360.0 / 14.0), point(92, a + 360.0 / 14.0), 1.5)
    for i in range(14):
        x, y = point(40, i * (360.0 / 14.0))
        draw.ellipse((x - 3 * SCALE, y - 3 * SCALE, x + 3 * SCALE, y + 3 * SCALE), fill=INK)
    return finish(image, "inner")


def core():
    image = canvas()
    draw = ImageDraw.Draw(image)
    # the sun
    r = 24 * SCALE
    draw.ellipse((C - r, C - r, C + r, C + r), outline=INK, width=3 * SCALE)
    r = 12 * SCALE
    draw.ellipse((C - r, C - r, C + r, C + r), fill=SOFT)
    for i in range(24):
        a = i * 15.0
        reach = 62 if i % 2 == 0 else 46
        line(draw, point(30, a), point(reach, a), 2.5 if i % 2 == 0 else 1.5)
    # the wings: feathers fanned out to either side, longest level with the sun
    for side in (-1, 1):
        base = 180.0 if side < 0 else 0.0
        for k in range(9):
            a = base + (k - 4) * 9.0 * side
            length = 122 - abs(k - 4) * 9
            start = point(66, a)
            end = point(length, a)
            line(draw, start, end, 2.5)
            # vanes down each feather
            for t in (0.35, 0.6, 0.85):
                mid = (start[0] + (end[0] - start[0]) * t, start[1] + (end[1] - start[1]) * t)
                tip = point(66 + (length - 66) * t + 6, a + 5.0 * (1 if k < 4 else -1))
                line(draw, mid, tip, 1.2)
    ring(draw, 124, 1.5, SOFT)
    return finish(image, "core")


def coverage(image):
    alpha = image.split()[3]
    return sum(alpha.getdata()) / (255.0 * SIDE * SIDE)


def band():
    """The rims' strip: across v a dark lip, a white body and a dark lip, so a rim reads on any sky."""
    side = 16
    image = Image.new("RGBA", (side, side), (0, 0, 0, 0))
    for y in range(side):
        edge = y < 3 or y >= side - 3
        grey = BACKING if edge else 255
        for x in range(side):
            image.putpixel((x, y), (grey, grey, grey, 235 if edge else 255))
    image.save(os.path.join(OUT, "judgement_band.png"))


def beam():
    """
    The pillar's halo: a soft column of light that fades to nothing at both edges across u, with
    vertical streaks (a brightness per column) and bands down v that the renderer scrolls. Pale
    grey, so the tint is its only hue; it wraps along v.
    """
    width, height = 64, 128
    image = Image.new("RGBA", (width, height), (0, 0, 0, 0))
    random = __import__("random").Random(7)
    streak = [0.55 + 0.45 * random.random() for _ in range(width)]
    for x in range(1, width - 1):
        streak[x] = (streak[x - 1] + 2 * streak[x] + streak[x + 1]) / 4.0
    for y in range(height):
        band = 0.78 + 0.22 * math.sin(y / height * math.pi * 2 * 3) * math.sin(y / height * math.pi * 2 * 5 + 1.3)
        for x in range(width):
            u = (x + 0.5) / width * 2.0 - 1.0
            profile = math.exp(-(u * u) / 0.18) * max(0.0, 1.0 - abs(u)) ** 0.5
            alpha = int(255 * profile * streak[x] * band)
            grey = int(205 + 50 * streak[x])
            image.putpixel((x, y), (grey, grey, grey, max(0, min(255, alpha))))
    image.save(os.path.join(OUT, "judgement_beam.png"))


def main():
    os.makedirs(OUT, exist_ok=True)
    for name, seal in (("outer", outer()), ("star", star()), ("inner", inner()), ("core", core())):
        print("%s coverage %.3f" % (name, coverage(seal)))
    band()
    beam()


if __name__ == "__main__":
    main()
