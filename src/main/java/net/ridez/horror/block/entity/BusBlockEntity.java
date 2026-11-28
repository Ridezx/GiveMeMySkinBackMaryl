package net.ridez.horror.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

// Only there so client/BusRenderer can draw the bus (see BusBlock); it holds nothing. Its render box reaches the
// whole bus, whichever way it faces.
public class BusBlockEntity extends BlockEntity {
    public BusBlockEntity(BlockPos pPos, BlockState pState) {
        super(ModBlockEntities.bus.get(), pPos, pState);
    }

    @Override
    public AABB getRenderBoundingBox() {
        BlockPos p = this.getBlockPos();
        return new AABB(p.getX() - 15, p.getY(), p.getZ() - 15, p.getX() + 16, p.getY() + 8, p.getZ() + 16);
    }
}
