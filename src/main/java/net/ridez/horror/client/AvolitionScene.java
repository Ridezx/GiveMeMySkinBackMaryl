package net.ridez.horror.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleFunction;

import net.ridez.horror.dimension.AvolitionLayout.Lamp;

import static net.ridez.horror.dimension.AvolitionLayout.*;

// Everything you see in Avolition, as geometry rather than blocks: the paths as stone bridges (a deck carried on great
// round arches between square piers going on down into the dark further than anyone can see), lights set into their
// edges, the round plaza with the child's throne on its stepped dais (a red runner up the steps, a canopy, a red
// hanging), the black archway on its landing with a great copper penny over it (an ankh glowing on its face), the
// guardians in pairs along the long path (stone pylons with robed figures carved on them, after Cleveland's Hope
// Memorial Bridge), the doorway of light at the end with two angels kneeling over it, their wings meeting in a point
// (after Blake), and Heroine dolls carved in stone floating in the dark under lamps. Built once (on a background
// thread) into one mesh of quads: world position, texture coordinates (the stone texture repeats every TILE blocks) and
// a colour per vertex.
//
// The colour is the light, worked out here once instead of every frame: each vertex is lit by the scene's lights (a
// small warm pool round every path light, a lamp over each statue, a dim light at each guardian's feet, cold
// spotlights on the arrival spot and the throne, a warm light from in front of the throne, the wall of fire's orange,
// the doorway of light, whose glow reaches all the way back down the long path, and the faintest cold light from high
// above), with soft shadows traced against the shapes of the scene (each solid piece also gives its distance
// function), and anything under the paths in their shadow; muted towards grey (SATURATION), and fading to black far
// below the paths and far above. Lights themselves glow at their own colour. (The moving parts, the wall of fire, the
// glows, the portal and the doorway's light, are drawn by AvolitionRenderer each frame.)
final class AvolitionScene {
    static final int FLOATS_PER_VERTEX = 8;                     // x y z u v r g b
    private static final double TILE = 4.0;
    private static final int F = FLOOR;

    // colours (before lighting)
    private static final double[] STONE = {0.80, 0.80, 0.82}, INLAY = {0.50, 0.50, 0.53};
    private static final double[] HELL = {0.40, 0.33, 0.30}, HEAVEN = {0.95, 0.93, 0.88};

    // the raw vertices: position, normal, uv, colour, glowing
    private static final int RAW = 13;                        // (11: 1 for a light, drawn at its own colour; 12: its material)
    // What each surface is made of (each drawn with its own texture): plain stone, the bridges' and platforms' blocks,
    // flagstones underfoot, the gates' dressed stone
    // (LAMP_MAT is plain stone too, kept apart so the hanging lamps stay when the heaven side crumbles, still lighting it)
    static final int STONE_MAT = 0, ASHLAR = 1, PAVING = 2, GATE_STONE_MAT = 3, LAMP_MAT = 4;
    private int material = STONE_MAT;
    private float[] raw = new float[RAW * 65536];
    private int rawLength;
    private final List<Occluder> occluders = new ArrayList<>();
    private final List<Light> lights = new ArrayList<>();

    // the finished mesh
    float[] vertices;
    int vertexCount;

    // How far along making the scene is (0 to 1), for the loading screen while it's made.
    static volatile float progress;

    static AvolitionScene build() {
        progress = 0.02F;
        AvolitionScene scene = new AvolitionScene();
        scene.addGeometry();
        progress = 0.3F;
        scene.addLights();
        scene.light();
        progress = 1.0F;
        return scene;
    }

    // ================================================================ vectors
    record V(double x, double y, double z) {
        V add(V o) { return new V(x + o.x, y + o.y, z + o.z); }
        V sub(V o) { return new V(x - o.x, y - o.y, z - o.z); }
        V mul(double s) { return new V(x * s, y * s, z * s); }
        double dot(V o) { return x * o.x + y * o.y + z * o.z; }
        V cross(V o) { return new V(y * o.z - z * o.y, z * o.x - x * o.z, x * o.y - y * o.x); }
        double len() { return Math.sqrt(x * x + y * y + z * z); }
        V norm() { double l = len(); return l < 1e-12 ? new V(0, 1, 0) : mul(1 / l); }
    }

    private static final V X = new V(1, 0, 0), Y = new V(0, 1, 0), Z = new V(0, 0, 1);

    private static V v(double x, double y, double z) {
        return new V(x, y, z);
    }

    // ================================================================ emitting quads
    // One quad (a triangle when the last two corners are the same), turned to face the way its normals point.
    private boolean emissive;
    private boolean detail;                                     // (small carved detail: casts no shadow, to keep building quick)

    private void quad(V[] p, V[] n, double[][] uv, double[] tint) {
        this.quad(p, n, uv, new double[][]{tint, tint, tint, tint});
    }

    // (each corner its own colour)
    private void quad(V[] p, V[] n, double[][] uv, double[][] tints) {
        V faceN = n[0].add(n[1]).add(n[2]).add(n[3]);
        V c = p[1].sub(p[0]).cross(p[3].sub(p[0]));
        if (c.len() < 1e-10) {
            c = p[2].sub(p[1]).cross(p[3].sub(p[1]));
        }
        int[] order = c.dot(faceN) < 0 ? new int[]{0, 3, 2, 1} : new int[]{0, 1, 2, 3};
        double ax = Math.abs(faceN.x), ay = Math.abs(faceN.y), az = Math.abs(faceN.z);
        for (int k : order) {
            double u, w;
            if (uv != null) {
                u = uv[k][0];
                w = uv[k][1];
            } else if (ay >= ax && ay >= az) {
                u = p[k].x / TILE;
                w = p[k].z / TILE;
            } else if (ax >= az) {
                u = p[k].z / TILE;
                w = -p[k].y / TILE;
            } else {
                u = p[k].x / TILE;
                w = -p[k].y / TILE;
            }
            this.put(p[k], n[k].norm(), u, w, tints[k]);
        }
    }

    private void put(V p, V n, double u, double w, double[] tint) {
        if (this.rawLength + RAW > this.raw.length) {
            this.raw = java.util.Arrays.copyOf(this.raw, this.raw.length * 2);
        }
        float[] r = this.raw;
        int i = this.rawLength;
        r[i] = (float) p.x; r[i + 1] = (float) p.y; r[i + 2] = (float) p.z;
        r[i + 3] = (float) n.x; r[i + 4] = (float) n.y; r[i + 5] = (float) n.z;
        r[i + 6] = (float) u; r[i + 7] = (float) w;
        r[i + 8] = (float) tint[0]; r[i + 9] = (float) tint[1]; r[i + 10] = (float) tint[2]; r[i + 11] = this.emissive ? 1 : 0;
        // (the bridges' and platforms' tops, where you walk, are flagstones)
        boolean underfoot = this.material == ASHLAR && n.y > 0.9 && Math.abs(p.y - F) < 0.2;
        r[i + 12] = underfoot ? PAVING : this.material;
        this.rawLength += RAW;
    }

    private void flat(V a, V b, V c, V d, V n, double[] tint) {
        this.quad(new V[]{a, b, c, d}, new V[]{n, n, n, n}, null, tint);
    }

    // A flat rectangle from o along du and dv, cut into pieces about pStep across (so the light can vary over it).
    private void plane(V pO, V pDu, V pDv, V pN, double pStep, double[] pTint) {
        int nu = Math.max(1, (int) Math.ceil(pDu.len() / pStep)), nv = Math.max(1, (int) Math.ceil(pDv.len() / pStep));
        for (int i = 0; i < nu; i++) {
            for (int j = 0; j < nv; j++) {
                V a = pO.add(pDu.mul((double) i / nu)).add(pDv.mul((double) j / nv));
                V b = pO.add(pDu.mul((double) (i + 1) / nu)).add(pDv.mul((double) j / nv));
                V c = pO.add(pDu.mul((double) (i + 1) / nu)).add(pDv.mul((double) (j + 1) / nv));
                V d = pO.add(pDu.mul((double) i / nu)).add(pDv.mul((double) (j + 1) / nv));
                this.flat(a, b, c, d, pN, pTint);
            }
        }
    }

    // ================================================================ shapes (each also an occluder unless said)
    // A box: centre, three axes (unit, at right angles), half sizes.
    private void obox(V c, V ax, V ay, V az, double hx, double hy, double hz, double step, double[] tint, boolean bottom, boolean occludes) {
        V x = ax.mul(hx), y = ay.mul(hy), z = az.mul(hz);
        this.plane(c.add(x).sub(y).sub(z), y.mul(2), z.mul(2), ax, step, tint);
        this.plane(c.sub(x).sub(y).sub(z), z.mul(2), y.mul(2), ax.mul(-1), step, tint);
        this.plane(c.add(y).sub(x).sub(z), z.mul(2), x.mul(2), ay, step, tint);
        if (bottom) {
            this.plane(c.sub(y).sub(x).sub(z), x.mul(2), z.mul(2), ay.mul(-1), step, tint);
        }
        this.plane(c.add(z).sub(x).sub(y), x.mul(2), y.mul(2), az, step, tint);
        this.plane(c.sub(z).sub(x).sub(y), y.mul(2), x.mul(2), az.mul(-1), step, tint);
        if (occludes && !this.detail) {
            this.occluders.add(Occluder.box(c, ax, ay, az, hx, hy, hz));
        }
    }

    private void box(double x0, double y0, double z0, double x1, double y1, double z1, double step, double[] tint, boolean bottom) {
        this.obox(v((x0 + x1) / 2, (y0 + y1) / 2, (z0 + z1) / 2), X, Y, Z, (x1 - x0) / 2, (y1 - y0) / 2, (z1 - z0) / 2, step, tint, bottom, true);
    }

    // A round column (or rod, or cone) from a to b, radius ra at a and rb at b; bands are short wider rings round it.
    private void cylinder(V a, V b, double ra, double rb, int seg, double step, double[] tint, boolean capA, boolean capB, boolean occludes) {
        V axis = b.sub(a);
        double len = axis.len();
        V w = axis.mul(1 / len);
        V u = (Math.abs(w.y) < 0.9 ? Y : X).cross(w).norm();
        V vv = w.cross(u);
        int rings = Math.max(1, (int) Math.ceil(len / step));
        double slope = (ra - rb) / len;
        for (int i = 0; i < seg; i++) {
            double t0 = 2 * Math.PI * i / seg, t1 = 2 * Math.PI * (i + 1) / seg;
            V r0 = u.mul(Math.cos(t0)).add(vv.mul(Math.sin(t0))), r1 = u.mul(Math.cos(t1)).add(vv.mul(Math.sin(t1)));
            V n0 = r0.add(w.mul(slope)), n1 = r1.add(w.mul(slope));
            for (int j = 0; j < rings; j++) {
                double s0 = (double) j / rings, s1 = (double) (j + 1) / rings;
                double rad0 = ra + (rb - ra) * s0, rad1 = ra + (rb - ra) * s1;
                V p00 = a.add(axis.mul(s0)).add(r0.mul(rad0)), p10 = a.add(axis.mul(s0)).add(r1.mul(rad0));
                V p11 = a.add(axis.mul(s1)).add(r1.mul(rad1)), p01 = a.add(axis.mul(s1)).add(r0.mul(rad1));
                double ua = t0 * Math.max(ra, rb) / TILE, ub = t1 * Math.max(ra, rb) / TILE;
                double va = s0 * len / TILE, vb = s1 * len / TILE;
                this.quad(new V[]{p00, p10, p11, p01}, new V[]{n0, n1, n1, n0},
                        new double[][]{{ua, va}, {ub, va}, {ub, vb}, {ua, vb}}, tint);
            }
            if (capA) {
                V p0 = a.add(r0.mul(ra)), p1 = a.add(r1.mul(ra)), nn = w.mul(-1);
                this.quad(new V[]{a, p0, p1, p1}, new V[]{nn, nn, nn, nn}, null, tint);
            }
            if (capB) {
                V p0 = b.add(r0.mul(rb)), p1 = b.add(r1.mul(rb));
                this.quad(new V[]{b, p0, p1, p1}, new V[]{w, w, w, w}, null, tint);
            }
        }
        if (occludes && !this.detail) {
            this.occluders.add(Occluder.cylinder(a, b, Math.min(ra, rb)));     // (a cone casts the narrower shadow, never its own)
        }
    }

