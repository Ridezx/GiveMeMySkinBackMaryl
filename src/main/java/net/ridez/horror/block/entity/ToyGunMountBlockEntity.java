package net.ridez.horror.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

// Only there so client/ToyGunMountRenderer can draw the gun on the mount (see ToyGunMountBlock); it holds nothing.
public class ToyGunMountBlockEntity extends BlockEntity {
    public ToyGunMountBlockEntity(BlockPos pPos, BlockState pState) {
        super(ModBlockEntities.toy_gun_mount.get(), pPos, pState);
    }
}
