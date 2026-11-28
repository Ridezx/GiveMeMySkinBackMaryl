package net.ridez.horror.worldgen.compound;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.ridez.horror.HorrorMod;
import net.ridez.horror.block.ModBlocks;
import net.ridez.horror.entity.ModEntities;
import net.ridez.horror.entity.custom.SandmanEntity;

// The Sandman compound, built block by block (first version). In its own frame: x across (0..32), z from the front
// gate (0) to the back (36), y up from the bottom of the basement (0); the ground floor is at G. Turned to face a
// random way.
//  - The lot: a walled yard (stone brick wall topped with iron bars, lantern posts), the gate in the front wall with a
//    guard booth by it, a parking lot with painted bays, a flagpole, grass round the back.
//  - The police station: one storey of red brick with stone brick corners, a flat roof behind a parapet, a portico
//    over the front door. Inside: the lobby (benches, the front desk), the bullpen (desks), the chief's office, the
//    armoury, the holding cells (barred, a cauldron each), and the stairwell down.
//  - The basement, dungeon-like (deepslate brick, cracked in places, cobwebs, chains, soul lanterns): barred cells
//    either side of a corridor, the interrogation room, the evidence room, and at the end the evidence vault, with
//    the portal into Alcatraz (ModBlocks.alcatraz_portal) in a crying obsidian frame on its back wall. The vault is
//    sealed in vault_wall and vault_frame (unbreakable) behind the vault_door, which only the Vault Key opens.
//  - Sandmen: four, placed as it's built (at the gate, in the lobby, by the cells, in the basement), kept for good.
public class SandmanCompoundPiece extends CodePiece {
    public static final int WIDTH = 33, DEPTH = 37;
    private static final int G = 6, HEIGHT = G + 20;
    // where the Sandmen stand (x, y, z), one bit each in `spawned` once placed
    private static final int[][] GUARDS = {{16, G + 1, 3}, {16, G + 1, 13}, {19, G + 1, 24}, {16, 2, 27}};
    private static final ResourceKey<LootTable> EVIDENCE = ResourceKey.create(Registries.LOOT_TABLE,
            ResourceLocation.fromNamespaceAndPath(HorrorMod.MOD_ID, "chests/sandman_evidence"));
    private static final ResourceKey<LootTable> DIARY = ResourceKey.create(Registries.LOOT_TABLE,
            ResourceLocation.fromNamespaceAndPath(HorrorMod.MOD_ID, "chests/sandman_diary"));

    private int spawned;

    public SandmanCompoundPiece(RandomSource pRandom, int pX, int pZ) {
        super(ModStructures.sandman_compound_piece.get(), pX, 64, pZ, WIDTH, HEIGHT, DEPTH, getRandomHorizontalDirection(pRandom));
    }

    public SandmanCompoundPiece(CompoundTag pTag) {
        super(ModStructures.sandman_compound_piece.get(), pTag);
        this.spawned = pTag.getInt("Spawned");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext pContext, CompoundTag pTag) {
        super.addAdditionalSaveData(pContext, pTag);
        pTag.putInt("Spawned", this.spawned);
    }

    @Override
    public void postProcess(WorldGenLevel pLevel, StructureManager pStructures, ChunkGenerator pGenerator, RandomSource pRandom,
                            BoundingBox pBox, ChunkPos pChunk, BlockPos pPivot) {
        if (!this.updateAverageGroundHeight(pLevel, pBox, -G - 1)) {   // (the ground floor level with the ground)
            return;
        }
        this.site(pLevel, pBox);
        this.basement(pLevel, pBox);
        this.station(pLevel, pBox);
        this.guards(pLevel, pBox);
    }

