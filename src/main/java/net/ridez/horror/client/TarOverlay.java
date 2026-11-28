package net.ridez.horror.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.ridez.horror.HorrorMod;
import net.ridez.horror.fluid.TarEffects;

// Stuck in tar, the screen's edges darken with it (like powder snow's frost, but brown-black and dripping:
// textures/misc/tar_outline.png, from art/tools/fluid_textures.py), fully when it starts to hurt (fluid/TarEffects;
// counted the same way here). Drawn over the world, under the HUD's top, by mixin/GuiMixin.
@Mod.EventBusSubscriber(modid = HorrorMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class TarOverlay {
    private static final ResourceLocation OUTLINE = ResourceLocation.fromNamespaceAndPath(HorrorMod.MOD_ID, "textures/misc/tar_outline.png");
    private static int stuck, stuckO;

    private TarOverlay() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent.Post event) {
        var player = Minecraft.getInstance().player;
        stuckO = stuck;
        if (player == null) {
            stuck = 0;
        } else if (TarEffects.stuckIn(player)) {
            stuck = Math.min(stuck + 1, TarEffects.STUCK_TICKS);
        } else {
            stuck = Math.max(0, stuck - 2);
        }
    }

    public static void render(GuiGraphics pGraphics, float pPartialTick) {
        float k = (stuckO + (stuck - stuckO) * pPartialTick) / TarEffects.STUCK_TICKS;
        if (k <= 0.0F || Minecraft.getInstance().player == null || Minecraft.getInstance().player.isSpectator()) return;
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        pGraphics.setColor(1.0F, 1.0F, 1.0F, Math.min(1.0F, k));
        pGraphics.blit(OUTLINE, 0, 0, -90, 0.0F, 0.0F, pGraphics.guiWidth(), pGraphics.guiHeight(), pGraphics.guiWidth(), pGraphics.guiHeight());
        pGraphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
    }
}
