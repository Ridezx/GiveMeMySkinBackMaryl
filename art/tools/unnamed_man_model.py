"""The unnamed man: builds his smooth mesh and paints his skin, writing

    src/main/resources/assets/horrormod/meshes/unnamed_man.json     the mesh (read by client/UnnamedManRenderer)
    src/main/resources/assets/horrormod/textures/entity/unnamed_man.png   the skin, 1024 x 1024
    <preview dir>/unnamed_man_preview.png     him in his chair: at rest, reaching, and his face (only with a preview dir)

Run: python3 art/tools/unnamed_man_model.py [preview dir] [--viewer]   (needs Pillow; overwrites those files)
    --viewer also writes art/viewer/ (pose_rest.json, pose_reach.json, chair.json, unnamed_man.png) for the 3D page
    art/viewer/index.html, to turn him round in a browser without starting the game

Not cubes: every part is a smooth surface lofted through rings (a limb is a tube that swells and narrows, rounded off
at both ends; his head is a sphere pushed in and out), so he looks like nothing else in the game. His skin is painted
from each point's place on his body: raw red muscle, its fibres running the way real muscles run, darker and wetter
in the creases, paler strings of fascia over the cheeks and jaw, pale tendons at the joints. Lidless eyes, teeth bared
in a lipless grimace, a hole where his nose was. He still has his trousers and belt on, soaked dark at the waist.

He's tall and thin (about 2.6 blocks standing, with long legs, since the wingback chair's seat is almost a block
high) and sits forward on the edge of the seat, upright and stiff, his hands on his knees.

Coordinates: blocks; the entity's own frame, its feet at y = 0 in the middle of the chair's block, his face towards
+z, +x his left. Parts (each "v", vertices of 8 numbers: x y z nx ny nz u v, and "q", quads of 4 vertex numbers):
    lower        thighs, shins and feet, as he sits (never move)
    upper        pelvis, torso, neck, head and teeth, about the pivot "hip" (leans when he reaches)
    eye          one eyeball about its centre, front +z (drawn at eye_l and eye_r, turned to look)
    upper_arm_l/_r, forearm_l/_r: hanging straight down (-y) from the shoulder / elbow, front +z
    hand_l/_r    from the wrist: the fingers along -y, the back of the hand +z, the palm -z
The renderer places the arms each frame (two-bone IK from the shoulder to where the wrist should be).
"""
import json, math, os, random, sys
from PIL import Image, ImageDraw

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import statue_design as sd                  # (the Avolition statues' carving: their curves, ramps and their ear)

HERE = os.path.dirname(os.path.abspath(__file__))
ASSETS = os.path.join(HERE, '..', '..', 'src', 'main', 'resources', 'assets', 'horrormod')
MESH_OUT = os.path.join(ASSETS, 'meshes', 'unnamed_man.json')
TEX_OUT = os.path.join(ASSETS, 'textures', 'entity', 'unnamed_man.png')
ATLAS = 1024

# --- the pose and joints (the renderer has the same numbers in UnnamedManRenderer) -------------------------------
# The upper body is made upright ("rest", about HIP_REST) and then bent into his slump: slid forward on the seat, his
# lower back sunk into the chair (RECLINE), the upper back rounding forward again (ROUND), the neck jutting forward and
# the head hanging (NECK_FWD, HEAD_PITCH), lolling to one side (HEAD_ROLL). Too hurt to hold himself up.
HIP_REST = (0.0, 0.94, 0.15)
SCALE = 1.18                                # he's built at about 2.6 blocks standing, then made this much bigger
HIP = [0.0, 0.875 + 0.075 * SCALE, 0.0]     # the upper body's pivot as he sits (z is set so his back meets the chair's)
BACK_Z = -0.3125 + 0.004                    # the chair's back (its front face), which his upper back rests against
RECLINE, ROUND, NECK_FWD = -1.0, 0.85, 0.0
HEAD_PITCH, HEAD_ROLL = 0.64, 0.18
SHOULDER_REST = (0.235, 1.595, 0.12)        # left; the right is mirrored
NECK_TOP = (0.0, 1.70, 0.15)                # the head and neck turn about the base of the neck
UPPER_ARM, FOREARM = 0.48, 0.46             # lengths (a man's: the elbow at his waist, the wrist at his hip)
WRIST_REST = (0.17, 1.04, 0.62)            # resting on his thigh, the hand lying over the knee, the arm hanging inside the chair's
REST_FINGERS = (-0.05, -0.45, 1.0)
HAND_LEN = 0.22 * SCALE
HEAD_C = (0.0, 1.87, 0.165)                 # the head's middle (rest): its axis, halfway from chin to crown
HEAD_H = 0.30                               # chin to crown
HEAD_Y0 = HEAD_C[1] - HEAD_H / 2            # the chin


# --- small vector helpers -------------------------------------------------------------------------------------------
def add(a, b): return (a[0] + b[0], a[1] + b[1], a[2] + b[2])
def sub(a, b): return (a[0] - b[0], a[1] - b[1], a[2] - b[2])
def mul(a, k): return (a[0] * k, a[1] * k, a[2] * k)
def dot(a, b): return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]
def cross(a, b): return (a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0])
def length(a): return math.sqrt(dot(a, a))
def norm(a):
    l = length(a)
    return (a[0] / l, a[1] / l, a[2] / l) if l > 1e-9 else (0.0, 0.0, 0.0)
def lerp(a, b, t): return a + (b - a) * t
def lerp3(a, b, t): return (lerp(a[0], b[0], t), lerp(a[1], b[1], t), lerp(a[2], b[2], t))
def clamp(x, a, b): return a if x < a else b if x > b else x
def smooth(a, b, x):
    t = clamp((x - a) / (b - a), 0.0, 1.0) if b != a else (1.0 if x >= a else 0.0)
    return t * t * (3 - 2 * t)


# --- surfaces -------------------------------------------------------------------------------------------------------
class Surface:
    """A grid of points (rings x around), wrapped round: column ns is column 0 again (so the texture can wrap)."""

    def __init__(self, rect, grid, centre_of, wrap=True, ref=None):
        self.rect = rect                      # name of its texture rectangle
        self.grid = grid                      # [ring][j] = point, j = 0..ns
        self.nt = len(grid) - 1
        self.ns = len(grid[0]) - 1
        self.centre_of = centre_of
        self.wrap = wrap                      # (a tube, round; a patch lying on the body isn't)
        self.ref = ref                        # (normals to point the same way as, for a patch)
        self.normals = self._normals(centre_of)
        self.paint_grid, self.paint_normals = self.grid, self.normals   # (painted as made, before any bending)

    def reshaped(self, fn):
        """The same surface moved point by point (bent into his pose); still painted from where it was made."""
        cof = (lambda i: fn(self.centre_of(i))) if self.centre_of else None
        out = Surface(self.rect, [[fn(p) for p in row] for row in self.grid], cof, self.wrap, None if self.wrap else self.normals)
        out.paint_grid, out.paint_normals = self.paint_grid, self.paint_normals
        return out

    def _normals(self, centre_of):
        g, nt, ns = self.grid, self.nt, self.ns
        out = []
        for i in range(nt + 1):
            row = []
            for j in range(ns + 1):
                jm, jp = ((j - 1) % ns, (j + 1) % ns) if self.wrap else (max(j - 1, 0), min(j + 1, ns))
                im, ip = max(i - 1, 0), min(i + 1, nt)
                ds = sub(g[i][jp], g[i][jm])
                dt = sub(g[ip][j], g[im][j])
                n = cross(dt, ds)
                p = g[i][j]
                if self.ref is not None:
                    n = norm(n)
                    row.append(mul(n, -1) if dot(n, self.ref[i][j]) < 0 else n)
                    continue
                c = centre_of(i)
                if length(n) < 1e-9 or length(ds) < 1e-7:       # a pole: straight out of the end
                    n = sub(p, c) if length(sub(p, c)) > 1e-7 else sub(g[i][j], g[min(max(i + (1 if i == 0 else -1), 0), nt)][j])
                n = norm(n)
                out_dir = sub(p, c)
                if length(out_dir) > 1e-7 and dot(n, out_dir) < 0:
                    n = mul(n, -1)
                row.append(n)
            out.append(row)
        return out


def catmull(p0, p1, p2, p3, u):
    u2, u3 = u * u, u * u * u
    return [0.5 * ((2 * b) + (-a + c) * u + (2 * a - 5 * b + 4 * c - d) * u2 + (-a + 3 * b - 3 * c + d) * u3)
            for a, b, c, d in zip(p0, p1, p2, p3)]


def densify(keys, step):
    """keys: [(centre, rx, rz)] -> rings as [centre, rx, rz] spaced about step apart, through the keys smoothly."""
    pts = [list(c) + [rx, rz] for c, rx, rz in keys]
    out = []
    for i in range(len(pts) - 1):
        p0, p1, p2, p3 = pts[max(i - 1, 0)], pts[i], pts[i + 1], pts[min(i + 2, len(pts) - 1)]
        n = max(1, int(math.ceil(length(sub(p2[:3], p1[:3])) / step)))
        for k in range(n):
            out.append(catmull(p0, p1, p2, p3, k / n))
    out.append(pts[-1])
    return [((r[0], r[1], r[2]), max(r[3], 0.0), max(r[4], 0.0)) for r in out]


def domed(keys, start=True, end=True, k=5):
    """Rounds the ends off: adds rings past each end on a quarter circle, down to a point."""
    keys = list(keys)
    if start:
        c0, rx, rz = keys[0]
        t = norm(sub(keys[1][0], c0))
        r = (rx + rz) / 2
        cap = []
        for i in range(k, 0, -1):
            a = math.pi / 2 * i / k
            cap.append((sub(c0, mul(t, r * math.sin(a))), rx * math.cos(a), rz * math.cos(a)))
        keys = cap + keys
    if end:
        c0, rx, rz = keys[-1]
        t = norm(sub(c0, keys[-2][0]))
        r = (rx + rz) / 2
        for i in range(1, k + 1):
            a = math.pi / 2 * i / k
            keys.append((add(c0, mul(t, r * math.sin(a))), rx * math.cos(a), rz * math.cos(a)))
    return keys


def loft(rect, keys, ns, side=(1.0, 0.0, 0.0), step=0.012, cap=(True, True), bulge=None):
    """A tube through the keys. side: the direction of the rings' x axis (kept square to the tube); the ring's z axis
    (its front, the middle of the texture across) is tangent x side. bulge(ring_t, angle) -> extra radius factor."""
    rings = densify(domed(keys, *cap), step)
    grid, centres = [], []
    n = len(rings)
    for i, (c, rx, rz) in enumerate(rings):
        a = rings[max(i - 1, 0)][0]
        b = rings[min(i + 1, n - 1)][0]
        t = norm(sub(b, a))
        x = norm(sub(side, mul(t, dot(side, t))))
        z = cross(t, x)
        row = []
        for j in range(ns + 1):
            th = 2 * math.pi * j / ns + math.pi           # (the seam at the back; the front in the middle)
            k = 1.0 + (bulge(i / (n - 1), th) if bulge else 0.0)
            row.append(add(c, add(mul(x, rx * k * math.sin(th)), mul(z, rz * k * math.cos(th)))))
        grid.append(row)
        centres.append(c)
    return Surface(rect, grid, lambda i: centres[i])


