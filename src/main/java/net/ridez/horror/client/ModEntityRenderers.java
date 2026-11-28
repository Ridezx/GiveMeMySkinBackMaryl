package net.ridez.horror.client;

import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.ridez.horror.HorrorMod;
import net.ridez.horror.entity.ModEntities;

@Mod.EventBusSubscriber(modid = HorrorMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ModEntityRenderers {
    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        // Draws each projectile as its item (Salt, Dust Ball), like snowballs and eggs.
        event.registerEntityRenderer(ModEntities.salt_projectile.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(ModEntities.dust_ball_projectile.get(), ThrownItemRenderer::new);

        event.registerEntityRenderer(ModEntities.skinwalker.get(), SkinwalkerRenderer::new);
        event.registerEntityRenderer(ModEntities.odie.get(), OdieRenderer::new);
        event.registerEntityRenderer(ModEntities.unnamed_man.get(), UnnamedManRenderer::new);
        event.registerEntityRenderer(ModEntities.sandman.get(), SandmanRenderer::new);
        event.registerEntityRenderer(ModEntities.sandman_bullet.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(ModEntities.hollow.get(), HollowRenderer::new);
        event.registerEntityRenderer(ModEntities.angel.get(), AngelRenderer::new);
        event.registerBlockEntityRenderer(net.ridez.horror.block.entity.ModBlockEntities.signpost.get(), SignpostRenderer::new);
        event.registerBlockEntityRenderer(net.ridez.horror.block.entity.ModBlockEntities.toy_gun_mount.get(), ToyGunMountRenderer::new);
        event.registerBlockEntityRenderer(net.ridez.horror.block.entity.ModBlockEntities.bus.get(), BusRenderer::new);
        event.registerEntityRenderer(ModEntities.dead_skinwalker.get(), DeadSkinwalkerRenderer::new);
        event.registerEntityRenderer(ModEntities.unnamed_child.get(), UnnamedChildRenderer::new);
        event.registerEntityRenderer(ModEntities.jack_in_the_box.get(), JackBoxRenderer::new);

        event.registerEntityRenderer(ModEntities.gustav.get(), context -> new TraderRenderer(context, "gustav"));
        event.registerEntityRenderer(ModEntities.walter.get(), context -> new TraderRenderer(context, "walter"));
        event.registerEntityRenderer(ModEntities.peter.get(), context -> new TraderRenderer(context, "peter"));
        event.registerEntityRenderer(ModEntities.bjorn.get(), context -> new TraderRenderer(context, "bjorn"));
        event.registerEntityRenderer(ModEntities.king.get(), context -> new TraderRenderer(context, "king"));
        event.registerEntityRenderer(ModEntities.mother.get(), context -> new TraderRenderer(context, "mother"));
        event.registerEntityRenderer(ModEntities.frank.get(), context -> new TraderRenderer(context, "frank"));
    }
}