    // A ring (torus) round c, in the plane square to n.
    private void torus(V c, V n, double pR, double pr, int segR, int segr, double[] tint) {
        n = n.norm();
        V e1 = (Math.abs(n.y) < 0.9 ? Y : X).cross(n).norm();
        V e2 = n.cross(e1);
        for (int i = 0; i < segR; i++) {
            double p0 = 2 * Math.PI * i / segR, p1 = 2 * Math.PI * (i + 1) / segR;
            V d0 = e1.mul(Math.cos(p0)).add(e2.mul(Math.sin(p0))), d1 = e1.mul(Math.cos(p1)).add(e2.mul(Math.sin(p1)));
            for (int j = 0; j < segr; j++) {
                double q0 = 2 * Math.PI * j / segr, q1 = 2 * Math.PI * (j + 1) / segr;
                V n00 = d0.mul(Math.cos(q0)).add(n.mul(Math.sin(q0))), n10 = d1.mul(Math.cos(q0)).add(n.mul(Math.sin(q0)));
                V n11 = d1.mul(Math.cos(q1)).add(n.mul(Math.sin(q1))), n01 = d0.mul(Math.cos(q1)).add(n.mul(Math.sin(q1)));
                V[] p = {c.add(d0.mul(pR)).add(n00.mul(pr)), c.add(d1.mul(pR)).add(n10.mul(pr)),
                        c.add(d1.mul(pR)).add(n11.mul(pr)), c.add(d0.mul(pR)).add(n01.mul(pr))};
                double ua = p0 * pR / TILE, ub = p1 * pR / TILE, va = q0 * pr / TILE, vb = q1 * pr / TILE;
                this.quad(p, new V[]{n00, n10, n11, n01}, new double[][]{{ua, va}, {ub, va}, {ub, vb}, {ua, vb}}, tint);
            }
        }
        if (!this.detail) {
            this.occluders.add(Occluder.torus(c, n, pR, pr));
        }
    }

    // A flat ring (or disc, from r0 = 0) at height y round (cx, cz), facing up or down; its colour by radius.
    private void annulus(double cx, double y, double cz, double r0, double r1, double ringStep, int seg, boolean up, DoubleFunction<double[]> tint) {
        int rings = Math.max(1, (int) Math.ceil((r1 - r0) / ringStep));
        V n = up ? Y : Y.mul(-1);
        for (int k = 0; k < rings; k++) {
            double ra = r0 + (r1 - r0) * k / rings, rb = r0 + (r1 - r0) * (k + 1) / rings;
            double[] colour = tint.apply((ra + rb) / 2);
            for (int i = 0; i < seg; i++) {
                double t0 = 2 * Math.PI * i / seg, t1 = 2 * Math.PI * (i + 1) / seg;
                V a = v(cx + Math.cos(t0) * ra, y, cz + Math.sin(t0) * ra), b = v(cx + Math.cos(t0) * rb, y, cz + Math.sin(t0) * rb);
                V c = v(cx + Math.cos(t1) * rb, y, cz + Math.sin(t1) * rb), d = v(cx + Math.cos(t1) * ra, y, cz + Math.sin(t1) * ra);
                this.flat(a, b, c, d, n, colour);
            }
        }
    }

    // ================================================================ more shapes
    // A box from eight corners (bottom four, then the top four above them, in the same order).
    private void hexa(V[] c, double[] tint) {
        int[][] faces = {{0, 1, 2, 3}, {4, 5, 6, 7}, {0, 1, 5, 4}, {1, 2, 6, 5}, {2, 3, 7, 6}, {3, 0, 4, 7}};
        V centre = v(0, 0, 0);
        for (V p : c) {
            centre = centre.add(p.mul(1.0 / 8));
        }
        for (int[] f : faces) {
            V a = c[f[0]], b = c[f[1]], cc = c[f[2]], d = c[f[3]];
            V n = b.sub(a).cross(d.sub(a));
            if (n.len() < 1e-9) {
                n = cc.sub(b).cross(d.sub(b));
            }
            V mid = a.add(b).add(cc).add(d).mul(0.25);
            if (n.dot(mid.sub(centre)) < 0) {
                n = n.mul(-1);
            }
            this.flat(a, b, cc, d, n.norm(), tint);
        }
    }

    // An egg shape round c, its three radii along three axes (at right angles).
    private void ellipsoid(V c, V ax, V ay, V az, double rx, double ry, double rz, double[] tint) {
        double big = Math.max(rx, Math.max(ry, rz)), thin = Math.min(rx, Math.min(ry, rz));
        int nu = (int) Math.max(8, Math.min(22, big * 10)), nv = Math.max(6, nu / 2);   // (finer the bigger it is,
        if (thin < big * 0.12) {                                                           // but a thin one, a feather,
            nu = 10;                                                                       // needs little)
            nv = 6;
        }
        V[][] p = new V[nu + 1][nv + 1], n = new V[nu + 1][nv + 1];
        for (int i = 0; i <= nu; i++) {
            double phi = 2 * Math.PI * i / nu;
            for (int j = 0; j <= nv; j++) {
                double th = Math.PI * j / nv;
                double sx = Math.sin(th) * Math.cos(phi), sy = Math.cos(th), sz = Math.sin(th) * Math.sin(phi);
                p[i][j] = c.add(ax.mul(rx * sx)).add(ay.mul(ry * sy)).add(az.mul(rz * sz));
                n[i][j] = ax.mul(sx / rx).add(ay.mul(sy / ry)).add(az.mul(sz / rz));
            }
        }
        for (int i = 0; i < nu; i++) {
            for (int j = 0; j < nv; j++) {
                this.quad(new V[]{p[i][j], p[i + 1][j], p[i + 1][j + 1], p[i][j + 1]}, new V[]{n[i][j], n[i + 1][j], n[i + 1][j + 1], n[i][j + 1]}, null, tint);
            }
        }
        if (!this.detail) {
            this.occluders.add(Occluder.ellipsoid(c, ax, ay, az, rx, ry, rz));
        }
    }

    // ================================================================ the paths: bridges
    // A path as a bridge after the Pont du Gard: three tiers of round arches under the deck: small arches right under
    // it, great arches below them, and below those more great arches on piers going on down into the dark further than
    // anyone can see (BOTTOM, fading out long before); each lower tier a little wider, a cornice along each, impost
    // mouldings where the arches spring, stones jutting from the piers. Along x or along z, from a0 to a1, s0 to s1 across.
    private static final double BAY = 18, BAY_PIER = 4, BOTTOM = F - 300;

    private void bridge(boolean alongX, double a0, double a1, double s0, double s1, double[] tint) {
        // (how much wider either side, bottom, impost, arch radius (0: from the bays), top, arches per bay)
        double[][] tiers = {{0, F - 6.2, F - 3.3, 1.25, F, 3}, {0.5, F - 24, F - 16, 0, F - 6.2, 1}, {1.0, BOTTOM, F - 35, 0, F - 24, 1}};
        this.arcade(alongX, a0, a1, s0, s1, BAY, BAY_PIER, tiers, tint, true);
    }

    // Rows of round arches along x or z (the bridges, the aqueduct-like tiers): for each tier its piers (BAY_PIER wide,
    // or what's left between small arches), the arches between them (their undersides, the walls over them, a ring of
    // stones standing out on both faces), an impost moulding where each springs, stones jutting from big piers, and a
    // cornice along the tier's top (flush on the topmost when it's a deck).
    private void arcade(boolean alongX, double a0, double a1, double s0, double s1, double bay, double pierW, double[][] tiers, double[] tint, boolean deck) {
        double len = a1 - a0;
        int bays = Math.max(1, (int) Math.round(len / bay));
        double bl = len / bays;
        V acrossDir = this.at(alongX, 1, 0, 0).sub(this.at(alongX, 0, 0, 0)), alongDir = this.at(alongX, 0, 0, 1).sub(this.at(alongX, 0, 0, 0));
        for (int ti = 0; ti < tiers.length; ti++) {
            double[] t = tiers[ti];
            double S0 = s0 - t[0], S1 = s1 + t[0], bottom = t[1], impost = t[2], top = t[4];
            int per = (int) t[5], n = bays * per;
            double sub = bl / per, r = t[3] > 0 ? t[3] : (sub - pierW) / 2, pw = sub - 2 * r;
            boolean flush = deck && ti == 0;
            double cornice = flush ? top - 0.7 : top - 0.6, over = flush ? 0 : 0.45;
            for (int k = 0; k <= n; k++) {
                double ac = a0 + k * sub, pa = Math.max(a0, ac - pw / 2), pb = Math.min(a1, ac + pw / 2);
                if (bottom < F - 40) {
                    this.abox(alongX, S0, bottom, pa, S1, F - 40, pb, 8.0, tint, false);
                    this.abox(alongX, S0, F - 40, pa, S1, cornice, pb, 1.5, tint, false);
                } else {
                    this.abox(alongX, S0, bottom, pa, S1, cornice, pb, 1.5, tint, false);
                }
                this.detail = true;
                this.abox(alongX, S0 - 0.25, impost - 0.6, pa - 0.2, S1 + 0.25, impost, pb + 0.2, 1.0, tint, true);   // impost
                if (per == 1) {                                                                            // jutting stones
                    for (int j = 0; j < 2; j++) {
                        double y = impost - 2.5 - j * 3.4 + 1.2 * hash(k + (int) (a0 * 7), j);
                        double aa = ac + (hash(k + 7, j + (int) a0) - 0.5) * (pb - pa - 1.0);
                        this.abox(alongX, S0 - 0.4, y, aa - 0.25, S0, y + 0.5, aa + 0.25, 1.0, tint, true);
                        this.abox(alongX, S1, y, aa - 0.25, S1 + 0.4, y + 0.5, aa + 0.25, 1.0, tint, true);
                    }
                }
                this.detail = false;
                if (k == n) {
                    break;
                }
                double m = ac + sub / 2;
                int seg = per == 1 ? 28 : 10;
                for (int q = 0; q < seg; q++) {
                    double t0 = Math.PI * q / seg, t1 = Math.PI * (q + 1) / seg;
                    double aa0 = m + Math.cos(t0) * r, y0 = impost + Math.sin(t0) * r, aa1 = m + Math.cos(t1) * r, y1 = impost + Math.sin(t1) * r;
                    V n0 = Y.mul(-Math.sin(t0)).add(alongDir.mul(-Math.cos(t0))), n1 = Y.mul(-Math.sin(t1)).add(alongDir.mul(-Math.cos(t1)));
                    this.quad(new V[]{this.at(alongX, S0, y0, aa0), this.at(alongX, S0, y1, aa1), this.at(alongX, S1, y1, aa1), this.at(alongX, S1, y0, aa0)},
                            new V[]{n0, n1, n1, n0}, null, tint);
                    for (double s : new double[]{S0, S1}) {
                        V nn = acrossDir.mul(s == S0 ? -1 : 1);
                        this.flat(this.at(alongX, s, y0, aa0), this.at(alongX, s, y1, aa1), this.at(alongX, s, cornice, aa1), this.at(alongX, s, cornice, aa0), nn, tint);
                    }
                }
                this.detail = true;
                double ring = per == 1 ? 1.2 : 0.4;
                for (int side = 0; side < 2; side++) {
                    double sa = side == 0 ? S0 - 0.15 : S1, sb = side == 0 ? S0 : S1 + 0.15;
                    for (int q = 0; q < seg; q++) {
                        double t0 = Math.PI * q / seg, t1 = Math.PI * (q + 1) / seg;
                        V i0 = this.at(alongX, sa, impost + Math.sin(t0) * r, m + Math.cos(t0) * r), o0 = this.at(alongX, sa, impost + Math.sin(t0) * (r + ring), m + Math.cos(t0) * (r + ring));
                        V i1 = this.at(alongX, sa, impost + Math.sin(t1) * r, m + Math.cos(t1) * r), o1 = this.at(alongX, sa, impost + Math.sin(t1) * (r + ring), m + Math.cos(t1) * (r + ring));
                        V d = acrossDir.mul(sb - sa);
                        V nOut = acrossDir.mul(side == 0 ? -1 : 1);
                        this.flat(side == 0 ? i0 : i0.add(d), side == 0 ? o0 : o0.add(d), side == 0 ? o1 : o1.add(d), side == 0 ? i1 : i1.add(d), nOut, tint);
                        V r0 = Y.mul(Math.sin(t0)).add(alongDir.mul(Math.cos(t0))), r1 = Y.mul(Math.sin(t1)).add(alongDir.mul(Math.cos(t1)));
                        this.quad(new V[]{o0, o0.add(d), o1.add(d), o1}, new V[]{r0, r0, r1, r1}, null, tint);
                    }
                }
                this.detail = false;
            }
            this.abox(alongX, S0 - over, cornice, a0 - (flush ? 0 : over), S1 + over, top, a1 + (flush ? 0 : over), 1.0, tint, true);   // cornice
        }
    }

    // a box given across (s), up (y) and along (a) for a run along x or z
    private void abox(boolean alongX, double s0, double y0, double a0, double s1, double y1, double a1, double step, double[] tint, boolean bottom) {
        if (alongX) {
            this.box(a0, y0, s0, a1, y1, s1, step, tint, bottom);
        } else {
            this.box(s0, y0, a0, s1, y1, a1, step, tint, bottom);
        }
    }

    // (s across, y, a along) to the world, for a path along x or z.
    private V at(boolean alongX, double s, double y, double a) {
        return alongX ? v(a, y, s) : v(s, y, a);
    }

