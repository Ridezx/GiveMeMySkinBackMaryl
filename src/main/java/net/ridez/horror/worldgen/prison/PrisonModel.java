package net.ridez.horror.worldgen.prison;

import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.ridez.horror.block.ModBlocks;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// The prison in the Torture dimension, built once per world seed as a block model that PrisonIslandGenerator copies
// into each chunk as it's made. A Victorian radial prison:
// - The hub: an eight-sided rotunda, three storeys open round a central void, a white column in the middle with the
//   officers' desk round it, galleries ringing each upper storey, a glazed lantern in its pyramid roof.
// - Three wings off it (north, east, west; which kind goes where, and how long, comes from the seed):
//   - a tiered cell hall: three or four storeys of cells along both sides, each upper storey a gallery with a railing,
//     bridges across the void, stairs up from storey to storey, a skylight down the length of the roof and a great
//     arched barred window at the end;
//   - a pod: a modern two-storey block, cells round a big dayroom (steel tables with stools, a white column, two
//     red stairs up to the gallery), orange doors;
//   - a vaulted corridor: one storey, a wide barrel-vaulted passage lined with cells, skylights in the vault, lamps
//     hanging on chains, a barred gate near its end.
//   A tiered hall or a vaulted corridor may have a branch off one side near its end (another, shorter, at right
//   angles), so the prison isn't one shape.
// - The front block, south: the way in, a tall entrance hall with a runner down it to the hub, a canteen on one side
//   and a visiting room on the other.
// - The cells vary (from the seed, one by one): a bunk and toilet, bunk beds, a desk and stool, a padded cell, an
//   unlocked one left open; barred fronts in some halls, solid fronts with a door and a slit window in others.
// - Outside: grey stone with buff sandstone round the windows and along each storey, barred windows, grey pitched
//   and hipped roofs; the gatehouse on the fence (two dark brick towers and an arch) is built here too.
public final class PrisonModel {
    public static final int G = PrisonIslandGenerator.GROUND;          // the ground the prison stands on
    public static final int MIN_X = -88, MAX_X = 88, MIN_Z = -88, MAX_Z = 118, MIN_Y = G - 1, MAX_Y = G + 36;
    private static final int SX = MAX_X - MIN_X + 1, SZ = MAX_Z - MIN_Z + 1, SY = MAX_Y - MIN_Y + 1;
    // the hub's radius (its eight sides: the four facing the wings exactly a wing's width, HUB_CUT cutting the corners);
    // where the links from the hub end and the front block begins, and the front block's south face
    public static final int HUB = 14, HUB_CUT = 24, LINK_END = HUB + 4, FRONT_END = LINK_END + 28;
    // every building's walls stop at the same eave (three storeys up), and the roofs all start from it
    public static final int EAVE = G + 14;
    private static final Map<Long, PrisonModel> CACHE = new ConcurrentHashMap<>();

    private final short[] data = new short[SX * SY * SZ];              // 0: untouched, else palette index
    private final List<BlockState> palette = new ArrayList<>();
    private final Map<BlockState, Short> ids = new HashMap<>();
    private final RandomSource random;

    public static PrisonModel forSeed(long pSeed) {
        return CACHE.computeIfAbsent(pSeed, PrisonModel::new);
    }

    public static boolean inBounds(int pX, int pZ) {
        return pX >= MIN_X && pX <= MAX_X && pZ >= MIN_Z && pZ <= MAX_Z;
    }

    // What the model puts at a spot: null if it leaves it alone, else the block (air included).
    public BlockState get(int pX, int pY, int pZ) {
        if (!inBounds(pX, pZ) || pY < MIN_Y || pY > MAX_Y) {
            return null;
        }
        int id = this.data[index(pX, pY, pZ)];
        return id == 0 ? null : this.palette.get(id - 1);
    }

    private static int index(int pX, int pY, int pZ) {
        return ((pY - MIN_Y) * SZ + (pZ - MIN_Z)) * SX + (pX - MIN_X);
    }

    void set(int pX, int pY, int pZ, BlockState pState) {
        if (!inBounds(pX, pZ) || pY < MIN_Y || pY > MAX_Y) {
            return;
        }
        BlockState state = pState == null ? Blocks.AIR.defaultBlockState() : pState;
        Short id = this.ids.get(state);
        if (id == null) {
            this.palette.add(state);
            id = (short) this.palette.size();
            this.ids.put(state, id);
        }
        this.data[index(pX, pY, pZ)] = id;
    }

    static int hash(int pX, int pY, int pZ) {
        int h = pX * 374761393 + pY * 668265263 + pZ * 2147483647;
        h = (h ^ (h >>> 13)) * 1274126177;
        return (h ^ (h >>> 16)) & 0x7FFFFFFF;
    }

    // ---------------------------------------------------------------- materials
    private static BlockState b(net.minecraft.world.level.block.Block pBlock) {
        return pBlock.defaultBlockState();
    }

    private static final BlockState AIR = null;

    static BlockState stone(int pX, int pY, int pZ) {               // the outside walls: grey stone, mixed
        return hash(pX, pY, pZ) % 10 < 7 ? b(Blocks.STONE_BRICKS) : b(Blocks.TUFF_BRICKS);
    }

    private static final BlockState BUFF = b(Blocks.SMOOTH_SANDSTONE), PLINTH = b(Blocks.POLISHED_ANDESITE);
    private static final BlockState PLASTER = b(Blocks.CALCITE), DADO = b(Blocks.POLISHED_ANDESITE);
    private static final BlockState SLAB_FLOOR = b(Blocks.SMOOTH_STONE), GALLERY = b(Blocks.POLISHED_ANDESITE);
    private static final BlockState ATTIC = b(Blocks.STONE), GLASS = b(Blocks.GLASS);
    private static final BlockState LIGHT = b(Blocks.SEA_LANTERN), CEILING = b(Blocks.WHITE_CONCRETE);

    private static BlockState stairs(net.minecraft.world.level.block.Block pBlock, Direction pFacing, boolean pTop) {
        return pBlock.defaultBlockState().setValue(StairBlock.FACING, pFacing).setValue(StairBlock.HALF, pTop ? Half.TOP : Half.BOTTOM);
    }

    private static BlockState slab(net.minecraft.world.level.block.Block pBlock, boolean pTop) {
        return pBlock.defaultBlockState().setValue(SlabBlock.TYPE, pTop ? SlabType.TOP : SlabType.BOTTOM);
    }

