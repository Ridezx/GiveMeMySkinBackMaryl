package net.ridez.horror.worldgen.prison;

import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.SlabType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// The buildings in the prison's yard, inside the fence: one group in each corner between the wings (which group goes
// in which corner comes from the seed):
// - Prison services: the kitchen and mess hall, the laundry, the workshops, the infirmary.
// - Staff and security: the guards' barracks, the administration block, the warden's house (with its garden), the
//   garage with its vans.
// - Yards and outdoors: fenced exercise yards, a sports court with bleachers, a greenhouse with planted beds.
// - Utilities: the boiler house with its tall brick chimney, the water tower, the generator shed, the coal yard.
// All in the prison's stone (its plinth, its buff bands and cornice, its windows), one or two storeys, hipped roofs
// (worked out with the prison's own, see PrisonModel.roofBox), each with a door on the side towards the prison, and
// a path from it to the road that runs round the prison.
// Each corner is drawn in its own coordinates: a and b, how far out from the middle along x and z (32 to 86), so the
// same plan fits any corner, mirrored.
final class PrisonYard {
    private static final int G = PrisonModel.G;
    private static final int ROAD = 30;                                     // the road round the prison (a or b)
    private final PrisonModel model;
    private final int sx, sz;
    private final RandomSource random;

    private PrisonYard(PrisonModel pModel, int pSx, int pSz, RandomSource pRandom) {
        this.model = pModel;
        this.sx = pSx;
        this.sz = pSz;
        this.random = pRandom;
    }

    static void build(PrisonModel pModel, RandomSource pRandom) {
        List<Integer> groups = new ArrayList<>(List.of(0, 1, 2, 3));
        Collections.shuffle(groups, new java.util.Random(pRandom.nextLong()));
        int[][] corners = {{1, -1}, {-1, -1}, {1, 1}, {-1, 1}};
        for (int i = 0; i < 4; i++) {
            PrisonYard yard = new PrisonYard(pModel, corners[i][0], corners[i][1], pRandom);
            yard.road();
            switch (groups.get(i)) {
                case 0 -> yard.services();
                case 1 -> yard.staff();
                case 2 -> yard.outdoors();
                default -> yard.utilities();
            }
        }
    }

    // ---------------------------------------------------------------- placing blocks (mirrored to the corner)
    private static BlockState b(Block pBlock) {
        return pBlock.defaultBlockState();
    }

    private BlockState turn(BlockState pState) {
        BlockState s = pState;
        if (this.sx < 0) s = s.mirror(Mirror.FRONT_BACK);
        if (this.sz < 0) s = s.mirror(Mirror.LEFT_RIGHT);
        return s;
    }

    private void set(int pA, int pY, int pB, BlockState pState) {
        this.model.set(this.sx * pA, pY, this.sz * pB, pState == null ? null : this.turn(pState));
    }

    // (directions given as if the corner were the south-east one: +a is EAST, +b is SOUTH)
    private static final Direction OUT_A = Direction.EAST, OUT_B = Direction.SOUTH, IN_B = Direction.NORTH;

    private static BlockState stairs(Block pBlock, Direction pFacing) {
        return pBlock.defaultBlockState().setValue(StairBlock.FACING, pFacing);
    }

    private static BlockState slab(Block pBlock, boolean pTop) {
        return pBlock.defaultBlockState().setValue(SlabBlock.TYPE, pTop ? SlabType.TOP : SlabType.BOTTOM);
    }

    private static BlockState line(Block pBlock, boolean pAlongA) {
        return pBlock.defaultBlockState().setValue(CrossCollisionBlock.EAST, pAlongA).setValue(CrossCollisionBlock.WEST, pAlongA)
                .setValue(CrossCollisionBlock.NORTH, !pAlongA).setValue(CrossCollisionBlock.SOUTH, !pAlongA);
    }

    private static BlockState hanging() {
        return Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
    }

    private void fill(int pA0, int pY0, int pB0, int pA1, int pY1, int pB1, BlockState pState) {
        for (int a = pA0; a <= pA1; a++) {
            for (int b = pB0; b <= pB1; b++) {
                for (int y = pY0; y <= pY1; y++) {
                    this.set(a, y, b, pState);
                }
            }
        }
    }

