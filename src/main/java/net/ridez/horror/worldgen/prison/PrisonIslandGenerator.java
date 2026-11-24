package net.ridez.horror.worldgen.prison;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;
import net.ridez.horror.block.ModBlocks;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;

// The Torture dimension's world (dimension/torture.json): a sea with one island in the middle, and on the island the
// prison. Everything is worked out column by column as each chunk is made:
// - The sea: open water to the horizon over a sandy bed (it carries on forever; the world border stops swimmers, see
//   TortureDimension).
// - The island: the same in every world (groundTop). A crater: a ring of mountains round a flat basin (GROUND) that
//   holds the prison and its fence, building up from foothills to separate peaks (lower at the front, by the gorge,
//   up to ~125 over the basin at the back), layered rock with moss, clay and terracotta, snow on the peaks, grottoes
//   (lush caves with lakes) cut into its inner face, trees, flowers; cut down on the south side to a narrow gorge that runs down to a fjord,
//   where the pier is.
// - The fence round the prison: iron bars between stone posts with wire along the top, FENCE_HEIGHT high, guard towers
//   at its corners and along its sides, and one way in, on the south side, under the gatehouse.
// - The prison and the gatehouse: PrisonModel, built once from the world's seed and copied in here.
public class PrisonIslandGenerator extends ChunkGenerator {
    public static final MapCodec<PrisonIslandGenerator> CODEC = RecordCodecBuilder.mapCodec(instance -> instance
            .group(BiomeSource.CODEC.fieldOf("biome_source").forGetter(generator -> generator.biomeSource))
            .apply(instance, PrisonIslandGenerator::new));

    public static final int SEA_LEVEL = 63;                         // water up to SEA_LEVEL - 1
    public static final int GROUND = 72;                            // the island's flat top
    public static final int FLOOR = GROUND + 1;                     // the prison's lowest floor
    public static final int FENCE = 92;                             // the fence's square, -FENCE..FENCE
    public static final int FORECOURT_HALF = 30, FORECOURT_Z = 110; // the bulge in the south side, round the gate
    public static final int GATE_HALF = 3;
    public static final int FENCE_HEIGHT = 8;
    public static final int PIER_HALF = 2, PIER_END = 205;          // the pier runs south from the bay's shore to PIER_END
    // The island: a ring of mountains round a flat basin (a caldera), cut down to a gorge on the south side
    private static final double BASIN = 116;                        // the basin's flat floor reaches this far (squircle)
    private static final double CREST = 205;                        // how far out the ring's crest runs (it wanders)
    private static final double OUTER = 85;                         // and how far beyond it the mountain's foot reaches
    private static final double FRONT_HEIGHT = 40, BACK_HEIGHT = 95;    // the crest's height over the basin: lower at
                                                                    // the front, building up to the back
    private static final double ENTRANCE_HEIGHT = 24;               // the low green hills either side of the gorge
    private static final int SNOW_LINE = 172;
    private static final double PASS_HALF = 11, PASS_SIDES = 32;    // the gorge: flat this wide, its walls rising over this
    private static final int PASS_FROM = 118;                       // where the pass starts going down to the bay
    private static final int HEIGHT = 256;
    private static final SimplexNoise NOISE = new SimplexNoise(new LegacyRandomSource(4_1934L));