    // A railing piece (iron bars or a fence) running along the local v axis (north-south) or u axis (east-west).
    private static BlockState rail(net.minecraft.world.level.block.Block pBlock, boolean pAlongV) {
        return pBlock.defaultBlockState().setValue(CrossCollisionBlock.NORTH, pAlongV).setValue(CrossCollisionBlock.SOUTH, pAlongV)
                .setValue(CrossCollisionBlock.EAST, !pAlongV).setValue(CrossCollisionBlock.WEST, !pAlongV);
    }

    private static BlockState hanging() {
        return Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
    }

    // ---------------------------------------------------------------- local frames
    // Wings are drawn in their own frame: v runs outward from the hub, u across (+u to the right looking outward).
    // Blocks are given as if outward were south (so +v is SOUTH and +u is WEST) and turned to fit.
    private final class Frame {
        final int ox, oz, fx, fz, rx, rz;
        final Rotation rotation;

        Frame(int pOx, int pOz, Direction pOut) {
            this.ox = pOx;
            this.oz = pOz;
            this.fx = pOut.getStepX();
            this.fz = pOut.getStepZ();
            this.rx = -this.fz;
            this.rz = this.fx;
            this.rotation = switch (pOut) {
                case WEST -> Rotation.CLOCKWISE_90;
                case NORTH -> Rotation.CLOCKWISE_180;
                case EAST -> Rotation.COUNTERCLOCKWISE_90;
                default -> Rotation.NONE;
            };
        }

        int x(int pU, int pV) {
            return this.ox + this.fx * pV + this.rx * pU;
        }

        int z(int pU, int pV) {
            return this.oz + this.fz * pV + this.rz * pU;
        }

        void set(int pU, int pY, int pV, BlockState pState) {
            PrisonModel.this.set(this.x(pU, pV), pY, this.z(pU, pV), pState == null ? null : pState.rotate(this.rotation));
        }

        BlockState stone(int pU, int pY, int pV) {
            return PrisonModel.stone(this.x(pU, pV), pY, this.z(pU, pV));
        }

        int hash(int pU, int pY, int pV) {
            return PrisonModel.hash(this.x(pU, pV), pY, this.z(pU, pV));
        }

        // A frame branching off this one at (u, v), going out along +u (pRight) or -u.
        Frame branch(int pU, int pV, boolean pRight) {
            Direction out = Direction.fromDelta(this.rx * (pRight ? 1 : -1), 0, this.rz * (pRight ? 1 : -1));
            return new Frame(this.x(pU, pV), this.z(pU, pV), out);
        }

        void clear(int pU0, int pU1, int pV0, int pV1, int pY0, int pY1) {
            for (int v = pV0; v <= pV1; v++) {
                for (int u = pU0; u <= pU1; u++) {
                    for (int y = pY0; y <= pY1; y++) {
                        this.set(u, y, v, AIR);
                    }
                }
            }
        }
    }

    // ---------------------------------------------------------------- building
    enum Wing {
        TIERED, POD, VAULTED
    }

    private PrisonModel(long pSeed) {
        this.random = new LegacyRandomSource(pSeed ^ 0x5A4D_A11C_A7A2L);
        this.hub();
        List<Wing> kinds = new ArrayList<>(List.of(Wing.TIERED, Wing.POD, Wing.VAULTED));
        java.util.Collections.shuffle(kinds, new java.util.Random(this.random.nextLong()));
        Direction[] sides = {Direction.NORTH, Direction.EAST, Direction.WEST};
        for (int i = 0; i < sides.length; i++) {
            Frame frame = new Frame(0, 0, sides[i]);
            Wing kind = kinds.get(i);
            int length = 40 + 4 * this.random.nextInt(4);
            switch (kind) {
                case TIERED -> this.tiered(frame, HUB, length, 3, this.random.nextInt(3), true);
                case POD -> {
                    this.link(frame);
                    this.pod(frame, LINK_END);
                }
                case VAULTED -> this.vaulted(frame, HUB, length, true);
            }
            if (kind != Wing.POD && this.random.nextInt(3) != 0) {
                int end = HUB + length;
                Frame branch = frame.branch(0, end - 11, this.random.nextBoolean());
                int branchLength = 16 + 4 * this.random.nextInt(2);
                int start = kind == Wing.TIERED ? 6 : 4;                       // (from the parent's line of cell fronts)
                if (this.random.nextBoolean()) {
                    this.tiered(branch, start, branchLength, 3, this.random.nextInt(3), false);
                } else {
                    this.vaulted(branch, start, branchLength + 4, false);
                }
            }
        }
        Frame front = new Frame(0, 0, Direction.SOUTH);
        this.link(front);
        this.front(front);
        PrisonYard.build(this, this.random);
        this.resolveRoofs();
        this.gatehouse();
    }

    // ---------------------------------------------------------------- the outside wall
    // One column of outside wall from the ground to pTop: grey stone on a plinth, a buff band at each storey and a
    // buff cornice. pWindow: a barred window two high above each of these floor heights (with buff sill and head),
    // pAlongV: which way the wall runs.
    private void wall(Frame pF, int pU, int pV, int pTop, boolean pAlongV, int[] pWindowFloors, boolean pJamb) {
        for (int y = G; y <= pTop; y++) {
            BlockState s = y <= G + 1 ? PLINTH : y == pTop ? BUFF : pF.stone(pU, y, pV);
            if (y > G + 1 && y < pTop && (y - G) % 4 == 0) {
                s = BUFF;                                               // the band at each storey
            }
            pF.set(pU, y, pV, s);
        }
        if (pWindowFloors == null) {
            return;
        }
        for (int floor : pWindowFloors) {
            if (pJamb) {
                pF.set(pU, floor + 2, pV, BUFF);
                pF.set(pU, floor + 3, pV, BUFF);
            } else {
                pF.set(pU, floor + 1, pV, BUFF);
                pF.set(pU, floor + 2, pV, rail(Blocks.IRON_BARS, pAlongV));
                pF.set(pU, floor + 3, pV, rail(Blocks.IRON_BARS, pAlongV));
            }
        }
    }

    private static int[] floors(int pTiers) {
        int[] floors = new int[pTiers];
        for (int k = 0; k < pTiers; k++) {
            floors[k] = G + 4 * k;
        }
        return floors;
    }