    // ---------------------------------------------------------------- the road and paths
    // The road round the prison: a band of path at ROAD out from the middle, both ways, through this corner (where
    // nothing else stands); and a path from a door out to it.
    private void road() {
        for (int a = 14; a <= 86; a++) {
            for (int b = 14; b <= 86; b++) {
                boolean band = (Math.abs(a - ROAD) <= 1 && b >= ROAD - 1) || (Math.abs(b - ROAD) <= 1 && a >= ROAD - 1);
                if (band && this.model.untouched(this.sx * a, G, this.sz * b)) {
                    this.set(a, G, b, b(Blocks.DIRT_PATH));
                }
            }
        }
    }

    // A path from a door (on a building's inner side, at a, b0) to the road: straight in for the front row; for the
    // back row, out into the gap between the rows and along it.
    private void pathTo(int pA, int pB0) {
        if (pB0 < 45) {
            this.path(pA, pB0 - 1, true);
            return;
        }
        int gap = pB0 - 2;
        for (int b = gap; b < pB0; b++) this.set(pA, G, b, b(Blocks.DIRT_PATH));
        this.path(pA, gap, false);
    }

    private void path(int pA, int pB, boolean pAlongB) {
        if (pAlongB) {
            for (int b = Math.min(pB, ROAD); b <= Math.max(pB, ROAD); b++) {
                for (int a = pA - 1; a <= pA + 1; a++) this.set(a, G, b, b(Blocks.DIRT_PATH));
            }
        } else {
            for (int a = Math.min(pA, ROAD); a <= Math.max(pA, ROAD); a++) {
                for (int b = pB - 1; b <= pB + 1; b++) this.set(a, G, b, b(Blocks.DIRT_PATH));
            }
        }
    }

