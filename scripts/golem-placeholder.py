"""Placeholder body for the attuned golem, until the real model is made in Blockbench.

Writes the three files the renderer reads, in the contract the real export must keep:
  assets/magical/models/entity/golem/golem.geo.json   Bedrock entity geometry, Box UV, feet at y 0, front -Z
  assets/magical/textures/entity/golem/golem.png       greyscale stone: the renderer tints it per attribute
  assets/magical/textures/entity/golem/golem_glow.png  drawn full bright in the attribute's light; clear elsewhere
Bones (every one optional to the code): body, head, arm_left, arm_right, leg_left, leg_right, core.
An attribute may have its own body as golem_<attribute>.geo.json with its own two textures.
Run from the project root: python scripts/golem-placeholder.py"""
import json, os, random, struct, zlib

ROOT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "magical")
MODELS = os.path.join(ROOT, "models", "entity", "golem")
TEXTURES = os.path.join(ROOT, "textures", "entity", "golem")
SIZE = 128
CLEAR = (0, 0, 0, 0)
GLOW = (255, 255, 255, 255)

# name, parent, pivot, cube origin, cube size, uv
PARTS = [
    ("body", None, [0, 15, 0], None, None, None),
    ("waist", "body", None, [-5, 15, -3.5], [10, 6, 7], [60, 0]),
    ("chest", "body", None, [-9, 21, -6], [18, 13, 11], [0, 0]),
    ("core", "body", [0, 27.5, -6], [-2.5, 25, -7.5], [5, 5, 2], [96, 0]),
    ("head", "body", [0, 34, -1], [-4, 33, -6.5], [8, 9, 8], [60, 14]),
    ("arm_right", "body", [-10.5, 32, 0], [-14, 8, -3], [6, 25, 6], [0, 26]),
    ("arm_left", "body", [10.5, 32, 0], [8, 8, -3], [6, 25, 6], [24, 26]),
    ("leg_right", None, [-4.5, 15, 0], [-7.5, 0, -3], [6, 15, 6], [48, 32]),
    ("leg_left", None, [4.5, 15, 0], [1.5, 0, -3], [6, 15, 6], [72, 32]),
]


def png(path, pixels):
    raw = b"".join(b"\x00" + b"".join(struct.pack("BBBB", *pixels[y][x]) for x in range(SIZE)) for y in range(SIZE))

    def chunk(kind, data):
        return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data) & 0xFFFFFFFF)

    with open(path, "wb") as out:
        out.write(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", SIZE, SIZE, 8, 6, 0, 0, 0))
                  + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))


def faces(u, v, w, h, d):
    """Box UV, Bedrock order: top, bottom, then the four sides with the front (-Z) second."""
    return {
        "top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d),
        "right": (u, v + d, d, h), "front": (u + d, v + d, w, h),
        "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h),
    }


def geometry():
    bones = []
    for name, parent, pivot, origin, size, uv in PARTS:
        if name in ("waist", "chest"):
            continue
        bone = {"name": name, "pivot": pivot}
        if parent:
            bone["parent"] = parent
        cubes = []
        if name == "body":
            for sub in ("waist", "chest"):
                part = next(p for p in PARTS if p[0] == sub)
                cubes.append({"origin": part[3], "size": part[4], "uv": part[5]})
        else:
            cubes.append({"origin": origin, "size": size, "uv": uv})
        bone["cubes"] = cubes
        bones.append(bone)
    return {"format_version": "1.12.0", "minecraft:geometry": [{"description": {
        "identifier": "geometry.golem", "texture_width": SIZE, "texture_height": SIZE,
        "visible_bounds_width": 3, "visible_bounds_height": 4, "visible_bounds_offset": [0, 1.5, 0]}, "bones": bones}]}


def stone(rng):
    body = [[CLEAR for _ in range(SIZE)] for _ in range(SIZE)]
    glow = [[CLEAR for _ in range(SIZE)] for _ in range(SIZE)]
    for name, _, _, origin, size, uv in PARTS:
        if size is None:
            continue
        w, h, d = (int(round(s)) for s in size)
        for face, (fx, fy, fw, fh) in faces(uv[0], uv[1], w, h, d).items():
            shade = {"top": 22, "bottom": -30, "front": 8, "back": -8, "left": -4, "right": -4}[face]
            for y in range(fh):
                for x in range(fw):
                    g = 160 + shade + rng.randint(-18, 18)
                    # Seams between hewn blocks every few pixels, and a dark rim on every face.
                    if (y + (x // 6) * 3) % 7 == 0 and rng.random() < 0.8:
                        g -= 26
                    if x == 0 or y == 0 or x == fw - 1 or y == fh - 1:
                        g -= 22
                    g = max(30, min(235, g))
                    body[fy + y][fx + x] = (g, g, g, 255)
            if face != "front":
                continue
            # A crack or two across every front face.
            for _ in range(1 + fw * fh // 160):
                cx, cy = rng.randrange(fw), rng.randrange(fh)
                for _ in range(rng.randint(4, 9)):
                    if 0 <= cx < fw and 0 <= cy < fh:
                        body[fy + cy][fx + cx] = (78, 78, 78, 255)
                    cx += rng.choice((-1, 0, 1))
                    cy += 1
            if name == "head":
                for ex in (1, fw - 3):
                    for ey in (3,):
                        for dx in range(2):
                            glow[fy + ey][fx + ex + dx] = GLOW
                            body[fy + ey][fx + ex + dx] = (235, 235, 235, 255)
            if name == "core":
                for y in range(fh):
                    for x in range(fw):
                        glow[fy + y][fx + x] = GLOW
                        body[fy + y][fx + x] = (235, 235, 235, 255)
            if name == "chest":
                # Runes radiating from the core, which sits in the middle of the chest's front.
                mx, my = fw // 2, fh // 2 + 1
                for dx, dy in ((1, 0), (-1, 0), (1, -1), (-1, -1)):
                    x, y = mx + dx * 4, my + dy * 3
                    for _ in range(4):
                        if 0 < x < fw - 1 and 0 < y < fh - 1:
                            glow[fy + y][fx + x] = GLOW
                            body[fy + y][fx + x] = (220, 220, 220, 255)
                        x += dx
                        y += dy if dy else 0
            if name in ("arm_left", "arm_right"):
                # A band of light round the knuckles.
                for x in range(1, fw - 1):
                    glow[fy + fh - 4][fx + x] = GLOW
            if name in ("leg_left", "leg_right"):
                for y in range(4, fh - 4, 3):
                    glow[fy + y][fx + fw // 2] = GLOW
    return body, glow


def main():
    os.makedirs(MODELS, exist_ok=True)
    os.makedirs(TEXTURES, exist_ok=True)
    with open(os.path.join(MODELS, "golem.geo.json"), "w", encoding="utf-8", newline="\n") as out:
        json.dump(geometry(), out, indent=2)
        out.write("\n")
    body, glow = stone(random.Random(1213))
    png(os.path.join(TEXTURES, "golem.png"), body)
    png(os.path.join(TEXTURES, "golem_glow.png"), glow)
    print("wrote golem.geo.json, golem.png, golem_glow.png")


if __name__ == "__main__":
    main()
