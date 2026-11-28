package net.ridez.horror.worldgen.village;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.ridez.horror.block.ModBlocks;
import net.ridez.horror.worldgen.compound.CodePiece;
import net.ridez.horror.worldgen.compound.ModStructures;

// One plot of the custom village (VillageStructure lays them out): PLOT blocks square, facing a street on every side,
// its front (z = 0) towards one of them. What's on it is its Kind: a house (cottage, tall house, long house: most are
// empty filler, nothing inside), a character's home (furnished, and where they live: OWNER, recorded in VillageData
// for VillageCharacters to put them there), the church (Peter's), the plaza with its fountain in the middle of the
// village, a field, a garden. Houses are timber-framed, in one of a few palettes.
// Each plot is levelled to its own ground (local y = 0 is the ground; the floor is there); the streets between are
// VillageRoadPiece's.
public class VillagePiece extends CodePiece {
    public static final int PLOT = 21;
    private static final int HEIGHT = 32;

    public enum Kind { PLAZA, COTTAGE, TALL, LONG, CHURCH, FIELD, GARDEN }

    private record Palette(Block wall, Block frame, Block floor, Block roof, Block roofSlab, Block door) {
    }

    private static final Palette[] PALETTES = {
            new Palette(Blocks.WHITE_TERRACOTTA, Blocks.STRIPPED_DARK_OAK_LOG, Blocks.SPRUCE_PLANKS, Blocks.DARK_OAK_STAIRS, Blocks.DARK_OAK_SLAB, Blocks.DARK_OAK_DOOR),
            new Palette(Blocks.BIRCH_PLANKS, Blocks.STRIPPED_SPRUCE_LOG, Blocks.OAK_PLANKS, Blocks.SPRUCE_STAIRS, Blocks.SPRUCE_SLAB, Blocks.SPRUCE_DOOR),
            new Palette(Blocks.BRICKS, Blocks.STRIPPED_OAK_LOG, Blocks.OAK_PLANKS, Blocks.DEEPSLATE_TILE_STAIRS, Blocks.DEEPSLATE_TILE_SLAB, Blocks.OAK_DOOR),
            new Palette(Blocks.LIGHT_GRAY_TERRACOTTA, Blocks.STRIPPED_SPRUCE_LOG, Blocks.SPRUCE_PLANKS, Blocks.BRICK_STAIRS, Blocks.BRICK_SLAB, Blocks.SPRUCE_DOOR),
    };

    private final Kind kind;
    private final String owner;
    private final int palette;
    private final long center;

    public VillagePiece(RandomSource pRandom, int pX, int pZ, Kind pKind, String pOwner, BlockPos pCenter) {
        super(ModStructures.village_piece.get(), pX, pCenter.getY() - 1, pZ, PLOT, HEIGHT, PLOT, getRandomHorizontalDirection(pRandom));
        this.heightPosition = pCenter.getY();                       // (every plot on the village's one level, not its own)
        this.kind = pKind;
        this.owner = pOwner;
        this.palette = pRandom.nextInt(PALETTES.length);
        this.center = pCenter.asLong();
    }

    public VillagePiece(CompoundTag pTag) {
        super(ModStructures.village_piece.get(), pTag);
        this.kind = Kind.values()[Math.floorMod(pTag.getInt("Kind"), Kind.values().length)];
        this.owner = pTag.getString("Owner");
        this.palette = Math.floorMod(pTag.getInt("Palette"), PALETTES.length);
        this.center = pTag.getLong("Center");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext pContext, CompoundTag pTag) {
        super.addAdditionalSaveData(pContext, pTag);
        pTag.putInt("Kind", this.kind.ordinal());
        pTag.putString("Owner", this.owner);
        pTag.putInt("Palette", this.palette);
        pTag.putLong("Center", this.center);
    }

    @Override
    public void postProcess(WorldGenLevel pLevel, StructureManager pStructures, ChunkGenerator pGenerator, RandomSource pRandom,
                            BoundingBox pBox, ChunkPos pChunk, BlockPos pPivot) {
        if (!this.updateAverageGroundHeight(pLevel, pBox, -1)) {
            return;
        }
        this.begin(pLevel, pBox);
        switch (this.kind) {
            case PLAZA -> this.plaza();
            case CHURCH -> this.church();
            case FIELD -> this.field();
            case GARDEN -> this.garden();
            default -> this.house();
        }
    }

