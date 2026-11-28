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
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

// The unnamed man's chair: a big, tall wingback in dark buttoned leather, its seat and back soaked with his blood
// (models/block/wingback_chair*.json, written by art/tools/wingback_chair_model.py: a block and a quarter wide and
// deep and two blocks high, spilling a little over the blocks round it). FACING is the way someone sitting in it looks; its back is to the other side.
public class WingbackChairBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<WingbackChairBlock> CODEC = simpleCodec(WingbackChairBlock::new);
    // turned a little off square (about 22 degrees): 0 not at all, 1 clockwise, 2 the other way (seen from above)
    public static final net.minecraft.world.level.block.state.properties.IntegerProperty TURN =
            net.minecraft.world.level.block.state.properties.IntegerProperty.create("turn", 0, 2);
    private static final VoxelShape SEAT = Block.box(1, 0, 1, 15, 8, 15);

    public WingbackChairBlock(Properties pProperties) {
        super(pProperties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(TURN, 0));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState pState, BlockGetter pLevel, BlockPos pPos, CollisionContext pContext) {
        Direction f = pState.getValue(FACING);
        // the back, on the side away from FACING, up to the top of the block
        VoxelShape back = switch (f) {
            case SOUTH -> Block.box(0, 0, 0, 16, 16, 3);
            case WEST -> Block.box(13, 0, 0, 16, 16, 16);
            case EAST -> Block.box(0, 0, 0, 3, 16, 16);
            default -> Block.box(0, 0, 13, 16, 16, 16);
        };
        return Shapes.or(SEAT, back);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext pContext) {
        return this.defaultBlockState().setValue(FACING, pContext.getHorizontalDirection().getOpposite());
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> pBuilder) {
        pBuilder.add(FACING, TURN);
    }
}
