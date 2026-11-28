package net.ridez.horror.worldgen.village;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.ridez.horror.worldgen.compound.ModStructures;

// The custom village's streets (VillageStructure): a grid round every plot, each street ROAD blocks wide, following
// the ground. The two streets either side of the plaza each way are paved (stone, cobbles); the rest are dirt. Over
// water they're plank bridges. A lamp post stands in the middle of every crossing.
public class VillageRoadPiece extends StructurePiece {
    public static final int CELL = VillagePiece.PLOT + 3, ROAD = 3, CELLS = 5, SIZE = CELLS * CELL + ROAD;
    private final int x0, z0;

    private final int base;

    // pBase: the village's one level (the streets' surface is just under it)
    public VillageRoadPiece(int pX, int pZ, int pMinY, int pMaxY, int pBase) {
        super(ModStructures.village_road.get(), 0, new BoundingBox(pX, pMinY, pZ, pX + SIZE - 1, pMaxY, pZ + SIZE - 1));
        this.x0 = pX;
        this.z0 = pZ;
        this.base = pBase;
    }

    public VillageRoadPiece(CompoundTag pTag) {
        super(ModStructures.village_road.get(), pTag);
        this.x0 = this.boundingBox.minX();
        this.z0 = this.boundingBox.minZ();
        this.base = pTag.contains("Base") ? pTag.getInt("Base") : Integer.MIN_VALUE;
    }

    @Override
    protected void addAdditionalSaveData(net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext pContext, CompoundTag pTag) {
        pTag.putInt("Base", this.base);
    }

    private boolean growing(net.minecraft.world.level.block.state.BlockState pState) {
        return pState.is(net.minecraft.tags.BlockTags.LOGS) || pState.is(net.minecraft.tags.BlockTags.LEAVES) || pState.canBeReplaced();
    }

    @Override
    public void postProcess(WorldGenLevel pLevel, StructureManager pStructures, ChunkGenerator pGenerator, RandomSource pRandom,
                            BoundingBox pBox, ChunkPos pChunk, BlockPos pPivot) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        // (being made with the world, the terrain's own heights are there; in a world already made, the ground is found
        // under anything growing on it)
        net.minecraft.world.level.chunk.ChunkAccess here = pLevel.getChunk(pChunk.x, pChunk.z);
        boolean generating = here instanceof net.minecraft.world.level.chunk.ProtoChunk && !(here instanceof net.minecraft.world.level.chunk.ImposterProtoChunk);
        for (int x = Math.max(pBox.minX(), this.x0); x <= Math.min(pBox.maxX(), this.x0 + SIZE - 1); x++) {
            for (int z = Math.max(pBox.minZ(), this.z0); z <= Math.min(pBox.maxZ(), this.z0 + SIZE - 1); z++) {
                int lx = x - this.x0, lz = z - this.z0;
                boolean alongX = lz % CELL < ROAD, alongZ = lx % CELL < ROAD;
                if (!alongX && !alongZ) continue;
                int y;
                if (this.base != Integer.MIN_VALUE) {                      // (on the village's one level: built up under, cut away over)
                    y = this.base - 1;
                    for (int d = 1; d <= 12; d++) {
                        net.minecraft.world.level.block.state.BlockState under = pLevel.getBlockState(at.set(x, y - d, z));
                        if (!under.isAir() && !under.canBeReplaced() || !under.getFluidState().isEmpty()) break;
                        pLevel.setBlock(at, Blocks.DIRT.defaultBlockState(), 2);
                    }
                    for (int h = 5; h <= 12; h++) pLevel.setBlock(at.set(x, y + h, z), Blocks.AIR.defaultBlockState(), 2);
                } else {
                    y = pLevel.getHeight(generating ? Heightmap.Types.WORLD_SURFACE_WG : Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
                    while (!generating && y > pLevel.getMinBuildHeight() && this.growing(pLevel.getBlockState(at.set(x, y, z)))) y--;
                }
                at.set(x, y, z);
                boolean water = !pLevel.getFluidState(at).isEmpty();
                boolean paved = (alongX && (lz / CELL == 2 || lz / CELL == 3)) || (alongZ && (lx / CELL == 2 || lx / CELL == 3));
                Block surface = water ? Blocks.SPRUCE_PLANKS
                        : paved ? (((x * 31 + z * 17) & 7) < 2 ? Blocks.COBBLESTONE : Blocks.STONE_BRICKS) : Blocks.DIRT_PATH;
                pLevel.setBlock(at, surface.defaultBlockState(), 2);
                for (int h = 1; h <= 4; h++) pLevel.setBlock(at.set(x, y + h, z), Blocks.AIR.defaultBlockState(), 2);
                if (alongX && alongZ && lx % CELL == 1 && lz % CELL == 1) {       // the lamp post at the crossing
                    for (int h = 1; h <= 3; h++) {
                        pLevel.setBlock(at.set(x, y + h, z), Blocks.DARK_OAK_FENCE.defaultBlockState(), 2);
                    }
                    pLevel.setBlock(at.set(x, y + 4, z), Blocks.LANTERN.defaultBlockState(), 2);
                }
            }
        }
    }
}
