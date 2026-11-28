package net.ridez.horror.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.ridez.horror.HorrorMod;

// The mod's places are kept clear of what the world leaves lying about in them: animals (the Mecca was full of cows)
// and the litter of the trees and grass cleared to build them (sticks, seeds, saplings, apples nobody dropped). Swept
// near players every few seconds, in any of this mod's structures wherever it stands (the one-off places near spawn
// and the ones the world makes further out), and once as soon as each one-off place is built (OneOffPlaces). Animals
// are taken away quietly (no deaths, drops or sounds), not ones with a name, on a lead or tamed. No animal spawns in
// them by itself after the world's made. (The unnamed man's house does the same for itself: UnnamedHouse.)
@Mod.EventBusSubscriber(modid = HorrorMod.MOD_ID)
public final class PoiTidy {
    private static final double REACH = 64.0;

    private PoiTidy() {
    }

    static boolean inOurs(ServerLevel pLevel, BlockPos pPos) {
        return pLevel.structureManager().getStructureWithPieceAt(pPos, s -> s.unwrapKey()
                .map(k -> k.location().getNamespace().equals(HorrorMod.MOD_ID)).orElse(false)).isValid();
    }

    private static boolean litter(ItemEntity pItem) {
        if (pItem.getOwner() != null) return false;                    // (someone dropped it)
        ItemStack s = pItem.getItem();
        return s.is(Items.STICK) || s.is(Items.APPLE) || s.is(ItemTags.SAPLINGS) || s.is(net.minecraftforge.common.Tags.Items.SEEDS);
    }

    private static boolean strayAnimal(Entity e) {
        return e instanceof Animal a && !a.hasCustomName() && !a.isLeashed() && !(a instanceof TamableAnimal t && t.isTame());
    }

    // Clears the box (a place just built), whether or not it's one of ours yet.
    public static void sweep(ServerLevel pLevel, AABB pBox) {
        for (Entity e : pLevel.getEntities((Entity) null, pBox, e -> strayAnimal(e) || e instanceof ItemEntity i && litter(i))) {
            e.discard();
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 100 != 37) return;
        for (ServerLevel level : server.getAllLevels()) {
            for (ServerPlayer player : level.players()) {
                AABB near = player.getBoundingBox().inflate(REACH, 32.0, REACH);
                for (Entity e : level.getEntities((Entity) null, near, e -> strayAnimal(e) || e instanceof ItemEntity i && litter(i))) {
                    if (inOurs(level, e.blockPosition())) e.discard();
                }
            }
        }
    }

    // No animals spawning in our places by themselves (only checked once the world's made: not while chunks generate).
    @SubscribeEvent
    public static void onSpawnCheck(MobSpawnEvent.SpawnPlacementCheck event) {
        if (event.getSpawnType() != MobSpawnType.NATURAL || event.getEntityType().getCategory() != MobCategory.CREATURE) return;
        if (event.getLevel() instanceof ServerLevel level && inOurs(level, event.getPos())) {
            event.setResult(Event.Result.DENY);
        }
    }
}
