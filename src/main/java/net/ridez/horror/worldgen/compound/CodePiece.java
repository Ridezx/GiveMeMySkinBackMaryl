package net.ridez.horror.worldgen.compound;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import it.unimi.dsi.fastutil.shorts.ShortList;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ImposterProtoChunk;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.ScatteredFeaturePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.storage.loot.LootTable;

// A structure piece built block by block in code (the Sandman compound, the unnamed man's house, the Mecca Black
// Box, the bus, the custom village, King's brother's cave). Coordinates are in the piece's own frame (x across, z from
// its front, y up from its bottom), turned to face its direction when placed; directions given to the helpers are in
// that frame too (NORTH is towards z = 0). Each chunk calls postProcess once with its own part of the box, so every
// helper only touches what's inside `box`.
// Call begin(level, box) at the start of postProcess to use the short forms (set, fill, air...).
public abstract class CodePiece extends ScatteredFeaturePiece {
    protected WorldGenLevel level;
    protected BoundingBox box;

    protected CodePiece(StructurePieceType pType, int pX, int pY, int pZ, int pWidth, int pHeight, int pDepth, Direction pFacing) {
        super(pType, pX, pY, pZ, pWidth, pHeight, pDepth, pFacing);
    }

    protected CodePiece(StructurePieceType pType, CompoundTag pTag) {
        super(pType, pTag);
    }

    protected void begin(WorldGenLevel pLevel, BoundingBox pBox) {
        this.level = pLevel;
        this.box = pBox;
    }

    // ---------------------------------------------------------------- placing (short forms, after begin)
    protected void set(int x, int y, int z, BlockState s) {
        this.put(this.level, this.box, s, x, y, z);
    }

    protected void set(int x, int y, int z, Block b) {
        this.set(x, y, z, b.defaultBlockState());
    }

    protected void fill(int x0, int y0, int z0, int x1, int y1, int z1, BlockState s) {
        this.fill(this.level, this.box, x0, y0, z0, x1, y1, z1, s);
    }

    protected void fill(int x0, int y0, int z0, int x1, int y1, int z1, Block b) {
        this.fill(x0, y0, z0, x1, y1, z1, b.defaultBlockState());
    }

    protected void air(int x0, int y0, int z0, int x1, int y1, int z1) {
        this.fill(x0, y0, z0, x1, y1, z1, Blocks.AIR.defaultBlockState());
    }

    // only where there's something now (so it doesn't touch the air around)
    protected void replace(int x, int y, int z, BlockState s) {
        if (!this.get(x, y, z).isAir()) this.set(x, y, z, s);
    }

    protected BlockState get(int x, int y, int z) {
        return this.getBlock(this.level, x, y, z, this.box);
    }

    protected void door(Block pDoor, int x, int y, int z, Direction pFacing) {
        this.door(this.level, this.box, pDoor, x, y, z, pFacing);
    }

    protected void container(BlockState s, int x, int y, int z, ResourceKey<LootTable> pLoot) {
        this.container(this.level, this.box, s, x, y, z, pLoot);
    }

    protected boolean inside(int x, int y, int z) {
        return this.box.isInside(this.getWorldPos(x, y, z));
    }

    protected BlockPos world(int x, int y, int z) {
        return this.getWorldPos(x, y, z);
    }

    // A direction in the piece's frame (NORTH towards z = 0, EAST towards +x), as it is in the world.
    protected Direction turned(Direction pLocal) {
        BlockPos a = this.getWorldPos(0, 0, 0), b = this.getWorldPos(pLocal.getStepX(), 0, pLocal.getStepZ());
        Direction d = Direction.fromDelta(b.getX() - a.getX(), 0, b.getZ() - a.getZ());
        return d != null ? d : pLocal;
    }

    // Puts an entity at (x, y, z) (the middle of that block), facing the given way in the piece's frame, if that spot
    // is in this chunk's part. Returns whether it was placed.
    protected boolean spawn(Entity pEntity, double x, int y, double z, Direction pFacing) {
        BlockPos at = this.getWorldPos((int) Math.floor(x), y, (int) Math.floor(z));
        if (!this.box.isInside(at)) {
            return false;
        }
        double fx = x - Math.floor(x), fz = z - Math.floor(z);
        // the fraction within the block, turned like the block
        Direction east = this.turned(Direction.EAST), south = this.turned(Direction.SOUTH);
        double wx = at.getX() + 0.5 + (fx - 0.5) * east.getStepX() + (fz - 0.5) * south.getStepX();
        double wz = at.getZ() + 0.5 + (fx - 0.5) * east.getStepZ() + (fz - 0.5) * south.getStepZ();
        pEntity.moveTo(wx, at.getY(), wz, this.turned(pFacing).toYRot(), 0.0F);
        return this.level.addFreshEntity(pEntity);
    }

