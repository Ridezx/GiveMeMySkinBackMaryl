package net.ridez.horror.worldgen.house;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.ridez.horror.worldgen.compound.ModStructures;

import java.util.Optional;

// The unnamed man's house. Its structure set places exactly one in a world, close to the middle (concentric rings,
// one ring of one: data/horrormod/worldgen/structure_set/unnamed_house.json), so it always goes where it lands.
public class UnnamedHouseStructure extends Structure {
    public static final MapCodec<UnnamedHouseStructure> CODEC = simpleCodec(UnnamedHouseStructure::new);

    public UnnamedHouseStructure(Structure.StructureSettings pSettings) {
        super(pSettings);
    }

    @Override
    public Optional<Structure.GenerationStub> findGenerationPoint(Structure.GenerationContext pContext) {
        int x0 = pContext.chunkPos().getMinBlockX(), z0 = pContext.chunkPos().getMinBlockZ();
        return onTopOfChunkCenter(pContext, Heightmap.Types.WORLD_SURFACE_WG, builder ->
                builder.addPiece(new UnnamedHousePiece(pContext.random(), x0, z0)));
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.unnamed_house.get();
    }
}
