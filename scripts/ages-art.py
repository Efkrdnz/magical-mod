"""Draws Ten Thousand Years' wave: pale greyscale on transparency, tinted by the renderer.

One strip, laid across the band of each running wave (v from the inner edge to the outer) and up the
dust curtain that stands on it (v from the ground to the top). Across v: a soft fade in, a dark lip
on the inside - behind the front, where the land has just aged - so the ring reads on pale sand, a
grainy pale body of dust, and a fade out. The grain is a fixed hash, so the strip is the same on
every run. Run from the repo root:

    python scripts/ages-art.py

and it rewrites assets/magical/textures/entity/apex/ten_thousand_years_wave.png.
"""
import os

from PIL import Image

ROOT = os.path.join("src", "main", "resources", "assets", "magical")
OUT = os.path.join(ROOT, "textures", "entity", "apex")
SIDE = 32
DARK = 58


def grain(x, y):
    h = (x * 374761393 + y * 668265263) & 0xFFFFFFFF
    h = ((h ^ (h >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((h ^ (h >> 16)) & 0xFF) / 255.0


def wave():
    image = Image.new("RGBA", (SIDE, SIDE), (0, 0, 0, 0))
    for y in range(SIDE):
        v = (y + 0.5) / SIDE
        for x in range(SIDE):
            n = grain(x, y)
            if v < 0.12 or v > 0.9:
                continue
            if v < 0.3:
                # the dark lip behind the front
                ramp = min(1.0, (v - 0.12) / 0.08)
                grey = DARK
                alpha = int(200 * ramp)
            else:
                fade = 1.0 if v < 0.75 else max(0.0, (0.9 - v) / 0.15)
                grey = int(205 + 50 * n)
                alpha = int((150 + 80 * n) * fade)
            image.putpixel((x, y), (grey, grey, grey, alpha))
    return image


def coverage(image):
    alpha = image.split()[3]
    return sum(alpha.getdata()) / (255.0 * image.width * image.height)


def main():
    os.makedirs(OUT, exist_ok=True)
    image = wave()
    image.save(os.path.join(OUT, "ten_thousand_years_wave.png"))
    print("wave %dx%d coverage %.3f" % (image.width, image.height, coverage(image)))


if __name__ == "__main__":
    main()
