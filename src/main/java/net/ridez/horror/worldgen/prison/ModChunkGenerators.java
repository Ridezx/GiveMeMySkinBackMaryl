package net.ridez.horror.worldgen.prison;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import net.ridez.horror.HorrorMod;

// The mod's own world generators (named in a dimension's JSON by "type").
public class ModChunkGenerators {
    public static final DeferredRegister<MapCodec<? extends ChunkGenerator>> CHUNK_GENERATORS =
            DeferredRegister.create(Registries.CHUNK_GENERATOR, HorrorMod.MOD_ID);

    public static final RegistryObject<MapCodec<PrisonIslandGenerator>> prison_island =
            CHUNK_GENERATORS.register("prison_island", () -> PrisonIslandGenerator.CODEC);

    public static void register(IEventBus eventBus) {
        CHUNK_GENERATORS.register(eventBus);
    }
}
