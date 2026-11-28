"""The Torture dimension prison's own block textures.

    textures/block/padded_wall.png   the white padded wall: quilted cushions in a diamond tuft, each puffed out
                                     (lighter in the middle), the seams pressed in, a button where they cross
    textures/block/prison_exit.png (+ .mcmeta)  16x16, 12 frames: the way out, the round portal past the pier: a cold
                                     swirl of pale blue light (the Sandmen's flame) turning over deep navy
    textures/block/alcatraz_portal.png (+ .mcmeta)  16x16, 12 frames: the way in, the portal in a Sandman compound's
                                     evidence vault: the same swirl in a police light's red and blue, the two
                                     trading places as it turns, over near-black
    textures/block/deadrock_ore.png  Deadrock Ore: dark, pitted asteroid rock (smooth basalt and tuff greys) with jagged
                                     shards of Deadrock set in it: pale, ashen, bone-grey, a faint violet sheen
    textures/item/deadrock.png       Deadrock: a jagged broken shard of it, pale ashen grey with a violet sheen,
                                     dark cracks through it
    textures/item/meteorite_pickaxe.png  the Meteorite Pickaxe: a head of dark meteorite rock edged with pale Deadrock, on a
                                     dark wooden handle
Run: python3 art/tools/prison_textures.py   (needs Pillow; overwrites those files)
"""
import math, os
from PIL import Image

FRAMES = 12

HERE = os.path.dirname(os.path.abspath(__file__))
TEX = os.path.normpath(os.path.join(HERE, "..", "..", "src", "main", "resources", "assets", "horrormod", "textures", "block"))

def padded_wall():
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            u, v = (x + y) % 8, (x - y) % 8                 # the diamond grid (tiles across block edges)
            d = min(u, 8 - u, v, 8 - v)                    # how far from a seam
            if u == 0 and v == 0:
                c = (176, 172, 166)                        # a button
            elif d == 0:
                c = (204, 200, 194)                        # a seam
            else:
                k = 222 + d * 7                            # puffed out towards the middle
                c = (k, k - 2, k - 6)
            img.putpixel((x, y), c + (255,))
    return img

def exit_frame(f):
    img = Image.new("RGBA", (16, 16))
    t = f / FRAMES
    for y in range(16):
        for x in range(16):
            # bands of light swirling slowly round, tiling across the block's edges
            a, b = 2 * math.pi * x / 16, 2 * math.pi * y / 16
            wave = math.sin(a + 0.8 * math.sin(b + 2 * math.pi * t)) + math.sin(b + 0.8 * math.sin(a - 2 * math.pi * t))
            k = max(0.0, (wave + 2) / 4)                   # 0..1
            light = k ** 2.2
            c = (14 + 150 * light, 22 + 190 * light, 52 + 200 * light)
            img.putpixel((x, y), tuple(min(255, int(v)) for v in c) + (215,))
    return img

def portal_frame(f):
    img = Image.new("RGBA", (16, 16))
    t = f / FRAMES
    for y in range(16):
        for x in range(16):
            a, b = 2 * math.pi * x / 16, 2 * math.pi * y / 16
            wave = math.sin(a + 0.8 * math.sin(b + 2 * math.pi * t)) + math.sin(b + 0.8 * math.sin(a - 2 * math.pi * t))
            light = max(0.0, (wave + 2) / 4) ** 2.2
            red = 0.5 + 0.5 * math.sin(a - b + 2 * math.pi * t)   # (which of the two lights is here: they swap round)
            c = (12 + 230 * light * red, 8 + 30 * light, 20 + 235 * light * (1 - red))
            img.putpixel((x, y), tuple(min(255, int(v)) for v in c) + (215,))
    return img

def _h(x, y, k=0):
    h = (x * 374761393 + y * 668265263 + k * 2147483647) & 0xFFFFFFFF
    h = (h ^ (h >> 13)) * 1274126177 & 0xFFFFFFFF
    return (h & 0xFFFF) / 65535.0

SHARD = [(228, 222, 220), (204, 198, 204), (180, 172, 186), (150, 142, 160)]   # light to the violet-grey shadow