    public PrisonIslandGenerator(BiomeSource pBiomeSource) {
        super(pBiomeSource);
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    // ---------------------------------------------------------------- the island
    // How far out from the middle a column is, measured as a squircle (so the basin's floor fills the fence's corners).
    private static double reach(int pX, int pZ) {
        double ax = Math.abs(pX), az = Math.abs(pZ);
        return Math.pow(ax * ax * ax * ax + az * az * az * az, 0.25) * 0.55 + Math.sqrt(ax * ax + az * az) * 0.45;
    }

    private static double smooth(double pT) {
        double t = Mth.clamp(pT, 0, 1);
        return t * t * (3 - 2 * t);
    }

    // The ground's top y (land or sea bed) in a column: the same in every world.
    // The mountain: one great ring round the basin, closed all the way round (its crest never comes down low enough
    // to walk through; the only way out is the gorge). From the basin's edge its inner face rises out of gentle
    // foothills, steepening to the crest (which wanders in and out, CREST on average), and falls away beyond it over
    // OUTER to the sea. The crest builds up round the ring, lowest at the front and highest at the back, with a few
    // broad summits rising out of it (SUMMITS), and comes down to low green hills either side of the gorge. The gorge:
    // on the south side the ring is cut down to the basin's floor, PASS_HALF wide, its walls rising over PASS_SIDES;
    // from PASS_FROM it slopes gently down to a fjord, where the pier runs out.
    // (summits on the crest: angle round from the back in degrees, extra height, how wide in degrees)
    private static final double[][] SUMMITS = {{0, 32, 30}, {-60, 24, 24}, {58, 28, 26}, {-112, 14, 22}, {110, 16, 24}};

    private static double crestHeight(int pX, int pZ, double pAngle) {
        double back = (1 + Math.cos(Math.toRadians(pAngle))) / 2;                // 1 at the back, 0 at the front
        double height = FRONT_HEIGHT + (BACK_HEIGHT - FRONT_HEIGHT) * smooth(back * 1.15);
        for (double[] summit : SUMMITS) {
            double off = Math.abs(Mth.wrapDegrees(pAngle - summit[0])) / summit[2];
            height += summit[1] * Math.exp(-off * off);
        }
        height += 7 * NOISE.getValue(pX / 110.0, pZ / 110.0);
        double fromFront = Math.abs(Mth.wrapDegrees(pAngle - 180));             // (down to the hills by the gorge)
        return ENTRANCE_HEIGHT + (height - ENTRANCE_HEIGHT) * smooth((fromFront - 6) / 42);
    }

    private static int rawTop(int pX, int pZ) {
        double d = reach(pX, pZ);
        double length = Math.sqrt((double) pX * pX + (double) pZ * pZ);
        double angle = length < 1 ? 0 : Math.toDegrees(Math.atan2(pX, -pZ));
        double crest = CREST + 12 * NOISE.getValue(pX / 150.0 + 5, pZ / 150.0);
        double foot = crest + OUTER + 10 * NOISE.getValue(pX / 60.0 - 40, pZ / 60.0);
        double height = crestHeight(pX, pZ, angle);
        double rise;
        if (d <= BASIN) {
            rise = 0;
        } else if (d <= crest) {
            rise = Math.pow((d - BASIN) / (crest - BASIN), 1.45);                // foothills, steepening to the crest
        } else {
            double v = Math.min(1, (d - crest) / (foot - crest));
            rise = 1 - Math.pow(v, 0.85) * (3 - 2 * Math.pow(v, 0.85)) * 0.98;   // the outer fall
        }
        double base = GROUND - (GROUND - (SEA_LEVEL - 10)) * smooth((d - foot + 30) / 40);
        double mountain = base + height * rise;
        double above = Math.max(0, height * rise);
        mountain += Math.min(1, above / 30) * (3 * NOISE.getValue(pX / 22.0, pZ / 22.0) + NOISE.getValue(pX / 7.0, pZ / 7.0));
        // the gorge to the south
        if (pZ > 0) {
            double valley = pZ <= PASS_FROM ? GROUND : GROUND - (pZ - PASS_FROM) / 5.0;   // (the sea at ~PASS_FROM + 50)
            double w = smooth((Math.abs(pX) - PASS_HALF) / PASS_SIDES) * smooth(pZ / 60.0) + (1 - smooth(pZ / 60.0));
            if (d > BASIN) {
                mountain = Math.min(mountain, valley + (mountain - valley) * Mth.clamp(w, 0, 1));
            }
        }
        return Mth.clamp((int) Math.round(mountain), 30, HEIGHT - 8);
    }

    // The ground: the mountain as it is (the grottoes are dug into it below the surface, see carveGrottoes).
    public static int groundTop(int pX, int pZ) {
        return rawTop(pX, pZ);
    }

    // ---------------------------------------------------------------- the grottoes
    // Grottoes set into the mountain's inner face, each a lush hollow with a lake: cut into the face, a wide opening
    // (at its front edge a level mossy shelf at the height of the slope there, so it can be walked into), roofed by a
    // rock arch from wall to wall (high in the middle, down to the walls at the sides; standing over the opening at the
    // front), and a lake with a mossy shore round it. They're at different heights up the face. Moss on the floor (moss carpet, azaleas, big dripleaf by the water), moss on
    // the walls and ceiling, glow berries hanging on their vines (the cave's light), spore blossoms, hanging roots;
    // the lake's bed clay and gravel. The mountain above stays as it is.
    private record Grotto(int x, int z, double inX, double inZ, int floor) {
        static final int INSIDE = 6, CHAMBER_LONG = 13, CHAMBER_WIDE = 11, DOME = 11;
    }

    private static volatile List<Grotto> GROTTOES;

    private static List<Grotto> grottoes() {
        List<Grotto> made = GROTTOES;
        if (made != null) {
            return made;
        }
        List<Grotto> list = new java.util.ArrayList<>();
        // (angle round from the back; how high above the basin the cave's floor is)
        double[][] spots = {{0, 14}, {-32, 7}, {30, 21}, {-88, 17}, {90, 10}};
        for (double[] spot : spots) {
            double a = Math.toRadians(spot[0]), ux = Math.sin(a), uz = -Math.cos(a);   // (into the mountain: outward)
            // the mouth: going out from the basin, where the face reaches that height, with mountain enough behind it
            for (double r = BASIN + 4; r < CREST; r += 1) {
                int x = (int) Math.round(ux * r), z = (int) Math.round(uz * r);
                int at = rawTop(x, z);
                double back = r + Grotto.INSIDE + Grotto.CHAMBER_LONG * 0.5;
                int over = rawTop((int) Math.round(ux * back), (int) Math.round(uz * back));
                if (at >= GROUND + spot[1] && (over - at >= Grotto.DOME + 4 || at >= GROUND + spot[1] + 6)) {
                    list.add(new Grotto(x, z, ux, uz, at));
                    break;
                }
            }
        }
        GROTTOES = List.copyOf(list);
        return GROTTOES;
    }

    // Where a column is in a grotto: its floor, the lake's level (or -1), the ceiling, and whether it's in the front
    // half (towards the basin); null when it isn't.
    private static int[] grottoAt(Grotto pG, int pX, int pZ) {
        double dx = pX - pG.x, dz = pZ - pG.z;
        double along = dx * pG.inX + dz * pG.inZ, side = -dx * pG.inZ + dz * pG.inX;
        int lake = pG.floor - 1;
        double cx = (along - Grotto.INSIDE) / Grotto.CHAMBER_LONG, cy = side / Grotto.CHAMBER_WIDE;
        double q = cx * cx + cy * cy;
        if (q >= 1) {
            return null;
        }
        double ripple = 0.08 * NOISE.getValue(pX / 4.0, pZ / 4.0 + 77);
        boolean water = q + ripple < 0.5 && cx > -0.35;                     // (the lake lies back from the opening)
        // the floor: the lake's bed; a shore round it; at the front a level shelf holding the lake in, then (further
        // out, -1) the slope itself as it is
        int floor = water ? lake - 1 - (int) Math.round(3 * (1 - q / 0.5))
                : cx <= -0.6 ? -1 : cx <= -0.35 ? pG.floor : lake + (int) Math.round(Mth.clamp((q - 0.5) / 0.5, 0, 1) * 2);
        // the roof: an arch from wall to wall (its underside ARCH_RISE above the floor at the middle, down to the walls
        // at the sides), from the front shelf back to the back wall; nothing over the slope in front
        double halfWidth = Grotto.CHAMBER_WIDE * Math.sqrt(Math.max(0.01, 1 - cx * cx)), t = Mth.clamp(side / halfWidth, -1, 1);
        int under = pG.floor + 3 + (int) Math.round(ARCH_RISE * Math.sqrt(1 - t * t));
        return new int[] {floor, water ? lake : -1, Math.max(under, Math.max(floor, pG.floor) + 3), cx > -0.6 ? 1 : 0};
    }

    private static final int ARCH_RISE = 9, ARCH_THICK = 3;

    private static boolean inGrotto(int pX, int pZ) {
        for (Grotto g : grottoes()) {
            if (grottoAt(g, pX, pZ) != null) {
                return true;
            }
        }
        return false;
    }

    private static void carveGrottoes(BlockState[] pColumn, int pX, int pZ) {
        for (Grotto g : grottoes()) {
            int[] spot = grottoAt(g, pX, pZ);
            if (spot == null) {
                continue;
            }
            int lake = spot[1], top = groundTop(pX, pZ), floor = spot[0] < 0 ? top : spot[0];
            // under the arch: hollow up to its underside, the arch's rock above (built up where the slope in front is
            // lower than the arch, so it stands over the opening); in front of it, open over the slope
            // (only where the mountain itself comes up to the arch, give or take a couple of blocks, so its edge follows
            // the face instead of standing out over the slope)
            boolean roofed = spot[3] == 1 && top >= spot[2] - 1 - hash(pX, 7, pZ) % 2;
            boolean open = !roofed;
            int ceiling = roofed ? spot[2] - 1 : top + 3;
            if (roofed) {
                for (int y = spot[2]; y <= spot[2] + ARCH_THICK; y++) {
                    if (pColumn[y] == null || y > top) {
                        pColumn[y] = y == spot[2] + ARCH_THICK ? Blocks.MOSS_BLOCK.defaultBlockState() : rock(pX, y, pZ);
                    }
                }
            }
            int h = hash(pX, floor, pZ);
            for (int y = floor + 1; y <= ceiling; y++) {
                pColumn[y] = y <= lake ? Blocks.WATER.defaultBlockState() : null;
            }
            for (int y = Math.min(floor, top); y <= floor; y++) {
                pColumn[y] = Blocks.STONE.defaultBlockState();               // (the ledge in front, levelled out)
            }
            // the floor: the lake's bed, or moss with what grows on it
            if (lake > 0) {
                pColumn[floor] = h % 3 == 0 ? Blocks.GRAVEL.defaultBlockState() : Blocks.CLAY.defaultBlockState();
            } else {
                pColumn[floor] = h % 7 == 0 ? Blocks.CLAY.defaultBlockState() : Blocks.MOSS_BLOCK.defaultBlockState();
                if (floor + 1 < ceiling) {
                    int k = h % 100;
                    pColumn[floor + 1] = k < 30 ? Blocks.MOSS_CARPET.defaultBlockState()
                            : k < 34 ? Blocks.AZALEA.defaultBlockState() : k < 37 ? Blocks.FLOWERING_AZALEA.defaultBlockState()
                            : k < 41 && nearLake(g, pX, pZ) ? Blocks.BIG_DRIPLEAF.defaultBlockState() : null;
                }
            }
            if (open) {
                continue;
            }
            // the ceiling: moss and rooted dirt, glow berries hanging, spore blossoms, hanging roots
            int c = hash(pX, ceiling, pZ) % 100;
            pColumn[ceiling + 1] = c < 18 ? Blocks.ROOTED_DIRT.defaultBlockState() : Blocks.MOSS_BLOCK.defaultBlockState();
            if (c < 18 && ceiling > floor + 2) {
                pColumn[ceiling] = Blocks.HANGING_ROOTS.defaultBlockState();
            } else if (c >= 18 && c < 21) {
                pColumn[ceiling] = Blocks.SPORE_BLOSSOM.defaultBlockState();
            } else if (c >= 21 && c < 40) {
                int length = 1 + hash(pZ, ceiling, pX) % Math.max(1, Math.min(5, ceiling - Math.max(floor, lake) - 2));
                for (int i = 0; i < length; i++) {
                    int y = ceiling - i;
                    boolean end = i == length - 1;
                    pColumn[y] = end ? Blocks.CAVE_VINES.defaultBlockState().setValue(net.minecraft.world.level.block.CaveVines.BERRIES, h % 2 == 0)
                            : Blocks.CAVE_VINES_PLANT.defaultBlockState().setValue(net.minecraft.world.level.block.CaveVines.BERRIES, (h + i) % 3 == 0);
                }
            }
        }
    }

    // The walls round a grotto: mossy (a column next to the cave, within the cave's height).
    private static void mossWalls(BlockState[] pColumn, int pX, int pZ) {
        for (Grotto g : grottoes()) {
            if (grottoAt(g, pX, pZ) != null) continue;
            int[] near = null;
            for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int[] n = grottoAt(g, pX + d[0], pZ + d[1]);
                if (n != null) near = n;
            }
            if (near == null || near[0] < 0) continue;
            for (int y = near[0]; y <= near[2] + 1 && y < pColumn.length; y++) {
                if (pColumn[y] != null && pColumn[y].is(Blocks.STONE) || pColumn[y] != null && pColumn[y].is(Blocks.ANDESITE) || pColumn[y] != null && pColumn[y].is(Blocks.TUFF)) {
                    if (hash(pX, y, pZ) % 3 != 0) pColumn[y] = Blocks.MOSS_BLOCK.defaultBlockState();
                }
            }
        }
    }

