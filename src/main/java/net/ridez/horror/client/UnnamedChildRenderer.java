package net.ridez.horror.client;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.ridez.horror.HorrorMod;
import net.ridez.horror.entity.custom.UnnamedChildEntity;

// The unnamed man as a child: the player model with a child's proportions (the entity is a baby), always sitting,
// his skin from art/tools/unnamed_child_texture.py. Lit by the light that falls on his throne once Avolition's lights
// have come on to him (dark until then), and he casts no shadow.
public class UnnamedChildRenderer extends HumanoidMobRenderer<UnnamedChildEntity, PlayerModel<UnnamedChildEntity>> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(HorrorMod.MOD_ID, "textures/entity/unnamed_child.png");

    public UnnamedChildRenderer(EntityRendererProvider.Context pContext) {
        super(pContext, new SittingModel(pContext.bakeLayer(ModelLayers.PLAYER)), 0.0F);
    }

    @Override
    public ResourceLocation getTextureLocation(UnnamedChildEntity pEntity) {
        return TEXTURE;
    }

    @Override
    protected int getBlockLightLevel(UnnamedChildEntity pEntity, BlockPos pPos) {
        return (int) Math.round(9 * AvolitionRenderer.revealAt(pEntity.getX(), pEntity.getZ()));   // (lit as the lights come on)
    }

    private static class SittingModel extends PlayerModel<UnnamedChildEntity> {
        SittingModel(ModelPart pRoot) {
            super(pRoot, false);
        }

        @Override
        public void setupAnim(UnnamedChildEntity pEntity, float pLimbSwing, float pLimbSwingAmount, float pAgeInTicks, float pNetHeadYaw, float pHeadPitch) {
            this.riding = true;
            super.setupAnim(pEntity, pLimbSwing, pLimbSwingAmount, pAgeInTicks, pNetHeadYaw, pHeadPitch);
        }
    }
}
