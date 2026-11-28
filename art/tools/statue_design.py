"""Designs Avolition's statues (the Heroine and the Guardian) as pictures first, so they can be got right cheaply
before the game builds them.

Each statue is made of carved parts. A part is a stack of cross-sections up its height; each cross-section is its
radius all the way round (r for every angle, 0 = straight ahead, +z). Features are cut into those radii with sharp
ramps, not smooth blends, so the stone has edges: the brow ledge, the plane of the cheek, the bridge and tip of the
nose, the line of the jaw, the folds of a gown. Arms are tubes along a line. Rendered flat-shaded (each little facet
one tone), so the carving shows.

Writes art/statue_heroine.png and art/statue_guardian.png: front, three-quarter, side, and the face close up.
Run: python3 art/tools/statue_design.py [heroine] [guardian]   (needs Pillow; both if neither named)
"""
import math
import os

from PIL import Image

OUT = os.path.join(os.path.dirname(__file__), "..")


def ramp(x, a, b):
    """0 below a, 1 above b, straight between (a sharp-edged step)."""
    if b == a:
        return 1.0 if x >= a else 0.0
    return max(0.0, min(1.0, (x - a) / (b - a)))


def band(x, a, b, edge):
    """1 between a and b, falling to 0 over `edge` outside them (a raised or cut band with crisp sides)."""
    return min(ramp(x, a - edge, a), 1 - ramp(x, b, b + edge))


# ================================================================ heads
def head_radius(th, v, female):
    """The head's radius at angle th (radians, 0 = front) and height v (0 chin .. 1 crown), in head units.
    Its front is a carved face; its back and top are the skull, and (for her) the hair is a part of its own."""
    deg = math.degrees(th)
    a = abs(deg)
    # the skull: an egg, widest at the temples, narrowing to the jaw
    width = 0.50 + 0.10 * ramp(v, 0.0, 0.35) + 0.02 * ramp(v, 0.35, 0.6)
    if v > 0.6:
        width *= math.sqrt(max(0.0, 1 - ((v - 0.6) / 0.42) ** 2))
    depth_front = 0.56 + 0.06 * ramp(v, 0.0, 0.3)
    depth_back = 0.62 + 0.08 * ramp(v, 0.2, 0.55)
    if v > 0.6:
        s = math.sqrt(max(0.0, 1 - ((v - 0.6) / 0.42) ** 2))
        depth_front *= s
        depth_back *= s
    # an ellipse round, the front a little flattened (the plane of the face)
    cz = depth_front if a < 90 else depth_back
    r = 1.0 / math.sqrt((math.sin(th) / max(width, 1e-3)) ** 2 + (math.cos(th) / max(cz, 1e-3)) ** 2)
    if a < 55 and v < 0.62:
        r = min(r, (depth_front + 0.02) / max(math.cos(th), 0.2))   # (the flat front of the face)
    # the jaw: a hard line from below the ear to the chin
    jaw = (0.62 if female else 0.66) + 0.28 * ramp(v, 0.02, 0.3)
    if 25 < a < 100 and v < 0.32:
        r *= jaw + (1 - jaw) * ramp(a, 100, 25) * 0
        r *= 1 - (1 - jaw) * ramp(a, 25, 60) * (1 - ramp(v, 0.02, 0.32))
    front = 1 - ramp(a, 30, 70)
    near = 1 - ramp(a, 0, 14)
    # the brow: a ledge across, sharp underneath
    r += (0.035 if female else 0.06) * band(v, 0.58, 0.64, 0.015) * (1 - ramp(a, 35, 55))
    # the eye sockets either side of the nose, cut flat, the eyeball in each
    sock = band(v, 0.47, 0.58, 0.02) * band(a, 14, 38, 5)
    r -= 0.075 * sock
    ball = max(0.0, 1 - ((a - 26) / 10) ** 2 - ((v - 0.525) / 0.045) ** 2)
    r += 0.06 * math.sqrt(ball)
    # the cheekbones
    r += 0.025 * band(v, 0.38, 0.47, 0.03) * band(a, 30, 55, 8)
    # the nose: bridge from between the brows, widening to the tip, the underside cut flat
    if 0.33 <= v <= 0.6:
        t = (0.6 - v) / 0.27                                          # 0 at the bridge, 1 at the tip
        half = 6 + 7 * t
        out = (0.03 + (0.15 if female else 0.19) * t ** 1.2) * (1 - ramp(a, half * 0.6, half))
        r += out
    # lips (upper and lower, a line between) and the chin
    r += (0.045 if female else 0.03) * band(v, 0.215, 0.27, 0.012) * (1 - ramp(a, 12, 22))
    r += (0.04 if female else 0.03) * band(v, 0.15, 0.2, 0.012) * (1 - ramp(a, 10, 20))
    r -= 0.02 * band(v, 0.2, 0.21, 0.004) * (1 - ramp(a, 14, 22))
    r += 0.05 * band(v, 0.03, 0.12, 0.03) * (1 - ramp(a, 14, 26))
    # the ears
    r += 0.07 * band(v, 0.36, 0.58, 0.03) * band(a, 82, 98, 4)
    return r * (front * 1.0 + (1 - front) * 1.0)


# ================================================================ meshes
def loft(radius, y0, y1, ny, nth, centre=(0, 0), scale=1.0, yscale=1.0):
    """Triangles of a part: its radius at each angle and height (radius(th, v) with v 0..1 up it; None for no
    stone there), stacked from y0 to y1."""
    rows = []
    for j in range(ny + 1):
        v = j / ny
        y = y0 + (y1 - y0) * v
        row = []
        for i in range(nth):
            th = -math.pi + 2 * math.pi * i / nth
            r = radius(th, v)
            row.append(None if r is None else (centre[0] + math.sin(th) * r * scale, y, centre[1] + math.cos(th) * r * scale))
        rows.append(row)
    tris = []
    for j in range(ny):
        for i in range(nth):
            a, b = rows[j][i], rows[j][(i + 1) % nth]
            c, d = rows[j + 1][(i + 1) % nth], rows[j + 1][i]
            if None in (a, b, c, d):
                continue
            tris.append((a, b, c))
            tris.append((a, c, d))
    return tris


def tube(points, radii, nth=10):
    """A limb: a tube through the points, its radius at each."""
    tris = []
    rings = []
    u = None
    for k, p in enumerate(points):
        q = points[min(k + 1, len(points) - 1)]
        o = points[max(k - 1, 0)]
        d = [q[i] - o[i] for i in range(3)]
        l = math.sqrt(sum(x * x for x in d)) or 1
        d = [x / l for x in d]
        if u is None:                                       # (the first ring's frame, then carried along without twisting)
            up = (0, 1, 0) if abs(d[1]) < 0.9 else (1, 0, 0)
            u = cross(d, up)
        else:
            dot = sum(u[i] * d[i] for i in range(3))
            u = [u[i] - dot * d[i] for i in range(3)]
        ul = math.sqrt(sum(x * x for x in u)) or 1
        u = [x / ul for x in u]
        w = cross(d, u)
        ring = []
        for i in range(nth):
            t = 2 * math.pi * i / nth
            ring.append(tuple(p[n] + (u[n] * math.cos(t) + w[n] * math.sin(t)) * radii[k] for n in range(3)))
        rings.append(ring)
    for k in range(len(rings) - 1):
        for i in range(nth):
            a, b = rings[k][i], rings[k][(i + 1) % nth]
            c, d = rings[k + 1][(i + 1) % nth], rings[k + 1][i]
            tris += [(a, b, c), (a, c, d)]
    return tris


def box(x0, y0, z0, x1, y1, z1):
    p = [(x0, y0, z0), (x1, y0, z0), (x1, y0, z1), (x0, y0, z1), (x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1)]
    faces = [(0, 1, 2, 3), (7, 6, 5, 4), (0, 4, 5, 1), (1, 5, 6, 2), (2, 6, 7, 3), (3, 7, 4, 0)]
    tris = []
    for f in faces:
        tris += [(p[f[0]], p[f[1]], p[f[2]]), (p[f[0]], p[f[2]], p[f[3]])]
    return tris


def cross(a, b):
    return (a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0])


# ================================================================ the Heroine (classical woman)
def lerp_curve(points, x):
    """A smooth curve through (x, y) points (monotone cubic: no kinks at the points, no overshoot between them)."""
    if x <= points[0][0]:
        return points[0][1]
    if x >= points[-1][0]:
        return points[-1][1]
    n = len(points)
    sl = [(points[i + 1][1] - points[i][1]) / (points[i + 1][0] - points[i][0]) for i in range(n - 1)]
    def tangent(i):
        if i == 0:
            return sl[0]
        if i == n - 1:
            return sl[-1]
        if sl[i - 1] * sl[i] <= 0:
            return 0.0
        return 2 / (1 / sl[i - 1] + 1 / sl[i])
    for i in range(n - 1):
        x0, y0 = points[i]
        x1, y1 = points[i + 1]
        if x <= x1:
            h = x1 - x0
            t = (x - x0) / h
            return ((2 * t ** 3 - 3 * t ** 2 + 1) * y0 + (t ** 3 - 2 * t ** 2 + t) * h * tangent(i)
                    + (-2 * t ** 3 + 3 * t ** 2) * y1 + (t ** 3 - t ** 2) * h * tangent(i + 1))
    return points[-1][1]


