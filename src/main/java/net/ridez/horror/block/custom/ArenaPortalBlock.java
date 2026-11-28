package net.ridez.horror.block.custom;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.ridez.horror.dimension.TortureDimension;
import net.ridez.horror.dimension.WardenArena;

// The Best Warden's arena's two portals. ENTRY (arena_portal) is in Alcatraz, in the warden's house in the prison yard
// (worldgen/prison/PrisonYard): walking in sends a player to the arena, remembering a spot a little back from it,
// facing away. EXIT (arena_exit) is at the end of the arena's tunnel: walking in sends them back there. Nothing stops
// you passing into either; neither can be broken.
public class ArenaPortalBlock extends Block {
    private final boolean exit;

    public ArenaPortalBlock(Properties pProperties, boolean pExit) {
        super(pProperties);
        this.exit = pExit;
    }

    @Override
    protected void entityInside(BlockState pState, Level pLevel, BlockPos pPos, Entity pEntity) {
        if (pLevel.isClientSide() || !(pEntity instanceof ServerPlayer player) || player.isOnPortalCooldown()) {
            return;
        }
        if (this.exit && WardenArena.isIn(pLevel)) {
            WardenArena.sendBack(player);
        } else if (!this.exit && TortureDimension.isIn(pLevel)) {
            Vec3 ahead = Vec3.directionFromRotation(0.0F, player.getYRot());
            WardenArena.sendIn(player, player.position().subtract(ahead.scale(2.5)), player.getYRot() + 180.0F);
        }
    }
}