# --- the body -------------------------------------------------------------------------------------------------------
def mirror_x(p): return (-p[0], p[1], p[2])


LEG_HEM_T = 0.9                              # (how far down the leg the trousers end: set by legs())


def legs():
    """Each leg one smooth tube from the hip, bending at the knee, to the ankle (no ball at the knee), then the foot.
    The trousers drape over the muscles: the thigh's front muscles, the kneecap, the calf behind the shin; flattened
    under the thigh where it sits on the cushion."""
    global LEG_HEM_T
    S = SCALE
    out = []
    for sx in (1, -1):
        hipj = (0.115 * S * sx, HIP[1] - 0.01, HIP[2] + 0.02)
        thigh_dir = norm((0.0, -0.12, 1.0))
        knee = add(hipj, mul(thigh_dir, 0.47 * S))
        ankle_y = 0.09 * S + 0.066                      # (the soles just above a carpet)
        dy = knee[1] - ankle_y
        dz = math.sqrt(max(0.0, (0.66 * S) ** 2 - dy * dy))
        ankle = (0.16 * S * sx, ankle_y, knee[2] + dz)
        shin_dir = norm(sub(ankle, knee))
        pts = [  # (point, radius) along the leg
            (hipj, 0.100), (add(hipj, mul(thigh_dir, 0.2 * S)), 0.099), (add(hipj, mul(thigh_dir, 0.42 * S)), 0.088),
            (sub(knee, mul(thigh_dir, 0.06 * S)), 0.075), (add(knee, (0.0, 0.012 * S, 0.0)), 0.072),
            (add(knee, mul(shin_dir, 0.07 * S)), 0.073), (lerp3(knee, ankle, 0.3), 0.076), (lerp3(knee, ankle, 0.6), 0.064),
            (lerp3(knee, ankle, 0.85), 0.058), (lerp3(knee, ankle, 0.88), 0.04), (ankle, 0.038)]
        total = sum(length(sub(pts[i + 1][0], pts[i][0])) for i in range(len(pts) - 1))
        acc, marks = 0.0, [0.0]
        for i in range(len(pts) - 1):
            acc += length(sub(pts[i + 1][0], pts[i][0]))
            marks.append(acc / total)
        knee_t, hem_t = marks[4], marks[8] + 0.01
        LEG_HEM_T = hem_t

        def g(x, w):
            return math.exp(-x * x / (2 * w * w))

        def bulge(t, th, knee_t=knee_t):
            c = math.cos(th)
            b = 0.0
            if t < knee_t:                                  # the thigh: its front muscles proud, flat underneath
                b += 0.09 * g(t - knee_t * 0.55, knee_t * 0.3) * max(0.0, c)
                b -= 0.12 * g(t - knee_t * 0.5, knee_t * 0.35) * max(0.0, -c) ** 2
            b += 0.06 * g(t - knee_t, 0.025) * max(0.0, c) ** 3        # the kneecap
            b += 0.13 * g(t - (knee_t + 0.12), 0.06) * max(0.0, -c)    # the calf
            return b
        leg = loft('thigh', [(p, r * S, r * S) for p, r in pts], 22, step=0.012, bulge=bulge)
        heel = add(ankle, (0.0, -0.045 * S, -0.03 * S))
        toes = add(heel, (0.015 * S * sx, -0.012 * S, 0.27 * S))
        foot = loft('foot', [
            (heel, 0.042 * S, 0.046 * S), (lerp3(heel, toes, 0.35), 0.05 * S, 0.048 * S),
            (lerp3(heel, toes, 0.7), 0.058 * S, 0.034 * S), (toes, 0.06 * S, 0.023 * S)],
            18, side=(1.0, 0.0, 0.0), step=0.01)
        out += [leg, foot]
    return out


# --- the head: carved like the statues' (art/tools/statue_design.py) -----------------------------------------------
# A stack of cross sections from the chin (v 0) to the crown (v 1), in head units (chin to crown is 1), each its radius
# all the way round (th: 0 straight ahead). A bald man's skull with the skin gone: the cranium broad and long, a hard
# brow ledge, the cheekbones' planes with the hollows under them, a square jaw with its corners and a square chin;
# deep sockets for his lidless eyes, the hole where his nose was (only the bridge's bones left above it), a lipless
# mouth sunk round the teeth; under the jaw's line the head gives way to the neck, which goes on down (v below 0)
# into his shoulders.
PROFILE_M = [(0.0, 0.25), (0.05, 0.37), (0.12, 0.40), (0.2, 0.40), (0.3, 0.405), (0.45, 0.415), (0.56, 0.425),
             (0.63, 0.45), (0.7, 0.44), (0.82, 0.40), (0.9, 0.34), (0.96, 0.22), (1.0, 0.0)]
BACK_M = [(0.0, 0.12), (0.15, 0.22), (0.27, 0.37), (0.38, 0.47), (0.55, 0.51), (0.75, 0.49), (0.9, 0.41), (0.96, 0.28), (1.0, 0.0)]
WIDTH_M = [(0.0, 0.13), (0.06, 0.23), (0.14, 0.29), (0.22, 0.315), (0.32, 0.33), (0.45, 0.355), (0.55, 0.365),
           (0.75, 0.36), (0.9, 0.325), (0.96, 0.23), (1.0, 0.0)]
JAW_M = [(0.0, 0.0), (0.6, 0.03), (1.2, 0.08), (1.5, 0.13), (1.75, 0.18), (2.0, 0.25), (2.4, 0.27), (math.pi, 0.27)]
NECK_R, NECK_OFF = 0.235, 0.02
EYE_TH, EYE_V = 0.33, 0.50
MOUTH_V = 0.22
V_TOP, V_BOT = 1.0, -0.55                   # (the head's mesh: the crown down through the neck)


def skull(th, v):
    """The head's radius (head units) at angle th and height v."""
    th = (th + math.pi) % (2 * math.pi) - math.pi
    a = abs(th)
    vv = max(v, 0.0)
    w, fz, bz = sd.lerp_curve(WIDTH_M, vv), sd.lerp_curve(PROFILE_M, vv), sd.lerp_curve(BACK_M, vv)
    depth = fz if a < math.pi / 2 else bz
    e = (1.9 + 0.5 * sd.smoothstep(vv, 0.6, 0.85)) if a < math.pi / 2 else 2.1
    c, s_ = abs(math.cos(th)), abs(math.sin(th))
    r = 1.0 / (((s_ / max(w, 1e-3)) ** e + (c / max(depth, 1e-3)) ** e) ** (1 / e))
    front = 1 - sd.ramp(a, 0.5, 0.85)
    r += 0.022 * sd.band(vv, 0.6, 0.655, 0.012) * front                                   # the brow's ledge
    r += 0.022 * sd.gauss(a - 0.85, 0.22) * sd.band(vv, 0.40, 0.47, 0.03)                 # cheekbones
    r += 0.010 * sd.gauss(a - 1.25, 0.2) * sd.band(vv, 0.41, 0.45, 0.02)                  # (their arches, back to the ear)
    r -= 0.020 * sd.gauss(a - 0.7, 0.25) * sd.gauss(vv - 0.3, 0.06)                       # the hollow under them
    r -= 0.012 * sd.gauss(a - 1.05, 0.25) * sd.gauss(vv - 0.63, 0.07)                     # temples
    r += 0.030 * sd.band(th, -0.3, 0.3, 0.12) * sd.gauss(vv - 0.06, 0.05)                 # a square chin
    r += 0.022 * sd.gauss(a - 1.35, 0.18) * sd.gauss(vv - 0.14, 0.05)                     # the jaw's corners
    for sgn in (-1, 1):                                                                   # deep sockets (no lids)
        ex, ey = (th - sgn * EYE_TH) * 0.42, vv - EYE_V
        r -= 0.075 * math.exp(-(ex / 0.072) ** 2 - ((ey - 0.008) / 0.056) ** 2)
    nw = 0.075 * (0.35 + 0.65 * sd.ramp(0.44 - vv, 0.0, 0.14))                           # the nose's hole
    if 0.27 < vv < 0.44 and a < nw:
        r -= 0.05 * min(1.0, (nw - a) / 0.03, (vv - 0.27) / 0.02, (0.44 - vv) / 0.02)
    r += 0.022 * sd.gauss(th, 0.05) * sd.band(vv, 0.44, 0.56, 0.02)                       # (the bridge's bones)
    r -= 0.028 * sd.band(th, -0.42, 0.42, 0.08) * sd.band(vv, MOUTH_V - 0.055, MOUTH_V + 0.055, 0.015)  # the mouth
    jv = sd.lerp_curve(JAW_M, a)
    if v < jv + 0.02:                                                                     # into the neck
        neck = NECK_R - NECK_OFF * math.cos(th)
        back = sd.smoothstep(a, 1.9, 2.4)
        t = sd.ramp(v, jv - 0.07 - 0.1 * back, jv + 0.02 + 0.1 * back)
        k = (1 - back) * t * t * (3 - 2 * t) + back * math.sqrt(max(0.0, 1 - (1 - t) ** 2))
        r = neck + (r - neck) * k
    return r


def head_surf(v, th):
    """A point on the head (rest frame) at height v and angle th."""
    r = skull(th, v) * HEAD_H
    return (math.sin(th) * r, HEAD_Y0 + v * HEAD_H, HEAD_C[2] + math.cos(th) * r)


def head_normal(v, th):
    e = 1e-3
    n = norm(cross(sub(head_surf(v + e, th), head_surf(v - e, th)), sub(head_surf(v, th + e), head_surf(v, th - e))))
    return mul(n, -1) if dot(n, (math.sin(th), 0.0, math.cos(th))) < 0 else n


def head():
    nt, ns = 96, 72
    grid, centres = [], []
    for i in range(nt + 1):
        v = V_TOP - (V_TOP - V_BOT) * i / nt
        grid.append([head_surf(v, 2 * math.pi * j / ns + math.pi) for j in range(ns + 1)])
        centres.append((0.0, HEAD_Y0 + v * HEAD_H, HEAD_C[2]))
    return Surface('head', grid, lambda i: centres[i])


EYE_R = 0.026


def eye_centre(sx):
    th = EYE_TH * sx
    return add(head_surf(EYE_V, th), mul(head_normal(EYE_V, th), 0.006))


def eye():
    nt, ns = 18, 24
    grid = []
    for i in range(nt + 1):
        a = math.pi * i / nt                       # 0: the back pole, pi: the front (the pupil)
        z = -EYE_R * math.cos(a)
        r = EYE_R * math.sin(a)
        row = []
        for j in range(ns + 1):
            th = 2 * math.pi * j / ns
            row.append((r * math.cos(th), r * math.sin(th), z))
        grid.append(row)
    return Surface('eye', grid, lambda i: (0.0, 0.0, 0.0))


