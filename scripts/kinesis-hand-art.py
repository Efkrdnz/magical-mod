#!/usr/bin/env python
"""Draws the Telekinesis ghost hand: textures/entity/kinesis/hand.png, 64x64.

The layout is GhostHandModel's box UVs: palm (8x9x3) at 0,0; wrist (6x4x3) at 0,12; a finger's near
half (2x5x2) at 24,0 and its tip (2x4x2) at 34,0. A pale lilac shell: brighter on the edges of every
face, thinner in the middle, knuckle creases on the back of the palm, and a wrist that fades out.

    python scripts/kinesis-hand-art.py
"""

import os

import numpy as np
from PIL import Image

OUT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "magical",
                   "textures", "entity", "kinesis", "hand.png")
BODY = np.array([176, 158, 238], float)
EDGE = np.array([240, 234, 255], float)
DEEP = np.array([118, 98, 196], float)
RNG = np.random.default_rng(20261124)


def face(img, x, y, w, h, shade=0.0, crease=None, fade=False, tip=False):
    for j in range(h):
        for i in range(w):
            border = min(i, j, w - 1 - i, h - 1 - j) == 0
            k = 0.85 if border and min(w, h) > 2 else 0.45 if border else 0.0
            base = BODY * (1 - k) + EDGE * k
            base = base * (1 - shade) + DEEP * shade
            alpha = 205 if border else 150
            if crease and (i, j) in crease:
                base, alpha = DEEP, 200
            if tip and j < 1:
                base, alpha = EDGE, 225
            base = base + RNG.normal(0, 5)
            if fade:
                alpha *= (h - j) / h * 0.9 + 0.02 if fade == "down" else (j + 1) / h
            img[y + j, x + i] = [*np.clip(base, 0, 255), np.clip(alpha, 0, 255)]


def box(img, u, v, w, h, d, up_is_top=True, **kw):
    """Vanilla box UV: top, bottom over west, north, east, south."""
    face(img, u + d, v, w, d, shade=0.05)
    face(img, u + d + w, v, w, d, shade=0.05)
    face(img, u, v + d, d, h, shade=0.18, **kw.get("sides", {}))
    face(img, u + d, v + d, w, h, **kw.get("front", {}))
    face(img, u + d + w, v + d, d, h, shade=0.18, **kw.get("sides", {}))
    face(img, u + 2 * d + w, v + d, w, h, **kw.get("back", {}))


def hand():
    img = np.zeros((64, 64, 4), float)
    # ModelPart's v runs with +y, and this hand stands fingers up, so the top row of a face is its wrist end.
    palm_lines = {(1, 3), (2, 4), (3, 4), (4, 5), (2, 6), (3, 6), (4, 6), (5, 5)}
    knuckles = {(0, 8), (2, 8), (4, 8), (6, 8), (1, 7), (3, 7), (5, 7)}
    box(img, 0, 0, 8, 9, 3, front={"crease": palm_lines}, back={"crease": knuckles})
    box(img, 0, 12, 6, 4, 3, front={"fade": "up"}, back={"fade": "up"}, sides={"fade": "up"})
    img[12:15, 0:24, 3] = 0
    box(img, 24, 0, 2, 5, 2)
    box(img, 34, 0, 2, 4, 2)
    return img


def glass(img):
    """The hands of Space: the same hand in dark glass, a cyan rim, stars in it, and an arm of it below.

    The arm is the strip 32x44 at 0,20: its first row is the wrist, and it thins out toward the shoulder.
    """
    rng = np.random.default_rng(20261125)
    out = np.zeros_like(img)
    lit = img[..., 3] > 0
    bright = img[..., :3].mean(axis=-1)
    edge = np.clip((bright - 178.0) / 42.0, 0.0, 1.0)[..., None]
    cloud = rng.random((64, 64))
    for _ in range(3):
        cloud = (cloud + np.roll(cloud, 1, 0) + np.roll(cloud, -1, 0) + np.roll(cloud, 1, 1) + np.roll(cloud, -1, 1)) / 5.0
    cloud = ((cloud - cloud.min()) / np.ptp(cloud))[..., None]
    dark = np.array([14, 10, 38], float)
    violet = np.array([72, 34, 132], float)
    teal = np.array([20, 92, 128], float)
    body = dark + (violet - dark) * np.clip(cloud * 1.5 - 0.35, 0, 1) + (teal - dark) * np.clip(0.55 - cloud * 1.4, 0, 1)
    rim = np.array([150, 228, 255], float)
    out[..., :3] = body * (1 - edge) + rim * edge
    out[..., 3] = np.where(lit, np.clip(img[..., 3] * 1.18, 0, 250), 0)
    star = (rng.random((64, 64)) < 0.085) & lit & (edge[..., 0] < 0.6)
    out[star, :3] = [226, 240, 255]
    for j in range(44):
        t = j / 43.0
        for i in range(32):
            side = min(i % 8, 7 - i % 8)
            k = 0.75 if side == 0 else 0.0
            c = body[(20 + j) % 64, i] * (1 - k) + rim * k
            if side > 0 and rng.random() < 0.06:
                c = np.array([226, 240, 255], float)
            out[20 + j, i] = [*np.clip(c, 0, 255), (240 if k else 214) * (1 - t) ** 0.7]
    return out


