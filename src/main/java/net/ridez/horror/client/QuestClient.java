package net.ridez.horror.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.ridez.horror.HorrorMod;
import net.ridez.horror.network.ModNetwork;
import net.ridez.horror.quest.QuestBook;
import org.lwjgl.glfw.GLFW;

import java.util.List;

// The "Quests" key (J by default): asks the server where the quests stand, and opens the quest menu (QuestScreen)
// with its answer.
@Mod.EventBusSubscriber(modid = HorrorMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class QuestClient {
    public static final KeyMapping OPEN_QUESTS = new KeyMapping("key.horrormod.quests", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_J, "key.categories.horrormod");

    @Mod.EventBusSubscriber(modid = HorrorMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class Setup {
        @SubscribeEvent
        public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
            event.register(OPEN_QUESTS);
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        while (OPEN_QUESTS.consumeClick()) {
            if (minecraft.player != null && minecraft.screen == null) {
                ModNetwork.sendToServer(ModNetwork.QuestRequest.OPEN);
            }
        }
    }

    public static void open(List<QuestBook.SubState> pStates) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen == null || minecraft.screen instanceof QuestScreen) {
            minecraft.setScreen(new QuestScreen(pStates));
        }
    }
}