def ellipsoid(rect, c, ax, ay, az, rx, ry, rz, nt=8, ns=10):
    grid = []
    for i in range(nt + 1):
        ph = math.pi / 2 - math.pi * i / nt
        row = []
        for j in range(ns + 1):
            th = 2 * math.pi * j / ns + math.pi
            lx, ly, lz = math.cos(ph) * math.sin(th) * rx, math.sin(ph) * ry, math.cos(ph) * math.cos(th) * rz
            row.append(add(c, add(add(mul(ax, lx), mul(ay, ly)), mul(az, lz))))
        grid.append(row)
    return Surface(rect, grid, lambda i: c)


def mouth_point(alpha, y):
    """The face's surface at height y, round from the front by alpha."""
    v = (y - HEAD_Y0) / HEAD_H
    return head_surf(v, alpha), head_normal(v, alpha)


MOUTH_Y = HEAD_Y0 + MOUTH_V * HEAD_H


def teeth():
    out = []
    for row, y, half_h in (('upper', MOUTH_Y + 0.0082, 0.0074), ('lower', MOUTH_Y - 0.0078, 0.0066)):
        n = 10
        r = random.Random(11 if row == 'upper' else 12)
        for k in range(n):
            off = (k - (n - 1) / 2)
            alpha = off * 0.085 + r.uniform(-0.008, 0.008)
            p, d = mouth_point(alpha, y + r.uniform(-0.0012, 0.0012))
            nrm = norm((math.sin(alpha), 0.0, math.cos(alpha)))
            tan = (math.cos(alpha), 0.0, -math.sin(alpha))
            tilt = r.uniform(-0.12, 0.12)
            up = norm(add((0.0, 1.0, 0.0), mul(tan, tilt)))
            c = add(p, mul(nrm, 0.0015 - r.uniform(0, 0.0015)))
            centre = abs(off) < 1
            w = (0.0058 if centre and row == 'upper' else 0.0049) * r.uniform(0.92, 1.06)
            h = half_h * (1.3 if centre and row == 'upper' else 1.1) * r.uniform(0.88, 1.05)
            out.append(ellipsoid('tooth', c, tan, up, nrm, w * 1.04, h, 0.0035))
    return out


def arm():
    """The left arm's upper arm and forearm: each a core with its muscles on it."""
    up = [UPPER_ARM_CORE.loft('arm', 20)]
    fore = [FOREARM_CORE.loft('arm', 18)]
    for part, rect, c0, c1, d0, d1, th in ARM_MUSCLES:
        k = UA if part == 'upper' else FA
        c0, c1, d0, d1 = [(c[0] * k if c[0] < 0 else c[0], c[1]) for c in (c0, c1, d0, d1)]
        (up if part == 'upper' else fore).append(
            patch(rect, UPPER_ARM_CORE if part == 'upper' else FOREARM_CORE, c0, c1, d0, d1, th, nt=14, nu=9))
    return up, fore


def hand():
    """The left hand, palm down on his knee: fingers along -y, back of the hand +z, the thumb on the inside (-x)."""
    parts = [loft('palm', [
        ((0.0, 0.01, 0.0), 0.032, 0.02),
        ((0.0, -0.04, 0.0), 0.044, 0.019),
        ((0.0, -0.095, -0.002), 0.047, 0.016)], 16, step=0.008)]
    lengths = (0.12, 0.135, 0.128, 0.105)
    for k, x in enumerate((-0.033, -0.011, 0.011, 0.033)):
        L = lengths[k]
        keys = []
        for m in range(4):
            f = m / 3
            curl = 0.55 * f * f                   # (relaxed: the fingers curl a little towards the palm)
            keys.append(((x * (1 + 0.15 * f), -0.098 - L * math.sin(math.pi / 2 - curl / 2) * f, -L * 0.45 * f * f),
                         0.0118 - 0.003 * f, 0.0105 - 0.0025 * f))
        parts.append(loft('finger', keys, 10, step=0.008))
    thumb = []
    for m in range(4):
        f = m / 3
        thumb.append(((-0.042 - 0.03 * f, -0.03 - 0.075 * f, -0.014 - 0.02 * f), 0.0135 - 0.0035 * f, 0.012 - 0.0025 * f))
    parts.append(loft('finger', thumb, 10, step=0.008))
    return parts


# --- the anatomy ----------------------------------------------------------------------------------------------------
# Every big muscle is its own piece lying on a darker core body (the gaps between them show dark, like the anatomy
# charts the user sent): a patch is spread over the core between its origin edge and its insertion edge, swelling in
# the middle and thinning to tendon at both ends, its fibres along it. Cores are measured by (height, angle round:
# 0 front, +pi/2 his left) for the body and limbs, or (elevation, azimuth) for the head. Muscles are given for the left
# side and mirrored.
class TubeCore:
    def __init__(self, keys):                  # keys: (y, rx, rz, zc), top first
        self.keys = keys

    def profile(self, y):
        k = self.keys
        if y >= k[0][0]:
            return k[0][1:]
        if y <= k[-1][0]:
            return k[-1][1:]
        for i in range(len(k) - 1):
            if k[i][0] >= y >= k[i + 1][0]:
                f = (k[i][0] - y) / (k[i][0] - k[i + 1][0])
                q = [k[max(i - 1, 0)], k[i], k[i + 1], k[min(i + 2, len(k) - 1)]]
                return catmull(*[r[1:] for r in q], f)

    def point(self, y, th):
        rx, rz, zc = self.profile(y)
        return (rx * math.sin(th), y, zc + rz * math.cos(th))

    def normal(self, y, th):
        e = 1e-3
        a = sub(self.point(y + e, th), self.point(y - e, th))
        b = sub(self.point(y, th + e), self.point(y, th - e))
        n = norm(cross(a, b))
        return mul(n, -1) if dot(n, (math.sin(th), 0.0, math.cos(th))) < 0 else n

    def loft(self, rect, ns=32, cap=(True, True)):
        return loft(rect, [((0.0, y, zc), rx, rz) for y, rx, rz, zc in self.keys], ns, step=0.012, cap=cap)


class HeadCore:
    """The head as a core for its muscles: (height v, angle th), as head_surf."""
    def point(self, v, th):
        return head_surf(v, th)

    def normal(self, v, th):
        return head_normal(v, th)


def patch(rect, core, c00, c01, c10, c11, thick, nt=16, nu=10, edge=0.55, lift=0.0015, sx=1):
    """A muscle lying on the core: across from c00 to c01 at its origin, to c10..c11 at its insertion."""
    def m(c):
        return (c[0], c[1] * sx)
    c00, c01, c10, c11 = m(c00), m(c01), m(c10), m(c11)
    grid, ref = [], []
    for i in range(nt + 1):
        t = i / nt
        prof = 0.16 + 0.84 * math.sin(math.pi * t) ** 0.7
        row, rrow = [], []
        for j in range(nu + 1):
            u = j / nu
            a = lerp(lerp(c00[0], c01[0], u), lerp(c10[0], c11[0], u), t)
            b = lerp(lerp(c00[1], c01[1], u), lerp(c10[1], c11[1], u), t)
            p, n = core.point(a, b), core.normal(a, b)
            row.append(add(p, mul(n, lift + thick * prof * math.sin(math.pi * u) ** edge)))
            rrow.append(n)
        grid.append(row)
        ref.append(rrow)
    return Surface(rect, grid, None, wrap=False, ref=ref)


def spindle(rect, pts, r_belly, r_end=None, ns=10, side=(1.0, 0.0, 0.0)):
    """A round muscle through the points (in order), thickest in the middle."""
    r_end = r_end or r_belly * 0.4
    n = len(pts)
    keys = []
    for i, p in enumerate(pts):
        f = math.sin(math.pi * i / (n - 1))
        r = r_end + (r_belly - r_end) * f
        keys.append((p, r, r * 0.8))
    return loft(rect, keys, ns, side=side, step=0.006)


def closed_ring(rect, centre_pts, radius, outward, ns=8):
    """A tube round a closed loop of points (the rings of muscle round the eyes and the mouth)."""
    n = len(centre_pts)
    grid, centres = [], []
    for i in range(n + 1):
        c = centre_pts[i % n]
        t = norm(sub(centre_pts[(i + 1) % n], centre_pts[(i - 1) % n]))
        x = norm(sub(outward(c), mul(t, dot(outward(c), t))))
        z = cross(t, x)
        row = []
        for j in range(ns + 1):
            th = 2 * math.pi * j / ns
            row.append(add(c, add(mul(x, radius[0] * math.cos(th)), mul(z, radius[1] * math.sin(th)))))
        grid.append(row)
        centres.append(c)
    return Surface(rect, grid, lambda i: centres[i])


TORSO_CORE = TubeCore([
    (1.675, 0.07, 0.055, 0.118), (1.655, 0.15, 0.078, 0.12), (1.625, 0.195, 0.092, 0.122), (1.58, 0.2, 0.104, 0.125),
    (1.50, 0.19, 0.112, 0.13), (1.42, 0.178, 0.108, 0.129), (1.34, 0.164, 0.1, 0.127), (1.26, 0.15, 0.092, 0.125),
    (1.19, 0.148, 0.094, 0.128), (1.165, 0.168, 0.114, 0.13), (1.12, 0.176, 0.12, 0.132), (1.04, 0.19, 0.13, 0.14),
    (0.965, 0.198, 0.136, 0.15), (0.895, 0.18, 0.124, 0.15), (0.85, 0.11, 0.08, 0.15)])
UA, FA = UPPER_ARM / 0.56, FOREARM / 0.54     # (the arms were shaped at 0.56 and 0.54 long; scaled to their lengths)
UPPER_ARM_CORE = TubeCore([(0.05, 0.05, 0.05, 0.0), (0.0, 0.052, 0.05, 0.0), (-0.1 * UA, 0.046, 0.046, 0.0),
                           (-0.3 * UA, 0.042, 0.044, 0.0), (-0.5 * UA, 0.038, 0.036, 0.0), (-UPPER_ARM, 0.04, 0.036, 0.0)])
FOREARM_CORE = TubeCore([(0.01, 0.04, 0.038, 0.0), (-0.1 * FA, 0.042, 0.036, 0.0), (-0.3 * FA, 0.032, 0.026, 0.0),
                         (-0.48 * FA, 0.026, 0.018, 0.0), (-FOREARM, 0.025, 0.016, 0.0)])
HEAD_CORE = HeadCore()
PI = math.pi

