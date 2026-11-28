package net.ridez.horror.worldgen.cave;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.GlowLichenBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.ridez.horror.entity.ModEntities;
import net.ridez.horror.entity.custom.SkinwalkerEntity;
import net.ridez.horror.worldgen.compound.CodePiece;
import net.ridez.horror.worldgen.compound.ModStructures;

// King's brother's cave (first version; only one in a world, see BrotherCaveStructure): a crack in the ground winding
// down into a cavern where he lived out his last days as a man. His camp is still there (a bedroll, a cold fire, his
// pack, the bones of what he ate, scratches in the floor), and so is he: a Skinwalker, asleep by the fire, kept for
// good and marked in its saved data (KINGS_BROTHER) for King's quest to find.
// In its own frame: x and z 0..32, y up from below the cavern (0); the ground is at about SURFACE.
public class BrotherCavePiece extends CodePiece {
    public static final String KINGS_BROTHER = "horrormod_kings_brother";
    private static final int SIZE = 33, HEIGHT = 42, SURFACE = 34;
    private static final double[] HALL = {16, 9, 20, 11, 5, 9};            // the cavern: middle and radii (x, y, z)
    private static final double[][] TUNNEL = {{16, 36, 2}, {23, 30, 4}, {26, 24, 9}, {21, 18, 8}, {13, 14, 9}, {15, 10, 14}};
    private boolean placed;

    public BrotherCavePiece(RandomSource pRandom, int pX, int pZ) {
        super(ModStructures.brother_cave_piece.get(), pX, 64, pZ, SIZE, HEIGHT, SIZE, getRandomHorizontalDirection(pRandom));
    }

    public BrotherCavePiece(CompoundTag pTag) {
        super(ModStructures.brother_cave_piece.get(), pTag);
        this.placed = pTag.getBoolean("Placed");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext pContext, CompoundTag pTag) {
        super.addAdditionalSaveData(pContext, pTag);
        pTag.putBoolean("Placed", this.placed);
    }

    @Override
    public void postProcess(WorldGenLevel pLevel, StructureManager pStructures, ChunkGenerator pGenerator, RandomSource pRandom,
                            BoundingBox pBox, ChunkPos pChunk, BlockPos pPivot) {
        if (!this.updateAverageGroundHeight(pLevel, pBox, -SURFACE)) {
            return;
        }
        this.begin(pLevel, pBox);
        // carve the cavern and the tunnel, then close them in with rock wherever they'd open onto air or water
        for (int x = 0; x < SIZE; x++) {
            for (int y = 1; y < HEIGHT; y++) {
                for (int z = 0; z < SIZE; z++) {
                    double d = this.depth(x, y, z);
                    if (d < 1.0) {
                        if (y <= SURFACE - 1 || d < 0.85) this.set(x, y, z, Blocks.CAVE_AIR);
                    } else if (d < 1.6 && y < SURFACE - 1) {
                        BlockState here = this.get(x, y, z);
                        if (here.isAir() || !here.getFluidState().isEmpty()) this.set(x, y, z, this.rock(x, y, z));
                    }
                }
            }
        }
        // a floor to stand on: level the bottom of the cavern
        for (int x = 5; x <= 27; x++) {
            for (int z = 11; z <= 29; z++) {
                if (this.get(x, 5, z).isAir() && this.depth(x, 5, z) < 1.0) this.set(x, 4, z, this.rock(x, 4, z));
            }
        }
        this.entrance();
        this.camp();
        this.brother();
    }

    // how far (x, y, z) is into the cavern or the tunnel: under 1 is inside
    private double depth(int x, int y, int z) {
        double wobble = (this.noise(x, y, z, 11) - 0.5) * 0.25;
        double dx = (x - HALL[0]) / HALL[3], dy = (y - HALL[1]) / HALL[4], dz = (z - HALL[2]) / HALL[5];
        double best = Math.sqrt(dx * dx + dy * dy + dz * dz) + wobble;
        for (int i = 0; i + 1 < TUNNEL.length; i++) {
            double[] a = TUNNEL[i], b = TUNNEL[i + 1];
            double abx = b[0] - a[0], aby = b[1] - a[1], abz = b[2] - a[2];
            double t = Mth.clamp(((x - a[0]) * abx + (y - a[1]) * aby + (z - a[2]) * abz) / (abx * abx + aby * aby + abz * abz), 0, 1);
            double px = a[0] + abx * t - x, py = a[1] + aby * t - y, pz = a[2] + abz * t - z;
            best = Math.min(best, Math.sqrt(px * px + py * py * 0.8 + pz * pz) / 1.9 + wobble);
        }
        return best;
    }

