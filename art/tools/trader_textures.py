"""The traders' skins: 64x64 in the vanilla villager / wandering trader layout (they use the villager model), each
painted from the user's reference.

    textures/entity/walter.png   Walter (from the reference: Walter White): bald, gold wire-rim glasses, a dark goatee
                                 and moustache flecked with grey; a green-grey pinstriped shirt over a white T-shirt,
                                 an open dark brown waist-length jacket, khaki trousers, tan suede desert boots
    textures/entity/frank.png    Frank (from the reference: Frank Lucas in his chinchilla coat): dark skin, a broad
                                 smile; a wide-brimmed grey fur hat; a long open grey chinchilla fur coat, streaked dark
                                 and light, with a deep fur collar; a pale blue pinstriped suit, a blue shirt, a silver
                                 tie; black shoes
    textures/entity/gustav.png   Gustav (from the references: Lil Peep): pale, a bleached buzz cut, hazel eyes, a half
                                 smile, stubble, a nose ring; ink on his face (on his right: 'Baby' across the brow, a
                                 skull at the temple, a star under the eye, a rose on the cheek) and neck; a black T-shirt under an open black jacket studded in gold
                                 down its front edges and beaded in gold and amber patterns over the shoulders and
                                 sleeves; black trousers and shoes
    textures/entity/peter.png    Peter (from the reference: Peter Popoff preaching): full dark hair swept to one side, a
                                 ruddy tan, a wide grin narrowing his dark eyes; a charcoal pinstriped suit,
                                 buttoned, a pale blue shirt and a pink tie (his microphone left out)
    textures/entity/bjorn.png    Bjorn (from the reference: Bjorn Andresen in a sailor suit): pale, wavy honey-blond hair
                                 to the jaw (the hat overlay gives it its volume), blue-grey eyes, a still, solemn
                                 face; a cream sailor suit, the navy collar edged with white stripes and its square flap
                                 down the back, a navy neckerchief; cream trousers, dark shoes
    textures/entity/king.png     King (from the reference: Rodney King speaking): dark skin, short tight black curls, a
                                 thick moustache curving down past the mouth, a grave face; a white shirt and a dusky
                                 pink paisley tie under an open slate-blue jacket with a broad charcoal band down its
                                 front edges; dark trousers, black shoes (the microphones left out)
    textures/entity/mother.png   Mother (from the reference: plain dress): fair and freckled, strawberry-blonde hair
                                 under a black bonnet (on the hat overlay) tied with a white ribbon and a black one,
                                 brown eyes, a tight half smile; a blue dress with puffed sleeves and a long skirt (the
                                 robe overlay) under a white apron; black shoes
Run: python3 art/tools/trader_textures.py [names] [--preview out.png]   (needs Pillow; overwrites those files)

The villager layout (cube: UV corner, width x height x depth; each cube's faces: top and bottom in the first row, then
right side, front, left side, back):
    head   (0, 0)   8x10x8       hat (overlay, a hood on the wandering trader) (32, 0) 8x10x8
    nose   (24, 0)  2x4x2        hat brim (30, 47) 16x16x1 (a flat ring round the head at brow height; empty unless the hat has one)
    body   (16, 20) 8x12x6       jacket (overlay, the robe) (0, 38) 8x20x6
    arms   (44, 22) 4x8x4 (both upper arms)    crossed forearms (40, 38) 8x4x4
    legs   (0, 22)  4x12x4 (both)
"""
import os, random, sys
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
TEX = os.path.normpath(os.path.join(HERE, "..", "..", "src", "main", "resources", "assets", "horrormod", "textures", "entity"))

def faces(u, v, w, h, d):
    """The faces of a cube laid out from (u, v): name -> (x0, y0, width, height)."""
    return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h),
            "front": (u + d, v + d, w, h), "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}

HEAD, HAT, NOSE = faces(0, 0, 8, 10, 8), faces(32, 0, 8, 10, 8), faces(24, 0, 2, 4, 2)
BODY, JACKET = faces(16, 20, 8, 12, 6), faces(0, 38, 8, 20, 6)
ARMS, FOREARMS, LEGS = faces(44, 22, 4, 8, 4), faces(40, 38, 8, 4, 4), faces(0, 22, 4, 12, 4)

class Skin:
    def __init__(self, seed):
        self.img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
        self.rnd = random.Random(seed)

    def px(self, x, y, c, jitter=6):
        v = self.rnd.randint(-jitter, jitter)
        self.img.putpixel((x, y), tuple(max(0, min(255, k + v)) for k in c[:3]) + (255,))

    def clear(self, x, y):
        self.img.putpixel((x, y), (0, 0, 0, 0))

    def face(self, f, fn, jitter=6):
        """Paints a face: fn(fx, fy, w, h) gives a colour (or None to leave it clear)."""
        x0, y0, w, h = f
        for fy in range(h):
            for fx in range(w):
                c = fn(fx, fy, w, h)
                if c is None:
                    self.clear(x0 + fx, y0 + fy)
                else:
                    self.px(x0 + fx, y0 + fy, c, jitter)

    def cube(self, fs, fn, jitter=6):
        for name, f in fs.items():
            self.face(f, lambda fx, fy, w, h, n=name: fn(n, fx, fy, w, h), jitter)

# ---------------------------------------------------------------- Walter
SKIN, SKIN_SHADE, SKIN_DARK, SKIN_LIGHT = (222, 172, 140), (198, 148, 118), (170, 120, 96), (236, 198, 170)
STUBBLE = (150, 122, 104)
BEARD, BEARD_DARK, BEARD_GREY = (92, 64, 46), (64, 44, 32), (138, 124, 112)
GOLD, WHITE, IRIS, BROW = (190, 162, 96), (232, 230, 222), (88, 58, 38), (104, 76, 58)
SHIRT, SHIRT_STRIPE, TEE = (72, 80, 62), (52, 58, 46), (226, 226, 216)
JACKET_C, JACKET_DARK, JACKET_LIGHT = (74, 52, 38), (54, 38, 28), (100, 74, 54)
KHAKI, KHAKI_SHADE, BOOT, BOOT_DARK, SOLE = (178, 154, 110), (150, 128, 90), (138, 100, 66), (106, 76, 50), (54, 42, 32)

