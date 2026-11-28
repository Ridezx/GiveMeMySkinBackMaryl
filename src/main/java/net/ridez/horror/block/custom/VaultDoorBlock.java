package net.ridez.horror.block.custom;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.phys.BlockHitResult;
import net.ridez.horror.item.ModItems;

// The Sandman compound's vault door: can't be broken, blown up or powered open. Only the Vault Key opens and shuts it
// (the key isn't used up). Without the key it just says it's locked.
public class VaultDoorBlock extends DoorBlock {
    public VaultDoorBlock(Properties pProperties) {
        super(BlockSetType.IRON, pProperties);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack pStack, BlockState pState, Level pLevel, BlockPos pPos, Player pPlayer,
                                              InteractionHand pHand, BlockHitResult pHit) {
        if (!pStack.is(ModItems.vault_key.get())) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!pLevel.isClientSide) {
            this.setOpen(pPlayer, pLevel, pState, pPos, !this.isOpen(pState));
        }
        return ItemInteractionResult.sidedSuccess(pLevel.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState pState, Level pLevel, BlockPos pPos, Player pPlayer, BlockHitResult pHit) {
        if (!pLevel.isClientSide) {
            pPlayer.displayClientMessage(Component.translatable("block.horrormod.vault_door.locked"), true);
        }
        return InteractionResult.sidedSuccess(pLevel.isClientSide);
    }

    @Override
    protected void neighborChanged(BlockState pState, Level pLevel, BlockPos pPos, Block pBlock, BlockPos pFromPos, boolean pIsMoving) {
        // (redstone doesn't open it)
    }
}
