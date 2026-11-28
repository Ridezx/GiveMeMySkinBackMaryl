package net.ridez.horror.item;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import net.ridez.horror.HorrorMod;
import net.ridez.horror.block.ModBlocks;

public class ModCreativeModeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, HorrorMod.MOD_ID);

    // Every item and block the mod adds, in one tab (the other tabs sort them by kind).
    public static final RegistryObject<CreativeModeTab> give_me_my_skin_back_maryl_all_tab = CREATIVE_MODE_TABS.register("give_me_my_skin_back_maryl_all_tab",
            () -> CreativeModeTab.builder().icon(() -> new ItemStack(ModItems.heroine.get()))
                    .title(Component.translatable("creativetab.horrormod.give_me_my_skin_back_maryl_all"))
                    .displayItems((itemDisplayParameters, output) -> {
                        for (RegistryObject<net.minecraft.world.item.Item> item : ModItems.ITEMS.getEntries()) {
                            output.accept(item.get());
                        }
                    }).build());

    public static final RegistryObject<CreativeModeTab> give_me_my_skin_back_maryl_items_tab = CREATIVE_MODE_TABS.register("give_me_my_skin_back_maryl_items_tab",
            () -> CreativeModeTab.builder().icon(() -> new ItemStack(ModItems.heroine.get()))
                    .title(Component.translatable("creativetab.horrormod.give_me_my_skin_back_maryl_items"))
                    .displayItems((itemDisplayParameters, output) -> {
                        output.accept(ModItems.cloth_strap.get());
                        output.accept(ModItems.salt.get());
                        output.accept(ModItems.heroine.get());
                        output.accept(ModItems.straw.get());
                        output.accept(ModItems.toy_gun.get());
                        output.accept(ModItems.tactical_vest.get());
                        output.accept(ModItems.tactical_boots.get());
                        output.accept(ModItems.crank.get());
                        output.accept(ModBlocks.speedy_car.get());
                        output.accept(ModItems.holy_text.get());
                        output.accept(ModItems.her_favorite_dress.get());
                        output.accept(ModItems.vault_key.get());
                        output.accept(ModItems.skinwalker_spawn_egg.get());
                        output.accept(ModItems.gustav_spawn_egg.get());
                        output.accept(ModItems.walter_spawn_egg.get());
                        output.accept(ModItems.frank_spawn_egg.get());
                        output.accept(ModItems.peter_spawn_egg.get());
                        output.accept(ModItems.bjorn_spawn_egg.get());
                        output.accept(ModItems.king_spawn_egg.get());
                        output.accept(ModItems.mother_spawn_egg.get());
                        output.accept(ModItems.sandman_spawn_egg.get());
                        output.accept(ModItems.hollow_spawn_egg.get());
                        output.accept(ModItems.angel_spawn_egg.get());
                    }).build());

    public static final RegistryObject<CreativeModeTab> give_me_my_skin_back_maryl_blocks_tab = CREATIVE_MODE_TABS.register("give_me_my_skin_back_maryl_blocks_tab",
            () -> CreativeModeTab.builder().icon(() -> new ItemStack(ModBlocks.avolition.get()))
                    .withTabsBefore(give_me_my_skin_back_maryl_items_tab.getId())
                    .title(Component.translatable("creativetab.horrormod.give_me_my_skin_back_maryl_blocks"))
                    .displayItems((itemDisplayParameters, output) -> {
                        output.accept(ModBlocks.avolition.get());
                        output.accept(ModBlocks.playroom_exit.get());
                        output.accept(ModBlocks.painted_sky.get());
                        output.accept(ModBlocks.painted_sun.get());
                        output.accept(ModBlocks.painted_cloud.get());
                        output.accept(ModBlocks.painted_leaves.get());
                        output.accept(ModBlocks.padded_wall.get());
                        output.accept(ModBlocks.prison_exit.get());
                        output.accept(ModBlocks.alcatraz_portal.get());
                        output.accept(ModBlocks.vault_door.get());
                        output.accept(ModBlocks.vault_wall.get());
                        output.accept(ModBlocks.vault_frame.get());
                        output.accept(ModBlocks.wingback_chair.get());
                        output.accept(ModBlocks.mirror.get());
                        output.accept(ModBlocks.dim_lantern.get());
                        output.accept(ModBlocks.toy_gun_mount.get());
                        output.accept(ModBlocks.arena_portal.get());
                        output.accept(ModBlocks.arena_exit.get());
                        output.accept(ModBlocks.painted_leaves_dark.get());
                        output.accept(ModBlocks.painted_bark.get());
                        output.accept(ModBlocks.painted_grass.get());
                        output.accept(ModBlocks.dustbricks.get());
                        output.accept(ModBlocks.aspiraton_block.get());
                        output.accept(ModBlocks.mytoma.get());
                        output.accept(ModBlocks.signpost.get());
                    }).build());

    public static final RegistryObject<CreativeModeTab> give_me_my_skin_back_maryl_tools_tab = CREATIVE_MODE_TABS.register("give_me_my_skin_back_maryl_tools_tab",
            () -> CreativeModeTab.builder().icon(() -> new ItemStack(ModItems.chisel.get()))
                    .title(Component.translatable("creativetab.horrormod.give_me_my_skin_back_maryl_tools"))
                    .displayItems((itemDisplayParameters, output) -> {
                        output.accept(ModItems.chisel.get());
                        output.accept(ModItems.scalpel.get());
                        output.accept(ModItems.tar_bucket.get());
                        output.accept(ModItems.nutrinon_bucket.get());
                    }).build());


    public static final RegistryObject<CreativeModeTab> give_me_my_skin_back_maryl_natural_tab = CREATIVE_MODE_TABS.register("give_me_my_skin_back_maryl_natural_tab",
            () -> CreativeModeTab.builder().icon(() -> new ItemStack(ModBlocks.veinseep.get()))
                    .title(Component.translatable("creativetab.horrormod.give_me_my_skin_back_maryl_natural"))
                    .displayItems((itemDisplayParameters, output) -> {
                        output.accept(ModBlocks.veinseep.get());
                        output.accept(ModBlocks.veinseep_deepslate.get());
                        output.accept(ModBlocks.deadrock_ore.get());
                        output.accept(ModItems.sweet_berry_bush.get());
                        output.accept(ModItems.berry_pile.get());
                        output.accept(ModItems.salt.get());
                    }).build());

    public static final RegistryObject<CreativeModeTab> give_me_my_skin_back_maryl_ingredients_tab = CREATIVE_MODE_TABS.register("give_me_my_skin_back_maryl_ingredients_tab",
            () -> CreativeModeTab.builder().icon(() -> new ItemStack(ModItems.aspiraton.get()))
                    .title(Component.translatable("creativetab.horrormod.give_me_my_skin_back_maryl_ingredients"))
                    .displayItems((itemDisplayParameters, output) -> {
                        output.accept(ModItems.aspiraton.get());
                        output.accept(ModItems.aspiraton_drop.get());
                        output.accept(ModItems.deadrock.get());
                        output.accept(ModItems.meteorite_pickaxe.get());
                        output.accept(ModItems.dust.get());
                        output.accept(ModItems.dust_ball.get());
                    }).build());

    public static final RegistryObject<CreativeModeTab> give_me_my_skin_back_maryl_functional_tab = CREATIVE_MODE_TABS.register("give_me_my_skin_back_maryl_functional_tab",
            () -> CreativeModeTab.builder().icon(() -> new ItemStack(ModBlocks.Magic_Block.get()))
                    .title(Component.translatable("creativetab.horrormod.give_me_my_skin_back_maryl_functional"))
                    .displayItems((itemDisplayParameters, output) -> {
                        output.accept(ModBlocks.Magic_Block.get());
                    }).build());

    public static final RegistryObject<CreativeModeTab> give_me_my_skin_back_maryl_food_tab = CREATIVE_MODE_TABS.register("give_me_my_skin_back_maryl_food_tab",
            () -> CreativeModeTab.builder().icon(() -> new ItemStack(ModItems.pelt.get()))
                    .title(Component.translatable("creativetab.horrormod.give_me_my_skin_back_maryl_food"))
                    .displayItems((itemDisplayParameters, output) -> {
                        output.accept(ModItems.graft.get());
                        output.accept(ModItems.pelt.get());
                        output.accept(ModItems.rotted_pelt.get());
                        output.accept(ModItems.grape_hugs.get());
                    }).build());


    public static void register(IEventBus eventBus) {
        CREATIVE_MODE_TABS.register(eventBus);
    }
}