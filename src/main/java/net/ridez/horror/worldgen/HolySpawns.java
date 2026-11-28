package net.ridez.horror.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.ridez.horror.HorrorMod;
import net.ridez.horror.entity.ModEntities;

import java.util.HashMap;
import java.util.Map;

// Natural spawns round holy places (the Mecca Black Box): Hollows haunt their grounds (the only place they spawn
// naturally), and Skinwalkers, which won't go in, are far more common in the land round them (within NEAR blocks).
// Worked out per chunk and remembered: a holy place stays one; "not near one" is checked again after a minute, since
// a holy place's chunks may not have been loaded the first time.
@Mod.EventBusSubscriber(modid = HorrorMod.MOD_ID)
public final class HolySpawns {
    private static final int NEAR = 96;
    private static final byte NONE = 0, AROUND = 1, INSIDE = 2;
    private static final Map<Long, long[]> SEEN = new HashMap<>();      // chunk -> {what, game time checked}

    private HolySpawns() {
    }

    @SubscribeEvent
    public static void onServerStopped(net.minecraftforge.event.server.ServerStoppedEvent event) {
        synchronized (SEEN) {
            SEEN.clear();                                               // (the next world is a different one)
        }
    }

    @SubscribeEvent
    public static void onPotentialSpawns(LevelEvent.PotentialSpawns event) {
        if (event.getMobCategory() != MobCategory.MONSTER || !(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) {
            return;
        }
        byte what = what(level, event.getPos());
        if (what == INSIDE) {
            event.addSpawnerData(new MobSpawnSettings.SpawnerData(ModEntities.hollow.get(), 60, 1, 2));
        } else if (what == AROUND) {
            event.addSpawnerData(new MobSpawnSettings.SpawnerData(ModEntities.skinwalker.get(), 30, 1, 1));
        }
    }

    private static byte what(ServerLevel pLevel, BlockPos pPos) {
        long chunk = new net.minecraft.world.level.ChunkPos(pPos).toLong();
        long now = pLevel.getGameTime();
        synchronized (SEEN) {
            long[] seen = SEEN.get(chunk);
            if (seen != null && (seen[0] != NONE || now - seen[1] < 1200)) {
                return (byte) seen[0];
            }
            if (SEEN.size() > 8192) SEEN.clear();
            BlockPos middle = new BlockPos((pPos.getX() & ~15) + 8, pPos.getY(), (pPos.getZ() & ~15) + 8);
            byte what = HolyPlaces.inside(pLevel, middle) ? INSIDE : HolyPlaces.near(pLevel, middle, NEAR) ? AROUND : NONE;
            SEEN.put(chunk, new long[]{what, now});
            return what;
        }
    }
}
