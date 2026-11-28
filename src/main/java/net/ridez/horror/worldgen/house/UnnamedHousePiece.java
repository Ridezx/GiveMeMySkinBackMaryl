package net.ridez.horror.worldgen.house;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.ridez.horror.block.ModBlocks;
import net.ridez.horror.block.custom.ToyGunMountBlock;
import net.ridez.horror.item.ModItems;
import net.ridez.horror.worldgen.compound.CodePiece;
import net.ridez.horror.worldgen.compound.ModStructures;

// The unnamed man's house (only one in a world, built near the world's spawn the first time anyone joins: see
// UnnamedHouse), built block by block. Two interiors behind the
// same outside: NORMAL first (a warm family house, the child's view), GRIEF once every side character's quest line is
// done (the Dilapidated Building: the house hollowed out and dark, and under it, one below the other, a floor for each
// stage of grief to go down through).
// In its own frame: x across (0..26), z from the front gate (0) to the back (26), y up from under the basement (0);
// the grief floors go down below that, to -BELOW (getWorldY counts from there).
//  - The house: x 3..23, z 6..22; the ground floor at G, then floors at F[1], F[2] and the attic at F[3]; a
//    belvedere (a little room with windows all round) on the ridge, its floor at TOWER; the chimney on the east side.
//  - The stairs: a switchback in the west end (x 4..7, steps z 9..12): flight A (x 4..5) climbs south from a floor
//    at y = G or F[2], flight B (x 6..7) climbs north from the basement or F[1]; a ladder from the attic to the tower.
//  - NORMAL: the basement bedroom; the ground floor's foyer, dining room, kitchen, WC and the living room (the
//    fireplace on the east wall, his chair facing it with its back to the room, the Toy Gun's trophy mount on the west
//    wall); upstairs the bathroom, the bedroom and the sewing room; above that the study and the guest room; the attic's
//    clutter; the belvedere's bench.
//  - GRIEF: above ground, no floors left: one dark, empty, hollow shell up to the roof (its walls lined, so no light
//    comes in at the windows), rubble and cobwebs, chains hanging down. The stairs in the floor lead down, and from each
//    floor below the next flight goes on down (the same switchback, LAYERS): Denial where the bedroom was (the child's
//    things under sheets, mirrors that don't reflect on every wall), Anger (everything broken, holes in the floor),
//    Bargaining (the Skin Loom Room: looms, people on the walls, skin sprayed everywhere), Depression (open and empty, its
//    floor under Tar, his chair in the middle: where he stands up and touches the player), Acceptance at the bottom
//    (clean and quiet, his chair). All dark, but for Acceptance.
public class UnnamedHousePiece extends CodePiece {
    public static final int WIDTH = 27, DEPTH = 27, HEIGHT = 40;
    public static final int NORMAL = 0, GRIEF = 1;
    static final int G = 6, TOWER = 31;
    static final int[] F = {G, 11, 16, 21};
    // where a player starts (in the basement bedroom), and the spot outside the gate the world's spawn moves to
    static final int[] START = {14, 2, 15}, FRONT = {11, G + 1, 0};
    // the grief floors, top to bottom: Denial, Anger, Bargaining, Depression, Acceptance; and how far below 0 they reach
    static final int[] LAYERS = {1, -4, -9, -14, -19};
    private static final int BELOW = 21;

    private static final BlockState WALL = Blocks.SPRUCE_PLANKS.defaultBlockState();
    private static final BlockState TRIM = Blocks.DARK_OAK_PLANKS.defaultBlockState();
    private static final BlockState INNER = Blocks.OAK_PLANKS.defaultBlockState();
    private static final BlockState FOUNDATION = Blocks.STONE_BRICKS.defaultBlockState();
    private static final Block ROOF = Blocks.DEEPSLATE_TILE_STAIRS;
    private static final BlockState ROOF_FILL = Blocks.DEEPSLATE_TILES.defaultBlockState();

    public UnnamedHousePiece(RandomSource pRandom, int pX, int pZ) {
        super(ModStructures.unnamed_house_piece.get(), pX, 64, pZ, WIDTH, HEIGHT + BELOW, DEPTH, getRandomHorizontalDirection(pRandom));
    }

    // (y 0 is BELOW blocks up from the bottom of the piece)
    @Override
    protected int getWorldY(int pY) {
        return super.getWorldY(pY + BELOW);
    }

    public UnnamedHousePiece(CompoundTag pTag) {
        super(ModStructures.unnamed_house_piece.get(), pTag);
    }

    BlockPos worldAt(int[] pLocal) {
        return this.getWorldPos(pLocal[0], pLocal[1], pLocal[2]);
    }

    // The way into the house from the gate (towards the back), as it lies in the world.
    Direction inward() {
        return this.turned(Direction.SOUTH);
    }

    @Override
    public void postProcess(WorldGenLevel pLevel, StructureManager pStructures, ChunkGenerator pGenerator, RandomSource pRandom,
                            BoundingBox pBox, ChunkPos pChunk, BlockPos pPivot) {
        if (!this.updateAverageGroundHeight(pLevel, pBox, -G - 1 - BELOW)) {   // (the ground floor level with the ground)
            return;
        }
        HouseData data = pLevel.getServer() != null ? HouseData.get(pLevel.getServer()) : null;
        if (data != null) {
            data.found(this, pLevel.getServer());
        }
        this.begin(pLevel, pBox);
        this.site();
        this.shell();
        this.interior(data != null ? data.version() : NORMAL);
    }

    // Builds the whole house in a loaded world, levelled to the ground there (see UnnamedHouse.ensure).
    // the parts of building it, for the loading screen's count (UnnamedHouse.ensure does the first, finding a spot)
    static final int PHASES = 5;

    void buildAt(ServerLevel pLevel) {
        BoundingBox all = this.getBoundingBox();
        int chunks = ((all.maxX() >> 4) - (all.minX() >> 4) + 1) * ((all.maxZ() >> 4) - (all.minZ() >> 4) + 1), loaded = 0;
        for (int cx = all.minX() >> 4; cx <= all.maxX() >> 4; cx++) {
            for (int cz = all.minZ() >> 4; cz <= all.maxZ() >> 4; cz++) {
                net.ridez.horror.worldgen.LoadingStatus.count(1, PHASES, ++loaded, chunks);
                pLevel.getChunk(cx, cz);
            }
        }
        this.updateAverageGroundHeight(pLevel, all, -G - 1 - BELOW);
        all = this.getBoundingBox();
        this.begin(pLevel, all);
        net.ridez.horror.worldgen.LoadingStatus.count(2, PHASES, 1, 3);
        this.site();
        net.ridez.horror.worldgen.LoadingStatus.count(2, PHASES, 2, 3);
        this.shell();
        net.ridez.horror.worldgen.LoadingStatus.count(3, PHASES, 0, 1);
        this.interior(NORMAL);
        this.joinUp(pLevel, all, true);
    }

    // ---- the opening's places (world positions): the front door, the living room's wide doorway (where the opening
    // cutscene plays), and the invisible barrier across the first step of the stairs up from the ground floor
    java.util.List<BlockPos> frontDoor() {
        return java.util.List.of(this.getWorldPos(11, G + 1, 6).immutable(), this.getWorldPos(11, G + 2, 6).immutable());
    }

    net.minecraft.world.phys.AABB livingDoorway() {
        return new net.minecraft.world.phys.AABB(this.getWorldPos(14, G + 1, 9)).minmax(new net.minecraft.world.phys.AABB(this.getWorldPos(14, G + 3, 10)));
    }

    java.util.List<BlockPos> stairBarrier() {
        java.util.List<BlockPos> out = new java.util.ArrayList<>();
        for (int x = AX; x <= AX + 1; x++) for (int y = G + 2; y <= G + 5; y++) out.add(this.getWorldPos(x, y, 9).immutable());
        return out;
    }

    void placeStairBarrier(ServerLevel pLevel) {
        for (BlockPos p : this.stairBarrier()) pLevel.setBlock(p, ModBlocks.avolition_barrier.get().defaultBlockState(), 2);
    }

