package net.ridez.horror.dimension;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.ridez.horror.HorrorMod;

// /torture enter and /torture leave (operators): onto the prison island's pier and back again, for testing until the
// real ways in (the arrest, the Sandman compound's portal) exist.
@Mod.EventBusSubscriber(modid = HorrorMod.MOD_ID)
public class TortureCommand {
    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("torture")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("enter").executes(context -> enter(context.getSource())))
                .then(Commands.literal("leave").executes(context -> leave(context.getSource()))));
    }

    private static int enter(CommandSourceStack pSource) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = pSource.getPlayerOrException();
        if (TortureDimension.isIn(player.level())) {
            pSource.sendFailure(Component.literal("You're already in the Torture dimension."));
            return 0;
        }
        TortureDimension.sendIn(player);
        return 1;
    }

    private static int leave(CommandSourceStack pSource) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = pSource.getPlayerOrException();
        if (!TortureDimension.isIn(player.level())) {
            pSource.sendFailure(Component.literal("You're not in the Torture dimension."));
            return 0;
        }
        TortureDimension.sendBack(player);
        return 1;
    }
}