def smoothstep(x, a, b):
    t = ramp(x, a, b)
    return t * t * (3 - 2 * t)


def gauss(x, w):
    return math.exp(-(x / w) ** 2)


# Her face from the side: how far forward of the head's axis the middle of the face comes (head units: chin to crown
# is 1), from the chin (v 0) to the crown; the back of her head; her head's half-width. The features (nose, lips)
# stand out from it only near the middle line.
PROFILE = [(0.0, 0.21), (0.05, 0.35), (0.12, 0.39), (0.2, 0.398), (0.3, 0.408), (0.55, 0.42),
           (0.615, 0.44), (0.7, 0.43), (0.82, 0.385), (0.93, 0.26), (1.0, 0.0)]
BACK = [(0.0, 0.1), (0.15, 0.22), (0.27, 0.38), (0.38, 0.46), (0.55, 0.48), (0.75, 0.44), (0.9, 0.32), (1.0, 0.0)]
# the jaw's lower edge (and the skull's, behind): its height at each angle from straight ahead; under it, the neck
JAW = [(0.0, 0.0), (0.6, 0.025), (1.2, 0.06), (1.6, 0.1), (1.85, 0.16), (2.05, 0.22), (2.4, 0.22), (math.pi, 0.22)]
WIDTH = [(0.0, 0.08), (0.06, 0.17), (0.14, 0.235), (0.25, 0.29), (0.4, 0.335), (0.55, 0.36), (0.75, 0.355), (0.9, 0.28), (1.0, 0.0)]
NOSE = [(0.25, 0.0), (0.275, 0.035), (0.297, 0.072), (0.318, 0.082), (0.345, 0.077), (0.45, 0.055), (0.56, 0.03), (0.61, 0.01),
        (0.64, 0.0)]
LIPS = [(0.13, 0.0), (0.165, 0.017), (0.188, 0.018), (0.2, 0.004), (0.212, 0.01), (0.23, 0.017), (0.25, 0.01), (0.268, 0.0)]
EYE_TH, EYE_V = 0.34, 0.505
NECK_R, NECK_OFF = 0.19, 0.02                           # (the neck, in head units, round the head's axis)                                  # (her eyes: the angle off the middle, the height)


def face(th, v):
    """Her head's radius at angle th (0 = straight ahead) and height v (0 chin .. 1 crown), head units."""
    a = abs(th)
    w, fz, bz = lerp_curve(WIDTH, v), lerp_curve(PROFILE, v), lerp_curve(BACK, v)
    depth = fz if a < math.pi / 2 else bz
    # (the face curving back from the nose to the temples, not flat across; rounder at the forehead, round behind)
    e = (1.6 + 0.45 * smoothstep(v, 0.6, 0.85)) if a < math.pi / 2 else 2.0
    c, s_ = abs(math.cos(th)), abs(math.sin(th))
    r = 1.0 / (((s_ / max(w, 1e-3)) ** e + (c / max(depth, 1e-3)) ** e) ** (1 / e))
    # the nose, a narrow ridge widening to the nostrils
    r += lerp_curve(NOSE, v) * gauss(th, 0.075 + 0.05 * smoothstep(-v, -0.45, -0.29))
    r += 0.012 * gauss(abs(th) - 0.13, 0.05) * gauss(v - 0.3, 0.022)              # the nostrils' wings
    r -= 0.008 * gauss(abs(th) - 0.17, 0.04) * gauss(v - 0.295, 0.02)             # (the crease round them)
    # the lips: the mouth's line cut between them, the corners pressed in
    # the chin, rounded, with the hollow above it
    r += 0.03 * math.exp(-(th / 0.22) ** 2) * gauss(v - 0.07, 0.045)
    r -= 0.012 * math.exp(-(th / 0.2) ** 2) * gauss(v - 0.135, 0.02)
    mouth = math.exp(-abs(th / 0.19) ** 2.5)                      # (a mouth with corners, not a band)
    r += lerp_curve(LIPS, v) * mouth * (1 + 0.4 * gauss(th, 0.06) * band(v, 0.21, 0.26, 0.01))
    r -= 0.012 * gauss(v - 0.2, 0.006) * math.exp(-(th / 0.23) ** 4)              # the line between the lips
    r -= 0.008 * gauss(th, 0.04) * gauss(v - 0.262, 0.012)                        # (the philtrum)
    r -= 0.006 * gauss(abs(th) - 0.23, 0.05) * gauss(v - 0.2, 0.03)
    # the brow: a soft ridge over the eyes
    for sgn in (-1, 1):                                       # each brow, arching up and out, apart in the middle
        t = (sgn * th - 0.06) / 0.5
        tc = max(0.0, min(1.0, t))
        vb = 0.592 + 0.016 * math.sin(math.pi * tc ** 1.4) + 0.002 * tc
        dv = v - vb
        m = smoothstep(t, -0.15, 0.12) * (1 - smoothstep(t, 0.85, 1.12))
        r += m * 0.012 * math.exp(-(dv / (0.012 if dv < 0 else 0.03)) ** 2)
    for sgn in (-1, 1):
        r += eye(th - sgn * EYE_TH, v - EYE_V, sgn * th)
    r += 0.008 * gauss(abs(th) - 0.55, 0.25) * gauss(v - 0.38, 0.07)               # (the cheeks' soft fullness)
    r += 0.008 * gauss(a - 1.0, 0.3) * gauss(v - 0.43, 0.05)                      # (the cheekbone, running back to the ear)
    r -= 0.007 * gauss(a - 1.05, 0.25) * gauss(v - 0.6, 0.07)                       # (the temple's hollow)
    # under the jaw's edge, the head gives way to the neck
    jv = lerp_curve(JAW, a)
    if v < jv + 0.02:
        neck = NECK_R - NECK_OFF * math.cos(th)
        # (behind, a rounded turn from the neck under the back of the skull; at the jaw, a soft edge)
        back = smoothstep(a, 1.9, 2.4)
        t = ramp(v, jv - 0.07 - 0.1 * back, jv + 0.02 + 0.1 * back)
        k = (1 - back) * t * t * (3 - 2 * t) + back * math.sqrt(max(0.0, 1 - (1 - t) ** 2))
        r = neck + (r - neck) * k
    return r


EYE_W = 0.066            # half the eye's opening across (head units)
EYE_BALL = 0.06          # the eyeball's radius
EYE_R = 0.42             # (the face's radius at the eyes, turning angles into head units)


def eye(dt, dv, inward):
    """One eye, as a change to the face's radius: a socket under the brow, the lids (skin over the eyeball) rounding
    out of it, the eyeball seen through an almond opening between them, the upper lid's crease above. dt, dv: from the
    eye's middle; inward: positive towards the nose."""
    ex, ey = dt * EYE_R, dv
    side = 1 if (dt > 0) == (inward < 0) else -1           # (+1 on the outer side, -1 towards the nose)
    t = max(-1.0, min(1.0, ex / EYE_W))
    q = 1 - t * t
    # the opening: the upper lid arched highest a little towards the nose, the outer corner a touch higher
    tilt = 0.004 * t * side
    upper = 0.025 * q ** 0.6 * (1 + 0.15 * t * -side) + tilt
    lower = -0.015 * q ** 0.8 + tilt
    # the socket: a hollow under the brow, deepest up and in
    r = -0.045 * math.exp(-(ex / 0.1) ** 2 - ((ey - 0.012) / 0.055) ** 2)
    # the lids: a smooth mound over the ball
    mound = 0.03 * math.exp(-(ex / 0.075) ** 2 - (ey / 0.05) ** 2)
    if ey > upper:                                              # the upper lid's fold, its crease above
        d = ey - upper
        mound += 0.006 * math.exp(-(d / 0.008) ** 2) * q ** 0.3
        mound -= 0.004 * math.exp(-((d - 0.02) / 0.006) ** 2) * math.exp(-(ex / 0.06) ** 4)
    elif ey < lower:                                            # (the lower lid's rim)
        mound += 0.003 * math.exp(-((lower - ey) / 0.004) ** 2) * q ** 0.3
    # the eyeball, through the opening, a little behind the lids' edges
    ball = 0.029 - (EYE_BALL - math.sqrt(max(0.0, EYE_BALL ** 2 - ex * ex - ey * ey)))
    inside = min(ey - lower, upper - ey) - 0.003 * max(0.0, abs(ex / EYE_W) - 0.85)
    o = smoothstep(inside, -0.001, 0.006)
    return r + (1 - o) * mound + o * ball