    // ---------------------------------------------------------------- placing (long forms)
    protected void put(WorldGenLevel l, BoundingBox b, BlockState s, int x, int y, int z) {
        BlockPos pos = this.getWorldPos(x, y, z).immutable();
        if (!b.isInside(pos)) {
            return;
        }
        ChunkAccess chunk = l.getChunk(pos);
        boolean generating = chunk instanceof ProtoChunk && !(chunk instanceof ImposterProtoChunk);
        if (generating) {
            // (vanilla's pieces count NORTH towards +z, away from the front; ours count it towards the front, z = 0, so
            // every state is flipped front to back before vanilla turns it to face the piece's way)
            this.placeBlock(l, s.mirror(Mirror.LEFT_RIGHT), x, y, z, b);
        } else {                                                        // (a world already made: the same, but nothing
            BlockState turned = s.mirror(Mirror.LEFT_RIGHT);            // to mark for joining up; see the callers)
            if (this.getMirror() != Mirror.NONE) turned = turned.mirror(this.getMirror());
            if (this.getRotation() != net.minecraft.world.level.block.Rotation.NONE) turned = turned.rotate(this.getRotation());
            l.setBlock(pos, turned, 2 | 16);                            // (no knock-on updates: nothing round it breaks or drops)
            if (!turned.getFluidState().isEmpty()) l.scheduleTick(pos, turned.getFluidState().getType(), 0);
            return;
        }
        Block block = s.getBlock();
        if (block instanceof CrossCollisionBlock || block instanceof WallBlock || block instanceof FenceBlock) {
            chunk.markPosForPostprocessing(pos);                        // (panes, bars, fences join up with what's by them)
        } else if (!s.isAir()) {
            // The terrain leaves its own marks here (by caves and water) for checking once the chunk is done; a bed or a
            // wall banner checked then finds its other half or its wall missing and breaks, so ours aren't checked.
            int section = chunk.getSectionIndex(pos.getY());
            ShortList[] lists = chunk.getPostProcessing();
            if (section >= 0 && section < lists.length && lists[section] != null) {
                lists[section].rem(ProtoChunk.packOffsetCoordinates(pos));
            }
        }
    }

    protected void fill(WorldGenLevel l, BoundingBox b, int x0, int y0, int z0, int x1, int y1, int z1, BlockState s) {
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) {
            for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) {
                for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) {
                    this.put(l, b, s, x, y, z);
                }
            }
        }
    }

    protected void door(WorldGenLevel l, BoundingBox b, Block pDoor, int x, int y, int z, Direction pFacing) {
        BlockState s = pDoor.defaultBlockState().setValue(DoorBlock.FACING, pFacing);
        this.put(l, b, s.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER), x, y, z);
        this.put(l, b, s.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), x, y + 1, z);
    }

    // A chest or barrel, filled from a loot table the first time it's opened.
    protected void container(WorldGenLevel l, BoundingBox b, BlockState s, int x, int y, int z, ResourceKey<LootTable> pLoot) {
        this.put(l, b, s, x, y, z);
        BlockPos pos = this.getWorldPos(x, y, z);
        if (b.isInside(pos)) {
            RandomizableContainer.setBlockEntityLootTable(l, l.getRandom(), pos, pLoot);
        }
    }

    // ---------------------------------------------------------------- block states
    protected static BlockState pane(boolean pAlongZ) {
        return bars(Blocks.GLASS_PANE, pAlongZ);
    }

    // a pane, bars or similar, joined along a line (they join up properly once the chunk is done)
    protected static BlockState bars(Block pBlock, boolean pAlongZ) {
        BlockState s = pBlock.defaultBlockState();
        return pAlongZ ? s.setValue(IronBarsBlock.NORTH, true).setValue(IronBarsBlock.SOUTH, true)
                : s.setValue(IronBarsBlock.EAST, true).setValue(IronBarsBlock.WEST, true);
    }

    // (a stair's FACING is the side its tall back is on: as a chair, the opposite of the way the sitter looks)
    protected static BlockState stairs(Block pStairs, Direction pFacing) {
        return pStairs.defaultBlockState().setValue(StairBlock.FACING, pFacing);
    }

    protected static BlockState stairs(Block pStairs, Direction pFacing, boolean pUpsideDown) {
        return stairs(pStairs, pFacing).setValue(StairBlock.HALF, pUpsideDown ? Half.TOP : Half.BOTTOM);
    }

    protected static BlockState slab(Block pSlab, SlabType pType) {
        return pSlab.defaultBlockState().setValue(SlabBlock.TYPE, pType);
    }

    protected static BlockState lantern(boolean pHanging) {
        return Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, pHanging);
    }

    protected static BlockState facing(Block pBlock, Direction pFacing) {
        BlockState s = pBlock.defaultBlockState();
        if (s.hasProperty(HorizontalDirectionalBlock.FACING)) return s.setValue(HorizontalDirectionalBlock.FACING, pFacing);
        if (s.hasProperty(BlockStateProperties.FACING)) return s.setValue(BlockStateProperties.FACING, pFacing);
        return s;
    }

    // An open trapdoor against a wall, like a shutter (hinged on the side facing away from pFacing).
    protected static BlockState shutter(Block pTrapdoor, Direction pFacing) {
        return pTrapdoor.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, pFacing)
                .setValue(BlockStateProperties.OPEN, true);
    }

    // ---------------------------------------------------------------- noise
    // (the same for a place every time, whichever chunk builds it: so wear and mess match across chunk edges)
    protected double noise(int x, int y, int z) {
        return this.noise(x, y, z, 0);
    }

    protected double noise(int x, int y, int z, int pSalt) {
        BlockPos p = this.getWorldPos(x, y, z);
        long h = (p.asLong() + pSalt * 0x632BE59BD9B4E019L) * 0x9E3779B97F4A7C15L;
        h ^= h >>> 29;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 32;
        return (h & 0xFFFFFF) / (double) 0x1000000;
    }
}
