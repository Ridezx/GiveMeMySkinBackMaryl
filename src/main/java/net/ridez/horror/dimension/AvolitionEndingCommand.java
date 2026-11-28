package net.ridez.horror.dimension;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.ridez.horror.HorrorMod;

// /avolitionheaven enter|leave and /avolitionhell enter|leave (operators): into the ending worlds past Avolition's
// doorway of light and its gatehouse, and back again, for testing.
@Mod.EventBusSubscriber(modid = HorrorMod.MOD_ID)
public class AvolitionEndingCommand {
    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        register(event, "avolitionheaven", AvolitionEnding.HEAVEN, "Heaven");
        register(event, "avolitionhell", AvolitionEnding.HELL, "Hell");
    }

    private static void register(RegisterCommandsEvent pEvent, String pName, AvolitionEnding pEnding, String pTitle) {
        pEvent.getDispatcher().register(Commands.literal(pName)
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("enter").executes(context -> enter(context.getSource(), pEnding, pTitle)))
                .then(Commands.literal("leave").executes(context -> leave(context.getSource(), pEnding, pTitle))));
    }

    private static int enter(CommandSourceStack pSource, AvolitionEnding pEnding, String pTitle) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = pSource.getPlayerOrException();
        if (pEnding.isIn(player.level())) {
            pSource.sendFailure(Component.literal("You're already in " + pTitle + "."));
            return 0;
        }
        pEnding.sendIn(player, false);
        return 1;
    }

    private static int leave(CommandSourceStack pSource, AvolitionEnding pEnding, String pTitle) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = pSource.getPlayerOrException();
        if (!pEnding.isIn(player.level())) {
            pSource.sendFailure(Component.literal("You're not in " + pTitle + "."));
            return 0;
        }
        pEnding.sendBack(player);
        return 1;
    }
}
