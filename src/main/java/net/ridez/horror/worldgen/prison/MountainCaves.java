package net.ridez.horror.worldgen.prison;

import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;
import net.ridez.horror.block.ModBlocks;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// The caves inside the Torture dimension's mountain (the same in every world): two great caverns hollowed out deep in
// the ring, each reached by a winding tunnel from the mountain's inner face (with a dead-end branch off it). In each
// cavern hang the asteroids: broken, cratered balls of dark rock, some floating in the cavern's air, some sunk into its
// walls and floor, and in them, and nowhere else, Deadrock Ore. Carved column by column as the island is made.
final class MountainCaves {
    private static final SimplexNoise NOISE = new SimplexNoise(new LegacyRandomSource(77_315L));

    // a cavern: its middle, its half-sizes (across, up, along), and which way it lies
    private record Cavern(double x, double y, double z, double rx, double ry, double rz) {
    }

    private record Asteroid(double x, double y, double z, double r) {
    }

    private record Point(double x, double y, double z, double r) {
    }

    private static final List<Cavern> CAVERNS = new ArrayList<>();
    private static final List<Asteroid> ASTEROIDS = new ArrayList<>();
    private static final Map<Long, List<Point>> TUNNELS = new HashMap<>();   // (by chunk, the tunnel points near it)

    static {
        RandomSource random = new LegacyRandomSource(9_9431L);
        // (angle round from the back in degrees, distance out, height of the middle above the basin)
        double[][] caverns = {{58, 218, 36}, {-128, 212, 30}};
        for (double[] c : caverns) {
            double a = Math.toRadians(c[0]), ux = Math.sin(a), uz = -Math.cos(a);
            double cx = ux * c[1], cz = uz * c[1], cy = PrisonIslandGenerator.GROUND + c[2];
            Cavern cavern = new Cavern(cx, cy, cz, 24, 13, 18);
            CAVERNS.add(cavern);
            for (int i = 0; i < 5; i++) {                                   // the asteroids, floating and sunk in
                double ax = cx + (random.nextDouble() - 0.5) * 34, az = cz + (random.nextDouble() - 0.5) * 26;
                double ay = cy + (random.nextDouble() - 0.6) * 18;
                ASTEROIDS.add(new Asteroid(ax, ay, az, 3.5 + random.nextDouble() * 3.5));
            }
            // the tunnel: from the inner face (where it's ~12 above the basin) winding up into the cavern
            double startR = 0;
            for (double r = 120; r < c[1]; r += 1) {
                if (PrisonIslandGenerator.groundTop((int) Math.round(ux * r), (int) Math.round(uz * r)) >= PrisonIslandGenerator.GROUND + 12) {
                    startR = r;
                    break;
                }
            }
            double sx = ux * startR, sz = uz * startR;
            double sy = PrisonIslandGenerator.groundTop((int) Math.round(sx), (int) Math.round(sz)) + 1;
            List<Point> path = tunnel(sx, sy, sz, cx, cy - 8, cz, random, 3.2);
            path.forEach(MountainCaves::index);
            // a dead-end branch off it, partway along
            Point from = path.get(path.size() / 2);
            double side = random.nextBoolean() ? 1 : -1;
            tunnel(from.x, from.y, from.z, from.x - uz * side * 28, from.y + 6, from.z + ux * side * 28, random, 2.6).forEach(MountainCaves::index);
        }
    }

    // A winding tunnel from one point to another, as a string of points a block apart, each with its radius.
    private static List<Point> tunnel(double pX0, double pY0, double pZ0, double pX1, double pY1, double pZ1, RandomSource pRandom, double pRadius) {
        List<Point> points = new ArrayList<>();
        double length = Math.sqrt((pX1 - pX0) * (pX1 - pX0) + (pZ1 - pZ0) * (pZ1 - pZ0) + (pY1 - pY0) * (pY1 - pY0));
        double phase = pRandom.nextDouble() * 10;
        int steps = (int) length;
        for (int i = 0; i <= steps; i++) {
            double t = (double) i / steps;
            double wiggle = Math.sin(t * Math.PI) * 9;                     // (winding, back to the line at both ends)
            double px = -(pZ1 - pZ0) / length, pz = (pX1 - pX0) / length;
            double w = wiggle * NOISE.getValue(t * 3 + phase, phase);
            points.add(new Point(Mth.lerp(t, pX0, pX1) + px * w, Mth.lerp(t, pY0, pY1) + 2 * NOISE.getValue(t * 4, phase + 5),
                    Mth.lerp(t, pZ0, pZ1) + pz * w, pRadius + 0.6 * NOISE.getValue(t * 6, phase + 9)));
        }
        return points;
    }

