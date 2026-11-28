package net.ridez.horror.worldgen.cave;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.ridez.horror.worldgen.compound.ModStructures;

import java.util.Optional;

// King's brother's cave (BrotherCavePiece). Only one in a world: its structure set is one ring of one, far out
// (data/horrormod/worldgen/structure_set/kings_brother_cave.json), so it always goes where it lands.
public class BrotherCaveStructure extends Structure {
    public static final MapCodec<BrotherCaveStructure> CODEC = simpleCodec(BrotherCaveStructure::new);

    public BrotherCaveStructure(Structure.StructureSettings pSettings) {
        super(pSettings);
    }

    @Override
    public Optional<Structure.GenerationStub> findGenerationPoint(Structure.GenerationContext pContext) {
        int x0 = pContext.chunkPos().getMinBlockX(), z0 = pContext.chunkPos().getMinBlockZ();
        return onTopOfChunkCenter(pContext, Heightmap.Types.WORLD_SURFACE_WG, builder ->
                builder.addPiece(new BrotherCavePiece(pContext.random(), x0, z0)));
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.kings_brother_cave.get();
    }
}
