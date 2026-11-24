package net.ridez.horror.event;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.ridez.horror.HorrorMod;
import net.ridez.horror.entity.CharacterData;
import net.ridez.horror.entity.custom.TraderEntity;

import java.util.UUID;

// Only one of each named character (Walter, Gustav, Frank, and every later villager-model character) in the world at
// a time. The world remembers the living one (CharacterData). A new one (a spawn egg, /summon, later natural spawning)
// takes over: the old one is removed on the spot if it's loaded, or as soon as its chunk loads again if it isn't.
// When the living one dies, the place is free.
@Mod.EventBusSubscriber(modid = HorrorMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class CharacterEvents {
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!(event.getEntity() instanceof TraderEntity character) || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        MinecraftServer server = level.getServer();
        CharacterData data = CharacterData.get(server);
        String name = character.characterName();
        UUID living = data.living(name);
        if (character.getUUID().equals(living)) {
            return;
        }
        if (living != null && event.loadedFromDisk()) {
            event.setCanceled(true);                            // (an older one, replaced while its chunk was unloaded)
            return;
        }
        if (living != null) {
            for (ServerLevel other : server.getAllLevels()) {
                Entity old = other.getEntity(living);
                if (old != null) {
                    old.discard();
                }
            }
        }
        data.setLiving(name, character.getUUID());
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        if (!(event.getEntity() instanceof TraderEntity character) || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        Entity.RemovalReason reason = character.getRemovalReason();
        if (reason != null && reason.shouldDestroy()) {
            CharacterData data = CharacterData.get(level.getServer());
            if (character.getUUID().equals(data.living(character.characterName()))) {
                data.setLiving(character.characterName(), null);
                data.setVillageOf(character.characterName(), null);
                if (reason == Entity.RemovalReason.KILLED) {               // (free to turn up in the next new village)
                    String key = character.characterName().equals("mother") ? "character.horrormod.reincarnated.she" : "character.horrormod.reincarnated";
                    level.getServer().getPlayerList().broadcastSystemMessage(
                            net.minecraft.network.chat.Component.translatable(key, character.getDisplayName())
                                    .withStyle(net.minecraft.ChatFormatting.GRAY, net.minecraft.ChatFormatting.ITALIC), false);
                }
            }
        }
    }
}