    // ---------------------------------------------------------------- a building
    // A stone building over a0..a1, b0..b1, of 1 or 2 storeys (each four blocks), its door on its inner side (b0) at a
    // = pDoor, with a path from it to the road. Windows (glass, or barred) in each storey every four blocks; inside,
    // a floor, a ceiling with lanterns hanging from it, and stairs up if there's a second storey. Returns its eave.
    private int building(int pA0, int pB0, int pA1, int pB1, int pStoreys, boolean pBarred, int pDoor, BlockState pFloor) {
        int eave = G + 4 * pStoreys + 2;
        for (int a = pA0; a <= pA1; a++) {
            for (int b = pB0; b <= pB1; b++) {
                for (int y = G + 1; y <= eave + 8; y++) this.set(a, y, b, null);
                boolean edgeA = a == pA0 || a == pA1, edgeB = b == pB0 || b == pB1;
                if (edgeA || edgeB) {
                    boolean alongA = edgeB && !edgeA;
                    int along = alongA ? a - pA0 : b - pB0;
                    for (int y = G; y < eave; y++) {
                        BlockState s = y <= G + 1 ? b(Blocks.POLISHED_ANDESITE) : y == eave - 1 || (y - G) % 4 == 0
                                ? b(Blocks.SMOOTH_SANDSTONE) : PrisonModel.stone(this.sx * a, y, this.sz * b);
                        this.set(a, y, b, s);
                    }
                    if (!(edgeA && edgeB) && Math.floorMod(along, 4) == 2) {           // a window in each storey
                        for (int k = 0; k < pStoreys; k++) {
                            int f = G + 4 * k;
                            this.set(a, f + 1, b, b(Blocks.SMOOTH_SANDSTONE));
                            BlockState pane = pBarred ? line(Blocks.IRON_BARS, alongA) : line(Blocks.GLASS_PANE, alongA);
                            this.set(a, f + 2, b, pane);
                            this.set(a, f + 3, b, pane);
                        }
                    }
                } else {
                    this.set(a, G, b, pFloor);
                    for (int k = 1; k < pStoreys; k++) this.set(a, G + 4 * k, b, b(Blocks.SPRUCE_PLANKS));
                    this.set(a, eave - 1, b, b(Blocks.WHITE_CONCRETE));
                    if (Math.floorMod(a, 5) == 2 && Math.floorMod(b, 5) == 2) {
                        for (int k = 0; k < pStoreys; k++) this.set(a, G + 4 * k + 3 + (k == pStoreys - 1 ? 1 : 0), b, hanging());
                    }
                }
            }
        }
        // the door, its stone surround, and the path out from it
        BlockState door = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, IN_B);
        this.set(pDoor, G + 1, pB0, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        this.set(pDoor, G + 2, pB0, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        this.set(pDoor, G + 3, pB0, b(Blocks.SMOOTH_SANDSTONE));
        this.pathTo(pDoor, pB0);
        // stairs to the second storey, along the back wall
        if (pStoreys > 1) {
            int b = pB1 - 1;
            for (int i = 0; i < 4; i++) {
                this.set(pA0 + 1 + i, G + 1 + i, b, stairs(Blocks.SPRUCE_STAIRS, OUT_A));
                for (int y = G + 1; y < G + 1 + i; y++) this.set(pA0 + 1 + i, y, b, b(Blocks.SPRUCE_PLANKS));
                if (i < 3) {
                    this.set(pA0 + 1 + i, G + 4, b, null);
                    this.set(pA0 + 1 + i, G + 4, b - 1, line(Blocks.SPRUCE_FENCE, true));
                }
            }
        }
        this.roof(pA0, pB0, pA1, pB1, eave);
        return eave;
    }

    private void roof(int pA0, int pB0, int pA1, int pB1, int pEave) {
        int x0 = Math.min(this.sx * pA0, this.sx * pA1), x1 = Math.max(this.sx * pA0, this.sx * pA1);
        int z0 = Math.min(this.sz * pB0, this.sz * pB1), z1 = Math.max(this.sz * pB0, this.sz * pB1);
        this.model.roofBox(x0, z0, x1, z1, pEave, 5);
    }

    // A long table with benches either side, running along a from a0 to a1 at b.
    private void table(int pA0, int pA1, int pB) {
        for (int a = pA0; a <= pA1; a++) {
            this.set(a, G + 1, pB, slab(Blocks.SMOOTH_QUARTZ_SLAB, true));
            this.set(a, G + 1, pB - 1, slab(Blocks.SPRUCE_SLAB, false));
            this.set(a, G + 1, pB + 1, slab(Blocks.SPRUCE_SLAB, false));
        }
    }

    // ---------------------------------------------------------------- prison services
    private void services() {
        // the kitchen and mess hall: long tables, and the kitchen at the far end (counters, pots, a chimney)
        this.building(34, 36, 60, 52, 1, false, 40, b(Blocks.WHITE_TERRACOTTA));
        for (int b = 39; b <= 50; b += 4) this.table(36, 52, b);
        for (int b = 37; b <= 51; b++) {
            this.set(55, G + 1, b, slab(Blocks.SMOOTH_STONE_SLAB, true));
            if (b % 3 == 0) this.set(58, G + 1, b, b(Blocks.CAULDRON));
            if (b % 3 == 1) this.set(59, G + 1, b, b(Blocks.SMOOTH_STONE));
        }
        this.fill(57, G + 6, 50, 58, G + 12, 51, b(Blocks.BRICKS));
        // the laundry: rows of tubs, and sheets hung to dry on lines
        this.building(64, 36, 84, 50, 1, false, 70, b(Blocks.SMOOTH_STONE));
        for (int a = 66; a <= 82; a += 2) {
            this.set(a, G + 1, 38, b(Blocks.CAULDRON));
            this.set(a, G + 1, 39, b(Blocks.CAULDRON));
        }
        for (int b = 42; b <= 48; b += 3) {
            this.set(66, G + 1, b, b(Blocks.SPRUCE_FENCE));
            this.set(66, G + 2, b, b(Blocks.SPRUCE_FENCE));
            this.set(82, G + 1, b, b(Blocks.SPRUCE_FENCE));
            this.set(82, G + 2, b, b(Blocks.SPRUCE_FENCE));
            for (int a = 67; a <= 81; a++) {
                this.set(a, G + 3, b, b(Blocks.CHAIN).setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
                if (a % 4 != 0) this.set(a, G + 2, b, line(a % 3 == 0 ? Blocks.LIGHT_GRAY_STAINED_GLASS_PANE : Blocks.WHITE_STAINED_GLASS_PANE, true));
            }
        }
        // the workshops: workbenches of every kind along both walls
        this.building(34, 58, 60, 76, 1, false, 40, b(Blocks.POLISHED_ANDESITE));
        Block[] benches = {Blocks.CRAFTING_TABLE, Blocks.STONECUTTER, Blocks.SMITHING_TABLE, Blocks.LOOM, Blocks.FLETCHING_TABLE,
                Blocks.CARTOGRAPHY_TABLE, Blocks.ANVIL, Blocks.GRINDSTONE};
        for (int a = 36, i = 0; a <= 58; a += 2, i++) {
            this.set(a, G + 1, 60, b(benches[i % benches.length]));
            this.set(a, G + 1, 74, b(benches[(i + 3) % benches.length]));
            if (a % 4 == 0) this.set(a, G + 1, 67, b(Blocks.IRON_BLOCK));
        }
        // the infirmary: beds in rows with curtains between, a sink, cabinets
        this.building(64, 56, 84, 78, 1, false, 70, b(Blocks.WHITE_CONCRETE));
        for (int b = 59; b <= 75; b += 4) {
            for (int a : new int[] {66, 82}) {
                int step = a == 66 ? 1 : -1;
                this.set(a, G + 1, b, b(Blocks.WHITE_WOOL));
                this.set(a + step, G + 1, b, slab(Blocks.SMOOTH_QUARTZ_SLAB, false));
                this.set(a + 2 * step, G + 1, b, slab(Blocks.SMOOTH_QUARTZ_SLAB, false));
                for (int i = 0; i < 3; i++) this.set(a + i * step, G + 2, b + 2, line(Blocks.WHITE_STAINED_GLASS_PANE, true));
            }
        }
        this.set(74, G + 1, 77, b(Blocks.CAULDRON));
        for (int a = 72; a <= 76; a += 2) this.set(a, G + 2, 77, b(Blocks.IRON_TRAPDOOR));
    }

    // ---------------------------------------------------------------- staff and security
    private void staff() {
        // the guards' barracks: bunk beds on both floors
        this.building(34, 36, 62, 50, 2, false, 40, b(Blocks.SPRUCE_PLANKS));
        for (int k = 0; k < 2; k++) {
            int y = G + 4 * k;
            for (int a = 42; a <= 60; a += 3) {
                for (int b : new int[] {37, 49}) {
                    this.set(a, y + 1, b, slab(Blocks.SMOOTH_QUARTZ_SLAB, false));
                    this.set(a, y + 2, b, slab(Blocks.SMOOTH_QUARTZ_SLAB, true));
                    this.set(a, y + 3, b, b(Blocks.GRAY_CARPET));
                    this.set(a + 1, y + 1, b, b(Blocks.IRON_TRAPDOOR));           // a locker
                }
            }
        }
        // the administration block: offices of desks and chairs, shelves along the walls
        this.building(66, 36, 84, 52, 2, false, 72, b(Blocks.DARK_OAK_PLANKS));
        for (int k = 0; k < 2; k++) {
            int y = G + 4 * k;
            for (int a = 69; a <= 81; a += 4) {
                for (int b = 40; b <= 48; b += 4) {
                    this.set(a, y + 1, b, slab(Blocks.DARK_OAK_SLAB, true));
                    this.set(a + 1, y + 1, b, slab(Blocks.DARK_OAK_SLAB, true));
                    this.set(a, y + 1, b + 1, stairs(Blocks.SPRUCE_STAIRS, IN_B));
                }
            }
            for (int a = 68; a <= 82; a++) {
                if (a % 5 != 0) this.set(a, y + 2, 51, b(Blocks.BOOKSHELF));
            }
        }
        // the warden's house: dark wood inside, a hearth, shelves, a table; its garden in front
        this.building(34, 58, 52, 74, 2, false, 42, b(Blocks.DARK_OAK_PLANKS));
        this.fill(48, G + 1, 72, 50, G + 1, 73, b(Blocks.BRICKS));                  // the hearth
        this.set(49, G + 2, 72, b(Blocks.BRICKS));
        this.set(49, G + 1, 71, b(Blocks.LANTERN));
        for (int a = 36; a <= 46; a++) {
            if (a % 4 != 1) this.set(a, G + 2, 73, b(Blocks.BOOKSHELF));
            this.set(a, G + 1, 66, b(Blocks.RED_CARPET));
            this.set(a, G + 1, 65, b(Blocks.RED_CARPET));
        }
        this.set(40, G + 1, 64, slab(Blocks.DARK_OAK_SLAB, true));
        this.set(41, G + 1, 64, slab(Blocks.DARK_OAK_SLAB, true));
        for (int b = 60; b <= 64; b++) {                                           // the way to his arena (for now)
            for (int y = G + 1; y <= G + 4; y++) {
                boolean frame = b == 60 || b == 64 || y == G + 4;
                this.set(51, y, b, frame ? b(Blocks.POLISHED_BLACKSTONE_BRICKS) : b(net.ridez.horror.block.ModBlocks.arena_portal.get()));
            }
        }
        this.set(39, G + 5, 64, b(Blocks.WHITE_WOOL));                              // the warden's bed, upstairs
        this.set(40, G + 5, 64, b(Blocks.RED_WOOL));
        for (int a = 34; a <= 52; a++) {                                           // the garden: a hedge, flowers
            this.set(a, G + 1, 54, b(Blocks.OAK_LEAVES).setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true));
            if (a % 3 == 0) this.set(a, G + 1, 56, b(a % 2 == 0 ? Blocks.POPPY : Blocks.OXEYE_DAISY));
        }
        this.set(42, G + 1, 54, null);
        // the garage: wide open doors, a gravel floor, two vans
        this.building(58, 58, 84, 78, 1, false, 64, b(Blocks.GRAVEL));
        for (int a = 62; a <= 66; a++) for (int y = G + 1; y <= G + 4; y++) this.set(a, y, 58, null);
        for (int van = 0; van < 2; van++) {
            int a0 = 62 + van * 10;
            this.fill(a0, G + 1, 64, a0 + 3, G + 3, 72, b(Blocks.WHITE_CONCRETE));
            this.fill(a0, G + 2, 64, a0 + 3, G + 3, 65, b(Blocks.BLACK_STAINED_GLASS));
            for (int b : new int[] {66, 71}) {
                this.set(a0 - 1, G + 1, b, b(Blocks.BLACK_WOOL));
                this.set(a0 + 4, G + 1, b, b(Blocks.BLACK_WOOL));
            }
            this.set(a0 + 1, G + 1, 74, b(Blocks.BLACK_CONCRETE));                // an oil stain
        }
    }

    // ---------------------------------------------------------------- yards and outdoors
    private void outdoors() {
        // fenced exercise yards: gravel, benches, a pull-up bar, a lamp
        for (int[] pen : new int[][] {{34, 34, 52, 52}, {56, 34, 74, 52}}) {
            for (int a = pen[0]; a <= pen[2]; a++) {
                for (int b = pen[1]; b <= pen[3]; b++) {
                    boolean edgeA = a == pen[0] || a == pen[2], edgeB = b == pen[1] || b == pen[3];
                    this.set(a, G, b, b(Blocks.GRAVEL));
                    if ((edgeA || edgeB) && !(edgeB && b == pen[1] && Math.abs(a - (pen[0] + pen[2]) / 2) <= 1)) {
                        boolean post = (edgeA && edgeB) || Math.floorMod(edgeB ? a : b, 4) == 0;
                        for (int y = G + 1; y <= G + 4; y++) {
                            this.set(a, y, b, post ? b(Blocks.POLISHED_ANDESITE) : line(Blocks.IRON_BARS, edgeB));
                        }
                    }
                }
            }
            for (int a = pen[0] + 3; a <= pen[0] + 7; a++) this.set(a, G + 1, pen[3] - 2, stairs(Blocks.STONE_BRICK_STAIRS, OUT_B));
            this.set(pen[2] - 4, G + 1, pen[1] + 6, b(Blocks.POLISHED_ANDESITE));
            this.set(pen[2] - 4, G + 2, pen[1] + 6, b(Blocks.POLISHED_ANDESITE));
            this.set(pen[2] - 6, G + 1, pen[1] + 6, b(Blocks.POLISHED_ANDESITE));
            this.set(pen[2] - 6, G + 2, pen[1] + 6, b(Blocks.POLISHED_ANDESITE));
            this.set(pen[2] - 5, G + 3, pen[1] + 6, line(Blocks.IRON_BARS, true));
            this.set(pen[2] - 4, G + 3, pen[1] + 6, line(Blocks.IRON_BARS, true));
            this.set(pen[2] - 6, G + 3, pen[1] + 6, line(Blocks.IRON_BARS, true));
            this.pathTo((pen[0] + pen[2]) / 2, pen[1]);
        }
        this.set(78, G + 1, 40, b(Blocks.SPRUCE_FENCE));
        this.set(78, G + 2, 40, b(Blocks.SPRUCE_FENCE));
        this.set(78, G + 3, 40, b(Blocks.LANTERN));
        // the sports court: a hard court with white lines, a hoop at each end, bleachers along one side
        for (int a = 34; a <= 62; a++) {
            for (int b = 58; b <= 76; b++) {
                boolean lineHere = a == 34 || a == 62 || b == 58 || b == 76 || a == 48;
                this.set(a, G, b, lineHere ? b(Blocks.WHITE_CONCRETE) : b(Blocks.SMOOTH_STONE));
            }
        }
        for (int end : new int[] {35, 61}) {
            for (int y = G + 1; y <= G + 4; y++) this.set(end, y, 67, b(Blocks.SPRUCE_FENCE));
            this.fill(end, G + 5, 66, end, G + 6, 68, b(Blocks.WHITE_CONCRETE));
            this.set(end + (end < 48 ? 1 : -1), G + 4, 67, b(Blocks.CHAIN).setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        }
        for (int row = 0; row < 3; row++) {
            for (int a = 36; a <= 60; a++) {
                this.set(a, G + 1 + row, 78 + row, stairs(Blocks.SPRUCE_STAIRS, IN_B));
                for (int y = G + 1; y < G + 1 + row; y++) this.set(a, y, 78 + row, b(Blocks.SPRUCE_PLANKS));
            }
        }
        this.pathTo(48, 58);
        // the greenhouse: glass all round and over, beds of crops inside with water running between
        int a0 = 66, b0 = 58, a1 = 84, b1 = 80;
        for (int a = a0; a <= a1; a++) {
            for (int b = b0; b <= b1; b++) {
                for (int y = G + 1; y <= G + 9; y++) this.set(a, y, b, null);
                boolean edge = a == a0 || a == a1 || b == b0 || b == b1;
                if (edge) {
                    this.set(a, G, b, b(Blocks.POLISHED_ANDESITE));
                    this.set(a, G + 1, b, b(Blocks.POLISHED_ANDESITE));
                    for (int y = G + 2; y <= G + 4; y++) {
                        boolean frame = Math.floorMod(a - a0 + b - b0, 4) == 0 || (a == a0 || a == a1) && (b == b0 || b == b1);
                        this.set(a, y, b, frame ? b(Blocks.STRIPPED_SPRUCE_LOG) : b(Blocks.GLASS));
                    }
                } else {
                    boolean water = (a - a0) % 4 == 2;
                    this.set(a, G, b, water ? b(Blocks.WATER) : b(Blocks.FARMLAND).setValue(net.minecraft.world.level.block.FarmBlock.MOISTURE, 7));
                    if (!water && b > b0 + 1 && b < b1 - 1) {
                        Block crop = new Block[] {Blocks.WHEAT, Blocks.CARROTS, Blocks.POTATOES, Blocks.BEETROOTS}[((a - a0) / 4) % 4];
                        BlockState c = crop.defaultBlockState();
                        if (c.hasProperty(net.minecraft.world.level.block.CropBlock.AGE)) {
                            c = c.setValue(net.minecraft.world.level.block.CropBlock.AGE, 4 + this.random.nextInt(4));
                        } else if (c.hasProperty(net.minecraft.world.level.block.BeetrootBlock.AGE)) {
                            c = c.setValue(net.minecraft.world.level.block.BeetrootBlock.AGE, 2 + this.random.nextInt(2));
                        }
                        this.set(a, G + 1, b, c);
                    }
                }
                // the glass roof: a ridge down the middle
                int d = Math.min(a - a0, a1 - a);
                this.set(a, G + 5 + Math.min(d, 3), b, b(Blocks.GLASS));
            }
        }
        for (int a = a0 + 1; a < a1; a++) this.set(a, G, b0 + 1, b(Blocks.POLISHED_ANDESITE));
        this.set(72, G + 1, b0, null);
        this.set(72, G + 2, b0, null);
        this.pathTo(72, b0);
    }

    // ---------------------------------------------------------------- utilities
    private void utilities() {
        // the boiler house: tall and open inside, three boilers with pipes, a heap of coal; its chimney
        int eave = this.building(36, 36, 60, 54, 2, true, 42, b(Blocks.POLISHED_ANDESITE));
        for (int a = 37; a <= 59; a++) for (int b = 37; b <= 53; b++) this.set(a, G + 4, b, null);   // (one tall room)
        for (int i = 0; i < 3; i++) {
            int a = 40 + i * 6;
            this.fill(a, G + 1, 44, a + 2, G + 3, 47, b(Blocks.IRON_BLOCK));
            this.set(a + 1, G + 4, 45, b(Blocks.CAULDRON));
            for (int y = G + 4; y < eave - 1; y++) this.set(a + 1, y, 46, line(Blocks.IRON_BARS, true));
            this.set(a + 1, G + 2, 43, b(Blocks.SMOOTH_STONE));               // (its firebox door)
        }
        this.fill(52, G + 1, 38, 58, G + 1, 41, b(Blocks.COAL_BLOCK));
        this.fill(54, G + 2, 38, 57, G + 2, 40, b(Blocks.COAL_BLOCK));
        this.fill(56, G, 50, 59, G + 34, 53, b(Blocks.BRICKS));                     // the chimney
        this.fill(55, G + 32, 49, 60, G + 32, 54, b(Blocks.BRICKS));
        this.fill(57, G + 1, 51, 58, G + 34, 52, null);
        this.fill(57, G, 51, 58, G, 52, b(Blocks.MAGMA_BLOCK));
        // the water tower: four legs, braced, a round timber tank with a conical roof, a ladder up
        int ca = 72, cb = 44;
        for (int[] leg : new int[][] {{-3, -3}, {3, -3}, {-3, 3}, {3, 3}}) {
            for (int y = G + 1; y <= G + 17; y++) this.set(ca + leg[0], y, cb + leg[1], b(Blocks.SPRUCE_LOG));
        }
        for (int i = -2; i <= 2; i++) {
            for (int y : new int[] {G + 6, G + 12}) {
                this.set(ca + i, y, cb - 3, line(Blocks.SPRUCE_FENCE, true));
                this.set(ca + i, y, cb + 3, line(Blocks.SPRUCE_FENCE, true));
                this.set(ca - 3, y, cb + i, line(Blocks.SPRUCE_FENCE, false));
                this.set(ca + 3, y, cb + i, line(Blocks.SPRUCE_FENCE, false));
            }
        }
        for (int da = -5; da <= 5; da++) {
            for (int db = -5; db <= 5; db++) {
                double r = Math.sqrt(da * da + db * db);
                if (r > 5.3) continue;
                this.set(ca + da, G + 18, cb + db, b(Blocks.SPRUCE_PLANKS));
                for (int y = G + 19; y <= G + 24; y++) {
                    this.set(ca + da, y, cb + db, r > 4.3 ? (y == G + 19 || y == G + 24 ? b(Blocks.STRIPPED_SPRUCE_LOG) : b(Blocks.SPRUCE_PLANKS)) : b(Blocks.WATER));
                }
                int cone = (int) Math.round((5.3 - r) * 0.8);
                this.set(ca + da, G + 25 + cone, cb + db, b(Blocks.SPRUCE_PLANKS));
                for (int y = G + 25; y < G + 25 + cone; y++) this.set(ca + da, y, cb + db, b(Blocks.SPRUCE_PLANKS));
            }
        }
        for (int y = G + 1; y <= G + 17; y++) {
            this.set(ca - 3, y, cb - 4, Blocks.LADDER.defaultBlockState().setValue(net.minecraft.world.level.block.LadderBlock.FACING, IN_B));
        }
        // the generator shed: generators, cables
        this.building(62, 58, 82, 72, 1, true, 68, b(Blocks.SMOOTH_STONE));
        for (int a = 65; a <= 79; a += 5) {
            this.fill(a, G + 1, 64, a + 2, G + 2, 66, b(Blocks.IRON_BLOCK));
            this.set(a + 1, G + 3, 65, b(Blocks.WAXED_COPPER_BLOCK));
            this.set(a + 1, G + 1, 63, b(Blocks.LEVER));
            for (int y = G + 3; y <= G + 5; y++) this.set(a + 1, y, 70, b(Blocks.CHAIN));
        }
        // the coal yard: heaps of coal on gravel, behind a low wall
        for (int a = 36; a <= 56; a++) {
            for (int b = 60; b <= 76; b++) {
                boolean edge = a == 36 || a == 56 || b == 60 || b == 76;
                this.set(a, G, b, b(Blocks.GRAVEL));
                if (edge && !(b == 60 && Math.abs(a - 46) <= 1)) this.set(a, G + 1, b, b(Blocks.STONE_BRICK_WALL));
                double heap = 3 - 0.5 * Math.sqrt((a - 44) * (a - 44) + (b - 68) * (b - 68));
                for (int y = 1; y <= heap; y++) this.set(a, G + y, b, b(Blocks.COAL_BLOCK));
            }
        }
        this.pathTo(46, 60);
    }
}