    // A lamp hanging over the path on a chain that comes down out of the dark above and goes on up for ever: an iron
    // cage, a cap and a finial, its glass glowing (placeholder).
    private void lamp(Lamp pLamp) {
        double x = pLamp.x(), z = pLamp.z(), y = LAMP_Y;
        double[] iron = {0.13, 0.13, 0.14}, glass = pLamp.hell() ? new double[]{1.0, 0.62, 0.38} : new double[]{1.0, 0.9, 0.72};
        this.emissive = true;
        this.box(x - 0.22, y - 0.35, z - 0.22, x + 0.22, y + 0.35, z + 0.22, 0.5, glass, true);
        this.emissive = false;
        this.detail = true;
        for (int cx = -1; cx <= 1; cx += 2) {
            for (int cz = -1; cz <= 1; cz += 2) {
                this.box(x + cx * 0.27 - 0.04, y - 0.42, z + cz * 0.27 - 0.04, x + cx * 0.27 + 0.04, y + 0.42, z + cz * 0.27 + 0.04, 1.0, iron, false);
            }
        }
        this.box(x - 0.34, y - 0.5, z - 0.34, x + 0.34, y - 0.42, z + 0.34, 1.0, iron, true);
        this.hexa(new V[]{v(x - 0.36, y + 0.42, z - 0.36), v(x + 0.36, y + 0.42, z - 0.36), v(x + 0.36, y + 0.42, z + 0.36), v(x - 0.36, y + 0.42, z + 0.36),
                v(x - 0.08, y + 0.75, z - 0.08), v(x + 0.08, y + 0.75, z - 0.08), v(x + 0.08, y + 0.75, z + 0.08), v(x - 0.08, y + 0.75, z + 0.08)}, iron);
        this.box(x - 0.05, y - 0.75, z - 0.05, x + 0.05, y - 0.5, z + 0.05, 1.0, iron, false);
        // the chain: links turned this way and that, then on up out of sight
        double top = y + 0.75;
        for (int i = 0; i < 28; i++) {
            double cy = top + 0.18 + i * 0.36;
            this.torus(v(x, cy, z), i % 2 == 0 ? X : Z, 0.16, 0.04, 7, 3, iron);
        }
        this.cylinder(v(x, top + 10.2, z), v(x, top + 240, z), 0.05, 0.05, 5, 40, iron, false, false, false);
        this.detail = false;
    }

    // A round platform: one solid drum of stone, its top at the floor (coloured by radius; a hair above it, so the
    // bridges' decks running in under it never show through), a lip round the top, cornices where the bridges' tiers
    // are, reaching down past them so the bridges run into it with no gaps, then narrowing to a great shaft going on
    // down into the dark like the bridges' piers.
    private void platform(double cx, double cz, double r, DoubleFunction<double[]> top, double[] side) {
        double t = F + 0.015, d = r - 0.4;
        this.annulus(cx, t, cz, 0, r, 1.0, 72, true, top);
        this.cylinder(v(cx, t, cz), v(cx, F - 0.8, cz), r, r, 72, 1.0, side, false, false, false);
        this.annulus(cx, F - 0.8, cz, d, r, 0.4, 72, false, x -> side);
        this.cylinder(v(cx, F - 0.8, cz), v(cx, F - 27, cz), d, d, 72, 2.0, side, false, false, false);
        for (double y : new double[]{F - 6.2 + 0.05, F - 24 + 0.05}) {        // (just above the bridges' cornices, not level)
            this.cylinder(v(cx, y, cz), v(cx, y - 0.6, cz), d + 0.45, d + 0.45, 72, 1.0, side, true, true, false);
        }
        this.cylinder(v(cx, F - 27, cz), v(cx, F - 32, cz), d, r * 0.5, 72, 2.0, side, false, false, false);
        this.cylinder(v(cx, F - 32, cz), v(cx, F - 40, cz), r * 0.5, r * 0.5, 48, 2.0, side, false, false, false);
        this.cylinder(v(cx, F - 40, cz), v(cx, BOTTOM, cz), r * 0.5, r * 0.5, 48, 8.0, side, false, false, false);
    }

    // Smooth value noise, 0..1.
    static double noise(double pX, double pZ) {
        int xi = (int) Math.floor(pX), zi = (int) Math.floor(pZ);
        double fx = pX - xi, fz = pZ - zi;
        fx = fx * fx * (3 - 2 * fx);
        fz = fz * fz * (3 - 2 * fz);
        double a = hash(xi, zi), b = hash(xi + 1, zi), c = hash(xi, zi + 1), d = hash(xi + 1, zi + 1);
        return a + (b - a) * fx + (c - a) * fz + (a - b - c + d) * fx * fz;
    }

    static double hash(int pX, int pZ) {
        long h = pX * 374761393L + pZ * 668265263L;
        h = (h ^ (h >>> 13)) * 1274126177L;
        return ((h ^ (h >>> 16)) & 0xFFFF) / 65535.0;
    }

    // The way in from the wall at s, towards the paths (x, z; unit length).
    static double[] wallInward(double s) {
        double[] p = wallPoint(s - 0.25), q = wallPoint(s + 0.25);
        double nx = q[1] - p[1], nz = -(q[0] - p[0]), l = Math.sqrt(nx * nx + nz * nz);
        nx /= l;
        nz /= l;
        double[] c = wallPoint(s);
        if (nx * (PLAZA_X - c[0]) + nz * (PLAZA_Z - c[1]) < 0) {
            nx = -nx;
            nz = -nz;
        }
        return new double[]{nx, nz};
    }

    // ================================================================ the wall of fire's shape
    // The wall of fire runs straight behind the gatehouse (WALL_X), level with the archway, so the archway opens onto
    // it; beyond the gatehouse it runs on along the right side and curves back towards the paths, where it breaks
    // up into the dark (drawn by AvolitionRenderer). s is how far along it, from the archway (WALL_S at either end).
    static final double WALL_X = ARCH_X1 + 1.5, WALL_STRAIGHT = 300, WALL_BEND = 140, WALL_S = WALL_STRAIGHT + WALL_BEND * Math.toRadians(110);

    // (round the gatehouse the wall stands further back, PORTAL_PUSH blocks, so it doesn't come through the portal: flat
    // across PORTAL_FLAT blocks either side, easing gently back to the wall's line over the next PORTAL_EASE)
    static final double PORTAL_PUSH = 12, PORTAL_FLAT = 60, PORTAL_EASE = 110;

    private static double portalPush(double s) {
        double a = Math.abs(s);
        if (a <= PORTAL_FLAT) {
            return PORTAL_PUSH;
        }
        double k = Math.min(1, (a - PORTAL_FLAT) / PORTAL_EASE);
        return PORTAL_PUSH * (1 - k * k * (3 - 2 * k));
    }

    static double[] wallPoint(double s) {
        double a = Math.abs(s), sign = Math.signum(s);
        if (a <= WALL_STRAIGHT) {
            return new double[]{WALL_X + portalPush(s), MID_Z + s};
        }
        double phi = (a - WALL_STRAIGHT) / WALL_BEND;
        return new double[]{WALL_X - WALL_BEND * (1 - Math.cos(phi)), MID_Z + sign * (WALL_STRAIGHT + WALL_BEND * Math.sin(phi))};
    }

    // A statue's own frame: turned (yaw) to face something, leant (pitch, about its own x), scaled, standing at o.
    private static final class Frame {
        final V o;
        final double cy, sy, cp, sp, s, yaw;

        Frame(V pO, double pYaw, double pPitch, double pScale) {
            this.o = pO;
            this.yaw = pYaw;
            this.cy = Math.cos(pYaw);
            this.sy = Math.sin(pYaw);
            this.cp = Math.cos(pPitch);
            this.sp = Math.sin(pPitch);
            this.s = pScale;
        }

        V dir(V d) {
            double y1 = d.y * this.cp - d.z * this.sp, z1 = d.y * this.sp + d.z * this.cp;
            return new V(d.x * this.cy + z1 * this.sy, y1, -d.x * this.sy + z1 * this.cy);
        }

        V p(V l) {
            return this.o.add(this.dir(l).mul(this.s));
        }

        V p(double x, double y, double z) {
            return this.p(new V(x, y, z));
        }
    }

    private Frame fr;

    private void sbox(double x0, double y0, double z0, double x1, double y1, double z1, double[] t) {
        this.obox(this.fr.p((x0 + x1) / 2, (y0 + y1) / 2, (z0 + z1) / 2), this.fr.dir(X), this.fr.dir(Y), this.fr.dir(Z),
                (x1 - x0) / 2 * this.fr.s, (y1 - y0) / 2 * this.fr.s, (z1 - z0) / 2 * this.fr.s, 2.5, t, true, true);
    }

    // a box turned in the statue's frame: its centre, and its own axes (unit, at right angles) with half sizes
    private void sobox(V c, V ax, V ay, double hx, double hy, double hz, double[] t) {
        V az = ax.cross(ay).norm();
        this.obox(this.fr.p(c), this.fr.dir(ax.norm()), this.fr.dir(ay.norm()), this.fr.dir(az), hx * this.fr.s, hy * this.fr.s, hz * this.fr.s, 2.5, t, true, true);
    }

    private void scyl(V a, V b, double ra, double rb, int seg, double[] t, boolean caps) {
        this.cylinder(this.fr.p(a), this.fr.p(b), ra * this.fr.s, rb * this.fr.s, seg, 2.5, t, caps, caps, true);
    }

    private void sell(V c, double rx, double ry, double rz, double[] t) {
        this.ellipsoid(this.fr.p(c), this.fr.dir(X), this.fr.dir(Y), this.fr.dir(Z), rx * this.fr.s, ry * this.fr.s, rz * this.fr.s, t);
    }

    // a thin curved sheet (seen from both sides), from a surface in the statue's frame
    private void ssheet(java.util.function.BiFunction<Double, Double, V> f, int nu, int nv, double[] t) {
        V[][] p = new V[nu + 1][nv + 1];
        for (int i = 0; i <= nu; i++) {
            for (int j = 0; j <= nv; j++) {
                p[i][j] = this.fr.p(f.apply((double) i / nu, (double) j / nv));
            }
        }
        for (int i = 0; i < nu; i++) {
            for (int j = 0; j < nv; j++) {
                V n = p[i + 1][j].sub(p[i][j]).add(p[i + 1][j + 1].sub(p[i][j + 1]))
                        .cross(p[i][j + 1].sub(p[i][j]).add(p[i + 1][j + 1].sub(p[i + 1][j]))).norm();
                V[] q = {p[i][j], p[i + 1][j], p[i + 1][j + 1], p[i][j + 1]};
                this.quad(q, new V[]{n, n, n, n}, null, t);
                V m = n.mul(-1);
                this.quad(q, new V[]{m, m, m, m}, null, t);
            }
        }
    }

    // ================================================================ the statues along the long path
    // Along the long path, out in the void either side: huge guardians in pairs facing each other across it (GUARDS, every
    // 60 blocks), and between each two pairs a pair of giant Heroine dolls facing each other across it (HEROINES),
    // standing far down in the dark so only their upper halves rise past the path. Each Heroine's head is its own small
    // mesh (Head), turned a little towards a player in her stretch of the path, her eyes following them, by
    // AvolitionRenderer.
    static final double[] GUARDS = {-30, -90, -150}, HEROINES = {-60, -120};
    static final double GUARD_OUT = 30, GUARD_SCALE = 3, GUARD_FEET = F - 30;
    static final double HEROINE_OUT = 24, HEROINE_SCALE = 6, HEROINE_FEET = F - 50;

    // A Heroine: her head's vertices (in its own units, round its pivot), where it stands and faces, and the rest of her
    // (in the world, as built), both drawn apart from the scene in her own marble.
    static final class Head {
        float[] vertices, bodyVertices;
        int vertexCount, bodyCount;
        int start, end, bodyStart, bodyEnd;                 // (her vertices in the scene, while it's being built)
        final V pivot;
        final double yaw, scale, sectionX;

        Head(V pPivot, double pYaw, double pScale, double pSectionX) {
            this.pivot = pPivot;
            this.yaw = pYaw;
            this.scale = pScale;
            this.sectionX = pSectionX;
        }
    }

    final List<Head> heads = new ArrayList<>();

    private static Frame guardFrame(double x, int side) {
        return new Frame(v(x, GUARD_FEET, MID_Z + side * GUARD_OUT), side < 0 ? 0 : Math.PI, 0, GUARD_SCALE);
    }

    private static double sq(double x) {
        return x * x;
    }

