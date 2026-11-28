package net.ridez.horror.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.phys.Vec3;

import net.minecraft.client.model.VillagerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.ridez.horror.HorrorMod;
import net.ridez.horror.entity.custom.TraderEntity;

// Placeholder: draws a trader with the vanilla villager model and its own texture
// (textures/entity/<name>.png, villager UV layout). Swap in a custom model once one is designed.
public class TraderRenderer extends MobRenderer<TraderEntity, VillagerModel<TraderEntity>> {
    private static final int NAME_COLOUR = 0xFFF4E8DA, NAME_EDGE = 0xFF5A0E10;
    private final ResourceLocation texture;

    public TraderRenderer(EntityRendererProvider.Context pContext, String name) {
        super(pContext, new VillagerModel<>(pContext.bakeLayer(ModelLayers.VILLAGER)), 0.5F);
        this.texture = ResourceLocation.fromNamespaceAndPath(HorrorMod.MOD_ID, "textures/entity/" + name + ".png");
    }

    @Override
    public ResourceLocation getTextureLocation(TraderEntity pEntity) {
        return this.texture;
    }

    // His name over his head only while the player's crosshair is on him.
    @Override
    protected boolean shouldShowName(TraderEntity pEntity) {
        return pEntity == this.entityRenderDispatcher.crosshairPickEntity;
    }

    // The mod's own name tag, not vanilla's grey box: his name in warm ivory, edged all round in dark blood red, a
    // little larger than vanilla's, always clear whatever the light.
    @Override
    protected void renderNameTag(TraderEntity pEntity, Component pDisplayName, PoseStack pPoseStack, MultiBufferSource pBufferSource, int pPackedLight, float pPartialTick) {
        Vec3 at = pEntity.getAttachments().getNullable(EntityAttachment.NAME_TAG, 0, pEntity.getViewYRot(pPartialTick));
        if (at == null || this.entityRenderDispatcher.distanceToSqr(pEntity) > 32 * 32) {
            return;
        }
        pPoseStack.pushPose();
        pPoseStack.translate(at.x, at.y + 0.55, at.z);
        pPoseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
        pPoseStack.scale(0.03F, -0.03F, 0.03F);
        Font font = this.getFont();
        FormattedCharSequence name = pDisplayName.getVisualOrderText();
        font.drawInBatch8xOutline(name, -font.width(name) / 2.0F, 0, NAME_COLOUR, NAME_EDGE, pPoseStack.last().pose(), pBufferSource,
                LightTexture.FULL_BRIGHT);
        pPoseStack.popPose();
    }
}