TORSO_MUSCLES = [  # rect, (origin edge), (insertion edge), thickness   (height, angle) for his left side
    ('muscle', (1.39, 0.05), (1.56, 0.05), (1.495, 1.22), (1.54, 1.28), 0.030),      # chest: the breastbone part
    ('muscle', (1.585, 0.07), (1.615, 0.80), (1.535, 1.26), (1.565, 1.32), 0.022),   # chest: the collarbone part
    ('abs', (1.19, 0.025), (1.19, 0.30), (1.255, 0.025), (1.255, 0.30), 0.016),      # the stomach's four blocks
    ('abs', (1.265, 0.025), (1.265, 0.30), (1.32, 0.025), (1.32, 0.30), 0.016),
    ('abs', (1.33, 0.025), (1.33, 0.30), (1.375, 0.025), (1.375, 0.29), 0.015),
    ('abs', (1.385, 0.025), (1.385, 0.29), (1.43, 0.025), (1.43, 0.27), 0.014),
    ('sheet', (1.44, 0.95), (1.33, 1.62), (1.19, 0.33), (1.18, 1.30), 0.012),        # the outer obliques
    ('sheet', (1.44, 3.06), (1.18, 3.06), (1.53, 1.72), (1.49, 1.60), 0.016),        # the broad back muscle (lats)
    ('sheet', (1.675, 3.06), (1.32, 3.08), (1.625, 1.35), (1.53, 2.40), 0.016),      # the trapezius
    ('muscle', (1.535, 2.30), (1.535, 2.75), (1.47, 1.80), (1.45, 1.95), 0.010),     # over the shoulder blade
    ('muscle', (1.45, 2.45), (1.42, 2.60), (1.50, 1.72), (1.48, 1.80), 0.010),       # teres major
    ('muscle', (1.46, 2.90), (1.46, 3.09), (1.18, 2.90), (1.18, 3.09), 0.016),       # the long muscles by the spine
] + [('muscle', (1.45 - k * 0.038, 0.98), (1.425 - k * 0.038, 0.98), (1.46 - k * 0.038, 1.42), (1.43 - k * 0.038, 1.42),
      0.009) for k in range(4)]                                                       # the serratus, its fingers on the ribs
HEAD_MUSCLES = [  # (height v, angle th) on the head (and down its neck)
    ('sheet', (0.86, 0.75), (0.64, 2.10), (0.43, 1.05), (0.40, 1.25), 0.009),        # temporalis, the fan on the temple
    ('muscle', (0.44, 0.85), (0.44, 1.30), (0.17, 1.15), (0.12, 1.55), 0.016),       # masseter: the jaw's
    ('sheet', (0.95, 0.03), (0.95, 0.60), (0.67, 0.03), (0.67, 0.55), 0.005),        # the forehead
    ('sheet', (0.82, 2.60), (0.82, 3.12), (0.46, 2.60), (0.46, 3.12), 0.005),        # the back of the head
    ('muscle', (0.15, 0.02), (0.15, 0.22), (0.03, 0.02), (0.03, 0.18), 0.007),       # the chin
    ('muscle', (0.53, 0.03), (0.53, 0.12), (0.45, 0.05), (0.45, 0.16), 0.004),       # over the nose's bridge
    ('muscle', (0.33, 1.75), (0.33, 2.05), (-0.48, 0.12), (-0.48, 0.36), 0.016),     # sternomastoid: behind the ear to the breastbone
    ('sheet', (0.28, 2.75), (0.28, 3.12), (-0.48, 1.55), (-0.48, 2.20), 0.012),      # the trapezius, up the back of the neck
    ('sheet', (-0.04, 0.04), (-0.04, 0.30), (-0.48, 0.04), (-0.48, 0.28), 0.005),    # the straps down the front of the neck
]
ARM_MUSCLES = [  # on the left arm (+x out to the side): upper arm, then forearm
    ('upper', 'muscle', (0.05, -1.0), (0.05, 3.4), (-0.24, 1.40), (-0.24, 1.75), 0.026),     # deltoid: the shoulder
    ('upper', 'muscle', (-0.04, -0.45), (-0.04, 0.35), (-0.50, -0.12), (-0.50, 0.18), 0.024),  # biceps
    ('upper', 'muscle', (-0.02, 2.45), (-0.02, 3.85), (-0.52, 2.90), (-0.52, 3.35), 0.022),   # triceps
    ('upper', 'muscle', (-0.28, 0.55), (-0.28, 1.25), (-0.52, 0.35), (-0.52, 0.75), 0.010),   # brachialis
    ('fore', 'muscle', (0.02, 0.75), (0.02, 1.45), (-0.40, 0.25), (-0.40, 0.55), 0.018),      # brachioradialis
    ('fore', 'muscle', (0.0, -1.5), (0.0, 0.1), (-0.40, -1.0), (-0.40, 0.0), 0.016),          # the flexors
    ('fore', 'muscle', (0.0, 1.6), (0.0, 3.4), (-0.40, 2.2), (-0.40, 3.0), 0.014),            # the extensors
]


def torso_parts():
    out = [TORSO_CORE.loft('torso', 40)]
    for sx in (1, -1):
        for rect, a, b, c, d, th in TORSO_MUSCLES:
            out.append(patch(rect, TORSO_CORE, a, b, c, d, th, sx=sx))
    return out


class TriMesh:
    """Loose triangles (an ear): each corner's texture place fixed when it's made."""

    def __init__(self, rect, tris, uv, outward):
        self.rect, self.tris, self.uv = rect, tris, uv           # uv: point -> (s, t)
        self.outward = outward
        acc = {}
        for a, b, c in tris:
            n = cross(sub(b, a), sub(c, a))
            for p in (a, b, c):
                q = acc.setdefault(p, [0.0, 0.0, 0.0])
                q[0] += n[0]; q[1] += n[1]; q[2] += n[2]
        self.normals = {}
        for p, n in acc.items():
            n = norm(tuple(n))
            self.normals[p] = mul(n, -1) if dot(n, outward) < 0 else n

    def reshaped(self, fn):
        m = {}
        tris = [tuple(m.setdefault(p, fn(p)) for p in t) for t in self.tris]
        return TriMesh(self.rect, tris, {m[p]: uv for p, uv in self.uv.items() if p in m}, self.outward)


def ear(sx):
    """A human ear: the Heroine statue's ear (sculpted as a solid: the rim rolled round, the ridge inside it forking at
    the top, the bowl, the flap, the lobe), wrapped onto the side of his head."""
    tris = sd.ear(sx, skull, HEAD_Y0, HEAD_H, HEAD_C[2], cell=0.006)
    pts = {p for t in tris for p in t}
    ys = [p[1] for p in pts]
    zs = [p[2] for p in pts]
    y0, y1, z0, z1 = min(ys), max(ys), min(zs), max(zs)
    uv = {p: ((p[2] - z0) / max(z1 - z0, 1e-6), (y1 - p[1]) / max(y1 - y0, 1e-6)) for p in pts}
    return [TriMesh('ear', tris, uv, (float(sx), 0.0, 0.0))]


def head_parts():
    out = [head()]
    for sx in (1, -1):
        for rect, a, b, c, d, th in HEAD_MUSCLES:
            out.append(patch(rect, HEAD_CORE, a, b, c, d, th, nt=12, nu=8, sx=sx))
        # the rings round the eyes
        e = EYES[0 if sx > 0 else 1]
        dn = head_normal(EYE_V, EYE_TH * sx)
        ax = norm(cross(dn, (0.0, 1.0, 0.0)))
        ay = cross(ax, dn)
        ring = [add(add(e, mul(dn, 0.006)), add(mul(ax, 0.036 * math.cos(2 * PI * k / 20)), mul(ay, 0.031 * math.sin(2 * PI * k / 20))))
                for k in range(20)]
        out.append(closed_ring('muscle', ring, (0.004, 0.008), lambda p: norm(sub(p, HEAD_C))))
        # zygomaticus, from the cheekbone to the corner of the mouth
        cheek = add(head_surf(0.43, 0.8 * sx), mul(head_normal(0.43, 0.8 * sx), 0.004))
        corner = add(head_surf(MOUTH_V, 0.44 * sx), mul(head_normal(MOUTH_V, 0.44 * sx), 0.004))
        mid = add(lerp3(cheek, corner, 0.5), mul(head_normal(0.33, 0.62 * sx), 0.006))
        out.append(spindle('muscle', [cheek, mid, corner], 0.0055))
        out += ear(sx)
    # the ring round the mouth (no lips: drawn back off the teeth)
    loop = []
    for k in range(24):
        ph = 2 * PI * k / 24
        v, th = MOUTH_V + 0.068 * math.cos(ph), 0.44 * math.sin(ph)
        loop.append(add(head_surf(v, th), mul(head_normal(v, th), 0.004)))
    out.append(closed_ring('muscle', loop, (0.0025, 0.0045), lambda p: norm(sub(p, HEAD_C))))
    return out


# --- his slump ------------------------------------------------------------------------------------------------------
def spine_pitch(y):
    """How far the upper body leans forward (radians, negative back) at rest height y."""
    return RECLINE + ROUND * smooth(1.08, 1.62, y) + NECK_FWD * smooth(1.6, 1.88, y)


_SPINE = {}


def spine_at(y):
    """Where the spine's point at rest height y ends up."""
    key = round(y, 3)
    if key in _SPINE:
        return _SPINE[key]
    p = HIP
    steps = max(1, int(abs(y - HIP_REST[1]) / 0.004))
    dy = (y - HIP_REST[1]) / steps
    for k in range(steps):
        a = spine_pitch(HIP_REST[1] + (k + 0.5) * dy)
        p = add(p, (0.0, math.cos(a) * dy, math.sin(a) * dy))
    _SPINE[key] = p
    return p


def bend(p):
    a = spine_pitch(p[1])
    s = spine_at(p[1])
    ox, oz = p[0], p[2] - HIP_REST[2]
    return (s[0] + ox, s[1] - oz * math.sin(a), s[2] + oz * math.cos(a))


def bend_s(p):
    """bend, then made SCALE bigger about the hip (his size as he sits)."""
    return add(HIP, mul(sub(bend(p), HIP), SCALE))


def fit_hip():
    """Slides him back on the seat until his upper back rests against the chair's back."""
    HIP[2] = 0.0
    _SPINE.clear()
    zmin = min(bend_s(TORSO_CORE.point(1.30 + 0.32 * i / 8, math.pi + 1.2 * (j / 6 - 0.5)))[2]
               for i in range(9) for j in range(7))
    HIP[2] = BACK_Z - zmin
    _SPINE.clear()


def head_basis():
    return mat_mul(rot_z(HEAD_ROLL), rot_x(spine_pitch(NECK_TOP[1]) + HEAD_PITCH))


def head_tf(p):
    return add(bend(NECK_TOP), mat_vec(head_basis(), sub(p, NECK_TOP)))


def head_tf_s(p):
    return add(HIP, mul(sub(head_tf(p), HIP), SCALE))


# --- texture --------------------------------------------------------------------------------------------------------
RECTS = {  # name: (x, y, w, h)
    'head': (0, 0, 512, 256), 'eye': (768, 0, 128, 64), 'tooth': (896, 0, 128, 64),
    'foot': (768, 64, 128, 128), 'palm': (896, 64, 128, 128), 'finger': (512, 128, 256, 128),
    'torso': (0, 256, 512, 384), 'thigh': (512, 256, 256, 384),
    'arm': (0, 640, 256, 128), 'muscle': (256, 640, 256, 256), 'sheet': (512, 640, 256, 256), 'abs': (768, 640, 128, 128),
    'ear': (896, 640, 128, 128),
}

