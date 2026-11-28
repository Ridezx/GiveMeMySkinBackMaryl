package net.ridez.horror.dimension;

import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.ridez.horror.HorrorMod;

// /overworld (operators): back to the Overworld from any of the mod's dimensions (or anywhere): to your bed if you have
// one there, otherwise the world's spawn (the unnamed man's front gate).
@Mod.EventBusSubscriber(modid = HorrorMod.MOD_ID)
public final class OverworldCommand {
    private OverworldCommand() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("overworld").requires(s -> s.hasPermission(2)).executes(ctx -> {
            ServerPlayer player = ctx.getSource().getPlayerOrException();
            ServerLevel overworld = player.server.overworld();
            BlockPos at = player.getRespawnDimension() == Level.OVERWORLD ? player.getRespawnPosition() : null;
            if (at == null) {
                BlockPos spawn = overworld.getSharedSpawnPos();
                at = overworld.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spawn);
            } else {
                at = at.above();
            }
            player.teleportTo(overworld, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, player.getYRot(), player.getXRot());
            ctx.getSource().sendSuccess(() -> Component.literal("Back in the Overworld."), false);
            return 1;
        }));
    }
}