    // ---- the Heroine statues: a pair facing each other across the path at x, standing far down in the void on stands
    // of their own marble (a stepped plinth on a column going on down into the dark, so they don't float): marble
    // (StatueModel, sculpted in art/tools/statue_design.py), lit evenly all over, as if painted round with light (only
    // softly shaded by which way the stone faces, so the form still reads); her head made apart, to be turned
    private void heroinePair(double x) {
        StatueModel statue = StatueModel.get(StatueModel.HEROINE);
        for (int side = -1; side <= 1; side += 2) {
            double z = MID_Z + side * HEROINE_OUT, yaw = side < 0 ? 0 : Math.PI;
            this.fr = new Frame(v(x, HEROINE_FEET, z), yaw, 0, HEROINE_SCALE);
            Head head = new Head(this.fr.p(statue.pivotX, statue.pivotY, statue.pivotZ), yaw, HEROINE_SCALE, x);
            head.bodyStart = this.rawLength / RAW;
            this.heroineStand();
            this.sculpt(statue.body, true, MARBLE_LIT);
            head.bodyEnd = head.start = this.rawLength / RAW;
            this.sculpt(statue.head, true, MARBLE_LIT);
            head.end = this.rawLength / RAW;
            this.heads.add(head);
        }
    }

    private static final double[] MARBLE_LIT = {1.0, 1.0, 1.0};      // (the marble texture has her colour)
    private static final double STATUE_TILE = 10.0;                  // (her marble repeats every this many blocks)

    // Her stand, in her own frame (her feet on its top at y = 0): a plinth, a wider step under it, and a column going on
    // down out of sight; drawn in her marble, evenly lit like her.
    private void heroineStand() {
        double[] tint = {0.78, 0.78, 0.78};
        double bottom = (BOTTOM - HEROINE_FEET) / HEROINE_SCALE;
        this.emissive = true;
        this.sbox(-2.05, -0.7, -1.55, 2.05, -0.004, 2.25, tint);                     // the plinth
        this.sbox(-2.35, -1.25, -1.85, 2.35, -0.7, 2.55, new double[]{0.7, 0.7, 0.7});   // the step under it
        this.sbox(-1.8, bottom, -1.3, 1.8, -1.25, 2.0, new double[]{0.66, 0.66, 0.66});  // the column, down into the dark
        this.emissive = false;
    }

    // A statue's mesh, in the current frame, textured every STATUE_TILE blocks from whichever side each quad faces most:
    // lit evenly (emissive, shaded a little by which way it faces, like the Heroines) or by the scene's lights.
    private void sculpt(StatueModel.Mesh pMesh, boolean pEvenly, double[] pTint) {
        this.emissive = pEvenly;
        V[] p = new V[4], n = new V[4];
        double[][] tints = new double[4][], uv = new double[4][];
        for (double[] q : pMesh.quads) {
            double ax = 0, ay = 0, az = 0;
            for (int c = 0; c < 4; c++) {
                p[c] = this.fr.p(q[c * 6], q[c * 6 + 1], q[c * 6 + 2]);
                n[c] = this.fr.dir(v(q[c * 6 + 3], q[c * 6 + 4], q[c * 6 + 5]));
                ax += Math.abs(n[c].x);
                ay += Math.abs(n[c].y);
                az += Math.abs(n[c].z);
                double shade = pEvenly ? 0.62 + 0.24 * Math.max(0, q[c * 6 + 4]) + 0.14 * Math.max(0, q[c * 6 + 5]) : 1.0;
                tints[c] = new double[]{pTint[0] * shade, pTint[1] * shade, pTint[2] * shade};
            }
            for (int c = 0; c < 4; c++) {                    // (the marble laid on from whichever side it faces most)
                uv[c] = ay >= ax && ay >= az ? new double[]{p[c].x / STATUE_TILE, p[c].z / STATUE_TILE}
                        : ax >= az ? new double[]{p[c].z / STATUE_TILE, -p[c].y / STATUE_TILE}
                        : new double[]{p[c].x / STATUE_TILE, -p[c].y / STATUE_TILE};
            }
            this.quad(p, n, uv, tints);
        }
        this.emissive = false;
    }

    // ================================================================ the guardians
    // A pair of huge guardians at x, standing in the void either side of the long path, facing each other across it
    // (after Cleveland's Hope Memorial Bridge): each a tall stepped stone pylon going on down out of sight, a robed figure
    // carved standing on its face, holding the Holy Text before his chest, stylised wings carved fanning up behind
    // him, chevrons over his head, fluting down its sides; a light at his feet shining up over him.
    // (each whole guardian, pylon and all, is taken out of the scene to be drawn in his own darker stone)
    static final class Piece {
        final double x, z;
        int start, end, count;
        float[] vertices;

        Piece(double pX, double pZ) {
            this.x = pX;
            this.z = pZ;
        }
    }

    final List<Piece> guardianPieces = new ArrayList<>();

    private void guardianPair(double x) {
        double[] stone = {0.86, 0.86, 0.86};
        for (int side = -1; side <= 1; side += 2) {
            this.fr = guardFrame(x, side);
            Piece piece = new Piece(x, MID_Z + side * GUARD_OUT);
            piece.start = this.rawLength / RAW;
            double bottom = (BOTTOM - GUARD_FEET) / GUARD_SCALE;
            this.obox(this.fr.p(0, (bottom + 0.6) / 2, -1.7), this.fr.dir(X), this.fr.dir(Y), this.fr.dir(Z), 2.2 * GUARD_SCALE,
                    (0.6 - bottom) / 2 * GUARD_SCALE, 1.7 * GUARD_SCALE, 12.0, stone, false, true);   // the pylon, down out of sight
            this.guardian(stone);
            piece.end = this.rawLength / RAW;
            this.guardianPieces.add(piece);
        }
    }

    private void guardian(double[] stone) {
        double[] dark = {0.5, 0.48, 0.45};
        double h = 2.2, dep = 3.4, top = 22, bottom = (BOTTOM - GUARD_FEET) / GUARD_SCALE;
        this.sbox(-h - 0.4, 0, -dep - 0.4, h + 0.4, 1.2, 0.4, stone);                       // the base course
        this.sbox(-h, 1.2, -dep, h, top, 0, stone);                                          // the pylon
        this.detail = true;
        this.sbox(-h + 0.3, top, -dep + 0.3, h - 0.3, top + 1.3, -0.3, stone);              // its stepped crown
        this.sbox(-h + 0.75, top + 1.3, -dep + 0.7, h - 0.75, top + 2.4, -0.7, stone);
        this.sbox(-h + 1.3, top + 2.4, -dep + 1.1, h - 1.3, top + 3.2, -1.1, stone);
        for (int side = -1; side <= 1; side += 2) {                                          // fluting down its sides
            for (int k = 0; k < 4; k++) {
                double zz = -dep + 0.4 + k * 0.7;
                this.sbox(side < 0 ? -h - 0.12 : h, 2.0, zz, side < 0 ? -h : h + 0.12, top - 1.5, zz + 0.25, stone);
            }
        }
        for (int k = 0; k < 3; k++) {                                                        // chevrons over his head
            double ay = 18.9 + k * 0.75, len = 1.5 + k * 0.35, a = Math.toRadians(32);
            for (int side = -1; side <= 1; side += 2) {
                V dir = v(side * Math.cos(a), -Math.sin(a), 0);
                V c = v(0, ay, 0.08).add(dir.mul(len / 2));
                this.sobox(c, dir, v(-dir.y, dir.x, 0), len / 2, 0.11, 0.08, dark);
            }
        }
        for (int side = -1; side <= 1; side += 2) {                                          // wings fanning up behind him
            for (int k = 0; k < 6; k++) {
                double a = Math.toRadians(58 + k * 8), len = 3.4 + k * 0.55;
                V dir = v(side * Math.cos(a), Math.sin(a), 0);
                V c = v(side * 0.9, 12.6 - k * 0.55, 0.12 + k * 0.025).add(dir.mul(len / 2));   // (each its own depth)
                this.sobox(c, dir, v(-dir.y, dir.x, 0), len / 2, 0.22, 0.12, k % 2 == 0 ? stone : dark);
            }
        }
        // the figure (StatueModel, sculpted in art/tools/statue_design.py), lit by the scene's lights like the rest of him
        this.detail = false;
        this.sculpt(StatueModel.get(StatueModel.GUARDIAN).body, false, stone);
        this.detail = true;
        this.detail = false;
    }

    // ================================================================ the gatehouse
    // The archway is a gatehouse (after the user's photograph of a Tudor gate): a round arch through a stone block, a
    // ring of voussoirs round it and a keystone, a carved panel over it holding the penny, with pilasters and mullioned
    // windows either side, string courses, a balustrade along the top with ball finials; either side an octagonal tower
    // of pale stone, mullioned windows, string courses at each storey, and a domed
    // cupola with a finial and a spike. It all stands on footings going on down into the dark. Through the arch, the
    // wall of fire.
    private static final double[] GATE_STONE = {0.76, 0.69, 0.57}, IRON = {0.16, 0.16, 0.18}, PANE = {0.05, 0.05, 0.06};
    static final double TOWER_Z = 14, TOWER_R = 4.4, TOWER_TOP = F + 38;

    private void gatehouse() {
        double x0 = ARCH_X0, x1 = ARCH_X1, cx = (x0 + x1) / 2, mid = MID_Z, half = 10, upper = F + 19.5, roof = F + 29.5;
        double[] s = GATE_STONE;
        // footings into the dark
        this.box(x0, BOTTOM, mid - half, x1, F - 40, mid + half, 8.0, s, false);
        this.box(x0, F - 40, mid - half, x1, F, mid + half, 2.0, s, true);
        // the block either side of the arch, and over it
        this.box(x0, F, mid - half, x1, roof, OPEN_Z0, 1.0, s, false);
        this.box(x0, F, OPEN_Z1, x1, roof, mid + half, 1.0, s, false);
        int seg = 32;
        for (int q = 0; q < seg; q++) {
            double a0 = Math.PI * q / seg, a1 = Math.PI * (q + 1) / seg;
            double z0 = mid + Math.cos(a0) * ARCH_RI, y0 = ARCH_SPRING + Math.sin(a0) * ARCH_RI, z1 = mid + Math.cos(a1) * ARCH_RI, y1 = ARCH_SPRING + Math.sin(a1) * ARCH_RI;
            V n0 = v(0, -Math.sin(a0), -Math.cos(a0)), n1 = v(0, -Math.sin(a1), -Math.cos(a1));
            this.quad(new V[]{v(x0, y0, z0), v(x0, y1, z1), v(x1, y1, z1), v(x1, y0, z0)}, new V[]{n0, n1, n1, n0}, null, s);
            this.flat(v(x0, y0, z0), v(x0, y1, z1), v(x0, roof, z1), v(x0, roof, z0), X.mul(-1), s);
            this.flat(v(x1, y0, z0), v(x1, y1, z1), v(x1, roof, z1), v(x1, roof, z0), X, s);
        }
        this.detail = true;
        // the arch's voussoirs (every other one standing out a little more) and the keystone
        for (int q = 0; q < 17; q++) {
            double a0 = Math.PI * q / 17, a1 = Math.PI * (q + 1) / 17, out = q % 2 == 0 ? 0.3 : 0.18;
            for (int k = 0; k < 4; k++) {
                double b0 = a0 + (a1 - a0) * k / 4, b1 = a0 + (a1 - a0) * (k + 1) / 4;
                V i0 = v(x0 - out, ARCH_SPRING + Math.sin(b0) * ARCH_RI, mid + Math.cos(b0) * ARCH_RI), o0 = v(x0 - out, ARCH_SPRING + Math.sin(b0) * (ARCH_RI + 1.5), mid + Math.cos(b0) * (ARCH_RI + 1.5));
                V i1 = v(x0 - out, ARCH_SPRING + Math.sin(b1) * ARCH_RI, mid + Math.cos(b1) * ARCH_RI), o1 = v(x0 - out, ARCH_SPRING + Math.sin(b1) * (ARCH_RI + 1.5), mid + Math.cos(b1) * (ARCH_RI + 1.5));
                this.flat(i0, o0, o1, i1, X.mul(-1), s);
                V r0 = v(0, Math.sin(b0), Math.cos(b0)), r1 = v(0, Math.sin(b1), Math.cos(b1)), d = v(out, 0, 0);
                this.quad(new V[]{o0, o0.add(d), o1.add(d), o1}, new V[]{r0, r0, r1, r1}, null, s);
            }
        }
        this.box(x0 - 0.5, ARCH_SPRING + ARCH_RI - 0.4, mid - 0.8, x0, ARCH_SPRING + ARCH_RI + 1.8, mid + 0.8, 0.5, s, true);   // keystone
        for (int side = -1; side <= 1; side += 2) {
            double zz = mid + side * (ARCH_RI + 0.75);
            this.box(x0 - 0.35, ARCH_SPRING - 0.6, zz - 0.95, x0, ARCH_SPRING, zz + 0.95, 0.5, s, true);                       // imposts
        }
        // string courses across the block
        for (double y : new double[]{ARCH_SPRING + ARCH_RI + 2.0, upper}) {
            this.box(x0 - 0.4, y - 0.45, mid - half, x0, y, mid + half, 1.0, s, true);
        }
        // the panel over the arch for the penny (coin), pilasters, and a mullioned window either side
        this.box(x0 - 0.25, upper + 0.6, mid - 4.5, x0, upper + 8.4, mid - 4.0, 0.5, s, false);
        this.box(x0 - 0.25, upper + 0.6, mid + 4.0, x0, upper + 8.4, mid + 4.5, 0.5, s, false);
        this.box(x0 - 0.25, upper + 8.4, mid - 4.5, x0, upper + 8.9, mid + 4.5, 0.5, s, true);
        for (int side = -1; side <= 1; side += 2) {
            this.window(x0, upper + 1.6, mid + side * 7.0, 2.6, 5.6);
        }
        // the balustrade along the top, ball finials at its ends
        this.box(x0 - 0.3, roof, mid - half, x1 + 0.3, roof + 0.4, mid + half, 1.0, s, true);
        for (double z = mid - half + 0.6; z <= mid + half - 0.5; z += 0.8) {
            this.cylinder(v(x0 + 0.3, roof + 0.4, z), v(x0 + 0.3, roof + 2.1, z), 0.16, 0.16, 8, 1.0, s, false, false, false);
        }
        this.box(x0, roof + 2.1, mid - half, x0 + 0.7, roof + 2.5, mid + half, 1.0, s, true);
        for (int side = -1; side <= 1; side += 2) {
            this.box(x0, roof + 0.4, mid + side * (half - 0.4) - 0.4, x0 + 0.8, roof + 2.5, mid + side * (half - 0.4) + 0.4, 0.5, s, true);
            this.ellipsoid(v(x0 + 0.4, roof + 3.0, mid + side * (half - 0.4)), X, Y, Z, 0.5, 0.5, 0.5, s);
        }
        this.detail = false;
        // the towers
        for (int side = -1; side <= 1; side += 2) {
            this.tower(cx, mid + side * TOWER_Z);
        }
    }

