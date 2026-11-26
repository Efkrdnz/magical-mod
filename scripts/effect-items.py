"""Item sprites for the effect spawners (16x16, vanilla-style pixel art).

  unstable_core_spawner.png  a violet cube with a smaller cube turning inside it and a pale heart,
                             one corner slipped sideways: the Unstable Core's impossible geometry
  tower_aura_spawner.png     a dark crenellated tower in a column of teal flux

Run from the repository root: python scripts/effect-items.py
"""

import os

from PIL import Image

OUT = os.path.join("src", "main", "resources", "assets", "magical", "textures", "item")

CORE = [
    "................",
    "......kkkk......",
    "....kkVVVVkk....",
    "...kVVvvvvVVk...",
    "..kVvvPPPPvvVk..",
    "..kVvPpppppPvk..",
    ".kVvvPpHHppPvVk.",
    ".kVvvPpHWHpPvVk.",
    ".kVvvPpHHHpPvVk.",
    ".kVvvPpppppPvVk.",
    "..kVvPPPPPPvVk..",
    "..kVvvvvvvvvVkg.",
    "...kVVvvvvVVkg..",
    "....kkVVVVkk....",
    "......kkkk..g...",
    "................",
]

TOWER = [
    ".....a.....a....",
    "....aA.s.s.Aa...",
    "...aA.kskskAa...",
    "...aA.kssskAa...",
    "..aAt.kSssk.Aa..",
    "..aAt.kSwsk.tAa.",
    "..aAt.kSssk.tAa.",
    "..aA..kSssk.tAa.",
    "..aAt.kSssk..Aa.",
    "..aAt.kSwsk.tAa.",
    "..aAt.kSssk.tAa.",
    "..aA.kkSsskk.Aa.",
    "...aAkSSssskAa..",
    "...aAkSSssskAa..",
    "....akkkkkkka...",
    "................",
]

PALETTE = {
    ".": (0, 0, 0, 0),
    "k": (34, 18, 52, 255),     # outline
    "V": (98, 58, 168, 255),    # outer cube, dark face
    "v": (140, 96, 214, 255),   # outer cube, light face
    "P": (184, 156, 255, 255),  # inner cube edge
    "p": (120, 80, 196, 255),   # inner cube fill
    "H": (220, 206, 255, 255),  # heart
    "W": (255, 255, 255, 255),  # heart core
    "g": (184, 156, 255, 160),  # the slipped corner, a glitch
    "a": (40, 160, 168, 110),   # aura, faint
    "A": (90, 220, 214, 190),   # aura, bright edge
    "t": (150, 245, 236, 220),  # aura streak
    "S": (58, 56, 70, 255),     # tower stone, shadow side
    "s": (92, 90, 106, 255),    # tower stone, lit side
    "w": (120, 250, 240, 255),  # window glow
}


def draw(rows, name):
    image = Image.new("RGBA", (16, 16))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row.ljust(16, ".")[:16]):
            image.putpixel((x, y), PALETTE[ch])
    image.save(os.path.join(OUT, name))
    print("wrote", os.path.join(OUT, name))


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    draw(CORE, "unstable_core_spawner.png")
    draw(TOWER, "tower_aura_spawner.png")