DEEP = (0.20, 0.015, 0.025)
RED = (0.50, 0.06, 0.065)
BRIGHT = (0.74, 0.15, 0.12)
FASCIA = (0.85, 0.64, 0.58)
WET = (0.98, 0.76, 0.72)
BLOOD = (0.24, 0.0, 0.015)
CLOTH = (0.15, 0.13, 0.125)
BELT = (0.13, 0.085, 0.06)


def mix(a, b, t):
    return (a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t)


class Noise:
    """Smooth value noise on a grid (wraps across), sampled by (s, t) in 0..1."""

    def __init__(self, cells_s, cells_t, seed):
        r = random.Random(seed)
        self.cs, self.ct = cells_s, cells_t
        self.g = [[r.random() for _ in range(cells_s)] for _ in range(cells_t + 1)]

    def __call__(self, s, t):
        x = (s % 1.0) * self.cs
        y = clamp(t, 0.0, 1.0) * self.ct
        i, j = int(x), min(int(y), self.ct - 1)
        fx, fy = x - i, y - j
        fx, fy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)
        g = self.g
        a = g[j][i % self.cs] + (g[j][(i + 1) % self.cs] - g[j][i % self.cs]) * fx
        b = g[j + 1][i % self.cs] + (g[j + 1][(i + 1) % self.cs] - g[j + 1][i % self.cs]) * fx
        return a + (b - a) * fy


def fbm(noises, s, t):
    v, w, tot = 0.0, 1.0, 0.0
    for n in noises:
        v += n(s, t) * w
        tot += w
        w *= 0.5
    return v / tot


N_LO = [Noise(6, 6, 1), Noise(12, 12, 2), Noise(24, 24, 3)]
N_HI = [Noise(40, 60, 4), Noise(80, 120, 5)]
N_WARP = Noise(10, 14, 6)
N_SPOT = Noise(90, 140, 7)
N_CLOTH = [Noise(20, 30, 8), Noise(60, 90, 9)]


def muscle(phase, s, t, depth=1.0, crease=0.0, wet_seed=0.0):
    """Raw muscle: fibres along the lines where phase is constant (phase in fibres), creases darker, a wet sheen."""
    phase *= 0.55
    phase += 0.5 * N_HI[0](s, t)                     # (fibres wander and bundle unevenly)
    st = 0.5 + 0.5 * math.sin(2 * math.pi * phase)
    fine = 0.5 + 0.5 * math.sin(2 * math.pi * phase * 3.1 + 2.0 * N_HI[1](s, t))
    ridge = st * st
    groove = (1 - st) ** 6
    lo = fbm(N_LO, s, t)
    c = mix(RED, BRIGHT, clamp(0.1 + 0.32 * ridge + 0.1 * fine + 0.55 * (lo - 0.5), 0, 1))
    c = mix(c, DEEP, clamp(0.32 * groove + 0.55 * crease + 0.45 * (0.5 - lo), 0, 1) * depth)
    spot = fbm(N_HI, s + wet_seed, t)
    if spot > 0.6 and st > 0.6:                      # a wet sheen along the tops of the fibres
        c = mix(c, WET, clamp((spot - 0.6) * 3.0 * (st - 0.6) * 2.5, 0, 0.6))
    blood = fbm(N_LO, s * 1.7 + 0.3, t * 1.3 + 0.2)
    if blood < 0.33:
        c = mix(c, BLOOD, clamp((0.33 - blood) * 6, 0, 0.8))
    return c


def fascia_strings(phase, s, t, amount):
    """Thin pale strings of fascia lying over the muscle."""
    v = abs(math.sin(math.pi * (phase * 0.31 + 0.8 * N_WARP(s * 2, t))))
    n = N_HI[0](s, t)
    if v < 0.05 and n > 0.55:
        return clamp(amount * (1 - v / 0.05) * (n - 0.55) * 4, 0, 0.8)
    return 0.0


def cloth(s, t, P):
    w = fbm(N_CLOTH, s, t)
    fold = 0.5 + 0.5 * math.sin(2 * math.pi * (t * 9 + 0.6 * N_WARP(s, t)))
    c = mix(CLOTH, (0.24, 0.21, 0.2), clamp(0.3 * w + 0.25 * fold ** 4, 0, 1))
    c = mix(c, (0.07, 0.06, 0.06), clamp(0.4 * (1 - fold) ** 6, 0, 1))
    weave = (int(s * 900) + int(t * 1400)) % 2
    return mix(c, (0.1, 0.09, 0.09), 0.08 * weave)


def soaked(c, P, s, t, top_y, reach):
    """Blood soaked down into the cloth from the waist, in streaks."""
    streak = N_WARP(s * 3.0, 0.0)
    k = clamp((top_y - P[1]) / (reach * (0.4 + streak)), 0, 1)
    w = fbm(N_LO, s, t)
    if k < 1.0:
        return mix(c, (0.17, 0.02, 0.025), clamp((1 - k) * (0.6 + 0.6 * w), 0, 0.92))
    return c


def paint_limb(s, t, P, N, kind):
    """Arms, hands, legs: fibres along the limb."""
    warp = 0.35 * N_WARP(s, t * 2)
    if kind == 'thigh' and t > LEG_HEM_T + 0.03:
        kind = 'shin'                                                # (the bare ankle, below the trousers)
    if kind == 'thigh':
        c = cloth(s, t, P)
        if kind == 'thigh':
            top = N[1]
            if top > 0.2:                                   # dark stains where blood ran onto his lap
                k = fbm(N_LO, s + 0.4, t)
                if k < 0.45:
                    c = mix(c, (0.17, 0.02, 0.025), clamp((0.45 - k) * 4 * top, 0, 0.85))
        if t > LEG_HEM_T - 0.03:                            # the hem
            c = mix(c, (0.08, 0.07, 0.07), smooth(LEG_HEM_T - 0.03, LEG_HEM_T, t))
        return c
    phase = s * {'palm': 16, 'finger': 6, 'shin': 20, 'foot': 18}.get(kind, 20) + warp
    crease = 0.0
    for b in (0.18, 0.47, 0.71):                           # where the muscles meet: dark seams down the limb
        dd = abs(((s - b + 0.5) % 1.0) - 0.5)
        crease = max(crease, 1 - smooth(0.0, 0.025 + 0.01 * N_WARP(t, s), dd))
    c = muscle(phase, s, t, crease=crease, wet_seed=0.13 * len(kind))
    end = 0.0
    if kind == 'shin':
        end = 0.6
    elif kind in ('palm', 'foot'):
        end = 0.45 if N[2] > 0.3 or kind == 'foot' else 0.15
    if end > 0:                                             # pale tendons at the wrists, ankles, backs of the hands
        tend = 0.5 + 0.5 * math.sin(2 * math.pi * (s * 14 + 0.3 * N_WARP(s, t)))
        c = mix(c, FASCIA, clamp(end * tend ** 6 * 1.3, 0, 0.85))
    if kind == 'finger' and t > 0.78:                       # the nails: still there, yellowed
        if N[2] > 0.35:
            c = mix(c, (0.72, 0.62, 0.48), smooth(0.78, 0.84, t) * 0.85)
    if kind == 'foot':
        toe = 0.5 + 0.5 * math.cos(2 * math.pi * (P[0] * 1 / 0.02))
        c = mix(c, DEEP, smooth(0.78, 0.9, t) * (toe ** 8) * 0.8)
    return c


def paint_trousers(s, t, P, N):
    """His trousers and belt, on the torso's core below the waist (the belt's buckle at the front)."""
    x, y, z = P
    ax = abs(x)
    if y > 1.118:
        c = mix(BELT, (0.2, 0.13, 0.09), 0.3 * fbm(N_LO, s * 2, t))
        if N[2] > 0.6 and ax < 0.022:
            c = (0.48, 0.42, 0.32) if ax > 0.012 or abs(y - 1.141) > 0.012 else (0.1, 0.08, 0.06)
        return soaked(c, P, s, t, 1.19, 0.05)
    return soaked(cloth(s, t, P), P, s, t, 1.165, 0.11)


EYES = (eye_centre(1), eye_centre(-1))


def paint_head(s, t, P, N):
    """The head, painted by where on it each point is (th round, v up)."""
    th = (2 * math.pi * s + math.pi + math.pi) % (2 * math.pi) - math.pi
    v = V_TOP - (V_TOP - V_BOT) * t
    a = abs(th)
    warp = 0.3 * N_WARP(s, t)
    for e in EYES:                                              # the sockets, dark round the eyes
        if length(sub(P, e)) < EYE_R + 0.006:
            return mix(DEEP, (0.07, 0.0, 0.0), 0.6)
    nw = 0.075 * (0.35 + 0.65 * sd.ramp(0.44 - v, 0.0, 0.14))  # the nose's hole
    if 0.27 < v < 0.44 and a < nw:
        k = min(1.0, (nw - a) / 0.02, (v - 0.27) / 0.015, (0.44 - v) / 0.015)
        return mix(DEEP, (0.02, 0.0, 0.0), k)
    if a < 0.5 and abs(v - MOUTH_V) < 0.07:                     # the mouth: black between the teeth, the gums round them
        if abs(v - MOUTH_V) < 0.006 and a < 0.4:
            return (0.03, 0.0, 0.0)
        gum = (0.55, 0.1, 0.12)
        c = mix(gum, RED, sd.ramp(abs(v - MOUTH_V), 0.04, 0.07) + sd.ramp(a, 0.38, 0.5))
        return mix(c, WET, 0.45) if N_SPOT(s * 3, t * 3) > 0.7 else c
    if v < 0:                                                   # the neck
        c = muscle((v * 2.0 + a * 0.4) * 40 + warp, s, t, crease=0.3)
        if a < 0.22 and -0.45 < v < -0.06:                      # the windpipe's rings
            ring = 0.5 + 0.5 * math.sin(2 * math.pi * v * 30)
            c = mix(c, FASCIA, 0.5 * ring ** 3)
        return c
    scalp = sd.smoothstep(v, 0.8, 0.9) if a < 1.8 else sd.smoothstep(v, 0.45, 0.6)
    if scalp > 0:                                               # the top and back of the skull: raw, wet, a few strands of tendon
        c = muscle(th * 26 + v * 8 + warp, s, t, crease=0.25)
        c = mix(c, mix(FASCIA, RED, 0.35), scalp * fascia_strings(th * 12 + warp, s, t, 0.7))
        if fbm(N_LO, s * 2.3, t * 1.7) < 0.32:
            c = mix(c, BLOOD, 0.5)
        return c
    if v > 0.6:
        phase = th * 30 + warp                                  # the forehead: straight up
    elif a > 1.2:
        phase = (v * 3 + a) * 14 + warp                         # the side of the head
    elif v < 0.17:
        phase = (v * 0.5 + a) * 40 + warp                       # jaw and chin
    else:
        phase = (v * 1.2 - a * 0.9) * 40 + warp                 # the cheeks: long fibres down to the mouth
    under_brow = sd.gauss(v - 0.57, 0.03) * (1 - sd.ramp(a, 0.5, 0.8))
    under_cheek = sd.gauss(a - 0.7, 0.25) * sd.gauss(v - 0.3, 0.06)
    c = muscle(phase, s, t, crease=clamp(1.6 * under_brow + 1.2 * under_cheek, 0, 0.9))
    return mix(c, FASCIA, fascia_strings(phase, s, t, 0.6))


