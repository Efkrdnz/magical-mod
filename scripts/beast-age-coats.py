"""Placeholder age coats for the floor beasts (spec: docs/superpowers/specs/2026-11-24-floor-beasts-design.md, "Ages").

For each beast this writes <name>_yearling.png and <name>_grizzled.png beside <name>.png, on the
same UV, until painted coats replace them:

- Yearling: the whole coat a touch lighter and cooler, sleeker - no scars.
- Grizzled: the muzzle, jaw and brow greyed, the back frosted, a few pale scars across the flanks.

Regions are Box UV faces taken from the model (texOffs u,v and box w,h,d): a box occupies
u..u+2d+2w by v..v+d+h; its top face is (u+d, v) to (u+d+w, v+d), its sides (u, v+d) and
(u+d+w, v+d), d wide and h tall.

    python scripts/beast-age-coats.py
"""
import os
import sys

from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "magical",
                    "textures", "entity", "beast")


def whole(u, v, w, h, d):
    return (u, v, u + 2 * d + 2 * w, v + d + h)


def top(u, v, w, h, d):
    return (u + d, v, u + d + w, v + d)


def sides(u, v, w, h, d):
    return [(u, v + d, u + d, v + d + h), (u + d + w, v + d, u + 2 * d + w, v + d + h)]


BEASTS = {
    "thunderhorn_wolf": {
        # box: (u, v, w, h, d)
        "grey": [  # (region, strength)
            (whole(132, 22, 6, 4, 8), 0.80),  # the muzzle
            (whole(160, 22, 5, 3, 8), 0.70),  # the jaw
            (whole(0, 22, 9, 7, 7), 0.45),    # the head
        ],
        "frost": [
            (top(0, 0, 12, 12, 10), 0.55),    # the shoulders
            (top(62, 22, 10, 4, 9), 0.60),    # the hump
            (top(122, 0, 9, 8, 8), 0.50),     # the neck
            (top(88, 0, 10, 9, 7), 0.50),     # the back
        ],
        "scars": sides(0, 0, 12, 12, 10) + sides(88, 0, 10, 9, 7),
    },
    "ironclad_bear": {
        # Its plates are cool grey iron and its fur warm brown: only what is warm is fur, so the
        # plates never age (warm_fur).
        "warm_fur": True,
        "grey": [
            (whole(230, 89, 6, 4, 6), 0.85),   # the muzzle
            (whole(0, 99, 5, 2, 6), 0.75),     # the jaw
            (whole(70, 117, 11, 2, 3), 0.65),  # the brow
            (whole(146, 26, 10, 9, 9), 0.40),  # the head
        ],
        "frost": [
            (top(168, 49, 14, 5, 9), 0.60),    # the hump
            (top(0, 0, 16, 14, 12), 0.55),     # the shoulders
            (top(64, 26, 11, 11, 8), 0.50),    # the neck
            (top(56, 0, 15, 15, 10), 0.45),    # the back
        ],
        "scars": sides(0, 0, 16, 14, 12) + sides(56, 0, 15, 15, 10) + sides(108, 0, 14, 13, 10),
    },
}

# The Ashmane Lion: one spec for the sandy coat and the Apex's white mane, which share a UV.
LION = {
    "grey": [
        (whole(132, 45, 6, 4, 5), 0.85),   # the muzzle
        (whole(154, 45, 5, 2, 5), 0.75),   # the jaw
        (whole(72, 69, 9, 1, 2), 0.65),    # the brow
        (whole(192, 25, 9, 8, 7), 0.40),   # the head
    ],
    "frost": [
        (top(98, 0, 11, 11, 10), 0.55),    # the shoulders
        (top(140, 0, 10, 9, 10), 0.50),    # the back
        (top(40, 25, 10, 10, 8), 0.50),    # the haunch
    ],
    "scars": sides(98, 0, 11, 11, 10) + sides(140, 0, 10, 9, 10) + sides(40, 25, 10, 10, 8),
}
BEASTS["ashmane_lion"] = LION
BEASTS["ashmane_lion_apex"] = LION