    void removeStairBarrier(ServerLevel pLevel) {
        for (BlockPos p : this.stairBarrier()) {
            if (pLevel.getBlockState(p).is(ModBlocks.avolition_barrier.get())) pLevel.setBlock(p, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
        }
    }

    // panes, fences and stairs joined up with what's round them, as worldgen does
    private void joinUp(ServerLevel pLevel, BoundingBox pAll) {
        this.joinUp(pLevel, pAll, false);
    }

    private void joinUp(ServerLevel pLevel, BoundingBox pAll, boolean pCount) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int x = pAll.minX(); x <= pAll.maxX(); x++) {
            if (pCount) net.ridez.horror.worldgen.LoadingStatus.count(4, PHASES, x - pAll.minX() + 1, pAll.getXSpan());
            for (int y = pAll.minY(); y <= pAll.maxY(); y++) {
                for (int z = pAll.minZ(); z <= pAll.maxZ(); z++) {
                    BlockState s = pLevel.getBlockState(at.set(x, y, z));
                    if (s.isAir()) continue;
                    BlockState shaped = Block.updateFromNeighbourShapes(s, pLevel, at);
                    if (shaped != s) pLevel.setBlock(at, shaped, 2 | 16);
                }
            }
        }
    }

    // Builds the other interior in place (the house already standing in a loaded world).
    void rebuild(ServerLevel pLevel, int pVersion) {
        BoundingBox all = this.getBoundingBox();
        AABB area = AABB.of(all);
        for (Entity e : pLevel.getEntities((Entity) null, area, e -> e instanceof ArmorStand || e instanceof HangingEntity
                || e instanceof net.ridez.horror.entity.custom.UnnamedManEntity)) {
            e.discard();
        }
        this.begin(pLevel, all);
        this.interior(pVersion);
        this.joinUp(pLevel, all);
    }

    // ---------------------------------------------------------------- the yard
    private void site() {
        for (int x = 0; x < WIDTH; x++) {
            for (int z = 0; z < DEPTH; z++) {
                this.air(x, G + 1, z, x, HEIGHT - 1, z);
                this.set(x, G, z, Blocks.GRASS_BLOCK);
                this.fillColumnDown(this.level, Blocks.DIRT.defaultBlockState(), x, G - 1, z, this.box);
            }
        }
        // the white picket fence round it, the gate at the front
        for (int i = 0; i < WIDTH; i++) {
            this.set(i, G + 1, 0, Blocks.BIRCH_FENCE);
            this.set(i, G + 1, DEPTH - 1, Blocks.BIRCH_FENCE);
        }
        for (int i = 0; i < DEPTH; i++) {
            this.set(0, G + 1, i, Blocks.BIRCH_FENCE);
            this.set(WIDTH - 1, G + 1, i, Blocks.BIRCH_FENCE);
        }
        this.set(11, G + 1, 0, Blocks.BIRCH_FENCE_GATE.defaultBlockState());
        // the path to the porch, flower beds either side of it
        for (int z = 0; z <= 5; z++) this.set(11, G, z, Blocks.DIRT_PATH);
        for (int x = 4; x <= 18; x++) {
            if (x >= 7 && x <= 15) continue;
            this.set(x, G + 1, 5, x % 2 == 0 ? Blocks.POPPY : Blocks.AZURE_BLUET);
        }
        // a tree out the back, a swing on it
        for (int y = G + 1; y <= G + 5; y++) this.set(21, y, 24, Blocks.OAK_LOG);
        for (int x = 19; x <= 23; x++) {
            for (int z = 23; z <= 25; z++) {
                for (int y = G + 5; y <= G + 7; y++) {
                    if (Math.abs(x - 21) + Math.abs(y - (G + 6)) < 4 && !(x == 21 && z == 24 && y <= G + 5)) {
                        this.set(x, y, z, Blocks.OAK_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true));
                    }
                }
            }
        }
        this.set(18, G + 4, 24, Blocks.OAK_FENCE);
        this.set(19, G + 4, 24, Blocks.OAK_FENCE);
        this.set(18, G + 3, 24, Blocks.CHAIN);
        this.set(18, G + 2, 24, Blocks.CHAIN);
        this.set(18, G + 1, 24, slab(Blocks.OAK_SLAB, SlabType.BOTTOM));
    }

    // ---------------------------------------------------------------- the outside (the same in both versions)
    private void shell() {
        // the foundation and basement walls, the ground floor
        this.fill(3, -BELOW, 6, 23, G - 1, 22, FOUNDATION);
        this.fill(3, G, 6, 23, G, 22, FOUNDATION);
        this.fill(4, G, 7, 22, G, 21, INNER);
        // the walls, a band of dark wood at each floor, dark posts at the corners
        for (int y = G + 1; y <= F[3]; y++) {
            BlockState s = (y == F[1] || y == F[2] || y == F[3]) ? TRIM : WALL;
            this.fill(3, y, 6, 23, y, 6, s);
            this.fill(3, y, 22, 23, y, 22, s);
            this.fill(3, y, 6, 3, y, 22, s);
            this.fill(23, y, 6, 23, y, 22, s);
        }
        for (int[] c : new int[][]{{3, 6}, {23, 6}, {3, 22}, {23, 22}}) {
            this.fill(c[0], G + 1, c[1], c[0], F[3], c[1], Blocks.STRIPPED_DARK_OAK_LOG);
        }
        // windows: two high on every floor, the tall one in the living room
        for (int floor = 0; floor < 3; floor++) {
            int y = F[floor] + 2;
            for (int x : floor == 0 ? new int[]{5, 9, 13} : new int[]{5, 9, 13, 17, 20}) this.window(x, y, 6, false);
            for (int x : new int[]{6, 10, 13, 17, 20}) this.window(x, y, 22, false);
            for (int z : new int[]{10, 18}) this.window(3, y, z, true);
            for (int z : new int[]{9, 19}) this.window(23, y, z, true);
        }
        this.fill(18, G + 1, 6, 20, G + 4, 6, pane(false));
        // the front door and the porch: a deck, posts, a railing, a roof
        this.air(11, G + 1, 6, 11, G + 2, 6);
        this.door(Blocks.SPRUCE_DOOR, 11, G + 1, 6, Direction.NORTH);
        this.fill(7, G, 2, 15, G, 5, Blocks.SPRUCE_PLANKS);
        for (int x = 7; x <= 15; x++) {
            if (x < 10 || x > 12) this.set(x, G + 1, 2, Blocks.SPRUCE_FENCE);
        }
        for (int z = 3; z <= 5; z++) {
            this.set(7, G + 1, z, Blocks.SPRUCE_FENCE);
            this.set(15, G + 1, z, Blocks.SPRUCE_FENCE);
        }
        for (int[] p : new int[][]{{7, 2}, {15, 2}}) this.fill(p[0], G + 2, p[1], p[0], G + 3, p[1], Blocks.SPRUCE_FENCE);
        this.fill(6, G + 4, 1, 16, G + 4, 5, slab(Blocks.DARK_OAK_SLAB, SlabType.BOTTOM));
        this.set(11, G + 3, 5, lantern(true));
        this.set(11, G, 2, Blocks.SPRUCE_PLANKS);
        // the roof: a ridge along x, overhanging a block all round
        for (int k = 0; k <= 8; k++) {
            int y = F[3] + 1 + k;
            this.fill(2, y, 5 + k, 24, y, 5 + k, stairs(ROOF, Direction.SOUTH));
            this.fill(2, y, 23 - k, 24, y, 23 - k, stairs(ROOF, Direction.NORTH));
            if (6 + k <= 22 - k) {
                this.fill(3, y, 6 + k, 23, y, 6 + k, ROOF_FILL);
                this.fill(3, y, 22 - k, 23, y, 22 - k, ROOF_FILL);
                this.fill(3, y, 6 + k, 3, y, 22 - k, WALL);                 // (the gable ends)
                this.fill(23, y, 6 + k, 23, y, 22 - k, WALL);
            }
        }
        this.fill(2, F[3] + 10, 14, 24, F[3] + 10, 14, slab(Blocks.DEEPSLATE_TILE_SLAB, SlabType.BOTTOM));
        for (int x : new int[]{3, 23}) this.fill(x, F[3] + 3, 13, x, F[3] + 4, 15, pane(true));
        // the belvedere on the ridge
        for (int y = F[3] + 6; y <= TOWER + 3; y++) {
            BlockState s = y == TOWER ? TRIM : WALL;
            this.fill(10, y, 11, 16, y, 11, s);
            this.fill(10, y, 17, 16, y, 17, s);
            this.fill(10, y, 11, 10, y, 17, s);
            this.fill(16, y, 11, 16, y, 17, s);
        }
        for (int[] c : new int[][]{{10, 11}, {16, 11}, {10, 17}, {16, 17}}) {
            this.fill(c[0], F[3] + 6, c[1], c[0], TOWER + 3, c[1], Blocks.STRIPPED_DARK_OAK_LOG);
        }
        this.fill(12, TOWER + 1, 11, 14, TOWER + 2, 11, pane(false));
        this.fill(12, TOWER + 1, 17, 14, TOWER + 2, 17, pane(false));
        this.fill(10, TOWER + 1, 13, 10, TOWER + 2, 15, pane(true));
        this.fill(16, TOWER + 1, 13, 16, TOWER + 2, 15, pane(true));
        for (int i = 0; i <= 3; i++) {                                     // its little hipped roof
            int y = TOWER + 4 + i, x0 = 9 + i, x1 = 17 - i, z0 = 10 + i, z1 = 18 - i;
            this.fill(x0, y, z0, x1, y, z0, stairs(ROOF, Direction.SOUTH));
            this.fill(x0, y, z1, x1, y, z1, stairs(ROOF, Direction.NORTH));
            this.fill(x0, y, z0 + 1, x0, y, z1 - 1, stairs(ROOF, Direction.EAST));
            this.fill(x1, y, z0 + 1, x1, y, z1 - 1, stairs(ROOF, Direction.WEST));
            if (x0 + 1 <= x1 - 1) this.fill(x0 + 1, y, z0 + 1, x1 - 1, y, z1 - 1, ROOF_FILL);
        }
        this.set(13, TOWER + 8, 14, Blocks.LIGHTNING_ROD);
        // the chimney, smoking
        this.fill(24, G, 13, 25, F[3] + 12, 15, Blocks.BRICKS);
        this.set(24, F[3] + 13, 14, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.SIGNAL_FIRE, true));
        this.set(25, F[3] + 13, 14, Blocks.BRICK_SLAB);
    }

    private void window(int x, int y, int z, boolean pAlongZ) {
        this.fill(x, y, z, x, y + 1, z, pane(pAlongZ));
    }

    // ---------------------------------------------------------------- the basement: the child's bedroom
    // A child's room in a basement that's seen better days: sky-blue walls over a white skirting, bare stone showing
    // through in patches, a pipe along the ceiling, cobwebs in the corners; lit only by candles, dim and warm.
    private void basement() {
        this.air(4, 2, 7, 22, G - 1, 21);
        this.fill(4, 1, 7, 22, 1, 21, Blocks.SPRUCE_PLANKS);
        for (int y = 2; y <= G - 1; y++) {
            for (int i = 3; i <= 23; i++) {
                this.set(i, y, 6, this.basementWall(i, y, 6));
                this.set(i, y, 22, this.basementWall(i, y, 22));
            }
            for (int i = 7; i <= 21; i++) {
                this.set(3, y, i, this.basementWall(3, y, i));
                this.set(23, y, i, this.basementWall(23, y, i));
            }
        }
        this.fill(4, G - 1, 7, 22, G - 1, 7, Blocks.CHAIN.defaultBlockState()           // (a pipe along the ceiling)
                .setValue(net.minecraft.world.level.block.ChainBlock.AXIS, Direction.Axis.X));
        for (int[] c : new int[][]{{4, 7}, {22, 7}, {4, 21}, {22, 21}, {14, 21}}) this.set(c[0], G - 1, c[1], Blocks.COBWEB);
        this.flight(1, false);
        // the boiler room in the corner, walled off: the furnace, the water heater, boxes, one bulb
        this.fill(4, 2, 16, 9, G - 1, 16, FOUNDATION);
        this.fill(9, 2, 17, 9, G - 1, 21, FOUNDATION);
        this.door(Blocks.SPRUCE_DOOR, 5, 2, 16, Direction.NORTH);
        this.set(4, 2, 21, facing(Blocks.FURNACE, Direction.NORTH));
        this.set(5, 2, 21, Blocks.CAULDRON);
        this.set(5, 3, 21, Blocks.LIGHTNING_ROD);
        this.set(8, 2, 21, Blocks.BARREL);
        this.set(8, 3, 21, Blocks.BARREL);
        this.set(8, 2, 20, Blocks.BARREL);
        this.set(6, G - 1, 19, ModBlocks.dim_lantern.get().defaultBlockState()   // (turned down low)
                .setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
        // the rug in the middle, squares of colour, worn at one edge
        Block[] rug = {Blocks.RED_CARPET, Blocks.YELLOW_CARPET, Blocks.LIME_CARPET, Blocks.LIGHT_BLUE_CARPET};
        for (int x = 11; x <= 18; x++) {
            for (int z = 11; z <= 18; z++) {
                if (z == 18 && this.noise(x, 2, z, 30) < 0.4) continue;
                this.set(x, 2, z, rug[((x - 11) / 2 + (z - 11) / 2) % 4]);
            }
        }
        // the bed against the back wall, a nightstand with candles, the toy chest at its foot
        this.bed(21, 2, 20, Direction.SOUTH, Blocks.LIGHT_BLUE_BED);
        this.set(22, 2, 21, Blocks.SPRUCE_PLANKS);
        this.set(22, 3, 21, this.candles(3));
        this.glow(22, 4, 21, 11);                                              // (each candle a little brighter)
        this.set(21, 2, 19, facing(Blocks.CHEST, Direction.NORTH));
        // the desk and its chair, the shelves of toys and books
        this.fill(14, 2, 21, 16, 2, 21, slab(Blocks.SPRUCE_SLAB, SlabType.TOP));
        this.set(15, 2, 20, this.chair(Blocks.SPRUCE_STAIRS, Direction.SOUTH));
        this.set(14, 3, 21, this.candles(2));
        this.glow(14, 4, 21, 8);
        this.set(16, 3, 21, Blocks.POTTED_RED_TULIP);
        for (int z = 8; z <= 12; z++) {
            this.set(22, 2, z, Blocks.BOOKSHELF);
            this.set(22, 3, z, z % 2 == 0 ? Blocks.BOOKSHELF.defaultBlockState() : (z == 9 ? this.candles(2) : Blocks.AIR.defaultBlockState()));
        }
        this.glow(22, 4, 9, 8);
        // toys: the Speedy Car on the rug, a train track round the corner, the little table
        this.set(13, 2, 12, ModBlocks.speedy_car.get().defaultBlockState());
        this.rails(16, 8, 18, 10);
        this.set(10, 2, 9, Blocks.BIRCH_FENCE);
        this.set(10, 3, 9, this.candles(3));                                   // (candles on the little table by the stairs)
        this.glow(10, 4, 9, 11);
        this.set(11, 2, 9, this.chair(Blocks.BIRCH_STAIRS, Direction.WEST));
        // pennants on the walls
        Block[] flags = {Blocks.RED_WALL_BANNER, Blocks.YELLOW_WALL_BANNER, Blocks.LIME_WALL_BANNER, Blocks.BLUE_WALL_BANNER};
        for (int i = 0; i < 4; i++) this.set(11 + i * 3, 4, 7, facing(flags[i], Direction.SOUTH));
    }

    // the basement's walls: painted blue over a white skirting, the stone behind showing through here and there
    private BlockState basementWall(int x, int y, int z) {
        double n = this.noise(x, y, z, 31);
        if (n < 0.12) return (n < 0.05 ? Blocks.CRACKED_STONE_BRICKS : Blocks.STONE_BRICKS).defaultBlockState();
        return (y == 2 ? Blocks.WHITE_TERRACOTTA : Blocks.LIGHT_BLUE_TERRACOTTA).defaultBlockState();
    }

    // a little oval of rail on the floor (a toy train track) inside x0..x1, z0..z1, at y 2
    private void rails(int x0, int z0, int x1, int z1) {
        net.minecraft.world.level.block.state.properties.EnumProperty<net.minecraft.world.level.block.state.properties.RailShape> shape = net.minecraft.world.level.block.RailBlock.SHAPE;
        BlockState rail = Blocks.RAIL.defaultBlockState();
        for (int x = x0 + 1; x < x1; x++) {
            this.set(x, 2, z0, rail.setValue(shape, net.minecraft.world.level.block.state.properties.RailShape.EAST_WEST));
            this.set(x, 2, z1, rail.setValue(shape, net.minecraft.world.level.block.state.properties.RailShape.EAST_WEST));
        }
        for (int z = z0 + 1; z < z1; z++) {
            this.set(x0, 2, z, rail.setValue(shape, net.minecraft.world.level.block.state.properties.RailShape.NORTH_SOUTH));
            this.set(x1, 2, z, rail.setValue(shape, net.minecraft.world.level.block.state.properties.RailShape.NORTH_SOUTH));
        }
        this.set(x0, 2, z0, rail.setValue(shape, net.minecraft.world.level.block.state.properties.RailShape.SOUTH_EAST));
        this.set(x1, 2, z0, rail.setValue(shape, net.minecraft.world.level.block.state.properties.RailShape.SOUTH_WEST));
        this.set(x0, 2, z1, rail.setValue(shape, net.minecraft.world.level.block.state.properties.RailShape.NORTH_EAST));
        this.set(x1, 2, z1, rail.setValue(shape, net.minecraft.world.level.block.state.properties.RailShape.NORTH_WEST));
    }

    // ---------------------------------------------------------------- the floors
    private void interior(int pVersion) {
        // clear everything inside the walls, the attic under the roof and the belvedere
        this.air(4, G + 1, 7, 22, F[3] - 1, 21);
        for (int k = 0; k <= 7; k++) this.air(4, F[3] + 1 + k, 7 + k, 22, F[3] + 1 + k, 21 - k);
        this.air(11, F[3] + 5, 12, 15, TOWER + 3, 16);
        this.air(22, G + 1, 12, 22, G + 4, 16);
        this.set(23, G + 1, 14, WALL);
        this.set(23, G + 2, 14, WALL);
        if (pVersion == GRIEF) {
            this.hollow();
            this.descent();
            return;
        }
        // underground, solid again (as if the grief floors were never there); the bedroom
        this.fill(3, -BELOW, 6, 23, 0, 22, FOUNDATION);
        this.fill(4, G, 7, 22, G, 21, INNER);
        this.basement();
        // the floors between, and the stairs up through them
        for (int i = 1; i <= 3; i++) this.fill(4, F[i], 7, 22, F[i], 21, INNER);
        this.fill(11, TOWER, 12, 15, TOWER, 16, INNER);
        this.air(13, TOWER, 14, 13, TOWER, 14);
        for (int i = 0; i < 3; i++) this.flight(F[i], i % 2 == 0);
        // the ladder from the attic to the belvedere, up a post
        this.fill(13, F[3] + 1, 15, 13, TOWER - 1, 15, Blocks.DARK_OAK_LOG);
        this.fill(13, F[3] + 1, 14, 13, TOWER, 14, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH));
        this.groundFloor();
        this.firstFloor();
        this.secondFloor();
        this.attic();
        this.belvedere();
    }

    // The stairwell is a switchback at the west end (x 4..8, z 8..13): flight A (x 4..5) climbs south, flight B (x 7..8)
    // climbs north, with a wall between them (x 6). A flight of five steps up from the floor at y, its last step set
    // into the floor above (so it meets that floor flush); the floor above opened over it, a rail along the open end of
    // that opening, and a rail along the wall's line in case nothing stands there on the floor above.
    private static final int AX = 4, BX = 7, SPINE = 6;

    private void flight(int y, boolean pA) {
        int x = pA ? AX : BX;
        Direction up = pA ? Direction.SOUTH : Direction.NORTH;
        for (int i = 0; i <= 4; i++) {
            int z = pA ? 9 + i : 12 - i;
            this.fill(x, y + 1 + i, z, x + 1, y + 1 + i, z, stairs(Blocks.DARK_OAK_STAIRS, up));
            if (i > 0) this.fill(x, y + 1, z, x + 1, y + i, z, TRIM);
        }
        this.air(x, y + 5, 9, x + 1, y + 5, 12);
        int rail = pA ? 8 : 13;
        this.fill(x, y + 6, rail, x + 1, y + 6, rail, Blocks.DARK_OAK_FENCE);
        this.fill(SPINE, y + 1, 9, SPINE, y + 4, 12, TRIM);
        this.fill(SPINE, y + 6, 9, SPINE, y + 6, 12, Blocks.DARK_OAK_FENCE);
        this.set(SPINE, y + 6, rail, Blocks.DARK_OAK_FENCE);               // (the corner, so the rails join up)
    }

    // the stair hall's wall, and the rooms' partitions on every floor: the east rooms (x 15..22), the back west room
    // (x 10..13, z 17..21, its door at x 11) and the small room in the corner (x 4..8, z 17..21, its door at x 5)
    private void partitions(int y) {
        int top = y + 4;
        this.fill(9, y + 1, 9, 9, top, 13, INNER);                        // (beside the stairs)
        this.fill(14, y + 1, 7, 14, top, 21, INNER);
        this.fill(10, y + 1, 16, 13, top, 16, INNER);
        this.fill(4, y + 1, 16, 8, top, 16, INNER);
        this.fill(9, y + 1, 16, 9, top, 21, INNER);
        this.air(11, y + 1, 16, 11, y + 2, 16);
        this.air(5, y + 1, 16, 5, y + 2, 16);
        for (int[] d : new int[][]{{11, 16}, {5, 16}}) this.set(d[0], y + 3, d[1], Blocks.STRIPPED_OAK_LOG.defaultBlockState()
                .setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));          // (a lintel over each door)
    }

    // a stair as a chair: its back away from where whoever sits in it looks
    private BlockState chair(Block pStairs, Direction pLooks) {
        return stairs(pStairs, pLooks.getOpposite());
    }

    // an invisible light (a light block) of the given level: the basement's candles each give 2 more than a candle does
    private void glow(int x, int y, int z, int pLevel) {
        this.set(x, y, z, Blocks.LIGHT.defaultBlockState().setValue(net.minecraft.world.level.block.LightBlock.LEVEL, pLevel));
    }

    private BlockState candles(int pCount) {
        return Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, pCount).setValue(CandleBlock.LIT, true);
    }

    // a small table: a fence with a plate on it
    private void table(int x, int y, int z, Block pFence, Block pTop) {
        this.set(x, y, z, pFence);
        this.set(x, y + 1, z, pTop);
    }

    private void groundFloor() {
        int y = G;
        this.partitions(y);
        this.air(14, y + 1, 9, 14, y + 3, 10);                            // (the wide way into the living room)
        this.set(14, y + 4, 9, TRIM);
        this.set(14, y + 4, 10, TRIM);
        // the foyer: a runner from the door, the coat stand (kept clear to walk through)
        for (int z = 7; z <= 11; z++) this.set(11, y + 1, z, Blocks.BROWN_CARPET);
        this.set(13, y + 1, 7, Blocks.SPRUCE_FENCE);
        this.set(13, y + 2, 7, Blocks.SPRUCE_FENCE);
        this.set(11, y + 4, 9, lantern(true));
        // the dining room: the table laid, its chairs round it, a lamp over it
        for (int z = 12; z <= 14; z++) {
            for (int x = 11; x <= 11; x++) {
                this.set(x, y + 1, z, Blocks.DARK_OAK_FENCE);
                this.set(x, y + 2, z, Blocks.WHITE_CARPET);
            }
            this.set(10, y + 1, z, this.chair(Blocks.DARK_OAK_STAIRS, Direction.EAST));   // (one side only: a way past)
        }
        this.set(11, y + 2, 13, this.candles(3));
        this.set(11, y + 4, 13, lantern(true));
        // the kitchen: counters round the back with the stove and the sink in them, the fridge, shelves above
        this.set(10, y + 1, 21, Blocks.BARREL);
        this.set(11, y + 1, 21, facing(Blocks.SMOKER, Direction.NORTH));
        this.set(12, y + 1, 21, Blocks.WATER_CAULDRON.defaultBlockState().setValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL, 3));
        this.set(13, y + 1, 21, Blocks.BARREL);
        for (int z = 19; z <= 20; z++) this.set(13, y + 1, z, Blocks.BARREL);
        this.set(13, y + 2, 19, Blocks.FLOWER_POT);
        this.set(13, y + 2, 20, this.candles(1));
        this.fill(10, y + 3, 21, 13, y + 3, 21, slab(Blocks.SPRUCE_SLAB, SlabType.TOP));
        this.set(10, y + 1, 17, Blocks.QUARTZ_PILLAR);                     // (the fridge, its handle)
        this.set(10, y + 2, 17, Blocks.QUARTZ_PILLAR);
        this.set(12, y + 4, 19, lantern(true));
        // the WC: a tiled floor, the toilet, a basin under a mirror
        this.fill(4, y + 1, 17, 8, y + 1, 21, Blocks.WHITE_CARPET);
        this.set(5, y + 1, 21, this.chair(Blocks.QUARTZ_STAIRS, Direction.NORTH));
        this.set(7, y + 1, 21, Blocks.WATER_CAULDRON.defaultBlockState().setValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL, 3));
        this.set(7, y + 3, 21, ModBlocks.mirror.get().defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, Direction.NORTH));
        this.set(6, y + 4, 19, lantern(true));
        this.set(5, y + 4, 14, lantern(true));
        this.livingRoom(true);
    }

    // the living room (x 15..22): the fireplace in the east wall, his chair facing it with its back to the room, the
    // rug, the curtains at the tall window, a sofa under the Toy Gun's trophy mount, a floor lamp, books
    private void livingRoom(boolean pLit) {
        int y = G;
        this.fireplace(pLit);
        boolean mirrored = this.turned(Direction.EAST) != this.turned(Direction.NORTH).getClockWise();
        this.set(19, y + 1, 14, ModBlocks.wingback_chair.get().defaultBlockState()     // (turned off square, its back to the way in)
                .setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, Direction.EAST)
                .setValue(net.ridez.horror.block.custom.WingbackChairBlock.TURN, mirrored ? 2 : 1));
        this.set(19, y + 1, 16, ModBlocks.Magic_Block.get().defaultBlockState());   // (the table beside his chair: what's put on it, he takes)
        net.ridez.horror.entity.custom.UnnamedManEntity man = net.ridez.horror.entity.ModEntities.unnamed_man.get().create(this.level.getLevel());
        if (man != null) {
            this.spawn(man, 19.5, y + 1, 14.5, Direction.EAST);   // (he settles into the chair himself)
        }
        for (int x = 20; x <= 21; x++) for (int z = 12; z <= 16; z++) this.set(x, y + 1, z, Blocks.RED_CARPET);
        for (int z = 12; z <= 16; z += 4) this.set(21, y + 1, z, Blocks.BROWN_CARPET);
        this.table(19, y + 1, 12, Blocks.SPRUCE_FENCE, Blocks.CANDLE);          // (the candle stand, on his other side)
        this.set(19, y + 2, 12, this.candles(1));
        this.fill(17, y + 1, 7, 17, y + 4, 7, Blocks.RED_WOOL);
        this.fill(21, y + 1, 7, 21, y + 4, 7, Blocks.RED_WOOL);
        this.set(15, y + 3, 18, ModBlocks.toy_gun_mount.get().defaultBlockState()
                .setValue(ToyGunMountBlock.FACING, Direction.EAST).setValue(ToyGunMountBlock.GUN, true));
        for (int z = 17; z <= 19; z++) this.set(15, y + 1, z, this.chair(Blocks.SPRUCE_STAIRS, Direction.EAST));
        this.set(15, y + 1, 16, Blocks.SPRUCE_TRAPDOOR.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH)
                .setValue(BlockStateProperties.OPEN, true));
        this.set(15, y + 1, 20, Blocks.SPRUCE_TRAPDOOR.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH)
                .setValue(BlockStateProperties.OPEN, true));
        this.set(17, y + 1, 18, slab(Blocks.DARK_OAK_SLAB, SlabType.BOTTOM));      // (the low table by the sofa)
        for (int x = 16; x <= 18; x++) for (int z = 17; z <= 19; z++) if (!(x == 17 && z == 18)) this.set(x, y + 1, z, Blocks.BROWN_CARPET);
        this.fill(22, y + 1, 19, 22, y + 1, 21, Blocks.BOOKSHELF);
        this.fill(22, y + 2, 19, 22, y + 2, 21, Blocks.BOOKSHELF);
        this.set(22, y + 3, 20, Blocks.FLOWER_POT);
        this.set(21, y + 1, 21, Blocks.SPRUCE_FENCE);                      // (the floor lamp)
        this.set(21, y + 2, 21, Blocks.SPRUCE_FENCE);
        this.set(21, y + 3, 21, Blocks.LANTERN);
        this.set(17, y + 4, 12, lantern(true));
    }

    private void fireplace(boolean pLit) {
        int y = G;
        this.fill(22, y + 1, 12, 22, F[1] - 1, 16, FOUNDATION);
        this.air(22, y + 1, 13, 22, y + 2, 15);
        this.fill(23, y + 1, 13, 23, y + 2, 15, Blocks.BRICKS);
        this.set(22, y, 14, Blocks.BRICKS);
        if (pLit) {
            this.set(22, y + 1, 14, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.FACING, Direction.WEST));
        } else {
            this.set(22, y + 1, 14, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false));
            this.set(22, y + 2, 13, Blocks.COBWEB);
        }
        this.fill(21, y + 3, 12, 21, y + 3, 16, slab(Blocks.DARK_OAK_SLAB, SlabType.TOP));   // the mantel
        this.set(21, y + 4, 12, Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.LIT, pLit));
        this.set(21, y + 4, 16, Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.LIT, pLit));
        this.set(21, y + 4, 14, Blocks.FLOWER_POT);
        this.set(21, y + 1, 12, Blocks.LIGHTNING_ROD);                    // (the fire irons)
        for (int z : new int[]{11, 17}) {                                 // (split logs stacked either side)
            this.set(22, y + 1, z, Blocks.STRIPPED_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
            this.set(22, y + 2, z, Blocks.STRIPPED_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
        }
    }

    private void firstFloor() {
        int y = F[1];
        this.partitions(y);
        this.fill(15, y + 1, 12, 22, y + 4, 12, INNER);                   // (the bathroom off the hall)
        this.air(14, y + 1, 9, 14, y + 2, 9);
        this.air(14, y + 1, 15, 14, y + 2, 15);
        // the hall: a runner, a table with flowers
        for (int z = 8; z <= 14; z++) this.set(12, y + 1, z, Blocks.RED_CARPET);
        this.set(13, y + 1, 8, slab(Blocks.SPRUCE_SLAB, SlabType.TOP));
        this.set(13, y + 2, 8, Blocks.POTTED_ALLIUM);
        this.set(11, y + 4, 11, lantern(true));
        // the bathroom: tiled floor, the tub along the front wall, the toilet, the basin under a mirror, a mat
        for (int x = 15; x <= 22; x++) for (int z = 8; z <= 11; z++) this.set(x, y + 1, z, (x + z) % 2 == 0 ? Blocks.WHITE_CARPET : Blocks.LIGHT_GRAY_CARPET);
        this.fill(18, y + 1, 7, 22, y + 1, 7, Blocks.SMOOTH_QUARTZ);
        this.fill(19, y + 1, 7, 21, y + 1, 7, Blocks.WATER_CAULDRON.defaultBlockState().setValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL, 3));
        this.set(22, y + 1, 10, this.chair(Blocks.QUARTZ_STAIRS, Direction.WEST));
        this.set(16, y + 1, 11, Blocks.WATER_CAULDRON.defaultBlockState().setValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL, 3));
        this.set(16, y + 3, 11, ModBlocks.mirror.get().defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, Direction.NORTH));
        this.set(17, y + 3, 11, Blocks.WHITE_WALL_BANNER.defaultBlockState().setValue(net.minecraft.world.level.block.WallBannerBlock.FACING, Direction.NORTH));
        this.fill(19, y + 1, 9, 21, y + 1, 9, Blocks.LIGHT_BLUE_CARPET);
        this.set(18, y + 4, 9, lantern(true));
        // the bedroom: the double bed against the back wall, nightstands, the wardrobe, her vanity, a rug
        this.bed(19, y + 1, 20, Direction.SOUTH, Blocks.RED_BED);
        this.bed(20, y + 1, 20, Direction.SOUTH, Blocks.RED_BED);
        for (int x : new int[]{18, 21}) {
            this.set(x, y + 1, 21, Blocks.SPRUCE_PLANKS);
            this.set(x, y + 2, 21, this.candles(1));
        }
        this.fill(15, y + 1, 20, 16, y + 3, 21, Blocks.DARK_OAK_PLANKS);
        this.door(Blocks.SPRUCE_DOOR, 15, y + 1, 19, Direction.NORTH);
        BlockState rightDoor = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(net.minecraft.world.level.block.DoorBlock.FACING, Direction.NORTH)
                .setValue(net.minecraft.world.level.block.DoorBlock.HINGE, net.minecraft.world.level.block.state.properties.DoorHingeSide.RIGHT);
        this.set(16, y + 1, 19, rightDoor.setValue(net.minecraft.world.level.block.DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER));
        this.set(16, y + 2, 19, rightDoor.setValue(net.minecraft.world.level.block.DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
        this.fill(15, y + 3, 19, 16, y + 3, 19, slab(Blocks.DARK_OAK_SLAB, SlabType.TOP));
        this.set(22, y + 1, 15, slab(Blocks.DARK_OAK_SLAB, SlabType.TOP));
        this.set(22, y + 2, 15, Blocks.POTTED_PINK_TULIP);
        this.set(22, y + 3, 15, ModBlocks.mirror.get().defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, Direction.WEST));
        this.set(21, y + 1, 15, this.chair(Blocks.DARK_OAK_STAIRS, Direction.EAST));
        this.fill(22, y + 1, 13, 22, y + 1, 14, Blocks.BARREL);
        for (int x = 17; x <= 21; x++) for (int z = 16; z <= 18; z++) this.set(x, y + 1, z, (x + z) % 3 == 0 ? Blocks.PINK_CARPET : Blocks.WHITE_CARPET);
        this.set(18, y + 4, 17, lantern(true));
        // the sewing room: her loom, the sewing table strewn with cloth and its chair, bolts of cloth, a dummy in a dress
        this.set(10, y + 1, 21, facing(Blocks.LOOM, Direction.NORTH));
        this.fill(11, y + 1, 21, 12, y + 1, 21, slab(Blocks.SPRUCE_SLAB, SlabType.TOP));
        this.set(11, y + 2, 21, Blocks.PINK_CARPET);
        this.set(12, y + 2, 21, Blocks.LIGHT_BLUE_CARPET);
        this.set(12, y + 1, 20, this.chair(Blocks.SPRUCE_STAIRS, Direction.SOUTH));
        Block[] bolts = {Blocks.PINK_WOOL, Blocks.WHITE_WOOL, Blocks.LIGHT_BLUE_WOOL, Blocks.YELLOW_WOOL};
        for (int i = 0; i < 4; i++) this.set(13, y + 1 + i / 2, 17 + i % 2, bolts[i]);
        this.mannequin(10, y + 1, 18, Direction.EAST, 0xC85A7E);
        this.set(11, y + 4, 19, lantern(true));
        // the laundry and linen room: the wash tub, a basket, shelves of folded linen
        this.set(4, y + 1, 21, Blocks.WATER_CAULDRON.defaultBlockState().setValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL, 2));
        this.set(4, y + 1, 20, Blocks.COMPOSTER);
        this.fill(6, y + 2, 21, 8, y + 2, 21, slab(Blocks.SPRUCE_SLAB, SlabType.TOP));
        this.fill(6, y + 1, 21, 8, y + 1, 21, Blocks.BARREL);
        Block[] linen = {Blocks.WHITE_CARPET, Blocks.LIGHT_BLUE_CARPET, Blocks.PINK_CARPET};
        for (int i = 0; i < 3; i++) this.set(6 + i, y + 3, 21, linen[i]);
        this.fill(8, y + 1, 18, 8, y + 2, 18, Blocks.SPRUCE_FENCE);        // (a drying rack, a sheet over it)
        this.set(8, y + 3, 18, Blocks.WHITE_CARPET);
        this.set(6, y + 4, 19, lantern(true));
    }

    private void secondFloor() {
        int y = F[2];
        this.partitions(y);
        this.air(14, y + 1, 10, 14, y + 2, 11);
        // the study: walls of books; his desk in the middle with its chair; a reading corner by the front windows (two
        // chairs either side of a little table, a lamp); the lectern at the end of the shelves with a book open on it; a rug
        for (int x = 15; x <= 22; x++) {
            if (x == 17 || x == 20) continue;
            this.fill(x, y + 1, 21, x, y + 3, 21, Blocks.BOOKSHELF);
        }
        for (int z = 13; z <= 21; z++) if (z != 14) this.fill(22, y + 1, z, 22, y + 3, z, Blocks.BOOKSHELF);
        this.fill(17, y + 1, 14, 19, y + 1, 14, slab(Blocks.DARK_OAK_SLAB, SlabType.TOP));
        this.set(18, y + 1, 15, this.chair(Blocks.DARK_OAK_STAIRS, Direction.NORTH));
        this.set(17, y + 2, 14, this.candles(2));
        this.set(19, y + 2, 14, Blocks.FLOWER_POT);
        this.set(19, y + 1, 9, this.chair(Blocks.SPRUCE_STAIRS, Direction.EAST));
        this.set(21, y + 1, 9, this.chair(Blocks.SPRUCE_STAIRS, Direction.WEST));
        this.table(20, y + 1, 9, Blocks.SPRUCE_FENCE, Blocks.CANDLE);
        this.set(20, y + 2, 9, this.candles(1));
        this.set(16, y + 1, 20, facing(Blocks.LECTERN, Direction.NORTH));
        for (int x = 16; x <= 20; x++) for (int z = 16; z <= 19; z++) this.set(x, y + 1, z, (x + z) % 2 == 0 ? Blocks.GREEN_CARPET : Blocks.BROWN_CARPET);
        this.set(18, y + 4, 11, lantern(true));
        this.set(18, y + 4, 18, lantern(true));
        // the hall
        for (int z = 8; z <= 14; z++) this.set(12, y + 1, z, Blocks.GREEN_CARPET);
        this.set(11, y + 4, 11, lantern(true));
        // the guest room: the bed against the back wall, a nightstand, a dresser, a chest at its foot
        this.bed(12, y + 1, 20, Direction.SOUTH, Blocks.WHITE_BED);
        this.set(13, y + 1, 21, Blocks.SPRUCE_PLANKS);
        this.set(13, y + 2, 21, this.candles(1));
        this.set(10, y + 1, 21, Blocks.BARREL);
        this.set(10, y + 2, 21, Blocks.POTTED_WHITE_TULIP);
        this.set(12, y + 1, 19, facing(Blocks.CHEST, Direction.NORTH));
        this.set(11, y + 4, 18, lantern(true));
        // the box room: boxes and crates put away
        for (int[] p : new int[][]{{4, 21}, {5, 21}, {4, 20}, {8, 21}}) this.set(p[0], y + 1, p[1], Blocks.BARREL);
        this.set(4, y + 2, 21, Blocks.BARREL);
        this.set(7, y + 1, 21, facing(Blocks.CHEST, Direction.NORTH));
        this.set(6, y + 4, 19, lantern(true));
    }

    private void attic() {
        int y = F[3];
        for (int[] p : new int[][]{{10, 9}, {11, 9}, {10, 10}, {20, 18}, {21, 18}, {21, 17}, {17, 9}}) {
            this.set(p[0], y + 1, p[1], Blocks.BARREL);
        }
        this.set(11, y + 2, 9, Blocks.BARREL);
        this.set(11, y + 3, 9, Blocks.LANTERN);                            // (an old lantern left on a box)
        this.set(18, y + 1, 18, facing(Blocks.CHEST, Direction.NORTH));
        this.set(19, y + 1, 9, Blocks.WHITE_WOOL);                        // (an old crib under a sheet)
        this.set(19, y + 2, 9, Blocks.WHITE_CARPET);
        this.set(10, y + 1, 18, Blocks.SPRUCE_FENCE);                      // (a rocking horse)
        this.set(10, y + 2, 18, stairs(Blocks.SPRUCE_STAIRS, Direction.EAST));
        for (int[] c : new int[][]{{5, 7, 13}, {5, 7, 14}, {6, 7, 14}, {5, 6, 12}, {21, 7, 14}, {20, 7, 14}, {21, 7, 15}, {21, 6, 16}}) {
            this.set(c[0], y + c[1], c[2], Blocks.COBWEB);                // (clusters up under the ridge)
        }
    }

    private void belvedere() {
        int y = TOWER;
        this.set(11, y + 1, 12, this.chair(Blocks.SPRUCE_STAIRS, Direction.SOUTH));
        this.set(12, y + 1, 12, this.chair(Blocks.SPRUCE_STAIRS, Direction.SOUTH));
        this.set(15, y + 1, 16, Blocks.POTTED_RED_TULIP);
        this.set(11, y + 1, 16, Blocks.POTTED_OXEYE_DAISY);
        this.table(15, y + 1, 12, Blocks.SPRUCE_FENCE, Blocks.SPRUCE_PRESSURE_PLATE);
        this.set(13, y + 3, 15, lantern(true));
    }

    // ---------------------------------------------------------------- the grief stages
    // Above ground: hollowed out. No floors, nothing left in it, the walls lined inside so it's dark, rubble on the
    // ground floor, chains hanging from the roof, the stairs down in the floor.
    private void hollow() {
        BlockState lining = Blocks.DARK_OAK_PLANKS.defaultBlockState();
        for (int y = G + 1; y <= F[3]; y++) {
            this.fill(4, y, 7, 22, y, 7, lining);
            this.fill(4, y, 21, 22, y, 21, lining);
            this.fill(4, y, 7, 4, y, 21, lining);
            this.fill(22, y, 7, 22, y, 21, lining);
        }
        for (int k = 0; k <= 7; k++) {                                     // (the attic's gable windows)
            int y = F[3] + 1 + k;
            this.fill(4, y, 7 + k, 4, y, 21 - k, lining);
            this.fill(22, y, 7 + k, 22, y, 21 - k, lining);
        }
        for (int y = TOWER + 1; y <= TOWER + 2; y++) {                     // (the belvedere's windows)
            this.fill(11, y, 12, 15, y, 12, lining);
            this.fill(11, y, 16, 15, y, 16, lining);
            this.fill(11, y, 12, 11, y, 16, lining);
            this.fill(15, y, 12, 15, y, 16, lining);
        }
        this.fill(5, G, 8, 21, G, 20, lining);
        for (int x = 5; x <= 21; x++) {
            for (int z = 8; z <= 20; z++) {
                if (x <= 9 && z >= 7 && z <= 14) continue;
                double n = this.noise(x, G, z, 21);
                if (n < 0.08) this.set(x, G + 1, z, Blocks.GRAVEL);
                else if (n < 0.14) this.set(x, G + 1, z, Blocks.COBBLESTONE_SLAB);
                else if (n < 0.17) this.set(x, G + 1, z, Blocks.COBWEB);
            }
        }
        for (int[] c : new int[][]{{10, 11}, {16, 16}, {19, 10}, {12, 18}}) {   // chains hanging out of the dark
            int len = 6 + (int) (this.noise(c[0], 0, c[1], 22) * 8);
            for (int k = 0; k < len; k++) this.set(c[0], F[3] + 5 - k, c[1], Blocks.CHAIN);
        }
        for (int[] c : new int[][]{{5, 8}, {21, 8}, {5, 20}, {21, 20}}) this.set(c[0], F[3] - 1, c[1], Blocks.COBWEB);
    }

    // Below: a floor for each stage, one under the other, each reached by a flight down from the one above.
    private void descent() {
        for (int f : LAYERS) {
            this.air(4, f + 1, 7, 22, f + 4, 21);
            this.fill(4, f, 7, 22, f, 21, Blocks.DARK_OAK_PLANKS);
            this.fill(3, f + 1, 6, 23, f + 4, 6, FOUNDATION);
            this.fill(3, f + 1, 22, 23, f + 4, 22, FOUNDATION);
            this.fill(3, f + 1, 6, 3, f + 4, 22, FOUNDATION);
            this.fill(23, f + 1, 6, 23, f + 4, 22, FOUNDATION);
            this.fill(9, f + 1, 9, 9, f + 4, 13, TRIM);                  // (the wall beside the stairs)
        }
        this.flight(1, false);                                             // (from Denial up to the ground floor)
        for (int i = 0; i + 1 < LAYERS.length; i++) this.flight(LAYERS[i + 1], i % 2 == 0);
        this.denial(LAYERS[0]);
        this.anger(LAYERS[1]);
        this.bargaining(LAYERS[2]);
        this.depression(LAYERS[3]);
        this.acceptance(LAYERS[4]);
    }

    // Denial, where the bedroom was: the child's things under dust sheets, mirrors that don't reflect on every wall
    private void denial(int y) {
        this.fill(3, y + 1, 6, 23, y + 4, 6, Blocks.LIGHT_GRAY_TERRACOTTA);
        this.fill(3, y + 1, 22, 23, y + 4, 22, Blocks.LIGHT_GRAY_TERRACOTTA);
        this.fill(3, y + 1, 6, 3, y + 4, 22, Blocks.LIGHT_GRAY_TERRACOTTA);
        this.fill(23, y + 1, 6, 23, y + 4, 22, Blocks.LIGHT_GRAY_TERRACOTTA);
        BlockState sheet = Blocks.WHITE_WOOL.defaultBlockState(), cloth = Blocks.WHITE_CARPET.defaultBlockState();
        this.fill(21, y + 1, 18, 21, y + 1, 20, sheet);                   // (the bed and the toy chest)
        this.fill(21, y + 2, 18, 21, y + 2, 20, cloth);
        this.fill(14, y + 1, 21, 16, y + 1, 21, sheet);                   // (the desk)
        this.fill(14, y + 2, 21, 16, y + 2, 21, cloth);
        this.fill(22, y + 1, 8, 22, y + 2, 12, sheet);                    // (the shelves of toys)
        this.set(13, y + 1, 12, cloth);                                    // (the little car)
        this.fill(11, y + 1, 11, 18, y + 1, 18, Blocks.LIGHT_GRAY_CARPET);  // (the rug, gone grey)
        BlockState mirror = ModBlocks.mirror.get().defaultBlockState();
        for (int z = 8; z <= 20; z += 2) {
            this.mirror(4, y + 2, z, Direction.EAST, mirror);
            this.mirror(22, y + 2, z, Direction.WEST, mirror);
        }
        for (int x = 9; x <= 21; x += 2) {
            this.mirror(x, y + 2, 7, Direction.SOUTH, mirror);
            this.mirror(x, y + 2, 21, Direction.NORTH, mirror);
        }
        this.set(10, y + 4, 9, Blocks.COBWEB);
        this.set(20, y + 4, 20, Blocks.COBWEB);
    }

    private void mirror(int x, int y, int z, Direction pFacing, BlockState pMirror) {
        Direction back = pFacing.getOpposite();                           // (only on a wall, never hanging in a doorway)
        if (this.get(x, y, z).isAir() && !this.get(x + back.getStepX(), y, z + back.getStepZ()).isAir()) {
            this.set(x, y, z, pMirror.setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, pFacing));
        }
    }

    // Anger: everything broken: walls smashed through, holes in the floor, furniture in pieces, scorch marks
    private void anger(int y) {
        this.partitions(y);
        this.fill(15, y + 1, 12, 22, y + 4, 12, INNER);
        for (int x = 4; x <= 22; x++) {
            for (int z = 7; z <= 21; z++) {
                for (int h = 1; h <= 4; h++) {                             // (walls smashed through)
                    if (this.get(x, y + h, z).is(Blocks.OAK_PLANKS) && this.noise(x, y + h, z, 1) < 0.4) this.set(x, y + h, z, Blocks.AIR);
                }
                boolean stairs = x <= 9 && z >= 7 && z <= 14;
                double n = this.noise(x, y, z, 2);
                if (!stairs && n < 0.07 && x > 8) {                       // holes through the floor
                    this.air(x, y, z, x, y, z);
                } else if (!stairs && n < 0.2) {                           // pieces of furniture everywhere
                    Block[] junk = {Blocks.OAK_SLAB, Blocks.SPRUCE_STAIRS, Blocks.OAK_TRAPDOOR, Blocks.RED_WOOL, Blocks.BARREL, Blocks.QUARTZ_SLAB};
                    Block j = junk[(int) (this.noise(x, y, z, 3) * junk.length)];
                    Direction d = Direction.from2DDataValue((int) (this.noise(x, y, z, 4) * 4));
                    this.set(x, y + 1, z, facing(j, d));
                } else if (!stairs && n < 0.3) {
                    this.set(x, y + 1, z, Blocks.BLACK_CARPET);            // (scorched)
                } else if (!stairs && n < 0.33) {
                    this.set(x, y + 1, z, Blocks.COBWEB);
                }
            }
        }
        this.fill(20, y + 1, 18, 21, y + 1, 19, Blocks.RED_WOOL);         // (what's left of the bed)
        this.set(21, y + 2, 19, Blocks.WHITE_CARPET);
        this.set(20, y + 1, 9, Blocks.CAULDRON);
        this.set(10, y + 1, 21, Blocks.LOOM);
    }

    // Bargaining: the Skin Loom Room: rows of looms, people pinned to the walls, skin sprayed over everything
    private void bargaining(int y) {
        this.fill(9, y + 1, 9, 9, y + 4, 13, INNER);
        // a lining inside the outer walls, so the outside stays as it was
        for (int h = 1; h <= 4; h++) {
            for (int x = 9; x <= 22; x++) {
                this.set(x, y + h, 7, this.skin(x, y + h, 7));
                this.set(x, y + h, 21, this.skin(x, y + h, 21));
            }
            for (int z = 8; z <= 20; z++) this.set(22, y + h, z, this.skin(22, y + h, z));
        }
        for (int x = 9; x <= 21; x++) {
            for (int z = 8; z <= 20; z++) {
                double n = this.noise(x, y, z, 5);
                if (n < 0.25) this.set(x, y + 1, z, n < 0.1 ? Blocks.RED_CARPET : Blocks.PINK_CARPET);
            }
        }
        for (int x = 11; x <= 19; x += 4) {
            for (int z = 10; z <= 18; z += 2) this.set(x, y + 1, z, facing(Blocks.LOOM, Direction.WEST));
        }
        // the people on the walls, and their skins hung up beside them
        for (int z = 9; z <= 19; z += 3) this.mannequin(21, y + 1, z, Direction.WEST, 0xE0AC8C);
        for (int x = 10; x <= 20; x += 3) this.mannequin(x, y + 1, 20, Direction.NORTH, 0xD49A78);
        for (int x = 11; x <= 20; x += 3) {
            this.frame(x, y + 3, 8, Direction.SOUTH, new ItemStack(ModItems.pelt.get()));
            this.frame(x + 1, y + 3, 20, Direction.NORTH, new ItemStack(ModItems.rotted_pelt.get()));
        }
    }

    private BlockState skin(int x, int y, int z) {
        double n = this.noise(x, y, z, 6);
        return (n < 0.45 ? Blocks.PINK_TERRACOTTA : n < 0.7 ? Blocks.WHITE_TERRACOTTA : n < 0.88 ? Blocks.BROWN_TERRACOTTA : Blocks.RED_TERRACOTTA).defaultBlockState();
    }

    // Depression: open and empty, its floor under Tar, his chair in the middle of it (where he stands up and touches the
    // player: the cutscene, still to come)
    private void depression(int y) {
        this.fill(9, y + 1, 7, 9, y + 1, 21, Blocks.DARK_OAK_PLANKS);     // (a sill holding the Tar back from the stairs)
        for (int x = 10; x <= 22; x++) {
            for (int z = 7; z <= 21; z++) {
                if (x == 17 && z == 14) continue;
                this.set(x, y + 1, z, ModBlocks.tar.get().defaultBlockState());
            }
        }
        this.set(17, y + 1, 14, ModBlocks.wingback_chair.get().defaultBlockState()
                .setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, Direction.WEST));
    }

    // Acceptance, at the bottom: clean, white and still, softly lit, his chair facing the way you come in
    private void acceptance(int y) {
        this.fill(3, y + 1, 6, 23, y + 4, 6, Blocks.WHITE_CONCRETE);
        this.fill(3, y + 1, 22, 23, y + 4, 22, Blocks.WHITE_CONCRETE);
        this.fill(3, y + 1, 6, 3, y + 4, 22, Blocks.WHITE_CONCRETE);
        this.fill(23, y + 1, 6, 23, y + 4, 22, Blocks.WHITE_CONCRETE);
        this.fill(4, y, 7, 22, y, 21, Blocks.BIRCH_PLANKS);
        this.fill(10, y + 1, 7, 22, y + 1, 21, Blocks.WHITE_CARPET);
        this.set(15, y + 1, 14, ModBlocks.wingback_chair.get().defaultBlockState()
                .setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, Direction.WEST));
        this.set(21, y + 1, 8, Blocks.POTTED_LILY_OF_THE_VALLEY);
        this.set(21, y + 1, 20, Blocks.POTTED_WHITE_TULIP);
        for (int[] p : new int[][]{{12, 10}, {12, 18}, {19, 10}, {19, 18}}) this.set(p[0], y + 4, p[1], lantern(true));
    }

    // ---------------------------------------------------------------- furniture
    // a bed: its foot at (x, y, z), its head the next block in pHead
    private void bed(int x, int y, int z, Direction pHead, Block pBed) {
        BlockState s = pBed.defaultBlockState().setValue(BedBlock.FACING, pHead);
        this.set(x, y, z, s.setValue(BedBlock.PART, BedPart.FOOT));
        this.set(x + pHead.getStepX(), y, z + pHead.getStepZ(), s.setValue(BedBlock.PART, BedPart.HEAD));
    }

    // an armor stand in a dyed leather tunic (a dressmaker's dummy; on the Bargaining floor, a person on the wall)
    private void mannequin(int x, int y, int z, Direction pFacing, int pColor) {
        if (!this.inside(x, y, z)) return;
        ArmorStand stand = EntityType.ARMOR_STAND.create(this.level.getLevel());
        if (stand == null) return;
        ItemStack tunic = new ItemStack(Items.LEATHER_CHESTPLATE);
        tunic.set(net.minecraft.core.component.DataComponents.DYED_COLOR, new net.minecraft.world.item.component.DyedItemColor(pColor, false));
        stand.setItemSlot(EquipmentSlot.CHEST, tunic);
        stand.setNoBasePlate(true);
        stand.setShowArms(true);
        this.spawn(stand, x + 0.5, y, z + 0.5, pFacing);
    }

    // an item frame on the wall behind (x, y, z), facing pFacing, holding pItem
    private void frame(int x, int y, int z, Direction pFacing, ItemStack pItem) {
        if (!this.inside(x, y, z)) return;
        ItemFrame frame = new ItemFrame(this.level.getLevel(), this.world(x, y, z), this.turned(pFacing));
        frame.setItem(pItem, false);
        this.level.addFreshEntity(frame);
    }
}