def spirit(img):
    """The hands of Soul: the flesh of it gone to pale teal light, the bones of it showing, and an arm of that below.

    The arm is the strip 32x44 at 0,20, as it is for the hands of Space: two long bones to each side of it.
    """
    rng = np.random.default_rng(20261126)
    out = np.zeros_like(img)
    lit = img[..., 3] > 0
    bright = img[..., :3].mean(axis=-1)
    edge = np.clip((bright - 178.0) / 42.0, 0.0, 1.0)[..., None]
    smoke = rng.random((64, 64))
    for _ in range(4):
        smoke = (smoke + np.roll(smoke, 1, 0) + np.roll(smoke, -1, 0) + np.roll(smoke, 1, 1) + np.roll(smoke, -1, 1)) / 5.0
    smoke = ((smoke - smoke.min()) / np.ptp(smoke))[..., None]
    deep = np.array([8, 62, 84], float)
    flesh = np.array([64, 178, 188], float)
    rim = np.array([206, 255, 246], float)
    bone = np.array([236, 250, 226], float)
    body = deep + (flesh - deep) * np.clip(smoke * 1.3 - 0.1, 0, 1)
    out[..., :3] = body * (1 - edge) + rim * edge
    out[..., 3] = np.where(lit, np.clip(img[..., 3] * (0.62 + 0.5 * edge[..., 0]), 0, 235), 0)

    def mark(x, y, w, h):
        for j in range(h):
            for i in range(w):
                if lit[y + j, x + i]:
                    out[y + j, x + i] = [*(bone - 18.0 * (i + j) % 24), 238]

    # Four long bones down the palm and the back of it, and the knot of the wrist; one down each finger bone.
    for left in (3, 14):
        for k in range(4):
            mark(left + 2 * k, 5, 1, 6)
        mark(left + 1, 4, 6, 1)
    for left in (3, 12):
        mark(left + 1, 15, 1, 4)
        mark(left + 4, 15, 1, 4)
    for u in (24, 34):
        for side in (2, 6):
            mark(u + side, 3, 1, 3)
    for j in range(44):
        t = j / 43.0
        for i in range(32):
            side = min(i % 8, 7 - i % 8)
            c = body[(20 + j) % 64, i] * 1.0
            a = 120.0
            if side == 0:
                c, a = rim, 170.0
            elif i % 8 in (2, 5) and not (18 < j < 21):
                c, a = bone - 14.0 * ((i + j) % 3), 225.0
            out[20 + j, i] = [*np.clip(c, 0, 255), a * (1 - t) ** 0.8]
    return out


