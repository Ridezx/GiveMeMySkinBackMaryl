package net.ridez.horror.fluid;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.ridez.horror.HorrorMod;
import net.ridez.horror.item.ModItems;

// Stuck in tar too long hurts, the way powder snow does: after STUCK_TICKS in it, a heart every HURT_EVERY ticks
// (drowning damage: it's choking him). Climbing out lets it ease off twice as fast as it built up. Tactical Boots keep
// you clear of it. client/TarOverlay darkens the screen's edges as it builds (counting the same way on the player's
// side).
@Mod.EventBusSubscriber(modid = HorrorMod.MOD_ID)
public final class TarEffects {
    public static final int STUCK_TICKS = 140, HURT_EVERY = 40;
    private static final String KEY = "horrormod_in_tar";

    private TarEffects() {
    }

    public static boolean stuckIn(LivingEntity pEntity) {
        return pEntity.isInFluidType(ModFluids.tar_type.get()) && !pEntity.getItemBySlot(EquipmentSlot.FEET).is(ModItems.tactical_boots.get());
    }

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide) return;
        var data = entity.getPersistentData();
        int t = data.getInt(KEY);
        if (stuckIn(entity)) {
            t = Math.min(t + 1, STUCK_TICKS + HURT_EVERY);
            if (t >= STUCK_TICKS && entity.tickCount % HURT_EVERY == 0) {
                entity.hurt(entity.damageSources().drown(), 2.0F);
            }
        } else {
            t = Math.max(0, t - 2);
        }
        if (t == 0) data.remove(KEY);
        else data.putInt(KEY, t);
    }
}