def deadrock_ore():
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            n = _h(x, y, 3)
            base = 44 + int(n * 18)                        # dark pitted rock
            c = (base, base, base + 4)
            if _h(x // 2, y // 2, 9) > 0.86:               # pits
                c = (30, 30, 34)
            img.putpixel((x, y), c + (255,))
    # the shards: jagged diagonal slivers
    shards = [((3, 2), (6, 5), (4, 7)), ((10, 3), (13, 4), (12, 7)), ((2, 10), (5, 12), (3, 14)), ((9, 10), (12, 13), (10, 14)), ((7, 6), (9, 8), (7, 9))]
    for (ax, ay), (bx, by), (cx, cy) in shards:
        for y in range(16):
            for x in range(16):
                # inside the triangle?
                d1 = (x - bx) * (ay - by) - (ax - bx) * (y - by)
                d2 = (x - cx) * (by - cy) - (bx - cx) * (y - cy)
                d3 = (x - ax) * (cy - ay) - (cx - ax) * (y - ay)
                if (d1 <= 0 and d2 <= 0 and d3 <= 0) or (d1 >= 0 and d2 >= 0 and d3 >= 0):
                    shade = min(3, int((x - ax + y - ay) / 2.5))   # lit from the top left
                    img.putpixel((x, y), SHARD[max(0, shade)] + (255,))
    return img

def deadrock_item():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    outline = [(7, 1), (10, 3), (13, 6), (12, 10), (9, 14), (5, 13), (3, 9), (4, 4)]
    def inside(x, y):
        c = False
        for i in range(len(outline)):
            (x1, y1), (x2, y2) = outline[i], outline[(i + 1) % len(outline)]
            if (y1 > y) != (y2 > y) and x < (x2 - x1) * (y - y1) / (y2 - y1) + x1:
                c = not c
        return c
    for y in range(16):
        for x in range(16):
            if inside(x + 0.5, y + 0.5):
                t = (x - 3) / 10 + (y - 1) / 13              # lit from the top left
                shade = SHARD[min(3, int(t * 2.2))]
                if (x + 2 * y) % 7 == 0 and 4 < x < 12:      # the dark cracks
                    shade = (96, 88, 104)
                img.putpixel((x, y), shade + (255,))
    for y in range(16):                                    # a dark edge
        for x in range(16):
            if img.getpixel((x, y))[3] == 0 and any(0 <= x + a < 16 and 0 <= y + b < 16 and img.getpixel((x + a, y + b))[3] == 255
                                                    and img.getpixel((x + a, y + b))[:3] != (40, 36, 46) for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                img.putpixel((x, y), (40, 36, 46, 255))
    return img

# the pickaxe, as a 16x16 grid: E edge (pale Deadrock), H head (dark rock), h head shade, W wood, w wood shade, D dark outline
PICK = [
    "................",
    "....DDDDDD......",
    "...DEEEEEEDD....",
    "..DEHHHHHHEED...",
    "...DDhhhhDHHED..",
    ".......DDWDhHED.",
    "........DWwDhED.",
    ".......DWwD.DED.",
    "......DWwD..DED.",
    ".....DWwD....D..",
    "....DWwD........",
    "...DWwD.........",
    "..DWwD..........",
    ".DWwD...........",
    ".DwD............",
    "..D.............",
]
PICK_COLOURS = {"E": (220, 214, 222), "H": (58, 56, 64), "h": (38, 36, 44), "W": (104, 78, 52), "w": (74, 54, 36), "D": (24, 22, 28)}

def meteorite_pickaxe():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(PICK):
        for x, ch in enumerate(row):
            if ch in PICK_COLOURS:
                img.putpixel((x, y), PICK_COLOURS[ch] + (255,))
    return img

if __name__ == "__main__":
    meteorite_pickaxe().save(os.path.join(TEX, "..", "item", "meteorite_pickaxe.png"))
    deadrock_ore().save(os.path.join(TEX, "deadrock_ore.png"))
    deadrock_item().save(os.path.join(TEX, "..", "item", "deadrock.png"))
    padded_wall().save(os.path.join(TEX, "padded_wall.png"))
    sheet = Image.new("RGBA", (16, 16 * FRAMES))
    for f in range(FRAMES):
        sheet.paste(exit_frame(f), (0, 16 * f))
    sheet.save(os.path.join(TEX, "prison_exit.png"))
    sheet = Image.new("RGBA", (16, 16 * FRAMES))
    for f in range(FRAMES):
        sheet.paste(portal_frame(f), (0, 16 * f))
    sheet.save(os.path.join(TEX, "alcatraz_portal.png"))