    private BlockState rock(int x, int y, int z) {
        double n = this.noise(x, y, z, 12);
        Block b = this.world(x, y, z).getY() < 0 ? (n < 0.8 ? Blocks.DEEPSLATE : Blocks.TUFF) : (n < 0.75 ? Blocks.STONE : n < 0.9 ? Blocks.ANDESITE : Blocks.GRAVEL);
        return b.defaultBlockState();
    }

    // A heap of mossy boulders round the crack in the ground, open on its north side, a skull on a stake by it: a mark
    // anyone can see from a distance that something's down there.
    private void entrance() {
        int ground = SURFACE - 1;
        for (int x = 9; x <= 27; x++) {
            for (int z = 0; z <= 11; z++) {
                double d = Math.hypot(x - 19.0, (z - 3.5) * 1.3);
                double n = this.noise(x, ground, z, 14);
                int height = (int) Math.round((7.5 - d) * 0.9 + n * 1.5);
                if (d < 3.0 || d > 7.5 || height <= 0 || (z <= 2 && Math.abs(x - 17) <= 2)) continue;
                for (int h = 0; h <= height; h++) {
                    if (this.depth(x, ground + h, z) < 1.1) continue;     // (never across the way down)
                    double m = this.noise(x, ground + h, z, 15);
                    Block b = m < 0.35 ? Blocks.MOSSY_COBBLESTONE : m < 0.65 ? Blocks.COBBLESTONE : m < 0.85 ? Blocks.ANDESITE : Blocks.STONE;
                    this.set(x, ground + h, z, b);
                }
                if (this.noise(x, ground, z, 16) < 0.25) this.set(x, ground + height + 1, z, Blocks.MOSS_CARPET);
            }
        }
        this.set(13, SURFACE, 1, Blocks.SPRUCE_FENCE);
        this.set(13, SURFACE + 1, 1, Blocks.SPRUCE_FENCE);
        this.set(13, SURFACE + 2, 1, Blocks.SKELETON_SKULL);
        this.set(15, SURFACE, 0, Blocks.COBWEB);
    }

    // his camp in the middle of the cavern
    private void camp() {
        int y = 5;
        this.set(16, y, 22, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false));
        for (int[] p : new int[][]{{15, 22}, {17, 22}, {16, 21}, {16, 23}}) this.set(p[0], y, p[1], Blocks.COBBLESTONE_SLAB);
        this.set(12, y, 23, Blocks.BROWN_CARPET);                         // the bedroll and its rolled-up pillow
        this.set(12, y, 24, Blocks.BROWN_CARPET);
        this.set(12, y, 25, Blocks.WHITE_CARPET);
        this.set(13, y, 25, Blocks.BARREL);                               // his pack
        this.set(19, y, 25, Blocks.BONE_BLOCK);                           // what he ate
        this.set(20, y, 25, Blocks.BONE_BLOCK.defaultBlockState().setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, Direction.Axis.X));
        this.set(20, y, 24, Blocks.SKELETON_SKULL);
        for (int[] p : new int[][]{{14, 19}, {17, 18}, {19, 21}, {11, 20}}) this.set(p[0], y, p[1], Blocks.REDSTONE_WIRE);   // (blood)
        this.set(10, y, 21, Blocks.COBWEB);
        this.set(22, y, 26, Blocks.COBWEB);
        // a little glow lichen on the walls, enough to see by
        for (int x = 5; x <= 27; x++) {
            for (int z = 11; z <= 29; z++) {
                for (int yy = 5; yy <= 12; yy++) {
                    if (!this.get(x, yy, z).isAir() || this.noise(x, yy, z, 13) > 0.03) continue;
                    for (Direction d : Direction.values()) {
                        BlockState next = this.get(x + d.getStepX(), yy + d.getStepY(), z + d.getStepZ());
                        if (next.isSolid()) {
                            this.set(x, yy, z, Blocks.GLOW_LICHEN.defaultBlockState().setValue(GlowLichenBlock.getFaceProperty(d), true));
                            break;
                        }
                    }
                }
            }
        }
    }

    // King's brother, asleep by his fire
    private void brother() {
        if (this.placed || !this.inside(18, 5, 20)) {
            return;
        }
        SkinwalkerEntity brother = ModEntities.skinwalker.get().create(this.level.getLevel());
        if (brother == null) {
            return;
        }
        this.placed = true;
        brother.finalizeSpawn(this.level, this.level.getCurrentDifficultyAt(this.world(18, 5, 20)), MobSpawnType.STRUCTURE, null);
        brother.setPersistenceRequired();
        brother.getPersistentData().putBoolean(KINGS_BROTHER, true);
        brother.makeSleepy();
        this.spawn(brother, 18.5, 5, 20.5, Direction.WEST);
    }
}
