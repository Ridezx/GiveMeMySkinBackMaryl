package net.ridez.horror.block.custom;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.ridez.horror.block.entity.BusBlockEntity;

// An abandoned bus: this block is the middle of its front bumper, and draws the whole bus (client/BusRenderer); the
// rest of it is invisible bus_hull walls placed with it (worldgen/bus/BusPiece). FACING is the way the bus's front
// points; the doors are on its right. Three kinds (VARIANT).
public class BusBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final MapCodec<BusBlock> CODEC = simpleCodec(BusBlock::new);
    public static final EnumProperty<Variant> VARIANT = EnumProperty.create("variant", Variant.class);

    public enum Variant implements StringRepresentable {
        SCHOOL("school", 14, false), CITY("city", 14, false), DOUBLE_DECKER("double_decker", 12, true);

        private final String name;
        public final int length;                        // blocks, front to back
        public final boolean twoDecks;

        Variant(String pName, int pLength, boolean pTwoDecks) {
            this.name = pName;
            this.length = pLength;
            this.twoDecks = pTwoDecks;
        }

        @Override
        public String getSerializedName() {
            return this.name;
        }
    }

    public BusBlock(Properties pProperties) {
        super(pProperties);
        this.registerDefaultState(this.stateDefinition.any().setValue(VARIANT, Variant.SCHOOL));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState pState) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> pBuilder) {
        pBuilder.add(FACING, VARIANT);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pPos, BlockState pState) {
        return new BusBlockEntity(pPos, pState);
    }
}