# The Rimeplume Owl: slate feathers on one UV for the base and the Apex's whiteout. The mask and
# the eyes are left alone (the eyes are bright and saturated; coat() skips them).
OWL = {
    "grey": [
        (whole(0, 28, 13, 10, 10), 0.55),   # the head
        (whole(140, 75, 11, 1, 7), 0.60),   # the brow
        (whole(216, 62, 12, 9, 1), 0.35),   # the face
    ],
    "frost": [
        (top(140, 0, 14, 11, 12), 0.55),    # the back
        (top(0, 48, 15, 4, 10), 0.55),      # the mantle
        (top(110, 28, 12, 6, 11), 0.45),    # the belly
    ],
    "scars": sides(140, 0, 14, 11, 12) + sides(0, 0, 2, 16, 12) + sides(30, 0, 2, 16, 12),
}
BEASTS["rimeplume_owl"] = OWL
BEASTS["rimeplume_owl_apex"] = OWL

SILVER = (176, 182, 190)


def lum(p):
    return 0.299 * p[0] + 0.587 * p[1] + 0.114 * p[2]


def towards(p, q, t):
    return tuple(int(round(a + (b - a) * t)) for a, b in zip(p[:3], q[:3])) + (p[3],)


def grey_of(p):
    g = 0.55 * lum(p) + 0.45 * SILVER[0]
    return (g, g + 4, g + 10)


WARM_FUR = False


def coat(p):
    """Fur, not a mouth (red) and not a crack or crystal (bright and saturated): only fur ages."""
    r, g, b, a = p
    if a == 0:
        return False
    if WARM_FUR and b >= r:
        return False
    if r > g + 25 and r > b + 25:
        return False
    return not (max(r, g, b) > 140 and max(r, g, b) - min(r, g, b) > 60)


def inside(x, y, r):
    return r[0] <= x < r[2] and r[1] <= y < r[3]


def yearling(img):
    out = img.copy()
    px = out.load()
    for y in range(out.height):
        for x in range(out.width):
            r, g, b, a = px[x, y]
            if not coat((r, g, b, a)):
                continue
            px[x, y] = (min(255, int(r * 1.28 + 8)), min(255, int(g * 1.32 + 10)), min(255, int(b * 1.40 + 18)), a)
    return out


def grizzled(img, spec):
    out = img.copy()
    px = out.load()
    for region, t in spec["grey"]:
        for y in range(region[1], min(region[3], out.height)):
            for x in range(region[0], min(region[2], out.width)):
                p = px[x, y]
                if coat(p):
                    px[x, y] = towards(p, grey_of(p) + (255,), t)
    for region, t in spec["frost"]:
        for y in range(region[1], min(region[3], out.height)):
            for x in range(region[0], min(region[2], out.width)):
                p = px[x, y]
                if coat(p):
                    # frost is strongest at the face's middle and patchy at its edges
                    edge = min(x - region[0], region[2] - 1 - x, y - region[1], region[3] - 1 - y)
                    patch = ((x * 7 + y * 13) % 5) / 10.0
                    k = t * min(1.0, 0.4 + 0.25 * edge) * (0.75 + patch)
                    px[x, y] = towards(p, grey_of(p) + (255,), min(0.85, k))
    for i, region in enumerate(spec["scars"]):
        w = region[2] - region[0]
        h = region[3] - region[1]
        if w < 3 or h < 3:
            continue
        # one diagonal scar a face, its place hashed from the face so every run draws the same
        x0 = region[0] + 1 + (i * 3) % max(1, w - 2)
        y0 = region[1] + 1 + (i * 5) % max(1, h // 2)
        for k in range(min(w, h) - 1):
            x, y = x0 + k * (1 if i % 2 == 0 else -1), y0 + k
            if inside(x, y, region) and coat(px[x, y]):
                px[x, y] = towards(px[x, y], (214, 206, 198, 255), 0.6)
    return out


def main():
    global WARM_FUR
    for name, spec in BEASTS.items():
        WARM_FUR = spec.get("warm_fur", False)
        base_path = os.path.join(ROOT, name + ".png")
        img = Image.open(base_path).convert("RGBA")
        yearling(img).save(os.path.join(ROOT, name + "_yearling.png"))
        grizzled(img, spec).save(os.path.join(ROOT, name + "_grizzled.png"))
        print("wrote", name + "_yearling.png", name + "_grizzled.png")
    return 0


if __name__ == "__main__":
    sys.exit(main())
