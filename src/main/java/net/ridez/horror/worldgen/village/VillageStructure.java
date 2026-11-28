package net.ridez.horror.worldgen.village;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.ridez.horror.worldgen.compound.ModStructures;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

// The custom village, where every character lives (first version). Exactly one in a world (its structure set is one
// ring of one, a few hundred blocks out), so it always goes where it lands. A grid of CELLS x CELLS plots with streets
// between (VillageRoadPiece); the plaza in the middle; the characters' homes on dry plots round it (Peter's is the
// church; Bjorn and his mother share); most of the rest empty filler houses, with some fields and gardens.
public class VillageStructure extends Structure {
    public static final MapCodec<VillageStructure> CODEC = simpleCodec(VillageStructure::new);
    private static final String[] OWNERS = {"walter", "gustav", "frank", "king", "bjorn", "peter"};

    public VillageStructure(Structure.StructureSettings pSettings) {
        super(pSettings);
    }

    @Override
    public Optional<Structure.GenerationStub> findGenerationPoint(Structure.GenerationContext pContext) {
        int x0 = pContext.chunkPos().getMinBlockX(), z0 = pContext.chunkPos().getMinBlockZ();
        int cell = VillageRoadPiece.CELL, n = VillageRoadPiece.CELLS, mid = n / 2;
        RandomSource random = pContext.random();
        // which plots are dry, and the height of the land
        int min = Integer.MAX_VALUE, max = Integer.MIN_VALUE;
        List<int[]> dry = new ArrayList<>();
        List<Integer> heights = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                int cx = x0 + i * cell + cell / 2, cz = z0 + j * cell + cell / 2;
                int h = height(pContext, cx, cz, Heightmap.Types.WORLD_SURFACE_WG);
                min = Math.min(min, h);
                max = Math.max(max, h);
                if (height(pContext, cx, cz, Heightmap.Types.OCEAN_FLOOR_WG) >= h) {
                    heights.add(h);
                    if (!(i == mid && j == mid)) dry.add(new int[]{i, j});
                }
            }
        }
        // the homes: the dry plots nearest the plaza first, shuffled among themselves
        Collections.shuffle(dry, new java.util.Random(random.nextLong()));
        dry.sort((a, b) -> Integer.compare(Math.max(Math.abs(a[0] - mid), Math.abs(a[1] - mid)), Math.max(Math.abs(b[0] - mid), Math.abs(b[1] - mid))));
        // the whole village on one level: the middle height of its dry ground (plots and streets are cut down or built up
        // to it), so the streets meet every plot flush
        Collections.sort(heights);
        int base = heights.isEmpty() ? min : heights.get(heights.size() / 2);
        BlockPos center = new BlockPos(x0 + mid * cell + cell / 2 + 1, base, z0 + mid * cell + cell / 2 + 1);
        int lo = min - 12, hi = max + 12;
        return Optional.of(new Structure.GenerationStub(center, builder -> {
            builder.addPiece(new VillageRoadPiece(x0, z0, Math.min(lo, base - 14), Math.max(hi, base + 12), base));
            builder.addPiece(new VillagePiece(random, plotX(x0, mid), plotX(z0, mid), VillagePiece.Kind.PLAZA, "", center));
            for (int k = 0; k < dry.size(); k++) {
                int[] c = dry.get(k);
                VillagePiece.Kind kind;
                String owner = "";
                if (k < OWNERS.length) {
                    owner = OWNERS[k];
                    kind = switch (owner) {
                        case "peter" -> VillagePiece.Kind.CHURCH;
                        case "gustav" -> VillagePiece.Kind.COTTAGE;
                        case "frank" -> VillagePiece.Kind.LONG;
                        default -> VillagePiece.Kind.TALL;
                    };
                } else {
                    int r = random.nextInt(20);
                    kind = r < 6 ? VillagePiece.Kind.COTTAGE : r < 11 ? VillagePiece.Kind.TALL : r < 15 ? VillagePiece.Kind.LONG
                            : r < 18 ? VillagePiece.Kind.FIELD : VillagePiece.Kind.GARDEN;
                }
                builder.addPiece(new VillagePiece(random, plotX(x0, c[0]), plotX(z0, c[1]), kind, owner, center));
            }
        }));
    }

    // where plot i's square starts (past the street on its west or north side)
    private static int plotX(int pOrigin, int pIndex) {
        return pOrigin + pIndex * VillageRoadPiece.CELL + VillageRoadPiece.ROAD;
    }

    private static int height(Structure.GenerationContext pContext, int pX, int pZ, Heightmap.Types pType) {
        return pContext.chunkGenerator().getFirstOccupiedHeight(pX, pZ, pType, pContext.heightAccessor(), pContext.randomState());
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.custom_village.get();
    }
}
