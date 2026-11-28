"""The Crank's (the mod's jack-in-the-box's) 3D texture, after its icon: textures/item/crank_box.png (16x16: the box's
sides with yellow spots, the lid's top and sides, the dark red foot, the crank's metal). The 3D box itself is built in
code by client/CrankItemRenderer (so its lid, crank and jack can move), which uses these regions; models/item/crank.json
sends everything but the inventory (which keeps the flat icon, textures/item/crank.png) to it.

Run: python3 art/tools/crank_model.py   (needs Pillow)
"""
import os

from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources", "assets", "horrormod")
RED, RED_DARK, RED_LIGHT = (196, 50, 46), (122, 24, 24), (214, 74, 64)
BLUE, BLUE_DARK, BLUE_LIGHT = (62, 102, 186), (40, 66, 132), (96, 136, 212)
YELLOW, GREY, GREY_DARK, GREY_LIGHT = (236, 200, 74), (150, 150, 156), (96, 96, 104), (196, 196, 202)


def texture():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    for y in range(8):                                       # a side: red, edged darker, yellow spots (rows 0-7, cols 0-7)
        for x in range(8):
            px[x, y] = RED_DARK if x in (0, 7) or y == 7 else RED_LIGHT if y == 0 else RED
    for x, y in ((2, 2), (5, 4), (2, 5), (5, 1)):
        px[x, y] = YELLOW
    px[3, 2] = YELLOW
    for y in range(8):                                       # the lid's top (cols 8-15, rows 0-7)
        for x in range(8, 16):
            px[x, y] = BLUE_DARK if x in (8, 15) or y in (0, 7) else BLUE_LIGHT if (x + y) % 5 == 0 else BLUE
    for x in range(16):                                      # the lid's sides (row 8), the foot (row 9)
        px[x, 8] = BLUE_DARK if x % 8 == 0 else BLUE
        px[x, 9] = RED_DARK
    for y in range(10, 16):                                  # the crank's metal (cols 0-3)
        for x in range(4):
            px[x, y] = GREY_LIGHT if x == 0 else GREY_DARK if x == 3 else GREY
    path = os.path.join(ROOT, "textures", "item", "crank_box.png")
    img.save(path)
    print("wrote", path)


if __name__ == "__main__":
    texture()
