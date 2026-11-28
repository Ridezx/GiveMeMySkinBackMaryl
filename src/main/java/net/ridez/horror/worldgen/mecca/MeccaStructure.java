package net.ridez.horror.worldgen.mecca;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.ridez.horror.worldgen.compound.ModStructures;

import java.util.Optional;

// The Mecca Black Box (MeccaPiece builds it): in deserts, on fairly level ground only (its corners within 8 blocks of
// each other in height).
public class MeccaStructure extends Structure {
    public static final MapCodec<MeccaStructure> CODEC = simpleCodec(MeccaStructure::new);

    public MeccaStructure(Structure.StructureSettings pSettings) {
        super(pSettings);
    }

    @Override
    public Optional<Structure.GenerationStub> findGenerationPoint(Structure.GenerationContext pContext) {
        int x0 = pContext.chunkPos().getMinBlockX(), z0 = pContext.chunkPos().getMinBlockZ(), s = MeccaPiece.SIZE - 1;
        int min = Integer.MAX_VALUE, max = Integer.MIN_VALUE;
        for (int[] c : new int[][]{{0, 0}, {s, 0}, {0, s}, {s, s}, {s / 2, s / 2}}) {
            int h = pContext.chunkGenerator().getFirstOccupiedHeight(x0 + c[0], z0 + c[1], Heightmap.Types.WORLD_SURFACE_WG,
                    pContext.heightAccessor(), pContext.randomState());
            min = Math.min(min, h);
            max = Math.max(max, h);
        }
        if (max - min > 8) {
            return Optional.empty();
        }
        return onTopOfChunkCenter(pContext, Heightmap.Types.WORLD_SURFACE_WG, builder ->
                builder.addPiece(new MeccaPiece(pContext.random(), x0, z0)));
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.mecca.get();
    }
}
