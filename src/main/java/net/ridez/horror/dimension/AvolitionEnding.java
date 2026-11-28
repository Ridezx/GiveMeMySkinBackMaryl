package net.ridez.horror.dimension;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.ridez.horror.HorrorMod;

import static net.ridez.horror.dimension.AvolitionLayout.*;

// The two ways out of Avolition: through the doorway of light to Heaven (the Hospital, later), through the gatehouse's
// portal to Hell (the boss's place, later). For now each is an empty world with a single block to stand on, white
// wool in Heaven, red in Hell, so the portals lead somewhere. Going in remembers where the player came from (stepping
// through a portal remembers that landing, a little back from it, so coming back doesn't walk them straight in again);
// going out puts them back there.
public enum AvolitionEnding {
    HEAVEN("avolition_heaven", Blocks.WHITE_WOOL, LANDING_X, LANDING_Z, -90.0F),
    HELL("avolition_hell", Blocks.RED_WOOL, HELL_LAND_X, HELL_LAND_Z, 90.0F);

    private static final BlockPos STAND = new BlockPos(0, 63, 0);
    public final ResourceKey<Level> level;
    private final Block block;
    private final double backX, backZ;                          // (the landing before its portal, in Avolition)
    private final float backYaw;                                // (facing away from the portal)
    private final String returnTag;

    AvolitionEnding(String pName, Block pBlock, double pBackX, double pBackZ, float pBackYaw) {
        this.level = ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath(HorrorMod.MOD_ID, pName));
        this.block = pBlock;
        this.backX = pBackX;
        this.backZ = pBackZ;
        this.backYaw = pBackYaw;
        this.returnTag = "horrormod_" + pName + "_return";
    }

    public boolean isIn(Level pLevel) {
        return pLevel.dimension() == this.level;
    }

    // In, onto the block, remembering where they came from (the landing, if through the portal).
    public void sendIn(ServerPlayer pPlayer, boolean pThroughPortal) {
        ServerLevel to = pPlayer.server.getLevel(this.level);
        if (to == null || this.isIn(pPlayer.level())) {
            return;
        }
        CompoundTag back = new CompoundTag();
        back.putString("Dimension", pPlayer.level().dimension().location().toString());
        back.putDouble("X", pThroughPortal ? this.backX : pPlayer.getX());
        back.putDouble("Y", pThroughPortal ? FLOOR : pPlayer.getY());
        back.putDouble("Z", pThroughPortal ? this.backZ : pPlayer.getZ());
        back.putFloat("Yaw", pThroughPortal ? this.backYaw : pPlayer.getYRot());
        pPlayer.getPersistentData().put(this.returnTag, back);
        if (!to.getBlockState(STAND).is(this.block)) {
            to.setBlock(STAND, this.block.defaultBlockState(), 3);
        }
        pPlayer.fallDistance = 0.0F;
        pPlayer.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        pPlayer.teleportTo(to, STAND.getX() + 0.5, STAND.getY() + 1, STAND.getZ() + 0.5, pPlayer.getYRot(), 0.0F);
        pPlayer.setPortalCooldown();
    }

    // Out: back where they came in from (or the world's spawn, if that's lost).
    public void sendBack(ServerPlayer pPlayer) {
        if (!this.isIn(pPlayer.level())) {
            return;
        }
        CompoundTag back = pPlayer.getPersistentData().getCompound(this.returnTag);
        ResourceLocation id = ResourceLocation.tryParse(back.getString("Dimension"));
        ServerLevel to = id != null ? pPlayer.server.getLevel(ResourceKey.create(Registries.DIMENSION, id)) : null;
        pPlayer.fallDistance = 0.0F;
        if (to == null || !back.contains("X")) {
            to = pPlayer.server.overworld();
            BlockPos spawn = to.getSharedSpawnPos();
            pPlayer.teleportTo(to, spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, pPlayer.getYRot(), 0.0F);
        } else {
            pPlayer.teleportTo(to, back.getDouble("X"), back.getDouble("Y"), back.getDouble("Z"), back.getFloat("Yaw"), 0.0F);
        }
        pPlayer.getPersistentData().remove(this.returnTag);
        pPlayer.setPortalCooldown();
    }

    // Drop where they came in from (they're going back to Avolition's start instead).
    public void forget(ServerPlayer pPlayer) {
        pPlayer.getPersistentData().remove(this.returnTag);
    }

    // Is the player in Avolition stepping into this ending's portal?
    public boolean stepsThrough(ServerPlayer pPlayer) {
        double x = pPlayer.getX(), y = pPlayer.getY(), z = pPlayer.getZ();
        if (this == HELL) {                                     // (the gatehouse's portal, in its arch)
            return x >= PORTAL_X - 0.3 && z > OPEN_Z0 && z < OPEN_Z1 && y < ARCH_SPRING + ARCH_RI;
        }
        if (pPlayer.level() instanceof net.minecraft.server.level.ServerLevel level && AvolitionFinale.doorwayClosed(level)) {
            return false;                                           // (it has crumbled)
        }
        return x <= GATE_X1 + 0.3 && z > DOOR_Z0 && z < DOOR_Z1 && y < FLOOR + DOOR_H;   // (the doorway of light)
    }
}