    // ---------------------------------------------------------------- ground
    // levelled ground (grass) over a rectangle, cleared above
    private void level(int x0, int z0, int x1, int z1, int pTop) {
        for (int x = Math.max(0, x0); x <= Math.min(PLOT - 1, x1); x++) {
            for (int z = Math.max(0, z0); z <= Math.min(PLOT - 1, z1); z++) {
                this.air(x, 1, z, x, Math.max(pTop, 16), z);
                this.set(x, 0, z, Blocks.GRASS_BLOCK);
                this.fillColumnDown(this.level, Blocks.DIRT.defaultBlockState(), x, -1, z, this.box);
            }
        }
    }

    // a path from (x, z) out to the plot's front edge
    private void path(int x, int z) {
        for (int i = 0; i <= z; i++) {
            this.set(x, 0, i, Blocks.DIRT_PATH);
            this.air(x, 1, i, x, 3, i);
        }
    }

    // ---------------------------------------------------------------- houses
    private void house() {
        Palette p = PALETTES[this.palette];
        boolean home = !this.owner.isEmpty();
        int w, d, storeys;
        switch (this.kind) {
            case TALL -> { w = 9; d = 9; storeys = 2; }
            case LONG -> { w = 13; d = 7; storeys = 1; }
            default -> { w = 9; d = 7; storeys = 1; }
        }
        boolean flat = this.owner.equals("walter");                 // (Walter's roof is flat, with a way up)
        int x0 = (PLOT - w) / 2, z0 = (PLOT - d) / 2 + 1, top = storeys * 4;
        this.level(0, 0, PLOT - 1, PLOT - 1, top + w / 2 + 4);           // (the whole plot level, so no house sits sunk in a slope)
        this.path(x0 + w / 2, z0 - 1);
        // floors, walls, the frame, a band at each floor
        for (int s = 0; s < storeys; s++) {
            int yb = s * 4;
            this.fill(x0, yb, z0, x0 + w - 1, yb, z0 + d - 1, s == 0 ? Blocks.COBBLESTONE : p.frame());
            this.fill(x0 + 1, yb, z0 + 1, x0 + w - 2, yb, z0 + d - 2, p.floor());
            for (int y = yb + 1; y <= yb + 3; y++) {
                this.fill(x0, y, z0, x0 + w - 1, y, z0, p.wall());
                this.fill(x0, y, z0 + d - 1, x0 + w - 1, y, z0 + d - 1, p.wall());
                this.fill(x0, y, z0, x0, y, z0 + d - 1, p.wall());
                this.fill(x0 + w - 1, y, z0, x0 + w - 1, y, z0 + d - 1, p.wall());
            }
            for (int x = x0; x < x0 + w; x += 4) {
                this.fill(x, yb + 1, z0, x, yb + 3, z0, p.frame());
                this.fill(x, yb + 1, z0 + d - 1, x, yb + 3, z0 + d - 1, p.frame());
            }
            for (int z = z0; z < z0 + d; z += 3) {
                this.fill(x0, yb + 1, z, x0, yb + 3, z, p.frame());
                this.fill(x0 + w - 1, yb + 1, z, x0 + w - 1, yb + 3, z, p.frame());
            }
            this.fill(x0, yb + 1, z0 + d - 1, x0, yb + 3, z0 + d - 1, p.frame());
            this.fill(x0 + w - 1, yb + 1, z0 + d - 1, x0 + w - 1, yb + 3, z0 + d - 1, p.frame());
            for (int x = x0 + 2; x < x0 + w - 1; x += 4) {                 // windows
                if (s > 0 || x != x0 + w / 2) this.set(x, yb + 2, z0, pane(false));
                this.set(x, yb + 2, z0 + d - 1, pane(false));
            }
            for (int z = z0 + 2; z < z0 + d - 1; z++) {
                if ((z - z0) % 3 != 2) continue;                       // (between the posts, never in one)
                this.set(x0, yb + 2, z, pane(true));
                this.set(x0 + w - 1, yb + 2, z, pane(true));
            }
            if (home) this.set(x0 + w / 2, yb + 3, z0 + d / 2, lantern(true));
        }
        this.fill(x0, top, z0, x0 + w - 1, top, z0 + d - 1, p.frame());
        this.fill(x0 + 1, top, z0 + 1, x0 + w - 2, top, z0 + d - 2, p.floor());
        this.door(p.door(), x0 + w / 2, 1, z0, Direction.NORTH);
        if (storeys > 1) {                                                 // (a ladder up to the next floor)
            this.air(x0 + 1, 4, z0 + d - 2, x0 + 1, 4, z0 + d - 2);
            this.fill(x0 + 1, 1, z0 + d - 2, x0 + 1, 4, z0 + d - 2, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH));
        }
        if (flat) {
            this.fill(x0, top + 1, z0, x0 + w - 1, top + 1, z0, Blocks.SPRUCE_FENCE);
            this.fill(x0, top + 1, z0 + d - 1, x0 + w - 1, top + 1, z0 + d - 1, Blocks.SPRUCE_FENCE);
            this.fill(x0, top + 1, z0, x0, top + 1, z0 + d - 1, Blocks.SPRUCE_FENCE);
            this.fill(x0 + w - 1, top + 1, z0, x0 + w - 1, top + 1, z0 + d - 1, Blocks.SPRUCE_FENCE);
            this.air(x0 + w - 2, top, z0 + d - 2, x0 + w - 2, top, z0 + d - 2);  // (and a ladder up onto it)
            this.fill(x0 + w - 2, top - 3, z0 + d - 2, x0 + w - 2, top, z0 + d - 2, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH));
        } else {
            this.roof(x0, z0, w, d, top, p);
        }
        if (home) this.furnish(x0, z0, w, d);
        this.homeSpot(x0 + w / 2, 1, z0 + d / 2);
    }

    // a gable roof, its ridge along x, overhanging a block all round
    private void roof(int x0, int z0, int w, int d, int pTop, Palette p) {
        for (int k = 0; ; k++) {
            int y = pTop + 1 + k, zs = z0 - 1 + k, zn = z0 + d - k;
            if (zs > zn) break;
            if (zs == zn) {
                this.fill(x0 - 1, y, zs, x0 + w, y, zs, slab(p.roofSlab(), SlabType.BOTTOM));
                break;
            }
            this.fill(x0 - 1, y, zs, x0 + w, y, zs, stairs(p.roof(), Direction.SOUTH));
            this.fill(x0 - 1, y, zn, x0 + w, y, zn, stairs(p.roof(), Direction.NORTH));
            if (zs + 1 <= zn - 1) {
                this.fill(x0, y, zs + 1, x0, y, zn - 1, p.wall());
                this.fill(x0 + w - 1, y, zs + 1, x0 + w - 1, y, zn - 1, p.wall());
            }
        }
    }

    // A character's home: a few things of their own (the filler houses stay empty).
    private void furnish(int x0, int z0, int w, int d) {
        int xa = x0 + 1, xb = x0 + w - 2, zb = z0 + d - 2;
        switch (this.owner) {
            case "walter" -> {                                            // the kitchen and its oven
                this.set(xb, 1, zb, facing(Blocks.SMOKER, Direction.WEST));
                this.set(xb, 1, zb - 1, facing(Blocks.FURNACE, Direction.WEST));
                this.set(xb, 1, z0 + 1, Blocks.BARREL);
                this.table(x0 + 3, z0 + 3);
                this.bed(xb, 5, z0 + 1, Direction.SOUTH, Blocks.ORANGE_BED);
            }
            case "gustav" -> {                                            // the bed for two, her vanity, the table laid for two
                this.bed(xb - 1, 1, zb - 1, Direction.SOUTH, Blocks.WHITE_BED);
                this.bed(xb, 1, zb - 1, Direction.SOUTH, Blocks.WHITE_BED);
                this.set(xa, 1, zb, slab(Blocks.DARK_OAK_SLAB, SlabType.TOP));
                this.set(xa, 2, zb, Blocks.FLOWER_POT);
                this.set(xa + 1, 1, zb, stairs(Blocks.DARK_OAK_STAIRS, Direction.EAST));    // (her stool, facing the vanity)
                this.table(xa + 1, z0 + 2);
                this.set(xa + 1, 2, z0 + 2, Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 2).setValue(CandleBlock.LIT, true));
            }
            case "frank" -> {                                             // the workshop: benches, shelves, toys
                this.set(xa, 1, zb, Blocks.CRAFTING_TABLE);
                this.set(xa + 1, 1, zb, Blocks.SMITHING_TABLE);
                this.set(xa + 2, 1, zb, Blocks.FLETCHING_TABLE);
                for (int x = xa + 4; x <= xb - 2; x++) {
                    this.set(x, 1, zb, Blocks.BARREL);
                    this.set(x, 2, zb, slab(Blocks.SPRUCE_SLAB, SlabType.BOTTOM));
                }
                this.set(xa + 5, 2, zb, ModBlocks.speedy_car.get().defaultBlockState());
                this.bed(xb, 1, zb - 1, Direction.SOUTH, Blocks.BROWN_BED);
            }
            case "king" -> {                                              // two rooms upstairs: his, and his brother's, kept as it was
                this.bed(xb, 5, zb - 1, Direction.SOUTH, Blocks.PURPLE_BED);
                this.bed(xa + 2, 5, zb - 1, Direction.SOUTH, Blocks.BLUE_BED);
                this.set(xa + 3, 5, zb, facing(Blocks.CHEST, Direction.NORTH));
                this.set(xa + 2, 7, zb, Blocks.COBWEB);
                this.table(x0 + 3, z0 + 3);
            }
            case "bjorn" -> {                                             // Bjorn and his mother: two beds, her chair by the stove
                this.bed(xa + 1, 5, zb - 1, Direction.SOUTH, Blocks.GREEN_BED);
                this.bed(xb, 5, zb - 1, Direction.SOUTH, Blocks.WHITE_BED);
                this.set(xb, 1, zb, facing(Blocks.FURNACE, Direction.WEST));
                this.set(xb - 1, 1, zb - 1, stairs(Blocks.SPRUCE_STAIRS, Direction.WEST));   // (facing the stove)
                this.table(x0 + 3, z0 + 3);
            }
            default -> {
            }
        }
    }

    private void table(int x, int z) {
        this.set(x, 1, z, Blocks.SPRUCE_FENCE);
        this.set(x, 2, z, Blocks.SPRUCE_PRESSURE_PLATE);
        this.set(x + 1, 1, z, stairs(Blocks.SPRUCE_STAIRS, Direction.EAST));
        this.set(x - 1, 1, z, stairs(Blocks.SPRUCE_STAIRS, Direction.WEST));
    }

    private void bed(int x, int y, int z, Direction pHead, Block pBed) {
        BlockState s = pBed.defaultBlockState().setValue(BedBlock.FACING, pHead);
        this.set(x, y, z, s.setValue(BedBlock.PART, BedPart.FOOT));
        this.set(x + pHead.getStepX(), y, z + pHead.getStepZ(), s.setValue(BedBlock.PART, BedPart.HEAD));
    }

    // where the owner (and, with Bjorn, his mother) lives: recorded once, by the chunk it's in
    private void homeSpot(int x, int y, int z) {
        if (this.owner.isEmpty() || !this.inside(x, y, z) || this.level.getServer() == null) {
            return;
        }
        VillageData data = VillageData.get(this.level.getServer());
        BlockPos at = this.world(x, y, z);
        data.setHome(this.owner, at, BlockPos.of(this.center));
        if (this.owner.equals("bjorn")) data.setHome("mother", at, BlockPos.of(this.center));
    }

    // ---------------------------------------------------------------- the church (Peter's)
    private void church() {
        BlockState stone = Blocks.STONE_BRICKS.defaultBlockState(), dark = Blocks.DEEPSLATE_BRICKS.defaultBlockState();
        this.level(0, 0, PLOT - 1, PLOT - 1, 24);
        int x0 = 6, x1 = 14, z0 = 5, z1 = 19;
        // the nave
        this.fill(x0, 0, z0, x1, 0, z1, Blocks.POLISHED_ANDESITE);
        for (int y = 1; y <= 6; y++) {
            this.fill(x0, y, z0, x1, y, z0, stone);
            this.fill(x0, y, z1, x1, y, z1, stone);
            this.fill(x0, y, z0, x0, y, z1, stone);
            this.fill(x1, y, z0, x1, y, z1, stone);
        }
        Block[] glass = {Blocks.PURPLE_STAINED_GLASS_PANE, Blocks.BLUE_STAINED_GLASS_PANE, Blocks.RED_STAINED_GLASS_PANE};
        for (int z = z0 + 2; z <= z1 - 2; z += 3) {
            for (int y = 2; y <= 4; y++) {
                this.set(x0, y, z, bars(glass[(z / 3) % 3], true));
                this.set(x1, y, z, bars(glass[(z / 3 + 1) % 3], true));
            }
        }
        for (int x = x0 + 3; x <= x1 - 3; x++) for (int y = 3; y <= 5; y++) this.set(x, y, z1, bars(glass[x % 3], false));
        for (int k = 0; k <= 5; k++) {                                   // a steep roof
            int y = 7 + k;
            this.fill(x0 - 1 + k, y, z0, x0 - 1 + k, y, z1, stairs(Blocks.DEEPSLATE_TILE_STAIRS, Direction.EAST));
            this.fill(x1 + 1 - k, y, z0, x1 + 1 - k, y, z1, stairs(Blocks.DEEPSLATE_TILE_STAIRS, Direction.WEST));
            if (x0 + k <= x1 - k) {
                this.fill(x0 + k, y, z0, x1 - k, y, z0, stone);
                this.fill(x0 + k, y, z1, x1 - k, y, z1, stone);
            }
        }
        this.fill(10, 12, z0, 10, 12, z1, slab(Blocks.DEEPSLATE_TILE_SLAB, SlabType.BOTTOM));
        // the bell tower in front, the way in through it
        this.fill(8, 0, 1, 12, 15, 5, dark);
        this.air(9, 1, 2, 11, 14, 4);
        this.air(10, 1, 1, 10, 3, 1);
        this.air(10, 1, 5, 10, 3, 5);
        this.air(9, 11, 1, 11, 13, 1);
        this.air(9, 11, 5, 11, 13, 5);
        this.air(8, 11, 2, 8, 13, 4);
        this.air(12, 11, 2, 12, 13, 4);
        this.set(10, 14, 3, Blocks.BELL.defaultBlockState().setValue(net.minecraft.world.level.block.BellBlock.ATTACHMENT, net.minecraft.world.level.block.state.properties.BellAttachType.CEILING));
        for (int i = 0; i <= 2; i++) {
            this.fill(8 + i, 16 + i, 1 + i, 12 - i, 16 + i, 5 - i, dark);
        }
        this.set(10, 19, 3, Blocks.LIGHTNING_ROD);
        this.path(10, 0);
        // inside: pews either side of the aisle, the altar, candles, Peter's bed behind a screen
        for (int z = z0 + 3; z <= z1 - 5; z += 2) {
            this.fill(x0 + 1, 1, z, x0 + 3, 1, z, stairs(Blocks.SPRUCE_STAIRS, Direction.NORTH));
            this.fill(x1 - 3, 1, z, x1 - 1, 1, z, stairs(Blocks.SPRUCE_STAIRS, Direction.NORTH));
        }
        this.fill(9, 1, z1 - 2, 11, 1, z1 - 2, Blocks.QUARTZ_BLOCK);
        this.set(10, 2, z1 - 2, Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 3).setValue(CandleBlock.LIT, true));
        this.set(10, 1, z1 - 4, facing(Blocks.LECTERN, Direction.NORTH));
        this.set(x0 + 1, 1, z1 - 1, Blocks.WHITE_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.SOUTH).setValue(BedBlock.PART, BedPart.HEAD));
        this.set(x0 + 1, 1, z1 - 2, Blocks.WHITE_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.SOUTH).setValue(BedBlock.PART, BedPart.FOOT));
        this.fill(x0 + 2, 1, z1 - 3, x0 + 2, 2, z1 - 1, Blocks.SPRUCE_FENCE);
        for (int z = z0 + 2; z <= z1 - 2; z += 4) this.set(10, 6, z, lantern(true));
        this.homeSpot(10, 1, z0 + 2);
    }

    // ---------------------------------------------------------------- the plaza, fields, gardens
    private void plaza() {
        this.level(0, 0, PLOT - 1, PLOT - 1, 8);
        for (int x = 0; x < PLOT; x++) {
            for (int z = 0; z < PLOT; z++) {
                double n = this.noise(x, 0, z, 7);
                this.set(x, 0, z, n < 0.6 ? Blocks.STONE_BRICKS : n < 0.85 ? Blocks.POLISHED_ANDESITE : Blocks.CRACKED_STONE_BRICKS);
            }
        }
        // the fountain: a basin of water, a pillar spilling into it
        this.fill(7, 1, 7, 13, 1, 13, Blocks.STONE_BRICK_WALL);
        this.fill(8, 0, 8, 12, 0, 12, Blocks.STONE_BRICKS);
        this.fill(8, 1, 8, 12, 1, 12, Blocks.WATER);
        this.fill(10, 1, 10, 10, 3, 10, Blocks.CHISELED_STONE_BRICKS);
        this.set(10, 4, 10, Blocks.WATER);
        // benches, lamps, flowers
        for (int[] p : new int[][]{{4, 10, 0}, {16, 10, 1}, {10, 4, 2}, {10, 16, 3}}) {
            Direction f = new Direction[]{Direction.WEST, Direction.EAST, Direction.NORTH, Direction.SOUTH}[p[2]];
            boolean alongZ = p[2] < 2;
            for (int i = -1; i <= 1; i++) this.set(p[0] + (alongZ ? 0 : i), 1, p[1] + (alongZ ? i : 0), stairs(Blocks.SPRUCE_STAIRS, f));
        }
        for (int[] p : new int[][]{{3, 3}, {17, 3}, {3, 17}, {17, 17}}) {
            this.fill(p[0], 1, p[1], p[0], 3, p[1], Blocks.DARK_OAK_FENCE);
            this.set(p[0], 4, p[1], Blocks.LANTERN);
            this.set(p[0] + (p[0] < 10 ? 1 : -1), 1, p[1], Blocks.POTTED_RED_TULIP);
        }
    }

    private void field() {
        this.level(0, 0, PLOT - 1, PLOT - 1, 4);
        Block[] crops = {Blocks.WHEAT, Blocks.CARROTS, Blocks.POTATOES, Blocks.BEETROOTS};
        Block crop = crops[this.palette];
        for (int x = 2; x <= 18; x++) {
            for (int z = 2; z <= 18; z++) {
                if (x == 10) {
                    this.set(x, 0, z, Blocks.WATER);
                } else {
                    this.set(x, 0, z, Blocks.FARMLAND.defaultBlockState().setValue(net.minecraft.world.level.block.FarmBlock.MOISTURE, 7));
                    BlockState c = crop.defaultBlockState();
                    if (crop instanceof CropBlock cb) c = cb.getStateForAge((int) (this.noise(x, 1, z, 8) * (cb.getMaxAge() + 1)));
                    this.set(x, 1, z, c);
                }
            }
        }
        for (int i = 1; i <= 19; i++) {
            this.set(i, 1, 1, Blocks.OAK_FENCE);
            this.set(i, 1, 19, Blocks.OAK_FENCE);
            this.set(1, 1, i, Blocks.OAK_FENCE);
            this.set(19, 1, i, Blocks.OAK_FENCE);
        }
        this.set(10, 1, 1, Blocks.OAK_FENCE_GATE);
        this.set(4, 1, 4, Blocks.OAK_FENCE);                             // (a scarecrow)
        this.set(4, 2, 4, Blocks.HAY_BLOCK);
        this.set(4, 3, 4, facing(Blocks.CARVED_PUMPKIN, Direction.NORTH));
        this.set(3, 2, 4, Blocks.OAK_FENCE);
        this.set(5, 2, 4, Blocks.OAK_FENCE);
        this.set(4, 1, 4, Blocks.OAK_FENCE);
    }

    private void garden() {
        this.level(0, 0, PLOT - 1, PLOT - 1, 10);
        for (int[] t : new int[][]{{6, 7}, {14, 13}}) {
            for (int y = 1; y <= 4; y++) this.set(t[0], y, t[1], Blocks.OAK_LOG);
            BlockState leaves = Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    for (int y = 4; y <= 6; y++) {
                        if (Math.abs(dx) + Math.abs(dz) + Math.abs(y - 5) <= 3 && !(dx == 0 && dz == 0 && y == 4)) {
                            this.set(t[0] + dx, y, t[1] + dz, leaves);
                        }
                    }
                }
            }
        }
        for (int x = 2; x <= 18; x++) {
            for (int z = 2; z <= 18; z++) {
                double n = this.noise(x, 1, z, 9);
                if (n < 0.08 && this.get(x, 1, z).isAir()) this.set(x, 1, z, n < 0.04 ? Blocks.DANDELION : Blocks.POPPY);
                else if (n < 0.3 && this.get(x, 1, z).isAir()) this.set(x, 1, z, Blocks.SHORT_GRASS);
            }
        }
    }
}
