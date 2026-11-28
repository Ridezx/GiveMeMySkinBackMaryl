package net.ridez.horror.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.ridez.horror.HorrorMod;
import net.ridez.horror.worldgen.OneOffPlaces;
import net.ridez.horror.worldgen.house.HouseData;

import java.util.Optional;

// Every cartographer villager sells a map to each of the mod's places, so there's always a way to find them all: the
// unnamed man's house, the custom village, King's brother's cave, the Mecca Black Box and the Sandman compound near
// spawn, and the nearest bus. They're added to his trades (on top of his own, whatever his level) the first time
// anyone talks to him, each for a few emeralds and a compass like his explorer maps.
@Mod.EventBusSubscriber(modid = HorrorMod.MOD_ID)
public final class CartographerMaps {
    private static final String GIVEN = "horrormod_place_maps";
    private static final TagKey<Structure> BUS = TagKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath(HorrorMod.MOD_ID, "bus"));
    // {place, emeralds}
    private static final Object[][] MAPS = {{"house", 4}, {"custom_village", 6}, {"kings_brother_cave", 10}, {"mecca", 8},
            {"sandman_compound", 8}, {"bus", 5}};

    private CartographerMaps() {
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof Villager villager) || !(villager.level() instanceof ServerLevel level)
                || level.dimension() != Level.OVERWORLD || villager.getVillagerData().getProfession() != VillagerProfession.CARTOGRAPHER
                || villager.getPersistentData().getBoolean(GIVEN)) {
            return;
        }
        villager.getPersistentData().putBoolean(GIVEN, true);
        for (Object[] m : MAPS) {
            String place = (String) m[0];
            BlockPos at = switch (place) {
                case "house" -> HouseData.get(level.getServer()).placed() ? HouseData.get(level.getServer()).start() : null;
                case "bus" -> level.findNearestMapStructure(BUS, villager.blockPosition(), 100, false);
                default -> OneOffPlaces.where(level, place);
            };
            if (at == null) continue;
            ItemStack map = MapItem.create(level, at.getX(), at.getZ(), (byte) 2, true, true);
            MapItem.renderBiomePreviewMap(level, map);
            MapItemSavedData.addTargetDecoration(map, at, "+", MapDecorationTypes.TARGET_X);
            map.set(DataComponents.ITEM_NAME, Component.translatable("filled_map.horrormod." + place));
            villager.getOffers().add(new MerchantOffer(new ItemCost(Items.EMERALD, (Integer) m[1]), Optional.of(new ItemCost(Items.COMPASS)),
                    map, 3, 5, 0.2F));
        }
    }
}
