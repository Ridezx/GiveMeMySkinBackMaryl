"""Paints the unnamed man as a child (in his chair in Avolition): textures/entity/unnamed_child.png.

A 64x64 skin in the vanilla player layout (classic arms; client/UnnamedChildRenderer draws it on the player model with
a child's proportions). A first version until there's a reference: pale skin, untidy dark brown hair, a washed-out
grey-blue jumper too big for him (long sleeves, ribbed hem), dark trousers, white socks, no shoes. The overlay layers
are left empty.

Run: python3 art/tools/unnamed_child_texture.py [--preview out.png]   (needs Pillow)
"""
import os
import random
import sys

from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), "..", "..", "src", "main", "resources", "assets", "horrormod")
rng = random.Random(7)

SKIN = (226, 190, 166)
SKIN_SHADE = (204, 166, 142)
HAIR = (62, 42, 30)
HAIR_LIGHT = (84, 58, 40)
JUMPER = (112, 128, 146)
JUMPER_DARK = (92, 106, 122)
TROUSERS = (48, 46, 54)
SOCK = (222, 220, 214)


def jitter(c, amount=6):
    d = rng.randint(-amount, amount)
    return tuple(max(0, min(255, v + d)) for v in c) + (255,)


def fill(img, x0, y0, x1, y1, colour, amount=6):
    for y in range(y0, y1):
        for x in range(x0, x1):
            img.putpixel((x, y), jitter(colour, amount))


def box(img, ox, oy, w, h, d, colour_fn):
    """A model part's six faces, from its texture origin (vanilla layout), colour_fn(face, x, y) per pixel."""
    faces = {
        "top": (ox + d, oy, w, d), "bottom": (ox + d + w, oy, w, d),
        "right": (ox, oy + d, d, h), "front": (ox + d, oy + d, w, h),
        "left": (ox + d + w, oy + d, d, h), "back": (ox + d + w + d, oy + d, w, h),
    }
    for face, (fx, fy, fw, fh) in faces.items():
        for y in range(fh):
            for x in range(fw):
                c = colour_fn(face, x, y, fw, fh)
                if c is not None:
                    img.putpixel((fx + x, fy + y), jitter(c, 5))


def head(face, x, y, w, h):
    if face == "top":
        return HAIR_LIGHT if (x + y) % 3 == 0 else HAIR
    if face == "bottom":
        return SKIN_SHADE
    if face == "back":
        return HAIR if y < 6 or (y == 6 and x % 2 == 0) else SKIN_SHADE
    if face in ("right", "left"):
        if y < 2 or (y == 2 and x in (0, 1, 2, 3, 4, 5)) or (y < 5 and x > 4):
            return HAIR
        return SKIN_SHADE if y == 7 else SKIN
    # front: a ragged fringe, the eyes, a small mouth
    fringe = [2, 2, 1, 2, 2, 1, 2, 2]
    if y < fringe[x]:
        return HAIR
    if y == fringe[x] and x in (0, 7):
        return HAIR
    if y == 4 and x in (1, 2, 5, 6):
        return (238, 236, 232) if x in (1, 6) else (46, 34, 28)
    if y == 3 and x in (1, 2, 5, 6):
        return SKIN_SHADE
    if y == 6 and x in (3, 4):
        return (176, 118, 110)
    return SKIN


def body(face, x, y, w, h):
    if face == "top":
        return SKIN_SHADE if 2 <= x <= 5 and face == "top" and y < 2 else JUMPER
    if face == "bottom":
        return TROUSERS
    if y == 0 and face in ("front", "back") and 2 <= x <= 5:
        return JUMPER_DARK                                     # (the collar)
    if y >= h - 2:
        return JUMPER_DARK if x % 2 == 0 else JUMPER           # (the ribbed hem)
    return JUMPER


def arm(face, x, y, w, h):
    if face == "top":
        return JUMPER
    if face == "bottom":
        return SKIN
    if y >= h - 1:
        return SKIN                                            # (hands, out of the long sleeves)
    if y == h - 2:
        return JUMPER_DARK
    return JUMPER


def leg(face, x, y, w, h):
    if face == "top":
        return TROUSERS
    if face == "bottom":
        return SOCK
    if y >= h - 2:
        return SOCK
    return TROUSERS


def paint():
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    box(img, 0, 0, 8, 8, 8, head)
    box(img, 16, 16, 8, 12, 4, body)
    box(img, 40, 16, 4, 12, 4, arm)       # right arm
    box(img, 32, 48, 4, 12, 4, arm)       # left arm
    box(img, 0, 16, 4, 12, 4, leg)        # right leg
    box(img, 16, 48, 4, 12, 4, leg)       # left leg
    out = os.path.join(ROOT, "textures", "entity", "unnamed_child.png")
    img.save(out)
    print("wrote", out)
    if "--preview" in sys.argv:
        prev = sys.argv[sys.argv.index("--preview") + 1]
        img.resize((512, 512), Image.NEAREST).save(prev)
        print("wrote", prev)


if __name__ == "__main__":
    paint()
