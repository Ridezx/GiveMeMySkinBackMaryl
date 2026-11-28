package net.ridez.horror.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.StructureTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;

// A placement filter (`horrormod:far_from_villages`, "distance" in blocks): only lets a feature be placed if no village
// (any structure in the #minecraft:village tag, so modded villages count) could start within that distance. Villages
// aren't generated yet when features are placed, so it asks the world's structure placement where villages would go
// (the chunks their spread picks) and whether the biome there takes one, the way pillager outposts keep away from them.
public class FarFromVillagesFilter extends PlacementFilter {
    public static final MapCodec<FarFromVillagesFilter> CODEC =
            Codec.intRange(0, 1024).fieldOf("distance").xmap(FarFromVillagesFilter::new, f -> f.distance);
    private final int distance;

    public FarFromVillagesFilter(int pDistance) {
        this.distance = pDistance;
    }

    @Override
    protected boolean shouldPlace(PlacementContext pContext, RandomSource pRandom, BlockPos pPos) {
        ServerLevel level = pContext.getLevel().getLevel();
        ChunkGeneratorStructureState state = level.getChunkSource().getGeneratorState();
        var biomes = pContext.generator().getBiomeSource();
        int cx = pPos.getX() >> 4, cz = pPos.getZ() >> 4, range = (this.distance >> 4) + 1;
        long reach = (long) (this.distance + 8) * (this.distance + 8);
        for (Holder<StructureSet> set : state.possibleStructureSets()) {
            boolean villages = set.value().structures().stream().anyMatch(s -> s.structure().is(StructureTags.VILLAGE));
            if (!villages) {
                continue;
            }
            for (int x = cx - range; x <= cx + range; x++) {
                for (int z = cz - range; z <= cz + range; z++) {
                    int mx = (x << 4) + 8, mz = (z << 4) + 8;
                    long dx = mx - pPos.getX(), dz = mz - pPos.getZ();
                    if (dx * dx + dz * dz > reach || !set.value().placement().isStructureChunk(state, x, z)) {
                        continue;
                    }
                    Holder<Biome> biome = biomes.getNoiseBiome(QuartPos.fromBlock(mx), QuartPos.fromBlock(level.getSeaLevel()),
                            QuartPos.fromBlock(mz), state.randomState().sampler());
                    for (StructureSet.StructureSelectionEntry entry : set.value().structures()) {
                        Structure structure = entry.structure().value();
                        if (entry.structure().is(StructureTags.VILLAGE) && structure.biomes().contains(biome)) {
                            return false;                               // (a village could start there)
                        }
                    }
                }
            }
        }
        return true;
    }

    @Override
    public PlacementModifierType<?> type() {
        return ModFeatures.far_from_villages.get();
    }
}
