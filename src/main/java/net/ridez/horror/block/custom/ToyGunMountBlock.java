package net.ridez.horror.block.custom;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.ridez.horror.block.entity.ToyGunMountBlockEntity;
import net.ridez.horror.item.ModItems;

// The trophy mount in the unnamed man's living room: a wide wooden plaque (nearly two blocks across) high on the wall
// with the Toy Gun on it at life size, like a mounted fish. Right-clicking it (jump up to reach) takes the gun; the plaque stays. The gun is drawn by
// client/ToyGunMountRenderer while GUN is true.
public class ToyGunMountBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final MapCodec<ToyGunMountBlock> CODEC = simpleCodec(ToyGunMountBlock::new);
    public static final BooleanProperty GUN = BooleanProperty.create("gun");

    public ToyGunMountBlock(Properties pProperties) {
        super(pProperties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(GUN, true));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState pState, BlockGetter pLevel, BlockPos pPos, CollisionContext pContext) {
        return MirrorBlock.plate(pState.getValue(FACING), pState.getValue(GUN) ? 6 : 2);
    }

    // Putting the gun back: right-click the empty mount holding a Toy Gun.
    @Override
    protected net.minecraft.world.ItemInteractionResult useItemOn(ItemStack pStack, BlockState pState, Level pLevel, BlockPos pPos, Player pPlayer,
                                                                net.minecraft.world.InteractionHand pHand, BlockHitResult pHit) {
        if (pState.getValue(GUN) || !pStack.is(ModItems.toy_gun.get())) {
            return net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!pLevel.isClientSide) {
            pLevel.setBlock(pPos, pState.setValue(GUN, true), 3);
            pStack.consume(1, pPlayer);
            pLevel.playSound(null, pPos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        return net.minecraft.world.ItemInteractionResult.sidedSuccess(pLevel.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState pState, Level pLevel, BlockPos pPos, Player pPlayer, BlockHitResult pHit) {
        if (!pState.getValue(GUN)) {
            return InteractionResult.PASS;
        }
        if (!pLevel.isClientSide) {
            pLevel.setBlock(pPos, pState.setValue(GUN, false), 3);
            ItemStack gun = new ItemStack(ModItems.toy_gun.get());
            if (!pPlayer.getInventory().add(gun)) {
                pPlayer.drop(gun, false);
            }
            pLevel.playSound(null, pPos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        return InteractionResult.sidedSuccess(pLevel.isClientSide);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext pContext) {
        Direction face = pContext.getClickedFace();
        return this.defaultBlockState().setValue(FACING, face.getAxis().isHorizontal() ? face : pContext.getHorizontalDirection().getOpposite());
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> pBuilder) {
        pBuilder.add(FACING, GUN);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pPos, BlockState pState) {
        return new ToyGunMountBlockEntity(pPos, pState);
    }
}