    private static void index(Point pPoint) {
        double r = Math.abs(pPoint.r) + 1;
        for (int cx = (int) Math.floor((pPoint.x - r)) >> 4; cx <= (int) Math.floor((pPoint.x + r)) >> 4; cx++) {
            for (int cz = (int) Math.floor((pPoint.z - r)) >> 4; cz <= (int) Math.floor((pPoint.z + r)) >> 4; cz++) {
                TUNNELS.computeIfAbsent(((long) cx << 32) ^ (cz & 0xFFFFFFFFL), k -> new ArrayList<>()).add(pPoint);
            }
        }
    }

    private static int hash(int pX, int pY, int pZ) {
        int h = pX * 73856093 ^ pY * 19349663 ^ pZ * 83492791;
        h = (h ^ (h >>> 13)) * 1274126177;
        return (h ^ (h >>> 16)) & 0x7FFFFFFF;
    }

    // Carve the caves through one column (whose ground top is pTop): the caverns hollowed out (always under a roof of
    // rock), the tunnels (open to the sky where there'd be too little rock over them, as at the mouth, so they're never
    // blocked), then the asteroids put in.
    static void carve(BlockState[] pColumn, int pX, int pZ, int pTop) {
        // the caverns
        for (Cavern c : CAVERNS) {
            double dx = (pX - c.x) / c.rx, dz = (pZ - c.z) / c.rz;
            double flat = dx * dx + dz * dz;
            if (flat >= 1.3) continue;
            for (int y = (int) (c.y - c.ry - 3); y <= (int) (c.y + c.ry + 3); y++) {
                double dy = (y - c.y) / c.ry;
                double wobble = 0.22 * NOISE.getValue(pX / 9.0, y / 9.0, pZ / 9.0);
                if (flat + dy * dy < 1 + wobble && y < pTop - 6) {
                    pColumn[y] = null;
                }
            }
        }
        // the tunnels
        List<Point> near = TUNNELS.get(((long) (pX >> 4) << 32) ^ ((pZ >> 4) & 0xFFFFFFFFL));
        if (near != null) {
            for (Point p : near) {
                double r = Math.abs(p.r), dx = pX - p.x, dz = pZ - p.z;
                double flat = dx * dx + dz * dz;
                if (flat > r * r) continue;
                double half = Math.sqrt(r * r - flat);
                int low = (int) Math.floor(p.y - half * 0.8), high = (int) Math.ceil(p.y + half);
                if (high >= pTop - 3) {
                    high = Math.max(high, pTop + 1);                        // (too little rock over it: open to the sky)
                }
                for (int y = Math.max(1, low); y <= high && y < pColumn.length; y++) {
                    pColumn[y] = null;
                }
            }
        }
        // the asteroids: a broken, cratered ball of dark rock, Deadrock Ore scattered through it (only blocks in the
    // horrormod:meteorite tag, which nothing else on the island is made of: the Meteorite Pickaxe mines them)
        for (Asteroid a : ASTEROIDS) {
            double dx = pX - a.x, dz = pZ - a.z;
            if (dx * dx + dz * dz > (a.r + 2) * (a.r + 2)) continue;
            for (int y = (int) (a.y - a.r - 2); y <= (int) (a.y + a.r + 2); y++) {
                double dy = y - a.y, d = Math.sqrt(dx * dx + dy * dy + dz * dz);
                double edge = a.r + 1.3 * NOISE.getValue(pX / 3.0, y / 3.0, pZ / 3.0);
                boolean crater = NOISE.getValue(pX / 5.0 + 40, y / 5.0, pZ / 5.0) > 0.45 && d > a.r * 0.55;
                boolean crack = Math.abs(NOISE.getValue(pX / 6.0, y / 6.0 + 20, pZ / 6.0)) < 0.06;
                if (d < edge && !crater && !crack && y > 0 && y < pTop - 3) {
                    int h = hash(pX, y, pZ) % 100;
                    pColumn[y] = h < 14 ? ModBlocks.deadrock_ore.get().defaultBlockState()
                            : h < 52 ? Blocks.SMOOTH_BASALT.defaultBlockState() : h < 80 ? Blocks.BLACKSTONE.defaultBlockState() : Blocks.BASALT.defaultBlockState();
                }
            }
        }
    }


    private MountainCaves() {
    }
}