def walter():
    s = Skin(7)

    def head(n, x, y, w, h):
        if n == "top":
            return SKIN_LIGHT if 2 <= x <= 4 and 2 <= y <= 4 else SKIN               # bald, a shine on the crown
        if n == "bottom":
            return BEARD if y < 3 and 1 <= x <= 6 else SKIN_SHADE                    # the beard under the chin
        if n == "back":
            return STUBBLE if y >= 6 else SKIN_SHADE if y >= 4 else SKIN             # a shadow of stubble low down
        if n in ("right", "left"):                                                    # the sides: an ear, the temples
            front = x == (w - 1 if n == "right" else 0)
            if y == 4 and (front or x == (w - 2 if n == "right" else 1) or x == (w - 3 if n == "right" else 2)):
                return GOLD                                                           # the glasses' arms, back to the ears
            if y >= 7 and front:
                return BEARD                                                          # the beard round the jaw
            if 4 <= x <= 5 and 5 <= y <= 7:
                return SKIN_DARK if y == 6 else SKIN_SHADE                            # an ear
            return STUBBLE if y >= 6 and not front else SKIN
        # the face: a furrowed forehead, heavy brows, the glasses (rims above and below the eyes, the bridge
        # between), cheeks, the moustache and goatee
        if y <= 2:
            return SKIN_SHADE if y == 1 and x in (2, 3, 4, 5) else SKIN
        if y == 3:
            return BROW if x in (1, 2, 5, 6) else SKIN_SHADE
        if y == 4:
            return GOLD                                                               # the top rims and the bridge
        if y == 5:
            return GOLD if x in (0, 3, 4, 7) else WHITE if x in (1, 6) else IRIS     # the eyes, framed
        if y == 6:
            return GOLD if x not in (3, 4) else SKIN_SHADE                            # the bottom rims
        if y == 7:
            return SKIN_SHADE if x in (0, 7) else SKIN
        if y == 8:
            return BEARD_DARK if 2 <= x <= 5 else SKIN_SHADE                          # the moustache, down round the mouth
        return BEARD_GREY if (x + y) % 5 == 0 and 3 <= x <= 4 else BEARD if 2 <= x <= 5 else SKIN_SHADE   # the goatee
    s.cube(HEAD, head)
    s.face(NOSE["top"], lambda x, y, w, h: SKIN)
    s.face(NOSE["bottom"], lambda x, y, w, h: BEARD_DARK)
    for n in ("right", "front", "left", "back"):
        s.face(NOSE[n], lambda x, y, w, h: BEARD_DARK if y == h - 1 else SKIN_DARK if y == 0 and n == "front" else SKIN)
    s.cube(HAT, lambda n, x, y, w, h: None)                                           # no hood
    # the shirt (under the jacket): pinstripes, a white T-shirt at the neck
    def shirt(n, x, y, w, h):
        if n == "front" and y <= 1 and 3 <= x <= 4:
            return TEE
        if n == "top":
            return TEE if 3 <= x <= 4 and y <= 2 else SHIRT
        return SHIRT_STRIPE if x % 2 == 0 else SHIRT
    s.cube(BODY, shirt)
    # the jacket over it: down to the waist only (below, the overlay is left clear), open down the front
    def jacket(n, x, y, w, h):
        if y >= 12 and n != "top":
            return None
        if n == "bottom":
            return None
        if n == "front":
            if 3 <= x <= 4:
                return None                                                           # open: the shirt shows
            if y <= 1:
                return JACKET_LIGHT                                                   # the collar
            return JACKET_DARK if x in (2, 5) else JACKET_C
        if n == "top":
            return JACKET_LIGHT if y in (0, h - 1) else JACKET_C
        return JACKET_LIGHT if y <= 1 else JACKET_DARK if y == 11 else JACKET_C
    s.cube(JACKET, jacket)
    # the arms: brown sleeves; the crossed forearms, the hands showing where they cross
    s.cube(ARMS, lambda n, x, y, w, h: JACKET_LIGHT if n == "top" else JACKET_DARK if y == h - 1 else JACKET_C)
    def forearms(n, x, y, w, h):
        if n == "front" and 2 <= x <= 5:
            return SKIN if y >= 1 else SKIN_SHADE                                     # the hands
        if n in ("right", "left"):
            return JACKET_DARK
        return JACKET_C if (x + y) % 4 else JACKET_DARK
    s.cube(FOREARMS, forearms)
    # khaki trousers, tan suede desert boots
    def legs(n, x, y, w, h):
        if n == "bottom":
            return SOLE
        if n == "top":
            return KHAKI
        if y >= h - 3:
            return SOLE if y == h - 1 else BOOT_DARK if (n == "front" and x in (1, 2) and y == h - 3) else BOOT
        return KHAKI_SHADE if (n == "front" and x == 2) or y == 0 else KHAKI
    s.cube(LEGS, legs)
    return s.img

# ---------------------------------------------------------------- Frank
DSKIN, DSKIN_SHADE, DSKIN_DARK, DSKIN_LIGHT = (98, 62, 42), (80, 50, 34), (60, 36, 24), (116, 76, 54)
HAIR, LIPS, TEETH, EYE_WHITE, EYE = (28, 22, 20), (70, 40, 32), (230, 226, 214), (220, 214, 202), (24, 18, 16)
FUR, FUR_DARK, FUR_LIGHT, FUR_DEEP = (150, 150, 148), (92, 94, 98), (206, 206, 200), (66, 68, 72)
SUIT, SUIT_STRIPE, BLUE_SHIRT, TIE, TIE_SHADE, SHOE = (150, 168, 196), (120, 136, 162), (96, 138, 204), (196, 198, 200), (150, 152, 156), (26, 24, 26)

