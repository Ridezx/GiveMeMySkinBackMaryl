package net.ridez.horror.worldgen.compound;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

// The Sandman compound: a police station held by Sandmen, with the way into Alcatraz in its basement's evidence vault
// (SandmanCompoundPiece builds it). Only on fairly flat dry land: the four corners of its lot within 6 blocks of each
// other in height, and no water at its middle.
public class SandmanCompoundStructure extends Structure {
    public static final MapCodec<SandmanCompoundStructure> CODEC = simpleCodec(SandmanCompoundStructure::new);

    public SandmanCompoundStructure(Structure.StructureSettings pSettings) {
        super(pSettings);
    }

    @Override
    public Optional<Structure.GenerationStub> findGenerationPoint(Structure.GenerationContext pContext) {
        int x0 = pContext.chunkPos().getMinBlockX(), z0 = pContext.chunkPos().getMinBlockZ();
        int min = Integer.MAX_VALUE, max = Integer.MIN_VALUE;
        for (int[] c : new int[][]{{0, 0}, {SandmanCompoundPiece.WIDTH, 0}, {0, SandmanCompoundPiece.DEPTH},
                {SandmanCompoundPiece.WIDTH, SandmanCompoundPiece.DEPTH}, {SandmanCompoundPiece.WIDTH / 2, SandmanCompoundPiece.DEPTH / 2}}) {
            int h = height(pContext, x0 + c[0], z0 + c[1], Heightmap.Types.WORLD_SURFACE_WG);
            min = Math.min(min, h);
            max = Math.max(max, h);
        }
        int mx = x0 + SandmanCompoundPiece.WIDTH / 2, mz = z0 + SandmanCompoundPiece.DEPTH / 2;
        if (max - min > 6 || height(pContext, mx, mz, Heightmap.Types.OCEAN_FLOOR_WG) < height(pContext, mx, mz, Heightmap.Types.WORLD_SURFACE_WG)) {
            return Optional.empty();
        }
        return onTopOfChunkCenter(pContext, Heightmap.Types.WORLD_SURFACE_WG, builder ->
                builder.addPiece(new SandmanCompoundPiece(pContext.random(), x0, z0)));
    }

    private static int height(Structure.GenerationContext pContext, int pX, int pZ, Heightmap.Types pType) {
        return pContext.chunkGenerator().getFirstOccupiedHeight(pX, pZ, pType, pContext.heightAccessor(), pContext.randomState());
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.sandman_compound.get();
    }
}