def bell(img):
    """The hands of Sound: cast bronze, polished where it wears, with the rings a bell is turned with and sand on it.

    The arm is the strip 32x44 at 0,20, as it is for the others.
    """
    rng = np.random.default_rng(20261127)
    out = np.zeros_like(img)
    lit = img[..., 3] > 0
    bright = img[..., :3].mean(axis=-1)
    edge = np.clip((bright - 178.0) / 42.0, 0.0, 1.0)[..., None]
    deep = np.array([40, 20, 14], float)
    bronze = np.array([150, 82, 28], float)
    gold = np.array([246, 182, 78], float)
    patina = np.array([48, 128, 112], float)
    cast = rng.random((64, 64))
    for _ in range(3):
        cast = (cast + np.roll(cast, 1, 0) + np.roll(cast, -1, 0) + np.roll(cast, 1, 1) + np.roll(cast, -1, 1)) / 5.0
    cast = ((cast - cast.min()) / np.ptp(cast))[..., None]
    body = deep + (bronze - deep) * np.clip(cast * 1.1 + 0.15, 0, 1)
    body = body + (patina - body) * 0.55 * (cast > 0.72)
    worn = edge ** 1.6
    out[..., :3] = body * (1 - worn) + gold * worn
    out[..., 3] = np.where(lit, np.clip(img[..., 3] * 1.22, 0, 240), 0)

    def turned(x, y, w, h, colour, alpha=245):
        for j in range(h):
            for i in range(w):
                if lit[y + j, x + i]:
                    out[y + j, x + i] = [*colour, alpha]

    # The turned rings: two round the palm's foot, one under each finger's end, and the one round the wrist.
    for row in (4, 6):
        turned(0, row, 22, 1, gold * 0.92)
        turned(0, row + 1, 22, 1, deep)
    for u in (24, 34):
        turned(u, 3, 8, 1, gold * 0.95)
    # The figure the sand makes on the back of it and on the palm.
    for left in (3, 14):
        for i in range(8):
            for j in range(3, 9):
                f = np.cos(1.3 * (i - 3.5)) * np.cos(2.2 * (j - 5.5)) - np.cos(2.2 * (i - 3.5)) * np.cos(1.3 * (j - 5.5))
                if abs(f) < 0.16 and lit[3 + j, left + i]:
                    out[3 + j, left + i] = [255, 224, 160, 245]
    for j in range(44):
        t = j / 43.0
        for i in range(32):
            side = min(i % 8, 7 - i % 8)
            c = body[(20 + j) % 64, i] * 1.0
            a = 190.0
            if side == 0:
                c, a = gold * 0.9, 215.0
            elif j % 11 in (0, 1):
                c, a = (gold * 0.9 if j % 11 == 0 else deep), 225.0
            out[20 + j, i] = [*np.clip(c, 0, 255), a * (1 - t) ** 0.8]
    return out


def steel(img):
    """The hands of a Sword Summoner: gauntlets. Plates on the back and the fingers, rivets, leather in the palm, a worn edge.

    The arm is the strip 32x44 at 0,20, as it is for the others.
    """
    rng = np.random.default_rng(20261128)
    out = np.zeros_like(img)
    lit = img[..., 3] > 0
    bright = img[..., :3].mean(axis=-1)
    edge = np.clip((bright - 178.0) / 42.0, 0.0, 1.0)[..., None]
    dark = np.array([34, 38, 46], float)
    plate = np.array([112, 121, 134], float)
    worn = np.array([206, 214, 224], float)
    brass = np.array([168, 132, 74], float)
    leather = np.array([84, 56, 38], float)
    brushed = rng.random((64, 64))
    for _ in range(3):
        brushed = (brushed + 2 * np.roll(brushed, 1, 1) + 2 * np.roll(brushed, -1, 1)) / 5.0
    brushed = ((brushed - brushed.min()) / np.ptp(brushed))[..., None]
    body = dark + (plate - dark) * np.clip(brushed * 0.7 + 0.45, 0, 1)
    out[..., :3] = body * (1 - edge ** 1.5) + worn * edge ** 1.5
    out[..., 3] = np.where(lit, 252, 0)

    def put(x, y, colour):
        if 0 <= x < 64 and 0 <= y < 64 and lit[y, x]:
            out[y, x] = [*colour, 252]

    def seam(x, y, w):
        for i in range(w):
            put(x + i, y, dark * 0.7)
            put(x + i, y + 1, worn * 0.92)

    # The back of it (the face at 14,3): three lames and their rivets. The palm (3,3) is leather, stitched round.
    for row in (5, 8):
        seam(14, row, 8)
    for x in (14, 21):
        for y in (4, 7, 10):
            put(x, y, brass)
    for j in range(3, 12):
        for i in range(3, 11):
            grain = 0.75 + 0.4 * brushed[j, (i * 5 + j * 3) % 64, 0]
            rim = i in (3, 10) or j in (3, 11)
            put(i, j, leather * grain if not rim else (plate * 0.7 if (i + j) % 2 else dark))
    # Lames round the wrist, and a lame to each joint of a finger.
    for x in range(18):
        for y in range(15, 19):
            put(x, y, plate * (0.95, 0.62, 0.8, 0.5)[y - 15])
    for u in (24, 34):
        seam(u, 4, 8)
        for i in range(8):
            put(u + i, 2, worn * 0.96)
    # The arm: a vambrace, which is gone at its other end.
    for j in range(44):
        t = j / 43.0
        for i in range(32):
            side = min(i % 8, 7 - i % 8)
            c = body[(20 + j) % 64, i] * 1.0
            if side == 0:
                c = worn * 0.85
            elif j % 9 == 0:
                c = dark
            elif j % 9 == 1:
                c = worn * 0.8
            if side == 1 and j % 9 == 4:
                c = brass
            out[20 + j, i] = [*np.clip(c, 0, 255), 245.0 * (1 - t) ** 0.8]
    return out