def paint_eye(s, t, P, N):
    z = P[2] / EYE_R
    a = math.acos(clamp(z, -1, 1))
    if a < 0.15:
        return (0.02, 0.015, 0.015)
    if a < 0.40:
        ang = math.atan2(P[1], P[0])
        k = 0.5 + 0.5 * math.sin(ang * 40 + 6 * N_WARP(s, t))
        c = mix((0.30, 0.25, 0.21), (0.48, 0.41, 0.32), k * (a - 0.15) / 0.25)
        return mix(c, (0.15, 0.1, 0.08), smooth(0.33, 0.40, a))
    c = mix((0.92, 0.89, 0.83), (0.85, 0.7, 0.66), smooth(0.8, 1.6, a))
    v = abs(N_HI[1](s * 2, t) - 0.5)
    if v < 0.03 + 0.03 * smooth(0.6, 1.6, a):                   # veins, thicker towards the back
        c = mix(c, (0.62, 0.05, 0.06), 0.8)
    if 0.42 < a < 0.62 and 0.6 < (math.atan2(P[1], P[0]) % (2 * math.pi)) < 1.0:
        c = mix(c, (1, 1, 1), 0.6)                              # a wet glint
    return c


def paint_tooth(s, t, P, N):
    c = mix((0.80, 0.72, 0.52), (0.6, 0.48, 0.3), fbm(N_LO, s * 3, t * 3))
    c = mix(c, (0.32, 0.2, 0.13), smooth(0.2, 0.5, abs(s - 0.5)))       # dark between them
    if fbm(N_LO, s * 2 + 0.5, t * 2) < 0.38:
        c = mix(c, (0.45, 0.05, 0.05), 0.6)                             # blood
    return c


TENDON = (0.9, 0.84, 0.78)


def paint_muscle_piece(kind):
    """A muscle piece: s across it, t along it; fibres along it, darker at its edges, white tendon at its ends."""
    t0, t1 = {'muscle': (0.13, 0.13), 'sheet': (0.10, 0.05), 'abs': (0.08, 0.08)}[kind]
    strength = {'muscle': 0.8, 'sheet': 0.55, 'abs': 0.7}[kind]

    def paint_piece(s, t, P, N):
        phase = s * (10 if kind == 'abs' else 18) + 0.35 * N_WARP(s * 2, t * 2)
        edge = (1 - math.sin(math.pi * s)) ** 2
        c = muscle(phase, s + 0.37 * len(kind), t, crease=0.6 * edge)
        c = mix(c, BRIGHT, 0.18 * math.sin(math.pi * s) * math.sin(math.pi * t))
        k = max(1 - smooth(t0 * 0.45, t0, t), smooth(1 - t1, 1 - t1 * 0.45, t))
        if k > 0:
            fib = 0.88 + 0.12 * math.sin(2 * math.pi * (s * 34 + 0.2 * N_WARP(s, t)))
            tend = mul(mix(TENDON, FASCIA, 0.4 * N_LO[1](s, t)), fib)
            c = mix(c, tend, k * strength)
        return c
    return paint_piece


def paint_core_torso(s, t, P, N):
    x, y, z = P
    ax = abs(x)
    if y < 1.165:
        return paint_trousers(s, t, P, N)
    c = mix(muscle(y * 70 + 0.3 * N_WARP(s, t), s, t, crease=0.5), DEEP, 0.45)   # (seen between the muscles)
    front, back = N[2] > 0.35, N[2] < -0.35
    if front and ax < 0.022 and 1.39 < y < 1.61:                # the breastbone
        c = mix(c, mix((0.82, 0.7, 0.62), FASCIA, 0.3 * fbm(N_LO, s * 3, t)), 0.6)
    if front and ax < 0.011 and 1.17 < y < 1.44:                # the pale line down the stomach
        c = mix(c, TENDON, 0.8)
    if front and 1.595 < y < 1.63 and 0.02 < ax < 0.21:         # the collarbones
        c = mix(c, (0.84, 0.72, 0.64), 0.55 * (1 - abs(y - 1.6125) / 0.0175))
    if back and 1.17 < y < 1.37 and ax < 0.015 + (1.37 - y) * 0.75:   # the white sheet of the lower back
        c = mix(c, TENDON, 0.6)
    if abs(N[0]) > 0.45 and 1.24 < y < 1.48:                    # the ribs, between the muscles on the sides
        rib = 0.5 + 0.5 * math.sin(2 * math.pi * (y + 0.25 * abs(z - 0.12)) * 26)
        c = mix(c, (0.8, 0.62, 0.56), 0.6 * smooth(0.75, 1.0, rib))
    return c


def paint_arm_core(s, t, P, N):
    c = mix(muscle(s * 20 + 0.3 * N_WARP(s, t), s, t, crease=0.4), DEEP, 0.4)
    y = P[1]
    if y < -0.4:                                                # the tendons down to the wrist
        tend = 0.5 + 0.5 * math.sin(2 * math.pi * (s * 9 + 0.15 * N_WARP(s, t)))
        c = mix(c, TENDON, smooth(-0.4, -0.48, y) * (0.35 + 0.55 * tend ** 3))
    return c


def paint_ear(s, t, P, N):
    c = muscle(t * 30 + 0.4 * N_WARP(s, t), s, t, crease=0.3)        # (skinned like the rest of him: raw and wet)
    c = mix(c, (0.3, 0.02, 0.04), 0.5 * (1 - math.sin(math.pi * s)) ** 3)
    v = abs(N_HI[1](s * 2, t) - 0.5)
    if v < 0.03:
        c = mix(c, (0.6, 0.08, 0.08), 0.6)
    return c


PAINTERS = {
    'head': paint_head, 'torso': paint_core_torso, 'eye': paint_eye, 'tooth': paint_tooth,
    'muscle': paint_muscle_piece('muscle'), 'sheet': paint_muscle_piece('sheet'), 'abs': paint_muscle_piece('abs'),
    'arm': paint_arm_core, 'ear': paint_ear,
}


def paint(img, rect, surf):
    x0, y0, w, h = RECTS[rect]
    px = img.load()
    g, nrm, nt, ns = surf.paint_grid, surf.paint_normals, surf.nt, surf.ns
    painter = PAINTERS.get(rect)
    for py in range(h):
        fi = (py + 0.5) / h * nt
        i = min(int(fi), nt - 1)
        ti = fi - i
        for pxx in range(w):
            fj = (pxx + 0.5) / w * ns
            j = min(int(fj), ns - 1)
            tj = fj - j
            p = lerp3(lerp3(g[i][j], g[i][j + 1], tj), lerp3(g[i + 1][j], g[i + 1][j + 1], tj), ti)
            n = norm(lerp3(lerp3(nrm[i][j], nrm[i][j + 1], tj), lerp3(nrm[i + 1][j], nrm[i + 1][j + 1], tj), ti))
            s, t = fj / ns, fi / nt
            c = painter(s, t, p, n) if painter else paint_limb(s, t, p, n, rect)
            px[x0 + pxx, y0 + py] = tuple(int(clamp(v, 0, 1) * 255) for v in c) + (255,)


# --- output ---------------------------------------------------------------------------------------------------------
def emit(surfs, origin=(0.0, 0.0, 0.0), flip=False, scale=1.0):
    verts, tris = [], []
    for sf in surfs:
        if isinstance(sf, TriMesh):
            continue
        x0, y0, w, h = RECTS[sf.rect]
        base = len(verts)
        for i in range(sf.nt + 1):
            for j in range(sf.ns + 1):
                p = mul(sub(sf.grid[i][j], origin), scale)
                n = sf.normals[i][j]
                if flip:
                    p, n = mirror_x(p), mirror_x(n)
                u = (x0 + 0.5 + (w - 1) * j / sf.ns) / ATLAS
                v = (y0 + 0.5 + (h - 1) * i / sf.nt) / ATLAS
                verts.append((p, n, (u, v)))
        for i in range(sf.nt):
            for j in range(sf.ns):
                a = base + i * (sf.ns + 1) + j
                b, c, d = a + 1, a + sf.ns + 1, a + sf.ns + 2
                tris += [a, c, d, b]
    for sf in surfs:
        if not isinstance(sf, TriMesh):
            continue
        x0, y0, w, h = RECTS[sf.rect]
        index = {}
        for t3 in sf.tris:
            ids = []
            for q in t3:
                if q not in index:
                    p, n = mul(sub(q, origin), scale), sf.normals[q]
                    if flip:
                        p, n = mirror_x(p), mirror_x(n)
                    su, tv = sf.uv[q]
                    index[q] = len(verts)
                    verts.append((p, n, ((x0 + 0.5 + (w - 1) * su) / ATLAS, (y0 + 0.5 + (h - 1) * tv) / ATLAS)))
                ids.append(index[q])
            tris += [ids[0], ids[1], ids[2], ids[2]]          # (a triangle, as a quad with its last corner twice)
    flat = []
    for p, n, uv in verts:
        flat += [round(v, 4) for v in p] + [round(v, 3) for v in n] + [round(uv[0], 5), round(uv[1], 5)]
    return {'v': flat, 'q': tris}


def build():
    fit_hip()
    lower = legs()
    upper = ([sf.reshaped(bend_s) for sf in torso_parts()]
             + [sf.reshaped(head_tf_s) for sf in head_parts() + teeth()])
    eye_s = eye()
    up, fore = arm()
    hnd = hand()
    return lower, upper, eye_s, up, fore, hnd


def write(lower, upper, eye_s, up, fore, hnd):
    mesh = {
        'atlas': ATLAS,
        'joints': {'hip': tuple(HIP), 'shoulder': bend_s(SHOULDER_REST), 'eye_l': head_tf_s(EYES[0]),
                   'eye_r': head_tf_s(EYES[1]), 'head_basis': [list(r) for r in head_basis()], 'wrist_rest': WRIST_REST,
                   'rest_fingers': norm(REST_FINGERS), 'upper_arm': UPPER_ARM * SCALE, 'forearm': FOREARM * SCALE,
                   'hand': HAND_LEN},
        'parts': {
            'lower': emit(lower),
            'upper': emit(upper, origin=HIP),
            'eye': emit([eye_s], scale=SCALE),
            'upper_arm_l': emit(up, scale=SCALE), 'upper_arm_r': emit(up, flip=True, scale=SCALE),
            'forearm_l': emit(fore, scale=SCALE), 'forearm_r': emit(fore, flip=True, scale=SCALE),
            'hand_l': emit(hnd, scale=SCALE), 'hand_r': emit(hnd, flip=True, scale=SCALE),
        }}
    os.makedirs(os.path.dirname(MESH_OUT), exist_ok=True)
    with open(MESH_OUT, 'w') as f:
        json.dump(mesh, f, separators=(',', ':'))
    img = Image.new('RGBA', (ATLAS, ATLAS), (60, 8, 10, 255))
    done = set()
    for sf in lower + upper + [eye_s] + up + fore + hnd:
        if sf.rect not in done:
            done.add(sf.rect)
            if isinstance(sf, TriMesh):
                x0, y0, w, h = RECTS[sf.rect]
                px = img.load()
                painter = PAINTERS[sf.rect]
                for yy in range(h):
                    for xx in range(w):
                        c = painter((xx + 0.5) / w, (yy + 0.5) / h, (0.0, 0.0, 0.0), sf.outward)
                        px[x0 + xx, y0 + yy] = tuple(int(clamp(v, 0, 1) * 255) for v in c) + (255,)
            else:
                paint(img, sf.rect, sf)
    img.save(TEX_OUT)
    return img


