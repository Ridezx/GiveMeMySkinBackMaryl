package net.ridez.horror.dimension;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.ridez.horror.HorrorMod;

// /avolition enter and /avolition leave (operators): to the start of Avolition's path and back again, for testing
// until the real way in (finishing the main story) exists.
@Mod.EventBusSubscriber(modid = HorrorMod.MOD_ID)
public class AvolitionCommand {
    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("avolition")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("enter").executes(context -> enter(context.getSource())))
                .then(Commands.literal("leave").executes(context -> leave(context.getSource()))));
    }

    private static int enter(CommandSourceStack pSource) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = pSource.getPlayerOrException();
        if (Avolition.isIn(player.level())) {
            pSource.sendFailure(Component.literal("You're already in Avolition."));
            return 0;
        }
        Avolition.sendIn(player);
        return 1;
    }

    private static int leave(CommandSourceStack pSource) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = pSource.getPlayerOrException();
        if (!Avolition.isIn(player.level())) {
            pSource.sendFailure(Component.literal("You're not in Avolition."));
            return 0;
        }
        Avolition.sendBack(player);
        return 1;
    }
}
