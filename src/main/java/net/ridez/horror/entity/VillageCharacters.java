package net.ridez.horror.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.StructureTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.ridez.horror.HorrorMod;
import net.ridez.horror.entity.custom.TraderEntity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

// The characters (Gustav, Walter, Frank, Peter, Bjorn, King) live in villages. The first time a player walks into a
// village, it's given some of them by how many buildings it has: 10 buildings, 1 character; 15, 2; 20, 3; 25, 4; 30,
// 5; 35 or more, 6. Only characters who haven't been found yet (aren't alive anywhere) are given out; once all six are
// alive, new villages get none. Each gets a building of their own and keeps near it; Peter only ever lives in the
// village's church (no church, no Peter there), and Mother comes with Bjorn, in his building. Which village each lives
// in is remembered (CharacterData; for the quest menu to show, later). When one dies, everyone is told, and they can
// turn up in the next new village found (see CharacterEvents).
// (For now: the custom village is built, with a home for each of them recorded in worldgen/village/VillageData, but
// they'll be moved into it later.)
@Mod.EventBusSubscriber(modid = HorrorMod.MOD_ID)
public class VillageCharacters {
    private static final int CHECK_EVERY = 40;

    private record Character(String name, Supplier<? extends EntityType<? extends TraderEntity>> type) {
    }

    private static List<Character> characters() {
        return List.of(new Character("gustav", ModEntities.gustav), new Character("walter", ModEntities.walter),
                new Character("frank", ModEntities.frank), new Character("peter", ModEntities.peter),
                new Character("bjorn", ModEntities.bjorn), new Character("king", ModEntities.king));
    }

    // How many characters a village of that many buildings gets.
    public static int charactersFor(int pBuildings) {
        return pBuildings < 10 ? 0 : Math.min(6, (pBuildings - 10) / 5 + 1);
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent.Post event) {
        if (!(event.level instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD || level.getGameTime() % CHECK_EVERY != 0) {
            return;
        }
        CharacterData data = CharacterData.get(level.getServer());
        for (ServerPlayer player : level.players()) {
            StructureStart village = level.structureManager().getStructureWithPieceAt(player.blockPosition(), StructureTags.VILLAGE);
            if (!village.isValid()) continue;
            long id = village.getChunkPos().toLong();
            if (!data.villageSeen(id)) {
                settle(level, village, id, data);
            }
        }
    }

    private static void settle(ServerLevel pLevel, StructureStart pVillage, long pId, CharacterData pData) {
        // its buildings (the pieces from the village's houses pool), and its church
        List<BoundingBox> houses = new ArrayList<>();
        BoundingBox church = null;
        for (StructurePiece piece : pVillage.getPieces()) {
            if (!(piece instanceof PoolElementStructurePiece pool)) continue;
            String element = pool.getElement().toString();
            if (!element.contains("/houses/")) continue;
            if (element.contains("temple")) {
                church = piece.getBoundingBox();
            } else {
                houses.add(piece.getBoundingBox());
            }
        }
        int count = charactersFor(houses.size() + (church != null ? 1 : 0));
        // who's free to come (not alive anywhere), shuffled the same way every time for this village
        RandomSource random = new LegacyRandomSource(pId ^ pLevel.getSeed());
        List<Character> free = new ArrayList<>();
        for (Character c : characters()) {
            if (pData.living(c.name()) == null && (!c.name().equals("peter") || church != null)) free.add(c);
        }
        Collections.shuffle(free, new java.util.Random(random.nextLong()));
        Collections.shuffle(houses, new java.util.Random(random.nextLong()));
        List<Character> chosen = free.subList(0, Math.min(count, free.size()));
        // their buildings: Peter the church, the rest a house each
        List<BoundingBox> homes = new ArrayList<>();
        int next = 0;
        for (Character c : chosen) {
            if (c.name().equals("peter")) {
                homes.add(church);
            } else if (next < houses.size()) {
                homes.add(houses.get(next++));
            } else {
                homes.add(null);
            }
        }
        for (BoundingBox home : homes) {                                    // (wait until they're all loaded)
            if (home != null && !pLevel.hasChunkAt(home.getCenter())) return;
        }
        long villageAt = pVillage.getBoundingBox().getCenter().asLong();
        for (int i = 0; i < chosen.size(); i++) {
            if (homes.get(i) == null) continue;
            BlockPos spot = standingSpot(pLevel, homes.get(i));
            if (spot == null) continue;
            spawn(pLevel, chosen.get(i), spot, pData, villageAt);
            if (chosen.get(i).name().equals("bjorn") && pData.living("mother") == null) {
                spawn(pLevel, new Character("mother", ModEntities.mother), spot, pData, villageAt);
            }
        }
        pData.markVillageSeen(pId);
    }

    private static void spawn(ServerLevel pLevel, Character pCharacter, BlockPos pAt, CharacterData pData, long pVillage) {
        TraderEntity entity = pCharacter.type().get().create(pLevel);
        if (entity == null) return;
        entity.moveTo(pAt.getX() + 0.5, pAt.getY(), pAt.getZ() + 0.5, pLevel.random.nextFloat() * 360, 0);
        entity.setHome(pAt);
        entity.setPersistenceRequired();
        pLevel.addFreshEntity(entity);
        pData.setVillageOf(pCharacter.name(), pVillage);
    }

    // A spot to stand in a building: floor under it, two blocks of room over it; the middle first, then outwards.
    private static BlockPos standingSpot(ServerLevel pLevel, BoundingBox pBox) {
        BlockPos center = pBox.getCenter();
        int reach = Math.max(pBox.getXSpan(), pBox.getZSpan()) / 2;
        for (int r = 0; r <= reach; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    int x = center.getX() + dx, z = center.getZ() + dz;
                    if (x <= pBox.minX() || x >= pBox.maxX() || z <= pBox.minZ() || z >= pBox.maxZ()) continue;
                    for (int y = pBox.minY(); y < pBox.maxY() - 1; y++) {
                        BlockPos p = new BlockPos(x, y, z);
                        if (pLevel.getBlockState(p.below()).isFaceSturdy(pLevel, p.below(), Direction.UP)
                                && pLevel.getBlockState(p).getCollisionShape(pLevel, p).isEmpty()
                                && pLevel.getBlockState(p.above()).getCollisionShape(pLevel, p.above()).isEmpty()
                                && pLevel.getFluidState(p).isEmpty()) {
                            return p;
                        }
                    }
                }
            }
        }
        return null;
    }
}
