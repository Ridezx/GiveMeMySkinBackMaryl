"""Paints the signpost's textures, after the user's photo of an old footpath sign: weathered wood gone silver-grey,
its grain and cracks running along it, yellow-green lichen growing in patches.

- textures/block/signpost.png (64x64, the grain along u): what client/SignpostRenderer lays over the post and its arm.
- textures/item/signpost.png (16x16): the item's icon, a post with one pointed arm.

Run: python3 art/tools/signpost_texture.py   (needs Pillow)
"""
import os
import random

from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources", "assets", "horrormod",
                    "textures")


def noise(rng, size, cx, cy):
    """Smooth value noise, wrapping, cx cells across and cy down."""
    grid = [[rng.random() for _ in range(cx)] for _ in range(cy)]

    def at(x, y):
        fx, fy = x / size * cx, y / size * cy
        x0, y0 = int(fx) % cx, int(fy) % cy
        x1, y1 = (x0 + 1) % cx, (y0 + 1) % cy
        tx, ty = fx - int(fx), fy - int(fy)
        tx, ty = tx * tx * (3 - 2 * tx), ty * ty * (3 - 2 * ty)
        a = grid[y0][x0] + (grid[y0][x1] - grid[y0][x0]) * tx
        b = grid[y1][x0] + (grid[y1][x1] - grid[y1][x0]) * tx
        return a + (b - a) * ty
    return at


def wood(size=64, seed=12):
    rng = random.Random(seed)
    grain = noise(rng, size, 3, 22)          # (long along u: the grain)
    grain2 = noise(rng, size, 6, 40)
    tone = noise(rng, size, 4, 4)
    lichen = noise(rng, size, 7, 7)
    lichen_fine = noise(rng, size, 16, 16)
    cracks = {rng.randrange(size) for _ in range(5)}
    img = Image.new("RGB", (size, size))
    px = img.load()
    for y in range(size):
        for x in range(size):
            g = grain(x, y) * 0.6 + grain2(x, y) * 0.4
            v = 0.55 + (tone(x, y) - 0.5) * 0.25 + (g - 0.5) * 0.35
            r, gr, b = 150 * v / 0.55, 140 * v / 0.55, 122 * v / 0.55      # (silvered, a little brown)
            if y in cracks and rng.random() < 0.85:                       # (cracks along the grain)
                r, gr, b = r * 0.55, gr * 0.55, b * 0.55
            l = lichen(x, y) * 0.7 + lichen_fine(x, y) * 0.3
            if l > 0.66:                                                  # lichen, in patches
                k = min(1.0, (l - 0.66) / 0.1) * (0.4 + 0.25 * rng.random())
                r, gr, b = r + (172 - r) * k, gr + (176 - gr) * k, b + (78 - b) * k
            r += rng.uniform(-6, 6)
            px[x, y] = tuple(max(0, min(255, int(c + rng.uniform(-4, 4)))) for c in (r, gr, b))
    path = os.path.join(ROOT, "block", "signpost.png")
    img.save(path)
    print("wrote", path)


def icon():
    rng = random.Random(3)
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    dark, mid, light, moss = (88, 80, 66, 255), (138, 128, 110, 255), (170, 160, 140, 255), (160, 168, 74, 255)
    for y in range(2, 16):                                   # the post
        px[7, y] = mid
        px[8, y] = dark
    px[7, 2] = px[8, 2] = light
    for x in range(3, 13):                                   # the arm, its point to the right
        px[x, 4] = light
        px[x, 5] = mid
        px[x, 6] = dark
    px[13, 5] = mid
    px[13, 4] = px[13, 6] = (0, 0, 0, 0)
    px[2, 4], px[2, 5], px[2, 6] = mid, dark, dark
    for x, y in ((5, 5), (10, 4), (7, 11), (8, 13)):         # lichen
        px[x, y] = moss
    path = os.path.join(ROOT, "item", "signpost.png")
    img.save(path)
    print("wrote", path)


if __name__ == "__main__":
    wood()
    icon()
