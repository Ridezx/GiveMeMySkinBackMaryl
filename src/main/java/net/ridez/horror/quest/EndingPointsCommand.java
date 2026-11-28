package net.ridez.horror.quest;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.ridez.horror.HorrorMod;
import net.ridez.horror.entity.CharacterData;
import net.ridez.horror.entity.custom.JackBoxEntity;

// For testing (operators): /endingpoints positive and /endingpoints negative add a good or a bad point to the player's
// ending points (EndingPoints), /endingpoints shows them; /jackbox reset puts the jack-in-the-box back on its stand in
// Avolition, ready to be picked up and cranked again.
@Mod.EventBusSubscriber(modid = HorrorMod.MOD_ID)
public class EndingPointsCommand {
    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("endingpoints")
                .requires(source -> source.hasPermission(2))
                .executes(context -> show(context.getSource()))
                .then(Commands.literal("positive").executes(context -> add(context.getSource(), 1)))
                .then(Commands.literal("negative").executes(context -> add(context.getSource(), -1))));
        event.getDispatcher().register(Commands.literal("jackbox")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("reset").executes(context -> reset(context.getSource()))));
    }

    private static int show(CommandSourceStack pSource) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = pSource.getPlayerOrException();
        int points = EndingPoints.get(player);
        pSource.sendSuccess(() -> Component.literal("Ending points: " + points + (points > 0 ? " (good ending)" : " (bad ending)")), false);
        return 1;
    }

    private static int add(CommandSourceStack pSource, int pPoints) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = pSource.getPlayerOrException();
        int points = EndingPoints.add(player, pPoints);
        pSource.sendSuccess(() -> Component.literal("Ending points: " + points + (points > 0 ? " (good ending)" : " (bad ending)")), false);
        return 1;
    }

    private static int reset(CommandSourceStack pSource) {
        ServerLevel level = pSource.getLevel();
        CharacterData.get(level.getServer()).setQuest(JackBoxEntity.QUEST, CharacterData.QuestState.STARTED);
        pSource.sendSuccess(() -> Component.literal("The jack-in-the-box is back on its stand, ready to be picked up."), false);
        return 1;
    }
}