# --- the preview: the same pose maths as the renderer, drawn with a little software rasteriser ----------------------
def rot_z(a):
    c, s = math.cos(a), math.sin(a)
    return ((c, -s, 0), (s, c, 0), (0, 0, 1))


def rot_y(a):
    c, s = math.cos(a), math.sin(a)
    return ((c, 0, s), (0, 1, 0), (-s, 0, c))


def rot_x(a):
    c, s = math.cos(a), math.sin(a)
    return ((1, 0, 0), (0, c, -s), (0, s, c))


def mat_mul(a, b):
    return tuple(tuple(sum(a[i][k] * b[k][j] for k in range(3)) for j in range(3)) for i in range(3))


def mat_vec(m, v):
    return (dot(m[0], v), dot(m[1], v), dot(m[2], v))


def cols(x, y, z):
    return ((x[0], y[0], z[0]), (x[1], y[1], z[1]), (x[2], y[2], z[2]))


def ik(s, w, a, b, pole):
    v = sub(w, s)
    d = clamp(length(v), abs(a - b) + 1e-3, a + b - 1e-4)
    u = norm(v)
    w2 = add(s, mul(u, d))
    ca = (a * a + d * d - b * b) / (2 * a * d)
    p = norm(sub(pole, mul(u, dot(pole, u))))
    e = add(s, add(mul(u, a * ca), mul(p, a * math.sqrt(max(0.0, 1 - ca * ca)))))
    return e, w2, p


def frame(ydir, front):
    y = norm(ydir)
    z = norm(sub(front, mul(y, dot(front, y))))
    x = cross(y, z)
    return cols(x, y, z)


# The chair's arms, wings and back in his frame (the left ones; the right are mirrored), which his arms must keep out
# of: from models/block/wingback_chair.json.
CHAIR = [(0.4375, 0.6875, -0.3125, 0.6875, 1.125, 0.625), (0.4375, 1.125, -0.3125, 0.625, 1.9375, -0.125),
         (-0.625, 0.6875, -0.625, 0.625, 2.0, -0.3125), (-0.4375, 0.6875, -0.3125, 0.4375, 0.875, 0.625)]
ARM_R = 0.07


def in_chair(p):
    for x1, y1, z1, x2, y2, z2 in CHAIR:
        for sx in (1, -1):
            lo, hi = (x1, x2) if sx > 0 else (-x2, -x1)
            if lo - ARM_R < p[0] < hi + ARM_R and y1 - ARM_R < p[1] < y2 + ARM_R and z1 - ARM_R < p[2] < z2 + ARM_R:
                return True
    return False


def arm_clear(sh, e, w, tip):
    for k in range(2, 11):
        t = k / 10
        if in_chair(lerp3(sh, e, t)) or in_chair(lerp3(e, w, t)) or in_chair(lerp3(w, tip, t)):
            return False
    return True


POLES = ((0.6, -0.3, -0.7), (0.3, -0.9, -0.3), (0.85, -0.3, -0.45), (0.8, 0.35, -0.5), (0.3, 0.9, -0.3))


# Reaching, the elbow moves smoothly (never jumping from one way to another): from hanging down and back, it lifts out
# to the side and a little forward as the hand goes up over the chair's arm, then eases down as the hand reaches the
# item. Checked along the whole reach: nothing goes through the chair.
REACH_REST, REACH_MID, REACH_END = (0.6, -0.3, -0.7), (1.0, 0.4, 0.3), (1.0, 0.0, 0.2)
REACH_ARC, REACH_DELAY = 0.5, 0.2


def reach_pole(lean, sx):
    r, mi, en = [(p[0] * sx, p[1], p[2]) for p in (REACH_REST, REACH_MID, REACH_END)]
    return norm(lerp3(lerp3(r, mi, lean), lerp3(mi, en, lean), lean))


def arm_ik(sh, w, sx, f):
    """At rest, the elbow: the first of the ways it can point (down and back first) that keeps the arm out of the chair."""
    best = None
    for px, py, pz in POLES:
        e, w2, p = ik(sh, w, UPPER_ARM * SCALE, FOREARM * SCALE, (px * sx, py, pz))
        if best is None:
            best = (e, w2, p)
        if arm_clear(sh, e, w2, add(w2, mul(f, HAND_LEN))):
            return e, w2, p
    return best


def hand_frame(f):
    """The hand's frame: fingers along f, the back of the hand up (or forward, when the hand hangs straight down)."""
    k = abs(f[1])
    return frame(mul(f, -1), norm(add(mul((0.0, 1.0, 0.0), 1 - k), mul((0.0, 0.0, 1.0), k))))


def pose(sx, lean, side, item):
    """The arm on side sx (1 left, -1 right): matrices and origins for upper arm, forearm and hand."""
    upper_m = upper_matrix(lean, side, item)
    sh_rest = bend_s(SHOULDER_REST)
    sh = add(HIP, mat_vec(upper_m, sub((sh_rest[0] * sx, sh_rest[1], sh_rest[2]), HIP)))
    rest_w = (WRIST_REST[0] * sx, WRIST_REST[1], WRIST_REST[2])
    rest_f = norm((REST_FINGERS[0] * sx, REST_FINGERS[1], REST_FINGERS[2]))
    reaching = item is not None and sx == side and lean > 0
    if reaching:
        f_r = norm(add(norm(sub(item, sh)), (0, -0.35, 0)))
        w_r = add(sub(item, mul(f_r, 0.13)), (0, 0.035, 0))
        out = smooth(REACH_DELAY, 1.0, lean)                  # (the hand rises first, then goes out, up and over)
        lift = REACH_ARC * math.sin(math.pi * min(1.0, lean / (1 - REACH_DELAY / 2)))
        w = add(lerp3(rest_w, w_r, out), (0, lift, 0))
        f = norm(lerp3(rest_f, f_r, out))
        e, w2, p = ik(sh, w, UPPER_ARM * SCALE, FOREARM * SCALE, reach_pole(lean, sx))
    else:
        w, f = rest_w, rest_f
        e, w2, p = arm_ik(sh, w, sx, f)
    m_up = frame(sub(sh, e), mul(p, -1))
    m_fore = frame(sub(e, w2), mul(p, -1))
    m_hand = hand_frame(f)
    return [(m_up, sh), (m_fore, e), (m_hand, w2)]


# reaching, he hauls himself up out of his slump: forward, over to the side and turned towards it
LEAN_ROLL, LEAN_PITCH = math.radians(22), math.radians(48)


def upper_matrix(lean, side, item=None):
    """Turned towards the item (however far round it is), leaning forward only as much as it's in front of him."""
    ang = math.atan2(item[0], item[2]) if item else side * 1.2
    twist = clamp(0.35 * ang, -0.65, 0.65)
    pitch = LEAN_PITCH * clamp(0.75 + 0.25 * math.cos(ang), 0.5, 1.0)       # (always forward, out from between the wings)
    return mat_mul(rot_y(twist * lean), mat_mul(rot_z(-side * LEAN_ROLL * 0.5 * lean), rot_x(pitch * lean)))


def eye_angles(centre, target, m):
    v = mat_vec(tuple(zip(*m)), sub(target, centre))         # into the head's frame
    yaw = clamp(math.atan2(v[0], v[2]), -math.radians(40), math.radians(40))
    pitch = clamp(math.atan2(v[1], math.hypot(v[0], v[2])), -math.radians(40), math.radians(45))
    return yaw, pitch


def placed(surfs, m, o, origin=(0, 0, 0), flip=False, scale=1.0):
    out = []
    for sf in surfs:
        if isinstance(sf, TriMesh):
            f = lambda q: add(o, mat_vec(m, mul(mirror_x(sub(q, origin)) if flip else sub(q, origin), scale)))
            out.append((sf, [tuple(f(q) for q in t3) for t3 in sf.tris], [tuple(mat_vec(m, sf.normals[q]) for q in t3) for t3 in sf.tris],
                        [tuple(sf.uv[q] for q in t3) for t3 in sf.tris]))
            continue
        g = [[add(o, mat_vec(m, mul(mirror_x(sub(p, origin)) if flip else sub(p, origin), scale))) for p in row] for row in sf.grid]
        nn = [[mat_vec(m, mirror_x(n) if flip else n) for n in row] for row in sf.normals]
        out.append((sf, g, nn))
    return out


def chair_boxes():
    with open(os.path.join(ASSETS, 'models', 'block', 'wingback_chair.json')) as f:
        model = json.load(f)
    boxes = []
    for e in model['elements']:
        (x1, y1, z1), (x2, y2, z2) = e['from'], e['to']
        boxes.append(((8 - x2) / 16, y1 / 16, (8 - z2) / 16, (8 - x1) / 16, y2 / 16, (8 - z1) / 16))
    return boxes


def scene(model, lean, side, item, look):
    lower, upper, eye_s, up, fore, hnd = model
    m_up = upper_matrix(lean, side, item)
    items = placed(lower, ((1, 0, 0), (0, 1, 0), (0, 0, 1)), (0, 0, 0))
    items += placed(upper, m_up, HIP, origin=HIP)
    m_head = mat_mul(m_up, head_basis())
    centres = [add(HIP, mat_vec(m_up, sub(head_tf_s(e), HIP))) for e in EYES]
    yaw, pitch = eye_angles(lerp3(centres[0], centres[1], 0.5), look, m_head)   # (both the same way: no squint)
    for c in centres:
        items += placed([eye_s], mat_mul(m_head, mat_mul(rot_y(yaw), rot_x(-pitch))), c, scale=SCALE)
    for sx in (1, -1):
        (mu, su), (mf, ef), (mh, wh) = pose(sx, lean, side, item)
        items += placed(up, mu, su, flip=sx < 0, scale=SCALE)
        items += placed(fore, mf, ef, flip=sx < 0, scale=SCALE)
        items += placed(hnd, mh, wh, flip=sx < 0, scale=SCALE)
    return items


