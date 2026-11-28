package net.ridez.horror.worldgen.bus;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.ridez.horror.worldgen.compound.ModStructures;

import java.util.Optional;

// An abandoned bus (BusPiece): on nearly flat dry ground only (its corners within 4 blocks of each other in height; any land biome).
public class BusStructure extends Structure {
    public static final MapCodec<BusStructure> CODEC = simpleCodec(BusStructure::new);

    public BusStructure(Structure.StructureSettings pSettings) {
        super(pSettings);
    }

    @Override
    public Optional<Structure.GenerationStub> findGenerationPoint(Structure.GenerationContext pContext) {
        int x0 = pContext.chunkPos().getMinBlockX(), z0 = pContext.chunkPos().getMinBlockZ();
        int min = Integer.MAX_VALUE, max = Integer.MIN_VALUE;
        for (int[] c : new int[][]{{0, 0}, {6, 0}, {0, 15}, {6, 15}}) {
            int h = height(pContext, x0 + c[0], z0 + c[1], Heightmap.Types.WORLD_SURFACE_WG);
            if (height(pContext, x0 + c[0], z0 + c[1], Heightmap.Types.OCEAN_FLOOR_WG) < h) return Optional.empty();
            min = Math.min(min, h);
            max = Math.max(max, h);
        }
        if (max - min > 4) {
            return Optional.empty();
        }
        return onTopOfChunkCenter(pContext, Heightmap.Types.WORLD_SURFACE_WG, builder ->
                builder.addPiece(new BusPiece(pContext.random(), x0, z0)));
    }

    private static int height(Structure.GenerationContext pContext, int pX, int pZ, Heightmap.Types pType) {
        return pContext.chunkGenerator().getFirstOccupiedHeight(pX, pZ, pType, pContext.heightAccessor(), pContext.randomState());
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.bus.get();
    }
}
