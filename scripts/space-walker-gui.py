"""Draws Space Walker's fold screen: a star-chart panel, its insets, buttons, tabs, waypoint cards
and a row of small icons, as GUI sprites (nine-sliced where they stretch). Run from the repo root:

    python scripts/space-walker-gui.py

and it rewrites assets/magical/textures/gui/sprites/space_walker/*.png (+ .mcmeta for the slices).
"""
import json
import math
import os

from PIL import Image

OUT = os.path.join("src", "main", "resources", "assets", "magical", "textures", "gui", "sprites", "space_walker")

CYAN = (136, 223, 255)
PALE = (216, 246, 255)
INK = (10, 20, 34)


def rgba(rgb, a=255):
    return rgb + (a,)


def save(image, name, border=None):
    image.save(os.path.join(OUT, name + ".png"))
    meta = os.path.join(OUT, name + ".png.mcmeta")
    if border is None:
        if os.path.exists(meta):
            os.remove(meta)
        return
    w, h = image.size
    with open(meta, "w", encoding="utf-8", newline="\n") as handle:
        json.dump({"gui": {"scaling": {"type": "nine_slice", "width": w, "height": h, "border": border, "stretch_inner": True}}},
                  handle, indent=4)
        handle.write("\n")


def box(size, fill, edge, light=None, shade=None):
    """A filled box with a one-pixel edge, and optionally a lit top row and a shaded bottom row."""
    w, h = size
    image = Image.new("RGBA", size, (0, 0, 0, 0))
    for y in range(h):
        for x in range(w):
            on_edge = x in (0, w - 1) or y in (0, h - 1)
            colour = edge if on_edge else fill
            if not on_edge and light and y == 1:
                colour = light
            if not on_edge and shade and y == h - 2:
                colour = shade
            image.putpixel((x, y), colour)
    return image


def panel():
    """The main frame: deep night, a double rule, and cyan corner brackets like a chart's registration marks."""
    size = 32
    image = box((size, size), rgba((11, 20, 36), 238), rgba((44, 74, 110)))
    for i in range(1, size - 1):
        for x, y in ((i, 2), (i, size - 3), (2, i), (size - 3, i)):
            if 2 <= x <= size - 3 and 2 <= y <= size - 3:
                image.putpixel((x, y), rgba((26, 46, 72)))
    for cx, cy, sx, sy in ((0, 0, 1, 1), (size - 1, 0, -1, 1), (0, size - 1, 1, -1), (size - 1, size - 1, -1, -1)):
        for k in range(7):
            for t in range(2):
                image.putpixel((cx + sx * k, cy + sy * t), rgba(CYAN))
                image.putpixel((cx + sx * t, cy + sy * k), rgba(CYAN))
        image.putpixel((cx + sx * 3, cy + sy * 3), rgba(PALE))
    return image


def inset():
    image = box((16, 16), rgba((7, 14, 26), 225), rgba((31, 53, 80)))
    for x in range(1, 15):
        image.putpixel((x, 1), rgba((4, 9, 18), 235))
    for y in range(1, 15):
        image.putpixel((1, y), rgba((4, 9, 18), 235))
    return image


def button(fill, edge, light, shade):
    return box((16, 16), rgba(fill), rgba(edge), rgba(light), rgba(shade))


def tab(fill, edge, light, underline=None):
    image = box((16, 16), rgba(fill), rgba(edge), rgba(light))
    if underline:
        for x in range(1, 15):
            image.putpixel((x, 14), rgba(underline))
            image.putpixel((x, 13), rgba(underline))
    return image


def card(fill, edge):
    image = box((16, 16), rgba(fill, 235), rgba(edge))
    return image


def icon(draw):
    """A 12x12 icon: the shape in pale cyan with a dark outline so it reads on any button."""
    side = 12
    shape = [[draw(x + 0.5 - side / 2.0, y + 0.5 - side / 2.0) for x in range(side)] for y in range(side)]
    image = Image.new("RGBA", (side, side), (0, 0, 0, 0))
    for y in range(side):
        for x in range(side):
            if shape[y][x]:
                image.putpixel((x, y), rgba(PALE if shape[y][x] == 1 else CYAN))
            elif any(0 <= x + dx < side and 0 <= y + dy < side and shape[y + dy][x + dx]
                     for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                image.putpixel((x, y), rgba(INK, 200))
    return image


def fold_icon(x, y):
    # an arrow leaving a dotted trail: where the fold goes
    if 0.5 <= x <= 4.5 and abs(y) <= 4.6 - (x - 0.5):
        return 1
    if -3.5 <= x <= 0.5 and abs(y) <= 1.0:
        return 1
    if x < -3.5 and abs(y) <= 1.0 and int(x + 6) % 2 == 0:
        return 2
    return 0


def portal_icon(x, y):
    r = math.hypot(x / 0.75, y)
    if 3.4 <= r <= 4.9:
        return 1
    if r <= 2.0:
        return 2
    return 0


def delete_icon(x, y):
    return 1 if (abs(x - y) <= 1.0 or abs(x + y) <= 1.0) and abs(x) <= 4.0 and abs(y) <= 4.0 else 0


def here_icon(x, y):
    # a map pin: a head with a hole and a point below it
    head = math.hypot(x, y + 1.5)
    if 1.5 < head <= 3.6:
        return 1
    if y > 1.0 and abs(x) <= (4.8 - y) * 0.7 and y <= 4.8:
        return 1
    return 0


def lock_icon(x, y):
    if 0.5 <= y <= 5.0 and abs(x) <= 4.0:
        return 2 if abs(x) <= 0.6 and 1.0 <= y <= 3.0 else 1
    shackle = math.hypot(x, min(0.0, y + 1.5))
    if y < 0.5 and 1.6 <= shackle <= 3.1:
        return 1
    return 0


def plus_icon(x, y):
    return 1 if (abs(x) <= 1.0 and abs(y) <= 4.0) or (abs(y) <= 1.0 and abs(x) <= 4.0) else 0


def minus_icon(x, y):
    return 1 if abs(y) <= 1.0 and abs(x) <= 4.0 else 0


def main():
    os.makedirs(OUT, exist_ok=True)
    save(panel(), "panel", border=8)
    save(inset(), "inset", border=3)
    save(button((23, 59, 88), (47, 108, 147), (44, 92, 128), (14, 38, 58)), "button", border=3)
    save(button((34, 89, 127), CYAN, (66, 130, 170), (20, 58, 86)), "button_hover", border=3)
    save(button((26, 36, 48), (42, 52, 66), (34, 46, 60), (20, 28, 38)), "button_disabled", border=3)
    save(button((106, 36, 48), (224, 96, 112), (140, 56, 70), (70, 22, 32)), "button_danger", border=3)
    save(tab((16, 32, 52), (38, 64, 94), (26, 46, 70)), "tab", border=3)
    save(tab((24, 56, 84), (70, 130, 170), (40, 82, 116), underline=CYAN), "tab_selected", border=3)
    save(tab((18, 22, 30), (36, 42, 52), (24, 28, 36)), "tab_locked", border=3)
    save(card((20, 38, 60), (38, 66, 98)), "card", border=3)
    save(card((28, 54, 84), (92, 168, 210)), "card_hover", border=3)
    icons = {"fold": fold_icon, "portal": portal_icon, "delete": delete_icon, "here": here_icon,
             "lock": lock_icon, "plus": plus_icon, "minus": minus_icon}
    for name, draw in icons.items():
        save(icon(draw), "icon_" + name)
    print("space walker gui:", 11, "slices,", len(icons), "icons")


if __name__ == "__main__":
    main()
