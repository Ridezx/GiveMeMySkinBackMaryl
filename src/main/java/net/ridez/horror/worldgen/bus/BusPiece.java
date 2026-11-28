package net.ridez.horror.worldgen.bus;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.ridez.horror.block.ModBlocks;
import net.ridez.horror.block.custom.BusBlock;
import net.ridez.horror.entity.ModEntities;
import net.ridez.horror.entity.custom.DeadSkinwalkerEntity;
import net.ridez.horror.worldgen.compound.CodePiece;
import net.ridez.horror.worldgen.compound.ModStructures;

// An abandoned bus standing alone in the wild, full of dead Skinwalkers (first version). The bus itself is drawn by
// client/BusRenderer from its bus block; this lays the invisible bus_hull walls to match the model (walls, roof, the
// upper deck and its stairs), leaves the doors open, and puts the dead in the aisle and the seats.
// In its own frame: the bus is x 1..5, z 1..length, its front towards z = 0, standing on the ground at y = 0. The bus's
// own frame (BusRenderer's) has its doors on the right; since a piece may be built mirrored, `bx` turns the bus's
// x into the piece's so the doors and the dead line up with the model.
public class BusPiece extends CodePiece {
    private static final int HEIGHT = 9;
    private final BusBlock.Variant variant;

    public BusPiece(RandomSource pRandom, int pX, int pZ) {
        this(pRandom, pX, pZ, BusBlock.Variant.values()[pRandom.nextInt(BusBlock.Variant.values().length)]);
    }

    private BusPiece(RandomSource pRandom, int pX, int pZ, BusBlock.Variant pVariant) {
        super(ModStructures.bus_piece.get(), pX, 64, pZ, 7, HEIGHT, pVariant.length + 2, getRandomHorizontalDirection(pRandom));
        this.variant = pVariant;
    }

    public BusPiece(CompoundTag pTag) {
        super(ModStructures.bus_piece.get(), pTag);
        this.variant = BusBlock.Variant.values()[Math.floorMod(pTag.getInt("Variant"), BusBlock.Variant.values().length)];
    }

    @Override
    protected void addAdditionalSaveData(net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext pContext, CompoundTag pTag) {
        super.addAdditionalSaveData(pContext, pTag);
        pTag.putInt("Variant", this.variant.ordinal());
    }

    // the bus's x (0..4, doors at 4) as the piece's
    private int bx(int pX) {
        boolean mirrored = this.turned(Direction.EAST) != this.turned(Direction.NORTH).getClockWise();
        return 1 + (mirrored ? 4 - pX : pX);
    }

    @Override
    public void postProcess(WorldGenLevel pLevel, StructureManager pStructures, ChunkGenerator pGenerator, RandomSource pRandom,
                            BoundingBox pBox, ChunkPos pChunk, BlockPos pPivot) {
        if (!this.updateAverageGroundHeight(pLevel, pBox, -1)) {
            return;
        }
        this.begin(pLevel, pBox);
        int length = this.variant.length, top = this.variant.twoDecks ? 6 : 3;
        // room for it, and ground under it
        this.air(0, 1, 0, 6, HEIGHT - 1, length + 1);
        for (int x = 1; x <= 5; x++) {
            for (int z = 1; z <= length; z++) {
                if (this.get(x, 0, z).isAir() || !this.get(x, 0, z).getFluidState().isEmpty()) this.set(x, 0, z, Blocks.COARSE_DIRT);
                this.fillColumnDown(this.level, Blocks.DIRT.defaultBlockState(), x, -1, z, this.box);
            }
        }
        BlockState hull = ModBlocks.bus_hull.get().defaultBlockState();
        // (the bus rides a block up on its wheels: its floor is a layer of hull at y 1, everything else a block higher)
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z < length; z++) {
                boolean edge = x == 0 || x == 4 || z == 0 || z == length - 1;
                this.set(this.bx(x), 1, 1 + z, hull);                     // (the floor)
                for (int y = 0; y < top; y++) {
                    if (edge) this.set(this.bx(x), 2 + y, 1 + z, hull);
                }
                this.set(this.bx(x), 2 + top, 1 + z, hull);                 // (the roof)
                if (this.variant.twoDecks && !edge && !(x == 1 && z >= 8 && z <= 10)) this.set(this.bx(x), 5, 1 + z, hull);
            }
        }
        // the doors (on the bus's right), open
        // (each door two blocks wide, as wide as the opening drawn, with a low step outside it)
        int[] doors = switch (this.variant) {
            case SCHOOL -> new int[]{2, 3};
            case CITY -> new int[]{1, 2, 6, 7};
            default -> new int[]{length - 1};
        };
        for (int d : doors) {
            this.air(this.bx(4), 2, 1 + d, this.bx(4), 3, 1 + d);
            this.set(this.bx(5), 1, 1 + d, slab(Blocks.SMOOTH_STONE_SLAB, net.minecraft.world.level.block.state.properties.SlabType.BOTTOM));
        }
        if (this.variant.twoDecks) this.air(this.bx(3), 2, length, this.bx(3), 3, length);   // (the open platform)
        if (this.variant.twoDecks) {                                       // (the stairs up, at the back left)
            this.set(this.bx(1), 2, 1 + 10, hull);
            this.fill(this.bx(1), 2, 1 + 9, this.bx(1), 3, 1 + 9, hull);
            this.fill(this.bx(1), 2, 1 + 8, this.bx(1), 4, 1 + 8, hull);
        }
        // the bus itself, drawn from the middle of its front
        this.set(this.bx(2), 1, 1, ModBlocks.bus.get().defaultBlockState().setValue(BusBlock.FACING, Direction.NORTH).setValue(BusBlock.VARIANT, this.variant));
        // the dead, all lying along the aisle (so none pokes out through the sides): {bus x, deck floor y, bus z (from
        // its front), facing (0 towards the front, 1 the back), pose}
        float[][] dead = switch (this.variant) {
            case SCHOOL -> new float[][]{{2.5F, 1, 6.0F, 1, 0}, {2.5F, 1, 11.0F, 0, 1}};
            case CITY -> new float[][]{{2.5F, 1, 5.0F, 1, 1}, {2.5F, 1, 10.5F, 0, 0}};
            default -> new float[][]{{2.5F, 1, 4.0F, 1, 0}, {2.5F, 5, 4.0F, 1, 0}, {2.5F, 5, 9.0F, 0, 1}};
        };
        for (float[] d : dead) {
            DeadSkinwalkerEntity body = ModEntities.dead_skinwalker.get().create(this.level.getLevel());
            if (body == null) continue;
            body.setPoseId((int) d[4]);
            Direction facing = d[3] == 0 ? Direction.NORTH : d[3] == 1 ? Direction.SOUTH : (this.bx(4) > this.bx(0) ? Direction.WEST : Direction.EAST);
            int x = (int) Math.floor(d[0]);
            float frac = d[0] - x;
            float px = this.bx(x) + (this.bx(4) > this.bx(0) ? frac : 1 - frac);
            this.spawn(body, px, 1 + (int) d[1], 1 + d[2], facing);
        }
    }
}
