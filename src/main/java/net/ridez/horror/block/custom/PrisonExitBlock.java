package net.ridez.horror.block.custom;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.ridez.horror.dimension.TortureDimension;

// The way out of the Torture dimension: the round portal standing in the water past the end of the pier (made with
// the island, see PrisonIslandGenerator). Jumping into it, a player is sent back to where they came from. It does
// nothing outside that dimension. Nothing stops you passing into it; it can't be broken.
public class PrisonExitBlock extends Block {
    public PrisonExitBlock(Properties pProperties) {
        super(pProperties);
    }

    @Override
    protected void entityInside(BlockState pState, Level pLevel, BlockPos pPos, Entity pEntity) {
        if (!pLevel.isClientSide() && pEntity instanceof ServerPlayer player && TortureDimension.isIn(pLevel) && !player.isOnPortalCooldown()) {
            TortureDimension.sendBack(player);
        }
    }
}
