package net.ridez.horror.worldgen.village;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;

// The world's record of the custom village (kept with the Overworld): its middle, and each character's home in it
// (where VillageCharacters puts them), filled in as the village's plots are built.
public class VillageData extends SavedData {
    private final Map<String, BlockPos> homes = new HashMap<>();
    private BlockPos center;

    public static VillageData get(MinecraftServer pServer) {
        return get(pServer.overworld());
    }

    public static VillageData get(net.minecraft.server.level.ServerLevel pOverworld) {
        return pOverworld.getDataStorage().computeIfAbsent(new SavedData.Factory<>(VillageData::new, VillageData::load, null), "horrormod_village");
    }

    synchronized void setHome(String pCharacter, BlockPos pHome, BlockPos pCenter) {
        if (!pHome.equals(this.homes.get(pCharacter))) {
            this.homes.put(pCharacter, pHome);
            this.center = pCenter;
            this.setDirty();
        }
    }

    public synchronized Map<String, BlockPos> homes() {
        return new HashMap<>(this.homes);
    }

    public BlockPos center() {
        return this.center;
    }

    static VillageData load(CompoundTag pTag, HolderLookup.Provider pRegistries) {
        VillageData data = new VillageData();
        CompoundTag homes = pTag.getCompound("Homes");
        for (String name : homes.getAllKeys()) data.homes.put(name, BlockPos.of(homes.getLong(name)));
        if (pTag.contains("Center")) data.center = BlockPos.of(pTag.getLong("Center"));
        return data;
    }

    @Override
    public synchronized CompoundTag save(CompoundTag pTag, HolderLookup.Provider pRegistries) {
        CompoundTag homes = new CompoundTag();
        this.homes.forEach((name, at) -> homes.putLong(name, at.asLong()));
        pTag.put("Homes", homes);
        if (this.center != null) pTag.putLong("Center", this.center.asLong());
        return pTag;
    }
}
