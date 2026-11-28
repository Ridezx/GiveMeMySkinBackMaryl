package net.ridez.horror.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.ridez.horror.HorrorMod;
import net.ridez.horror.worldgen.village.VillageRoadPiece;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

// The structures there's only one of in a world (besides the unnamed man's house, see worldgen/house/UnnamedHouse):
// the custom village and King's brother's cave; and one Mecca Black Box and one Sandman compound kept near spawn (those
// two also turn up naturally further out). They aren't left to the world's own structure placement (which put the
// village in the sea, and the nearest Mecca 6600 blocks out). Instead a spot is chosen for each on dry land within about
// 1000 blocks of the world's spawn (PLACES: how far out, how big, how level, which biomes it would rather be in),
// in a direction of the seed's choosing and clear of the others, read from the terrain's shape before anything is built
// there; and each is built there, the way /place structure does it, the first time a player comes within BUILD_WITHIN
// blocks of it. They stay known to the game afterwards (their start is saved with the chunk), so holy places work.
@Mod.EventBusSubscriber(modid = HorrorMod.MOD_ID)
public final class OneOffPlaces {
    private static final int BUILD_WITHIN = 240;

    // span: how far across it is; grid: how many points each way its ground is tested at (1: its corners and middle);
    // maxSlope: how far apart in height those may be; biomes: where it would rather be (null: anywhere)
    private record Place(String name, int minDistance, int maxDistance, int span, int grid, int maxSlope, String biomes) {
        ResourceKey<Structure> key() {
            return ResourceKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath(HorrorMod.MOD_ID, this.name));
        }
    }

    private static final int APART = 160;                          // (no two of them closer than this)
    private static final Place[] PLACES = {
            new Place("custom_village", 350, 700, VillageRoadPiece.SIZE, 5, 16, null),
            new Place("kings_brother_cave", 600, 940, 32, 1, 999, null),
            new Place("mecca", 250, 940, 49, 1, 8, "minecraft:has_structure/desert_pyramid"),
            new Place("sandman_compound", 250, 940, 37, 1, 6, "horrormod:has_structure/sandman_compound")};

    private OneOffPlaces() {
    }

    // /oneoff where | build <custom_village|kings_brother_cave|mecca|sandman_compound> (operators): where each is (choosing the spot if it
    // hasn't been yet), and building one there now.
    @SubscribeEvent
    public static void onRegisterCommands(net.minecraftforge.event.RegisterCommandsEvent event) {
        var root = net.minecraft.commands.Commands.literal("oneoff").requires(source -> source.hasPermission(2))
                .then(net.minecraft.commands.Commands.literal("where").executes(context -> {
                    ServerLevel level = context.getSource().getServer().overworld();
                    Data data = Data.get(level);
                    for (int i = 0; i < PLACES.length; i++) {
                        BlockPos at = spot(level, data, i);
                        String state = data.built.contains(PLACES[i].name()) ? "built" : "not built yet";
                        final String line = PLACES[i].name() + ": " + at.getX() + ", " + at.getZ() + " (" + state + ")";
                        context.getSource().sendSuccess(() -> net.minecraft.network.chat.Component.literal(line), false);
                    }
                    return 1;
                }));
        var build = net.minecraft.commands.Commands.literal("build");
        for (int i = 0; i < PLACES.length; i++) {
            final int index = i;
            build.then(net.minecraft.commands.Commands.literal(PLACES[i].name()).executes(context -> {
                ServerLevel level = context.getSource().getServer().overworld();
                Data data = Data.get(level);
                BlockPos at = spot(level, data, index);
                if (!build(level, PLACES[index], at)) {
                    context.getSource().sendFailure(net.minecraft.network.chat.Component.literal("Couldn't build " + PLACES[index].name() + " there."));
                    return 0;
                }
                data.built.add(PLACES[index].name());
                data.setDirty();
                context.getSource().sendSuccess(() -> net.minecraft.network.chat.Component.literal(
                        "Built " + PLACES[index].name() + " near " + at.getX() + ", " + at.getZ()), true);
                return 1;
            }));
        }
        event.getDispatcher().register(root.then(build));
    }

    public static int count() {
        return PLACES.length;
    }

    // Builds every one not built yet (as the world loads, see WorldSetup), saying so on the loading screen: steps pDone
    // and on of pSteps.
    // the parts of building one, for the loading screen's count: finding a spot, laying it out, loading the ground,
    // clearing trees, building it chunk by chunk, joining up panes and fences
    private static final int PHASES = 6;

    public static void buildAll(ServerLevel pOverworld, int pDone, int pSteps) {
        Data data = Data.get(pOverworld);
        for (int i = 0; i < PLACES.length; i++) {
            Place place = PLACES[i];
            if (data.built.contains(place.name())) continue;
            LoadingStatus.begin("loading.horrormod." + place.name(), pDone + i, pSteps);
            build(pOverworld, place, spot(pOverworld, data, i));
            data.built.add(place.name());
            data.setDirty();
        }
    }

    // Where the named one is (its spot chosen now if it hasn't been), or null if there's no such place.
    public static BlockPos where(ServerLevel pOverworld, String pName) {
        for (int i = 0; i < PLACES.length; i++) {
            if (PLACES[i].name().equals(pName)) {
                BlockPos at = spot(pOverworld, Data.get(pOverworld), i);
                return at.offset(PLACES[i].span() / 2, 0, PLACES[i].span() / 2);
            }
        }
        return null;
    }

    private static BlockPos spot(ServerLevel pLevel, Data pData, int pIndex) {
        Place place = PLACES[pIndex];
        BlockPos at = pData.spots.get(place.name());
        if (at == null) {
            java.util.List<BlockPos> taken = new java.util.ArrayList<>(pData.spots.values());
            net.minecraft.world.level.levelgen.structure.BoundingBox house = net.ridez.horror.worldgen.house.HouseData.get(pLevel.getServer()).box();
            if (house != null) taken.add(house.getCenter().atY(0));
            at = findSpot(pLevel, place, pIndex, taken);
            pData.spots.put(place.name(), at);
            pData.setDirty();
        }
        return at;
    }

    // No mobs spawn by themselves in King's brother's cave (he's the only one there).
    @SubscribeEvent
    public static void onSpawnCheck(net.minecraftforge.event.entity.living.MobSpawnEvent.SpawnPlacementCheck event) {
        net.minecraft.world.entity.MobSpawnType type = event.getSpawnType();
        if (type == net.minecraft.world.entity.MobSpawnType.SPAWN_EGG || type == net.minecraft.world.entity.MobSpawnType.COMMAND
                || type == net.minecraft.world.entity.MobSpawnType.SPAWNER || type == net.minecraft.world.entity.MobSpawnType.STRUCTURE
                || !(event.getLevel().getLevel() instanceof ServerLevel level) || level.dimension() != net.minecraft.world.level.Level.OVERWORLD) {
            return;
        }
        int[] b = Data.get(level).boxes.get("kings_brother_cave");
        BlockPos p = event.getPos();
        if (b != null && p.getX() >= b[0] && p.getX() <= b[3] && p.getY() >= b[1] && p.getY() <= b[4] && p.getZ() >= b[2] && p.getZ() <= b[5]) {
            event.setResult(net.minecraftforge.eventbus.api.Event.Result.DENY);
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 40 != 0 || server.getPlayerList().getPlayerCount() == 0) {
            return;
        }
        ServerLevel level = server.overworld();
        Data data = Data.get(level);
        for (int i = 0; i < PLACES.length; i++) {
            Place place = PLACES[i];
            if (data.built.contains(place.name())) continue;
            BlockPos at = spot(level, data, i);
            BlockPos middle = at.offset(place.span() / 2, 0, place.span() / 2);
            boolean near = level.players().stream().anyMatch(p -> p.blockPosition().atY(0).closerThan(middle.atY(0), BUILD_WITHIN));
            if (near) {
                build(level, place, at);
                data.built.add(place.name());
                data.setDirty();
            }
        }
    }

    // Where the structure goes: dry, level enough land, clear of the others, in the biomes it would rather have if
    // there are any in reach, searched for in rings.
    private static BlockPos findSpot(ServerLevel pLevel, Place pPlace, int pIndex, java.util.Collection<BlockPos> pTaken) {
        ChunkGenerator generator = pLevel.getChunkSource().getGenerator();
        RandomState random = pLevel.getChunkSource().randomState();
        BlockPos spawn = pLevel.getSharedSpawnPos();
        double start = RandomSource.create(pLevel.getSeed() + 7919L * (pIndex + 1)).nextDouble() * Math.PI * 2;
        int span = pPlace.span();
        net.minecraft.tags.TagKey<net.minecraft.world.level.biome.Biome> biomes = pPlace.biomes() == null ? null
                : net.minecraft.tags.TagKey.create(Registries.BIOME, ResourceLocation.parse(pPlace.biomes()));
        BlockPos fallback = null;
        int[] tries = {0, (biomes == null ? 1 : 2) * 32 * ((pPlace.maxDistance() - pPlace.minDistance()) / 24 + 1)};
        for (int pass = biomes == null ? 1 : 0; pass < 2; pass++) {
            for (int r = pPlace.minDistance(); r <= pPlace.maxDistance(); r += 24) {
                for (int k = 0; k < 32; k++) {
                    LoadingStatus.count(0, PHASES, ++tries[0], tries[1]);
                    double angle = start + (k % 2 == 0 ? 1 : -1) * ((k + 1) / 2) * Math.PI / 16;
                    // (from the corner of a chunk, as the structure itself measures from)
                    int x0 = (spawn.getX() + (int) (Math.cos(angle) * r) - span / 2) & ~15, z0 = (spawn.getZ() + (int) (Math.sin(angle) * r) - span / 2) & ~15;
                    BlockPos here = new BlockPos(x0, 0, z0);
                    if (pTaken.stream().anyMatch(t -> t.closerThan(here, APART))) continue;
                    if (fallback == null) fallback = here;
                    if (pass == 0 && !generator.getBiomeSource().getNoiseBiome((x0 + span / 2) >> 2, 16, (z0 + span / 2) >> 2,
                            random.sampler()).is(biomes)) {
                        continue;
                    }
                    int[][] points;
                    if (pPlace.grid() > 1) {
                        int g = pPlace.grid();
                        points = new int[g * g][];
                        for (int i = 0; i < g * g; i++) points[i] = new int[]{(i / g) * span / g + span / (2 * g), (i % g) * span / g + span / (2 * g)};
                    } else {
                        points = new int[][]{{0, 0}, {span, 0}, {0, span}, {span, span}, {span / 2, span / 2}};
                    }
                    int dry = 0, min = Integer.MAX_VALUE, max = Integer.MIN_VALUE;
                    for (int[] p : points) {
                        int x = x0 + p[0], z = z0 + p[1];
                        int top = generator.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, pLevel, random);
                        int floor = generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, pLevel, random);
                        if (floor >= top && top > pLevel.getSeaLevel()) dry++;
                        min = Math.min(min, top);
                        max = Math.max(max, top);
                    }
                    boolean enoughDry = pPlace.grid() > 1 ? dry >= points.length - 3 : dry == points.length;
                    if (enoughDry && max - min <= pPlace.maxSlope()) return here;
                }
            }
        }
        return fallback != null ? fallback : spawn.offset(pPlace.minDistance(), 0, 0);
    }

    // Builds it in full, as /place structure does, and saves its start with its chunk so the game knows it's there.
    // (if the structure's own checks turn the spot down, the chunks round it are tried, nearest first)
    private static boolean build(ServerLevel pLevel, Place pPlace, BlockPos pAt) {
        Structure structure = pLevel.registryAccess().registryOrThrow(Registries.STRUCTURE).get(pPlace.key());
        if (structure == null) return false;
        ChunkGenerator generator = pLevel.getChunkSource().getGenerator();
        ChunkPos origin = null;
        StructureStart start = StructureStart.INVALID_START;
        ChunkPos near = new ChunkPos(pAt);
        int tried = 0;
        search:
        for (int ring = 0; ring <= 8; ring++) {
            for (int dx = -ring; dx <= ring; dx++) {
                for (int dz = -ring; dz <= ring; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != ring) continue;
                    LoadingStatus.count(1, PHASES, ++tried, 289);
                    origin = new ChunkPos(near.x + dx, near.z + dz);
                    start = structure.generate(pLevel.registryAccess(), generator, generator.getBiomeSource(),
                            pLevel.getChunkSource().randomState(), pLevel.getStructureManager(), pLevel.getSeed(), origin, 0, pLevel, biome -> true);
                    if (start.isValid()) break search;
                }
            }
        }
        if (!start.isValid()) {
            com.mojang.logging.LogUtils.getLogger().warn("Couldn't build {} near {}", pPlace.name(), pAt);
            return false;
        }
        final ChunkPos startChunk = origin;
        final StructureStart found = start;
        BoundingBox box = found.getBoundingBox();
        clearTrees(pLevel, box);
        Data data = Data.get(pLevel);
        data.boxes.put(pPlace.name(), new int[]{box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ()});
        data.setDirty();
        ChunkPos from = new ChunkPos(SectionPos.blockToSectionCoord(box.minX()), SectionPos.blockToSectionCoord(box.minZ()));
        ChunkPos to = new ChunkPos(SectionPos.blockToSectionCoord(box.maxX()), SectionPos.blockToSectionCoord(box.maxZ()));
        int chunks = (to.x - from.x + 1) * (to.z - from.z + 1);
        int[] placed = {0};
        ChunkPos.rangeClosed(from, to).forEach(c -> {
            LoadingStatus.count(4, PHASES, ++placed[0], chunks);
            ChunkAccess chunk = pLevel.getChunk(c.x, c.z);
            found.placeInChunk(pLevel, pLevel.structureManager(), generator, pLevel.getRandom(),
                    new BoundingBox(c.getMinBlockX(), pLevel.getMinBuildHeight(), c.getMinBlockZ(), c.getMaxBlockX(), pLevel.getMaxBuildHeight(), c.getMaxBlockZ()), c);
            chunk.addReferenceForStructure(structure, startChunk.toLong());
            if (c.equals(startChunk)) chunk.setStartForStructure(structure, found);
            chunk.setUnsaved(true);
        });
        PoiTidy.sweep(pLevel, net.minecraft.world.phys.AABB.of(box).inflate(4.0));   // (no animals or litter left in it)
        // panes, fences and walls joined up with what's round them, as worldgen does
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int x = box.minX(); x <= box.maxX(); x++) {
            LoadingStatus.count(5, PHASES, x - box.minX() + 1, box.getXSpan());
            for (int y = box.minY(); y <= box.maxY(); y++) {
                for (int z = box.minZ(); z <= box.maxZ(); z++) {
                    BlockState s = pLevel.getBlockState(at.set(x, y, z));
                    if (s.isAir()) continue;
                    BlockState shaped = Block.updateFromNeighbourShapes(s, pLevel, at);
                    if (shaped != s) pLevel.setBlock(at, shaped, 2 | 16);
                }
            }
        }
        return true;
    }

    // Clears the trees from the ground it's built on (and a margin round it), so none are left cut through or floating.
    private static void clearTrees(ServerLevel pLevel, BoundingBox pBox) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        int margin = 6;
        int cx0 = (pBox.minX() - margin) >> 4, cx1 = (pBox.maxX() + margin) >> 4, cz0 = (pBox.minZ() - margin) >> 4, cz1 = (pBox.maxZ() + margin) >> 4;
        int ground = (cx1 - cx0 + 1) * (cz1 - cz0 + 1), loaded = 0;
        for (int cx = cx0; cx <= cx1; cx++) {
            for (int cz = cz0; cz <= cz1; cz++) {
                LoadingStatus.count(2, PHASES, ++loaded, ground);
                pLevel.getChunk(cx, cz);
            }
        }
        for (int x = pBox.minX() - margin; x <= pBox.maxX() + margin; x++) {
            LoadingStatus.count(3, PHASES, x - pBox.minX() + margin + 1, pBox.getXSpan() + 2 * margin);
            for (int z = pBox.minZ() - margin; z <= pBox.maxZ() + margin; z++) {
                for (int y = pLevel.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z); y > pLevel.getMinBuildHeight(); y--) {
                    BlockState s = pLevel.getBlockState(at.set(x, y, z));
                    boolean tree = s.is(net.minecraft.tags.BlockTags.LOGS) || s.is(net.minecraft.tags.BlockTags.LEAVES)
                            || s.is(net.minecraft.world.level.block.Blocks.VINE) || s.is(net.minecraft.world.level.block.Blocks.MOSS_CARPET);
                    if (tree) {
                        pLevel.setBlock(at, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2 | 16);
                    } else if (!s.isAir() && !s.canBeReplaced()) {
                        break;                                          // (the ground)
                    }
                }
            }
        }
    }

    // Where each was put, and which have been built (kept with the Overworld).
    private static final class Data extends SavedData {
        final Map<String, BlockPos> spots = new HashMap<>();
        final Set<String> built = new HashSet<>();
        final Map<String, int[]> boxes = new HashMap<>();

        static Data get(ServerLevel pOverworld) {
            return pOverworld.getDataStorage().computeIfAbsent(new SavedData.Factory<>(Data::new, Data::load, null), "horrormod_one_off_places");
        }

        static Data load(CompoundTag pTag, HolderLookup.Provider pRegistries) {
            Data data = new Data();
            CompoundTag spots = pTag.getCompound("Spots");
            for (String name : spots.getAllKeys()) data.spots.put(name, BlockPos.of(spots.getLong(name)));
            CompoundTag built = pTag.getCompound("Built");
            data.built.addAll(built.getAllKeys());
            CompoundTag boxes = pTag.getCompound("Boxes");
            for (String name : boxes.getAllKeys()) data.boxes.put(name, boxes.getIntArray(name));
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag pTag, HolderLookup.Provider pRegistries) {
            CompoundTag spots = new CompoundTag();
            this.spots.forEach((name, at) -> spots.putLong(name, at.asLong()));
            pTag.put("Spots", spots);
            CompoundTag built = new CompoundTag();
            this.built.forEach(name -> built.putBoolean(name, true));
            pTag.put("Built", built);
            CompoundTag boxes = new CompoundTag();
            this.boxes.forEach(boxes::putIntArray);
            pTag.put("Boxes", boxes);
            return pTag;
        }
    }
}