def hair(th, v):
    """Her hair, parted in the middle, combed back in locks over the tops of her ears into the knot; below its line
    it goes under the skin (so the hairline is clean)."""
    a = abs(th)
    line = lerp_curve([(0.0, 0.8), (0.4, 0.77), (0.85, 0.67), (1.2, 0.6), (1.5, 0.565), (1.8, 0.55), (2.1, 0.47), (2.35, 0.31), (2.6, 0.2), (2.8, 0.17),
                       (math.pi, 0.16)], a)
    grow = smoothstep(v, line - 0.03, line + 0.09)            # (thinning to nothing at its edge)
    thick = 0.035 + 0.03 * ramp(a, 1.0, 2.6)
    # the strands, all running back to the knot: lines of the same angle round it, seen from behind
    psi = math.atan2(v - 0.52, math.sin(th) * 1.2)
    back_strands = abs(math.cos(psi * 34)) ** 0.6
    back_locks = (1 - abs(math.sin(psi * 7 + 0.6 * math.sin(v * 9)))) ** 1.5
    # (over the brow and temples they lie along the hairline, swept from the parting, in waves)
    c = v - line
    front_strands = 0.5 * abs(math.cos(c * math.pi / 0.008)) ** 0.6
    front_locks = (1 - abs(math.sin(a * 8 + c * 25))) ** 1.5                   # (the waves' crests, across the flow)
    wf = smoothstep(math.cos(th), -0.3, 0.35)
    strands = wf * front_strands + (1 - wf) * back_strands
    locks = wf * front_locks + (1 - wf) * back_locks
    part = 0.02 * gauss(th, 0.03) * ramp(v, 0.78, 0.9)                       # (the parting)
    close = smoothstep(1 - v, 0.0, 0.06)                                   # (closing over the crown)
    return face(th, v) - 0.005 + (0.005 + thick + 0.012 * locks + 0.006 * strands) * grow * close - part * close


def rope_knot(centre, radius, turns=1.9, rope=0.14, n=150):
    """Her knot: a rope of three twisted strands wound round and in, domed out in the middle (facing back)."""
    cx, cy, cz = centre
    path = []
    total = turns * 2 * math.pi
    for k in range(n + 1):
        a = total * k / n
        R = radius * (1 - 0.82 * k / n)
        dome = 0.22 * math.sqrt(max(0.0, 1 - (R / radius) ** 2))
        tuck = math.sqrt(smoothstep(k / n, 0.0, 0.08))      # (its loose end tucked in, thinning)
        path.append((cx + R * math.cos(a), cy + R * math.sin(a), cz - dome + 0.08 * (1 - tuck), a,
                     rope * (1 - 0.35 * k / n) * (0.25 + 0.75 * tuck)))
    tris = []
    for strand in range(3):
        pts, radii = [], []
        for k, (x, y, z, a, rr) in enumerate(path):
            q = path[min(k + 1, n)]
            o = path[max(k - 1, 0)]
            T = [q[0] - o[0], q[1] - o[1], q[2] - o[2]]
            tl = math.sqrt(sum(c * c for c in T)) or 1
            T = [c / tl for c in T]
            N1 = (math.cos(a), math.sin(a), 0.0)
            N2 = cross(T, N1)
            nl = math.sqrt(sum(c * c for c in N2)) or 1
            N2 = [c / nl for c in N2]
            ph = a * 1.3 + strand * 2 * math.pi / 3
            off = rr * 0.38
            pts.append((x + (N1[0] * math.cos(ph) + N2[0] * math.sin(ph)) * off,
                        y + (N1[1] * math.cos(ph) + N2[1] * math.sin(ph)) * off,
                        z + (N1[2] * math.cos(ph) + N2[2] * math.sin(ph)) * off))
            radii.append(rr * 0.66)
        tris += tube(pts, radii, 10)
    tris += tube([p[:3] for p in path], [p[4] * 0.62 for p in path], 12)    # (the rope's core)
    return tris


# ---------------------------------------------------------------- her ears
# An ear is sculpted as a solid in its own frame (x: back along the head from where it joins at the front, y: up from
# the lobe's bottom, z: out from the head; head units), as a distance field: a cupped shell, the rolled rim round it
# in a C from inside the bowl over the top and down the back to the lobe, the ridge inside the rim forking at the top,
# the flap in front of the bowl and the knob under it, the soft lobe, all melted together, the bowl carved deep. Its
# surface is found by surface nets, then wrapped onto the side of the head.
EAR_W, EAR_H = 0.18, 0.32
EAR_SCALE = 0.9
EAR_V, EAR_BACK, EAR_TILT = 0.295, 0.0, 0.22   # (the lobe's bottom height, how far behind the middle its front is, tilt)
HELIX = [(0.3, 0.55, 0.009), (0.16, 0.6, 0.012), (0.07, 0.7, 0.015), (0.1, 0.85, 0.016), (0.27, 0.97, 0.017),
         (0.52, 1.0, 0.017), (0.77, 0.93, 0.016), (0.93, 0.76, 0.015), (0.98, 0.55, 0.014), (0.92, 0.36, 0.013),
         (0.8, 0.24, 0.013), (0.68, 0.17, 0.013)]                       # (u, w, tube radius)
ANTIHELIX = [(0.5, 0.25, 0.011), (0.64, 0.38, 0.014), (0.71, 0.55, 0.014), (0.66, 0.7, 0.012), (0.52, 0.8, 0.01),
             (0.4, 0.87, 0.008)]
LOWER_CRUS = [(0.66, 0.7, 0.009), (0.46, 0.7, 0.008), (0.3, 0.67, 0.006)]


def ear_shell_z(x):
    """How far out the ear's shell is at x back along it (flaring away from the head towards the back)."""
    return 0.016 + 0.065 * smoothstep(x / EAR_W, 0.12, 1.0) ** 1.3


def smin(a, b, k):
    h = max(k - abs(a - b), 0.0) / k
    return min(a, b) - h * h * k * 0.25


def tube_distance(path, x, y, z):
    """Distance to a tube along the path ((u, w, radius) points; its z on the shell), radius blended along it."""
    best = 9.0
    pts = [(u * EAR_W, w * EAR_H, ear_shell_z(u * EAR_W) + r * 0.7, r) for u, w, r in path]
    for (x0, y0, z0, r0), (x1, y1, z1, r1) in zip(pts, pts[1:]):
        dx, dy, dz = x1 - x0, y1 - y0, z1 - z0
        t = max(0.0, min(1.0, ((x - x0) * dx + (y - y0) * dy + (z - z0) * dz) / (dx * dx + dy * dy + dz * dz)))
        d = math.sqrt((x - x0 - t * dx) ** 2 + (y - y0 - t * dy) ** 2 + (z - z0 - t * dz) ** 2) - (r0 + t * (r1 - r0))
        best = min(best, d)
    return best


def ellipsoid_distance(x, y, z, c, r):
    k = math.sqrt(((x - c[0]) / r[0]) ** 2 + ((y - c[1]) / r[1]) ** 2 + ((z - c[2]) / r[2]) ** 2)
    return (k - 1) * min(r)