def chinchilla(x, y):
    """Chinchilla fur: grey, in soft streaks of dark and light that run down the pelts."""
    k = (x * 7 + (y // 3) * 3) % 11
    if k in (0, 1):
        return FUR_DARK if (x + y) % 3 else FUR_DEEP
    if k in (5, 6):
        return FUR_LIGHT
    return FUR

def frank():
    s = Skin(11)

    def head(n, x, y, w, h):
        if n == "top":
            return HAIR                                                               # short hair (under the hat)
        if n == "bottom":
            return DSKIN_SHADE
        if n == "back":
            return HAIR if y <= 6 else DSKIN_SHADE
        if n in ("right", "left"):
            front = x == (w - 1 if n == "right" else 0)
            if y <= 4 and not front:
                return HAIR
            if 4 <= x <= 5 and 5 <= y <= 7:
                return DSKIN_DARK if y == 6 else DSKIN_SHADE                          # an ear
            return DSKIN_SHADE if y >= 8 else DSKIN
        # the face: brows under the hat's brim, the eyes, cheeks raised by the broad smile, the teeth
        if y <= 3:
            return HAIR if y == 3 and x in (0, 7) else DSKIN
        if y == 4:
            return DSKIN_DARK if x in (1, 2, 5, 6) else DSKIN_SHADE
        if y == 5:
            return EYE if x in (2, 5) else EYE_WHITE if x in (1, 6) else DSKIN_SHADE if x in (0, 7) else DSKIN
        if y == 6:
            return DSKIN_LIGHT if x in (1, 6) else DSKIN                                # the cheeks, raised
        if y == 7:
            return LIPS if x in (1, 6) else DSKIN_SHADE if x in (0, 7) else DSKIN       # the smile's corners, up
        if y == 8:
            return TEETH if 2 <= x <= 5 else LIPS if x in (1, 6) else DSKIN_SHADE     # the smile
        return LIPS if 2 <= x <= 5 else DSKIN_SHADE
    s.cube(HEAD, head)
    s.face(NOSE["top"], lambda x, y, w, h: DSKIN)
    s.face(NOSE["bottom"], lambda x, y, w, h: DSKIN_DARK)
    for n in ("right", "front", "left", "back"):
        s.face(NOSE[n], lambda x, y, w, h: DSKIN_DARK if y == h - 1 else DSKIN_LIGHT if y == 0 and n == "front" else DSKIN)
    # the fur hat: its crown (the top four rows of the overlay, the rest clear) and its wide brim
    def hat(n, x, y, w, h):
        if n == "bottom":
            return None
        if n == "top":
            return chinchilla(x, y) if 1 <= x <= 6 or 1 <= y <= 6 else FUR
        if y >= 4:
            return None
        return FUR_DARK if y == 3 else FUR_DEEP if y == 2 and n == "front" else chinchilla(x + y, y)   # a band at the base
    s.cube(HAT, hat)
    def brim(x, y):
        d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
        if d > 7.9:
            return None
        return FUR_LIGHT if d > 6.6 else chinchilla(x, y)                             # a pale rolled edge
    for n in ("front", "back"):
        s.face(faces(30, 47, 16, 16, 1)[n], lambda x, y, w, h: brim(x, y))
    for n in ("top", "bottom", "right", "left"):
        s.face(faces(30, 47, 16, 16, 1)[n], lambda x, y, w, h: FUR)
    # the suit under the coat: pale blue pinstripes; at the front a blue shirt and a silver tie
    def suit(n, x, y, w, h):
        if n == "front" and 3 <= x <= 4:
            return BLUE_SHIRT if y == 0 else TIE if x == 3 or y % 3 else TIE_SHADE
        if n == "front" and y <= 1 and x in (2, 5):
            return BLUE_SHIRT
        return SUIT_STRIPE if x % 2 == 0 else SUIT
    s.cube(BODY, suit)
    # the coat: chinchilla to below the knees, open down the front (the lapels wide at the chest), the collar deep
    def coat(n, x, y, w, h):
        if n == "top":
            return FUR_LIGHT
        if n == "bottom":
            return None
        if n == "front":
            if 3 <= x <= 4 or (y <= 4 and x in (2, 5)):
                return None
            if y <= 5 and (x in (1, 6) or y <= 1):
                return FUR_LIGHT if (x + y) % 2 else FUR                              # the collar and lapels
            if y == h - 1:
                return FUR_DARK
        return chinchilla(x, y) if y < h - 1 else FUR_DARK
    s.cube(JACKET, coat)
    # the arms: big fur sleeves; the crossed forearms, the hands showing
    s.cube(ARMS, lambda n, x, y, w, h: FUR_LIGHT if n == "top" else chinchilla(x, y))
    def forearms(n, x, y, w, h):
        if n == "front" and 2 <= x <= 5:
            return DSKIN if y >= 1 else DSKIN_SHADE
        if n == "front" and x in (1, 6):
            return FUR_LIGHT                                                          # the sleeves' cuffs
        return chinchilla(x, y)
    s.cube(FOREARMS, forearms)
    # the legs: the coat's hem hangs round them, the suit trousers between, black shoes
    def legs(n, x, y, w, h):
        if n in ("top", "bottom"):
            return SUIT if n == "top" else SHOE
        if y == h - 1:
            return SHOE
        if 8 <= y <= 9 and not (n == "front" and x in (1, 2)):
            return chinchilla(x, y) if y == 8 else FUR_DARK                         # the coat's hem
        return SUIT_STRIPE if x % 2 == 0 else SUIT
    s.cube(LEGS, legs)
    return s.img

# ---------------------------------------------------------------- Gustav
PSKIN, PSKIN_SHADE, PSKIN_DARK, PSKIN_LIGHT = (232, 196, 178), (210, 172, 154), (180, 140, 124), (244, 214, 198)
BUZZ, BUZZ_DARK, BUZZ_SKIN, PSTUBBLE = (196, 176, 140), (166, 146, 112), (222, 194, 170), (196, 168, 150)
INK, INK_LIGHT, INK_RED, STAR, BROW_P = (64, 66, 80), (120, 116, 124), (196, 52, 70), (70, 96, 160), (150, 116, 92)
PEYE, EYE_WHITE_P, PTEETH, PLIPS = (96, 88, 60), (236, 228, 220), (236, 232, 222), (196, 124, 116)
STUD_SILVER = (206, 206, 202)
TEE_BLACK, JKT, JKT_DARK, STUD, BEAD, BEAD_AMBER = (30, 30, 34), (24, 22, 24), (14, 14, 16), (196, 166, 92), (210, 176, 96), (168, 96, 46)
TROUSERS, TROUSERS_SHADE, BSHOE = (34, 34, 38), (26, 26, 30), (18, 18, 20)

def beads(x, y):
    """The jacket's beadwork: gold and amber beads swirled over the black."""
    k = (x * 5 + y * 3 + (x * y) % 4) % 11
    return BEAD if k in (0, 7) else STUD_SILVER if k == 4 else BEAD_AMBER if k == 9 else JKT if (x + y) % 3 else JKT_DARK

def gustav():
    s = Skin(23)

    def head(n, x, y, w, h):
        if n == "top":
            return BUZZ_SKIN if (x * 3 + y) % 5 == 0 else BUZZ_DARK if (x + y * 2) % 7 == 0 else BUZZ   # the bleached buzz cut
        if n == "bottom":
            return PSTUBBLE
        if n == "back":
            return (BUZZ_SKIN if (x + y) % 4 == 0 else BUZZ) if y <= 4 else BUZZ_SKIN if y == 5 else PSKIN_SHADE
        if n in ("right", "left"):                                                    # (right: his right, the inked side)
            front = x == (w - 1 if n == "right" else 0)
            if y <= 1 or (y <= 4 and not front and x != (w - 2 if n == "right" else 1)):
                return BUZZ_SKIN if (x + y) % 4 == 0 else BUZZ
            if 4 <= x <= 5 and 4 <= y <= 6:
                return PSKIN_DARK if y == 5 else PSKIN_SHADE                          # an ear
            if n == "right" and x >= w - 2 and 2 <= y <= 4:
                return INK if (x + y) % 2 else PSKIN_SHADE                            # the skull at his temple
            if n == "right" and front and y == 6:
                return INK                                                            # the rose's stem
            if y >= 7:
                return PSTUBBLE
            return PSKIN
        # the face (x 0 is his right): the hairline, 'Baby' across his brow and the skull at the temple, the small
        # horseshoe between the brows, light brows, open hazel eyes, the star under his right eye and the rose below,
        # the ring in his nose, a half smile showing the teeth, stubble
        if y == 0:
            return BUZZ_SKIN if x % 3 == 0 else BUZZ
        if y == 1:
            return INK if x == 0 else INK_LIGHT if x in (2, 4) else PSKIN
        if y == 2:
            return INK if 1 <= x <= 4 and x != 3 else INK_LIGHT if x == 5 else PSKIN    # the word, the horseshoe
        if y == 3:
            return INK_LIGHT if x == 0 else PSKIN
        if y == 4:
            return BROW_P if x in (1, 2, 5, 6) else PSKIN
        if y == 5:
            return PEYE if x in (2, 5) else EYE_WHITE_P if x in (1, 6) else PSKIN_SHADE if x in (0, 7) else PSKIN
        if y == 6:
            return STAR if x == 1 else PSKIN_SHADE if x in (0, 7) else PSKIN          # the star
        if y == 7:
            return INK if x == 0 else PSTUBBLE if x in (2, 5, 7) else PSKIN           # the rose; stubble round the mouth
        if y == 8:
            return PTEETH if 3 <= x <= 5 else PLIPS if x in (2, 6) else PSTUBBLE      # the half smile
        return PSTUBBLE                        # the stubbled chin
    s.cube(HEAD, head)
    s.face(NOSE["top"], lambda x, y, w, h: PSKIN)
    s.face(NOSE["bottom"], lambda x, y, w, h: PSKIN_DARK)
    for n in ("right", "front", "left", "back"):
        s.face(NOSE[n], lambda x, y, w, h: (STUD_SILVER if n == "left" and y == h - 2 else
                                            PSKIN_DARK if y == h - 1 else PSKIN_LIGHT if y == 0 and n == "front" else PSKIN))   # the nose ring
    s.cube(HAT, lambda n, x, y, w, h: None)                                           # no hood
    # a black T-shirt, his tattooed neck above it (the pink figure on one side)
    def tee(n, x, y, w, h):
        if n == "front" and y <= 1 and 2 <= x <= 5:
            return INK_RED if x == 5 else INK if (x + y) % 2 else PSKIN
        if n == "top":
            return PSKIN if 2 <= x <= 5 and 2 <= y <= 3 else TEE_BLACK
        return TEE_BLACK
    s.cube(BODY, tee)
    # the jacket: hip length, open, gold studs down its front edges, beadwork over the shoulders and round the sides
    def jacket(n, x, y, w, h):
        if n == "bottom" or (y >= 13 and n != "top"):
            return None
        if n == "top":
            return beads(x, y)
        if n == "front":
            if 3 <= x <= 4:
                return None
            if x in (2, 5):
                return (STUD_SILVER if y % 4 == 0 else STUD) if y % 2 == 0 else JKT_DARK   # the studded edges
            if y <= 3 or y >= 9:
                return beads(x, y)
            return JKT
        return beads(x, y) if y <= 4 or y >= 9 else JKT_DARK if y % 3 == 0 else JKT
    s.cube(JACKET, jacket)
    s.cube(ARMS, lambda n, x, y, w, h: beads(x, y + (n == "front")))
    def forearms(n, x, y, w, h):
        if n == "front" and 2 <= x <= 5:
            return PSKIN if y >= 1 else PSKIN_SHADE
        return beads(x + 1, y)
    s.cube(FOREARMS, forearms)
    def legs(n, x, y, w, h):
        if n == "bottom" or y == h - 1:
            return BSHOE
        if n == "top":
            return TROUSERS
        return TROUSERS_SHADE if (n == "front" and x == 2) or y == h - 2 else TROUSERS
    s.cube(LEGS, legs)
    return s.img

# ---------------------------------------------------------------- Peter
RSKIN, RSKIN_SHADE, RSKIN_DARK, RSKIN_LIGHT = (206, 142, 112), (184, 120, 94), (150, 94, 74), (222, 164, 134)
PHAIR, PHAIR_DARK, PHAIR_LIGHT = (52, 38, 32), (36, 26, 22), (76, 58, 48)
PEYE_WHITE, PEYE_DARK = (226, 214, 204), (58, 38, 30)
RTEETH, RLIPS = (238, 234, 224), (160, 80, 74)
PSUIT, PSUIT_DARK, PSUIT_STRIPE = (54, 58, 66), (40, 43, 50), (82, 86, 94)
PSHIRT, PSHIRT_SHADE, PTIE, PTIE_DARK, PSHOE = (196, 210, 228), (168, 184, 206), (222, 64, 122), (176, 40, 92), (24, 22, 24)

def pinstripe(x, y):
    return PSUIT_STRIPE if x % 3 == 0 else PSUIT

def peter():
    s = Skin(31)

    def head(n, x, y, w, h):
        if n == "top":
            return PHAIR_LIGHT if (x + y) % 5 == 0 else PHAIR if y >= 2 or x >= 2 else PHAIR_DARK   # full, swept over
        if n == "bottom":
            return RSKIN_SHADE
        if n == "back":
            return PHAIR_DARK if y == 6 else PHAIR if y <= 6 else RSKIN_SHADE
        if n in ("right", "left"):
            front = x == (w - 1 if n == "right" else 0)
            if y <= 2 or (y <= 4 and not front) or (y <= 6 and x == (0 if n == "right" else w - 1)):
                return PHAIR_LIGHT if (x + y) % 4 == 0 else PHAIR
            if 4 <= x <= 5 and 4 <= y <= 6:
                return RSKIN_DARK if y == 5 else RSKIN_SHADE                          # an ear
            return RSKIN_SHADE if y >= 8 else RSKIN
        # the face: the hair swept across the top (a side part on his right), brows, dark eyes narrowed by the grin,
        # the cheeks pushed up, a wide grin full of teeth
        if y == 0:
            return PHAIR_LIGHT if x in (2, 5) else PHAIR
        if y == 1:
            return PHAIR if x <= 5 else RSKIN_SHADE                                   # the sweep
        if y == 2:
            return PHAIR if x == 0 else RSKIN_SHADE if x == 7 else RSKIN
        if y == 3:
            return RSKIN
        if y == 4:
            return PHAIR_DARK if x in (1, 2, 5, 6) else RSKIN
        if y == 5:
            return PEYE_DARK if x in (2, 5) else PEYE_WHITE if x in (1, 6) else RSKIN_SHADE if x in (0, 7) else RSKIN   # the eyes, narrowed by the grin
        if y == 6:
            return RSKIN_LIGHT if x in (1, 2, 5, 6) else RSKIN_SHADE if x in (0, 7) else RSKIN   # the cheeks, pushed up
        if y == 7:
            return RLIPS if x in (1, 6) else RSKIN_SHADE if x in (0, 7) else RSKIN     # the grin's corners, up
        if y == 8:
            return RTEETH if 2 <= x <= 5 else RLIPS if x in (1, 6) else RSKIN_SHADE   # the grin
        return RSKIN_SHADE if x in (0, 7) else RSKIN                                  # the chin
    s.cube(HEAD, head)
    s.face(NOSE["top"], lambda x, y, w, h: RSKIN)
    s.face(NOSE["bottom"], lambda x, y, w, h: RSKIN_DARK)
    for n in ("right", "front", "left", "back"):
        s.face(NOSE[n], lambda x, y, w, h: RSKIN_DARK if y == h - 1 else RSKIN_LIGHT if y == 0 and n == "front" else RSKIN)
    s.cube(HAT, lambda n, x, y, w, h: None)                                           # no hood
    # under the jacket: the pale blue shirt and the pink tie
    def shirt(n, x, y, w, h):
        if n == "front" and 3 <= x <= 4:
            return PTIE_DARK if (y == 0 or y % 3 == 2) else PTIE
        if n == "top":
            return PSHIRT
        return PSHIRT_SHADE if n == "front" and x in (2, 5) else PSHIRT
    s.cube(BODY, shirt)
    # the suit jacket: buttoned, to the hips, open in a V at the chest (the shirt and tie), dark lapels
    def jacket(n, x, y, w, h):
        if n == "bottom" or (y >= 13 and n != "top"):
            return None
        if n == "top":
            return PSUIT
        if n == "front":
            if (y <= 4 and 3 <= x <= 4) or (y <= 1 and x in (2, 5)):
                return None                                                           # the V
            if y <= 5 and x in (2, 5) or (y <= 3 and x in (1, 6)):
                return PSUIT_DARK                                                     # the lapels
            if 3 <= x <= 4 and y in (7, 10):
                return PSUIT_DARK                                                     # the buttons
            if y == 12:
                return PSUIT_DARK
        return pinstripe(x, y)
    s.cube(JACKET, jacket)
    s.cube(ARMS, lambda n, x, y, w, h: PSUIT if n == "top" else pinstripe(x, y))
    def forearms(n, x, y, w, h):
        if n == "front" and 2 <= x <= 5:
            return RSKIN if y >= 1 else RSKIN_SHADE                                   # the hands
        if n == "front" and x in (1, 6):
            return PSHIRT                                                             # the shirt cuffs
        return pinstripe(x, y)
    s.cube(FOREARMS, forearms)
    def legs(n, x, y, w, h):
        if n == "bottom" or y == h - 1:
            return PSHOE
        if n == "top":
            return PSUIT
        return PSUIT_DARK if y == h - 2 else pinstripe(x, y)
    s.cube(LEGS, legs)
    return s.img

# ---------------------------------------------------------------- Bjorn
BSKIN, BSKIN_SHADE, BSKIN_DARK, BSKIN_LIGHT = (234, 206, 184), (214, 184, 162), (186, 152, 132), (244, 222, 204)
BLOND, BLOND_DARK, BLOND_LIGHT = (176, 136, 82), (132, 98, 58), (214, 180, 120)
BBROW, BEYE, BLIPS = (150, 116, 80), (104, 120, 138), (178, 118, 110)
CREAM, CREAM_SHADE, NAVY, STRIPE, BSHOE = (232, 222, 200), (206, 194, 170), (22, 26, 44), (236, 236, 232), (34, 30, 30)

def wavy(x, y):
    """Wavy blond hair: lighter and darker locks."""
    k = (x * 3 + y * 2 + (y // 2) * x) % 7
    return BLOND_LIGHT if k == 0 else BLOND_DARK if k in (3, 5) else BLOND

def bjorn():
    s = Skin(41)

    def head(n, x, y, w, h):
        if n == "top":
            return wavy(x, y)
        if n == "bottom":
            return BSKIN_SHADE
        if n == "back":
            return wavy(x, y) if y <= 8 else BSKIN_SHADE
        if n in ("right", "left"):
            front = x == (w - 1 if n == "right" else 0)
            if front and y >= 2:
                return wavy(x, y) if y <= 7 and x % 2 == 0 else BSKIN
            return wavy(x, y)                                                     # hair down to the jaw
        # the face: a fringe swept across, hair framing it, light brows, blue-grey eyes, a straight, unsmiling mouth
        if y == 0:
            return wavy(x, y)
        if y == 1:
            return wavy(x, y) if x <= 4 or x == 7 else BSKIN                         # the fringe, swept to one side
        if x in (0, 7) and y <= 7:
            return wavy(x, y)                                                     # hair framing the face
        if y == 2:
            return BSKIN
        if y == 3:
            return BBROW if x in (1, 2, 5, 6) else BSKIN
        if y == 4:
            return BEYE if x in (2, 5) else STRIPE if x in (1, 6) else BSKIN
        if y == 5:
            return BSKIN_SHADE if x in (1, 6) else BSKIN
        if y in (6, 7):
            return BSKIN_LIGHT if y == 6 and x in (1, 6) else BSKIN
        if y == 8:
            return BLIPS if 2 <= x <= 5 else BSKIN                                   # the mouth, set
        return BSKIN_SHADE if x in (0, 7) else BSKIN
    s.cube(HEAD, head)
    s.face(NOSE["top"], lambda x, y, w, h: BSKIN)
    s.face(NOSE["bottom"], lambda x, y, w, h: BSKIN_DARK)
    for n in ("right", "front", "left", "back"):
        s.face(NOSE[n], lambda x, y, w, h: BSKIN_DARK if y == h - 1 else BSKIN_LIGHT if y == 0 and n == "front" else BSKIN)
    # the hat overlay: the hair's volume, round the top, sides and back, ragged at the ends; the face left open
    def hair(n, x, y, w, h):
        if n == "bottom":
            return None
        if n == "top":
            return wavy(x + 1, y)
        if n == "front":
            return wavy(x, y) if y == 0 or (x in (0, 7) and y <= 6 - (x + y) % 2) else None
        end = 8 if (x + (n == "back")) % 2 else 7                                    # the wavy ends
        return wavy(x + 2, y) if y <= end else None
    s.cube(HAT, hair)
    # the sailor suit: cream, the navy collar coming down in a V to the neckerchief's knot, edged with a white
    # stripe, the neckerchief hanging down the front (a white band round it), the collar's square flap on the back
    def suit(n, x, y, w, h):
        if n == "top":
            return NAVY if y <= 1 or x in (0, w - 1) else CREAM
        if n == "front":
            if y <= 3:                                                                # the collar's V, from the shoulders
                if x in (y, 7 - y):
                    return NAVY
                if y < 3 and x in (y + 1, 6 - y):
                    return STRIPE
                return CREAM
            if 3 <= x <= 4 and y <= 10:
                return STRIPE if y == 4 else NAVY if y < 10 or x == 3 else CREAM      # the neckerchief, to a point
            return CREAM_SHADE if y == h - 1 else CREAM
        if n == "back":
            if y <= 5:
                return STRIPE if y == 4 or x in (1, w - 2) and y <= 4 else NAVY      # the collar's flap
            return CREAM_SHADE if y == h - 1 else CREAM
        return NAVY if y == 0 else CREAM_SHADE if y == h - 1 else CREAM
    s.cube(BODY, suit)
    s.cube(JACKET, lambda n, x, y, w, h: None)                                        # no robe over it
    s.cube(ARMS, lambda n, x, y, w, h: NAVY if n == "top" and y == 0 else CREAM_SHADE if y == h - 1 else CREAM)
    def forearms(n, x, y, w, h):
        if n == "front" and 2 <= x <= 5:
            return BSKIN if y >= 1 else BSKIN_SHADE                                   # the hands
        return CREAM_SHADE if (x + y) % 5 == 0 else CREAM
    s.cube(FOREARMS, forearms)
    def legs(n, x, y, w, h):
        if n == "bottom" or y == h - 1:
            return BSHOE
        if n == "top":
            return CREAM
        return CREAM_SHADE if (n == "front" and x == 2) or y == h - 2 else CREAM
    s.cube(LEGS, legs)
    return s.img

# ---------------------------------------------------------------- King
KSKIN, KSKIN_SHADE, KSKIN_DARK, KSKIN_LIGHT = (104, 66, 46), (86, 54, 38), (64, 40, 28), (122, 80, 58)
CURLS, CURLS_LIGHT, KMOUSTACHE, KLIPS = (22, 18, 18), (40, 32, 30), (20, 16, 16), (122, 82, 78)
KEYE_LID, KEYE = (150, 122, 108), (30, 20, 16)
KSHIRT, KSHIRT_SHADE, KTIE, KTIE_DARK = (234, 232, 236), (206, 204, 212), (186, 150, 156), (130, 104, 116)
SLATE, SLATE_DARK, SLATE_LIGHT, BAND = (70, 88, 118), (54, 68, 94), (90, 108, 138), (58, 54, 70)
KTROUSERS, KTROUSERS_SHADE, KSHOE = (40, 44, 58), (32, 35, 46), (18, 16, 18)

def king():
    s = Skin(53)

    def head(n, x, y, w, h):
        if n == "top":
            return CURLS_LIGHT if (x * 3 + y) % 4 == 0 else CURLS                     # short tight curls
        if n == "bottom":
            return KSKIN_SHADE
        if n == "back":
            return (CURLS_LIGHT if (x + y) % 3 == 0 else CURLS) if y <= 5 else KSKIN_SHADE
        if n in ("right", "left"):
            front = x == (w - 1 if n == "right" else 0)
            if y <= 2 or (y <= 4 and not front and x != (w - 2 if n == "right" else 1)):
                return CURLS_LIGHT if (x + y) % 3 == 0 else CURLS
            if 4 <= x <= 5 and 4 <= y <= 6:
                return KSKIN_DARK if y == 5 else KSKIN_SHADE                          # an ear
            return KSKIN_SHADE if y >= 8 else KSKIN
        # the face: the hairline, heavy brows, dark eyes, a broad nose, the thick moustache curving down round the
        # mouth, a grave set to it all
        if y == 0:
            return CURLS_LIGHT if x in (2, 5) else CURLS
        if y == 1:
            return CURLS if x in (0, 1, 6, 7) else KSKIN_SHADE                        # the hairline
        if y == 2:
            return KSKIN_SHADE if x in (0, 7) else KSKIN
        if y == 3:
            return KSKIN
        if y == 4:
            return CURLS if x in (1, 2, 5, 6) else KSKIN
        if y == 5:
            return KEYE if x in (2, 5) else KEYE_LID if x in (1, 6) else KSKIN_SHADE if x in (0, 7) else KSKIN
        if y == 6:
            return KSKIN_SHADE if x in (1, 2, 5, 6) else KSKIN                        # a shadow under the eyes
        if y == 7:
            return KMOUSTACHE if 1 <= x <= 6 else KSKIN_SHADE                         # the moustache
        if y == 8:
            return KMOUSTACHE if x in (1, 6) else KLIPS if 2 <= x <= 5 else KSKIN_SHADE   # ...curving down; the lips
        return KMOUSTACHE if x == 3 else KSKIN_SHADE if x in (0, 7) else KSKIN         # the chin, a touch of beard
    s.cube(HEAD, head)
    s.face(NOSE["top"], lambda x, y, w, h: KSKIN)
    s.face(NOSE["bottom"], lambda x, y, w, h: KSKIN_DARK)
    for n in ("right", "front", "left", "back"):
        s.face(NOSE[n], lambda x, y, w, h: KSKIN_DARK if y == h - 1 else KSKIN_LIGHT if y == 0 and n == "front" else KSKIN)
    s.cube(HAT, lambda n, x, y, w, h: None)                                           # no hood
    # the white shirt and the paisley tie under the jacket
    def shirt(n, x, y, w, h):
        if n == "front" and 3 <= x <= 4:
            return KTIE_DARK if y == 0 or (x + y) % 3 == 0 else KTIE
        if n == "top":
            return KSHIRT
        return KSHIRT_SHADE if n == "front" and x in (2, 5) and y <= 1 else KSHIRT
    s.cube(BODY, shirt)
    # the jacket: loose, slate blue, open down the front, a broad charcoal band down both front edges and round the neck
    def jacket(n, x, y, w, h):
        if n == "bottom" or (y >= 14 and n != "top"):
            return None
        if n == "top":
            return BAND if y <= 1 else SLATE
        if n == "front":
            if 2 <= x <= 5 and y <= 9 or 3 <= x <= 4:
                return None                                                           # open: the shirt and tie
            if x in (1, 6):
                return BAND                                                           # the band down the edges
            return SLATE_DARK if y == 13 else SLATE
        if n == "back" and y == 0:
            return BAND
        return SLATE_DARK if y == 13 or (x + y * 2) % 7 == 0 else SLATE_LIGHT if (x * 2 + y) % 9 == 0 else SLATE   # creases
    s.cube(JACKET, jacket)
    s.cube(ARMS, lambda n, x, y, w, h: SLATE_DARK if (x + y * 2) % 7 == 0 else SLATE)
    def forearms(n, x, y, w, h):
        if n == "front" and 2 <= x <= 5:
            return KSKIN if y >= 1 else KSKIN_SHADE                                   # the hands
        if n == "front" and x in (1, 6):
            return KSHIRT                                                             # the shirt cuffs
        return SLATE_DARK if (x + y) % 4 == 0 else SLATE
    s.cube(FOREARMS, forearms)
    def legs(n, x, y, w, h):
        if n == "bottom" or y == h - 1:
            return KSHOE
        if n == "top":
            return KTROUSERS
        return KTROUSERS_SHADE if (n == "front" and x == 2) or y == h - 2 else KTROUSERS
    s.cube(LEGS, legs)
    return s.img

# ---------------------------------------------------------------- Mother
MSKIN, MSKIN_SHADE, MSKIN_DARK, MSKIN_LIGHT = (238, 204, 184), (218, 180, 160), (190, 148, 130), (246, 220, 204)
FRECKLE, MHAIR, MHAIR_DARK, MEYE, MBROW, MLIPS = (206, 160, 132), (196, 142, 92), (160, 108, 68), (86, 56, 40), (150, 106, 76), (196, 132, 124)
BONNET, BONNET_DARK, BONNET_LIGHT, RIBBON = (26, 24, 28), (14, 13, 16), (46, 44, 50), (236, 236, 232)
DRESS, DRESS_SHADE, DRESS_LIGHT, APRON, APRON_SHADE, MSHOE = (82, 108, 160), (66, 88, 136), (100, 126, 178), (238, 238, 236), (214, 214, 214), (22, 20, 22)

def mother():
    s = Skin(67)

    def head(n, x, y, w, h):
        if n == "top":
            return MHAIR
        if n == "bottom":
            return MSKIN_SHADE
        if n == "back":
            return MHAIR_DARK if y <= 6 else MSKIN_SHADE
        if n in ("right", "left"):
            front = x == (w - 1 if n == "right" else 0)
            if y <= 4 and not front:
                return MHAIR
            return MSKIN_SHADE if y >= 8 else MSKIN
        # the face: hair swept to one side under the bonnet's rim, light brows, brown eyes, freckles, a tight half smile
        if y <= 1:
            return BONNET                                                             # (under the bonnet's brim)
        if y == 2:
            return MHAIR if x <= 3 or x == 7 else MHAIR_DARK if x == 6 else MSKIN    # the hair, swept across
        if x in (0, 7) and y <= 6:
            return MHAIR_DARK if y <= 4 else MSKIN_SHADE
        if y == 3:
            return MHAIR if x == 1 else MBROW if x in (2, 5, 6) else MSKIN
        if y == 4:
            return MEYE if x in (2, 5) else RIBBON if x in (1, 6) else MSKIN
        if y == 5:
            return FRECKLE if x in (1, 6) else MSKIN
        if y == 6:
            return FRECKLE if x == 2 else MSKIN_LIGHT if x in (1, 6) else MSKIN
        if y == 7:
            return MSKIN
        if y == 8:
            return MLIPS if 2 <= x <= 4 else MSKIN_SHADE if x == 5 else MSKIN        # the half smile, pulled to one side
        return MSKIN_SHADE if x in (1, 6) else MSKIN
    s.cube(HEAD, head)
    s.face(NOSE["top"], lambda x, y, w, h: MSKIN)
    s.face(NOSE["bottom"], lambda x, y, w, h: MSKIN_DARK)
    for n in ("right", "front", "left", "back"):
        s.face(NOSE[n], lambda x, y, w, h: MSKIN_DARK if y == h - 1 else MSKIN_LIGHT if y == 0 and n == "front" else MSKIN)
    # the bonnet (the hat overlay): over the top and back of the head and down the sides to the jaw, gathered in folds
    # at the crown, its brim round the face; the ties hang from it under the chin
    def bonnet(n, x, y, w, h):
        if n == "bottom":
            return None
        if n == "top":
            return BONNET_LIGHT if x % 2 == 0 and y <= 4 else BONNET                  # the gathers
        if n == "front":
            if y <= 1:
                return BONNET_LIGHT if y == 1 else BONNET                             # the brim's edge
            return BONNET if x in (0, 7) and y <= 8 else None                       # down the sides of the face
        if n == "back":
            return (BONNET_LIGHT if x % 2 and y <= 3 else BONNET) if y <= 8 else None
        return (BONNET_DARK if y == 8 else BONNET) if y <= 8 else None
    s.cube(HAT, bonnet)
    # the dress's bodice: blue, a seam across the yoke, the ties hanging down the front (white on one side, black on
    # the other)
    def bodice(n, x, y, w, h):
        if n == "front":
            if x == 2 and y <= 9:
                return RIBBON
            if x == 5 and y <= 10:
                return BONNET
            return DRESS_SHADE if y == 3 or (y > 3 and x % 2 == 0 and y < 10) else APRON if y >= 10 else DRESS   # the yoke's seam, the gathers; the apron's band
        if y >= 10:
            return APRON if n != "top" else DRESS
        return DRESS_SHADE if y == 3 else DRESS
    s.cube(BODY, bodice)
    # the robe overlay: the long skirt from the waist down to the ankles, the white apron over its front
    def skirt(n, x, y, w, h):
        if n in ("top", "bottom") or y < 10:
            return None
        if n == "front":
            if 1 <= x <= 6 and y <= 17:
                return APRON_SHADE if (x + y) % 4 == 0 or y == 17 else APRON
        return DRESS_SHADE if (x + y // 2) % 3 == 0 else DRESS
    s.cube(JACKET, skirt)
    # puffed sleeves to the elbow, bare forearms and hands
    s.cube(ARMS, lambda n, x, y, w, h: DRESS_LIGHT if y <= 1 else DRESS_SHADE if y == h - 1 else DRESS)
    def forearms(n, x, y, w, h):
        if n == "front" and 2 <= x <= 5:
            return MSKIN if y >= 1 else MSKIN_SHADE
        return MSKIN_SHADE if n in ("bottom", "back") else MSKIN
    s.cube(FOREARMS, forearms)
    # under the skirt: the dress down to black shoes
    def legs(n, x, y, w, h):
        if n == "bottom" or y == h - 1:
            return MSHOE
        if n == "top":
            return DRESS
        return DRESS_SHADE if (x + y) % 3 == 0 else DRESS
    s.cube(LEGS, legs)
    return s.img

# ---------------------------------------------------------------- preview
def preview(img, path):
    """A rough front view (head, nose, crossed arms over the body, jacket, legs), 10x."""
    v = Image.new("RGBA", (16, 34), (40, 40, 48, 255))
    def blit(face, x, y):
        x0, y0, w, h = face
        part = img.crop((x0, y0, x0 + w, y0 + h))
        v.alpha_composite(part, (x, y))
    blit(LEGS["front"], 4, 22); blit(LEGS["front"], 8, 22)
    blit(BODY["front"], 4, 10)
    blit(JACKET["front"], 4, 10)
    blit(ARMS["front"], 0, 9); blit(ARMS["front"], 12, 9)
    blit(FOREARMS["front"], 4, 13)
    blit(HEAD["front"], 4, 0)
    blit(NOSE["front"], 7, 6)
    blit(HAT["front"], 4, 0)
    v.resize((160, 340), Image.NEAREST).save(path)

SKINS = {"walter": walter, "frank": frank, "gustav": gustav, "peter": peter, "bjorn": bjorn, "king": king, "mother": mother}

if __name__ == "__main__":
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    out = sys.argv[sys.argv.index("--preview") + 1] if "--preview" in sys.argv else None
    if out in args:
        args.remove(out)
    for name in (args or SKINS):
        img = SKINS[name]()
        img.save(os.path.join(TEX, name + ".png"))
        print("wrote", name + ".png")
        if out:
            preview(img, out)
