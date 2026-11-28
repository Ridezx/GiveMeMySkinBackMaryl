package net.ridez.horror.dimension;

import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.ridez.horror.HorrorMod;
import net.ridez.horror.item.ModItems;
import net.ridez.horror.item.custom.MeteoritePickaxeItem;

// In the Torture dimension, players in survival (or adventure) can't break anything (no digging through the prison's
// walls or the fence: the only ways are the real ones), except the asteroids in the mountain's caves, with the
// Meteorite Pickaxe. Creative players can. And the world border is kept round
// the island.
@Mod.EventBusSubscriber(modid = HorrorMod.MOD_ID)
public class TortureRules {
    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent.Post event) {
        if (event.level instanceof ServerLevel level && TortureDimension.isIn(level) && level.getGameTime() % 20 == 0) {
            TortureDimension.keepBorder(level);
        }
    }

    // The one exception: the asteroids' blocks (the horrormod:meteorite tag), with the Meteorite Pickaxe in hand.
    private static boolean mayBreak(net.minecraft.world.entity.player.Player pPlayer, net.minecraft.world.level.block.state.BlockState pState) {
        return pPlayer.isCreative() || (pState.is(MeteoritePickaxeItem.METEORITE) && pPlayer.getMainHandItem().is(ModItems.meteorite_pickaxe.get()));
    }

    // (the same goes for the Best Warden's arena)
    private static boolean noBreaking(net.minecraft.world.level.Level pLevel) {
        return TortureDimension.isIn(pLevel) || WardenArena.isIn(pLevel);
    }

    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        if (noBreaking(event.getEntity().level()) && !mayBreak(event.getEntity(), event.getState())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof net.minecraft.world.level.Level level && noBreaking(level) && !mayBreak(event.getPlayer(), event.getState())) {
            event.setCanceled(true);
        }
    }
}
