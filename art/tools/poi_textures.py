"""Draws the textures for the points of interest built in code (first versions; all can be painted over by hand):

  block/wingback_leather.png, wingback_tufted.png   the unnamed man's chair: dark glossy brown leather, and its back
                                                    deep-buttoned in diamonds with brass studs along the edge
  block/wingback_stained.png                        the same buttoned leather soaked with his blood (its seat and back)
  block/mirror.png                                  a mirror that doesn't reflect: a dark wood frame round flat,
                                                    dead grey glass
  block/toy_gun_mount.png                           the Toy Gun's trophy plaque: dark wood with a bevelled edge
  entity/bus.png                                    the buses' paint: near-white with grime (BusRenderer tints it)
  block/arena_portal.png, arena_exit.png (+ .mcmeta) the Best Warden's arena's ways in (dust and lamplight swirling)
                                                    and out (a cold pale swirl), 12 frames each

Run: python3 art/tools/poi_textures.py  (needs Pillow)
"""
import math
import os
import random

from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), "..", "..", "src", "main", "resources", "assets", "horrormod", "textures")


def clamp(c):
    return tuple(max(0, min(255, int(v))) for v in c)


def leather(seed):
    rnd = random.Random(seed)
    img = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            base = 58 + rnd.randint(-6, 6) + (10 if (x + y * 3) % 11 == 0 else 0)
            img.putpixel((x, y), clamp((base, base * 0.55, base * 0.32)) + (255,))
    return img


def tufted():
    img = leather(2)
    for x in range(16):
        for y in range(16):
            u, v = (x + y) % 8, (x - y) % 8
            r, g, b, a = img.getpixel((x, y))
            if u == 0 or v == 0:
                img.putpixel((x, y), clamp((r * 0.6, g * 0.6, b * 0.6)) + (255,))      # (the creases)
            elif u == 4 and v == 4:
                img.putpixel((x, y), (30, 16, 10, 255))                            # (a button)
            elif u in (2, 3) and v in (2, 3):
                img.putpixel((x, y), clamp((r * 1.25, g * 1.25, b * 1.2)) + (255,))   # (the shine on each puff)
    for i in range(0, 16, 2):
        img.putpixel((i, 0), (176, 140, 60, 255))
        img.putpixel((i, 15), (176, 140, 60, 255))
    return img


def stained():
    """The buttoned leather with blood soaked into it, darkest where it pools, in runs down from the top."""
    img = tufted()
    rnd = random.Random(9)
    pools = [(rnd.uniform(2, 14), rnd.uniform(3, 13), rnd.uniform(2.5, 5.5)) for _ in range(4)]
    runs = [rnd.randint(0, 15) for _ in range(5)]
    for x in range(16):
        for y in range(16):
            r, g, b, a = img.getpixel((x, y))
            k = 0.0
            for px, py, pr in pools:
                d = math.hypot(x - px, y - py)
                k = max(k, 1.0 - d / pr + rnd.uniform(-0.15, 0.15))
            if x in runs and y < 12 + (x % 4):
                k = max(k, 0.55)
            k = max(0.0, min(1.0, k))
            if k > 0:
                wet = (92, 8, 10) if k > 0.6 else (70, 14, 12)
                img.putpixel((x, y), clamp((r + (wet[0] - r) * k, g + (wet[1] - g) * k, b + (wet[2] - b) * k)) + (255,))
    return img


def mirror():
    rnd = random.Random(3)
    img = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            if x < 2 or x > 13 or y < 2 or y > 13:
                w = 52 + rnd.randint(-5, 5) + (14 if x in (0, 15) or y in (0, 15) else 0)
                c = (w, w * 0.62, w * 0.38)
            else:
                g = 118 + rnd.randint(-3, 3) - abs(x - 7.5) * 1.5
                c = (g, g + 4, g + 10)
            img.putpixel((x, y), clamp(c) + (255,))
    return img


def plaque():
    rnd = random.Random(4)
    img = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            edge = min(x, y, 15 - x, 15 - y)
            w = 50 + rnd.randint(-4, 4) + (18 if edge == 1 else 0) - (10 if edge == 0 else 0)
            img.putpixel((x, y), clamp((w, w * 0.6, w * 0.36)) + (255,))
    return img


def paint():
    rnd = random.Random(5)
    img = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            g = 236 + rnd.randint(-14, 8) - (10 if y > 11 else 0)
            img.putpixel((x, y), clamp((g, g, g)) + (255,))
    return img


def swirl(colours, frames=12):
    img = Image.new("RGBA", (16, 16 * frames))
    for f in range(frames):
        t = f / frames * 2 * math.pi
        for x in range(16):
            for y in range(16):
                dx, dy = x - 7.5, y - 7.5
                r = math.hypot(dx, dy)
                a = math.atan2(dy, dx)
                s = (math.sin(a * 3 + r * 0.9 - t) + 1) / 2
                k = min(len(colours) - 1, int(s * len(colours)))
                c = colours[k]
                fade = max(0.55, 1 - r / 14)
                img.putpixel((x, y + 16 * f), clamp((c[0] * fade, c[1] * fade, c[2] * fade)) + (200,))
    return img


def save(img, path, animated=False):
    full = os.path.join(ROOT, path)
    img.save(full)
    if animated:
        with open(full + ".mcmeta", "w") as f:
            f.write('{\n  "animation": {\n    "frametime": 3,\n    "interpolate": true\n  }\n}\n')


def main():
    save(leather(1), "block/wingback_leather.png")
    save(tufted(), "block/wingback_tufted.png")
    save(stained(), "block/wingback_stained.png")
    save(mirror(), "block/mirror.png")
    save(plaque(), "block/toy_gun_mount.png")
    os.makedirs(os.path.join(ROOT, "entity"), exist_ok=True)
    save(paint(), "entity/bus.png")
    save(swirl([(60, 34, 12), (140, 86, 30), (214, 160, 70), (250, 214, 130)]), "block/arena_portal.png", True)
    save(swirl([(20, 30, 46), (70, 100, 130), (150, 190, 210), (230, 240, 245)]), "block/arena_exit.png", True)


if __name__ == "__main__":
    main()