def ear_distance(x, y, z):
    # the shell: a thin cupped plate inside the rim's outline
    cx, cy, rx, ry = 0.52 * EAR_W, 0.55 * EAR_H, 0.46 * EAR_W, 0.44 * EAR_H
    outline = (math.sqrt(((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2) - 1) * min(rx, ry)
    d = max(abs(z - ear_shell_z(x) + 0.006) - 0.007, outline)
    d = smin(d, tube_distance(HELIX, x, y, z), 0.012)
    d = smin(d, tube_distance(ANTIHELIX, x, y, z), 0.016)
    d = smin(d, tube_distance(LOWER_CRUS, x, y, z), 0.014)
    d = smin(d, ellipsoid_distance(x, y, z, (0.52 * EAR_W, 0.12 * EAR_H, 0.03), (0.055, 0.048, 0.016)), 0.02)  # lobe
    d = smin(d, ellipsoid_distance(x, y, z, (0.08 * EAR_W, 0.4 * EAR_H, 0.008), (0.024, 0.032, 0.02)), 0.012)  # flap
    d = smin(d, ellipsoid_distance(x, y, z, (0.44 * EAR_W, 0.26 * EAR_H, 0.026), (0.018, 0.015, 0.014)), 0.01)
    # the bowl, carved in front of the ridge
    bowl = ellipsoid_distance(x, y, z, (0.32 * EAR_W, 0.43 * EAR_H, 0.04), (0.045, 0.06, 0.03))
    d = -smin(-d, bowl, 0.02)
    # (the bowl's floor, curving up into its walls)
    bx, by = 0.32 * EAR_W, 0.43 * EAR_H
    floor_outline = (math.sqrt(((x - bx) / 0.05) ** 2 + ((y - by) / 0.066) ** 2) - 1) * 0.05
    d = smin(d, max(abs(z - 0.004) - 0.005, floor_outline), 0.018)
    return d


def surface_nets_banded(field, lo, hi, cell, coarse=4):
    """The surface where field is 0, as triangles (surface nets: one point per cell the surface crosses, the average of
    where it crosses the cell's edges, joined across every crossed edge). The field is only worked out near the
    surface: first on a coarse grid, then finely in the coarse cells the surface could pass through."""
    C = cell * coarse
    n = [int((hi[i] - lo[i]) / C) + 1 for i in range(3)]
    G = {}
    for i in range(n[0]):
        for j in range(n[1]):
            for k in range(n[2]):
                G[i, j, k] = field(lo[0] + i * C, lo[1] + j * C, lo[2] + k * C)
    F = {}

    def f(i, j, k):
        key = (i, j, k)
        v = F.get(key)
        if v is None:
            v = F[key] = field(lo[0] + i * cell, lo[1] + j * cell, lo[2] + k * cell)
        return v
    corners = [(a, b, c) for a in (0, 1) for b in (0, 1) for c in (0, 1)]
    edges = [(p, q) for p in range(8) for q in range(p + 1, 8)
             if sum(abs(corners[p][m] - corners[q][m]) for m in range(3)) == 1]
    verts = {}

    def vert(i, j, k):
        key = (i, j, k)
        if key in verts:
            return verts[key]
        vals = [f(i + a, j + b, k + c) for a, b, c in corners]
        if min(vals) > 0 or max(vals) <= 0:
            verts[key] = None
            return None
        acc, cnt = [0.0, 0.0, 0.0], 0
        for p, q in edges:
            if (vals[p] > 0) != (vals[q] > 0):
                t = vals[p] / (vals[p] - vals[q])
                for m in range(3):
                    acc[m] += corners[p][m] + t * (corners[q][m] - corners[p][m])
                cnt += 1
        verts[key] = tuple(lo[m] + ((i, j, k)[m] + acc[m] / cnt) * cell for m in range(3))
        return verts[key]
    crossing = []
    for i in range(n[0] - 1):
        for j in range(n[1] - 1):
            for k in range(n[2] - 1):
                if min(abs(G[i + a, j + b, k + c]) for a, b, c in corners) > C * 1.9:
                    continue
                for a in range(coarse):
                    for b in range(coarse):
                        for c in range(coarse):
                            cell_ijk = (i * coarse + a, j * coarse + b, k * coarse + c)
                            if vert(*cell_ijk) is not None:
                                crossing.append(cell_ijk)
    tris = []
    for (i, j, k) in crossing:
        for axis in range(3):
            o = [0, 0, 0]
            o[axis] = 1
            if (f(i, j, k) > 0) == (f(i + o[0], j + o[1], k + o[2]) > 0):
                continue
            u, w = [m for m in range(3) if m != axis]
            cells = []
            for du, dw in ((0, 0), (1, 0), (1, 1), (0, 1)):
                c = [i, j, k]
                c[u] -= du
                c[w] -= dw
                cells.append(vert(*c))
            if None in cells:
                continue
            tris += [(cells[0], cells[1], cells[2]), (cells[0], cells[2], cells[3])]
    return tris


_EAR_MESH = {}


def ear(sgn, head_radius, y0, hl, centre_z, cell=0.004):
    """One ear (sgn -1 her right, +1 her left), wrapped onto the side of the head."""
    if cell not in _EAR_MESH:
        _EAR_MESH[cell] = surface_nets_banded(ear_distance, (-0.02, -0.03, -0.012), (EAR_W + 0.03, EAR_H + 0.03, 0.12),
                                              cell)
    ct, st = math.cos(EAR_TILT), math.sin(EAR_TILT)

    def place(q):
        X, Y, Z = (c * EAR_SCALE for c in q)
        back, up = X * ct + Y * st, Y * ct - X * st         # (tilted back)
        v = EAR_V + up
        th = sgn * (math.pi / 2 + (EAR_BACK + back) / 0.33)
        r = head_radius(th, v) + Z - 0.008
        return (math.sin(th) * r * hl, y0 + v * hl, centre_z + math.cos(th) * r * hl)
    cache = {}
    out = []
    for t in _EAR_MESH[cell]:
        out.append(tuple(cache.setdefault(q, place(q)) for q in t))
    return out


HEAD_Y0, HEAD_Y1 = 12.1, 13.95
HEAD_Z = 0.12
HEAD_TILT = math.radians(13)                 # (her head bowed forward, round the top of her neck)
HEAD_PIVOT = (12.2, 0.0)


def ball(c, r, ny=10, nth=14):
    return loft(lambda th, v: r * math.sqrt(max(0.0, 1 - (2 * v - 1) ** 2)) + 1e-4, c[1] - r, c[1] + r, ny, nth,
                centre=(c[0], c[2]))


# How finely she's built: for the design sheets (fine), quick looks (fast), and the game (export: four of her stand in
# Avolition, each about 85 blocks tall, seen from the path far off)
RES = {True: dict(face=(320, 300), hair=(300, 220), ears=True, ear_cell=0.004, body=0.025, gown=(115, 180), over=(50, 180)),
       False: dict(face=(110, 100), hair=(120, 90), ears=False, ear_cell=0.004, body=0.035, gown=(115, 180), over=(50, 180)),
       'export': dict(face=(130, 120), hair=(120, 90), ears=True, ear_cell=0.0065, body=0.05, gown=(80, 140), over=(36, 140))}


def heroine_head(fine=True, neck=True):
    res = RES[fine]
    tris = []
    hl = HEAD_Y1 - HEAD_Y0
    tris += loft(face, HEAD_Y0, HEAD_Y1, *res['face'], centre=(0, HEAD_Z), scale=hl)
    tris += loft(hair, HEAD_Y0, HEAD_Y1 + 0.02, *res['hair'], centre=(0, HEAD_Z), scale=hl)
    if res['ears']:
        for sgn in (-1, 1):
            tris += ear(sgn, face, HEAD_Y0, hl, HEAD_Z, res['ear_cell'])
    # the knot of her hair at the back
    tris += loft(lambda th, v: 0.34 * math.sqrt(max(0.0, 1 - (2 * v - 1) ** 2)) * (1 - 0.45 * max(0.0, -math.cos(th))) + 1e-3,
                 12.58, 13.24, 16, 28, centre=(0, HEAD_Z - 0.86))                   # (the knot's body, under the rope)
    tris += rope_knot((0.0, 12.9, HEAD_Z - 0.9), 0.38)
    # the neck, leaning a little forward, the throat in front
    if neck:
        tris += loft(lambda th, v: 0.42 + 0.02 * (1 - v) + 0.02 * math.cos(th), 11.5, 12.5, 8, 24, centre=(0, 0.06))
    ct, st = math.cos(HEAD_TILT), math.sin(HEAD_TILT)
    py, pz = HEAD_PIVOT

    def tilt(q):
        y, z = q[1] - py, q[2] - pz
        return (q[0], py + y * ct - z * st, pz + y * st + z * ct)
    cache = {}
    return [tuple(cache.setdefault(q, tilt(q)) for q in t) for t in tris]


def norm(v):
    l = math.sqrt(sum(c * c for c in v)) or 1
    return [c / l for c in v]


def seg_distance(p, a, b, ra, rb):
    """Distance to a tapered capsule from a (radius ra) to b (radius rb)."""
    d = [b[i] - a[i] for i in range(3)]
    t = max(0.0, min(1.0, sum((p[i] - a[i]) * d[i] for i in range(3)) / (sum(c * c for c in d) or 1)))
    return math.sqrt(sum((p[i] - a[i] - t * d[i]) ** 2 for i in range(3))) - (ra + t * (rb - ra))


def chain_distance(p, pts):
    """Distance to a chain of tapered capsules through (x, y, z, radius) points."""
    return min(seg_distance(p, a[:3], b[:3], a[3], b[3]) for a, b in zip(pts, pts[1:]))


def oriented_ellipsoid(p, c, axes, radii):
    q = [sum((p[i] - c[i]) * ax[i] for i in range(3)) / r for ax, r in zip(axes, radii)]
    return (math.sqrt(sum(x * x for x in q)) - 1) * min(radii)


def add(p, *terms):
    return [p[i] + sum(k * v[i] for k, v in terms) for i in range(3)]


class Hand:
    """A hand from its wrist: D the way the fingers point, N the back of the hand's way, the thumb on the T side;
    curl 0 (flat, the fingers bending a little onto what they rest on) .. 1 (closed round something)."""

    def __init__(self, wrist, d, n, thumb_up, curl, scale=2.5):
        self.w = wrist
        sc = scale
        self.D = norm(d)
        n = [n[i] - sum(n[j] * self.D[j] for j in range(3)) * self.D[i] for i in range(3)]
        self.N = norm(n)
        A = cross(self.D, self.N)
        self.T = A if sum(A[i] * thumb_up[i] for i in range(3)) > 0 else [-c for c in A]
        D, N, T, w = self.D, self.N, self.T, wrist
        P = [-c for c in N]                                   # (the palm's way)
        self.chains = []
        for off, length in ((-0.085, 0.17), (-0.03, 0.215), (0.025, 0.225), (0.078, 0.2)):
            k = add(w, (0.26 * sc, D), (off * sc, T), (-0.01 * sc, N))
            if curl < 0.5:
                pts = [k, add(k, (length * 0.5 * sc, D), (0.012 * sc, P)), add(k, (length * sc, D), (0.04 * sc, P))]
            else:
                pts = [k, add(k, (0.09 * sc, D), (0.04 * sc, P)), add(k, (0.08 * sc, D), (0.11 * sc, P)),
                       add(k, (0.02 * sc, D), (0.13 * sc, P))]
            rs = [0.03, 0.027, 0.023, 0.02]
            self.chains.append([tuple(q) + (rs[m] * sc,) for m, q in enumerate(pts)])
        tb = add(w, (0.05 * sc, D), (0.085 * sc, T), (0.02 * sc, P))
        if curl < 0.5:
            tpts = [tb, add(tb, (0.08 * sc, D), (0.06 * sc, T)), add(tb, (0.15 * sc, D), (0.08 * sc, T))]
        else:
            tpts = [tb, add(tb, (0.09 * sc, D), (0.02 * sc, T), (0.06 * sc, P)),
                    add(tb, (0.15 * sc, D), (-0.03 * sc, T), (0.09 * sc, P))]
        self.chains.append([tuple(q) + (r * sc,) for q, r in zip(tpts, (0.04, 0.033, 0.027))])
        self.palm = (add(w, (0.14 * sc, D)), (D, T, N), (0.15 * sc, 0.115 * sc, 0.045 * sc))
        self.centre = add(w, (0.2 * sc, D))
        self.reach = 0.3 * sc

    def distance(self, p):
        if sum((p[i] - self.centre[i]) ** 2 for i in range(3)) > self.reach ** 2:
            return math.sqrt(sum((p[i] - self.centre[i]) ** 2 for i in range(3))) - self.reach * 0.85
        d = oriented_ellipsoid(p, *self.palm)
        for ch in self.chains:
            d = smin(d, chain_distance(p, ch), 0.05)
        return d


# her arms: her right bent, the hand resting over her heart; her left hanging, the hand closed round her gown
ARM_RIGHT = [(-1.15, 11.15, -0.03, 0.33), (-1.24, 10.0, -0.05, 0.3), (-1.28, 8.95, -0.02, 0.22), (-1.08, 9.3, 0.42, 0.26),
             (-0.34, 10.25, 0.86, 0.16)]
ARM_LEFT = [(1.15, 11.15, -0.03, 0.33), (1.3, 10.0, -0.06, 0.3), (1.45, 8.9, -0.08, 0.22), (1.5, 8.5, -0.03, 0.26),
            (1.64, 6.95, 0.14, 0.16)]
HAND_RIGHT = Hand((-0.34, 10.25, 0.86), (0.85, 0.5, -0.2), (-0.05, 0.1, 1.0), (0, 1, 0), 0.0)
HAND_LEFT = Hand((1.64, 6.95, 0.14), (0.06, -1.0, 0.1), (1.0, 0.0, 0.0), (0, 0, 1), 1.0)
NECKLINE = [(-0.8, 11.58, 0.02, 0.025), (-0.48, 11.3, 0.38, 0.025), (0.0, 11.12, 0.49, 0.025), (0.48, 11.3, 0.38, 0.025),
            (0.8, 11.58, 0.02, 0.025)]
TORSO_W = [(9.2, 0.98), (9.6, 0.96), (10.0, 1.0), (10.6, 1.06), (11.1, 1.08), (11.35, 0.98), (11.65, 0.55)]
TORSO_D = [(9.2, 0.6), (9.6, 0.59), (10.2, 0.63), (10.8, 0.63), (11.2, 0.56), (11.4, 0.49), (11.65, 0.42)]
TORSO_ZC = [(9.2, 0.0), (10.5, -0.02), (11.2, -0.07), (11.65, -0.02)]


def upper_body(x, y, z):
    p = (x, y, z)
    w, dd, zc = lerp_curve(TORSO_W, y), lerp_curve(TORSO_D, y), lerp_curve(TORSO_ZC, y)
    e = math.sqrt((x / w) ** 2 + ((z - zc) / dd) ** 2)
    d = -smin(-max((e - 1) * min(w, dd), 9.3 - y), 11.7 - y, 0.2)          # (its top rounded off into the neck)
    d = smin(d, seg_distance(p, (-0.95, 11.3, -0.04), (0.95, 11.3, -0.04), 0.32, 0.32), 0.12)   # the shoulders
    d = smin(d, seg_distance(p, (0.0, 11.2, -0.06), (0.0, 12.4, 0.12), 0.43, 0.39), 0.1)         # the neck, leaning on
    for sx in (-1, 1):
        d = smin(d, seg_distance(p, (sx * 0.3, 11.85, -0.04), (sx * 1.0, 11.42, -0.06), 0.2, 0.19), 0.12)  # (trapezius)
        d = smin(d, oriented_ellipsoid(p, (sx * 1.17, 11.1, -0.02), ((1, 0, 0), (0, 1, 0), (0, 0, 1)),
                                       (0.33, 0.45, 0.36)), 0.14)                                  # the deltoid
        d = smin(d, oriented_ellipsoid(p, (sx * 0.42, 10.45, 0.4), ((1, 0, 0), (0, 1, 0), (0, 0, 1)),
                                       (0.36, 0.33, 0.3)), 0.22)                                   # the breast
    # the cloth over her chest, in folds drawn down and in towards the cord under her breast
    if z > 0.1 and 9.75 < y < 11.2:
        u = abs(x) * 0.75 + (y - 9.8) * 0.65
        m = smoothstep(y, 9.75, 9.95) * (1 - smoothstep(y, 10.9, 11.2)) * smoothstep(z, 0.1, 0.4)
        d -= 0.018 * m * (abs(math.sin(u * 11)) ** 0.5 - 0.6)
    d = smin(d, chain_distance(p, NECKLINE), 0.05)
    d = smin(d, chain_distance(p, ARM_RIGHT), 0.07)
    d = smin(d, chain_distance(p, ARM_LEFT), 0.07)
    d = min(d, HAND_RIGHT.distance(p), HAND_LEFT.distance(p))
    return d


def feet(x, y, z):
    """Her feet under the hem, in sandals: the foot, its toes, the sole under it."""
    d = 9.0
    for fx, turn in ((-0.5, -0.12), (0.52, 0.08)):
        ax = (math.cos(turn), 0, -math.sin(turn))
        fw = (math.sin(turn), 0, math.cos(turn))
        p = (x, y, z)
        foot = oriented_ellipsoid(p, (fx + fw[0] * 0.95, 0.14, fw[2] * 0.95), (ax, (0, 1, 0), fw), (0.27, 0.2, 0.85))
        for k, off in enumerate((-0.15, -0.07, 0.01, 0.09, 0.16)):
            tip = 1.68 - 0.06 * k - 0.04 * k * k * 0.25
            c = (fx + ax[0] * off + fw[0] * tip, 0.08, ax[2] * off + fw[2] * tip)
            foot = smin(foot, math.sqrt(sum((p[i] - c[i]) ** 2 for i in range(3))) - (0.075 if k == 0 else 0.055), 0.05)
        sole = max(oriented_ellipsoid(p, (fx + fw[0] * 0.95, 0.03, fw[2] * 0.95), (ax, (0, 1, 0), fw),
                                      (0.31, 0.5, 0.92)), abs(y - 0.03) - 0.03)
        d = min(d, max(foot, -y), sole)
    return d


def heroine(fine=True):
    head, body = heroine_parts(fine)
    return head + body


FIELDS, PARTS = {}, []          # (the parts made from a distance field, and their fields: for the export's normals)


def heroine_parts(fine=True):
    """Her head (turned apart in the game, round HEAD_PIVOT) and the rest of her."""
    res = RES[fine]
    head = heroine_head(fine, neck=False)
    tris = []

    # the gown below her breast: over the hips, falling to the floor in folds
    def body(th, v):
        y = 0.25 + v * (12.2 - 0.25)
        if y > 9.55:                                                           # under the breast
            w, d = 0.97, 0.6
        else:                                                                  # the gown: over the hips, to the hem
            k = (9.55 - y) / 9.3
            w = 0.97 + 0.28 * smoothstep(9.55 - y, 0, 2.2) + 0.42 * k ** 1.2
            d = 0.6 + 0.12 * smoothstep(9.55 - y, 0, 2.2) + 0.4 * k ** 1.2
        e = 2.3
        r = 1.0 / ((abs(math.sin(th)) / w) ** e + (abs(math.cos(th)) / d) ** e) ** (1 / e)
        r += 0.035 * band(y, 9.62, 9.8, 0.02)                                  # a cord under the breast
        if y < 9.55:                                                           # folds, deepening to the hem
            k = ramp(9.55 - y, 0, 7)
            f = abs(math.sin(th * 6.5 + 0.5 * math.sin(y * 0.6) + 0.3))
            r += 0.14 * k * (f ** 0.4 - 0.62)
            r += 0.12 * gauss(th - 0.3, 0.35) * gauss(y - 4.6, 1.3)            # (the knee of the bent leg)
        return r

    top = 9.85
    # (down to the ground: her hem rests on her stand)
    tris += loft(lambda th, v: body(th, (0.02 + v * (top - 0.02) - 0.25) / (12.2 - 0.25)), 0.02, top, *res['gown'])

    # the overfold of her gown, falling from the breast over the hips, its hem dipping at the sides in folds
    def overfold(th, v):
        y = 7.3 + v * (9.6 - 7.3)
        hem = 7.95 - 0.55 * abs(math.sin(th)) ** 2 + 0.12 * math.sin(th * 13) ** 2
        if y < hem:
            return None
        k = ramp(9.6 - y, 0, 2)
        f = abs(math.sin(th * 8.5 + 0.4))
        return body(th, (y - 0.25) / (12.2 - 0.25)) + 0.05 + 0.05 * k * (f ** 0.5 - 0.5)
    tris += loft(overfold, 7.3, 9.6, *res['over'])
    # the body above the waist, the arms and hands, as one
    upper = surface_nets_banded(upper_body, (-2.3, 5.5, -0.9), (2.3, 13.3, 1.4), res['body'])     # (wide enough for her hanging arm)
    FIELDS[id(upper)] = upper_body
    tris += upper
    # the gown gathered in her left hand, falling
    tris += tube([(1.47, 6.75, 0.16), (1.47, 6.45, 0.18), (1.58, 5.0, 0.3), (1.55, 3.2, 0.32), (1.7, 1.6, 0.3),
                  (1.78, 0.35, 0.3)], [0.08, 0.14, 0.2, 0.24, 0.27, 0.3], 14)
    shod = surface_nets_banded(feet, (-1.0, -0.05, 0.0), (1.0, 0.5, 2.0), 0.03)
    FIELDS[id(shod)] = feet
    tris += shod
    PARTS[:] = [upper, shod]
    return head, tris


# ================================================================ the Guardian (Art Deco, after the Hope Memorial Bridge)
GUARD_Z = 0.8          # (how far in front of the pylon's face his middle is)
GUARD_HEAD_Y0 = 13.95  # (his chin; his head is the Heroine's, made a man's, under a helmet)
GUARD_HEAD = 1.25      # (and larger: the Art Deco guardians have strong heads)


def guardian_face(th, v):
    """His face: the Heroine's, broader in the jaw and heavier in the brow and nose (head units)."""
    a = abs(th)
    r = face(th, v)
    r *= 1 + 0.12 * (1 - smoothstep(v, 0.12, 0.5)) * min(1.0, a / 0.8)       # (a square jaw)
    r += 0.012 * gauss(v - 0.6, 0.02) * gauss(th, 0.5)                         # (a heavier brow)
    r += 0.012 * gauss(th, 0.08) * band(v, 0.3, 0.55, 0.05)                    # (a stronger nose bridge)
    return r


def helmet(th, v):
    """An Art Deco helmet over his skull and ears: a smooth dome with a raised crest down the middle and a ridged band
    round its rim, cheek guards coming down beside his face."""
    a = abs(th)
    rim = lerp_curve([(0.0, 0.66), (0.6, 0.64), (1.1, 0.5), (1.5, 0.22), (2.2, 0.25), (math.pi, 0.35)], a)
    up = smoothstep(v, rim - 0.02, rim + 0.03)                                 # (under its rim it goes under the skin)
    r = face(th, v) - 0.02 + 0.08 * up             # (well under: so at any resolution it can't show through his face)
    r += 0.04 * gauss(th, 0.07) * ramp(v, 0.7, 0.85) * up                     # the crest
    r += 0.025 * gauss((v - rim - 0.04) / 0.02, 1.0) * up                      # the band round its rim
    for k in range(3):                                                         # ridges stepping back from the band
        r += 0.01 * gauss((v - rim - 0.1 - 0.06 * k) / 0.008, 1.0) * up
    return r


def rounded_box(p, c, half, rad):
    q = [abs(p[i] - c[i]) - half[i] + rad for i in range(3)]
    out = math.sqrt(sum(max(x, 0.0) ** 2 for x in q))
    return out + min(max(q[0], q[1], q[2]), 0.0) - rad


BOOK = ((0.0, 11.3, GUARD_Z + 1.05), (0.85, 0.95, 0.24))   # (the Holy Text: its middle and half-size)


def guardian_body(x, y, z):
    p = (x, y, z)
    zc = GUARD_Z
    # his chest and shoulders, squared the Art Deco way, the robe's top
    w = lerp_curve([(8.6, 1.25), (10.5, 1.3), (12.4, 1.5), (13.1, 1.45), (13.5, 1.0)], y)
    d = lerp_curve([(8.6, 0.72), (11.0, 0.8), (12.6, 0.78), (13.5, 0.55)], y)
    e = (abs(x) / w) ** 4 + (abs(z - zc) / d) ** 4
    body = max((e ** 0.25 - 1) * min(w, d), 8.6 - y)
    body = -smin(-body, 13.55 - y, 0.35)                                       # (rounded over the shoulders)
    body = smin(body, seg_distance(p, (0, 13.2, zc - 0.05), (0, 14.4, zc + 0.08), 0.58, 0.54), 0.15)  # neck
    for sx in (-1, 1):
        body = smin(body, oriented_ellipsoid(p, (sx * 1.48, 12.85, zc), ((1, 0, 0), (0, 1, 0), (0, 0, 1)), (0.48, 0.55, 0.5)), 0.12)
        arm = [(sx * 1.55, 12.9, zc, 0.48), (sx * 1.72, 11.9, zc + 0.05, 0.46), (sx * 1.74, 10.9, zc + 0.25, 0.39),
               (sx * 1.38, 10.95, zc + 0.8, 0.41), (sx * 1.0, 11.1, zc + 1.05, 0.34)]
        body = smin(body, chain_distance(p, arm), 0.08)
        # his hands, squared, gripping the book's edges
        body = smin(body, rounded_box(p, (sx * 0.92, 11.25, zc + 1.05), (0.13, 0.42, 0.3), 0.08), 0.06)
    # the book, and the ankh on its cover: a loop over a cross-bar, a stem down from it
    body = min(body, rounded_box(p, BOOK[0], BOOK[1], 0.04))
    cx, cy, cz = BOOK[0]
    cover = cz + BOOK[1][2]
    lx, ly = (x - cx) / 0.2, (y - cy - 0.44) / 0.27                                # (the loop: an upright oval ring)
    ring = (math.sqrt(lx * lx + ly * ly) - 1) * 0.2
    loop = math.sqrt(ring * ring + max(0.0, abs(z - cover) - 0.03) ** 2) - 0.055
    body = min(body, loop,
               rounded_box(p, (cx, cy + 0.12, cover), (0.36, 0.06, 0.05), 0.02),      # the cross-bar
               rounded_box(p, (cx, cy - 0.32, cover), (0.065, 0.42, 0.05), 0.02))     # the stem
    # a belt at his waist
    body = smin(body, max((((abs(x) / (w + 0.06)) ** 4 + (abs(z - zc) / (d + 0.06)) ** 4) ** 0.25 - 1) * 0.7, abs(y - 9.0) - 0.16), 0.03)
    return body


GUARD_RES = {True: dict(face=(130, 120), helmet=(120, 100), body=0.05, robe=(60, 120)),
             'export': dict(face=(90, 80), helmet=(90, 80), body=0.075, robe=(36, 90))}


def robe(th, v):
    """His robe: a squared column falling to his feet in deep, straight pleats, flaring a little at the hem."""
    y = 1.2 + v * (8.9 - 1.2)
    k = (8.9 - y) / 7.7
    w = 1.25 + 0.2 * k
    d = 0.72 + 0.12 * k
    r = 1.0 / ((abs(math.sin(th)) / w) ** 4 + (abs(math.cos(th)) / d) ** 4) ** 0.25
    if math.cos(th) > -0.2:
        r += 0.08 * (abs(math.sin(th * 11)) ** 0.25 - 0.62)                    # pleats, sharp
    return r


def guardian_parts(fine=True):
    """His figure (without the pylon he stands against), as (triangles, distance field or None) parts."""
    res = GUARD_RES[fine]
    hl = (HEAD_Y1 - HEAD_Y0) * GUARD_HEAD
    parts = [(loft(guardian_face, GUARD_HEAD_Y0, GUARD_HEAD_Y0 + hl, *res['face'], centre=(0, GUARD_Z + 0.02), scale=hl), None),
             (loft(helmet, GUARD_HEAD_Y0, GUARD_HEAD_Y0 + hl + 0.04, *res['helmet'], centre=(0, GUARD_Z + 0.02), scale=hl), None),
             (surface_nets_banded(guardian_body, (-2.4, 8.4, -0.2), (2.4, 14.8, 2.4), res['body']), guardian_body),
             (loft(robe, 1.2, 8.95, *res['robe'], centre=(0, GUARD_Z)), None),
             (box(-1.7, 0.0, 0.0, 1.7, 1.25, GUARD_Z + 1.2), None)]     # (the base he stands on, just above the course's top)
    return parts


def guardian():
    tris = box(-2.4, 0.0, -1.0, 2.4, 19.0, -0.05)                      # (the pylon behind him, only its face, to show him against)
    for t, _ in guardian_parts(True):
        tris += t
    return tris


# ================================================================ drawing
def render(tris, yaw_deg, size, centre, span, light=(-0.45, 0.55, 0.7), colour=(196, 192, 184)):
    """The triangles from straight ahead turned by yaw (orthographic), smooth-shaded, with a depth buffer (so whatever
    is nearest shows); span is how many units fit the image's height round centre (x, y)."""
    w, h = size
    ss = 2
    W, H = w * ss, h * ss
    yaw = math.radians(yaw_deg)
    cy, sy = math.cos(yaw), math.sin(yaw)
    ln = math.sqrt(sum(x * x for x in light))
    L = [x / ln for x in light]
    scale = H / span
    zbuf = [-1e9] * (W * H)
    pix = [(18, 18, 20)] * (W * H)
    # smooth shading: each corner lit by the average of the faces round it (turned towards the viewer)
    def key(q):
        return (round(q[0], 4), round(q[1], 4), round(q[2], 4))
    views, normals = [], {}
    for t in tris:
        p = [(q[0] * cy + q[2] * sy, q[1], -q[0] * sy + q[2] * cy) for q in t]
        n = cross([p[1][i] - p[0][i] for i in range(3)], [p[2][i] - p[0][i] for i in range(3)])
        if n[2] < 0:
            n = [-x for x in n]
        views.append((t, p))
        for q in t:
            acc = normals.setdefault(key(q), [0.0, 0.0, 0.0])
            for i in range(3):
                acc[i] += n[i]

    def shade(q):
        n = normals[key(q)]
        nl = math.sqrt(sum(x * x for x in n)) or 1
        return 0.28 + 0.72 * max(0.0, sum(n[i] * L[i] for i in range(3)) / nl)
    for t, p in views:
        lits = [shade(q) for q in t]
        xs = [W / 2 + (q[0] - centre[0]) * scale for q in p]
        ys = [H / 2 - (q[1] - centre[1]) * scale for q in p]
        zs = [q[2] for q in p]
        x0, x1 = max(0, int(min(xs))), min(W - 1, int(max(xs)) + 1)
        y0, y1 = max(0, int(min(ys))), min(H - 1, int(max(ys)) + 1)
        area = (xs[1] - xs[0]) * (ys[2] - ys[0]) - (ys[1] - ys[0]) * (xs[2] - xs[0])
        if abs(area) < 1e-9 or x0 > x1 or y0 > y1:
            continue
        for yy in range(y0, y1 + 1):
            py = yy + 0.5
            for xx in range(x0, x1 + 1):
                px = xx + 0.5
                w0 = ((xs[1] - px) * (ys[2] - py) - (ys[1] - py) * (xs[2] - px)) / area
                w1 = ((xs[2] - px) * (ys[0] - py) - (ys[2] - py) * (xs[0] - px)) / area
                w2 = 1 - w0 - w1
                if w0 < 0 or w1 < 0 or w2 < 0:
                    continue
                z = w0 * zs[0] + w1 * zs[1] + w2 * zs[2]
                k = yy * W + xx
                if z > zbuf[k]:
                    zbuf[k] = z
                    lit = w0 * lits[0] + w1 * lits[1] + w2 * lits[2]
                    pix[k] = (int(colour[0] * lit), int(colour[1] * lit), int(colour[2] * lit))
    img = Image.new("RGB", (W, H))
    img.putdata(pix)
    return img.resize((w, h), Image.LANCZOS)


def sheet(tris, name, height, face_centre, face_span):
    panels = [render(tris, 0, (300, 620), (0, height / 2), height * 1.05),
              render(tris, 35, (300, 620), (0, height / 2), height * 1.05),
              render(tris, 90, (300, 620), (0, height / 2), height * 1.05),
              render(tris, 0, (300, 300), face_centre, face_span),
              render(tris, 35, (300, 300), face_centre, face_span)]
    out = Image.new("RGB", (300 * 3 + 300 + 40, 640), (10, 10, 12))
    for k in range(3):
        out.paste(panels[k], (10 + k * 300, 10))
    out.paste(panels[3], (920, 10))
    out.paste(panels[4], (920, 330))
    path = os.path.join(OUT, name)
    out.save(path)
    print("wrote", path)


# ================================================================ export to the game
def to_quads(tris):
    """Every builder here makes its quads as two triangles (a, b, c), (a, c, d): put them back together."""
    quads = []
    i = 0
    while i < len(tris):
        t = tris[i]
        if i + 1 < len(tris) and tris[i + 1][0] == t[0] and tris[i + 1][1] == t[2]:
            quads.append((t[0], t[1], t[2], tris[i + 1][2]))
            i += 2
        else:
            quads.append((t[0], t[1], t[2], t[2]))
            i += 1
    return quads


def oriented_mesh(tris, field=None):
    """Welded vertices, quads (as vertex indices) all facing outwards, and each vertex's smooth normal (from the
    distance field's slope, when the part was made from one: always right; otherwise worked out from the faces)."""
    index, verts = {}, []

    def vid(q):
        k = (round(q[0], 5), round(q[1], 5), round(q[2], 5))
        if k not in index:
            index[k] = len(verts)
            verts.append(k)
        return index[k]
    quads = [tuple(vid(q) for q in quad) for quad in to_quads(tris)]
    # (drop quads squashed to nothing)
    quads = [q for q in quads if len(set(q)) >= 3]
    # make neighbours agree which way they face (they must run along a shared edge in opposite directions)
    edges = {}
    for f, q in enumerate(quads):
        for k in range(4):
            a, b = q[k], q[(k + 1) % 4]
            if a != b:
                edges.setdefault((min(a, b), max(a, b)), []).append((f, a < b))
    flip = [None] * len(quads)
    comps = []
    for start in range(len(quads)):
        if flip[start] is not None:
            continue
        flip[start] = False
        comp, stack = [start], [start]
        while stack:
            f = stack.pop()
            q = quads[f]
            for k in range(4):
                a, b = q[k], q[(k + 1) % 4]
                if a == b:
                    continue
                fwd = (a < b) != flip[f]
                for g, gf in edges[(min(a, b), max(a, b))]:
                    if g != f and flip[g] is None:
                        flip[g] = (gf == fwd)                       # (the same way along the edge: turn it round)
                        comp.append(g)
                        stack.append(g)
        comps.append(comp)

    def normal(q):
        p = [verts[i] for i in q]
        return cross([p[2][m] - p[0][m] for m in range(3)], [p[3][m] - p[1][m] for m in range(3)])
    out = [tuple(reversed(q)) if flip[f] else q for f, q in enumerate(quads)]
    # each piece facing outwards: away from its own middle, on the whole
    for comp in comps:
        cx = [sum(verts[out[f][0]][m] for f in comp) / len(comp) for m in range(3)]
        score = 0.0
        for f in comp:
            n = normal(out[f])
            c = [sum(verts[i][m] for i in out[f]) / 4 for m in range(3)]
            score += sum(n[m] * (c[m] - cx[m]) for m in range(3))
        if score < 0:
            for f in comp:
                out[f] = tuple(reversed(out[f]))
    normals = [[0.0, 0.0, 0.0] for _ in verts]
    for q in out:
        n = normal(q)
        for i in q:
            for m in range(3):
                normals[i][m] += n[m]
    normals = [norm(n) for n in normals]
    if field is not None:
        e = 0.004
        for i, v in enumerate(verts):
            g = [field(*[v[k] + (e if k == m else 0) for k in range(3)]) - field(*[v[k] - (e if k == m else 0) for k in range(3)])
                 for m in range(3)]
            if sum(c * c for c in g) > 1e-18:
                normals[i] = norm(g)
    return verts, out, normals


def merged_mesh(pieces):
    """Several parts' (vertices, quads, normals) as one."""
    verts, quads, normals = [], [], []
    for v, q, n in pieces:
        base = len(verts)
        verts += v
        normals += n
        quads += [tuple(i + base for i in quad) for quad in q]
    return verts, quads, normals


def write_statue(path, pivot, meshes):
    """A statue for the game (AvolitionScene reads it): gzipped, big-endian. 'HSTA', version 1, the pivot its head turns
    round (x, y, z), then two meshes (the head, then the rest; the guardian's head isn't apart, so his first is
    empty), each: vertex and quad counts, the box round it (min and max x, y, z), each vertex (x, y, z as 16-bit steps
    across the box, then its normal as three signed bytes), each quad (four vertex indices)."""
    import gzip
    import struct
    data = bytearray(b"HSTA") + struct.pack(">i", 1) + struct.pack(">3f", *pivot)
    for verts, quads, normals in meshes:
        lo = [min((v[m] for v in verts), default=0.0) for m in range(3)]
        hi = [max((v[m] for v in verts), default=0.0) for m in range(3)]
        data += struct.pack(">ii", len(verts), len(quads)) + struct.pack(">6f", *lo, *hi)
        for v, n in zip(verts, normals):
            data += struct.pack(">3H", *(int(round((v[m] - lo[m]) / max(hi[m] - lo[m], 1e-6) * 65535)) for m in range(3)))
            data += struct.pack(">3b", *(max(-127, min(127, int(round(n[m] * 127)))) for m in range(3)))
        for q in quads:
            data += struct.pack(">4i", *q)
        print(f"  {len(verts)} vertices, {len(quads)} quads")
    with gzip.open(path, "wb") as f:
        f.write(bytes(data))
    print("wrote", path, os.path.getsize(path), "bytes")


def export_heroine(path):
    """Her head (turned apart, round HEAD_PIVOT) and the rest of her."""
    head, body = heroine_parts("export")
    field_tris = set()
    for part in PARTS:
        field_tris.update(map(id, part))
    plain = [t for t in body if id(t) not in field_tris]
    body_mesh = merged_mesh([oriented_mesh(plain)] + [oriented_mesh(part, FIELDS[id(part)]) for part in PARTS])
    write_statue(path, (0.0, HEAD_PIVOT[0], HEAD_PIVOT[1]), [oriented_mesh(head), body_mesh])


def export_guardian(path):
    """His figure, in one mesh (the pylon, wings and chevrons are built by the game)."""
    mesh = merged_mesh([oriented_mesh(t, f) for t, f in guardian_parts("export")])
    write_statue(path, (0.0, 0.0, 0.0), [([], [], []), mesh])


if __name__ == "__main__":
    import sys
    which = sys.argv[1:] or ["heroine", "guardian"]
    statues = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources", "assets",
                           "horrormod", "statues")
    if "export" in which:
        export_heroine(os.path.join(statues, "heroine.bin"))
    if "export" in which or "export_guardian" in which:
        export_guardian(os.path.join(statues, "guardian.bin"))
    if "turnaround" in which:
        # her whole figure and her head from eight sides, every 45 degrees, front first, turning to her left
        fig = heroine()
        yaws = [0, 45, 90, 135, 180, 225, 270, 315]
        full = Image.new("RGB", (8 * 250 + 10, 640), (10, 10, 12))
        heads = Image.new("RGB", (4 * 360 + 10, 2 * 360 + 10), (10, 10, 12))
        for k, yaw in enumerate(yaws):
            full.paste(render(fig, yaw, (240, 620), (0, 7.2), 15.0), (10 + k * 250, 10))
            cy, sy = math.cos(math.radians(yaw)), math.sin(math.radians(yaw))
            heads.paste(render(fig, yaw, (350, 350), (0.25 * sy, 12.6), 3.2), (10 + (k % 4) * 360, 10 + (k // 4) * 360))
        full.save(os.path.join(OUT, "statue_heroine_turn.png"))
        heads.save(os.path.join(OUT, "statue_heroine_turn_head.png"))
        print("wrote statue_heroine_turn.png, statue_heroine_turn_head.png")
    if "profile" in which:
        # her head, neck and shoulders from the side (both sides) and three-quarter, and her whole side
        fig = heroine("fast" not in which)
        panels = [render(fig, 90, (400, 400), (0.1, 12.3), 3.6), render(fig, -90, (400, 400), (-0.1, 12.3), 3.6),
                  render(fig, 60, (400, 400), (0.4, 12.3), 3.6), render(fig, 90, (400, 400), (0.2, 7.2), 14.8)]
        out = Image.new("RGB", (830, 830), (10, 10, 12))
        for k, im in enumerate(panels):
            out.paste(im, (10 + (k % 2) * 410, 10 + (k // 2) * 410))
        out.save(os.path.join(OUT, "statue_heroine_profile.png"))
        print("wrote statue_heroine_profile.png")
    if "body" in which:
        sheet(heroine(False), "statue_heroine_body.png", 14.5, (0, 10.0), 3.8)
    if "heroine" in which:
        sheet(heroine(), "statue_heroine.png", 14.5, (0, 13.05), 2.3)
    if "face" in which:
        # her face and an eye close up, front and three-quarter
        head = heroine_head()
        ey = HEAD_Y0 + EYE_V * (HEAD_Y1 - HEAD_Y0)
        ex = math.sin(EYE_TH) * EYE_R * (HEAD_Y1 - HEAD_Y0)
        ez = HEAD_Z + math.cos(EYE_TH) * EYE_R * (HEAD_Y1 - HEAD_Y0)
        py, pz = HEAD_PIVOT                                                  # (where the bowed head puts it)
        ey, ez = (py + (ey - py) * math.cos(HEAD_TILT) - (ez - pz) * math.sin(HEAD_TILT),
                  pz + (ey - py) * math.sin(HEAD_TILT) + (ez - pz) * math.cos(HEAD_TILT))
        c35, s35 = math.cos(math.radians(35)), math.sin(math.radians(35))
        panels = [render(head, 0, (400, 400), (0, 12.85), 2.2), render(head, 35, (400, 400), (0, 12.85), 2.2),
                  render(head, 0, (400, 400), (ex, ey), 0.6),
                  render(head, 35, (400, 400), (-ex * c35 + ez * s35, ey), 0.6)]
        out = Image.new("RGB", (830, 830), (10, 10, 12))
        for k, im in enumerate(panels):
            out.paste(im, (10 + (k % 2) * 410, 10 + (k // 2) * 410))
        out.save(os.path.join(OUT, "statue_heroine_face.png"))
        print("wrote statue_heroine_face.png")
    if "hair" in which:
        head = heroine_head()
        panels = [render(head, 180, (400, 400), (0, 13.0), 2.2), render(head, 125, (400, 400), (0.3, 13.0), 2.2),
                  render(head, 0, (400, 400), (0, 13.0), 2.2), render(head, 0, (400, 400), (0, 13.0), 1.1)]
        out = Image.new("RGB", (830, 830), (10, 10, 12))
        for k, im in enumerate(panels):
            out.paste(im, (10 + (k % 2) * 410, 10 + (k // 2) * 410))
        out.save(os.path.join(OUT, "statue_heroine_hair.png"))
        print("wrote statue_heroine_hair.png")
    if "ear" in which:
        head = heroine_head()
        hl = HEAD_Y1 - HEAD_Y0
        ey = HEAD_Y0 + (EAR_V + EAR_H / 2) * hl
        ez = HEAD_Z - (EAR_BACK + EAR_W / 2) * hl
        ex = -0.38 * hl
        panels = [render(head, 90, (400, 400), (ez, ey), 0.85),
                  render(head, 50, (400, 400), (ex * math.cos(math.radians(50)) + ez * math.sin(math.radians(50)), ey), 0.85),
                  render(head, 90, (400, 400), (0.0, 13.05), 2.2), render(head, 0, (400, 400), (0, 13.05), 2.2)]
        out = Image.new("RGB", (830, 830), (10, 10, 12))
        for k, im in enumerate(panels):
            out.paste(im, (10 + (k % 2) * 410, 10 + (k // 2) * 410))
        out.save(os.path.join(OUT, "statue_heroine_ear.png"))
        print("wrote statue_heroine_ear.png")
    if "guardian" in which:
        sheet(guardian(), "statue_guardian.png", 19.5, (0, 15.2), 2.8)
