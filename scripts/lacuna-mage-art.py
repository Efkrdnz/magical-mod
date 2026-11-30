"""The Lacuna's skin: a robed mage whose face is a hole into a starfield.

The layout is vanilla's 64x64 humanoid (head at 0,0, hood over it at 32,0, body 16,16, arms 40,16,
legs 0,16) plus the robe the Lacuna's model hangs from its waist at 0,32 (9 wide, 13 tall, 5 deep).
A second texture, lacuna_glow.png, is drawn full bright over the body: the eyes and the gold sigils
on the robe, transparent everywhere else.

Run from the repository root: python scripts/lacuna-mage-art.py
"""
import random
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "src/main/resources/assets/magical/textures/entity/lacuna"
ITEMS = ROOT / "src/main/resources/assets/magical/textures/item"

ROBE = (34, 20, 64)
ROBE_DARK = (20, 11, 40)
HOOD = (24, 14, 46)
GOLD = (217, 164, 65)
GOLD_DARK = (150, 104, 36)
VOID = (6, 3, 14)
SKIN = (176, 162, 196)
EYE = (232, 214, 255)


def boxes(u, v, w, h, d):
    """The six faces of a box-UV cube: name -> (x, y, width, height)."""
    return {
        "top": (u + d, v, w, d),
        "bottom": (u + d + w, v, w, d),
        "right": (u, v + d, d, h),
        "front": (u + d, v + d, w, h),
        "left": (u + d + w, v + d, d, h),
        "back": (u + 2 * d + w, v + d, w, h),
    }


def fill(px, rect, colour, rng=None, jitter=0):
    x0, y0, w, h = rect
    for y in range(y0, y0 + h):
        for x in range(x0, x0 + w):
            c = colour
            if rng is not None and jitter:
                j = rng.randint(-jitter, jitter)
                c = tuple(max(0, min(255, k + j)) for k in colour)
            px[x, y] = c + (255,)


def cloth(px, u, v, w, h, d, rng, trim_rows=(), stars=0.04):
    for face, rect in boxes(u, v, w, h, d).items():
        fill(px, rect, ROBE if face != "bottom" else ROBE_DARK, rng, 4)
        x0, y0, fw, fh = rect
        for y in range(y0, y0 + fh):
            for x in range(x0, x0 + fw):
                if rng.random() < stars:
                    px[x, y] = (150, 130, 220, 255)
        if face in ("front", "back", "left", "right"):
            for row in trim_rows:
                if 0 <= row < fh:
                    for x in range(x0, x0 + fw):
                        px[x, y0 + row] = (GOLD if (x + row) % 3 else GOLD_DARK) + (255,)


def skin():
    rng = random.Random(77)
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    px = img.load()
    glow = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    gx = glow.load()

    # The head: a void with stars, two eyes.
    for face, rect in boxes(0, 0, 8, 8, 8).items():
        fill(px, rect, VOID)
        x0, y0, w, h = rect
        for y in range(y0, y0 + h):
            for x in range(x0, x0 + w):
                if rng.random() < 0.1:
                    px[x, y] = (120 + rng.randint(0, 100), 100 + rng.randint(0, 80), 255, 255)
    fx, fy, _, _ = boxes(0, 0, 8, 8, 8)["front"]
    for ex in (fx + 2, fx + 5):
        px[ex, fy + 4] = EYE + (255,)
        gx[ex, fy + 4] = EYE + (255,)
        gx[ex, fy + 5] = (170, 120, 255, 120)

    # The hood, worn over the head: closed but for the face.
    for face, rect in boxes(32, 0, 8, 8, 8).items():
        x0, y0, w, h = rect
        if face == "front":
            for y in range(y0, y0 + h):
                for x in range(x0, x0 + w):
                    edge = x in (x0, x0 + w - 1) or y == y0
                    if edge:
                        px[x, y] = GOLD + (255,)
            continue
        fill(px, rect, HOOD, rng, 3)
        if face in ("left", "right", "back"):
            for x in range(x0, x0 + w):
                px[x, y0 + h - 1] = GOLD_DARK + (255,)

    # The body and the arms: robe, a gold belt, and a sigil on the chest.
    cloth(px, 16, 16, 8, 12, 4, rng, trim_rows=(8,))
    bx, by, _, _ = boxes(16, 16, 8, 12, 4)["front"]
    for (sx, sy) in [(3, 2), (4, 2), (2, 3), (5, 3), (3, 4), (4, 4), (3, 5), (4, 5), (3, 3), (4, 3)]:
        px[bx + sx, by + sy] = GOLD + (255,)
        gx[bx + sx, by + sy] = (255, 210, 120, 200)
    cloth(px, 40, 16, 4, 12, 4, rng, trim_rows=(9,))
    # Hands, below the cuffs.
    for face, rect in boxes(40, 16, 4, 12, 4).items():
        x0, y0, w, h = rect
        if face == "bottom":
            fill(px, rect, SKIN)
        elif face != "top":
            fill(px, (x0, y0 + h - 2, w, 2), SKIN)
    # Legs, unseen under the robe but drawn as it.
    cloth(px, 0, 16, 4, 12, 4, rng, stars=0.0)

    # The robe that hangs from the waist: trimmed at the hem, sigils glowing up its front.
    cloth(px, 0, 32, 9, 13, 5, rng, trim_rows=(11, 12))
    rx, ry, _, _ = boxes(0, 32, 9, 13, 5)["front"]
    for y in range(1, 10, 3):
        for x in (2, 6):
            px[rx + x, ry + y] = GOLD + (255,)
            gx[rx + x, ry + y] = (255, 210, 120, 180)
    OUT.mkdir(parents=True, exist_ok=True)
    img.save(OUT / "lacuna.png")
    glow.save(OUT / "lacuna_glow.png")


def star():
    """The Hollow Star: a four-pointed star whose middle is a hole into the dark."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    for y in range(16):
        for x in range(16):
            dx, dy = abs(x - 7.5), abs(y - 7.5)
            # A star of four points: thin along the axes, fat in the middle.
            if (dx * dy < 4.2 and max(dx, dy) < 7.6) or dx * dx + dy * dy < 14:
                edge = dx * dx + dy * dy
                if edge < 5:
                    px[x, y] = VOID + (255,)
                elif edge < 14:
                    px[x, y] = (110, 60, 190, 255)
                else:
                    t = min(1.0, max(dx, dy) / 7.0)
                    px[x, y] = (int(255 - 80 * t), int(220 - 90 * t), int(150 + 60 * t), 255)
    px[7, 7] = (200, 180, 255, 255)
    ITEMS.mkdir(parents=True, exist_ok=True)
    img.save(ITEMS / "hollow_star.png")


def heart():
    """The Lacuna Heart: a dark orb with an ember rim and stars in it."""
    rng = random.Random(9)
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    for y in range(16):
        for x in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if d < 6.6:
                if d > 5.4:
                    px[x, y] = (255, 170, 70, 255)
                elif d > 4.6:
                    px[x, y] = (150, 70, 40, 255)
                else:
                    px[x, y] = (12, 6, 26, 255) if rng.random() > 0.06 else (230, 190, 255, 255)
    px[5, 5] = (255, 240, 220, 255)
    img.save(ITEMS / "lacuna_heart.png")


if __name__ == "__main__":
    skin()
    star()
    heart()