    private static boolean nearLake(Grotto pG, int pX, int pZ) {
        for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            int[] n = grottoAt(pG, pX + d[0], pZ + d[1]);
            if (n != null && n[1] > 0) return true;
        }
        return false;
    }

    private static int hash(int pX, int pY, int pZ) {
        int h = pX * 374761393 + pY * 668265263 + pZ * 2147483647;
        h = (h ^ (h >>> 13)) * 1274126177;
        return (h ^ (h >>> 16)) & 0x7FFFFFFF;
    }


    // The mountains' rock, block by block: layered stone, andesite and tuff with thin pale calcite bands, threaded with
    // moss veins, patches of clay low down, bands of green terracotta.
    private static BlockState rock(int pX, int pY, int pZ) {
        if (Math.abs(NOISE.getValue(pX / 16.0, pY / 16.0, pZ / 16.0 + 200)) < 0.045 && pY < 175) {
            return Blocks.MOSS_BLOCK.defaultBlockState();
        }
        if (pY < 130 && NOISE.getValue(pX / 10.0, pY / 10.0 + 80, pZ / 10.0) > 0.7) {
            return Blocks.CLAY.defaultBlockState();
        }
        if (NOISE.getValue(pX / 30.0, pY / 9.0 + 30, pZ / 30.0) > 0.6) {
            return Blocks.GREEN_TERRACOTTA.defaultBlockState();
        }
        double strata = NOISE.getValue(pX / 45.0, pY / 6.0, pZ / 45.0);
        return strata > 0.45 ? Blocks.ANDESITE.defaultBlockState() : strata < -0.45 ? Blocks.TUFF.defaultBlockState()
                : strata > 0.22 && strata < 0.28 ? Blocks.CALCITE.defaultBlockState() : Blocks.STONE.defaultBlockState();
    }


    private static boolean nearEntrance(int pX, int pZ) {
        return pZ > 60 && Math.abs(pX) < 110;
    }

    private static final BlockState[] FLOWERS = {
            Blocks.POPPY.defaultBlockState(), Blocks.DANDELION.defaultBlockState(), Blocks.CORNFLOWER.defaultBlockState(),
            Blocks.OXEYE_DAISY.defaultBlockState(), Blocks.AZURE_BLUET.defaultBlockState(), Blocks.ALLIUM.defaultBlockState()};

    private static boolean onPier(int pX, int pZ) {
        return Math.abs(pX) <= PIER_HALF && pZ > FORECOURT_Z && pZ <= PIER_END;
    }

    private static boolean onPath(int pX, int pZ) {
        return Math.abs(pX) <= 2 && pZ > PrisonModel.FRONT_END && pZ <= FORECOURT_Z + 4;
    }

    private void island(BlockState[] pColumn, int pX, int pZ) {
        int top = groundTop(pX, pZ);
        double patch = NOISE.getValue(pX / 9.0, pZ / 9.0 + 100);
        int slope = Math.max(Math.abs(groundTop(pX + 2, pZ) - groundTop(pX - 2, pZ)), Math.abs(groundTop(pX, pZ + 2) - groundTop(pX, pZ - 2)));
        pColumn[0] = Blocks.BEDROCK.defaultBlockState();
        int exposed = top - Math.max(6, slope + 3);                         // (below this nothing shows: plain stone)
        for (int y = 1; y <= top; y++) {
            pColumn[y] = y > exposed && top > GROUND + 2 ? rock(pX, y, pZ) : Blocks.STONE.defaultBlockState();
        }
        if (top < SEA_LEVEL - 1) {
            BlockState bed = patch > 0.3 ? Blocks.GRAVEL.defaultBlockState() : Blocks.SAND.defaultBlockState();
            for (int y = Math.max(1, top - 2); y <= top; y++) {
                pColumn[y] = bed;
            }
            for (int y = top + 1; y < SEA_LEVEL; y++) {
                pColumn[y] = Blocks.WATER.defaultBlockState();
            }
        } else if (top <= SEA_LEVEL + 1) {
            BlockState shore = patch > 0 ? Blocks.GRAVEL.defaultBlockState() : Blocks.SAND.defaultBlockState();
            pColumn[top] = shore;
            pColumn[top - 1] = shore;
        } else if (top >= SNOW_LINE + 6 * patch && (slope < 9 || (top > SNOW_LINE + 20 && slope < 13))) {
            // the snowfields high up: snow lies on all but the steepest faces and ridge edges, which stay bare rock
            pColumn[top] = Blocks.SNOW_BLOCK.defaultBlockState();
            if (slope < 8) pColumn[top - 1] = Blocks.SNOW_BLOCK.defaultBlockState();
        } else if ((nearEntrance(pX, pZ) ? slope >= 12 : slope >= 8 || (slope >= 6 && patch > 0.2)) || top > 150 || (top > 135 && patch > 0.25)) {
            // the cliffs and the high, bare ground: the layered rock (rock), mossy where it's gentler
            if (slope < 6 && patch < -0.35) pColumn[top] = Blocks.MOSS_BLOCK.defaultBlockState();
            if (top >= SNOW_LINE - 12 && slope < 7) {
                pColumn[top + 1] = Blocks.SNOW.defaultBlockState().setValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS,
                        1 + (int) Mth.clamp((top - SNOW_LINE + 12) / 4.0, 0, 3));
            }
        } else {
            pColumn[top] = patch > 0.45 && top > GROUND ? Blocks.COARSE_DIRT.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState();
            pColumn[top - 1] = Blocks.DIRT.defaultBlockState();
            pColumn[top - 2] = Blocks.DIRT.defaultBlockState();
        }
        // out on the mountains: boulders, low scrub, tufts of grass
        if (top > SEA_LEVEL + 1 && reach(pX, pZ) > BASIN + 3 && !onPath(pX, pZ) && !onDeck(pX, pZ) && Math.abs(pX) > PASS_HALF - 6 | pZ < 0) {
            double rock = NOISE.getValue(pX / 4.0, pZ / 4.0 + 300), scrub = NOISE.getValue(pX / 6.0 + 500, pZ / 6.0);
            int h = (pX * 73856093 ^ pZ * 19349663) & 0xFF;
            if (rock > 0.74 && top < SNOW_LINE - 12) {
                BlockState boulder = h % 3 == 0 ? Blocks.TUFF.defaultBlockState() : h % 3 == 1 ? Blocks.ANDESITE.defaultBlockState() : Blocks.STONE.defaultBlockState();
                pColumn[top + 1] = boulder;
                if (rock > 0.85) pColumn[top + 2] = boulder;
            } else if (scrub > 0.58 && top < 145 && pColumn[top].is(Blocks.GRASS_BLOCK) && pColumn[top + 1] == null) {
                BlockState leaves = (h % 4 == 0 ? Blocks.AZALEA_LEAVES : Blocks.OAK_LEAVES).defaultBlockState()
                        .setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true);
                pColumn[top + 1] = leaves;
                if (scrub > 0.72) pColumn[top + 2] = leaves;
            } else if (h < 40 && pColumn[top].is(Blocks.GRASS_BLOCK) && pColumn[top + 1] == null) {
                pColumn[top + 1] = Blocks.SHORT_GRASS.defaultBlockState();
            } else if (h < 44 && pColumn[top].is(Blocks.GRASS_BLOCK) && pColumn[top + 1] == null) {
                pColumn[top + 1] = FLOWERS[(pX * 31 + pZ * 17 & 0x7FFFFFFF) % FLOWERS.length];   // a flower here and there
            }
        }
        if (onPath(pX, pZ) && top >= SEA_LEVEL) {
            pColumn[top] = Math.abs(pX) == 2 ? Blocks.POLISHED_ANDESITE.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState();
        }
        if (onDeck(pX, pZ) || onPier(pX, pZ)) {
            pier(pColumn, pX, pZ, top);
        }
        exitPortal(pColumn, pX, pZ, top);
        carveGrottoes(pColumn, pX, pZ);
        MountainCaves.carve(pColumn, pX, pZ, top);
        mossWalls(pColumn, pX, pZ);
    }

    // The pier. On the land, a stone path down to the water. Over the water: a plank deck DECK_HALF out either side
    // of the middle, trimmed with stripped logs, railed with fences, a log post with a lantern every POST blocks;
    // under it, log pilings down to the sea bed, beams running along it and cross-beams at each post. Towards its end
    // it flares out smoothly into a wider head (HEAD_HALF either side, from HEAD_FROM out), its trim and railing
    // following round unbroken, with benches, mooring bollards, coiled chain and lamp posts; open at the far end, where
    // the portal lies on the water.
    private static final int DECK_HALF = 3, POST = 6, HEAD_HALF = 6, HEAD_FROM = PIER_END - 9, FLARE = 8;

    // How far the deck reaches either side of the middle: DECK_HALF, flaring out smoothly over FLARE blocks to the
    // head's HEAD_HALF.
    private static int deckHalf(int pZ) {
        double t = (pZ - (HEAD_FROM - FLARE)) / (double) FLARE;
        return DECK_HALF + (int) Math.round((HEAD_HALF - DECK_HALF) * smooth(t));
    }

    private static boolean onDeck(int pX, int pZ) {
        return Math.abs(pX) <= deckHalf(pZ) && pZ > FORECOURT_Z && pZ <= PIER_END;
    }

    // The deck's edge (where its trim and railing run): its sides, where it steps out as it flares, and its far end
    // (open in the middle, towards the portal).
    private static boolean deckEdge(int pX, int pZ) {
        int ax = Math.abs(pX), half = deckHalf(pZ);
        if (!onDeck(pX, pZ)) return false;
        int before = deckHalf(pZ - 1);
        return ax == half || (before < half && ax >= before) || pZ == PIER_END;   // (at a step out, the corner too)
    }

    private static boolean railAt(int pX, int pZ) {
        return deckEdge(pX, pZ) && !(pZ == PIER_END && Math.abs(pX) <= DECK_HALF) && groundTop(pX, pZ) < SEA_LEVEL;
    }

    private static void pier(BlockState[] pColumn, int pX, int pZ, int pTop) {
        int ax = Math.abs(pX), half = deckHalf(pZ);
        boolean head = pZ >= HEAD_FROM;
        if (pTop >= SEA_LEVEL) {
            if (ax <= PIER_HALF) {
                pColumn[pTop] = ax == PIER_HALF ? Blocks.POLISHED_ANDESITE.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState();
            }
            return;
        }
        int deck = SEA_LEVEL;
        boolean edge = deckEdge(pX, pZ), post = Math.floorMod(pZ, POST) == 0 && ax == half;
        boolean across = pZ == PIER_END || (deckHalf(pZ - 1) < half && ax >= deckHalf(pZ - 1) && ax < half);   // (running across)
        // the deck: planks banded with dark oak, trimmed along its whole edge with stripped logs
        BlockState planks = Math.floorMod(pZ, 4) == 0 ? Blocks.DARK_OAK_PLANKS.defaultBlockState() : Blocks.SPRUCE_PLANKS.defaultBlockState();
        pColumn[deck] = edge ? Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS,
                across ? Direction.Axis.X : Direction.Axis.Z) : planks;
        // underneath: pilings under the posts, the middle and round the head; beams along the edges; cross-beams
        boolean corner = pZ == PIER_END && ax == half;
        boolean piling = post || corner || (Math.floorMod(pZ, POST) == 0 && pX == 0) || (head && ax == half && Math.floorMod(pZ - HEAD_FROM, 3) == 0);
        if (piling) {
            for (int y = pTop + 1; y < deck; y++) pColumn[y] = Blocks.SPRUCE_LOG.defaultBlockState();
        } else if (ax == half - 1 || Math.floorMod(pZ, POST) == 0) {
            pColumn[deck - 1] = Blocks.SPRUCE_LOG.defaultBlockState().setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS,
                    Math.floorMod(pZ, POST) == 0 ? Direction.Axis.X : Direction.Axis.Z);
        }
        // the railing: fences all round the edge, joined to each other (round the flare too), a post with a lantern
        if (railAt(pX, pZ)) {
            if (post || corner) {
                pColumn[deck + 1] = Blocks.SPRUCE_LOG.defaultBlockState();
                pColumn[deck + 2] = Blocks.SPRUCE_FENCE.defaultBlockState();
                pColumn[deck + 3] = Blocks.LANTERN.defaultBlockState();
            } else {
                pColumn[deck + 1] = Blocks.SPRUCE_FENCE.defaultBlockState()
                        .setValue(net.minecraft.world.level.block.CrossCollisionBlock.NORTH, railAt(pX, pZ - 1))
                        .setValue(net.minecraft.world.level.block.CrossCollisionBlock.SOUTH, railAt(pX, pZ + 1))
                        .setValue(net.minecraft.world.level.block.CrossCollisionBlock.EAST, railAt(pX + 1, pZ))
                        .setValue(net.minecraft.world.level.block.CrossCollisionBlock.WEST, railAt(pX - 1, pZ));
            }
        }
        // on the head: benches facing in, mooring bollards with chain coiled by them
        if (head && !edge) {
            int dz = pZ - HEAD_FROM;
            if (ax == half - 1 && dz >= 3 && dz <= 5) {
                pColumn[deck + 1] = Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, pX > 0 ? Direction.EAST : Direction.WEST);
            } else if (ax == half - 1 && (dz == 1 || dz == 8)) {
                pColumn[deck + 1] = Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState();       // a bollard
            } else if (ax == half - 2 && dz == 8) {
                pColumn[deck + 1] = Blocks.CHAIN.defaultBlockState().setValue(net.minecraft.world.level.block.ChainBlock.AXIS, Direction.Axis.X);
            }
        }
    }

    // The way out: a round portal lying flat on the water just past the end of the pier, in a quartz ring flush with the
    // water (chiseled at its four points): step off the pier's end onto the ring, then into the portal.
    public static final int EXIT_Z = PIER_END + 5, EXIT_Y = SEA_LEVEL - 1;
    private static final double EXIT_RADIUS = 3.6, EXIT_RING = 4.7;

    private static void exitPortal(BlockState[] pColumn, int pX, int pZ, int pTop) {
        double r = Math.sqrt(pX * pX + (pZ - EXIT_Z) * (pZ - EXIT_Z));
        if (r > EXIT_RING) {
            return;
        }
        if (r <= EXIT_RADIUS) {
            pColumn[EXIT_Y] = ModBlocks.prison_exit.get().defaultBlockState();
        } else {
            boolean mark = pX == 0 || pZ == EXIT_Z;
            pColumn[EXIT_Y] = mark ? Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState() : Blocks.SMOOTH_QUARTZ.defaultBlockState();
        }
    }

    // ---------------------------------------------------------------- the fence
    // Which way the fence runs through a column: 'x' (along x), 'z', 'c' (a corner) or 0 (no fence).
    private static char fenceAt(int pX, int pZ) {
        int ax = Math.abs(pX);
        boolean north = pZ == -FENCE && ax <= FENCE;
        boolean side = ax == FENCE && pZ >= -FENCE && pZ <= FENCE;
        boolean south = pZ == FENCE && ax >= FORECOURT_HALF && ax <= FENCE;
        boolean bulgeSide = ax == FORECOURT_HALF && pZ >= FENCE && pZ <= FORECOURT_Z;
        boolean bulgeFront = pZ == FORECOURT_Z && ax <= FORECOURT_HALF && ax > GATE_HALF;
        boolean alongX = north || south || bulgeFront, alongZ = side || bulgeSide;
        return alongX && alongZ ? 'c' : alongX ? 'x' : alongZ ? 'z' : 0;
    }

    // The guard towers: each corner, halfway along each side, the forecourt's corners, and the gatehouse's two.
    private static final int[][] TOWERS = {
            {-FENCE, -FENCE}, {FENCE, -FENCE}, {-FENCE, FENCE}, {FENCE, FENCE}, {0, -FENCE}, {-FENCE, 0}, {FENCE, 0},
            {-FORECOURT_HALF, FORECOURT_Z}, {FORECOURT_HALF, FORECOURT_Z}};
    private static final int TOWER_TOP = GROUND + 14;

    private static void fence(BlockState[] pColumn, int pX, int pZ) {
        char run = fenceAt(pX, pZ);
        if (run != 0) {
            boolean post = run == 'c' || Math.floorMod(run == 'x' ? pX : pZ, 6) == 0;
            pColumn[GROUND + 1] = Blocks.STONE_BRICKS.defaultBlockState();            // the curb
            for (int y = GROUND + 2; y <= GROUND + FENCE_HEIGHT; y++) {
                pColumn[y] = post ? Blocks.POLISHED_ANDESITE.defaultBlockState() : bars(run == 'x', run == 'z');
            }
            if (post) {
                pColumn[GROUND + FENCE_HEIGHT + 1] = Blocks.POLISHED_ANDESITE_SLAB.defaultBlockState();
            } else {                                                    // wire strung along the top
                pColumn[GROUND + FENCE_HEIGHT + 1] = Blocks.CHAIN.defaultBlockState().setValue(net.minecraft.world.level.block.ChainBlock.AXIS,
                        run == 'x' ? Direction.Axis.X : Direction.Axis.Z);
            }
        }
        for (int[] tower : TOWERS) {
            int dx = pX - tower[0], dz = pZ - tower[1];
            if (Math.abs(dx) <= 3 && Math.abs(dz) <= 3) {
                tower(pColumn, dx, dz);
            }
        }
    }

    // A guard tower: a 5x5 stone shaft, a lookout on top (a platform with a barred rail, corner posts and a roof
    // overhanging all round, a light under it).
    private static void tower(BlockState[] pColumn, int pDx, int pDz) {
        int ax = Math.abs(pDx), az = Math.abs(pDz);
        int platform = TOWER_TOP - 4;
        if (ax <= 2 && az <= 2) {
            for (int y = GROUND + 1; y < platform; y++) {
                boolean band = (y - GROUND) % 5 == 0;
                pColumn[y] = band ? Blocks.SMOOTH_STONE.defaultBlockState() : ax == 2 && az == 2
                        ? Blocks.POLISHED_ANDESITE.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState();
            }
            pColumn[platform] = Blocks.POLISHED_ANDESITE.defaultBlockState();
            for (int y = platform + 1; y < TOWER_TOP; y++) {
                pColumn[y] = null;
            }
            if (ax == 2 && az == 2) {
                for (int y = platform + 1; y < TOWER_TOP; y++) {
                    pColumn[y] = Blocks.STONE_BRICK_WALL.defaultBlockState();
                }
            } else if (ax == 2 || az == 2) {
                pColumn[platform + 1] = bars(az == 2, ax == 2);
            }
            if (pDx == 0 && pDz == 0) {
                pColumn[TOWER_TOP - 1] = Blocks.LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true);
            }
        }
        pColumn[TOWER_TOP] = ax == 3 || az == 3 ? Blocks.SMOOTH_STONE_SLAB.defaultBlockState() : Blocks.SMOOTH_STONE.defaultBlockState();
    }

    private static BlockState bars(boolean pAlongX, boolean pAlongZ) {
        return Blocks.IRON_BARS.defaultBlockState().setValue(IronBarsBlock.EAST, pAlongX).setValue(IronBarsBlock.WEST, pAlongX)
                .setValue(IronBarsBlock.NORTH, pAlongZ).setValue(IronBarsBlock.SOUTH, pAlongZ);
    }

    // ---------------------------------------------------------------- putting it together
    private BlockState[] column(int pX, int pZ, long pSeed) {
        BlockState[] column = new BlockState[HEIGHT];
        this.island(column, pX, pZ);
        fence(column, pX, pZ);
        if (PrisonModel.inBounds(pX, pZ)) {
            PrisonModel model = PrisonModel.forSeed(pSeed);
            for (int y = PrisonModel.MIN_Y; y <= PrisonModel.MAX_Y; y++) {
                BlockState state = model.get(pX, y, pZ);
                if (state != null) {
                    column[y] = state.isAir() ? null : state;
                }
            }
        }
        return column;
    }

    @Override
    public void buildSurface(WorldGenRegion pLevel, StructureManager pStructureManager, RandomState pRandom, ChunkAccess pChunk) {
        long seed = pLevel.getSeed();
        Heightmap ocean = pChunk.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG);
        Heightmap surface = pChunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int x0 = pChunk.getPos().getMinBlockX(), z0 = pChunk.getPos().getMinBlockZ();
        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                BlockState[] column = this.column(x0 + dx, z0 + dz, seed);
                for (int y = 0; y < column.length; y++) {
                    if (column[y] != null) {
                        pChunk.setBlockState(pos.set(dx, y, dz), column[y], false);
                        ocean.update(dx, y, dz, column[y]);
                        surface.update(dx, y, dz, column[y]);
                    }
                }
            }
        }
    }

    // Trees on the mountains, in patches: oak and birch on the lower slopes, spruce higher up, none above the tree
    // line, on steep rock, inside the fence, in the gorge or over a grotto's mouth.
    private static final int TREE_LINE = 140;

    @Override
    public void applyBiomeDecoration(net.minecraft.world.level.WorldGenLevel pLevel, ChunkAccess pChunk, StructureManager pStructureManager) {
        net.minecraft.core.Registry<net.minecraft.world.level.levelgen.feature.ConfiguredFeature<?, ?>> features =
                pLevel.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.CONFIGURED_FEATURE);
        int x0 = pChunk.getPos().getMinBlockX(), z0 = pChunk.getPos().getMinBlockZ();
        RandomSource random = RandomSource.create(pLevel.getSeed() ^ (pChunk.getPos().toLong() * 0x9E3779B97F4A7C15L));
        double forest = NOISE.getValue(x0 / 120.0 + 300, z0 / 120.0);
        int tries = forest > 0.25 ? 7 : forest > -0.15 ? 3 : 1;
        for (int i = 0; i < tries; i++) {
            int x = x0 + random.nextInt(16), z = z0 + random.nextInt(16);
            int top = groundTop(x, z);
            if (reach(x, z) < BASIN + 8 || top < SEA_LEVEL + 2 || top > TREE_LINE || inGrotto(x, z) || (pZFromGorge(x, z))) {
                continue;
            }
            BlockPos ground = new BlockPos(x, top, z);
            if (!pLevel.getBlockState(ground).is(Blocks.GRASS_BLOCK) || !pLevel.getBlockState(ground.above()).isAir()) {
                continue;
            }
            net.minecraft.resources.ResourceKey<net.minecraft.world.level.levelgen.feature.ConfiguredFeature<?, ?>> tree;
            if (top > 125 || (top > 105 && random.nextInt(3) == 0)) {
                tree = random.nextInt(4) == 0 ? net.minecraft.data.worldgen.features.TreeFeatures.PINE : net.minecraft.data.worldgen.features.TreeFeatures.SPRUCE;
            } else {
                int k = random.nextInt(10);
                tree = k < 4 ? net.minecraft.data.worldgen.features.TreeFeatures.BIRCH : k < 9 ? net.minecraft.data.worldgen.features.TreeFeatures.OAK
                        : net.minecraft.data.worldgen.features.TreeFeatures.FANCY_OAK;
            }
            features.getHolder(tree).ifPresent(holder -> holder.value().place(pLevel, this, random, ground.above()));
        }
    }

    private static boolean pZFromGorge(int pX, int pZ) {
        return pZ > 80 && Math.abs(pX) < PASS_HALF + 6;
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Blender pBlender, RandomState pRandomState, StructureManager pStructureManager, ChunkAccess pChunk) {
        return CompletableFuture.completedFuture(pChunk);           // (all of it is made in buildSurface, with the seed)
    }

    @Override
    public int getBaseHeight(int pX, int pZ, Heightmap.Types pType, LevelHeightAccessor pLevel, RandomState pRandom) {
        int top = groundTop(pX, pZ);
        if (PrisonModel.inBounds(pX, pZ) && Math.abs(pX) < 70 && pZ < 45) {
            return GROUND + 24;
        }
        return pType.isOpaque().test(Blocks.WATER.defaultBlockState()) ? Math.max(top, SEA_LEVEL - 1) + 1 : top + 1;
    }

    @Override
    public NoiseColumn getBaseColumn(int pX, int pZ, LevelHeightAccessor pHeight, RandomState pRandom) {
        BlockState[] column = new BlockState[HEIGHT];
        this.island(column, pX, pZ);
        BlockState[] states = Arrays.stream(column).map(s -> s == null ? Blocks.AIR.defaultBlockState() : s).toArray(BlockState[]::new);
        return new NoiseColumn(0, states);
    }

    @Override
    public void addDebugScreenInfo(List<String> pInfo, RandomState pRandom, BlockPos pPos) {
    }

    @Override
    public void applyCarvers(WorldGenRegion pLevel, long pSeed, RandomState pRandom, BiomeManager pBiomeManager, StructureManager pStructureManager,
                             ChunkAccess pChunk, GenerationStep.Carving pStep) {
    }

    @Override
    public void spawnOriginalMobs(WorldGenRegion pLevel) {
    }

    @Override
    public int getGenDepth() {
        return HEIGHT;
    }

    @Override
    public int getSeaLevel() {
        return SEA_LEVEL;
    }

    @Override
    public int getMinY() {
        return 0;
    }
}
