package net.ridez.horror.worldgen.compound;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import net.ridez.horror.HorrorMod;

// The mod's structure types and their pieces (the structures themselves, where they go and how often, are data:
// data/horrormod/worldgen/structure/ and structure_set/).
public class ModStructures {
    public static final DeferredRegister<StructureType<?>> STRUCTURE_TYPES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, HorrorMod.MOD_ID);
    public static final DeferredRegister<StructurePieceType> STRUCTURE_PIECES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, HorrorMod.MOD_ID);

    public static final RegistryObject<StructureType<SandmanCompoundStructure>> sandman_compound =
            STRUCTURE_TYPES.register("sandman_compound", () -> () -> SandmanCompoundStructure.CODEC);
    public static final RegistryObject<StructurePieceType> sandman_compound_piece =
            STRUCTURE_PIECES.register("sandman_compound", () -> (StructurePieceType.ContextlessType) SandmanCompoundPiece::new);

    public static final RegistryObject<StructureType<net.ridez.horror.worldgen.house.UnnamedHouseStructure>> unnamed_house =
            STRUCTURE_TYPES.register("unnamed_house", () -> () -> net.ridez.horror.worldgen.house.UnnamedHouseStructure.CODEC);
    public static final RegistryObject<StructurePieceType> unnamed_house_piece =
            STRUCTURE_PIECES.register("unnamed_house", () -> (StructurePieceType.ContextlessType) net.ridez.horror.worldgen.house.UnnamedHousePiece::new);

    public static final RegistryObject<StructureType<net.ridez.horror.worldgen.mecca.MeccaStructure>> mecca =
            STRUCTURE_TYPES.register("mecca", () -> () -> net.ridez.horror.worldgen.mecca.MeccaStructure.CODEC);
    public static final RegistryObject<StructurePieceType> mecca_piece =
            STRUCTURE_PIECES.register("mecca", () -> (StructurePieceType.ContextlessType) net.ridez.horror.worldgen.mecca.MeccaPiece::new);

    public static final RegistryObject<StructureType<net.ridez.horror.worldgen.bus.BusStructure>> bus =
            STRUCTURE_TYPES.register("bus", () -> () -> net.ridez.horror.worldgen.bus.BusStructure.CODEC);
    public static final RegistryObject<StructurePieceType> bus_piece =
            STRUCTURE_PIECES.register("bus", () -> (StructurePieceType.ContextlessType) net.ridez.horror.worldgen.bus.BusPiece::new);

    public static final RegistryObject<StructureType<net.ridez.horror.worldgen.village.VillageStructure>> custom_village =
            STRUCTURE_TYPES.register("custom_village", () -> () -> net.ridez.horror.worldgen.village.VillageStructure.CODEC);
    public static final RegistryObject<StructurePieceType> village_piece =
            STRUCTURE_PIECES.register("village_plot", () -> (StructurePieceType.ContextlessType) net.ridez.horror.worldgen.village.VillagePiece::new);
    public static final RegistryObject<StructurePieceType> village_road =
            STRUCTURE_PIECES.register("village_road", () -> (StructurePieceType.ContextlessType) net.ridez.horror.worldgen.village.VillageRoadPiece::new);

    public static final RegistryObject<StructureType<net.ridez.horror.worldgen.cave.BrotherCaveStructure>> kings_brother_cave =
            STRUCTURE_TYPES.register("kings_brother_cave", () -> () -> net.ridez.horror.worldgen.cave.BrotherCaveStructure.CODEC);
    public static final RegistryObject<StructurePieceType> brother_cave_piece =
            STRUCTURE_PIECES.register("kings_brother_cave", () -> (StructurePieceType.ContextlessType) net.ridez.horror.worldgen.cave.BrotherCavePiece::new);

    public static void register(IEventBus eventBus) {
        STRUCTURE_TYPES.register(eventBus);
        STRUCTURE_PIECES.register(eventBus);
    }
}
