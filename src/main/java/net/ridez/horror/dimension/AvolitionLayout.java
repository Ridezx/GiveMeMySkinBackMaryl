package net.ridez.horror.dimension;

import net.minecraft.world.phys.Vec3;

// Where everything in Avolition is, shared by the server (Avolition.build: the invisible ground and walls you stand on
// and bump into, the fire, the light) and the client (AvolitionScene: the stone you see). Nothing seen there is a
// block: the stone is drawn by the client from these same numbers, so the two always line up.
//
// Seen from the arrival spot (facing north, -z): a path leads to a round plaza, the child on his throne on a stepped
// dais at its far side. To the right of the throne (east, +x) a short path runs to the grand archway (the middle arch of
// a great aqueduct standing in a wall of fire); to the left (west, -x) a very long path runs to a doorway of light.
// Everything floats in black.
public final class AvolitionLayout {
    public static final int FLOOR = 64;                         // the walking surface's height
    public static final double MID_Z = -49.5;                   // the side paths' centre line
    public static final Vec3 ARRIVE = new Vec3(0.5, FLOOR, 1.5);
    public static final float ARRIVE_YAW = 180.0F;              // facing north, up the path

    // the path from the arrival spot to the plaza
    public static final double ENTRY_X0 = -2, ENTRY_X1 = 3, ENTRY_Z0 = -41, ENTRY_Z1 = 4;
    // the plaza
    public static final double PLAZA_X = 0.5, PLAZA_Z = -49.5, PLAZA_R = 10.5;
    // the dais at the plaza's head: four steps of half a block (DAIS: x0, z0, x1, z1 of each, lowest first), the throne
    // on top facing south (towards whoever comes up the path): its seat's middle and height above the dais
    public static final double[][] DAIS = {{-5, -60, 6, -50}, {-4, -60, 5, -51}, {-3, -60, 4, -52}, {-2, -60, 3, -53}};
    public static final double DAIS_H = 2.0;
    public static final double CHAIR_X = 0.5, CHAIR_Z = -56.5, SEAT_H = 1.0;
    public static final double CHILD_Y = FLOOR + DAIS_H + SEAT_H - 0.25;   // where the child is put: sitting on the seat
    // the stand beside the throne, to his right, where the jack-in-the-box sits (on its top)
    public static final double STAND_X = CHAIR_X + 1.75, STAND_Z = CHAIR_Z + 0.2, STAND_TOP = FLOOR + DAIS_H + 1.32;

    // the two side paths (both 5 wide, on MID_Z)
    public static final double SIDE_Z0 = -52, SIDE_Z1 = -47;
    public static final double HELL_X0 = 9, HELL_X1 = 20;       // the short way: to the archway's landing
    public static final double HEAVEN_X0 = -180, HEAVEN_X1 = -8; // the long way: to the landing

    // the archway's landing (round), before the aqueduct whose middle arch is the way through
    public static final double HELL_LAND_X = 26, HELL_LAND_Z = MID_Z, HELL_LAND_R = 8;
    // the archway: the arch through the gatehouse (x0..x1 deep), the gatehouse's walls either side of the opening
    // (PIER_W wide, before its towers), the height its arch springs from and its radius, the opening's plane (PORTAL_X)
    public static final double ARCH_X0 = 33, ARCH_X1 = 39, PORTAL_X = 36;
    public static final double OPEN_Z0 = MID_Z - 6, OPEN_Z1 = MID_Z + 6, PIER_W = 4;
    public static final double ARCH_SPRING = FLOOR + 12, ARCH_RI = 6;

    // the landing at the end of the long path, and the doorway of light at its far side
    public static final double LANDING_X = -188.5, LANDING_Z = -49.5, LANDING_R = 9.5;
    public static final double GATE_X0 = -198, GATE_X1 = -196, GATE_Z0 = -62, GATE_Z1 = -37, GATE_H = 18;
    public static final double DOOR_Z0 = -53, DOOR_Z1 = -46, DOOR_H = 11;

    private AvolitionLayout() {
    }

    // Can you stand at (x, z) on the floor? (The paths, the plaza and its dais, the two landings, and under the
    // archway up to its opening.)
    public static boolean walkable(double pX, double pZ) {
        return onPath(pX, pZ) || onDisc(pX, pZ, PLAZA_X, PLAZA_Z, PLAZA_R) || onDisc(pX, pZ, LANDING_X, LANDING_Z, LANDING_R)
                || onDisc(pX, pZ, HELL_LAND_X, HELL_LAND_Z, HELL_LAND_R) || daisHeight(pX, pZ) > 0
                || pX >= HELL_LAND_X && pX <= ARCH_X1 && pZ >= OPEN_Z0 && pZ <= OPEN_Z1;
    }

