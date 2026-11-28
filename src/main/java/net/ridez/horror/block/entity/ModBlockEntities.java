package net.ridez.horror.block.entity;

import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.ridez.horror.HorrorMod;
import net.ridez.horror.block.ModBlocks;

public class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HorrorMod.MOD_ID);

    public static final RegistryObject<BlockEntityType<SignpostBlockEntity>> signpost = BLOCK_ENTITIES.register("signpost",
            () -> BlockEntityType.Builder.of(SignpostBlockEntity::new, ModBlocks.signpost.get()).build(null));

    public static final RegistryObject<BlockEntityType<ToyGunMountBlockEntity>> toy_gun_mount = BLOCK_ENTITIES.register("toy_gun_mount",
            () -> BlockEntityType.Builder.of(ToyGunMountBlockEntity::new, ModBlocks.toy_gun_mount.get()).build(null));

    public static final RegistryObject<BlockEntityType<BusBlockEntity>> bus = BLOCK_ENTITIES.register("bus",
            () -> BlockEntityType.Builder.of(BusBlockEntity::new, ModBlocks.bus.get()).build(null));

    public static void register(IEventBus eventBus) {
        BLOCK_ENTITIES.register(eventBus);
    }
}
