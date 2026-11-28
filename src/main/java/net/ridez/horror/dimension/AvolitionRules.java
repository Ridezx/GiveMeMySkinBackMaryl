package net.ridez.horror.dimension;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.FillBucketEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.ridez.horror.HorrorMod;

// Avolition's rules. Falling off a path sends you back to the very beginning (the arrival spot), not to your death:
// the screen fades to black, you're moved while it's black, and it fades back in.
// Nobody but creative players can change anything there: no breaking (not even the fire), no placing, no buckets.
// And the child is kept in his chair (Avolition.keepChild). Stepping into the doorway of light or the gatehouse's
// portal takes you to Heaven or Hell (AvolitionEnding).
@Mod.EventBusSubscriber(modid = HorrorMod.MOD_ID)
public class AvolitionRules {
    private static final int FALL_Y = AvolitionLayout.FLOOR - 24;
    private static final int FADE_TICKS = 12;                   // (the screen is black by then: client/AvolitionFade)
    private static final java.util.Map<java.util.UUID, Long> FALLING = new java.util.HashMap<>();

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent.Post event) {
        if (!(event.level instanceof ServerLevel level) || !Avolition.isIn(level)) {
            return;
        }
        AvolitionFinale.tick(level);
        if (level.getGameTime() % 4 != 0) {
            return;
        }
        for (ServerPlayer player : java.util.List.copyOf(level.players())) {
            Long due = FALLING.get(player.getUUID());
            if (due != null && level.getGameTime() - due > 100) {   // (left over from someone who left mid-fall)
                FALLING.remove(player.getUUID());
                due = null;
            }
            if (due == null && player.getY() < FALL_Y) {
                FALLING.put(player.getUUID(), level.getGameTime() + FADE_TICKS);
                net.ridez.horror.network.ModNetwork.sendToPlayer(player, net.ridez.horror.network.ModNetwork.AvolitionFade.FALL);
            } else if (due != null && level.getGameTime() >= due) {
                FALLING.remove(player.getUUID());
                AvolitionFinale.caught(player);                     // (during the chase, it starts over)
                Avolition.sendToStart(player);
            } else if (due == null && !player.isOnPortalCooldown()) {   // (stepping into the doorway or the gate's portal)
                for (AvolitionEnding ending : AvolitionEnding.values()) {
                    if (ending.stepsThrough(player)) {
                        ending.sendIn(player, true);
                        break;
                    }
                }
            }
        }
        if (level.getGameTime() % 20 == 0 && !level.players().isEmpty()) {
            Avolition.keepChild(level);
            Avolition.keepJackBox(level);
        }
    }

    // The Skinwalker (the unnamed man, turned) can't hurt anyone here: catching the player sends them back to the start
    // of the path, like falling off (AvolitionFinale.caught), and the chase starts over.
    @SubscribeEvent
    public static void onAttack(net.minecraftforge.event.entity.living.LivingAttackEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && Avolition.isIn(player.level())
                && event.getSource().getEntity() instanceof net.ridez.horror.entity.custom.SkinwalkerEntity) {
            event.setCanceled(true);
            if (!FALLING.containsKey(player.getUUID()) && AvolitionFinale.caught(player)) {
                FALLING.put(player.getUUID(), player.level().getGameTime() + FADE_TICKS);
                net.ridez.horror.network.ModNetwork.sendToPlayer(player, net.ridez.horror.network.ModNetwork.AvolitionFade.FALL);
            }
        }
    }

    // Arriving (or logging in there): told whether they've seen it light up, and whether the heaven side is gone.
    @SubscribeEvent
    public static void onChangedDimension(net.minecraftforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getTo() == Avolition.LEVEL) {
            Avolition.arrived(player);
        }
    }

    @SubscribeEvent
    public static void onLoggedIn(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && Avolition.isIn(player.level())) {
            Avolition.arrived(player);
        }
    }

    private static boolean locked(Player pPlayer) {
        return pPlayer != null && Avolition.isIn(pPlayer.level()) && !pPlayer.isCreative();
    }

    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        if (locked(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (locked(event.getPlayer())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof Player player && locked(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onUseOnBlock(PlayerInteractEvent.RightClickBlock event) {
        if (locked(event.getEntity())) {
            event.setUseItem(Event.Result.DENY);
            event.setUseBlock(Event.Result.DENY);
        }
    }

    @SubscribeEvent
    public static void onBucket(FillBucketEvent event) {
        if (locked(event.getEntity())) {
            event.setCanceled(true);
        }
    }
}
