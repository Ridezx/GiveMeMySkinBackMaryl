package net.ridez.horror.block.custom;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.ridez.horror.dimension.TortureDimension;

// The way into Alcatraz (the Torture dimension) for those who break in: the portal in the evidence vault of a Sandman
// compound (see worldgen/compound/SandmanCompoundPiece). Walking into it sends a player there with their items; coming
// back out puts them a little back from it, facing away, so they don't walk straight in again. It works only in the
// Overworld; nothing stops you passing into it; it can't be broken.
public class AlcatrazPortalBlock extends Block {
    public AlcatrazPortalBlock(Properties pProperties) {
        super(pProperties);
    }

    @Override
    protected void entityInside(BlockState pState, Level pLevel, BlockPos pPos, Entity pEntity) {
        if (!pLevel.isClientSide() && pLevel.dimension() == Level.OVERWORLD && pEntity instanceof ServerPlayer player
                && !player.isOnPortalCooldown()) {
            Vec3 ahead = Vec3.directionFromRotation(0.0F, player.getYRot());
            Vec3 back = player.position().subtract(ahead.scale(2.5));
            TortureDimension.sendIn(player, back, player.getYRot() + 180.0F);
        }
    }
}
