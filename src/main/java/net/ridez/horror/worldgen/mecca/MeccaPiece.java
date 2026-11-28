package net.ridez.horror.worldgen.mecca;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.ridez.horror.worldgen.compound.CodePiece;
import net.ridez.horror.worldgen.compound.ModStructures;

// The Mecca Black Box, a holy place in the desert where people come searching for skin (first version), built block by
// block. In its own frame: x and z 0..48, y up from under the plaza (0); the plaza is at G.
//  - A great white courtyard paved in rings, closed in by a shaded arcade (sandstone arches round a walkway, a gateway
//    in the middle of each side), a minaret at each corner with a balcony and a lamp at the top.
//  - In the middle, on a low marble step, the Black Box: a tall black cube with a band of gold near its top.
//  - Round it, the pilgrims' camp: rings of prayer rugs facing the Box, bedrolls and packs left in the arcade, lamps on
//    posts, basins of water at the gates, date palms in the corners.
// It's in the horrormod:holy_places tag: Sandmen keep the peace here, Skinwalkers won't come in (though more prowl the
// desert round it), and Hollows haunt it (worldgen/HolySpawns).
public class MeccaPiece extends CodePiece {
    public static final int SIZE = 49;
    private static final int G = 3, HEIGHT = G + 28, MID = 24;

    public MeccaPiece(RandomSource pRandom, int pX, int pZ) {
        super(ModStructures.mecca_piece.get(), pX, 64, pZ, SIZE, HEIGHT, SIZE, getRandomHorizontalDirection(pRandom));
    }

    public MeccaPiece(CompoundTag pTag) {
        super(ModStructures.mecca_piece.get(), pTag);
    }

    @Override
    public void postProcess(WorldGenLevel pLevel, StructureManager pStructures, ChunkGenerator pGenerator, RandomSource pRandom,
                            BoundingBox pBox, ChunkPos pChunk, BlockPos pPivot) {
        if (!this.updateAverageGroundHeight(pLevel, pBox, -G - 1)) {
            return;
        }
        this.begin(pLevel, pBox);
        this.plaza();
        this.arcade();
        for (int[] c : new int[][]{{3, 3}, {45, 3}, {3, 45}, {45, 45}}) this.minaret(c[0], c[1]);
        this.box();
        this.camp();
    }

    // the courtyard: paved white in rings round the Box, sand under it all
    private void plaza() {
        for (int x = 0; x < SIZE; x++) {
            for (int z = 0; z < SIZE; z++) {
                this.air(x, G + 1, z, x, HEIGHT - 1, z);
                int ring = Math.max(Math.abs(x - MID), Math.abs(z - MID));
                Block floor = ring > 22 ? Blocks.SMOOTH_SANDSTONE : ring % 4 == 0 ? Blocks.POLISHED_DIORITE : Blocks.CALCITE;
                this.set(x, G, z, floor);
                this.fill(x, 0, z, x, G - 1, z, Blocks.SANDSTONE);
                this.fillColumnDown(this.level, Blocks.SANDSTONE.defaultBlockState(), x, -1, z, this.box);
            }
        }
    }

    // the arcade round the courtyard (x/z 2..46): a roofed walkway behind a row of arches, gateways in the middle
    private void arcade() {
        for (int i = 2; i <= 46; i++) {
            this.arcadeAt(i, 2, Direction.SOUTH);
            this.arcadeAt(i, 46, Direction.NORTH);
            this.arcadeAt(2, i, Direction.EAST);
            this.arcadeAt(46, i, Direction.WEST);
        }
    }

