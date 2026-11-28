package net.ridez.horror.block.custom;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.ridez.horror.HorrorMod;
import net.ridez.horror.item.ModItems;

// Hanging the Toy Gun back on its mount: crouch and right-click the empty mount holding the gun (a plain right-click
// would aim it instead). Crouching on an empty item frame hangs it there the usual vanilla way; client/ToyGunClient
// lets both clicks through (passesThrough).
@Mod.EventBusSubscriber(modid = HorrorMod.MOD_ID)
public final class ToyGunMountEvents {
    private ToyGunMountEvents() {
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        BlockState state = event.getLevel().getBlockState(event.getPos());
        ItemStack held = event.getItemStack();
        if (!event.getEntity().isShiftKeyDown() || !(state.getBlock() instanceof ToyGunMountBlock)
                || state.getValue(ToyGunMountBlock.GUN) || !held.is(ModItems.toy_gun.get())) {
            return;
        }
        if (!event.getLevel().isClientSide) {
            event.getLevel().setBlock(event.getPos(), state.setValue(ToyGunMountBlock.GUN, true), 3);
            held.consume(1, event.getEntity());
            event.getLevel().playSound(null, event.getPos(), SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
    }
}
