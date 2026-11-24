package net.ridez.horror.particle;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.ridez.horror.HorrorMod;

// The mod's particles. ash_flake: the grey flakes falling everywhere in Avolition, like graphite after a fire (drawn by
// client/AshFlakeParticle, seen even in the dark).
public class ModParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, HorrorMod.MOD_ID);

    public static final RegistryObject<SimpleParticleType> ash_flake = PARTICLES.register("ash_flake", () -> new SimpleParticleType(false));

    public static void register(IEventBus eventBus) {
        PARTICLES.register(eventBus);
    }
}