    // How high the dais is at (x, z) above the floor (0 off it). Its steps' backs follow the plaza's round edge.
    public static double daisHeight(double pX, double pZ) {
        if (!onDisc(pX, pZ, PLAZA_X, PLAZA_Z, PLAZA_R)) {
            return 0;
        }
        double h = 0;
        for (int i = 0; i < DAIS.length; i++) {
            double[] d = DAIS[i];
            if (pX >= d[0] && pX <= d[2] && pZ >= d[1] && pZ <= d[3]) {
                h = DAIS_H * (i + 1) / DAIS.length;
            }
        }
        return h;
    }

    // On one of the three paths (not the plaza, landing or field).
    public static boolean onPath(double pX, double pZ) {
        boolean entry = pX >= ENTRY_X0 && pX <= ENTRY_X1 && pZ >= ENTRY_Z0 && pZ <= ENTRY_Z1;
        boolean side = pZ >= SIDE_Z0 && pZ <= SIDE_Z1 && (pX >= HELL_X0 && pX <= HELL_X1 || pX >= HEAVEN_X0 && pX <= HEAVEN_X1);
        return entry || side;
    }

    public static boolean onDisc(double pX, double pZ, double pCx, double pCz, double pR) {
        double dx = pX - pCx, dz = pZ - pCz;
        return dx * dx + dz * dz <= pR * pR;
    }

    // The two piers of the archway, as boxes (x0, z0, x1, z1), standing from FLOOR to ARCH_SPRING.
    public static double[][] piers() {
        return new double[][]{
                {ARCH_X0, OPEN_Z0 - PIER_W, ARCH_X1, OPEN_Z0},
                {ARCH_X0, OPEN_Z1, ARCH_X1, OPEN_Z1 + PIER_W}};
    }

    // A lamp hanging over a path's middle on a chain from the dark above: where it is, which way the path runs, and
    // whether it's on the way to the fire.
    public record Lamp(double x, double z, boolean alongX, boolean hell) {
    }

    public static final double LAMP_Y = FLOOR + 8, LAMP_STEP = 14;

    // The lamps over the three paths, every LAMP_STEP blocks, from the arrival spot on.
    public static java.util.List<Lamp> lamps() {
        java.util.List<Lamp> lamps = new java.util.ArrayList<>();
        double cx = (ENTRY_X0 + ENTRY_X1) / 2;
        for (double z = ARRIVE.z - 4; z > PLAZA_Z + PLAZA_R; z -= LAMP_STEP) {
            lamps.add(new Lamp(cx, z, false, false));
        }
        for (double x = PLAZA_X + PLAZA_R + 3; x < HELL_LAND_X - HELL_LAND_R + 2; x += LAMP_STEP) {
            lamps.add(new Lamp(x, MID_Z, true, true));
        }
        for (double x = PLAZA_X - PLAZA_R - 3; x > LANDING_X + LANDING_R; x -= LAMP_STEP) {
            lamps.add(new Lamp(x, MID_Z, true, false));
        }
        return lamps;
    }

    // How far along the way from the arrival spot (x, z) is, for the lights coming on one after another when someone
    // arrives: down the path to the boy (only the path and a block either side of it), then from him both ways at
    // once, to the fire and to the light, and everything round them.
    public static double alongTheWay(double pX, double pZ) {
        double boy = ARRIVE.z - CHAIR_Z;
        double pathHalf = (ENTRY_X1 - ENTRY_X0) / 2 + 1;           // (the path and a block either side of it)
        if (pZ > PLAZA_Z + PLAZA_R - 1 && Math.abs(pX - PLAZA_X) <= pathHalf) {
            return Math.max(0, ARRIVE.z - pZ);
        }
        double dx = pX - PLAZA_X, dz = pZ - PLAZA_Z;
        if (dx * dx + dz * dz < (PLAZA_R + 2) * (PLAZA_R + 2)) {
            return boy;
        }
        return boy + Math.max(0, Math.abs(dx) - PLAZA_R);           // (everything else: once the light's past the boy)
    }
}
