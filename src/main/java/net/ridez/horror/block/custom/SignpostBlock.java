package net.ridez.horror.block.custom;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.ridez.horror.block.entity.ModBlockEntities;
import net.ridez.horror.block.entity.SignpostBlockEntity;
import org.jetbrains.annotations.Nullable;

// A weathered wooden signpost, found here and there in the wild: one arm pointing to the nearest village, carved with
// how far it is. The post and arm are drawn by client/SignpostRenderer from its block entity (which finds the village
// once, the first time it's loaded); you bump into the post.
public class SignpostBlock extends BaseEntityBlock {
    public static final MapCodec<SignpostBlock> CODEC = simpleCodec(SignpostBlock::new);
    private static final VoxelShape POST = box(6, 0, 6, 10, 16, 10);

    public SignpostBlock(Properties pProperties) {
        super(pProperties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState pState) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    protected VoxelShape getShape(BlockState pState, BlockGetter pLevel, BlockPos pPos, CollisionContext pContext) {
        return POST;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pPos, BlockState pState) {
        return new SignpostBlockEntity(pPos, pState);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level pLevel, BlockState pState, BlockEntityType<T> pType) {
        return pLevel.isClientSide ? null : createTickerHelper(pType, ModBlockEntities.signpost.get(), SignpostBlockEntity::serverTick);
    }
}
