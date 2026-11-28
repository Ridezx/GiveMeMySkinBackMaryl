package net.ridez.horror.dimension;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.phys.Vec3;
import net.ridez.horror.HorrorMod;
import net.ridez.horror.worldgen.prison.PrisonIslandGenerator;

// The Torture dimension, Alcatraz (data: dimension/torture.json, made by PrisonIslandGenerator, and
// dimension_type/torture.json): an island in the sea with the Sandmen's prison on it. Its world border stands in the
// water about BORDER_GAP blocks out from the island all round (TortureRules keeps it there), so nobody swims away;
// the sea carries on past it.
// For now the only way in is /torture enter (operators), arriving at the end of the pier; going in remembers where the
// player was and going out puts them back. (To come: the arrest, arriving in a cell without your items, and the
// Sandman compound's portal, arriving with them.)
public final class TortureDimension {
    public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION,
            ResourceLocation.fromNamespaceAndPath(HorrorMod.MOD_ID, "torture"));
    // the border: a square round the island (its shores up to ~305 out)
    public static final double BORDER_CENTER_X = 0, BORDER_CENTER_Z = 0, BORDER_SIZE = 720;
    private static final String RETURN = "horrormod_torture_return";
    private static final Vec3 PIER = new Vec3(0.5, PrisonIslandGenerator.SEA_LEVEL + 1, PrisonIslandGenerator.PIER_END - 2 + 0.5);

    private TortureDimension() {
    }

    public static boolean isIn(Level pLevel) {
        return pLevel.dimension() == LEVEL;
    }

    // Puts the border back where it belongs (the Overworld's border is copied onto every dimension when the server
    // starts and whenever it changes).
    static void keepBorder(ServerLevel pLevel) {
        WorldBorder border = pLevel.getWorldBorder();
        if (border.getCenterX() != BORDER_CENTER_X || border.getCenterZ() != BORDER_CENTER_Z) {
            border.setCenter(BORDER_CENTER_X, BORDER_CENTER_Z);
        }
        if (border.getSize() != BORDER_SIZE) {
            border.setSize(BORDER_SIZE);
        }
    }

    public static void sendIn(ServerPlayer pPlayer) {
        sendIn(pPlayer, pPlayer.position(), pPlayer.getYRot());
    }

    // In, to be put back at pBack facing pYaw when they leave (a compound's portal: a little back from it).
    public static void sendIn(ServerPlayer pPlayer, net.minecraft.world.phys.Vec3 pBack, float pYaw) {
        ServerLevel prison = pPlayer.server.getLevel(LEVEL);
        if (prison == null || isIn(pPlayer.level())) {
            return;
        }
        CompoundTag back = new CompoundTag();
        back.putString("Dimension", pPlayer.level().dimension().location().toString());
        back.putDouble("X", pBack.x);
        back.putDouble("Y", pBack.y);
        back.putDouble("Z", pBack.z);
        back.putFloat("Yaw", pYaw);
        pPlayer.getPersistentData().put(RETURN, back);
        keepBorder(prison);
        pPlayer.teleportTo(prison, PIER.x, PIER.y, PIER.z, 180.0F, 0.0F);      // facing north, up the pier to the gate
        pPlayer.setPortalCooldown();
    }

    public static void sendBack(ServerPlayer pPlayer) {
        if (!isIn(pPlayer.level())) {
            return;
        }
        CompoundTag back = pPlayer.getPersistentData().getCompound(RETURN);
        ResourceLocation id = ResourceLocation.tryParse(back.getString("Dimension"));
        ServerLevel to = id != null ? pPlayer.server.getLevel(ResourceKey.create(Registries.DIMENSION, id)) : null;
        if (to == null || !back.contains("X")) {
            to = pPlayer.server.overworld();
            BlockPos spawn = to.getSharedSpawnPos();
            pPlayer.teleportTo(to, spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, pPlayer.getYRot(), 0.0F);
        } else {
            pPlayer.teleportTo(to, back.getDouble("X"), back.getDouble("Y"), back.getDouble("Z"), back.getFloat("Yaw"), 0.0F);
        }
        pPlayer.getPersistentData().remove(RETURN);
        pPlayer.setPortalCooldown();
    }
}