    // ---------------------------------------------------------------- the lot
    private void site(WorldGenLevel l, BoundingBox b) {
        BlockState dirt = Blocks.DIRT.defaultBlockState();
        for (int x = 0; x < WIDTH; x++) {
            for (int z = 0; z < DEPTH; z++) {
                this.generateAirBox(l, b, x, G + 1, z, x, HEIGHT - 1, z);
                this.put(l, b, Blocks.GRASS_BLOCK.defaultBlockState(), x, G, z);
                this.fillColumnDown(l, dirt, x, G - 1, z, b);
            }
        }
        // the parking lot and the drive up to the door, its bays painted either side
        this.fill(l, b, 2, G, 1, 30, G, 9, Blocks.GRAY_CONCRETE.defaultBlockState());
        this.fill(l, b, 13, G, 0, 19, G, 10, Blocks.GRAY_CONCRETE.defaultBlockState());
        for (int x = 3; x <= 29; x += 3) {
            if (x < 12 || x > 20) {
                this.fill(l, b, x, G, 1, x, G, 4, Blocks.WHITE_CONCRETE.defaultBlockState());
            }
        }
        for (int z = 1; z <= 9; z += 2) {
            this.put(l, b, Blocks.YELLOW_CONCRETE.defaultBlockState(), 16, G, z);   // (the line down the drive)
        }
        this.fill(l, b, 1, G, 32, 31, G, 35, Blocks.GRASS_BLOCK.defaultBlockState());
        // the wall round it: two courses of stone brick, iron bars above, a post with a lantern every sixth block
        for (int i = 0; i < WIDTH; i++) {
            this.wallPost(l, b, i, 0, i % 6 == 0);
            this.wallPost(l, b, i, DEPTH - 1, i % 6 == 0);
        }
        for (int i = 1; i < DEPTH - 1; i++) {
            this.wallPost(l, b, 0, i, i % 6 == 0);
            this.wallPost(l, b, WIDTH - 1, i, i % 6 == 0);
        }
        this.generateAirBox(l, b, 13, G + 1, 0, 19, G + 5, 0);         // (the gate)
        this.fill(l, b, 12, G + 1, 0, 12, G + 4, 0, Blocks.STONE_BRICKS.defaultBlockState());
        this.fill(l, b, 20, G + 1, 0, 20, G + 4, 0, Blocks.STONE_BRICKS.defaultBlockState());
        this.put(l, b, lantern(false), 12, G + 5, 0);
        this.put(l, b, lantern(false), 20, G + 5, 0);
        // the guard booth by the gate
        this.fill(l, b, 21, G + 1, 1, 24, G + 3, 4, Blocks.SMOOTH_STONE.defaultBlockState());
        this.generateAirBox(l, b, 22, G + 1, 2, 23, G + 3, 3);
        this.fill(l, b, 21, G + 2, 2, 21, G + 2, 3, pane(true));
        this.fill(l, b, 22, G + 2, 1, 23, G + 2, 1, pane(false));
        this.door(l, b, Blocks.SPRUCE_DOOR, 23, G + 1, 4, Direction.SOUTH);
        this.fill(l, b, 20, G + 4, 0, 25, G + 4, 5, Blocks.SMOOTH_STONE_SLAB.defaultBlockState());
        // the flagpole
        this.fill(l, b, 8, G + 1, 7, 8, G + 9, 7, Blocks.IRON_BARS.defaultBlockState());
        this.fill(l, b, 9, G + 7, 7, 11, G + 9, 7, Blocks.BLUE_WOOL.defaultBlockState());
        this.fill(l, b, 9, G + 8, 7, 11, G + 8, 7, Blocks.WHITE_WOOL.defaultBlockState());
        // lamp posts along the lot
        for (int[] p : new int[][]{{3, 9}, {29, 9}, {3, 33}, {29, 33}}) {
            this.fill(l, b, p[0], G + 1, p[1], p[0], G + 3, p[1], Blocks.SPRUCE_FENCE.defaultBlockState());
            this.put(l, b, lantern(false), p[0], G + 4, p[1]);
        }
    }

