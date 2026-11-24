package net.ridez.horror.block;

import com.mojang.blaze3d.shaders.Uniform;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.ridez.horror.HorrorMod;
import net.ridez.horror.block.custom.AvolitionBarrierBlock;
import net.ridez.horror.block.custom.MagicBlock;
import net.ridez.horror.block.custom.PaintedSkyBlock;
import net.ridez.horror.block.custom.PlayroomExitBlock;
import net.ridez.horror.block.custom.PrisonExitBlock;
import net.ridez.horror.block.custom.SpeedyCarBlock;
import net.ridez.horror.fluid.ModFluids;
import net.ridez.horror.item.ModItems;

import java.util.function.Supplier;

public class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, HorrorMod.MOD_ID);

// Will not drop anything yet.
    public static final RegistryObject<Block> veinseep = registerBlock("veinseep",
            ()-> new Block(BlockBehaviour.Properties.of()
                    .strength(4f).requiresCorrectToolForDrops().sound(SoundType.STONE)));
    public static final RegistryObject<Block> veinseep_deepslate = registerBlock("veinseep_deepslate",
            ()-> new Block(BlockBehaviour.Properties.of()
                    .strength(5f).requiresCorrectToolForDrops().sound(SoundType.DEEPSLATE)));

    public static final RegistryObject<Block> avolition = registerBlock("avolition",
            ()-> new Block(BlockBehaviour.Properties.of()
                    .strength(55f).requiresCorrectToolForDrops()));

    // Avolition's invisible ground and walls (see AvolitionBarrierBlock). No item: only the dimension places it.
    public static final RegistryObject<Block> avolition_barrier = BLOCKS.register("avolition_barrier",
            ()-> new AvolitionBarrierBlock(BlockBehaviour.Properties.of().mapColor(MapColor.NONE)
                    .strength(-1.0f, 3600000.0f).noLootTable().noOcclusion().isValidSpawn((s, l, p, e) -> false)
                    .pushReaction(PushReaction.BLOCK)));

    // The way out of the Child's Playroom (see PlayroomExitBlock): nothing to stand on, can't be broken.
    public static final RegistryObject<Block> playroom_exit = registerBlock("playroom_exit",
            ()-> new PlayroomExitBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK)
                    .noCollission().strength(-1.0f, 3600000.0f).noLootTable().lightLevel(state -> 6)
                    .pushReaction(PushReaction.BLOCK)));

    // The Child's Playroom's painted outdoors: its sky ceiling (letting daylight through) and the trees painted on its walls.
    public static final RegistryObject<Block> painted_sky = registerBlock("painted_sky",
            ()-> new PaintedSkyBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE)
                    .strength(1.5f).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> painted_sun = registerBlock("painted_sun",
            ()-> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW)
                    .strength(1.5f).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> painted_cloud = registerBlock("painted_cloud",
            ()-> new PaintedSkyBlock(BlockBehaviour.Properties.of().mapColor(MapColor.SNOW)
                    .strength(1.5f).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> painted_leaves = registerBlock("painted_leaves",
            ()-> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN)
                    .strength(1.5f).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> painted_leaves_dark = registerBlock("painted_leaves_dark",
            ()-> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN)
                    .strength(1.5f).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> painted_bark = registerBlock("painted_bark",
            ()-> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN)
                    .strength(1.5f).requiresCorrectToolForDrops()));
    // The Torture dimension's prison: its white padded walls.
    public static final RegistryObject<Block> padded_wall = registerBlock("padded_wall",
            ()-> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.SNOW)
                    .strength(0.8f).sound(SoundType.WOOL)));
    // Deadrock Ore: only in the asteroids in the caves inside the Torture dimension's mountain. Needs an iron pickaxe;
    // always drops exactly one Deadrock (Fortune adds nothing).
    public static final RegistryObject<Block> deadrock_ore = registerBlock("deadrock_ore",
            ()-> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK)
                    .strength(4.5f, 6.0f).requiresCorrectToolForDrops().sound(SoundType.DEEPSLATE)));
    // The way out of the Torture dimension (see PrisonExitBlock): the round portal past the end of the pier.
    public static final RegistryObject<Block> prison_exit = registerBlock("prison_exit",
            ()-> new PrisonExitBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE)
                    .noCollission().strength(-1.0f, 3600000.0f).noLootTable().lightLevel(state -> 8)
                    .pushReaction(PushReaction.BLOCK)));
    public static final RegistryObject<Block> painted_grass = registerBlock("painted_grass",
            ()-> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.GRASS)
                    .strength(1.5f).requiresCorrectToolForDrops()));

    public static final RegistryObject<Block> dustbricks = registerBlock("dustbricks",
            ()-> new Block(BlockBehaviour.Properties.of()
                    .strength(2f).requiresCorrectToolForDrops().sound(SoundType.STONE)));

    public static final RegistryObject<Block> aspiraton_block = registerBlock("aspiraton_block",
            ()-> new Block(BlockBehaviour.Properties.of()
                    .strength(3f).requiresCorrectToolForDrops().sound(SoundType.NETHERITE_BLOCK)));

    // Hardened Nutrinon: forms where Nutrinon touches water (see HorrorMod.commonSetup).
    public static final RegistryObject<Block> mytoma = registerBlock("mytoma",
            ()-> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED)
                    .strength(6f, 12f).requiresCorrectToolForDrops().sound(SoundType.DEEPSLATE)));

    public static final RegistryObject<Block> speedy_car = registerBlock("speedy_car",
            () -> new SpeedyCarBlock(BlockBehaviour.Properties.of().strength(0.5f).sound(SoundType.WOOL)
                    .noOcclusion().pushReaction(PushReaction.DESTROY)));

    // Liquid blocks get no BlockItem; their buckets place them.
    public static final RegistryObject<LiquidBlock> tar = BLOCKS.register("tar",
            () -> new LiquidBlock(ModFluids.tar, BlockBehaviour.Properties.ofFullCopy(Blocks.LAVA)
                    .lightLevel(state -> 0).mapColor(MapColor.COLOR_BLACK)));

    public static final RegistryObject<LiquidBlock> nutrinon = BLOCKS.register("nutrinon",
            () -> new LiquidBlock(ModFluids.nutrinon, BlockBehaviour.Properties.ofFullCopy(Blocks.WATER)
                    .mapColor(MapColor.COLOR_RED)));

    public static final RegistryObject<Block> Magic_Block = registerBlock("magic_block",
            () -> new MagicBlock(BlockBehaviour.Properties.of().strength(8f).requiresCorrectToolForDrops()));



    private static<T extends Block> RegistryObject<T> registerBlock(String name, Supplier<T> block) {
        RegistryObject<T> toReturn = BLOCKS.register(name,block);
        registerBlockItem(name, toReturn);
        return toReturn;
    }

    private static <T extends Block> void registerBlockItem(String name, RegistryObject<T>block) {
        ModItems.ITEMS.register(name, ()-> new BlockItem(block.get(), new Item.Properties()));


    }


    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);


    }
}
