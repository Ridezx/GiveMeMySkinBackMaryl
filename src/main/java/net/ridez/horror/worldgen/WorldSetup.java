package net.ridez.horror.worldgen;

import net.minecraft.server.MinecraftServer;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.ridez.horror.HorrorMod;
import net.ridez.horror.worldgen.house.UnnamedHouse;

// As the world loads (before anyone is let in), everything there's only one of is built, if it isn't yet: the unnamed
// man's house first (the others keep clear of it), then the custom village, King's brother's cave, the Mecca Black
// Box and the Sandman compound near spawn (OneOffPlaces). The loading screen says what's being built (LoadingStatus).
// A new world takes a little longer to open; after that there's nothing left to build.
@Mod.EventBusSubscriber(modid = HorrorMod.MOD_ID)
public final class WorldSetup {
    private WorldSetup() {
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        MinecraftServer server = event.getServer();
        try {
            int steps = 1 + OneOffPlaces.count();
            LoadingStatus.begin("loading.horrormod.house", 0, steps);
            UnnamedHouse.ensure(server);
            OneOffPlaces.buildAll(server.overworld(), 1, steps);
        } finally {
            LoadingStatus.done();
        }
    }
}
