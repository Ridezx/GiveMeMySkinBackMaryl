package net.ridez.horror.block.custom;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

// A thin flat thing hung on a wall (the mirrors that don't reflect, in the house's Denial floor; the Toy Gun's mount
// builds on it). FACING is the way its front looks, away from the wall behind it.
public class MirrorBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<MirrorBlock> CODEC = simpleCodec(MirrorBlock::new);

    public MirrorBlock(Properties pProperties) {
        super(pProperties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    // a plate pDepth/16 thick against the wall behind it
    public static VoxelShape plate(Direction pFacing, double pDepth) {
        return switch (pFacing) {
            case SOUTH -> Block.box(0, 0, 0, 16, 16, pDepth);
            case WEST -> Block.box(16 - pDepth, 0, 0, 16, 16, 16);
            case EAST -> Block.box(0, 0, 0, pDepth, 16, 16);
            default -> Block.box(0, 0, 16 - pDepth, 16, 16, 16);
        };
    }

    @Override
    protected VoxelShape getShape(BlockState pState, BlockGetter pLevel, BlockPos pPos, CollisionContext pContext) {
        return plate(pState.getValue(FACING), 1);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext pContext) {
        Direction face = pContext.getClickedFace();
        return this.defaultBlockState().setValue(FACING, face.getAxis().isHorizontal() ? face : pContext.getHorizontalDirection().getOpposite());
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> pBuilder) {
        pBuilder.add(FACING);
    }
}
