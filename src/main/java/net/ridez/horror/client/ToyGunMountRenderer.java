package net.ridez.horror.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.ridez.horror.block.custom.ToyGunMountBlock;
import net.ridez.horror.block.entity.ToyGunMountBlockEntity;
import net.ridez.horror.item.ModItems;

// Draws the Toy Gun lying on its mount (ToyGunMountBlock), side on, muzzle to the right, while it's still there.
public class ToyGunMountRenderer implements BlockEntityRenderer<ToyGunMountBlockEntity> {
    private ItemStack gun;

    public ToyGunMountRenderer(BlockEntityRendererProvider.Context pContext) {
    }

    @Override
    public void render(ToyGunMountBlockEntity pMount, float pPartialTick, PoseStack pPose, MultiBufferSource pBuffers, int pLight, int pOverlay) {
        BlockState state = pMount.getBlockState();
        if (!state.hasProperty(ToyGunMountBlock.GUN) || !state.getValue(ToyGunMountBlock.GUN)) {
            return;
        }
        if (this.gun == null) {
            this.gun = new ItemStack(ModItems.toy_gun.get());
        }
        pPose.pushPose();
        pPose.translate(0.5, 0.5, 0.5);
        pPose.mulPose(Axis.YP.rotationDegrees(-state.getValue(ToyGunMountBlock.FACING).toYRot()));
        pPose.translate(0.0, 0.0, -(0.5 - 3.0 / 16.0));                // (the plaque is behind, at -z; the gun just out from it)
        pPose.mulPose(Axis.YP.rotationDegrees(180.0F));
        pPose.mulPose(Axis.ZP.rotationDegrees(45.0F));                // (its picture runs corner to corner: laid level)
        pPose.scale(1.7F, 1.7F, 1.7F);                                // (life size, across the whole plaque)
        Minecraft.getInstance().getItemRenderer().renderStatic(this.gun, ItemDisplayContext.FIXED, pLight, pOverlay, pPose, pBuffers,
                pMount.getLevel(), (int) pMount.getBlockPos().asLong());
        pPose.popPose();
    }
}