    // An octagonal tower: flat faces of pale stone, string courses at each storey,
    // mullioned windows on the faces towards the paths, a cupola on top.
    private void tower(double cx, double cz) {
        double[] s = GATE_STONE;
        double r = TOWER_R, top = TOWER_TOP;
        this.octagon(cx, cz, BOTTOM, F - 40, r, 8.0, s);
        this.octagon(cx, cz, F - 40, top, r, 1.5, s);
        this.detail = true;
        double[] courses = {F + 0.6, F + 12.5, F + 25, top - 0.6};
        for (double y : courses) {
            this.octagon(cx, cz, y - 0.55, y + 0.05, r + 0.35, 1.0, s);
        }
        // the windows, face by face
        for (int f = 0; f < 8; f++) {
            double a0 = Math.PI * 2 * f / 8 + Math.PI / 8, a1 = a0 + Math.PI / 4, am = (a0 + a1) / 2;
            double ax = cx + Math.cos(a0) * r, az = cz + Math.sin(a0) * r, bx = cx + Math.cos(a1) * r, bz = cz + Math.sin(a1) * r;
            V n = v(Math.cos(am), 0, Math.sin(am));
            V p0 = v(ax, 0, az).add(n.mul(0.03)), along = v(bx - ax, 0, bz - az);
            boolean front = Math.cos(am) < -0.3;                                     // (facing the paths, west)
            double w = along.len(), sq = w / 4;
            for (int band = 0; band < courses.length - 1; band++) {
                double ylo = courses[band] + 0.3, yhi = courses[band + 1] - 0.8;
                if (front) {
                    V c0 = p0.add(along.mul(0.25)), c1 = p0.add(along.mul(0.75));
                    double wy0 = ylo + 2.8, wy1 = ylo + 7.9;
                    this.flat(c0.add(v(0, wy0, 0)), c1.add(v(0, wy0, 0)), c1.add(v(0, wy1, 0)), c0.add(v(0, wy1, 0)), n, PANE);
                    V mm = p0.add(along.mul(0.5)).add(n.mul(0.05));
                    this.box(mm.x - 0.12, wy0, mm.z - 0.12, mm.x + 0.12, wy1, mm.z + 0.12, 1.0, s, false);         // mullion
                    V t0 = c0.add(n.mul(0.05)), t1 = c1.add(n.mul(0.05));
                    this.box(Math.min(t0.x, t1.x) - 0.1, wy0 + 3.2, Math.min(t0.z, t1.z) - 0.1, Math.max(t0.x, t1.x) + 0.1, wy0 + 3.45,
                            Math.max(t0.z, t1.z) + 0.1, 1.0, s, false);                                                  // transom
                }
            }
        }
        // the cupola: a drum, a dome, a little lantern, a ball and a spike
        this.octagon(cx, cz, top, top + 2.2, r * 0.82, 1.0, s);
        this.ellipsoid(v(cx, top + 2.2, cz), X, Y, Z, r * 0.8, r * 0.62, r * 0.8, s);
        this.octagon(cx, cz, top + 2.2 + r * 0.55, top + 3.6 + r * 0.55, 0.7, 0.5, s);
        this.ellipsoid(v(cx, top + 4.2 + r * 0.55, cz), X, Y, Z, 0.55, 0.55, 0.55, s);
        this.cylinder(v(cx, top + 4.7 + r * 0.55, cz), v(cx, top + 10 + r * 0.55, cz), 0.1, 0.04, 6, 2.0, IRON, false, false, false);
        this.detail = false;
    }

    // a mullioned window in the gatehouse's face (facing west, -x)
    private void window(double x0, double y0, double zc, double w, double h) {
        this.flat(v(x0 - 0.02, y0, zc - w / 2), v(x0 - 0.02, y0, zc + w / 2), v(x0 - 0.02, y0 + h, zc + w / 2), v(x0 - 0.02, y0 + h, zc - w / 2), X.mul(-1), PANE);
        this.box(x0 - 0.3, y0 - 0.3, zc - w / 2 - 0.3, x0, y0, zc + w / 2 + 0.3, 0.5, GATE_STONE, true);
        this.box(x0 - 0.3, y0 + h, zc - w / 2 - 0.3, x0, y0 + h + 0.3, zc + w / 2 + 0.3, 0.5, GATE_STONE, true);
        this.box(x0 - 0.2, y0, zc - 0.1, x0, y0 + h, zc + 0.1, 0.5, GATE_STONE, false);
        this.box(x0 - 0.2, y0 + h * 0.62, zc - w / 2, x0, y0 + h * 0.62 + 0.2, zc + w / 2, 0.5, GATE_STONE, false);
    }

    // an upright octagon (flat faces), from y0 to y1, its faces' middles r from (cx, cz)
    private void octagon(double cx, double cz, double y0, double y1, double r, double step, double[] tint) {
        for (int f = 0; f < 8; f++) {
            double a0 = Math.PI * 2 * f / 8 + Math.PI / 8, a1 = a0 + Math.PI / 4, am = (a0 + a1) / 2;
            V p = v(cx + Math.cos(a0) * r, y0, cz + Math.sin(a0) * r), q = v(cx + Math.cos(a1) * r, y0, cz + Math.sin(a1) * r);
            this.plane(p, q.sub(p), v(0, y1 - y0, 0), v(Math.cos(am), 0, Math.sin(am)), step, tint);
            this.flat(v(cx, y1, cz), p.add(v(0, y1 - y0, 0)), q.add(v(0, y1 - y0, 0)), q.add(v(0, y1 - y0, 0)), Y, tint);
        }
        if (!this.detail) {
            this.occluders.add(Occluder.cylinder(v(cx, y0, cz), v(cx, y1, cz), r * 0.92));
        }
    }

    // ================================================================ the angels over the doorway
    // Two angels kneeling on the doorway's wall, facing each other, heads bowed and hands together, their wings rising
    // behind them to meet in a point high above the doorway, their robes sweeping down past the wall's ends to the
    // landing (after William Blake's angels over the tomb).
    private static final double ANGEL_SCALE = 1.7, ANGEL_APEX = 32;   // (their wings meet ANGEL_APEX blocks over the wall)

    private void angels() {
        double wallX = (GATE_X0 + GATE_X1) / 2, sep = 5.5;
        for (int side = -1; side <= 1; side += 2) {
            this.fr = new Frame(v(wallX, F + GATE_H, MID_Z + side * sep), side < 0 ? 0 : Math.PI, 0, ANGEL_SCALE);
            this.angel(sep / ANGEL_SCALE, ANGEL_APEX / ANGEL_SCALE, GATE_H / ANGEL_SCALE);
        }
    }

    // one angel, in its own units: sep is how far ahead the point between them is, apex how high the wings meet, drop
    // how far down its robe falls
    private void angel(double sep, double apex, double drop) {
        double[] w = HEAVEN;
        // kneeling: the robe spread on the wall, narrowing to the waist, the body bent forward over it
        this.scyl(v(0, 0, 0.4), v(0, 1.2, 0.3), 1.9, 1.5, 28, w, true);
        this.scyl(v(0, 1.2, 0.3), v(0, 3.4, 0.2), 1.5, 0.75, 28, w, false);
        this.sell(v(0, 0.9, 1.4), 1.2, 0.9, 1.3, w);                                           // (the knees under it)
        this.scyl(v(0, 3.4, 0.2), v(0, 5.6, 1.1), 0.75, 0.85, 20, w, false);
        this.sell(v(0, 5.4, 1.15), 1.0, 0.95, 0.75, w);                                         // chest
        for (int s = -1; s <= 1; s += 2) {
            this.sell(v(0.85 * s, 5.95, 1.0), 0.42, 0.4, 0.42, w);                              // shoulders
        }
        this.scyl(v(0, 6.0, 1.35), v(0, 6.55, 1.9), 0.28, 0.26, 12, w, false);                 // neck
        this.sell(v(0, 6.95, 2.35), 0.46, 0.56, 0.5, w);                                       // the bowed head
        this.sell(v(0, 7.15, 2.1), 0.5, 0.5, 0.52, w);                                         // hair, and its fall down her back
        this.ssheet((u, vv) -> v((u - 0.5) * (0.9 + 0.5 * vv), 7.1 - vv * 2.6, 1.95 - vv * 1.35 - 0.25 * Math.sin(u * Math.PI)), 6, 8, w);
        for (int s = -1; s <= 1; s += 2) {                                                      // arms, hands together under the chin
            this.scyl(v(0.85 * s, 5.85, 1.05), v(0.55 * s, 4.95, 1.9), 0.24, 0.22, 10, w, false);
            this.sell(v(0.55 * s, 4.95, 1.9), 0.22, 0.22, 0.22, w);
            this.scyl(v(0.55 * s, 4.95, 1.9), v(0.1 * s, 5.75, 2.55), 0.2, 0.18, 10, w, false);
            this.sell(v(0.06 * s, 6.0, 2.62), 0.07, 0.34, 0.18, w);
        }
        // the wings: two rising behind to the point over the doorway, and a fan of feathers spread from the shoulders
        for (int s = -1; s <= 1; s += 2) {
            double xw = 0.45 * s;
            V root = v(xw, 6.2, 0.4), ctrl = v(xw * 1.4, apex * 0.72, -2.2), tip = v(xw * 0.15, apex, sep - 0.06);
            this.ssheet((u, vv) -> {
                double a = 1 - u;
                V sp = root.mul(a * a).add(ctrl.mul(2 * u * a)).add(tip.mul(u * u));
                V tan = ctrl.sub(root).mul(2 * a).add(tip.sub(ctrl).mul(2 * u));
                V perp = v(0, tan.z, -tan.y).norm();                                         // (across it, outward and back)
                if (perp.z > 0) {
                    perp = perp.mul(-1);
                }
                double width = (2.4 * Math.pow(Math.sin(Math.PI * Math.min(1, u * 1.6)), 0.6) * Math.pow(1 - u, 0.4) + 0.15)
                        * (1 - 0.12 * Math.abs(Math.sin(u * Math.PI * 9)));
                return sp.add(perp.mul(width * vv));
            }, 30, 4, w);
            for (int layer = 0; layer < 2; layer++) {
                for (int k = 0; k < 9; k++) {
                    double a = Math.toRadians(98 + k * 9 + layer * 4), len = (3.0 + k * 0.45) * (layer == 0 ? 1.0 : 0.72);
                    V dir = v(0, Math.sin(a), Math.cos(a));
                    V c = v(xw * (1.15 + 0.25 * layer), 6.4 - layer * 0.3, 0.1).add(dir.mul(len / 2));
                    this.ellipsoid(this.fr.p(c), this.fr.dir(X), this.fr.dir(dir), this.fr.dir(X.cross(dir)),
                            0.07 * ANGEL_SCALE, len / 2 * ANGEL_SCALE, 0.42 * ANGEL_SCALE, w);
                }
            }
        }
        // the robe sweeping down behind, past the wall's end, to the landing
        this.ssheet((u, vv) -> {
            double a = 1 - vv;
            V p0 = v(0, 2.6, -0.8), p1 = v(0, -1, -5), p2 = v(0, -drop + 0.3, -7);
            V sp = p0.mul(a * a).add(p1.mul(2 * vv * a)).add(p2.mul(vv * vv));
            return sp.add(v((u - 0.5) * (2.2 + 1.8 * vv), 0, 0));
        }, 6, 24, w);
    }