    // ---------------------------------------------------------------- roofs
    // All the roofs are worked out together, so they run into each other properly where buildings meet. Each building
    // gives its roof's height over each column (roofPlane, the hub's in hub()); where two overlap the higher wins, which
    // makes the valleys and hips between them. At the end (resolveRoofs) each column gets its roof: grey stairs
    // climbing towards the higher side, a ridge block on top, solid under the slope down to the eave; glass over the
    // open shafts and skylights (sky), cleared down to the shaft below.
    private final int[] roofH = new int[SX * SZ];
    private final int[] roofShaft = new int[SX * SZ];                  // (where a sky column's shaft is cleared from)
    private final boolean[] roofSky = new boolean[SX * SZ];
    private final int[] roofEave = new int[SX * SZ];                   // (each roof's own eave: the prison's, or lower)
    {
        java.util.Arrays.fill(this.roofH, -1);
    }

    private void roofPoint(int pX, int pZ, int pHeight, boolean pSky, int pShaft) {
        this.roofPoint(pX, pZ, pHeight, pSky, pShaft, EAVE);
    }

    private void roofPoint(int pX, int pZ, int pHeight, boolean pSky, int pShaft, int pEave) {
        if (!inBounds(pX, pZ)) return;
        int n = (pZ - MIN_Z) * SX + (pX - MIN_X);
        if (pHeight > this.roofH[n]) {
            this.roofH[n] = pHeight;
            this.roofEave[n] = pEave;
            this.roofSky[n] = pSky;
            this.roofShaft[n] = pShaft;
        } else if (pHeight == this.roofH[n] && pSky) {
            this.roofSky[n] = true;
            this.roofShaft[n] = Math.min(this.roofShaft[n] == 0 ? pShaft : this.roofShaft[n], pShaft);
        }
    }

    // A pitched roof over u -halfW..halfW, v v0..v1: rising a block per block from the eave, hipped at the far end (and
    // at the near end if pHipNear), up to pMax; glazed (over a shaft cleared from pShaft) where |u| <= pSky between
    // pSkyV0 and pSkyV1, once it's reached pMax.
    private void roofPlane(Frame pF, int pHalfW, int pV0, int pV1, int pMax, boolean pHipNear, int pSky, int pSkyV0, int pSkyV1, int pShaft) {
        for (int v = pV0; v <= pV1; v++) {
            for (int u = -pHalfW; u <= pHalfW; u++) {
                int d = Math.min(pHalfW - Math.abs(u), Math.min(pV1 - v, pHipNear ? v - pV0 : Integer.MAX_VALUE));
                boolean sky = d >= pMax && Math.abs(u) <= pSky && v >= pSkyV0 && v <= pSkyV1;
                this.roofPoint(pF.x(u, v), pF.z(u, v), EAVE + Math.min(d, pMax), sky, pShaft);
            }
        }
    }

    // A hipped roof over a rectangle (in the world's own x and z), from its own eave, up to pMax: for the yard's
    // buildings, lower than the prison's.
    void roofBox(int pX0, int pZ0, int pX1, int pZ1, int pEave, int pMax) {
        for (int x = pX0; x <= pX1; x++) {
            for (int z = pZ0; z <= pZ1; z++) {
                int d = Math.min(Math.min(x - pX0, pX1 - x), Math.min(z - pZ0, pZ1 - z));
                this.roofPoint(x, z, pEave + Math.min(d, pMax), false, 0, pEave);
            }
        }
    }

    boolean untouched(int pX, int pY, int pZ) {
        return inBounds(pX, pZ) && pY >= MIN_Y && pY <= MAX_Y && this.data[index(pX, pY, pZ)] == 0;
    }

    private void skylight(Frame pF, int pU, int pV, int pShaft) {
        int x = pF.x(pU, pV), z = pF.z(pU, pV);
        if (inBounds(x, z)) {
            int n = (z - MIN_Z) * SX + (x - MIN_X);
            this.roofSky[n] = true;
            this.roofShaft[n] = pShaft;
        }
    }

    private int roofAt(int pX, int pZ) {
        return inBounds(pX, pZ) ? this.roofH[(pZ - MIN_Z) * SX + (pX - MIN_X)] : -1;
    }

    private boolean skyAt(int pX, int pZ) {
        return inBounds(pX, pZ) && this.roofSky[(pZ - MIN_Z) * SX + (pX - MIN_X)];
    }

    private void resolveRoofs() {
        int[][] around = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        Direction[] towards = {Direction.EAST, Direction.WEST, Direction.SOUTH, Direction.NORTH};
        for (int z = MIN_Z; z <= MAX_Z; z++) {
            for (int x = MIN_X; x <= MAX_X; x++) {
                int n = (z - MIN_Z) * SX + (x - MIN_X), h = this.roofH[n];
                if (h < 0) continue;
                if (this.roofSky[n]) {
                    for (int y = this.roofShaft[n]; y < h; y++) this.set(x, y, z, AIR);
                    this.set(x, h, z, GLASS);
                    continue;
                }
                int best = -1, bestH = h;
                boolean nextToSky = false;
                for (int k = 0; k < 4; k++) {
                    int nh = this.roofAt(x + around[k][0], z + around[k][1]);
                    if (nh > bestH) {
                        bestH = nh;
                        best = k;
                    }
                    nextToSky |= this.skyAt(x + around[k][0], z + around[k][1]);
                }
                this.set(x, h, z, best < 0 ? b(Blocks.POLISHED_ANDESITE) : stairs(Blocks.POLISHED_ANDESITE_STAIRS, towards[best], false));
                for (int y = this.roofEave[n]; y < h; y++) {
                    this.set(x, y, z, nextToSky ? PLASTER : ATTIC);          // (the sides of a shaft show: plastered)
                }
            }
        }
    }

