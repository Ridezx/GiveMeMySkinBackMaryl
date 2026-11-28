"""Draws the Sandman compound's vault door and its key.

  textures/block/vault_door_top.png, vault_door_bottom.png  (16x16 each: one 16x32 door split in two)
  textures/item/vault_door.png, vault_key.png               (16x16)

A heavy gunmetal door: a riveted frame, a raised panel, a spoked handle wheel across the middle, a keyhole under it.
Run: python3 art/tools/vault_textures.py  (needs Pillow)
"""
import math
import os
import random

from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), "..", "..", "src", "main", "resources", "assets", "horrormod", "textures")
STEEL = [(44, 48, 54), (56, 61, 68), (70, 76, 84), (88, 95, 104), (112, 120, 130)]
RUST = (92, 58, 40)
BLACK = (14, 15, 17)


def door():
    rnd = random.Random(7)
    img = Image.new("RGBA", (16, 32))
    px = img.load()
    for x in range(16):
        for y in range(32):
            edge = x in (0, 15) or y in (0, 31)
            frame = x in (1, 2, 13, 14) or y in (1, 2, 29, 30)
            c = STEEL[0] if edge else STEEL[1] if frame else STEEL[2]
            if not edge and not frame and (x == 3 or y == 3):
                c = STEEL[3]                                        # (the panel's lit edge)
            if not edge and not frame and (x == 12 or y == 28):
                c = STEEL[1]
            n = rnd.randint(-5, 5)
            c = tuple(max(0, min(255, v + n)) for v in c)
            if rnd.random() < 0.04:
                c = RUST
            px[x, y] = c + (255,)
    for x in (1, 14):                                               # rivets down the frame
        for y in range(4, 30, 5):
            px[x, y] = STEEL[4] + (255,)
    for y in (1, 30):
        for x in range(4, 13, 4):
            px[x, y] = STEEL[4] + (255,)
    cx, cy = 7.5, 14.5                                              # the handle wheel
    for x in range(16):
        for y in range(32):
            d = math.hypot(x - cx, y - cy)
            a = math.atan2(y - cy, x - cx)
            if 4.4 < d <= 5.1:
                px[x, y] = BLACK + (255,)
            elif 3.4 <= d <= 4.4:
                px[x, y] = ((150, 158, 168) if y < cy else STEEL[4]) + (255,)
            elif d < 3.4 and abs(math.sin(a * 2)) < 0.3:
                px[x, y] = STEEL[4] + (255,)
            elif d < 3.4:
                px[x, y] = STEEL[1] + (255,)
            if d < 1.2:
                px[x, y] = STEEL[4] + (255,)
    for y, w in ((21, 1), (22, 1), (23, 0)):                        # the keyhole
        for x in range(7 - w, 9 + w):
            px[x, y] = BLACK + (255,)
    return img


def key():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    iron, dark, light = (120, 124, 130), (66, 70, 76), (176, 182, 188)
    for x in range(16):                                             # the bow: a ring at the top left
        for y in range(16):
            d = math.hypot(x - 4.5, y - 4.5)
            if 2.0 <= d <= 3.6:
                px[x, y] = (light if x + y < 9 else iron) + (255,)
            elif 3.6 < d <= 4.2:
                px[x, y] = dark + (255,)
    for i in range(7, 14):                                          # the shank, down to the right
        px[i, i] = iron + (255,)
        px[i + 1, i] = dark + (255,)
        px[i, i - 1] = light + (255,)
    for x, y in ((12, 14), (13, 15), (11, 15), (14, 11), (15, 12), (15, 10)):   # the bit
        px[x, y] = dark + (255,)
    for x, y in ((12, 15), (14, 12), (13, 12)):
        px[x, y] = iron + (255,)
    px[1, 3] = (140, 30, 30, 255)                                   # (a tag of red cord on the ring)
    px[0, 4] = (110, 22, 22, 255)
    return img


def main():
    d = door()
    d.crop((0, 0, 16, 16)).save(os.path.join(ROOT, "block", "vault_door_top.png"))
    d.crop((0, 16, 16, 32)).save(os.path.join(ROOT, "block", "vault_door_bottom.png"))
    item = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    item.paste(d.resize((8, 16), Image.NEAREST), (4, 0))
    item.save(os.path.join(ROOT, "item", "vault_door.png"))
    key().save(os.path.join(ROOT, "item", "vault_key.png"))


if __name__ == "__main__":
    main()
