package net.ridez.horror.entity;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

// What the world remembers about its named characters (the traders and the other villager-model characters), kept
// with the Overworld's data and shared by every player: on a server everyone works on the same quests and earns the
// same trust, as if they were one player.
// - Which one of each is alive (by UUID): there's only ever one Walter, one Gustav and so on (see CharacterEvents).
// - How many trades the players have made with each (Gustav's level comes from it).
// - Where each character's quest stands.
// - The villages already found (each gets its characters once, see VillageCharacters), and which village each living
//   character lives in (for the quest menu to show, later).
public class CharacterData extends SavedData {
    private static final String NAME = "horrormod_characters";
    private final Map<String, UUID> living = new HashMap<>();
    private final Map<String, Integer> trades = new HashMap<>();
    private final Map<String, QuestState> quests = new HashMap<>();
    private final java.util.Set<Long> villagesSeen = new java.util.HashSet<>();
    private final Map<String, Long> villageOf = new HashMap<>();      // (the village each living character was found in)
    private final java.util.Set<String> met = new java.util.HashSet<>();   // (characters someone has talked to)

    public enum QuestState {
        NOT_STARTED, STARTED, DONE
    }

    public static CharacterData get(MinecraftServer pServer) {
        return pServer.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(CharacterData::new, CharacterData::load, null), NAME);
    }

    public UUID living(String pCharacter) {
        return this.living.get(pCharacter);
    }

    public void setLiving(String pCharacter, UUID pId) {
        if (pId == null) {
            this.living.remove(pCharacter);
        } else {
            this.living.put(pCharacter, pId);
        }
        this.setDirty();
    }

    public int trades(String pCharacter) {
        return this.trades.getOrDefault(pCharacter, 0);
    }

    public void addTrade(String pCharacter) {
        this.trades.merge(pCharacter, 1, Integer::sum);
        this.setDirty();
    }

    public QuestState quest(String pCharacter) {
        return this.quests.getOrDefault(pCharacter, QuestState.NOT_STARTED);
    }

    public void setQuest(String pCharacter, QuestState pState) {
        this.quests.put(pCharacter, pState);
        this.setDirty();
    }

    public boolean villageSeen(long pVillage) {
        return this.villagesSeen.contains(pVillage);
    }

    public void markVillageSeen(long pVillage) {
        this.villagesSeen.add(pVillage);
        this.setDirty();
    }

    // The village (its centre, as a BlockPos long) a character lives in, or null.
    public Long villageOf(String pCharacter) {
        return this.villageOf.get(pCharacter);
    }

    // Has anyone met (talked to) this character? (The quest book shows them from then on.)
    public boolean met(String pCharacter) {
        return this.met.contains(pCharacter);
    }

    public void markMet(String pCharacter) {
        if (this.met.add(pCharacter)) {
            this.setDirty();
        }
    }

    public void setVillageOf(String pCharacter, Long pVillage) {
        if (pVillage == null) {
            this.villageOf.remove(pCharacter);
        } else {
            this.villageOf.put(pCharacter, pVillage);
        }
        this.setDirty();
    }

    private static CharacterData load(CompoundTag pTag, HolderLookup.Provider pRegistries) {
        CharacterData data = new CharacterData();
        CompoundTag living = pTag.getCompound("Living");
        for (String key : living.getAllKeys()) {
            data.living.put(key, living.getUUID(key));
        }
        CompoundTag trades = pTag.getCompound("Trades");
        for (String key : trades.getAllKeys()) {
            data.trades.put(key, trades.getInt(key));
        }
        CompoundTag quests = pTag.getCompound("Quests");
        for (String key : quests.getAllKeys()) {
            try {
                data.quests.put(key, QuestState.valueOf(quests.getString(key)));
            } catch (IllegalArgumentException ignored) {
                // (an unknown state: treated as not started)
            }
        }
        for (long v : pTag.getLongArray("VillagesSeen")) {
            data.villagesSeen.add(v);
        }
        CompoundTag homes = pTag.getCompound("VillageOf");
        for (String key : homes.getAllKeys()) {
            data.villageOf.put(key, homes.getLong(key));
        }
        net.minecraft.nbt.ListTag met = pTag.getList("Met", net.minecraft.nbt.Tag.TAG_STRING);
        for (int i = 0; i < met.size(); i++) {
            data.met.add(met.getString(i));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag pTag, HolderLookup.Provider pRegistries) {
        CompoundTag living = new CompoundTag();
        this.living.forEach(living::putUUID);
        pTag.put("Living", living);
        CompoundTag trades = new CompoundTag();
        this.trades.forEach(trades::putInt);
        pTag.put("Trades", trades);
        CompoundTag quests = new CompoundTag();
        this.quests.forEach((key, state) -> quests.putString(key, state.name()));
        pTag.put("Quests", quests);
        pTag.putLongArray("VillagesSeen", this.villagesSeen.stream().mapToLong(Long::longValue).toArray());
        CompoundTag homes = new CompoundTag();
        this.villageOf.forEach(homes::putLong);
        pTag.put("VillageOf", homes);
        net.minecraft.nbt.ListTag met = new net.minecraft.nbt.ListTag();
        this.met.forEach(name -> met.add(net.minecraft.nbt.StringTag.valueOf(name)));
        pTag.put("Met", met);
        return pTag;
    }
}
