package net.ridez.horror.client;

import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.ridez.horror.HorrorMod;
import net.ridez.horror.entity.custom.DeadSkinwalkerEntity;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

// Draws a dead Skinwalker (DeadSkinwalkerEntity) with the Skinwalker's model, texture and death animations, at the
// living one's size; no glowing eyes, no shadow. Its body is far bigger than its little hitbox, so it's drawn whenever
// anywhere near the view.
public class DeadSkinwalkerRenderer extends GeoEntityRenderer<DeadSkinwalkerEntity> {
    public DeadSkinwalkerRenderer(EntityRendererProvider.Context pContext) {
        super(pContext, new DefaultedEntityGeoModel<>(ResourceLocation.fromNamespaceAndPath(HorrorMod.MOD_ID, "skinwalker"), false));
        this.withScale(4.5F / 5.75F);
        this.shadowRadius = 0.0F;
    }

    @Override
    public boolean shouldRender(DeadSkinwalkerEntity pEntity, Frustum pFrustum, double pX, double pY, double pZ) {
        return pFrustum.isVisible(pEntity.getBoundingBox().inflate(3.5));
    }
}