    // ================================================================ the penny over the archway
    // A great copper penny hanging over the black archway, facing the paths, a raised rim and a ring inside it, and on
    // its face the outline of an ankh, glowing like embers.
    static final double COIN_X = ARCH_X0 - 0.5, COIN_Y = F + 24.2, COIN_R = 3.4;

    private void coin() {
        double[] copper = {0.58, 0.36, 0.23}, rim = {0.46, 0.28, 0.18};
        double cx = COIN_X, cy = COIN_Y, cz = MID_Z, r = COIN_R, half = 0.3, k = r / 5.0;
        this.cylinder(v(cx - half, cy, cz), v(cx + half, cy, cz), r, r, 72, 1.0, copper, true, true, true);
        this.torus(v(cx - half, cy, cz), X, r - 0.3, 0.32, 96, 8, rim);
        this.torus(v(cx + half, cy, cz), X, r - 0.3, 0.32, 96, 8, rim);
        this.torus(v(cx - half - 0.02, cy, cz), X, r - 0.9 * k, 0.09, 96, 6, rim);
        double fx = cx - half - 0.12;
        double[] glow = {1.0, 0.62, 0.25};
        this.emissive = true;
        int n = 40;
        for (int i = 0; i < n; i++) {                                                               // the ankh's loop
            double a0 = 2 * Math.PI * i / n, a1 = 2 * Math.PI * (i + 1) / n;
            this.cylinder(v(fx, cy + (1.55 + Math.sin(a0) * 1.45) * k, cz + Math.cos(a0) * 1.1 * k), v(fx, cy + (1.55 + Math.sin(a1) * 1.45) * k, cz + Math.cos(a1) * 1.1 * k),
                    0.17 * k, 0.17 * k, 8, 5, glow, false, false, false);
        }
        this.cylinder(v(fx, cy + 0.1 * k, cz), v(fx, cy - 3.5 * k, cz), 0.17 * k, 0.17 * k, 8, 1.0, glow, true, true, false);   // its stem
        this.cylinder(v(fx, cy - 0.1 * k, cz - 2.0 * k), v(fx, cy - 0.1 * k, cz + 2.0 * k), 0.17 * k, 0.17 * k, 8, 1.0, glow, true, true, false);   // its arms
        this.emissive = false;
    }


    // ================================================================ the throne
    private static final double[] MARBLE = {0.84, 0.82, 0.78}, GOLDWOOD = {0.55, 0.4, 0.18}, GOLD = {0.9, 0.72, 0.3};
    private static final double[] VELVET = {0.62, 0.08, 0.09}, DAMASK = {0.48, 0.07, 0.08};

    // The dais at the plaza's head, its steps of marble with a red runner up them, the throne on top under a canopy,
    // a red hanging behind it, a cushion on a stand beside it: where he sits like a king.
    private void throne() {
        double t = F + DAIS_H;
        double prev = F - 0.7;                                      // (inside the platform's rim, so nothing shows under it)
        for (int i = 0; i < DAIS.length; i++) {                     // its steps, each following the platform's curve behind
            double[] d = DAIS[i];
            double top = F + DAIS_H * (i + 1) / DAIS.length;
            this.daisTier(d[0], d[1], d[2], d[3], prev, top, MARBLE);
            prev = top;
        }
        // the runner: up the treads and risers to the throne, gold along its edges
        double rx0 = CHAIR_X - 1.1, rx1 = CHAIR_X + 1.1;
        this.rug(rx0, DAIS[0][3], rx1, DAIS[0][3] + 1.6, F);
        for (int i = 0; i < DAIS.length; i++) {
            double top = F + DAIS_H * (i + 1) / DAIS.length, below = F + DAIS_H * i / DAIS.length;
            double front = DAIS[i][3], back = i + 1 < DAIS.length ? DAIS[i + 1][3] : CHAIR_Z + 0.4;
            this.rug(rx0, back, rx1, front, top);
            this.plane(v(rx0, below, front + 0.05), v(rx1 - rx0, 0, 0), v(0, top - below, 0), Z, 1.0, VELVET);
        }
        // the throne
        double cx = CHAIR_X, cz = CHAIR_Z;
        this.box(cx - 0.72, t + 0.72, cz - 0.55, cx + 0.72, t + 0.88, cz + 0.6, 0.5, GOLDWOOD, true);
        this.box(cx - 0.66, t + 0.88, cz - 0.5, cx + 0.66, t + SEAT_H, cz + 0.56, 0.5, VELVET, false);
        for (double sx : new double[]{-0.64, 0.64}) {
            this.box(cx + sx - 0.08, t, cz + 0.42, cx + sx + 0.08, t + 1.55, cz + 0.58, 0.5, GOLDWOOD, false);     // front legs, up to the arms
            this.box(cx + sx - 0.11, t + 1.45, cz - 0.6, cx + sx + 0.11, t + 1.6, cz + 0.66, 0.5, GOLDWOOD, true);  // the arms
            this.sell0(v(cx + sx, t + 1.62, cz + 0.6), 0.12, GOLD);
        }
        // the back: dark carved wood, its top a round arch, gold round its edge, a gold medallion on its back; the
        // velvet inside it buttoned in gold; upholstered wings either side, angled forward, so it holds him
        this.box(cx - 0.8, t, cz - 0.86, cx + 0.8, t + 4.3, cz - 0.56, 0.5, DARKWOOD, false);
        this.archSlab(cx, t + 4.3, cz - 0.86, cz - 0.56, 0.8, DARKWOOD);
        this.archSlab(cx, t + 4.3, cz - 0.92, cz - 0.86, 0.86, GOLD);                                         // (its gold rim, behind)
        this.box(cx - 0.86, t + 0.3, cz - 0.92, cx - 0.8, t + 4.3, cz - 0.5, 0.5, GOLD, false);
        this.box(cx + 0.8, t + 0.3, cz - 0.92, cx + 0.86, t + 4.3, cz - 0.5, 0.5, GOLD, false);
        this.box(cx - 0.5, t + 1.6, cz - 0.95, cx + 0.5, t + 3.6, cz - 0.92, 0.5, VELVET_DARK, false);         // a panel on its back
        this.sell0(v(cx, t + 2.6, cz - 0.98), 0.22, GOLD);
        this.box(cx - 0.58, t + 1.05, cz - 0.56, cx + 0.58, t + 4.3, cz - 0.5, 0.5, VELVET, false);             // its velvet
        this.archSlab(cx, t + 4.3, cz - 0.56, cz - 0.5, 0.58, VELVET);
        for (int j = 0; j < 4; j++) {                                                                            // (buttoned)
            for (int k = -1; k <= 1; k++) {
                this.sell0(v(cx + k * 0.32 + (j % 2) * 0.16 - 0.08, t + 1.55 + j * 0.75, cz - 0.48), 0.045, GOLD);
            }
        }
        for (int side = -1; side <= 1; side += 2) {                                                              // the wings
            V a = v(cx + side * 0.8, t + 1.6, cz - 0.7), dir = v(side * 0.42, 0, 0.9).norm();
            V c = a.add(dir.mul(0.42)).add(v(0, 1.2, 0));
            this.obox(c, dir, Y, dir.cross(Y), 0.42, 1.2, 0.08, 0.5, VELVET, false, false);
            this.obox(c.add(dir.cross(Y).mul(-side * 0.1)), dir, Y, dir.cross(Y), 0.44, 1.22, 0.03, 0.5, GOLD, false, false);
        }
        this.sell0(v(cx, t + 5.25, cz - 0.71), 0.24, GOLD);
        for (double sx : new double[]{-0.82, 0.82}) {
            this.cylinder(v(cx + sx, t, cz - 0.71), v(cx + sx, t + 4.95, cz - 0.71), 0.11, 0.11, 10, 1.0, GOLD, false, false, true);
            this.sell0(v(cx + sx, t + 5.08, cz - 0.71), 0.17, GOLD);
        }
        // the canopy over it and the red hanging behind
        double px0 = CHAIR_X - 2.3, px1 = CHAIR_X + 2.3, pz0 = -59.6, pz1 = -54.4, top = t + 9.4;
        for (double[] post : new double[][]{{px0, pz0}, {px1, pz0}, {px0, pz1}, {px1, pz1}}) {
            this.cylinder(v(post[0], t, post[1]), v(post[0], top, post[1]), 0.17, 0.17, 12, 1.5, GOLDWOOD, false, false, true);
            this.sell0(v(post[0], top + 0.55, post[1]), 0.24, GOLD);
        }
        this.box(px0 - 0.35, top, pz0 - 0.35, px1 + 0.35, top + 0.4, pz1 + 0.35, 1.0, DAMASK, true);
        this.box(px0 - 0.4, top - 0.65, pz1 + 0.3, px1 + 0.4, top, pz1 + 0.38, 0.5, DAMASK, false);              // the valance
        this.box(px0 - 0.4, top - 0.85, pz1 + 0.3, px1 + 0.4, top - 0.65, pz1 + 0.4, 0.5, GOLD, false);
        for (double sx : new double[]{px0 - 0.38, px1 + 0.3}) {
            this.box(sx, top - 0.65, pz0 - 0.35, sx + 0.08, top, pz1 + 0.35, 0.5, DAMASK, false);
        }
        this.box(px0 + 0.2, t, -59.9, px1 - 0.2, top, -59.72, 1.0, DAMASK, false);
        for (int k = 0; k < 5; k++) {                                                                             // (its pattern)
            double x = px0 + 0.75 + k * 0.85;
            for (int j = 0; j < 5; j++) {
                this.sobox0(v(x, t + 1.6 + j * 1.5, -59.7), 0.18, GOLD);
            }
        }
        // the stand to his right, where the jack-in-the-box sits (JackBoxEntity)
        double sx = STAND_X, sz = STAND_Z;
        this.cylinder(v(sx, t, sz), v(sx, t + 0.12, sz), 0.4, 0.4, 16, 0.5, GOLD, true, true, false);
        this.cylinder(v(sx, t + 0.12, sz), v(sx, t + 1.25, sz), 0.08, 0.08, 10, 1.0, GOLD, false, false, true);
        this.cylinder(v(sx, t + 1.25, sz), v(sx, t + 1.32, sz), 0.42, 0.42, 16, 0.5, GOLD, true, true, false);
    }

    private static final double[] DARKWOOD = {0.3, 0.17, 0.09}, VELVET_DARK = {0.4, 0.05, 0.06};

    // A slab shaped like a half disc standing upright (an arch's top), round (cx, cy), from z0 to z1, radius r.
    private void archSlab(double cx, double cy, double z0, double z1, double r, double[] tint) {
        int seg = 16;
        for (int q = 0; q < seg; q++) {
            double a0 = Math.PI * q / seg, a1 = Math.PI * (q + 1) / seg;
            V p0 = v(cx + Math.cos(a0) * r, cy + Math.sin(a0) * r, 0), p1 = v(cx + Math.cos(a1) * r, cy + Math.sin(a1) * r, 0);
            V c = v(cx, cy, 0);
            for (double z : new double[]{z0, z1}) {
                V n = z == z0 ? Z.mul(-1) : Z;
                V cc = v(c.x, c.y, z), q0 = v(p0.x, p0.y, z), q1 = v(p1.x, p1.y, z);
                this.quad(new V[]{cc, q0, q1, q1}, new V[]{n, n, n, n}, null, tint);
            }
            V n0 = v(Math.cos(a0), Math.sin(a0), 0), n1 = v(Math.cos(a1), Math.sin(a1), 0);
            this.quad(new V[]{v(p0.x, p0.y, z0), v(p1.x, p1.y, z0), v(p1.x, p1.y, z1), v(p0.x, p0.y, z1)}, new V[]{n0, n1, n1, n0}, null, tint);
        }
    }