    // ---------------------------------------------------------------- cells
    // One cell on side s (+1 or -1) of a hall: its front wall at |u| = pFront (with the door at v + 2), inside out to
    // |u| = pBack - 1, between the walls at v and v + 4, from the floor pY to the ceiling pCeil. pBars: a barred front
    // instead of a solid one with a slit window. pModern: an orange door.
    private void cell(Frame pF, int pS, int pV, int pY, int pCeil, int pFront, int pBack, boolean pBars, boolean pModern) {
        int kind = pF.hash(pS * pFront, pY, pV) % 6;
        boolean padded = kind == 4;
        BlockState inner = padded ? b(ModBlocks.padded_wall.get()) : PLASTER;
        for (int u = pFront; u <= pBack - 1; u++) {
            int lu = pS * u;
            for (int dv = 0; dv <= 4; dv++) {
                int v = pV + dv;
                pF.set(lu, pY, v, padded && u > pFront && dv > 0 && dv < 4 ? b(Blocks.WHITE_WOOL) : SLAB_FLOOR);
                pF.set(lu, pCeil, v, SLAB_FLOOR);
                for (int y = pY + 1; y < pCeil; y++) {
                    boolean divider = dv == 0 || dv == 4;
                    pF.set(lu, y, v, divider ? (y == pY + 1 ? DADO : inner) : u == pFront ? (y == pY + 1 ? DADO : inner) : AIR);
                }
            }
        }
        // the front
        Direction out = pS > 0 ? Direction.EAST : Direction.WEST;      // (towards the hall)
        int fu = pS * pFront;
        for (int dv = 1; dv <= 3; dv++) {
            int v = pV + dv;
            if (pBars) {
                for (int y = pY + 1; y < pCeil; y++) {
                    pF.set(fu, y, v, rail(Blocks.IRON_BARS, true));
                }
            } else if (dv == 1) {
                pF.set(fu, pY + 2, v, rail(Blocks.IRON_BARS, true));         // the slit window
            } else if (dv == 3 && pModern) {
                pF.set(fu, pY + 2, v, b(Blocks.GLASS_PANE).setValue(CrossCollisionBlock.NORTH, true).setValue(CrossCollisionBlock.SOUTH, true));
            }
        }
        BlockState door = (pModern ? Blocks.WAXED_COPPER_DOOR : Blocks.IRON_DOOR).defaultBlockState().setValue(DoorBlock.FACING, out)
                .setValue(DoorBlock.OPEN, kind == 5);
        pF.set(fu, pY + 1, pV + 2, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        pF.set(fu, pY + 2, pV + 2, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        // what's inside
        int back = pS * (pBack - 1), mid = pS * (pBack - 2);
        if (padded) {
            return;
        }
        switch (kind) {
            case 1 -> {                                                     // bunk beds
                for (int dv = 1; dv <= 2; dv++) {
                    pF.set(back, pY + 1, pV + dv, slab(Blocks.SMOOTH_QUARTZ_SLAB, false));
                    pF.set(back, pY + 2, pV + dv, slab(Blocks.SMOOTH_QUARTZ_SLAB, true));
                    pF.set(back, pY + 3, pV + dv, b(Blocks.WHITE_CARPET));
                }
                pF.set(back, pY + 1, pV + 3, b(Blocks.CAULDRON));
            }
            case 2 -> {                                                     // a desk and stool
                pF.set(back, pY + 1, pV + 1, slab(Blocks.SMOOTH_QUARTZ_SLAB, false));
                pF.set(back, pY + 2, pV + 1, b(Blocks.WHITE_CARPET));
                pF.set(back, pY + 1, pV + 3, slab(Blocks.SMOOTH_QUARTZ_SLAB, true));
                pF.set(mid, pY + 1, pV + 3, slab(Blocks.POLISHED_ANDESITE_SLAB, false));
            }
            default -> {                                                    // a bunk and a toilet
                for (int dv = 1; dv <= 2; dv++) {
                    pF.set(back, pY + 1, pV + dv, slab(Blocks.SMOOTH_QUARTZ_SLAB, false));
                    pF.set(back, pY + 2, pV + dv, b(Blocks.WHITE_CARPET));
                }
                pF.set(back, pY + 1, pV + 3, b(Blocks.CAULDRON));
            }
        }
        if (kind % 2 == 0 && pCeil - pY >= 4) {
            pF.set(mid, pCeil - 1, pV + 2, hanging());
        }
    }

    // ---------------------------------------------------------------- the tiered cell hall
    private void tiered(Frame pF, int pV0, int pLength, int pTiers, int pStyle, boolean pFromHub) {
        final int halfW = 10;
        int v1 = pV0 + pLength;
        int top = EAVE;                                                 // the top storey's ceiling, the roof's foot
        pF.clear(-halfW, halfW, pV0, v1, G + 1, top + 8);
        BlockState railing = pStyle == 1 ? b(Blocks.NETHER_BRICK_FENCE) : b(Blocks.IRON_BARS);
        boolean bars = pStyle == 1 || (pStyle == 2 && pF.hash(0, 0, pV0) % 2 == 0);
        // the ground floor of the hall
        for (int v = pV0; v < v1; v++) {
            for (int u = -5; u <= 5; u++) {
                int au = Math.abs(u);
                BlockState floor = switch (pStyle) {
                    case 0 -> au <= 1 ? b(Blocks.TERRACOTTA) : b(Blocks.POLISHED_ANDESITE);
                    case 1 -> (Math.floorMod(u, 2) ^ Math.floorMod(v, 2)) == 0 ? b(Blocks.RED_TERRACOTTA) : b(Blocks.TERRACOTTA);
                    default -> b(Blocks.LIGHT_GRAY_CONCRETE);
                };
                pF.set(u, G, v, floor);
            }
        }
        // the cells, storey by storey, down both sides
        for (int k = 0; k < pTiers; k++) {
            int y = G + 4 * k, ceil = k == pTiers - 1 ? top : y + 4;
            for (int v = pV0; v + 4 <= v1; v += 4) {
                for (int s = -1; s <= 1; s += 2) {
                    this.cell(pF, s, v, y, ceil, 6, halfW, bars, false);
                }
            }
        }
        // The way up: a switchback stair in the void, away from the galleries. From the ground floor a flight (on the
        // right of the middle) rises to a bridge across the void at the first storey (l1); from that bridge a flight (on
        // the left) rises back to a bridge at the second (l1 - 5). Bridges also cross near the far end and every 16
        // blocks between, at every storey, so the galleries on the two sides join up all along.
        int l1 = pV0 + 10;
        java.util.Map<Integer, java.util.Set<Integer>> bridges = new java.util.HashMap<>();
        for (int k = 1; k < pTiers; k++) {
            java.util.Set<Integer> rows = new java.util.HashSet<>();
            int landing = k == 1 ? l1 : l1 - 6;
            rows.add(landing);
            rows.add(landing + 1);
            for (int b0 = l1 + 10; b0 < v1 - 8; b0 += 16) {
                rows.add(b0);
                rows.add(b0 + 1);
            }
            rows.add(v1 - 5);
            rows.add(v1 - 4);
            bridges.put(k, rows);
        }
        for (int k = 1; k < pTiers; k++) {
            int y = G + 4 * k;
            java.util.Set<Integer> rows = bridges.get(k);
            for (int v = pV0; v < v1; v++) {
                boolean bridge = rows.contains(v);
                boolean bridgeEdge = bridge && (!rows.contains(v - 1) || !rows.contains(v + 1));
                for (int u = -5; u <= 5; u++) {
                    int au = Math.abs(u);
                    if (au >= 4) {
                        pF.set(u, y, v, GALLERY);
                        if (au == 4 && !bridge) {
                            pF.set(u, y + 1, v, rail(railing.getBlock(), true));
                        }
                        if (au == 4 && v % 8 == 4) {
                            pF.set(u, y - 1, v, hanging());
                        }
                    } else if (bridge) {
                        pF.set(u, y, v, GALLERY);
                        boolean stairsMeet = (k == 1 && v == l1 && (u == 1 || u == 2 || u == -1 || u == -2))
                                || (k == 2 && v == l1 - 5 && (u == -1 || u == -2));
                        if (bridgeEdge && !stairsMeet) {
                            pF.set(u, y + 1, v, rail(railing.getBlock(), false));
                        }
                    }
                }
            }
        }
        for (int v = pV0; v < v1; v++) {
            for (int s = -1; s <= 1; s += 2) {
                pF.set(4 * s, top, v, CEILING);
                pF.set(5 * s, top, v, CEILING);
            }
        }
        for (int i = 0; i < 4; i++) {
            for (int u : new int[] {1, 2}) {                                 // up from the ground floor
                pF.set(u, G + 1 + i, l1 - 4 + i, stairs(Blocks.POLISHED_ANDESITE_STAIRS, Direction.SOUTH, false));
                for (int f = G + 1; f < G + 1 + i; f++) pF.set(u, f, l1 - 4 + i, GALLERY);
            }
            if (pTiers > 2) {
                for (int u : new int[] {-1, -2}) {                           // and back up to the second storey
                    pF.set(u, G + 5 + i, l1 - 1 - i, stairs(Blocks.POLISHED_ANDESITE_STAIRS, Direction.NORTH, false));
                }
            }
        }
        // the outside walls: both sides (a window to each cell) and the end (the great arched window)
        int[] windowFloors = floors(pTiers);
        for (int v = pV0; v <= v1; v++) {
            for (int s = -1; s <= 1; s += 2) {
                int phase = Math.floorMod(v - pV0, 4);
                this.wall(pF, s * halfW, v, top - 1, true, phase == 0 ? null : windowFloors, phase != 2);
            }
        }
        for (int u = -halfW; u <= halfW; u++) {
            int au = Math.abs(u);
            this.wall(pF, u, v1, top - 1, false, null, false);
            int archTop = au == 3 ? top - 4 : au == 2 ? top - 3 : top - 2;
            if (au <= 3) {
                for (int y = G + 2; y <= archTop; y++) {
                    pF.set(u, y, v1, au <= 1 && y <= G + 3 ? AIR : au <= 1 && y == G + 4 ? BUFF : rail(Blocks.IRON_BARS, false));
                }
                if (au <= 1) pF.set(u, G + 1, v1, AIR);                        // the door out to the yard
                pF.set(u, archTop + 1, v1, BUFF);
            } else if (au == 4) {
                for (int y = G + 2; y <= top - 4; y++) pF.set(u, y, v1, BUFF);
            }
        }
        if (!pFromHub) {                                                    // a branch's near end, inside its parent
            for (int u = -halfW; u <= halfW; u++) {
                if (Math.abs(u) > 5) {
                    for (int y = G; y < top; y++) pF.set(u, y, pV0, PLASTER);
                }
            }
        }
        // its roof: from inside the hub (or from its parent's ridge, for a branch), so they run into each other
        this.roofPlane(pF, halfW, pFromHub ? pV0 - 6 : 0, v1, 7, false, 3, pV0, v1 - 7, EAVE + 1);
    }

    // ---------------------------------------------------------------- the pod
    private void pod(Frame pF, int pV0) {
        final int halfW = 15, length = 32;
        int v1 = pV0 + length, top = G + 10;
        pF.clear(-halfW, halfW, pV0, v1, G + 1, EAVE + 8);
        // the dayroom floor and ceiling (fluorescent panels in a grid)
        for (int v = pV0; v < v1; v++) {
            for (int u = -9; u <= 9; u++) {
                pF.set(u, G, v, b(Blocks.LIGHT_GRAY_CONCRETE));
                pF.set(u, top, v, Math.floorMod(u, 4) == 0 && Math.floorMod(v, 4) == 0 ? LIGHT : CEILING);
            }
        }
        // two storeys of cells down both sides, orange doors
        for (int k = 0; k < 2; k++) {
            int y = G + 4 * k;
            for (int v = pV0 + 4; v + 4 <= v1; v += 4) {
                for (int s = -1; s <= 1; s += 2) {
                    this.cell(pF, s, v, y, y + 4, 10, halfW, false, true);
                }
            }
        }
        for (int v = pV0; v < v1; v++) {                                    // above the upper cells, to the roof
            for (int s = -1; s <= 1; s += 2) {
                for (int u = 10; u < halfW; u++) {
                    for (int y = top - 1; y < EAVE; y++) pF.set(s * u, y, v, y <= top ? CEILING : ATTIC);
                    if (v < pV0 + 4) {                                      // (the corners by the way in: solid)
                        for (int y = G; y < top - 1; y++) pF.set(s * u, y, v, CEILING);
                    }
                }
            }
        }
        // the gallery round the upper storey, a red railing
        for (int v = pV0 + 4; v < v1; v++) {
            for (int s = -1; s <= 1; s += 2) {
                pF.set(8 * s, G + 4, v, SLAB_FLOOR);
                pF.set(9 * s, G + 4, v, SLAB_FLOOR);
                if (v < pV0 + 16 || v > pV0 + 17) {
                    pF.set(8 * s, G + 5, v, rail(Blocks.NETHER_BRICK_FENCE, true));
                }
            }
        }
        // over the dayroom's ceiling, up to the eave: solid, but for the rooflight's shaft down the middle
        for (int v = pV0; v < v1; v++) {
            for (int u = -9; u <= 9; u++) {
                boolean shaft = Math.abs(u) <= 3 && v > pV0 + 2 && v < v1 - 2;
                for (int y = top + 1; y < EAVE; y++) pF.set(u, y, v, shaft ? AIR : Math.abs(u) == 4 && v > pV0 + 2 && v < v1 - 2 ? PLASTER : ATTIC);
                if (shaft) pF.set(u, top, v, AIR);
            }
        }
        // the red stairs up to it, one each side
        int a = pV0 + 12;
        for (int s = -1; s <= 1; s += 2) {
            for (int i = 0; i < 4; i++) {
                for (int u : new int[] {6 * s, 7 * s}) {
                    pF.set(u, G + 1 + i, a + i, stairs(Blocks.NETHER_BRICK_STAIRS, Direction.SOUTH, false));
                }
            }
            for (int v = a + 4; v <= a + 5; v++) {
                pF.set(6 * s, G + 4, v, SLAB_FLOOR);
                pF.set(7 * s, G + 4, v, SLAB_FLOOR);
                pF.set(5 * s, G + 5, v, rail(Blocks.NETHER_BRICK_FENCE, true));
            }
        }
        // the white column, and the steel tables with their stools
        int column = pV0 + 22;
        for (int u = -1; u <= 1; u++) {
            for (int v = column - 1; v <= column + 1; v++) {
                if (Math.abs(u) + Math.abs(v - column) <= 1) {
                    for (int y = G + 1; y < top; y++) pF.set(u, y, v, b(Blocks.QUARTZ_PILLAR));
                }
            }
        }
        for (int tv : new int[] {pV0 + 4, pV0 + 9, pV0 + 27}) {
            for (int tu : new int[] {-4, 0, 4}) {
                this.table(pF, tu, tv);
            }
        }
        for (int tu : new int[] {-4, 4}) {
            this.table(pF, tu, column);
        }
        // the walls: the outside round three sides, and the end towards the hub with its way in from the link
        for (int v = pV0; v <= v1; v++) {
            for (int s = -1; s <= 1; s += 2) {
                int phase = Math.floorMod(v - pV0, 4);
                this.wall(pF, s * halfW, v, EAVE - 1, true, phase == 0 ? null : new int[] {G, G + 4, G + 8}, phase != 2);
            }
        }
        for (int u = -halfW; u <= halfW; u++) {
            int au = Math.abs(u);
            this.wall(pF, u, v1, EAVE - 1, false, au < 9 && au % 4 == 2 ? new int[] {G + 4} : null, false);
            if (au <= 1) {                                                  // the door out to the yard
                for (int y = G + 1; y <= G + 3; y++) pF.set(u, y, v1, AIR);
                pF.set(u, G + 4, v1, BUFF);
            }
            if (au > 6) {
                this.wall(pF, u, pV0, EAVE - 1, false, null, false);
            } else {
                for (int y = G; y < EAVE; y++) {
                    boolean door = au <= 2 && y >= G + 1 && y <= G + 4;
                    pF.set(u, y, pV0, door ? AIR : y == G + 1 ? DADO : b(Blocks.WHITE_CONCRETE));
                }
            }
        }
        // its roof: hipped both ends, flat on top, a long rooflight over the dayroom
        this.roofPlane(pF, halfW, pV0, v1, 6, true, 3, pV0 + 3, v1 - 3, EAVE);
    }

    private void table(Frame pF, int pU, int pV) {
        pF.set(pU, G + 1, pV, b(Blocks.ANDESITE_WALL));
        pF.set(pU, G + 2, pV, slab(Blocks.SMOOTH_STONE_SLAB, false));
        for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            pF.set(pU + d[0], G + 1, pV + d[1], slab(Blocks.POLISHED_ANDESITE_SLAB, false));
        }
    }

    // ---------------------------------------------------------------- the vaulted corridor
    private void vaulted(Frame pF, int pV0, int pLength, boolean pFromHub) {
        final int halfW = 8;
        int v1 = pV0 + pLength, base = EAVE;
        pF.clear(-halfW, halfW, pV0, v1, G + 1, base + 9);
        for (int v = pV0; v < v1; v++) {
            for (int u = -3; u <= 3; u++) {
                boolean light = (Math.floorMod(u >> 1, 2) ^ Math.floorMod(v >> 1, 2)) == 0;
                pF.set(u, G, v, light ? SLAB_FLOOR : b(Blocks.POLISHED_ANDESITE));
            }
        }
        for (int v = pV0; v + 4 <= v1; v += 4) {
            for (int s = -1; s <= 1; s += 2) {
                this.cell(pF, s, v, G, G + 4, 4, halfW, false, false);
            }
        }
        // the barrel vault: plastered, curving in on upside-down stairs, skylights along its crown, lamps on chains
        for (int v = pV0; v < v1; v++) {
            for (int u = -halfW + 1; u <= halfW - 1; u++) {
                int au = Math.abs(u);
                int s = u > 0 ? 1 : -1;
                Direction outward = s > 0 ? Direction.WEST : Direction.EAST;
                if (au >= 4) {
                    for (int y = G + 5; y < base; y++) pF.set(u, y, v, PLASTER);
                } else if (au == 3) {
                    pF.set(u, G + 6, v, stairs(Blocks.SMOOTH_QUARTZ_STAIRS, outward, true));
                    for (int y = G + 7; y < base; y++) pF.set(u, y, v, PLASTER);
                } else if (au == 2) {
                    pF.set(u, G + 7, v, stairs(Blocks.SMOOTH_QUARTZ_STAIRS, outward, true));
                    pF.set(u, G + 8, v, PLASTER);
                } else {
                    boolean sky = Math.floorMod(v - pV0, 8) == 4;
                    pF.set(u, G + 8, v, sky ? GLASS : PLASTER);
                    for (int y = G + 9; y < base; y++) pF.set(u, y, v, sky ? AIR : PLASTER);   // (a skylight's shaft)
                }
            }
            if (Math.floorMod(v - pV0, 6) == 1) {
                pF.set(0, G + 7, v, b(Blocks.CHAIN));
                pF.set(0, G + 6, v, hanging());
            }
        }
        // the barred gate near the end
        int gate = v1 - 6;
        for (int u = -3; u <= 3; u++) {
            int high = Math.abs(u) == 3 ? G + 5 : Math.abs(u) == 2 ? G + 6 : G + 7;
            for (int y = G + 1; y <= high; y++) {
                if (u == 0 && y <= G + 2) continue;
                pF.set(u, y, gate, rail(Blocks.IRON_BARS, false));
            }
        }
        // the outside walls and the end, with a barred window
        for (int v = pV0; v <= v1; v++) {
            for (int s = -1; s <= 1; s += 2) {
                int phase = Math.floorMod(v - pV0, 4);
                this.wall(pF, s * halfW, v, base - 1, true, phase == 0 ? null : new int[] {G}, phase != 2);
                if (phase == 2) {                                           // blind upper windows, like the other wings'
                    for (int f : new int[] {G + 4, G + 8}) {
                        pF.set(s * halfW, f + 1, v, BUFF);
                        pF.set(s * halfW, f + 2, v, b(Blocks.BLACK_CONCRETE));
                        pF.set(s * halfW, f + 3, v, b(Blocks.BLACK_CONCRETE));
                    }
                }
            }
        }
        for (int u = -halfW; u <= halfW; u++) {
            this.wall(pF, u, v1, base - 1, false, null, false);
            if (Math.abs(u) <= 2) {
                for (int y = G + 2; y <= G + 6; y++) pF.set(u, y, v1, rail(Blocks.IRON_BARS, false));
            }
            if (Math.abs(u) <= 1) {                                         // the door out to the yard
                for (int y = G + 1; y <= G + 3; y++) pF.set(u, y, v1, AIR);
                pF.set(u, G + 4, v1, BUFF);
            }
            if (!pFromHub && Math.abs(u) > 3) {
                for (int y = G; y < base; y++) pF.set(u, y, pV0, PLASTER);
            }
        }
        // its roof: from inside the hub (or from its parent's ridge), its skylights glazed through it
        this.roofPlane(pF, halfW, pFromHub ? pV0 - 6 : 0, v1, halfW, false, -1, 0, 0, 0);
        for (int v = pV0; v < v1; v++) {
            if (Math.floorMod(v - pV0, 8) == 4) {
                for (int u = -1; u <= 1; u++) this.skylight(pF, u, v, EAVE);
            }
        }
    }

    // ---------------------------------------------------------------- the hub
    private static boolean inHub(int pX, int pZ, int pR, int pCut) {
        return Math.abs(pX) <= pR && Math.abs(pZ) <= pR && Math.abs(pX) + Math.abs(pZ) <= pCut;
    }

    private static boolean hubVoid(int pX, int pZ) {
        return inHub(pX, pZ, 8, 12);
    }

    private void hub() {
        final int r = HUB, tiers = 3, top = EAVE;
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                if (!inHub(x, z, r, HUB_CUT)) continue;
                boolean wall = !inHub(x, z, r - 1, HUB_CUT - 1);
                boolean voidCol = hubVoid(x, z);
                for (int y = G + 1; y <= top + 10; y++) this.set(x, y, z, AIR);
                this.set(x, G, z, (Math.floorMod(x, 2) ^ Math.floorMod(z, 2)) == 0 ? b(Blocks.POLISHED_ANDESITE) : b(Blocks.SMOOTH_STONE));
                if (wall) {
                    for (int y = G; y < top; y++) {
                        BlockState s = y <= G + 1 ? PLINTH : y == top - 1 || (y - G) % 4 == 0 ? BUFF : stone(x, y, z);
                        boolean window = (y - G) % 4 == 2 || (y - G) % 4 == 3;
                        if (window && Math.floorMod(x + z, 4) == 0 && y > G + 1) s = b(Blocks.IRON_BARS);
                        this.set(x, y, z, s);
                    }
                    this.set(x, top, z, ATTIC);
                } else {
                    if (!voidCol) {
                        for (int k = 1; k < tiers; k++) {
                            int y = G + 4 * k;
                            this.set(x, y, z, GALLERY);
                            boolean edge = false;
                            for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                                if (hubVoid(x + d[0], z + d[1])) edge = true;
                            }
                            if (edge) {
                                this.set(x, y + 1, z, b(Blocks.IRON_BARS));
                                if (Math.floorMod(x + z, 3) == 0) this.set(x, y - 1, z, hanging());
                            }
                        }
                        this.set(x, top, z, CEILING);
                    }
                    // the column, and the officers' desk round it
                    if (Math.abs(x) + Math.abs(z) <= 1) {
                        for (int y = G + 1; y < top; y++) this.set(x, y, z, b(Blocks.QUARTZ_PILLAR));
                    } else if (Math.max(Math.abs(x), Math.abs(z)) == 3 && x != 0 && z != 0) {
                        this.set(x, G + 1, z, slab(Blocks.SMOOTH_QUARTZ_SLAB, true));
                    }
                }
                // its roof: an eight-sided pyramid rising from the eave, a glazed lantern over the void
                int ix = r - Math.abs(x), iz = r - Math.abs(z), id = (HUB_CUT - Math.abs(x) - Math.abs(z)) / 2;
                int e = Math.min(ix, Math.min(iz, id));
                this.roofPoint(x, z, EAVE + Math.min(e, 9), voidCol, EAVE + 1);
            }
        }
    }

    // ---------------------------------------------------------------- the links
    // A short link from the hub's face to a block wider than it (the pod, the front block): a two-storey passage, the
    // hub's walls, bands and roof carried on, the passage's roof running into the hub's and the block's.
    private void link(Frame pF) {
        final int halfW = 6;
        pF.clear(-halfW, halfW, HUB, LINK_END - 1, G + 1, EAVE + 8);
        for (int v = HUB; v < LINK_END; v++) {
            for (int u = -halfW; u <= halfW; u++) {
                int au = Math.abs(u);
                if (au == halfW) {
                    int phase = Math.floorMod(v, 4);
                    this.wall(pF, u, v, EAVE - 1, true, phase == 2 ? new int[] {G, G + 4, G + 8} : null, false);
                    continue;
                }
                pF.set(u, G, v, au <= 1 ? b(Blocks.TERRACOTTA) : b(Blocks.POLISHED_ANDESITE));
                pF.set(u, G + 1, v, au == halfW - 1 ? DADO : AIR);
                for (int y = G + 2; y < G + 7; y++) pF.set(u, y, v, au == halfW - 1 ? PLASTER : AIR);
                pF.set(u, G + 7, v, au == 0 && v == HUB + 2 ? LIGHT : CEILING);
                for (int y = G + 8; y < EAVE; y++) pF.set(u, y, v, ATTIC);
            }
        }
        this.roofPlane(pF, halfW, HUB - 6, LINK_END + 2, 6, false, -1, 0, 0, 0);
    }

    // ---------------------------------------------------------------- the front block
    private void front(Frame pF) {
        final int halfW = 16, v0 = LINK_END, v1 = FRONT_END, top = G + 10;
        pF.clear(-halfW, halfW, v0, v1, G + 1, EAVE + 8);
        for (int v = v0; v < v1; v++) {
            for (int u = -halfW + 1; u <= halfW - 1; u++) {
                int au = Math.abs(u);
                if (au <= 4) {                                              // the entrance hall, a runner down it
                    pF.set(u, G, v, au <= 1 ? b(Blocks.TERRACOTTA) : b(Blocks.POLISHED_ANDESITE));
                    pF.set(u, G + 8, v, au == 0 && Math.floorMod(v, 4) == 2 ? LIGHT : CEILING);
                    for (int y = G + 9; y < EAVE; y++) pF.set(u, y, v, ATTIC);
                } else if (au == 5 || v == v0) {                            // its walls (doorways into the rooms)
                    boolean doorway = au == 5 && v >= v0 + 10 && v <= v0 + 12;
                    for (int y = G; y < EAVE; y++) {
                        pF.set(u, y, v, doorway && y > G && y <= G + 3 ? AIR : y == G + 1 ? DADO : y == G ? SLAB_FLOOR : PLASTER);
                    }
                } else {                                                    // the two rooms
                    pF.set(u, G, v, (Math.floorMod(u, 2) ^ Math.floorMod(v, 2)) == 0 ? b(Blocks.WHITE_CONCRETE) : b(Blocks.LIGHT_GRAY_CONCRETE));
                    pF.set(u, top - 1, v, Math.floorMod(u, 4) == 2 && Math.floorMod(v, 4) == 2 ? LIGHT : CEILING);
                    for (int y = top; y < EAVE; y++) pF.set(u, y, v, ATTIC);
                    if (u > 0) {                                            // the canteen: long tables and benches
                        boolean run = v > v0 + 2 && v < v1 - 2 && Math.floorMod(v, 6) != 0;
                        if (run && (u == 8 || u == 12)) pF.set(u, G + 1, v, slab(Blocks.SMOOTH_QUARTZ_SLAB, true));
                        if (run && (u == 7 || u == 9 || u == 11 || u == 13)) pF.set(u, G + 1, v, slab(Blocks.POLISHED_DIORITE_SLAB, false));
                    } else if (u == -10 && v > v0 + 2 && v < v1 - 2) {          // the visiting room: a counter, glass above
                        pF.set(u, G + 1, v, slab(Blocks.SMOOTH_QUARTZ_SLAB, true));
                        for (int y = G + 2; y <= G + 3; y++) {
                            pF.set(u, y, v, b(Blocks.GLASS_PANE).setValue(CrossCollisionBlock.NORTH, true).setValue(CrossCollisionBlock.SOUTH, true));
                        }
                    } else if ((u == -9 || u == -11) && v > v0 + 2 && v < v1 - 2 && Math.floorMod(v, 3) == 0) {
                        pF.set(u, G + 1, v, slab(Blocks.POLISHED_ANDESITE_SLAB, false));
                    }
                }
            }
        }
        // the outside walls: two rows of windows; the front, with its doorway
        for (int v = v0; v <= v1; v++) {
            for (int s = -1; s <= 1; s += 2) {
                int phase = Math.floorMod(v, 4);
                if (v == v0) continue;
                this.wall(pF, s * halfW, v, EAVE - 1, true, phase == 0 ? null : new int[] {G, G + 4, G + 8}, phase != 2);
            }
        }
        for (int u = -halfW; u <= halfW; u++) {
            int au = Math.abs(u);
            int phase = Math.floorMod(u, 4);
            this.wall(pF, u, v1, EAVE - 1, false, au <= 3 || phase == 0 ? null : new int[] {G + 4, G + 8}, phase != 2);
            if (au <= 1) {
                for (int y = G + 1; y <= G + 4; y++) pF.set(u, y, v1, AIR);
                pF.set(u, G + 5, v1, rail(Blocks.IRON_BARS, false));            // the barred fanlight over the door
            }
            if (au == 2) {
                for (int y = G + 1; y <= G + 6; y++) pF.set(u, y, v1, BUFF);
            }
            if (au <= 1) pF.set(u, G + 6, v1, BUFF);
            if (au > 5) {                                                   // the north side (the link joins in the middle)
                if (au > 6) {
                    this.wall(pF, u, v0, EAVE - 1, false, null, false);
                } else {
                    for (int y = G; y < EAVE; y++) pF.set(u, y, v0, PLASTER);
                }
            }
        }
        this.roofPlane(pF, halfW, v0, v1, 6, true, -1, 0, 0, 0);
    }

    // ---------------------------------------------------------------- the gatehouse
    // On the fence's south side, over the gate: two square towers of dark brick, the arch between them (its
    // portcullis raised: bars only in the top of the arch), stone bands and copings, arched windows.
    private void gatehouse() {
        int zc = PrisonIslandGenerator.FORECOURT_Z;
        BlockState brick = b(Blocks.DEEPSLATE_BRICKS), band = b(Blocks.SMOOTH_STONE), cap = b(Blocks.POLISHED_DEEPSLATE);
        for (int x = -11; x <= 11; x++) {
            for (int z = zc - 4; z <= zc + 4; z++) {
                int ax = Math.abs(x), dz = Math.abs(z - zc);
                boolean tower = ax >= 5 && dz <= 4, middle = ax <= 4 && dz <= 3;
                if (!tower && !middle) continue;
                int h = tower ? G + 16 : G + 12;
                for (int y = G + 1; y <= h; y++) {
                    BlockState s = (y - G) % 6 == 0 ? band : y == h ? cap : brick;
                    boolean shell = tower ? (ax == 5 || ax == 11 || dz == 4) : true;
                    if (!shell && y < h) s = AIR;
                    this.set(x, y, z, s);
                }
                if (tower && (ax == 5 || ax == 11) && dz == 4 && (z - zc) % 2 == 0) {
                    this.set(x, h + 1, z, cap);                                // battlements
                }
                if (tower && (ax == 11 || ax == 5) && dz == 4) this.set(x, h + 1, z, cap);
                if (tower && dz == 4 && ax == 8) {                             // an arched window, front and back
                    for (int y = G + 8; y <= G + 10; y++) this.set(x, y, z, b(Blocks.GLASS_PANE).setValue(CrossCollisionBlock.EAST, true).setValue(CrossCollisionBlock.WEST, true));
                    this.set(x, G + 11, z, band);
                }
                if (middle) {                                                  // the arch through it
                    int archTop = ax <= 1 ? G + 7 : ax == 2 ? G + 6 : ax == 3 ? G + 5 : 0;
                    for (int y = G + 1; y <= archTop; y++) this.set(x, y, z, AIR);
                    if (archTop > 0 && dz == 3) {
                        this.set(x, archTop + 1, z, band);
                        if (ax <= 2) this.set(x, archTop, z, rail(Blocks.IRON_BARS, false));
                    }
                    if (ax <= 3) this.set(x, G, z, b(Blocks.STONE_BRICKS));
                }
            }
        }
    }
}
