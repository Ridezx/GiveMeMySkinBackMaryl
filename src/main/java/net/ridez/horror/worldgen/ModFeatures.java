package net.ridez.horror.worldgen;

import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.ridez.horror.HorrorMod;

public class ModFeatures {
    public static final DeferredRegister<Feature<?>> FEATURES =
            DeferredRegister.create(ForgeRegistries.FEATURES, HorrorMod.MOD_ID);

    public static final RegistryObject<Feature<NoneFeatureConfiguration>> tar_pit =
            FEATURES.register("tar_pit", () -> new TarPitFeature(NoneFeatureConfiguration.CODEC));
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> aspiraton_veins =
            FEATURES.register("aspiraton_veins", () -> new AspiratonVeinFeature(NoneFeatureConfiguration.CODEC));

    // (placement filters for the mod's placed features)
    public static final DeferredRegister<net.minecraft.world.level.levelgen.placement.PlacementModifierType<?>> PLACEMENT_MODIFIERS =
            DeferredRegister.create(net.minecraft.core.registries.Registries.PLACEMENT_MODIFIER_TYPE, HorrorMod.MOD_ID);

    public static final RegistryObject<net.minecraft.world.level.levelgen.placement.PlacementModifierType<FarFromVillagesFilter>> far_from_villages =
            PLACEMENT_MODIFIERS.register("far_from_villages", () -> () -> FarFromVillagesFilter.CODEC);

    public static void register(IEventBus eventBus) {
        FEATURES.register(eventBus);
        PLACEMENT_MODIFIERS.register(eventBus);
    }
}
