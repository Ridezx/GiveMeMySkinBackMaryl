package net.ridez.horror.dimension;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.ridez.horror.HorrorMod;
import net.ridez.horror.block.ModBlocks;
import net.ridez.horror.entity.ModEntities;
import net.ridez.horror.entity.custom.UnnamedChildEntity;

import static net.ridez.horror.dimension.AvolitionLayout.*;

// Avolition, the ending dimension (reached once the main story is done; for now only by /avolition enter): black
// everywhere, paths of stone floating in it (see AvolitionLayout for the layout). What you see is drawn by the client
// (client/AvolitionScene); the server only builds what you touch: invisible ground under every path (the Avolition
// Barrier), the same as the dais's half-block steps and as walls in the archway's opening, the doorway and round the
// piers and the throne, a little light here and
// there for your hands and the child (vanilla light blocks, by the path lights too), and the child himself in his chair.
// Going in remembers where the player was; going out puts them back there.
public final class Avolition {
    public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION,
            ResourceLocation.fromNamespaceAndPath(HorrorMod.MOD_ID, "avolition"));
    private static final String RETURN = "horrormod_avolition_return";

    private Avolition() {
    }

    public static boolean isIn(Level pLevel) {
        return pLevel.dimension() == LEVEL;
    }

    // Into Avolition (built if it isn't yet), at the start of the path, remembering where they came from.
    public static void sendIn(ServerPlayer pPlayer) {
        ServerLevel level = pPlayer.server.getLevel(LEVEL);
        if (level == null || isIn(pPlayer.level())) {
            return;
        }
        CompoundTag back = new CompoundTag();
        back.putString("Dimension", pPlayer.level().dimension().location().toString());
        back.putDouble("X", pPlayer.getX());
        back.putDouble("Y", pPlayer.getY());
        back.putDouble("Z", pPlayer.getZ());
        back.putFloat("Yaw", pPlayer.getYRot());
        pPlayer.getPersistentData().put(RETURN, back);
        build(level);
        pPlayer.teleportTo(level, ARRIVE.x, ARRIVE.y, ARRIVE.z, ARRIVE_YAW, 0.0F);
        pPlayer.setPortalCooldown();
    }

    // Back to the very beginning of the path (after falling off); once the bad ending has begun (the path in walled
    // off), back onto the plaza instead, facing the throne.
    public static void sendToStart(ServerPlayer pPlayer) {
        pPlayer.fallDistance = 0.0F;
        pPlayer.clearFire();
        pPlayer.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        ServerLevel level = (ServerLevel) pPlayer.level();
        if (AvolitionFinale.begun(level)) {
            pPlayer.teleportTo(level, PLAZA_X, FLOOR, PLAZA_Z + 7, ARRIVE_YAW, 0.0F);
        } else {
            pPlayer.teleportTo(level, ARRIVE.x, ARRIVE.y, ARRIVE.z, ARRIVE_YAW, 0.0F);
        }
    }

    // Back to the very beginning of the path from Heaven or Hell, keeping where they first came into Avolition from.
    public static void sendToStartFrom(ServerPlayer pPlayer) {
        ServerLevel level = pPlayer.server.getLevel(LEVEL);
        if (level == null) {
            return;
        }
        build(level);
        pPlayer.fallDistance = 0.0F;
        pPlayer.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        pPlayer.teleportTo(level, ARRIVE.x, ARRIVE.y, ARRIVE.z, ARRIVE_YAW, 0.0F);
        pPlayer.setPortalCooldown();
    }

    // Out of Avolition: back where they went in (or to the world's spawn, if that's lost).
    public static void sendBack(ServerPlayer pPlayer) {
        if (!isIn(pPlayer.level())) {
            return;
        }
        CompoundTag back = pPlayer.getPersistentData().getCompound(RETURN);
        ResourceLocation id = ResourceLocation.tryParse(back.getString("Dimension"));
        ServerLevel to = id != null ? pPlayer.server.getLevel(ResourceKey.create(Registries.DIMENSION, id)) : null;
        if (to == null || !back.contains("X")) {
            to = pPlayer.server.overworld();
            BlockPos spawn = to.getSharedSpawnPos();
            pPlayer.teleportTo(to, spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, pPlayer.getYRot(), 0.0F);
        } else {
            pPlayer.teleportTo(to, back.getDouble("X"), back.getDouble("Y"), back.getDouble("Z"), back.getFloat("Yaw"), 0.0F);
        }
        pPlayer.getPersistentData().remove(RETURN);
        pPlayer.setPortalCooldown();
    }

    // The child in his chair: never saved (UnnamedChildEntity's type is noSave), so he's put back whenever someone is
    // in Avolition, the chair is loaded and he isn't there.
    public static void keepChild(ServerLevel pLevel) {
        if (AvolitionFinale.boyGone(pLevel)) {
            return;                                                 // (he's turned: the bad ending)
        }
        BlockPos chair = BlockPos.containing(CHAIR_X, FLOOR, CHAIR_Z);
        if (!pLevel.isLoaded(chair) || !pLevel.getEntities(ModEntities.unnamed_child.get(), e -> true).isEmpty()) {
            return;
        }
        UnnamedChildEntity child = ModEntities.unnamed_child.get().create(pLevel);
        if (child != null) {
            child.moveTo(CHAIR_X, CHILD_Y, CHAIR_Z + 0.05, UnnamedChildEntity.FACING, 0.0F);
            child.setYHeadRot(UnnamedChildEntity.FACING);
            pLevel.addFreshEntity(child);
        }
    }

    // The jack-in-the-box on the stand beside the throne, put back (it's never saved) until someone has taken it.
    public static void keepJackBox(ServerLevel pLevel) {
        BlockPos stand = BlockPos.containing(STAND_X, FLOOR, STAND_Z);
        if (!pLevel.isLoaded(stand) || !pLevel.getEntities(ModEntities.jack_in_the_box.get(), e -> true).isEmpty()
                || net.ridez.horror.entity.CharacterData.get(pLevel.getServer()).quest(net.ridez.horror.entity.custom.JackBoxEntity.QUEST)
                == net.ridez.horror.entity.CharacterData.QuestState.DONE) {
            return;
        }
        var box = ModEntities.jack_in_the_box.get().create(pLevel);
        if (box != null) {
            box.moveTo(STAND_X, STAND_TOP, STAND_Z, 0, 0);
            pLevel.addFreshEntity(box);
        }
    }

    // ---------------------------------------------------------------- building it
    // Which version is built (kept with the dimension's saved data); an older one is cleared and built again.
    // Raise VERSION whenever the layout changes.
    private static final int VERSION = 9;
    // everything built lies in here (for clearing an older version)
    private static final int MIN_X = -330, MAX_X = 70, MIN_Z = -84, MAX_Z = 6, MIN_Y = FLOOR - 2, MAX_Y = FLOOR + 24;

    // (what's built, and the dimension's generation: raised each time it's all reset, so everyone sees it light up again)
    private static class Built extends SavedData {
        int version, generation;

        static Built load(CompoundTag pTag, HolderLookup.Provider pRegistries) {
            Built built = new Built();
            built.version = pTag.getInt("Version");
            built.generation = pTag.getInt("Generation");
            return built;
        }

        @Override
        public CompoundTag save(CompoundTag pTag, HolderLookup.Provider pRegistries) {
            pTag.putInt("Version", this.version);
            pTag.putInt("Generation", this.generation);
            return pTag;
        }
    }

    private static Built built(ServerLevel pLevel) {
        return pLevel.getDataStorage().computeIfAbsent(new SavedData.Factory<>(Built::new, Built::load, null), "horrormod_avolition");
    }

    private static final String LIT = "horrormod_avolition_lit";

    // Arriving: has this player seen it light up already (since it was last reset)? Their screen's told, along with
    // whether the heaven side is gone (AvolitionArrive), and it's remembered that they've now seen it.
    public static void arrived(ServerPlayer pPlayer) {
        if (!(pPlayer.level() instanceof ServerLevel level) || !isIn(level)) {
            return;
        }
        int generation = built(level).generation + 1;                // (0 in their data means never)
        boolean lit = pPlayer.getPersistentData().getInt(LIT) == generation;
        pPlayer.getPersistentData().putInt(LIT, generation);
        net.ridez.horror.network.ModNetwork.sendToPlayer(pPlayer, new net.ridez.horror.network.ModNetwork.AvolitionArrive(lit,
                AvolitionFinale.doorwayClosed(level), AvolitionFinale.begun(level)));
    }

    // Everything back as it was the first time (/avolitionreset): rebuilt, the bad ending undone, the jack-in-the-box
    // back on its stand (locked again), and everyone sees it light up again; anyone in it is put back at the start.
    public static void resetAll(ServerLevel pLevel) {
        Built built = built(pLevel);
        built.version = -1;
        built.generation++;
        built.setDirty();
        AvolitionFinale.reset(pLevel);
        build(pLevel);
        net.ridez.horror.entity.CharacterData.get(pLevel.getServer()).setQuest(net.ridez.horror.entity.custom.JackBoxEntity.QUEST,
                net.ridez.horror.entity.CharacterData.QuestState.NOT_STARTED);
        for (ServerPlayer player : java.util.List.copyOf(pLevel.players())) {
            sendToStart(player);
            arrived(player);
        }
    }

    // Where the heaven path and the path in from the start leave the plaza: walled across once the evil jack has popped
    // (the hologram the player sees there up close, "Live with your actions", is drawn by the client:
    // AvolitionRenderer), wide and high enough that nobody can jump round or over it; or open again. (Each: x0, z0,
    // x1, z1.)
    public static final double HEAVEN_WALL_X = PLAZA_X - PLAZA_R, ENTRY_WALL_Z = PLAZA_Z + PLAZA_R;
    public static final double WALL_SPREAD = 5, WALL_HIGH = 8;
    public static final double[][] FINALE_WALLS = {
            {HEAVEN_WALL_X - 1, SIDE_Z0 - WALL_SPREAD, HEAVEN_WALL_X, SIDE_Z1 + WALL_SPREAD},
            {ENTRY_X0 - WALL_SPREAD, ENTRY_WALL_Z, ENTRY_X1 + WALL_SPREAD, ENTRY_WALL_Z + 1}};

    public static void wallHeavenPath(ServerLevel pLevel, boolean pUp) {
        for (double[] w : FINALE_WALLS) {
            if (pUp) {
                wall(pLevel, w[0], w[1], w[2], w[3], FLOOR + WALL_HIGH);
                continue;
            }
            BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
            for (int x = (int) Math.floor(w[0]); x < Math.ceil(w[2]); x++) {
                for (int z = (int) Math.floor(w[1]); z < Math.ceil(w[3]); z++) {
                    for (int y = FLOOR; y < FLOOR + WALL_HIGH; y++) {
                        if (pLevel.getBlockState(at.set(x, y, z)).is(ModBlocks.avolition_barrier.get())) {   // (the ground's below)
                            pLevel.setBlock(at, Blocks.AIR.defaultBlockState(), 2);
                        }
                    }
                }
            }
        }
    }

    // On the heaven side's bridge or its landing?
    public static boolean onHeavenSide(double pX, double pZ) {
        return pX >= HEAVEN_X0 && pX <= HEAVEN_WALL_X && pZ >= SIDE_Z0 && pZ <= SIDE_Z1 || onDisc(pX, pZ, LANDING_X, LANDING_Z, LANDING_R);
    }

    // The heaven side (the long path, its landing and the doorway) gone into the void: no ground left under it.
    public static void dropHeavenSide(ServerLevel pLevel) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        int edge = (int) Math.floor(PLAZA_X - PLAZA_R) - 1;
        for (int x = MIN_X; x < edge; x++) {
            for (int z = MIN_Z; z <= MAX_Z; z++) {
                for (int y = MIN_Y; y <= MAX_Y; y++) {
                    if (!pLevel.getBlockState(at.set(x, y, z)).isAir()) {
                        pLevel.setBlock(at, Blocks.AIR.defaultBlockState(), 2);
                    }
                }
            }
        }
    }

    private static void build(ServerLevel pLevel) {
        Built built = built(pLevel);
        if (built.version == VERSION) {
            return;
        }
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        if (built.version != 0) {
            for (int x = MIN_X; x <= MAX_X; x++) {
                for (int z = MIN_Z; z <= MAX_Z; z++) {
                    for (int y = MIN_Y; y <= MAX_Y; y++) {
                        if (!pLevel.getBlockState(at.set(x, y, z)).isAir()) {
                            pLevel.setBlock(at, Blocks.AIR.defaultBlockState(), 2);
                        }
                    }
                }
            }
        }
        BlockState ground = ModBlocks.avolition_barrier.get().defaultBlockState();
        // the ground under everything you can stand on, and the dais's steps (half a block each)
        BlockState half = ground.setValue(net.ridez.horror.block.custom.AvolitionBarrierBlock.HALF, true);
        for (int x = MIN_X; x <= MAX_X; x++) {
            for (int z = MIN_Z; z <= MAX_Z; z++) {
                if (!walkable(x + 0.5, z + 0.5)) {
                    continue;
                }
                pLevel.setBlock(at.set(x, FLOOR - 1, z), ground, 2);
                double h = daisHeight(x + 0.5, z + 0.5);
                for (int y = 0; y < h; y++) {
                    pLevel.setBlock(at.set(x, FLOOR + y, z), h - y >= 1 ? ground : half, 2);
                }
            }
        }
        // the archway's piers; its opening is the way to Hell (AvolitionEnding: stepping into the portal there), walled
        // only behind it
        for (double[] pier : piers()) {
            wall(pLevel, pier[0], pier[1], pier[2], pier[3], ARCH_SPRING + 2);
        }
        wall(pLevel, ARCH_X1, OPEN_Z0, ARCH_X1 + 1, OPEN_Z1, ARCH_SPRING + ARCH_RI);
        // the wall of the doorway of light round its doorway, the way to Heaven (walled only behind it)
        wall(pLevel, GATE_X0, GATE_Z0, GATE_X1, DOOR_Z0, FLOOR + GATE_H);
        wall(pLevel, GATE_X0, DOOR_Z1, GATE_X1, GATE_Z1, FLOOR + GATE_H);
        wallFrom(pLevel, GATE_X0, DOOR_Z0, GATE_X1, DOOR_Z1, FLOOR + (int) DOOR_H, FLOOR + GATE_H);
        wall(pLevel, GATE_X0 - 1, DOOR_Z0, GATE_X0, DOOR_Z1, FLOOR + DOOR_H);
        // the throne (its seat, and its tall back), on the dais
        wallFrom(pLevel, CHAIR_X - 0.5, CHAIR_Z - 0.5, CHAIR_X + 0.5, CHAIR_Z + 0.5, FLOOR + (int) DAIS_H, FLOOR + (int) DAIS_H + 1);
        wallFrom(pLevel, CHAIR_X - 0.5, CHAIR_Z - 1.5, CHAIR_X + 0.5, CHAIR_Z - 0.5, FLOOR + (int) DAIS_H, FLOOR + (int) DAIS_H + 5);
        // light (only entities and hands see it; the stone is lit by the client): a little at the start and round the
        // chair, then more and more along the last stretch of the long path, full on the landing
        // (and enough everywhere you can walk that the player's own arms, and what they hold, aren't pitch black)
        for (int x = MIN_X; x <= MAX_X; x += 4) {
            for (int z = MIN_Z; z <= MAX_Z; z += 4) {
                if (walkable(x + 0.5, z + 0.5) && daisHeight(x + 0.5, z + 0.5) == 0) {
                    light(pLevel, x, FLOOR + 2, z, 11);
                }
            }
        }
        light(pLevel, 0, FLOOR + 2, 1, 5);
        for (Lamp lamp : lamps()) {                                    // (under the hanging lamps)
            light(pLevel, (int) Math.floor(lamp.x()), FLOOR + 2, (int) Math.floor(lamp.z()), 7);
        }
        light(pLevel, 0, FLOOR + (int) DAIS_H + 3, (int) Math.floor(CHAIR_Z) + 2, 8);
        for (int x = (int) HEAVEN_X0 + 50; x >= (int) HEAVEN_X0; x -= 6) {
            int level = 4 + (int) Math.round(10.0 * ((HEAVEN_X0 + 50) - x) / 50.0);
            light(pLevel, x, FLOOR + 2, (int) Math.floor(MID_Z), Math.min(15, level));
        }
        for (int dx = -6; dx <= 6; dx += 6) {
            for (int dz = -6; dz <= 6; dz += 6) {
                light(pLevel, (int) Math.floor(LANDING_X) + dx, FLOOR + 2, (int) Math.floor(LANDING_Z) + dz, 15);
            }
        }
        built.version = VERSION;
        built.setDirty();
        if (AvolitionFinale.doorwayClosed(pLevel)) {
            dropHeavenSide(pLevel);                                 // (it stays gone)
        }
        if (AvolitionFinale.begun(pLevel)) {
            wallHeavenPath(pLevel, true);                           // (and stays walled off)
        }
    }

    // Invisible wall: every block whose middle is inside the box (x0..x1, z0..z1), from the floor up to pTop.
    // The doorway of light walled up (it has crumbled: AvolitionFinale) or open again.
    public static void wallDoorway(ServerLevel pLevel, boolean pClosed) {
        if (pClosed) {
            wall(pLevel, GATE_X0, DOOR_Z0, GATE_X1, DOOR_Z1, FLOOR + DOOR_H);
        } else {
            BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
            for (int x = (int) Math.floor(GATE_X0); x < Math.ceil(GATE_X1); x++) {
                for (int z = (int) Math.floor(DOOR_Z0); z < Math.ceil(DOOR_Z1); z++) {
                    for (int y = FLOOR; y < FLOOR + DOOR_H; y++) {
                        if (pLevel.getBlockState(at.set(x, y, z)).is(ModBlocks.avolition_barrier.get())) {
                            pLevel.setBlock(at, Blocks.AIR.defaultBlockState(), 2);
                        }
                    }
                }
            }
        }
    }

    private static void wall(ServerLevel pLevel, double pX0, double pZ0, double pX1, double pZ1, double pTop) {
        wallFrom(pLevel, pX0, pZ0, pX1, pZ1, FLOOR, pTop);
    }

    private static void wallFrom(ServerLevel pLevel, double pX0, double pZ0, double pX1, double pZ1, int pBottom, double pTop) {
        BlockState barrier = ModBlocks.avolition_barrier.get().defaultBlockState();
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int x = (int) Math.floor(pX0); x < Math.ceil(pX1); x++) {
            for (int z = (int) Math.floor(pZ0); z < Math.ceil(pZ1); z++) {
                if (x + 0.5 < pX0 || x + 0.5 > pX1 || z + 0.5 < pZ0 || z + 0.5 > pZ1) {
                    continue;
                }
                for (int y = pBottom; y < pTop; y++) {
                    pLevel.setBlock(at.set(x, y, z), barrier, 2);
                }
            }
        }
    }

    private static void light(ServerLevel pLevel, int pX, int pY, int pZ, int pLevelOfLight) {
        pLevel.setBlock(new BlockPos(pX, pY, pZ), Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, pLevelOfLight), 2);
    }
}
