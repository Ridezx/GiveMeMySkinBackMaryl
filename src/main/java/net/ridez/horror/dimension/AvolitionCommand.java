package net.ridez.horror.dimension;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.ridez.horror.HorrorMod;

// /avolition enter, /avolition leave and /avolitionreturn (operators): to the start of Avolition's path and back again, for testing
// until the real way in (finishing the main story) exists.
@Mod.EventBusSubscriber(modid = HorrorMod.MOD_ID)
public class AvolitionCommand {
    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("avolition")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("enter").executes(context -> enter(context.getSource())))
                .then(Commands.literal("leave").executes(context -> leave(context.getSource()))));
        event.getDispatcher().register(Commands.literal("avolitionreset")
                .requires(source -> source.hasPermission(2))
                .executes(context -> {
                    net.minecraft.server.level.ServerLevel level = context.getSource().getServer().getLevel(Avolition.LEVEL);
                    if (level != null) {
                        Avolition.resetAll(level);
                        context.getSource().sendSuccess(() -> Component.literal("Avolition is as it was the first time."), true);
                    }
                    return 1;
                }));
        event.getDispatcher().register(Commands.literal("avolitionfinale")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("start").executes(context -> finale(context.getSource(), true)))
                .then(Commands.literal("reset").executes(context -> finale(context.getSource(), false))));
        event.getDispatcher().register(Commands.literal("avolitionreturn")
                .requires(source -> source.hasPermission(2))
                .executes(context -> returnToStart(context.getSource())));
    }

    // /avolitionfinale start: the bad ending begins now, for this player (as if their evil jack had just popped);
    // /avolitionfinale reset: all of it undone (the doorway open, the boy back, no Skinwalker).
    private static int finale(CommandSourceStack pSource, boolean pStart) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = pSource.getPlayerOrException();
        net.minecraft.server.level.ServerLevel level = player.server.getLevel(Avolition.LEVEL);
        if (level == null) {
            return 0;
        }
        if (pStart) {
            if (!Avolition.isIn(player.level())) {
                pSource.sendFailure(Component.literal("You're not in Avolition."));
                return 0;
            }
            AvolitionFinale.start(level, player);
        } else {
            AvolitionFinale.reset(level);
        }
        return 1;
    }

    // /avolitionreturn: to the very beginning of Avolition's path, from Heaven, Hell, Avolition itself or anywhere
    // else (from outside, it's like /avolition enter: leaving Avolition then goes back there).
    private static int returnToStart(CommandSourceStack pSource) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = pSource.getPlayerOrException();
        if (Avolition.isIn(player.level())) {
            Avolition.sendToStart(player);
            return 1;
        }
        for (AvolitionEnding ending : AvolitionEnding.values()) {
            if (ending.isIn(player.level())) {
                ending.forget(player);
                Avolition.sendToStartFrom(player);
                return 1;
            }
        }
        Avolition.sendIn(player);
        return 1;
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