    // one slice of the arcade: the outer wall at (x, z), the walkway, the arches two blocks in (towards pIn)
    private void arcadeAt(int x, int z, Direction pIn) {
        int along = pIn.getAxis() == Direction.Axis.Z ? x : z;           // (position along this side)
        boolean gate = Math.abs(along - MID) <= 2;
        int ix = x + pIn.getStepX() * 3, iz = z + pIn.getStepZ() * 3;    // (the arches' line)
        // outer wall: solid, with a window every fourth block; open in the gateway
        if (gate) {
            this.fill(x, G + 1, z, x, G + 4, z, Blocks.AIR);
        } else {
            this.fill(x, G + 1, z, x, G + 4, z, Blocks.SMOOTH_SANDSTONE);
            if (along % 4 == 0 && along > 4 && along < 44) this.set(x, G + 3, z, bars(Blocks.IRON_BARS, pIn.getAxis() == Direction.Axis.X));
        }
        this.set(x, G + 5, z, Blocks.CUT_SANDSTONE);
        // the walkway's roof, and the arches: a pillar every fourth block, a curved head between
        for (int d = 1; d <= 3; d++) this.set(x + pIn.getStepX() * d, G + 5, z + pIn.getStepZ() * d, slab(Blocks.SMOOTH_SANDSTONE_SLAB, SlabType.BOTTOM));
        if (along % 4 == 2) {
            this.fill(ix, G + 1, iz, ix, G + 4, iz, Blocks.CHISELED_SANDSTONE);
        } else {
            int k = along % 4;                                           // (1 or 3 beside a pillar, 0 the middle)
            if (k == 0) {
                this.set(ix, G + 4, iz, Blocks.CUT_SANDSTONE);
            } else {                                                     // (the arch's curve springing from the pillar)
                Direction toPillar = pIn.getAxis() == Direction.Axis.Z ? (k == 1 ? Direction.EAST : Direction.WEST)
                        : (k == 1 ? Direction.SOUTH : Direction.NORTH);
                this.set(ix, G + 4, iz, stairs(Blocks.SANDSTONE_STAIRS, toPillar, true));
            }
        }
        this.set(ix, G + 5, iz, Blocks.CUT_SANDSTONE);
        this.set(ix, G + 6, iz, slab(Blocks.SMOOTH_SANDSTONE_SLAB, SlabType.BOTTOM));
    }

