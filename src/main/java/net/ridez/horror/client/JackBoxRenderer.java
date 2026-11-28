package net.ridez.horror.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.ridez.horror.entity.custom.JackBoxEntity;
import net.ridez.horror.item.ModItems;

// The jack-in-the-box on its stand: the Crank item (the mod's jack-in-the-box), standing, facing down the plaza, lit as
// Avolition's lights come on.
public class JackBoxRenderer extends EntityRenderer<JackBoxEntity> {
    private final ItemRenderer items;

    public JackBoxRenderer(EntityRendererProvider.Context pContext) {
        super(pContext);
        this.items = pContext.getItemRenderer();
    }

    @Override
    public void render(JackBoxEntity pEntity, float pYaw, float pPartialTick, PoseStack pPose, MultiBufferSource pBuffers, int pLight) {
        pPose.pushPose();
        pPose.translate(0, 0.21, 0);                                    // (the 3D box's foot on the stand)
        pPose.mulPose(Axis.YP.rotationDegrees(180));
        pPose.scale(0.62F, 0.62F, 0.62F);
        int light = (int) (12 * AvolitionRenderer.revealAt(pEntity.getX(), pEntity.getZ()));
        this.items.renderStatic(new ItemStack(ModItems.crank.get()), ItemDisplayContext.FIXED, (light << 4) | (light << 20),
                OverlayTexture.NO_OVERLAY, pPose, pBuffers, pEntity.level(), pEntity.getId());
        pPose.popPose();
        super.render(pEntity, pYaw, pPartialTick, pPose, pBuffers, pLight);
    }

    @Override
    public ResourceLocation getTextureLocation(JackBoxEntity pEntity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