    private void wallPost(WorldGenLevel l, BoundingBox b, int x, int z, boolean post) {
        this.fill(l, b, x, G + 1, z, x, G + 2, z, Blocks.STONE_BRICKS.defaultBlockState());
        if (post) {
            this.fill(l, b, x, G + 3, z, x, G + 4, z, Blocks.STONE_BRICKS.defaultBlockState());
            this.put(l, b, lantern(false), x, G + 5, z);
        } else {
            this.fill(l, b, x, G + 3, z, x, G + 4, z, Blocks.IRON_BARS.defaultBlockState());
        }
    }

    // ---------------------------------------------------------------- the station (ground floor)
    private void station(WorldGenLevel l, BoundingBox b) {
        BlockState brick = Blocks.BRICKS.defaultBlockState(), stone = Blocks.STONE_BRICKS.defaultBlockState();
        BlockState inner = Blocks.WHITE_CONCRETE.defaultBlockState(), floor = Blocks.POLISHED_ANDESITE.defaultBlockState();
        // shell, floor, roof and parapet
        this.fill(l, b, 4, G, 11, 28, G, 31, floor);
        this.fill(l, b, 4, G + 1, 11, 28, G + 5, 31, brick);
        this.generateAirBox(l, b, 5, G + 1, 12, 27, G + 5, 30);
        for (int[] c : new int[][]{{4, 11}, {28, 11}, {4, 31}, {28, 31}}) {
            this.fill(l, b, c[0], G + 1, c[1], c[0], G + 6, c[1], stone);
        }
        this.fill(l, b, 4, G + 5, 11, 28, G + 5, 11, stone);            // (a band of stone along the front)
        this.fill(l, b, 4, G + 6, 11, 28, G + 6, 31, Blocks.SMOOTH_STONE.defaultBlockState());
        for (int x = 4; x <= 28; x++) {
            this.put(l, b, stone, x, G + 7, 11);
            this.put(l, b, stone, x, G + 7, 31);
        }
        for (int z = 11; z <= 31; z++) {
            this.put(l, b, stone, 4, G + 7, z);
            this.put(l, b, stone, 28, G + 7, z);
        }
        // windows
        for (int x : new int[]{6, 7, 10, 11, 21, 22, 25, 26}) {
            this.fill(l, b, x, G + 2, 11, x, G + 3, 11, pane(false));
        }
        for (int x : new int[]{7, 8, 11, 12, 20, 21, 24, 25}) {
            this.fill(l, b, x, G + 2, 31, x, G + 3, 31, pane(false));
        }
        for (int z : new int[]{14, 15, 20, 21, 27, 28}) {
            this.fill(l, b, 4, G + 2, z, 4, G + 3, z, pane(true));
            this.fill(l, b, 28, G + 2, z, 28, G + 3, z, pane(true));
        }
        // the front door under its portico
        this.door(l, b, Blocks.DARK_OAK_DOOR, 16, G + 1, 11, Direction.NORTH);
        this.fill(l, b, 15, G + 1, 11, 15, G + 3, 11, pane(false));
        this.fill(l, b, 17, G + 1, 11, 17, G + 3, 11, pane(false));
        this.fill(l, b, 13, G + 5, 8, 19, G + 5, 10, Blocks.SMOOTH_STONE.defaultBlockState());
        this.fill(l, b, 13, G + 1, 8, 13, G + 4, 8, Blocks.QUARTZ_PILLAR.defaultBlockState());
        this.fill(l, b, 19, G + 1, 8, 19, G + 4, 8, Blocks.QUARTZ_PILLAR.defaultBlockState());
        this.put(l, b, lantern(true), 16, G + 4, 9);
        // ceiling lights
        for (int x = 8; x <= 24; x += 4) {
            for (int z : new int[]{14, 21, 28}) {
                this.put(l, b, Blocks.SEA_LANTERN.defaultBlockState(), x, G + 6, z);
            }
        }
        // the partitions: the lobby's back wall, then the rooms behind it either side of the stairwell
        this.fill(l, b, 5, G + 1, 18, 27, G + 5, 18, inner);
        this.fill(l, b, 14, G + 1, 19, 14, G + 5, 30, inner);
        this.fill(l, b, 18, G + 1, 19, 18, G + 5, 30, inner);
        this.fill(l, b, 5, G + 1, 25, 13, G + 5, 25, inner);
        this.fill(l, b, 9, G + 1, 26, 9, G + 5, 30, inner);
        this.door(l, b, Blocks.SPRUCE_DOOR, 9, G + 1, 18, Direction.NORTH);
        this.door(l, b, Blocks.SPRUCE_DOOR, 16, G + 1, 18, Direction.NORTH);
        this.door(l, b, Blocks.IRON_DOOR, 20, G + 1, 18, Direction.NORTH);  // (into the cells' corridor)
        this.door(l, b, Blocks.IRON_DOOR, 7, G + 1, 25, Direction.NORTH);    // (the armoury)
        this.door(l, b, Blocks.SPRUCE_DOOR, 11, G + 1, 25, Direction.NORTH); // (the chief's office)
        // the lobby: benches either side of the door, the front desk across it, plants in the corners
        for (int x : new int[]{6, 7, 8, 24, 25, 26}) {
            this.put(l, b, stairs(Blocks.SPRUCE_STAIRS, Direction.NORTH), x, G + 1, 12);
        }
        this.fill(l, b, 9, G + 1, 15, 13, G + 1, 15, Blocks.POLISHED_ANDESITE.defaultBlockState());
        this.fill(l, b, 19, G + 1, 15, 23, G + 1, 15, Blocks.POLISHED_ANDESITE.defaultBlockState());
        this.fill(l, b, 9, G + 2, 15, 13, G + 2, 15, slab(Blocks.SMOOTH_STONE_SLAB, SlabType.BOTTOM));
        this.fill(l, b, 19, G + 2, 15, 23, G + 2, 15, slab(Blocks.SMOOTH_STONE_SLAB, SlabType.BOTTOM));
        this.put(l, b, stairs(Blocks.SPRUCE_STAIRS, Direction.SOUTH), 11, G + 1, 16);
        this.put(l, b, stairs(Blocks.SPRUCE_STAIRS, Direction.SOUTH), 21, G + 1, 16);
        this.put(l, b, Blocks.POTTED_FERN.defaultBlockState(), 5, G + 1, 17);
        this.put(l, b, Blocks.POTTED_FERN.defaultBlockState(), 27, G + 1, 17);
        // the bullpen: four desks with a chair each
        for (int[] d : new int[][]{{6, 20}, {11, 20}, {6, 23}, {11, 23}}) {
            this.fill(l, b, d[0], G + 1, d[1], d[0] + 1, G + 1, d[1], slab(Blocks.SPRUCE_SLAB, SlabType.TOP));
            this.put(l, b, stairs(Blocks.OAK_STAIRS, Direction.SOUTH), d[0], G + 1, d[1] + 1);
        }
        // the armoury: barrels and an anvil
        for (int z = 26; z <= 30; z++) {
            this.put(l, b, Blocks.BARREL.defaultBlockState(), 5, G + 1, z);
            this.put(l, b, Blocks.BARREL.defaultBlockState(), 5, G + 2, z);
        }
        this.put(l, b, Blocks.ANVIL.defaultBlockState(), 8, G + 1, 29);
        // the chief's office: a desk, his chair, a bookshelf
        this.fill(l, b, 11, G + 1, 28, 12, G + 1, 28, slab(Blocks.DARK_OAK_SLAB, SlabType.TOP));
        this.put(l, b, stairs(Blocks.DARK_OAK_STAIRS, Direction.SOUTH), 11, G + 1, 29);
        this.fill(l, b, 10, G + 1, 30, 13, G + 2, 30, Blocks.BOOKSHELF.defaultBlockState());
        // the holding cells: a corridor (x 19-20), three barred cells (x 22-27)
        for (int[] cell : new int[][]{{19, 21}, {23, 25}, {27, 30}}) {
            this.fill(l, b, 21, G + 1, cell[0], 21, G + 3, cell[1], Blocks.IRON_BARS.defaultBlockState());
            this.fill(l, b, 21, G + 4, cell[0], 21, G + 5, cell[1], inner);
            this.put(l, b, Blocks.CAULDRON.defaultBlockState(), 27, G + 1, cell[0]);
            this.put(l, b, Blocks.WHITE_CARPET.defaultBlockState(), 26, G + 1, cell[1]);
            this.put(l, b, Blocks.WHITE_CARPET.defaultBlockState(), 27, G + 1, cell[1]);
        }
        this.fill(l, b, 21, G + 1, 22, 27, G + 5, 22, inner);
        this.fill(l, b, 21, G + 1, 26, 27, G + 5, 26, inner);
        // the stairwell: down to the basement (x 15-17; the stairs z 20-24), the closet behind it walled up
        this.fill(l, b, 15, G + 1, 24, 17, G + 5, 30, inner);
        this.generateAirBox(l, b, 15, G - 4, 20, 17, G, 23);
        this.generateAirBox(l, b, 15, 3, 24, 17, G - 1, 24);         // (headroom over the last step)
        for (int i = 0; i <= 4; i++) {
            BlockState step = stairs(Blocks.STONE_BRICK_STAIRS, Direction.NORTH);
            this.fill(l, b, 15, G - i, 20 + i, 17, G - i, 20 + i, step);
            this.fill(l, b, 15, 1, 20 + i, 17, G - i - 1, 20 + i, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
        }
    }

    // ---------------------------------------------------------------- the basement
    private void basement(WorldGenLevel l, BoundingBox b) {
        BlockState wall = Blocks.DEEPSLATE_BRICKS.defaultBlockState();
        this.fill(l, b, 4, 0, 11, 28, G - 1, 35, wall);
        this.fill(l, b, 4, 1, 11, 28, 1, 35, Blocks.POLISHED_DEEPSLATE.defaultBlockState());
        // the corridor from the stairs to the vault, and across to the cells
        this.generateAirBox(l, b, 15, 2, 25, 17, 4, 29);
        this.generateAirBox(l, b, 5, 2, 25, 27, 4, 26);
        // cells either side of the left corridor (north z 21-23, south z 28-29), barred at the front
        for (int[] cell : new int[][]{{5, 7}, {9, 13}}) {
            this.generateAirBox(l, b, cell[0], 2, 21, cell[1], 4, 23);
            this.fill(l, b, cell[0], 2, 24, cell[1], 4, 24, Blocks.IRON_BARS.defaultBlockState());
            this.generateAirBox(l, b, cell[0], 2, 28, cell[1], 4, 29);
            this.fill(l, b, cell[0], 2, 27, cell[1], 4, 27, Blocks.IRON_BARS.defaultBlockState());
            this.put(l, b, Blocks.COBWEB.defaultBlockState(), cell[0], 4, 21);
            this.put(l, b, Blocks.COBWEB.defaultBlockState(), cell[1], 4, 29);
            this.put(l, b, Blocks.CHAIN.defaultBlockState(), cell[1], 4, 22);
            this.put(l, b, Blocks.CHAIN.defaultBlockState(), cell[1], 3, 22);
        }
        // the interrogation room (north of the right corridor): a table, two chairs, a lamp over it
        this.generateAirBox(l, b, 19, 2, 20, 27, 4, 23);
        this.door(l, b, Blocks.IRON_DOOR, 23, 2, 24, Direction.SOUTH);
        this.put(l, b, Blocks.DARK_OAK_FENCE.defaultBlockState(), 23, 2, 21);
        this.put(l, b, slab(Blocks.DARK_OAK_SLAB, SlabType.TOP), 23, 3, 21);
        this.put(l, b, stairs(Blocks.DARK_OAK_STAIRS, Direction.SOUTH), 23, 2, 22);
        this.put(l, b, stairs(Blocks.DARK_OAK_STAIRS, Direction.NORTH), 23, 2, 20);
        this.put(l, b, lantern(true).setValue(LanternBlock.HANGING, true), 23, 4, 21);
        // the evidence room (south of it): barrels up the walls
        this.generateAirBox(l, b, 22, 2, 28, 27, 4, 33);
        this.door(l, b, Blocks.IRON_DOOR, 23, 2, 27, Direction.NORTH);
        for (int z = 28; z <= 33; z++) {
            for (int y = 2; y <= 3; y++) {
                this.container(l, b, Blocks.BARREL.defaultBlockState(), 22, y, z, EVIDENCE);
                this.container(l, b, Blocks.BARREL.defaultBlockState(), 27, y, z, EVIDENCE);
            }
        }
        // the evidence vault at the end of the corridor: sealed in unbreakable walls (x 11-21, y 1-5, z 30-35) so only
        // the Vault Key gets in; vault iron round its door, shelves of evidence, the portal
        BlockState shell = ModBlocks.vault_wall.get().defaultBlockState();
        for (int x = 11; x <= 21; x++) {
            for (int y = 1; y <= 5; y++) {
                for (int z = 30; z <= 35; z++) {
                    boolean side = x == 11 || x == 21 || y == 1 || y == 5 || z == 30 || z == 35;
                    this.put(l, b, side ? shell : Blocks.AIR.defaultBlockState(), x, y, z);
                }
            }
        }
        this.fill(l, b, 15, 1, 30, 17, 5, 30, ModBlocks.vault_frame.get().defaultBlockState());
        this.door(l, b, ModBlocks.vault_door.get(), 16, 2, 30, Direction.NORTH);
        for (int z = 31; z <= 33; z++) {                               // (King's brother's diary in the middle left chest)
            this.container(l, b, Blocks.BARREL.defaultBlockState(), 12, 2, z, EVIDENCE);
            this.container(l, b, Blocks.CHEST.defaultBlockState().setValue(net.minecraft.world.level.block.ChestBlock.FACING, Direction.EAST), 12, 3, z, z == 32 ? DIARY : EVIDENCE);
            this.container(l, b, Blocks.BARREL.defaultBlockState(), 20, 2, z, EVIDENCE);
            this.container(l, b, Blocks.CHEST.defaultBlockState().setValue(net.minecraft.world.level.block.ChestBlock.FACING, Direction.WEST), 20, 3, z, EVIDENCE);
        }
        this.fill(l, b, 14, 2, 34, 18, 4, 34, Blocks.CRYING_OBSIDIAN.defaultBlockState());   // (its top and bottom are the vault's walls)
        this.fill(l, b, 15, 2, 34, 17, 4, 34, ModBlocks.alcatraz_portal.get().defaultBlockState());
        // lights and wear
        for (int[] p : new int[][]{{16, 27}, {8, 25}, {12, 26}, {21, 25}, {25, 26}, {16, 32}}) {
            this.put(l, b, Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true), p[0], 4, p[1]);
        }
        for (int x = 4; x <= 28; x++) {
            for (int y = 2; y <= 4; y++) {
                for (int z = 11; z <= 35; z++) {
                    if (this.getBlock(l, x, y, z, b).is(Blocks.DEEPSLATE_BRICKS) && this.noise(x, y, z) < 0.18) {
                        this.put(l, b, Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState(), x, y, z);
                    }
                }
            }
        }
    }

    // ---------------------------------------------------------------- the Sandmen
    private void guards(WorldGenLevel l, BoundingBox b) {
        for (int i = 0; i < GUARDS.length; i++) {
            int[] g = GUARDS[i];
            BlockPos pos = this.getWorldPos(g[0], g[1], g[2]);
            if ((this.spawned & (1 << i)) != 0 || !b.isInside(pos)) {
                continue;
            }
            SandmanEntity sandman = ModEntities.sandman.get().create(l.getLevel());
            if (sandman == null) {
                continue;
            }
            this.spawned |= 1 << i;
            sandman.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, l.getRandom().nextFloat() * 360.0F, 0.0F);
            sandman.finalizeSpawn(l, l.getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null);
            sandman.setPersistenceRequired();
            l.addFreshEntityWithPassengers(sandman);
        }
    }
}
