"""Paints Avolition's textures: textures/environment/avolition_stone.png and fire_wall.png.

One tile of smooth cast concrete, 128x128, seamless, laid over every surface in Avolition by client/AvolitionScene
once every 4 blocks (so 32 pixels a block, drawn smoothed rather than as pixel art). Light grey, since the scene
colours and lights it: soft cloudy patches, fine grain and the odd pit, faint streaks, and a thin dark joint round
the edge with a pale lip beside it, so the floors read as large slabs.

fire_wall.png (256x256, seamless both ways) is the wall of fire along Avolition's right side, like the surface of the
sun rather than flames: white, its brightness in the alpha, as granules (bright cells with dark lanes between, like
the sun's granulation), larger soft patches over them, threads of plasma arching across (solar prominences) and
bright points; even all over. The client tints it and drifts it in two layers at different sizes and directions.

Run: python3 art/tools/avolition_textures.py   (needs Pillow)
"""
import math
import os
import random

from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), "..", "..", "src", "main", "resources", "assets", "horrormod")
SIZE = 128


def periodic_noise(rng, size, cells):
    """Smooth value noise that wraps round at the edges."""
    grid = [[rng.random() for _ in range(cells)] for _ in range(cells)]

    def at(x, y):
        fx, fy = x / size * cells, y / size * cells
        x0, y0 = int(fx) % cells, int(fy) % cells
        x1, y1 = (x0 + 1) % cells, (y0 + 1) % cells
        tx, ty = fx - int(fx), fy - int(fy)
        tx, ty = tx * tx * (3 - 2 * tx), ty * ty * (3 - 2 * ty)
        a = grid[y0][x0] + (grid[y0][x1] - grid[y0][x0]) * tx
        b = grid[y1][x0] + (grid[y1][x1] - grid[y1][x0]) * tx
        return a + (b - a) * ty
    return at


def stone():
    rng = random.Random(51)
    octaves = [(periodic_noise(rng, SIZE, 4), 0.5), (periodic_noise(rng, SIZE, 8), 0.3), (periodic_noise(rng, SIZE, 16), 0.15),
               (periodic_noise(rng, SIZE, 32), 0.08)]
    streak = periodic_noise(rng, SIZE, 6)
    img = Image.new("RGB", (SIZE, SIZE))
    px = img.load()
    for y in range(SIZE):
        for x in range(SIZE):
            n = sum(f(x, y) * w for f, w in octaves) / sum(w for _, w in octaves)
            v = 196 + (n - 0.5) * 34
            # faint vertical streaks (as if from rain long ago)
            v -= max(0.0, streak(x, y * 0.25) - 0.62) * 40
            # grain
            v += rng.uniform(-5, 5)
            if rng.random() < 0.012:
                v -= rng.uniform(25, 55)                      # pits
            # the joint round the edge, and the lip beside it
            edge = min(x, y, SIZE - 1 - x, SIZE - 1 - y)
            if edge == 0:
                v = v * 0.42
            elif edge == 1:
                v = min(255, v * 1.08)
            elif edge == 2:
                v = v * 0.97
            c = max(0, min(255, int(v)))
            px[x, y] = (c, c, min(255, c + 3))
    path = os.path.join(ROOT, "textures", "environment")
    os.makedirs(path, exist_ok=True)
    img.save(os.path.join(path, "avolition_stone.png"))
    print("wrote", os.path.join(path, "avolition_stone.png"))


def fire_wall():
    rng = random.Random(77)
    size = 256
    # the granules: a jittered grid of cell centres (wrapping round), each pixel's nearest and second-nearest
    cells = 18
    pts = [[((i + rng.random()) * size / cells, (j + rng.random()) * size / cells) for j in range(cells)] for i in range(cells)]
    patches = [(periodic_noise(rng, size, 4), 0.6), (periodic_noise(rng, size, 8), 0.4)]
    fine = periodic_noise(rng, size, 32)
    img = Image.new("RGBA", (size, size))
    px = img.load()
    a = [[0.0] * size for _ in range(size)]
    cs = size / cells
    for y in range(size):
        for x in range(size):
            ci, cj = int(x / cs), int(y / cs)
            d1 = d2 = 1e9
            for di in (-1, 0, 1):
                for dj in (-1, 0, 1):
                    i, j = (ci + di) % cells, (cj + dj) % cells
                    qx, qy = pts[i][j]
                    dx = (x - qx + size / 2) % size - size / 2
                    dy = (y - qy + size / 2) % size - size / 2
                    d = math.hypot(dx, dy)
                    if d < d1:
                        d1, d2 = d, d1
                    elif d < d2:
                        d2 = d
            lane = min(1.0, (d2 - d1) / (cs * 0.45))               # (0 in the dark lanes between granules)
            granule = 0.5 + 0.5 * lane ** 0.5 - 0.2 * (d1 / cs)
            patch = sum(f(x, y) * w for f, w in patches)
            a[y][x] = granule * (0.2 + 0.8 * patch ** 1.6) * (0.85 + 0.3 * fine(x, y))
    # threads of plasma arching across, and bright points
    for _ in range(26):
        x0, y0 = rng.random() * size, rng.random() * size
        ang = rng.random() * math.tau
        length = rng.uniform(25, 70)
        bend = rng.uniform(-0.7, 0.7)
        bright = rng.uniform(0.35, 0.8)
        steps = int(length * 2)
        for k in range(steps):
            t = k / steps
            th = ang + bend * (t - 0.5) * 2
            x = x0 + math.cos(th) * length * t
            y = y0 + math.sin(th) * length * t - math.sin(t * math.pi) * length * 0.25
            for oy in range(-2, 3):
                for ox in range(-2, 3):
                    w = math.exp(-(ox * ox + oy * oy) / 1.6) * bright * math.sin(t * math.pi)
                    xx, yy = int(x + ox) % size, int(y + oy) % size
                    a[yy][xx] = min(1.0, a[yy][xx] + w * 0.5)
    for _ in range(140):
        xx, yy = rng.randrange(size), rng.randrange(size)
        a[yy][xx] = min(1.0, a[yy][xx] + 0.5)
    # soften it a little (blurred tiled three by three, so it stays seamless)
    from PIL import ImageFilter
    alpha = Image.new("L", (size, size))
    alpha.putdata([max(0, min(255, int(a[y][x] * 255))) for y in range(size) for x in range(size)])
    big = Image.new("L", (size * 3, size * 3))
    for ox in range(3):
        for oy in range(3):
            big.paste(alpha, (ox * size, oy * size))
    alpha = big.filter(ImageFilter.GaussianBlur(1.2)).crop((size, size, size * 2, size * 2))
    for y in range(size):
        for x in range(size):
            px[x, y] = (255, 255, 255, alpha.getpixel((x, y)))
    path = os.path.join(ROOT, "textures", "environment", "fire_wall.png")
    img.save(path)
    print("wrote", path)


if __name__ == "__main__":
    stone()
    fire_wall()
