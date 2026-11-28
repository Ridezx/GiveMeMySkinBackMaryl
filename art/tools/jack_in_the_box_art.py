"""The jack-in-the-box's jacks, pixel art: textures/gui/jack/, drawn on the four sides of his head when he pops out of
the box in the hand (client/CrankItemRenderer):

- jack_happy.png (40x48): the jack for the good ending: a jester, round pale face, rosy cheeks, a big smile, eyes
  crinkled shut with joy, a two-pointed red and yellow hat with gold bells, a white ruff.
- jack_evil.png (40x48): the jack for the bad ending: the same jester gone wrong: grey-white face, black hollow eyes
  with red points in them, a wide jagged grin full of teeth, a hat of dark purple and black, torn, its bells dull.

Run: python3 art/tools/jack_in_the_box_art.py   (needs Pillow)
"""
import os

from PIL import Image, ImageDraw

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources", "assets", "horrormod",
                   "textures", "gui", "jack")


def jack(evil):
    img = Image.new("RGBA", (40, 48), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    hat_a, hat_b, bell = ((60, 24, 70), (24, 16, 28), (110, 100, 70)) if evil else ((206, 40, 40), (236, 196, 60), (250, 214, 90))
    skin, line = ((206, 206, 200), (20, 14, 16)) if evil else ((250, 224, 200), (70, 30, 30))
    # the hat: two points flopping out to the sides, a bell on each
    d.polygon([(8, 16), (2, 4), (12, 9), (20, 12)], fill=hat_a)
    d.polygon([(20, 12), (28, 9), (38, 4), (32, 16)], fill=hat_b)
    d.rectangle([9, 12, 31, 17], fill=hat_a)
    d.rectangle([20, 12, 31, 17], fill=hat_b)
    if evil:
        for x, y in ((5, 8), (11, 12), (30, 11), (35, 7)):       # (torn)
            d.point((x, y), fill=(0, 0, 0, 0))
    d.ellipse([0, 2, 4, 6], fill=bell)
    d.ellipse([36, 2, 40, 6], fill=bell)
    # the face
    d.ellipse([9, 15, 31, 37], fill=skin)
    if evil:
        d.ellipse([12, 21, 18, 27], fill=(8, 6, 8))
        d.ellipse([22, 21, 28, 27], fill=(8, 6, 8))
        d.point((15, 24), fill=(230, 30, 30))
        d.point((25, 24), fill=(230, 30, 30))
        d.polygon([(11, 29), (29, 29), (27, 34), (13, 34)], fill=(16, 8, 10))   # the grin
        for x in range(12, 29, 2):                                                # its teeth
            d.polygon([(x, 29), (x + 2, 29), (x + 1, 32)], fill=(232, 226, 210))
            d.polygon([(x, 34), (x + 2, 34), (x + 1, 31)], fill=(222, 214, 196))
        d.line([(10, 28), (12, 30)], fill=line)
        d.line([(30, 28), (28, 30)], fill=line)
    else:
        d.arc([12, 21, 18, 26], 200, 340, fill=line, width=1)                    # eyes crinkled shut with joy
        d.arc([22, 21, 28, 26], 200, 340, fill=line, width=1)
        d.ellipse([11, 26, 15, 29], fill=(240, 150, 150))                        # rosy cheeks
        d.ellipse([25, 26, 29, 29], fill=(240, 150, 150))
        d.chord([14, 26, 26, 34], 0, 180, fill=(150, 30, 40))                    # a big smile
        d.rectangle([16, 30, 24, 30], fill=(250, 240, 236))
        d.ellipse([18, 25, 22, 28], fill=(220, 60, 60))                          # a round red nose
    # the ruff
    for k in range(6):
        x = 8 + k * 4
        d.ellipse([x, 36, x + 6, 42], fill=(150, 146, 140) if evil else (246, 244, 236))
    # the body going down into the box
    d.rectangle([13, 41, 27, 47], fill=hat_a)
    d.rectangle([20, 41, 27, 47], fill=hat_b)
    img.save(os.path.join(OUT, "jack_evil.png" if evil else "jack_happy.png"))


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    jack(False)
    jack(True)
    print("wrote", OUT)