def wood(img):
    """The hands of a Puppeteer: pale maple, pegged and jointed, and a brass thimble on every finger. At 48,48 is 8x8 of the brass."""
    rng = np.random.default_rng(20261129)
    out = np.zeros_like(img)
    lit = img[..., 3] > 0
    bright = img[..., :3].mean(axis=-1)
    shade = np.clip((bright - 120.0) / 120.0, 0.0, 1.0)[..., None]
    dark = np.array([92, 58, 32], float)
    pale = np.array([226, 186, 132], float)
    top = np.array([246, 217, 170], float)
    brass = np.array([188, 142, 62], float)
    bright_brass = np.array([252, 226, 150], float)
    # Grain runs the length of it.
    grain = rng.random((64, 64))
    for _ in range(4):
        grain = (grain + 2 * np.roll(grain, 1, 0) + 2 * np.roll(grain, -1, 0)) / 5.0
    grain = ((grain - grain.min()) / np.ptp(grain))[..., None]
    lines = (grain > 0.72) | (grain < 0.16)
    body = pale * (0.80 + 0.26 * grain)
    body = np.where(lines, body * 0.84, body)
    out[..., :3] = np.clip(body * (0.72 + 0.28 * shade) + (top - pale) * shade ** 3, 0, 255)
    out[..., 3] = np.where(lit, 255, 0)

    def put(x, y, colour):
        if 0 <= x < 64 and 0 <= y < 64 and lit[y, x]:
            out[y, x] = [*np.clip(colour, 0, 255), 255]

    def metal(x, y, row):
        put(x, y, (brass, bright_brass, brass * 0.72)[row % 3] * (1.06 if x % 2 else 0.94))

    # A joint at the root of every half of a finger, and a thimble on the far half of it.
    for u in (24, 34):
        for i in range(8):
            put(u + i, 2, dark * (1.15 if i % 2 else 0.9))
    for i in range(8):
        for row in (3, 4, 5):
            metal(34 + i, row, row - 3)
        for row in (0, 1):
            put(34 + i, row, bright_brass * 0.93)
    for j in (0, 1):
        for i in (2, 3):
            put(34 + i, j, dark)
    # The back of it (14,3): pegs at the knuckles, and a cross let into it where the strings would be. The palm (3,3): a hollow.
    for x in (15, 17, 18, 20):
        put(x, 10, dark)
        put(x, 11, top)
    for i in range(6):
        put(15 + i, 6, dark * 1.3)
    for j in range(5):
        put(17, 4 + j, dark * 1.3)
        put(18, 4 + j, dark * 1.1)
    for j in range(5, 10):
        for i in range(5, 9):
            put(i, j, pale * (0.66 + 0.1 * grain[j, i, 0]))
    # A ball in a socket for a wrist, and a ring of brass above it.
    for x in range(18):
        put(x, 15, brass if x % 3 else bright_brass)
        put(x, 16, dark * 0.85)
        put(x, 17, pale * 0.86)
        put(x, 18, dark * 0.7)
    # The arm: a turned rod, gone at its other end.
    for j in range(44):
        t = j / 43.0
        for i in range(32):
            side = min(i % 8, 7 - i % 8)
            c = body[(20 + j) % 64, i] * (0.72 + 0.1 * side)
            if j % 14 == 0:
                c = brass
            elif j % 14 == 1:
                c = dark
            out[20 + j, i] = [*np.clip(c, 0, 255), 250.0 * (1 - t) ** 0.8]
    for j in range(8):
        for i in range(8):
            c = brass * (1.12 - 0.07 * j) if 0 < i < 7 and 0 < j < 7 else brass * 0.62
            out[48 + j, 48 + i] = [*np.clip(bright_brass if (i, j) in ((2, 1), (2, 2), (3, 1)) else c, 0, 255), 255]
    return out


def main():
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    img = hand()
    for name, drawn in (("hand", img), ("hand_rend", glass(img)), ("hand_reap", spirit(img)), ("hand_resound", bell(img)), ("hand_steel", steel(img)), ("hand_puppet", wood(img))):
        path = os.path.join(os.path.dirname(OUT), name + ".png")
        Image.fromarray(drawn.astype(np.uint8), "RGBA").save(path)
        print("wrote", os.path.normpath(path))


if __name__ == "__main__":
    main()
