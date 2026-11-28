package net.ridez.horror.worldgen.house;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.ridez.horror.HorrorMod;
import net.ridez.horror.entity.CharacterData;
import net.ridez.horror.quest.QuestBook;

// The unnamed man's house in the world (UnnamedHousePiece builds it, HouseData remembers it):
// - The first time anyone joins, the house is built on dry ground near the world's spawn (it isn't a structure that
//   generates by itself), the world's spawn moves to its front gate, and each player's first time in, they're put in
//   its basement.
// - No mobs spawn in it or its yard.
// - Once every side character's quest is done, the house's inside becomes the grief stages (checked every few seconds).
// - /unnamedhouse tp | normal | grief (operators): go to the basement; build either interior now (for testing).
@Mod.EventBusSubscriber(modid = HorrorMod.MOD_ID)
public final class UnnamedHouse {
    private static final String STARTED = "horrormod_started_home";

    private UnnamedHouse() {
    }

    // (the house's and the village's records loaded as the Overworld is, before any worldgen thread looks for them)
    @SubscribeEvent
    public static void onLevelLoad(net.minecraftforge.event.level.LevelEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level && level.dimension() == net.minecraft.world.level.Level.OVERWORLD) {
            HouseData.get(level);
            net.ridez.horror.worldgen.village.VillageData.get(level);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.getPersistentData().getBoolean(STARTED)) {
            return;
        }
        HouseData data = ensure(player.server);
        if (data.placed()) {
            sendHome(player, data);
            player.getPersistentData().putBoolean(STARTED, true);
        }
    }

    // The house's record, building the house first if there isn't one yet: on dry, fairly level ground as near the
    // world's spawn as can be found (looked for in widening rings, from the terrain's shape, before anything's built).
    public static HouseData ensure(MinecraftServer pServer) {
        HouseData data = HouseData.get(pServer);
        ServerLevel overworld = pServer.overworld();
        if (!data.placed()) {
            java.util.Set<BlockPos> rejected = new java.util.HashSet<>();
            BlockPos spot = findSpot(overworld, rejected);
            for (int tries = 0; tries < 8 && lavaNear(overworld, spot); tries++) {   // (never within 20 blocks of lava)
                rejected.add(spot);
                spot = findSpot(overworld, rejected);
            }
            UnnamedHousePiece house = new UnnamedHousePiece(net.minecraft.util.RandomSource.create(overworld.getSeed()), spot.getX(), spot.getZ());
            house.buildAt(overworld);
            data.found(house, pServer);
            clearAnimals(overworld, data);
            // a new world starts at sunset, and time stands still there until the player has talked to him
            overworld.setDayTime(SUNSET);
            house.placeStairBarrier(overworld);           // (the way upstairs barred until the opening's done)
            overworld.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DAYLIGHT).set(false, pServer);
        }
        if (data.placed() && !data.spawnMoved()) {
            overworld.setDefaultSpawnPos(data.front(), data.inward().toYRot());
            data.markSpawnMoved();
        }
        return data;
    }

    private static final int ANIMAL_CLEAR = 10;           // no animals in the house's plot or this near it
    private static final long SUNSET = 12750L;          // (the sun low, just over the horizon)

    // ---- the opening. Until the player reaches the living room's doorway (where the opening cutscene will play), the
    // front door is locked and the stairs up past the ground floor are barred ("Investigate the sound."). Reaching it
    // ends that (for now there's no cutscene yet: it just unlocks).
    private static final String LOCKED = "It won't open.", INVESTIGATE = "Investigate the sound.";

    private static void finishOpening(MinecraftServer pServer, HouseData pData) {
        pData.markIntroDone();
        if (pData.piece() != null) pData.piece().removeStairBarrier(pServer.overworld());
    }

    private static boolean isFrontDoor(HouseData pData, BlockPos pPos) {
        return pData.piece() != null && pData.piece().frontDoor().contains(pPos);
    }

    @SubscribeEvent
    public static void onUseBlock(net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != net.minecraft.world.level.Level.OVERWORLD) return;
        HouseData data = HouseData.get(level.getServer());
        if (!data.introDone() && isFrontDoor(data, event.getPos())) {
            event.getEntity().displayClientMessage(net.minecraft.network.chat.Component.literal(LOCKED).withStyle(net.minecraft.ChatFormatting.GRAY,
                    net.minecraft.ChatFormatting.ITALIC), true);
            level.playSound(null, event.getPos(), net.minecraft.sounds.SoundEvents.WOODEN_DOOR_CLOSE, net.minecraft.sounds.SoundSource.BLOCKS, 0.5F, 0.6F);
            event.setCanceled(true);
            event.setCancellationResult(net.minecraft.world.InteractionResult.FAIL);
        }
    }

    @SubscribeEvent
    public static void onBreakBlock(net.minecraftforge.event.level.BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != net.minecraft.world.level.Level.OVERWORLD) return;
        HouseData data = HouseData.get(level.getServer());
        if (!data.introDone() && isFrontDoor(data, event.getPos())) event.setCanceled(true);   // (no breaking out either)
    }

    // Every few ticks during the opening: anyone in the living room's doorway ends it; anyone at the barred stairs is
    // told what to do instead.
    @SubscribeEvent
    public static void onOpeningTick(TickEvent.ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 5 != 0) return;
        HouseData data = HouseData.get(server);
        if (!data.placed() || data.introDone() || data.piece() == null) return;
        net.minecraft.world.phys.AABB doorway = data.piece().livingDoorway();
        java.util.List<BlockPos> barrier = data.piece().stairBarrier();
        for (ServerPlayer player : server.overworld().players()) {
            if (player.getBoundingBox().intersects(doorway)) {
                finishOpening(server, data);
                return;
            }
            for (BlockPos b : barrier) {
                if (player.distanceToSqr(b.getX() + 0.5, b.getY() + 0.5, b.getZ() + 0.5) < 2.4 * 2.4) {
                    player.displayClientMessage(net.minecraft.network.chat.Component.literal(INVESTIGATE)
                            .withStyle(net.minecraft.ChatFormatting.GRAY, net.minecraft.ChatFormatting.ITALIC), true);
                    break;
                }
            }
        }
    }

    // Lets time run (once): when the player has talked to him (for now, right-clicking him; later, the end of the
    // opening cutscene and their first conversation).
    public static void startTime(MinecraftServer pServer) {
        HouseData data = HouseData.get(pServer);
        if (data.timeStarted()) return;
        data.markTimeStarted();
        pServer.overworld().getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DAYLIGHT).set(true, pServer);
    }

    // Animals in the house or near it (there when it was built, or wandered in) are taken away quietly: no deaths, no
    // drops, no sounds. Not ones with a name tag, on a lead or tamed (someone's).
    static void clearAnimals(ServerLevel pLevel, HouseData pData) {
        net.minecraft.world.level.levelgen.structure.BoundingBox box = pData.box();
        if (box == null) return;
        net.minecraft.world.phys.AABB area = net.minecraft.world.phys.AABB.of(box).inflate(ANIMAL_CLEAR, 4, ANIMAL_CLEAR);
        for (net.minecraft.world.entity.animal.Animal a : pLevel.getEntitiesOfClass(net.minecraft.world.entity.animal.Animal.class, area,
                a -> !a.hasCustomName() && !a.isLeashed() && !(a instanceof net.minecraft.world.entity.TamableAnimal t && t.isTame()))) {
            a.discard();
        }
    }

    // (each point's height is costly to work out, so a spot is given up at its first wet or out-of-level point; the
    // first good spot wins, otherwise the most level dry one seen, so it never searches for long)
    // Lava (a pool, or an aquifer's) at or just under the surface within LAVA_CLEAR blocks of the plot. It isn't in the
    // terrain's shape, so the ground there is made to look.
    private static final int LAVA_CLEAR = 20;

    private static boolean lavaNear(ServerLevel pLevel, BlockPos pAt) {
        int x0 = pAt.getX() - LAVA_CLEAR, z0 = pAt.getZ() - LAVA_CLEAR, x1 = pAt.getX() + UnnamedHousePiece.WIDTH + LAVA_CLEAR;
        int z1 = pAt.getZ() + UnnamedHousePiece.DEPTH + LAVA_CLEAR;
        for (int cx = x0 >> 4; cx <= x1 >> 4; cx++) for (int cz = z0 >> 4; cz <= z1 >> 4; cz++) pLevel.getChunk(cx, cz);
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                int top = pLevel.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, x, z);
                for (int y = top - 10; y <= top; y++) {
                    if (pLevel.getFluidState(at.set(x, y, z)).is(net.minecraft.tags.FluidTags.LAVA)) return true;
                }
            }
        }
        return false;
    }

    // In a grassy biome if there's one in reach (not desert, badlands, snow, beach, water or mushroom fields), searching
    // further out for one; otherwise anywhere.
    private static BlockPos findSpot(ServerLevel pLevel, java.util.Set<BlockPos> pRejected) {
        BlockPos spot = findSpot(pLevel, pRejected, true);
        return spot != null ? spot : findSpot(pLevel, pRejected, false);
    }

    private static boolean grassy(net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> pBiome) {
        return !pBiome.is(net.minecraft.tags.BiomeTags.IS_OCEAN) && !pBiome.is(net.minecraft.tags.BiomeTags.IS_DEEP_OCEAN)
                && !pBiome.is(net.minecraft.tags.BiomeTags.IS_RIVER) && !pBiome.is(net.minecraft.tags.BiomeTags.IS_BEACH)
                && !pBiome.is(net.minecraft.tags.BiomeTags.IS_BADLANDS) && !pBiome.is(net.minecraftforge.common.Tags.Biomes.IS_DESERT)
                && !pBiome.is(net.minecraftforge.common.Tags.Biomes.IS_SANDY) && !pBiome.is(net.minecraftforge.common.Tags.Biomes.IS_SNOWY)
                && !pBiome.is(net.minecraftforge.common.Tags.Biomes.IS_MUSHROOM) && !pBiome.is(net.minecraftforge.common.Tags.Biomes.IS_PEAK)
                && pBiome.value().getBaseTemperature() >= 0.15F;
    }

    private static BlockPos findSpot(ServerLevel pLevel, java.util.Set<BlockPos> pRejected, boolean pGrassy) {
        net.minecraft.world.level.chunk.ChunkGenerator generator = pLevel.getChunkSource().getGenerator();
        net.minecraft.world.level.levelgen.RandomState random = pLevel.getChunkSource().randomState();
        BlockPos spawn = pLevel.getSharedSpawnPos();
        int size = UnnamedHousePiece.WIDTH - 1, m = 10;
        // the plot's corners and middle first, then a ring 10 blocks round it, so no hillside crowds the house or its gate
        int[][] points = {{size / 2, size / 2}, {0, 0}, {size, 0}, {0, size}, {size, size},
                {-m, -m}, {size / 2, -m}, {size + m, -m}, {-m, size / 2}, {size + m, size / 2}, {-m, size + m}, {size / 2, size + m}, {size + m, size + m}};
        BlockPos best = null;
        int bestRange = Integer.MAX_VALUE, tried = 0;
        for (int ring = 2; ring <= 16 && tried < 400; ring++) {
            int r = ring * (pGrassy ? 20 : 12);
            for (int step = 0; step < ring * 4 && tried < 400; step++, tried++) {
                net.ridez.horror.worldgen.LoadingStatus.count(0, UnnamedHousePiece.PHASES, tried + 1, 400);
                double angle = step * Math.PI * 2 / (ring * 4);
                int x0 = spawn.getX() + (int) (Math.cos(angle) * r) - size / 2, z0 = spawn.getZ() + (int) (Math.sin(angle) * r) - size / 2;
                if (pGrassy && !grassy(generator.getBiomeSource().getNoiseBiome(net.minecraft.core.QuartPos.fromBlock(x0 + size / 2),
                        net.minecraft.core.QuartPos.fromBlock(pLevel.getSeaLevel() + 4), net.minecraft.core.QuartPos.fromBlock(z0 + size / 2), random.sampler()))) {
                    continue;
                }
                int min = Integer.MAX_VALUE, max = Integer.MIN_VALUE;
                boolean bad = false;
                for (int k = 0; k < points.length && !bad; k++) {
                    int x = x0 + points[k][0], z = z0 + points[k][1];
                    int top = generator.getBaseHeight(x, z, net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE_WG, pLevel, random);
                    if (k < 5) {
                        int floor = generator.getBaseHeight(x, z, net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR_WG, pLevel, random);
                        bad = floor < top || top <= pLevel.getSeaLevel();
                    }
                    min = Math.min(min, top);
                    max = Math.max(max, top);
                    bad |= k >= 4 && max - min > 12;
                }
                if (bad || pRejected.contains(new BlockPos(x0, 0, z0))) continue;
                if (max - min <= 5) return new BlockPos(x0, 0, z0);
                if (max - min < bestRange) {
                    bestRange = max - min;
                    best = new BlockPos(x0, 0, z0);
                }
            }
        }
        if (best == null && pGrassy) return null;
        return best != null ? best : new BlockPos(spawn.getX() + 24, 0, spawn.getZ() + 24);
    }

    // No mob spawns in the house or its yard (spawn eggs and commands still work).
    @SubscribeEvent
    public static void onSpawnCheck(net.minecraftforge.event.entity.living.MobSpawnEvent.SpawnPlacementCheck event) {
        net.minecraft.world.entity.MobSpawnType type = event.getSpawnType();
        if (type == net.minecraft.world.entity.MobSpawnType.SPAWN_EGG || type == net.minecraft.world.entity.MobSpawnType.COMMAND
                || type == net.minecraft.world.entity.MobSpawnType.SPAWNER || type == net.minecraft.world.entity.MobSpawnType.STRUCTURE) {
            return;
        }
        if (!(event.getLevel().getLevel() instanceof ServerLevel level) || level.dimension() != net.minecraft.world.level.Level.OVERWORLD) {
            return;
        }
        net.minecraft.world.level.levelgen.structure.BoundingBox box = HouseData.get(level.getServer()).box();
        if (box == null) return;
        if (box.isInside(event.getPos()) || event.getEntityType().getCategory() == net.minecraft.world.entity.MobCategory.CREATURE
                && box.inflatedBy(ANIMAL_CLEAR).isInside(event.getPos())) {
            event.setResult(net.minecraftforge.eventbus.api.Event.Result.DENY);
        }
    }

    // To the basement bedroom, facing into the house.
    public static void sendHome(ServerPlayer pPlayer, HouseData pData) {
        BlockPos at = pData.start();
        pPlayer.teleportTo(pPlayer.server.overworld(), at.getX() + 0.5, at.getY(), at.getZ() + 0.5, pData.inward().toYRot(), 0.0F);
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 100 != 0) {
            return;
        }
        HouseData data = HouseData.get(server);
        if (data.placed()) clearAnimals(server.overworld(), data);
        if (data.placed() && data.version() == UnnamedHousePiece.NORMAL && allQuestsDone(server)) {
            rebuild(server, UnnamedHousePiece.GRIEF);
        }
    }

    private static boolean allQuestsDone(MinecraftServer pServer) {
        CharacterData characters = CharacterData.get(pServer);
        for (QuestBook.Quest quest : QuestBook.QUESTS) {
            for (QuestBook.Sub sub : quest.subs()) {
                if (characters.quest(sub.character()) != CharacterData.QuestState.DONE) return false;
            }
        }
        return true;
    }

    static void rebuild(MinecraftServer pServer, int pVersion) {
        HouseData data = HouseData.get(pServer);
        data.piece().rebuild(pServer.overworld(), pVersion);
        data.setVersion(pVersion);
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("unnamedhouse")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("tp").executes(context -> tp(context.getSource())))
                .then(Commands.literal("normal").executes(context -> version(context.getSource(), UnnamedHousePiece.NORMAL)))
                .then(Commands.literal("grief").executes(context -> version(context.getSource(), UnnamedHousePiece.GRIEF))));
    }

    private static int tp(CommandSourceStack pSource) throws CommandSyntaxException {
        ServerPlayer player = pSource.getPlayerOrException();
        HouseData data = ensure(pSource.getServer());
        if (!data.placed()) {
            pSource.sendFailure(Component.literal("The house couldn't be found."));
            return 0;
        }
        sendHome(player, data);
        return 1;
    }

    private static int version(CommandSourceStack pSource, int pVersion) {
        HouseData data = ensure(pSource.getServer());
        if (!data.placed()) {
            pSource.sendFailure(Component.literal("The house couldn't be found."));
            return 0;
        }
        rebuild(pSource.getServer(), pVersion);
        pSource.sendSuccess(() -> Component.literal(pVersion == UnnamedHousePiece.GRIEF ? "The house is the grief stages now." : "The house is the normal house now."), true);
        return 1;
    }
}