    // One step of the dais: x0..x1, z0..z1, from y0 up to y1, its corners rounded and its back trimmed to the platform's
    // round edge (so nothing hangs out over the drop), its top and sides.
    private void daisTier(double x0, double z0, double x1, double z1, double y0, double y1, double[] tint) {
        double cr = 0.6, edge = PLAZA_R - 0.08;
        List<V> outline = new ArrayList<>();
        double[][] arcs = {{x1 - cr, z1 - cr, 0.5 * Math.PI}, {x1 - cr, z0 + cr, 0}, {x0 + cr, z0 + cr, -0.5 * Math.PI}, {x0 + cr, z1 - cr, Math.PI}};
        for (int c = 0; c < 4; c++) {
            for (int k = 0; k <= 6; k++) {
                double a = arcs[c][2] - (k / 6.0) * (Math.PI / 2);
                outline.add(v(arcs[c][0] + Math.cos(a) * cr, 0, arcs[c][1] + Math.sin(a) * cr));
            }
        }
        for (int i = 0; i < outline.size(); i++) {
            V p = outline.get(i);
            double dx = p.x - PLAZA_X, dz = p.z - PLAZA_Z, d = Math.sqrt(dx * dx + dz * dz);
            if (d > edge) {
                outline.set(i, v(PLAZA_X + dx / d * edge, 0, PLAZA_Z + dz / d * edge));
            }
        }
        double mx = 0, mz = 0;
        for (V p : outline) {
            mx += p.x / outline.size();
            mz += p.z / outline.size();
        }
        V centre = v(mx, y1, mz);
        for (int i = 0; i < outline.size(); i++) {
            V a = outline.get(i), b = outline.get((i + 1) % outline.size());
            if (a.sub(b).len() < 1e-6) {
                continue;
            }
            V at = v(a.x, y1, a.z), bt = v(b.x, y1, b.z), ab = v(a.x, y0, a.z), bb = v(b.x, y0, b.z);
            this.quad(new V[]{centre, at, bt, bt}, new V[]{Y, Y, Y, Y}, null, tint);                          // its top
            V n = v(b.z - a.z, 0, -(b.x - a.x)).norm();
            if (n.x * (a.x - mx) + n.z * (a.z - mz) < 0) {
                n = n.mul(-1);
            }
            this.quad(new V[]{ab, bb, bt, at}, new V[]{n, n, n, n}, null, tint);                              // its side
        }
    }

    private void sell0(V c, double r, double[] t) {
        this.ellipsoid(c, X, Y, Z, r, r, r, t);
    }

    private void sobox0(V c, double h, double[] t) {
        V ax = v(1, 1, 0).norm(), ay = v(-1, 1, 0).norm();
        this.obox(c, ax, ay, Z, h, h, 0.03, 0.5, t, false, false);
    }

    // a stretch of the red runner on a flat at height y, a gold border along both sides
    private void rug(double x0, double z0, double x1, double z1, double y) {
        double za = Math.min(z0, z1), zb = Math.max(z0, z1);
        this.plane(v(x0, y + 0.05, za), v(x1 - x0, 0, 0), v(0, 0, zb - za), Y, 1.0, VELVET);
        this.plane(v(x0, y + 0.07, za), v(0.16, 0, 0), v(0, 0, zb - za), Y, 1.0, GOLD);
        this.plane(v(x1 - 0.16, y + 0.07, za), v(0.16, 0, 0), v(0, 0, zb - za), Y, 1.0, GOLD);
    }

    // ================================================================ the scene
    private void addGeometry() {
        // ---- the paths (bridges), the plaza and the two landings, and the lights set into the paths
        this.material = ASHLAR;
        this.bridge(false, ENTRY_Z0, ENTRY_Z1, ENTRY_X0, ENTRY_X1, STONE);
        DoubleFunction<double[]> plazaTop = r -> (r > 9.0 && r < 9.4) || (r > 4.0 && r < 4.3) ? INLAY : STONE;
        this.platform(PLAZA_X, PLAZA_Z, PLAZA_R, plazaTop, STONE);
        this.bridge(true, HELL_X0, HELL_X1, SIDE_Z0, SIDE_Z1, STONE);
        this.bridge(true, HEAVEN_X0, HEAVEN_X1, SIDE_Z0, SIDE_Z1, STONE);
        DoubleFunction<double[]> landingTop = r -> (r > 8.0 && r < 8.4) ? new double[]{0.78, 0.76, 0.72} : HEAVEN;
        this.platform(LANDING_X, LANDING_Z, LANDING_R, landingTop, HEAVEN);
        DoubleFunction<double[]> hellTop = r -> (r > 8.6 && r < 9.0) ? new double[]{0.25, 0.2, 0.19} : HELL;
        this.platform(HELL_LAND_X, HELL_LAND_Z, HELL_LAND_R, hellTop, HELL);
        this.material = STONE_MAT;
        this.material = LAMP_MAT;
        for (Lamp lamp : lamps()) {
            this.lamp(lamp);
        }
        this.material = STONE_MAT;


        // ---- the throne on its dais
        this.throne();

        // ---- the gatehouse, its arch the archway
        this.material = GATE_STONE_MAT;
        this.gatehouse();
        this.material = STONE_MAT;

        // ---- the doorway of light at the end of the long path
        double gx0 = GATE_X0, gx1 = GATE_X1, top = F + GATE_H, door = F + DOOR_H;
        this.material = GATE_STONE_MAT;
        this.box(gx0, F, GATE_Z0, gx1, top, DOOR_Z0, 1.0, HEAVEN, false);
        this.box(gx0, F, DOOR_Z1, gx1, top, GATE_Z1, 1.0, HEAVEN, false);
        this.box(gx0, door, DOOR_Z0, gx1, top, DOOR_Z1, 1.0, HEAVEN, false);
        for (int k = 1; k <= 3; k++) {
            double o = 0.7 * k, fx0 = gx1 + 0.45 * (k - 1), fx1 = gx1 + 0.45 * k;
            this.box(fx0, F, DOOR_Z0 - o, fx1, door + o, DOOR_Z0 - o + 0.7, 0.5, HEAVEN, false);
            this.box(fx0, F, DOOR_Z1 + o - 0.7, fx1, door + o, DOOR_Z1 + o, 0.5, HEAVEN, false);
            this.box(fx0, door + o - 0.7, DOOR_Z0 - o, fx1, door + o, DOOR_Z1 + o, 0.5, HEAVEN, true);
        }
        this.material = STONE_MAT;
        this.angels();

        // ---- the penny over the archway, the guardians and the Heroine dolls along the long path
        this.coin();
        for (double x : GUARDS) {
            this.guardianPair(x);
        }
        for (double x : HEROINES) {
            this.heroinePair(x);
        }
    }

    // ================================================================ lights
    // A light at p (or, when directional, from far off along -dir: p is then unused), a spotlight when dir is given.
    record Light(V p, double r, double g, double b, double intensity, double range, double max, V dir, double cosOuter, double cosInner,
                 double shadowMax, List<Occluder> near, boolean directional) {
    }

    private void point(V p, double[] c, double intensity, double range, double max, double shadowMax) {
        this.lights.add(new Light(p, c[0], c[1], c[2], intensity, range, max, null, 0, 0, shadowMax, this.near(p, shadowMax), false));
    }

    private void spot(V p, V target, double outerDeg, double innerDeg, double[] c, double intensity, double range, double max) {
        this.lights.add(new Light(p, c[0], c[1], c[2], intensity, range, max, target.sub(p).norm(),
                Math.cos(Math.toRadians(outerDeg)), Math.cos(Math.toRadians(innerDeg)), max, this.near(p, max), false));
    }

    private List<Occluder> near(V p, double pDistance) {
        List<Occluder> near = new ArrayList<>();
        for (Occluder o : this.occluders) {
            if (o.centre().sub(p).len() - o.radius() < pDistance) {
                near.add(o);
            }
        }
        return near;
    }

    private void addLights() {
        double[] cold = {0.72, 0.80, 1.0}, white = {0.92, 0.94, 1.0}, fire = {1.0, 0.2, 0.08}, warm = {1.0, 0.90, 0.70};
        double t = F + DAIS_H;
        this.spot(v(0.5, F + 22, 2.5), v(0.5, F, 1.0), 9, 4, cold, 2.2, 30, 60);
        // on the boy: from in front of him and above, under the canopy
        this.spot(v(CHAIR_X, t + 13, CHAIR_Z + 13), v(CHAIR_X, t + 1.6, CHAIR_Z), 9, 4, white, 2.4, 30, 50);
        this.point(v(-7, t + 10, -48), warm, 0.9, 10, 35, 35);
        this.spot(v(PLAZA_X, F + 44, PLAZA_Z), v(PLAZA_X, F, PLAZA_Z), 17, 6, new double[]{0.6, 0.65, 0.8}, 0.35, 60, 90);
        // the wall of fire: its light, all along it, just in front of it
        for (double s = -WALL_S + 12; s <= WALL_S - 12; s += 24) {
            double[] p = wallPoint(s), q = wallPoint(s + 0.5);
            double nx = q[1] - p[1], nz = -(q[0] - p[0]), nl = Math.sqrt(nx * nx + nz * nz);
            if (nx * (PLAZA_X - p[0]) + nz * (PLAZA_Z - p[1]) < 0) {
                nx = -nx;
                nz = -nz;
            }
            this.point(v(p[0] + nx / nl * 0.8, F + 14, p[1] + nz / nl * 0.8), fire, 1.6, 26, 120, 45);
        }
        // the gatehouse's face, lit from the landing
        this.point(v(22, F + 16, MID_Z), warm, 1.3, 20, 70, 70);
        this.point(v(24, F + 16, MID_Z - 16), warm, 0.7, 16, 50, 50);
        this.point(v(24, F + 16, MID_Z + 16), warm, 0.7, 16, 50, 50);
        // the hanging lamps: a warm pool round each
        for (Lamp lamp : lamps()) {
            this.point(v(lamp.x(), LAMP_Y - 0.1, lamp.z()), lamp.hell() ? new double[]{1.0, 0.6, 0.35} : new double[]{1.0, 0.88, 0.7}, 1.5, 4.5, 20, 20);
        }
        // the last guardians before the doorway, far from other light: a soft warm light either side, so their sides show
        for (int side = -1; side <= 1; side += 2) {
            Frame f = guardFrame(GUARDS[GUARDS.length - 1], side);
            this.point(f.p(-5.5, 12, 5), warm, 1.1, 22, 60, 0);
            this.point(f.p(5.5, 12, 5), warm, 1.1, 22, 60, 0);
        }
        // a light shining up at each guardian, from out in front of him and below the path, at an angle
        for (double x : GUARDS) {
            for (int side = -1; side <= 1; side += 2) {
                Frame f = guardFrame(x, side);
                V from = f.p(0, 4, 8.6), to = f.p(0, 11, 0.6);           // (from under the path's edge)
                this.spot(from, to, 36, 14, warm, 6.5, 55, 100);
            }
        }
        // the angels over the doorway, and the penny over the archway
        this.point(v(GATE_X1 + 11, F + 34, MID_Z), warm, 1.4, 16, 55, 55);
        this.point(v(COIN_X - 6, COIN_Y, MID_Z), new double[]{1.0, 0.7, 0.45}, 0.9, 6, 22, 0);
        this.point(v(GATE_X0 - 8, F + 5.5, MID_Z), warm, 6.0, 40, 500, 140);
        this.point(v(GATE_X0 + 1, F + 5.5, MID_Z), warm, 2.5, 7, 45, 45);
        this.point(v(GATE_X1 + 12, F + 14, MID_Z), warm, 0.7, 14, 50, 0);
        // the faintest cold light from high up behind the arrival spot, throwing long soft shadows
        this.lights.add(new Light(v(0, 0, 0), 0.55, 0.62, 0.80, 0.14, 1, 1, v(0.45, -0.75, -0.5).norm(), 0, 0, 160,
                new ArrayList<>(this.occluders), true));
    }

    // ================================================================ lighting every vertex
    private static final double EXPOSURE = 1.15, SATURATION = 0.6;

