package net.ridez.horror.dimension;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.ridez.horror.HorrorMod;
import net.ridez.horror.block.ModBlocks;

// The Best Warden's arena (first version; the Warden himself is still to come): its own dimension (data:
// dimension/warden_arena.json, an empty world, and dimension_type/warden_arena.json: always night), reached by the
// second portal in Alcatraz (in the warden's house in the prison yard, for now: how players are meant to get to it is
// still to decide). Built the first time anyone goes in: a round fighting ring of trodden dirt behind a stone wall
// topped with bars, tiers of stone seats all round it, floodlights on four tall towers, the Warden's box high on the
// north side, and the tunnel in from the south where players arrive, with the way back out (arena_exit) at its end.
// Going in remembers where the player was; going out puts them back there.
public final class WardenArena {
    public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION,
            ResourceLocation.fromNamespaceAndPath(HorrorMod.MOD_ID, "warden_arena"));
    private static final int FLOOR = 64, RING = 24, STANDS = 36, EDGE = 40;
    private static final String RETURN = "horrormod_arena_return";
    private static final Vec3 ARRIVE = new Vec3(0.5, FLOOR + 1, 31.5);
    private static final int VERSION = 1;

    private WardenArena() {
    }

    public static boolean isIn(Level pLevel) {
        return pLevel.dimension() == LEVEL;
    }

    // Through the portal in Alcatraz: into the arena (built if it isn't yet), remembering where to come back to.
    public static void sendIn(ServerPlayer pPlayer, Vec3 pBack, float pYaw) {
        ServerLevel arena = pPlayer.server.getLevel(LEVEL);
        if (arena == null || isIn(pPlayer.level())) {
            return;
        }
        CompoundTag back = new CompoundTag();
        back.putString("Dimension", pPlayer.level().dimension().location().toString());
        back.putDouble("X", pBack.x);
        back.putDouble("Y", pBack.y);
        back.putDouble("Z", pBack.z);
        back.putFloat("Yaw", pYaw);
        pPlayer.getPersistentData().put(RETURN, back);
        build(arena);
        pPlayer.teleportTo(arena, ARRIVE.x, ARRIVE.y, ARRIVE.z, 180.0F, 0.0F);
        pPlayer.setPortalCooldown();
    }

    // Out of the arena: back where they went in (or to the world's spawn, if that's lost).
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

    // ---------------------------------------------------------------- building it
    private static class Built extends SavedData {
        int version;

        static Built load(CompoundTag pTag, HolderLookup.Provider pRegistries) {
            Built built = new Built();
            built.version = pTag.getInt("Version");
            return built;
        }

        @Override
        public CompoundTag save(CompoundTag pTag, HolderLookup.Provider pRegistries) {
            pTag.putInt("Version", this.version);
            return pTag;
        }
    }

    private static void build(ServerLevel pArena) {
        Built built = pArena.getDataStorage().computeIfAbsent(new SavedData.Factory<>(Built::new, Built::load, null), "horrormod_arena");
        if (built.version == VERSION) {
            return;
        }
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int x = -EDGE; x <= EDGE; x++) {
            for (int z = -EDGE; z <= EDGE; z++) {
                for (int y = FLOOR - 4; y <= FLOOR + 24; y++) pArena.setBlock(at.set(x, y, z), Blocks.AIR.defaultBlockState(), 2);
                double r = Math.sqrt(x * x + z * z);
                if (r > STANDS + 1.5) continue;
                for (int y = FLOOR - 3; y < FLOOR; y++) pArena.setBlock(at.set(x, y, z), Blocks.STONE.defaultBlockState(), 2);
                if (r < RING) {                                           // the ring: trodden dirt, mud and sand
                    double n = hash(x, z, 1);
                    Block floor = n < 0.55 ? Blocks.COARSE_DIRT : n < 0.75 ? Blocks.PACKED_MUD : n < 0.9 ? Blocks.SAND : Blocks.ROOTED_DIRT;
                    pArena.setBlock(at.set(x, FLOOR, z), floor.defaultBlockState(), 2);
                } else if (r < RING + 1) {                                // the wall round it, bars on top
                    for (int y = FLOOR; y <= FLOOR + 3; y++) {
                        pArena.setBlock(at.set(x, y, z), (hash(x, z, y) < 0.2 ? Blocks.CRACKED_STONE_BRICKS : Blocks.STONE_BRICKS).defaultBlockState(), 2);
                    }
                    for (int y = FLOOR + 4; y <= FLOOR + 5; y++) pArena.setBlock(at.set(x, y, z), bars(x, z), 2);
                } else if (r < STANDS) {                                  // the stands, a tier up every block out
                    int top = FLOOR + 2 + (int) (r - RING - 1);
                    for (int y = FLOOR; y < top; y++) pArena.setBlock(at.set(x, y, z), Blocks.STONE_BRICKS.defaultBlockState(), 2);
                    pArena.setBlock(at.set(x, top, z), seat(x, z), 2);
                } else {                                                  // the high back wall
                    for (int y = FLOOR; y <= FLOOR + 16; y++) pArena.setBlock(at.set(x, y, z), Blocks.STONE_BRICKS.defaultBlockState(), 2);
                    pArena.setBlock(at.set(x, FLOOR + 17, z), Blocks.STONE_BRICK_WALL.defaultBlockState(), 2);
                }
            }
        }
        tunnel(pArena, at);
        wardensBox(pArena, at);
        for (int[] c : new int[][]{{27, 27}, {-27, 27}, {27, -27}, {-27, -27}}) floodlight(pArena, at, c[0], c[1]);
        // hay bales and barrels about the ring, left from the last show
        for (int[] p : new int[][]{{-18, -9}, {-17, -9}, {-18, -8}, {15, 12}, {16, 12}, {19, -6}, {-8, 18}, {-7, 18}}) {
            pArena.setBlock(at.set(p[0], FLOOR + 1, p[1]), Blocks.HAY_BLOCK.defaultBlockState(), 2);
        }
        for (int[] p : new int[][]{{20, -3}, {-20, 4}, {3, -21}}) pArena.setBlock(at.set(p[0], FLOOR + 1, p[1]), Blocks.BARREL.defaultBlockState(), 2);
        built.version = VERSION;
        built.setDirty();
    }

    // the tunnel in from the south, through the stands: the gate into the ring, the way back out at its end
    private static void tunnel(ServerLevel pArena, BlockPos.MutableBlockPos at) {
        for (int z = RING - 1; z <= STANDS + 4; z++) {
            for (int x = -3; x <= 3; x++) {
                boolean wall = Math.abs(x) == 3;
                pArena.setBlock(at.set(x, FLOOR, z), Blocks.POLISHED_ANDESITE.defaultBlockState(), 2);
                for (int y = FLOOR + 1; y <= FLOOR + 5; y++) {
                    BlockState s = wall || z == STANDS + 4 ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.AIR.defaultBlockState();
                    pArena.setBlock(at.set(x, y, z), s, 2);
                }
                pArena.setBlock(at.set(x, FLOOR + 6, z), Blocks.STONE_BRICKS.defaultBlockState(), 2);
            }
        }
        for (int x = -2; x <= 2; x++) {                                    // (the portcullis, raised)
            pArena.setBlock(at.set(x, FLOOR + 5, RING), Blocks.IRON_BARS.defaultBlockState()
                    .setValue(IronBarsBlock.EAST, x < 2).setValue(IronBarsBlock.WEST, x > -2), 2);
        }
        for (int x = -1; x <= 1; x++) {
            for (int y = FLOOR + 1; y <= FLOOR + 3; y++) {
                pArena.setBlock(at.set(x, y, STANDS + 3), ModBlocks.arena_exit.get().defaultBlockState(), 2);
            }
        }
        for (int z = RING + 3; z <= STANDS + 2; z += 4) {
            pArena.setBlock(at.set(0, FLOOR + 5, z), Blocks.LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true), 2);
        }
    }

    // the Warden's box, high in the north stands: a dark wood balcony with a roof, his big chair in the middle
    private static void wardensBox(ServerLevel pArena, BlockPos.MutableBlockPos at) {
        int y0 = FLOOR + 9;
        for (int x = -5; x <= 5; x++) {
            for (int z = -STANDS + 1; z <= -RING - 3; z++) {
                pArena.setBlock(at.set(x, y0, z), Blocks.DARK_OAK_PLANKS.defaultBlockState(), 2);
                for (int y = y0 + 1; y <= y0 + 4; y++) pArena.setBlock(at.set(x, y, z), Blocks.AIR.defaultBlockState(), 2);
                pArena.setBlock(at.set(x, y0 + 5, z), Blocks.DARK_OAK_SLAB.defaultBlockState(), 2);
            }
            pArena.setBlock(at.set(x, y0 + 1, -RING - 3), Blocks.DARK_OAK_FENCE.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.FenceBlock.EAST, x < 5).setValue(net.minecraft.world.level.block.FenceBlock.WEST, x > -5), 2);
            pArena.setBlock(at.set(x, y0 + 1, -RING - 4), Blocks.RED_CARPET.defaultBlockState(), 2);
        }
        for (int[] p : new int[][]{{-5, -RING - 3}, {5, -RING - 3}}) {
            for (int y = y0 + 1; y <= y0 + 4; y++) pArena.setBlock(at.set(p[0], y, p[1]), Blocks.DARK_OAK_LOG.defaultBlockState(), 2);
        }
        pArena.setBlock(at.set(0, y0 + 1, -RING - 6), Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH), 2);
        pArena.setBlock(at.set(0, y0 + 2, -RING - 7), Blocks.DARK_OAK_PLANKS.defaultBlockState(), 2);
        pArena.setBlock(at.set(-1, y0 + 1, -RING - 6), Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST), 2);
        pArena.setBlock(at.set(1, y0 + 1, -RING - 6), Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST), 2);
        pArena.setBlock(at.set(-3, y0 + 4, -RING - 5), Blocks.LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true), 2);
        pArena.setBlock(at.set(3, y0 + 4, -RING - 5), Blocks.LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true), 2);
    }

    // a floodlight tower: a tall stone mast, a head of lights at the top
    private static void floodlight(ServerLevel pArena, BlockPos.MutableBlockPos at, int pX, int pZ) {
        for (int y = FLOOR; y <= FLOOR + 21; y++) pArena.setBlock(at.set(pX, y, pZ), Blocks.POLISHED_DEEPSLATE.defaultBlockState(), 2);
        int cx = pX - Integer.signum(pX), cz = pZ - Integer.signum(pZ);      // (the head leans in over the ring)
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                for (int y = FLOOR + 20; y <= FLOOR + 21; y++) pArena.setBlock(at.set(cx + i, y, cz + j), Blocks.SEA_LANTERN.defaultBlockState(), 2);
            }
        }
    }

    private static BlockState bars(int pX, int pZ) {
        boolean alongX = Math.abs(pZ) > Math.abs(pX);
        return Blocks.IRON_BARS.defaultBlockState().setValue(alongX ? IronBarsBlock.EAST : IronBarsBlock.NORTH, true)
                .setValue(alongX ? IronBarsBlock.WEST : IronBarsBlock.SOUTH, true);
    }

    // a seat on the stands: a stone stair with its back to the outside
    private static BlockState seat(int pX, int pZ) {
        Direction out = Math.abs(pX) > Math.abs(pZ) ? (pX > 0 ? Direction.EAST : Direction.WEST) : (pZ > 0 ? Direction.SOUTH : Direction.NORTH);
        return Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, out);
    }

    private static double hash(int pX, int pZ, int pSalt) {
        long h = (pX * 0x9E3779B97F4A7C15L) ^ (pZ * 0xC2B2AE3D27D4EB4FL) ^ (pSalt * 0x165667B19E3779F9L);
        h ^= h >>> 29;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 32;
        return (h & 0xFFFFFF) / (double) 0x1000000;
    }
}