    // a minaret: a square tower, a balcony near the top, a lantern in a little dome
    private void minaret(int cx, int cz) {
        int top = G + 22;
        this.fill(cx - 1, G + 1, cz - 1, cx + 1, top, cz + 1, Blocks.SMOOTH_SANDSTONE);
        this.fill(cx - 1, G + 6, cz - 1, cx + 1, G + 6, cz + 1, Blocks.CUT_SANDSTONE);
        this.fill(cx - 1, G + 14, cz - 1, cx + 1, G + 14, cz + 1, Blocks.CUT_SANDSTONE);
        this.fill(cx - 2, top - 3, cz - 2, cx + 2, top - 3, cz + 2, Blocks.SMOOTH_SANDSTONE_SLAB.defaultBlockState().setValue(net.minecraft.world.level.block.SlabBlock.TYPE, SlabType.TOP));
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) == 2 || Math.abs(dz) == 2) this.set(cx + dx, top - 2, cz + dz, Blocks.SANDSTONE_WALL);
            }
        }
        this.set(cx, top + 1, cz, Blocks.LANTERN);
        this.fill(cx - 1, top + 2, cz - 1, cx + 1, top + 2, cz + 1, slab(Blocks.SMOOTH_SANDSTONE_SLAB, SlabType.BOTTOM));
        this.set(cx, top + 2, cz, Blocks.SMOOTH_SANDSTONE);
        this.set(cx, top + 3, cz, Blocks.LIGHTNING_ROD);
        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) this.set(cx + d[0], top + 1, cz + d[1], Blocks.SANDSTONE_WALL);
    }

    // the Black Box on its marble step
    private void box() {
        this.fill(16, G + 1, 16, 32, G + 1, 32, slab(Blocks.POLISHED_DIORITE_SLAB, SlabType.BOTTOM));
        this.fill(18, G + 1, 18, 30, G + 1, 30, Blocks.POLISHED_DIORITE);
        this.fill(19, G + 2, 19, 29, G + 14, 29, Blocks.BLACK_CONCRETE);
        for (int x = 19; x <= 29; x++) {                                  // the gold band, a little worked
            for (int z = 19; z <= 29; z++) {
                if (x != 19 && x != 29 && z != 19 && z != 29) continue;
                this.set(x, G + 11, z, Blocks.YELLOW_TERRACOTTA);
                this.set(x, G + 12, z, (x + z) % 2 == 0 ? Blocks.YELLOW_GLAZED_TERRACOTTA : Blocks.YELLOW_TERRACOTTA);
            }
        }
        this.fill(23, G + 5, 19, 25, G + 8, 19, Blocks.YELLOW_TERRACOTTA);   // (a door high in its face, shut)
        this.fill(24, G + 5, 19, 24, G + 8, 19, Blocks.GOLD_BLOCK.defaultBlockState());
    }

    // the pilgrims' camp: rugs facing the Box, bedrolls and packs in the arcade, lamps, basins, palms
    private void camp() {
        Block[] rugs = {Blocks.RED_CARPET, Blocks.GREEN_CARPET, Blocks.BLUE_CARPET, Blocks.BROWN_CARPET, Blocks.CYAN_CARPET};
        for (int x = 6; x <= 42; x++) {
            for (int z = 6; z <= 42; z++) {
                int ring = Math.max(Math.abs(x - MID), Math.abs(z - MID));
                if ((ring == 11 || ring == 14 || ring == 17) && this.noise(x, G, z, 1) < 0.7 && Math.min(Math.abs(x - MID), Math.abs(z - MID)) > 2) {
                    this.set(x, G + 1, z, rugs[(int) (this.noise(x, G, z, 2) * rugs.length)]);
                }
            }
        }
        // lamps on posts at the corners of the inner rings
        for (int[] p : new int[][]{{13, 13}, {35, 13}, {13, 35}, {35, 35}, {9, 24}, {39, 24}, {24, 9}, {24, 39}}) {
            this.fill(p[0], G + 1, p[1], p[0], G + 2, p[1], Blocks.DARK_OAK_FENCE);
            this.set(p[0], G + 3, p[1], Blocks.LANTERN);
        }
        // basins of water inside each gateway
        for (int[] p : new int[][]{{24, 7}, {24, 41}, {7, 24}, {41, 24}}) {
            this.set(p[0] - 1, G + 1, p[1], Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
            this.set(p[0] + 1, G + 1, p[1], Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
        }
        // in the arcade: bedrolls, packs, a candle left burning, the odd searcher's scrap of skin
        for (int i = 6; i <= 42; i += 3) {
            if (Math.abs(i - MID) <= 3) continue;
            for (int[] p : new int[][]{{i, 4}, {i, 44}, {4, i}, {44, i}}) {
                double n = this.noise(p[0], G, p[1], 3);
                if (n < 0.35) {
                    this.set(p[0], G + 1, p[1], n < 0.18 ? Blocks.WHITE_CARPET : Blocks.LIGHT_GRAY_CARPET);
                } else if (n < 0.55) {
                    this.set(p[0], G + 1, p[1], Blocks.BARREL);
                } else if (n < 0.62) {
                    this.set(p[0], G + 1, p[1], Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.LIT, true).setValue(CandleBlock.CANDLES, 3));
                } else if (n < 0.7) {
                    this.set(p[0], G + 1, p[1], Blocks.PINK_CARPET);
                }
            }
        }
        // date palms in the corners of the courtyard
        for (int[] p : new int[][]{{8, 8}, {40, 8}, {8, 40}, {40, 40}}) this.palm(p[0], p[1]);
        BlockState lamp = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
        for (int i = 8; i <= 40; i += 8) {
            this.set(i, G + 4, 4, lamp);
            this.set(i, G + 4, 44, lamp);
            this.set(4, G + 4, i, lamp);
            this.set(44, G + 4, i, lamp);
        }
    }

    private void palm(int x, int z) {
        this.set(x, G, z, Blocks.SAND);
        int top = G + 7;
        for (int y = G + 1; y <= top; y++) this.set(x, y, z, Blocks.JUNGLE_LOG);
        BlockState leaves = Blocks.JUNGLE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        this.set(x, top + 1, z, leaves);
        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            this.set(x + d[0], top, z + d[1], leaves);
            this.set(x + 2 * d[0], top, z + 2 * d[1], leaves);
            this.set(x + 3 * d[0], top - 1, z + 3 * d[1], leaves);
        }
        this.set(x + 1, top - 1, z, Blocks.COCOA.defaultBlockState().setValue(net.minecraft.world.level.block.CocoaBlock.FACING, Direction.WEST));
    }
}