def render(items, tex, eye_pos, target, size=(420, 560), fov=0.9, boxes=(), extra=()):
    W, H = size
    img = Image.new('RGB', size, (34, 30, 30))
    zb = [[1e9] * W for _ in range(H)]
    px = img.load()
    fwd = norm(sub(target, eye_pos))
    right = norm(cross(fwd, (0, 1, 0)))
    upv = cross(right, fwd)
    f = (H / 2) / math.tan(fov / 2)
    light = norm((0.4, 0.8, 0.6))
    tw, th = tex.size
    tpx = tex.load()

    def proj(p):
        v = sub(p, eye_pos)
        z = dot(v, fwd)
        return (W / 2 + dot(v, right) * f / z, H / 2 - dot(v, upv) * f / z, z)

    def tri(a, b, c, shade_fn):
        (x0, y0, z0), (x1, y1, z1), (x2, y2, z2) = a[0], b[0], c[0]
        if min(z0, z1, z2) < 0.05:
            return
        area = (x1 - x0) * (y2 - y0) - (x2 - x0) * (y1 - y0)
        if abs(area) < 1e-9:
            return
        minx, maxx = max(int(min(x0, x1, x2)), 0), min(int(max(x0, x1, x2)) + 1, W - 1)
        miny, maxy = max(int(min(y0, y1, y2)), 0), min(int(max(y0, y1, y2)) + 1, H - 1)
        for yy in range(miny, maxy + 1):
            for xx in range(minx, maxx + 1):
                cx, cy = xx + 0.5, yy + 0.5
                w0 = ((x1 - cx) * (y2 - cy) - (x2 - cx) * (y1 - cy)) / area
                w1 = ((x2 - cx) * (y0 - cy) - (x0 - cx) * (y2 - cy)) / area
                w2 = 1 - w0 - w1
                if w0 < -1e-6 or w1 < -1e-6 or w2 < -1e-6:
                    continue
                z = w0 * z0 + w1 * z1 + w2 * z2
                if z < zb[yy][xx]:
                    zb[yy][xx] = z
                    px[xx, yy] = shade_fn(w0, w1, w2)

    for (x1, y1, z1, x2, y2, z2) in boxes:
        corners = [(x, y, z) for x in (x1, x2) for y in (y1, y2) for z in (z1, z2)]
        faces = [(0, 1, 3, 2, (-1, 0, 0)), (4, 6, 7, 5, (1, 0, 0)), (0, 4, 5, 1, (0, -1, 0)), (2, 3, 7, 6, (0, 1, 0)),
                 (0, 2, 6, 4, (0, 0, -1)), (1, 5, 7, 3, (0, 0, 1))]
        for a, b, c, d, n in faces:
            k = 0.35 + 0.55 * max(0.0, dot(n, light))
            col = (int(70 * k), int(38 * k), int(24 * k))
            pa, pb, pc, pd = (proj(corners[q]) for q in (a, b, c, d))
            tri((pa,), (pb,), (pc,), lambda *w, col=col: col)
            tri((pa,), (pc,), (pd,), lambda *w, col=col: col)
    for entry in list(items) + list(extra):
        if len(entry) == 4:                                    # (loose triangles)
            sf, tris, nrms, uvs = entry
            x0r, y0r, wr, hr = RECTS[sf.rect]
            for t3, n3, uv3 in zip(tris, nrms, uvs):
                def shade_t(w0, w1, w2, n3=n3, uv3=uv3):
                    ws = (w0, w1, w2)
                    u = sum(ws[k] * uv3[k][0] for k in range(3))
                    v = sum(ws[k] * uv3[k][1] for k in range(3))
                    n = norm(tuple(sum(ws[k] * n3[k][q] for k in range(3)) for q in range(3)))
                    c = tpx[min(int(x0r + u * (wr - 1) + 0.5), tw - 1), min(int(y0r + v * (hr - 1) + 0.5), th - 1)]
                    k = 0.42 + 0.58 * max(0.0, dot(n, light))
                    return (int(c[0] * k), int(c[1] * k), int(c[2] * k))
                tri((proj(t3[0]),), (proj(t3[1]),), (proj(t3[2]),), shade_t)
            continue
        sf, g, nn = entry
        x0r, y0r, wr, hr = RECTS[sf.rect]
        P = [[proj(p) for p in row] for row in g]
        for i in range(sf.nt):
            for j in range(sf.ns):
                quad = [(i, j), (i + 1, j), (i + 1, j + 1), (i, j + 1)]
                for t3 in ((0, 1, 2), (0, 2, 3)):
                    vs = [quad[k] for k in t3]

                    def shade(w0, w1, w2, vs=vs):
                        ws = (w0, w1, w2)
                        u = sum(ws[k] * vs[k][1] / sf.ns for k in range(3))
                        v = sum(ws[k] * vs[k][0] / sf.nt for k in range(3))
                        n = norm(tuple(sum(ws[k] * nn[vs[k][0]][vs[k][1]][q] for k in range(3)) for q in range(3)))
                        c = tpx[min(int(x0r + u * (wr - 1) + 0.5), tw - 1), min(int(y0r + v * (hr - 1) + 0.5), th - 1)]
                        k = 0.42 + 0.58 * max(0.0, dot(n, light))
                        return (int(c[0] * k), int(c[1] * k), int(c[2] * k))
                    tri((P[vs[0][0]][vs[0][1]],), (P[vs[1][0]][vs[1][1]],),
                        (P[vs[2][0]][vs[2][1]],), shade)
    return img


def preview(out_dir, model, tex):
    boxes = chair_boxes()
    item = (-1.85, 1.04, 0.77)                        # the Magic Block's table on his right, a little in front
    block = (item[0] - 0.44, 0.0, item[2] - 0.44, item[0] + 0.44, 1.0, item[2] + 0.44)
    cam_front = (0.9, 1.7, 3.6)
    a = render(scene(model, 0.0, -1, None, cam_front), tex, cam_front, (0.0, 1.35, 0.3), boxes=boxes + [block])
    cam_side = (-0.6, 2.2, 3.8)
    b = render(scene(model, 1.0, -1, item, item), tex, cam_side, (-0.8, 1.2, 0.2), boxes=boxes + [block])
    hc = head_tf_s(HEAD_C)
    cam_face = add(hc, (0.12, 0.05, 0.62))
    c = render(scene(model, 0.0, -1, None, cam_face), tex, cam_face, hc, fov=0.55)
    cam_left = (2.6, 1.5, 2.4)
    d = render(scene(model, 0.0, -1, None, cam_left), tex, cam_left, (0.0, 1.1, 0.3), boxes=boxes)
    sheet = Image.new('RGB', (a.width * 4, a.height))
    for k, im in enumerate((a, b, c, d)):
        sheet.paste(im, (k * a.width, 0))
    path = os.path.join(out_dir, 'unnamed_man_preview.png')
    sheet.save(path)
    print('preview:', path)
    # close-ups without the chair: his chest, his back, his face from the side (the ear), and from below
    rest = scene(model, 0.0, -1, None, (0.0, 1.6, 3.0))
    views = [((0.15, 1.45, 1.35), (0.0, 1.35, 0.1)), ((0.3, 1.5, -1.6), (0.0, 1.35, 0.0)),
             (add(hc, (0.7, 0.05, 0.25)), hc), (add(hc, (0.35, -0.12, 0.55)), hc)]
    shots = [render(rest, tex, cam, tgt, fov=0.75) for cam, tgt in views]
    detail = Image.new('RGB', (shots[0].width * 4, shots[0].height))
    for k, im in enumerate(shots):
        detail.paste(im, (k * shots[0].width, 0))
    detail.save(os.path.join(out_dir, 'unnamed_man_detail.png'))


def export_pose(items):
    """Posed triangles for the web viewer: positions, normals, texture places (0..1, from the top) and indices."""
    P, N, U, I = [], [], [], []
    for entry in items:
        if len(entry) == 4:
            sf, tris, nrms, uvs = entry
            x0, y0, w, h = RECTS[sf.rect]
            for t3, n3, uv3 in zip(tris, nrms, uvs):
                for k in range(3):
                    I.append(len(P) // 3)
                    P.extend(t3[k]); N.extend(n3[k])
                    U.extend(((x0 + 0.5 + (w - 1) * uv3[k][0]) / ATLAS, (y0 + 0.5 + (h - 1) * uv3[k][1]) / ATLAS))
            continue
        sf, g, nn = entry
        x0, y0, w, h = RECTS[sf.rect]
        base = len(P) // 3
        for i in range(sf.nt + 1):
            for j in range(sf.ns + 1):
                P.extend(g[i][j]); N.extend(nn[i][j])
                U.extend(((x0 + 0.5 + (w - 1) * j / sf.ns) / ATLAS, (y0 + 0.5 + (h - 1) * i / sf.nt) / ATLAS))
        for i in range(sf.nt):
            for j in range(sf.ns):
                a = base + i * (sf.ns + 1) + j
                b, c, d = a + 1, a + sf.ns + 1, a + sf.ns + 2
                I += [a, c, d, a, d, b]
    # each triangle's colour (the skin under its middle), for a viewer that can't use the texture (no WebGL)
    tex = Image.open(TEX_OUT).convert('RGB')
    tp = tex.load()
    C = []
    for k in range(0, len(I), 3):
        u = sum(U[I[k + q] * 2] for q in range(3)) / 3
        v = sum(U[I[k + q] * 2 + 1] for q in range(3)) / 3
        C.extend(tp[min(int(u * ATLAS), ATLAS - 1), min(int(v * ATLAS), ATLAS - 1)])
    return {'p': [round(v, 4) for v in P], 'n': [round(v, 3) for v in N], 'uv': [round(v, 5) for v in U], 'i': I, 'c': C}


def viewer(out_dir, model):
    """Writes the web viewer's data (art/viewer/: his two poses, the chair's boxes) beside its page."""
    os.makedirs(out_dir, exist_ok=True)
    look = (0.0, 1.6, 3.0)
    item = (-1.85, 1.04, 0.77)          # (on the table: two blocks to his right, a little in front, as the chair's turned)
    poses = {'rest': scene(model, 0.0, -1, None, look), 'reach': scene(model, 1.0, -1, item, item)}
    for name, items in poses.items():
        with open(os.path.join(out_dir, 'pose_%s.json' % name), 'w') as f:
            json.dump(export_pose(items), f, separators=(',', ':'))
    with open(os.path.join(out_dir, 'chair.json'), 'w') as f:
        json.dump({'boxes': chair_boxes(), 'magic': (item[0] - 0.44, 0.0, item[2] - 0.44, item[0] + 0.44, 1.0, item[2] + 0.44), 'item': item}, f)
    Image.open(TEX_OUT).save(os.path.join(out_dir, 'unnamed_man.png'))
    print('viewer data:', out_dir)


if __name__ == '__main__':
    args = [a for a in sys.argv[1:] if not a.startswith('--')]
    model = build()
    tex = write(*model)
    print('wrote', MESH_OUT, 'and', TEX_OUT)
    if args:
        preview(args[0], model, tex)
    if '--viewer' in sys.argv:
        viewer(os.path.join(HERE, '..', 'viewer'), model)