    private void light() {
        int count = this.rawLength / RAW;
        this.vertexCount = count;
        this.vertices = new float[count * FLOATS_PER_VERTEX];
        float[] r = this.raw;
        byte[] materials = new byte[count];
        for (int k = 0; k < count; k++) {
            materials[k] = (byte) r[k * RAW + 12];
        }
        for (int k = 0; k < count; k++) {
            if ((k & 4095) == 0) {
                progress = 0.3F + 0.65F * k / count;
            }
            int i = k * RAW, o = k * FLOATS_PER_VERTEX;
            V p = v(r[i], r[i + 1], r[i + 2]), n = v(r[i + 3], r[i + 4], r[i + 5]);
            double[] in = r[i + 11] > 0 ? null : this.incoming(p, n);
            this.vertices[o] = r[i];
            this.vertices[o + 1] = r[i + 1];
            this.vertices[o + 2] = r[i + 2];
            this.vertices[o + 3] = r[i + 6];
            this.vertices[o + 4] = r[i + 7];
            double fade = smooth(F - 170, F - 30, p.y) * (1 - smooth(F + 140, F + 230, p.y));   // (into the dark below and above)
            double[] col = new double[3];
            for (int c = 0; c < 3; c++) {
                col[c] = fade * (in == null ? r[i + 8 + c] : r[i + 8 + c] * (1 - Math.exp(-EXPOSURE * in[c])));
            }
            double lum = 0.3 * col[0] + 0.59 * col[1] + 0.11 * col[2], keep = in == null ? 0.8 : SATURATION;
            for (int c = 0; c < 3; c++) {
                this.vertices[o + 5 + c] = (float) (lum + (col[c] - lum) * keep);   // (the colour muted towards grey)
            }
        }
        this.raw = null;
        // the Heroines and the guardians: out of the scene (drawn in their own stone), the Heroines' heads in their own
        // units round their pivots
        float[] all = this.vertices;
        boolean[] head = new boolean[count];
        for (Piece g : this.guardianPieces) {                          // (the guardians: as they stand)
            g.count = g.end - g.start;
            g.vertices = java.util.Arrays.copyOfRange(all, g.start * FLOATS_PER_VERTEX, g.end * FLOATS_PER_VERTEX);
            for (int k = g.start; k < g.end; k++) {
                head[k] = true;
            }
        }
        for (Head h : this.heads) {
            h.bodyCount = h.bodyEnd - h.bodyStart;                     // (the rest of her: as she stands)
            h.bodyVertices = java.util.Arrays.copyOfRange(all, h.bodyStart * FLOATS_PER_VERTEX, h.bodyEnd * FLOATS_PER_VERTEX);
            for (int k = h.bodyStart; k < h.bodyEnd; k++) {
                head[k] = true;
            }
            h.vertexCount = h.end - h.start;
            h.vertices = new float[h.vertexCount * FLOATS_PER_VERTEX];
            double c = Math.cos(-h.yaw), sn = Math.sin(-h.yaw);
            for (int k = h.start; k < h.end; k++) {
                head[k] = true;
                int i = k * FLOATS_PER_VERTEX, o = (k - h.start) * FLOATS_PER_VERTEX;
                double dx = all[i] - h.pivot.x, dy = all[i + 1] - h.pivot.y, dz = all[i + 2] - h.pivot.z;
                h.vertices[o] = (float) ((dx * c + dz * sn) / h.scale);
                h.vertices[o + 1] = (float) (dy / h.scale);
                h.vertices[o + 2] = (float) ((-dx * sn + dz * c) / h.scale);
                System.arraycopy(all, i + 3, h.vertices, o + 3, FLOATS_PER_VERTEX - 3);
            }
        }
        int kept = 0;
        for (int k = 0; k < count; k++) {
            if (!head[k]) {
                System.arraycopy(all, k * FLOATS_PER_VERTEX, all, kept * FLOATS_PER_VERTEX, FLOATS_PER_VERTEX);
                materials[kept] = materials[k];
                kept++;
            }
        }
        this.vertexCount = kept;
        // grouped by when their stretch of the way lights up (see revealTime), so they can come on one after another,
        // and by what they're made of (each drawn with its texture)
        // (and by side: the heaven side, past the plaza on the long path's side, can crumble away on its own)
        java.util.Map<String, float[]> groups = new java.util.LinkedHashMap<>();
        java.util.Map<String, Integer> filled = new java.util.HashMap<>();
        java.util.Map<String, double[]> meta = new java.util.HashMap<>();             // (time, material, heaven)
        int per = 4 * FLOATS_PER_VERTEX;
        double heavenEdge = PLAZA_X - PLAZA_R - 1;
        for (int q = 0; q < kept / 4; q++) {
            int i = q * per;
            double cx = (all[i] + all[i + 2 * FLOATS_PER_VERTEX]) / 2, cz = (all[i + 2] + all[i + 2 * FLOATS_PER_VERTEX + 2]) / 2;
            double when = revealTime(cx, cz);
            int mat = materials[q * 4];
            boolean heaven = cx < heavenEdge;                      // (its lamps too: they fall last, as the light goes)
            String key = mat + "/" + heaven + "/" + when;
            float[] g = groups.get(key);
            int at = filled.getOrDefault(key, 0);
            if (g == null || at + per > g.length) {
                g = g == null ? new float[per * 1024] : java.util.Arrays.copyOf(g, g.length * 2);
                groups.put(key, g);
                meta.put(key, new double[]{when, mat, heaven ? 1 : 0});
            }
            System.arraycopy(all, i, g, at, per);
            filled.put(key, at + per);
        }
        for (var e : groups.entrySet()) {
            double[] m = meta.get(e.getKey());
            this.groupTimes.add(m[0]);
            this.groupMaterials.add((int) m[1]);
            this.groupHeaven.add(m[2] > 0);
            this.groupVertices.add(e.getValue());
            this.groupCounts.add(filled.get(e.getKey()) / FLOATS_PER_VERTEX);
        }
        this.vertices = null;
    }

    // ================================================================ the lights coming on
    // When someone arrives the first lamp (over where they stand) is already on; after REVEAL_DELAY the rest come on one
    // at a time, each with the stretch of the way round it, down the path to the boy (REVEAL_TO_BOY blocks a second),
    // then from him both ways at once, to the fire and to the light (REVEAL_PAST blocks a second). (Things off the paths
    // come on with the stretch they're beside.) Seconds after the start for the light at (x, z) to come on.
    static final double REVEAL_DELAY = 1.0, REVEAL_TO_BOY = 11, REVEAL_PAST = 22;
    final List<Double> groupTimes = new ArrayList<>();
    final List<Integer> groupMaterials = new ArrayList<>();
    final List<Boolean> groupHeaven = new ArrayList<>();          // (on the heaven side: crumbles with it)
    final List<float[]> groupVertices = new ArrayList<>();
    final List<Integer> groupCounts = new ArrayList<>();

    static double revealTime(double x, double z) {
        double d = alongTheWay(x, z), boy = ARRIVE.z - CHAIR_Z;
        double dq = Math.floor(d / LAMP_STEP + 0.5) * LAMP_STEP;
        if (dq <= 0) {
            return -1.0;                                    // (the first lamp: fully on, past its flicker, from the start)
        }
        double first = LAMP_STEP;
        return REVEAL_DELAY + (dq <= boy ? (dq - first) / REVEAL_TO_BOY : (boy - first) / REVEAL_TO_BOY + (dq - boy) / REVEAL_PAST);
    }

    private double[] incoming(V p, V n) {
        double amb = 0.03 + 0.02 * Math.max(0, n.y);
        double[] sum = {amb * 0.85, amb * 0.9, amb * 1.0};
        V from = p.add(n.mul(0.15));
        for (Light light : this.lights) {
            V l;
            double dist, att;
            if (light.directional()) {
                l = light.dir().mul(-1);
                dist = light.shadowMax();
                att = light.intensity();
            } else {
                V d = light.p().sub(p);
                dist = d.len();
                if (dist > light.max() || dist < 1e-6) {
                    continue;
                }
                l = d.mul(1 / dist);
                att = light.intensity() / (1 + (dist / light.range()) * (dist / light.range()));
                att *= 1 - smooth(light.max() * 0.75, light.max(), dist);
            }
            double ndl = (n.dot(l) + 0.1) / 1.1;
            if (ndl <= 0) {
                continue;
            }
            double cone = 1;
            if (light.dir() != null && !light.directional()) {
                cone = smooth(light.cosOuter(), light.cosInner(), -l.dot(light.dir()));
                if (cone <= 0) {
                    continue;
                }
            }
            double f = ndl * cone * att;
            if (f < 0.002) {
                continue;
            }
            if (this.underFloor(p, l)) {
                continue;
            }
            if (light.shadowMax() > 0 && dist <= light.shadowMax()) {
                f *= this.shadow(from, l, light.directional() ? dist : from.sub(light.p()).len(), light.near());
            }
            sum[0] += light.r() * f;
            sum[1] += light.g() * f;
            sum[2] += light.b() * f;
        }
        return sum;
    }

    // Below the floor, in the shadow of whatever walkway is between this point and the light above.
    private boolean underFloor(V p, V l) {
        if (l.y <= 0 || p.y >= F - 0.1) {
            return false;
        }
        double t = (F - p.y) / l.y;
        return walkable(p.x + l.x * t, p.z + l.z * t);
    }

    // How much of the light gets through (0 to 1), with soft edges: marching along the ray by the distance to the
    // nearest shape, remembering how close it came.
    private double shadow(V p, V l, double dist, List<Occluder> near) {
        List<Occluder> on = new ArrayList<>();
        for (Occluder o : near) {
            V c = o.centre().sub(p);
            double t = Math.max(0, Math.min(dist, c.dot(l)));
            if (c.sub(l.mul(t)).len() < o.radius()) {
                on.add(o);
            }
        }
        if (on.isEmpty()) {
            return 1;
        }
        double res = 1, t = 0.12;
        for (int step = 0; step < 200 && t < dist - 0.2; step++) {
            double x = p.x + l.x * t, y = p.y + l.y * t, z = p.z + l.z * t;
            double h = Double.MAX_VALUE;
            for (Occluder o : on) {
                h = Math.min(h, o.distance(x, y, z));
            }
            if (h < 0.002) {
                return 0;
            }
            res = Math.min(res, 9 * h / t);
            t += Math.max(0.04, Math.min(h, 6));
        }
        return smooth(0, 1, res);
    }

    private static double smooth(double e0, double e1, double x) {
        double t = Math.max(0, Math.min(1, (x - e0) / (e1 - e0)));
        return t * t * (3 - 2 * t);
    }

    // ================================================================ shapes as distance functions
    interface Distance {
        double at(double x, double y, double z);
    }

    record Occluder(V centre, double radius, Distance distanceFn) {
        double distance(double x, double y, double z) {
            return this.distanceFn.at(x, y, z);
        }

        static Occluder box(V c, V ax, V ay, V az, double hx, double hy, double hz) {
            return new Occluder(c, Math.sqrt(hx * hx + hy * hy + hz * hz), (x, y, z) -> {
                double dx = x - c.x, dy = y - c.y, dz = z - c.z;
                double qx = Math.abs(dx * ax.x + dy * ax.y + dz * ax.z) - hx;
                double qy = Math.abs(dx * ay.x + dy * ay.y + dz * ay.z) - hy;
                double qz = Math.abs(dx * az.x + dy * az.y + dz * az.z) - hz;
                double ox = Math.max(qx, 0), oy = Math.max(qy, 0), oz = Math.max(qz, 0);
                return Math.sqrt(ox * ox + oy * oy + oz * oz) + Math.min(Math.max(qx, Math.max(qy, qz)), 0);
            });
        }

        static Occluder cylinder(V a, V b, double r) {
            V ba = b.sub(a);
            double baba = ba.dot(ba);
            return new Occluder(a.add(b).mul(0.5), ba.len() / 2 + r, (x, y, z) -> {
                double pax = x - a.x, pay = y - a.y, paz = z - a.z;
                double paba = pax * ba.x + pay * ba.y + paz * ba.z;
                double cx = pax * baba - ba.x * paba, cy = pay * baba - ba.y * paba, cz = paz * baba - ba.z * paba;
                double px = Math.sqrt(cx * cx + cy * cy + cz * cz) - r * baba;
                double py = Math.abs(paba - baba * 0.5) - baba * 0.5;
                double x2 = px * px, y2 = py * py * baba;
                double d = Math.max(px, py) < 0 ? -Math.min(x2, y2) : ((px > 0 ? x2 : 0) + (py > 0 ? y2 : 0));
                return Math.signum(d) * Math.sqrt(Math.abs(d)) / baba;
            });
        }

        static Occluder ellipsoid(V c, V ax, V ay, V az, double rx, double ry, double rz) {
            double rmin = Math.min(rx, Math.min(ry, rz));
            return new Occluder(c, Math.max(rx, Math.max(ry, rz)), (x, y, z) -> {
                double dx = x - c.x, dy = y - c.y, dz = z - c.z;
                double qx = (dx * ax.x + dy * ax.y + dz * ax.z) / rx, qy = (dx * ay.x + dy * ay.y + dz * ay.z) / ry, qz = (dx * az.x + dy * az.y + dz * az.z) / rz;
                return (Math.sqrt(qx * qx + qy * qy + qz * qz) - 1) * rmin;
            });
        }

        static Occluder torus(V c, V n, double pR, double pr) {
            return new Occluder(c, pR + pr, (x, y, z) -> {
                double dx = x - c.x, dy = y - c.y, dz = z - c.z;
                double h = dx * n.x + dy * n.y + dz * n.z;
                double px = dx - n.x * h, py = dy - n.y * h, pz = dz - n.z * h;
                double q = Math.sqrt(px * px + py * py + pz * pz) - pR;
                return Math.sqrt(q * q + h * h) - pr;
            });
        }

        static Occluder arch(double x0, double x1, double yc, double zc, double ri, double ro) {
            double xm = (x0 + x1) / 2, hx = (x1 - x0) / 2, rm = (ri + ro) / 2, hr = (ro - ri) / 2;
            return new Occluder(v(xm, yc + rm / 2, zc), ro + hx, (x, y, z) -> {
                double rad = Math.sqrt((y - yc) * (y - yc) + (z - zc) * (z - zc));
                double qa = Math.max(Math.abs(rad - rm) - hr, yc - y);
                double qb = Math.abs(x - xm) - hx;
                double oa = Math.max(qa, 0), ob = Math.max(qb, 0);
                return Math.sqrt(oa * oa + ob * ob) + Math.min(Math.max(qa, qb), 0);
            });
        }
    }
}
