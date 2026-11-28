package net.ridez.horror.item;

import net.ridez.horror.item.custom.MeteoritePickaxeItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraft.world.item.ArmorItem;
import net.ridez.horror.item.custom.ClothStrapItem;
import net.ridez.horror.item.custom.TacticalVestItem;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.ridez.horror.HorrorMod;
import net.ridez.horror.entity.ModEntities;
import net.ridez.horror.fluid.ModFluids;
import net.ridez.horror.item.custom.BerryBushItem;
import net.ridez.horror.item.custom.ChiselItem;
import net.ridez.horror.item.custom.GrapeHugsItem;
import net.ridez.horror.item.custom.HolyTextItem;
import net.ridez.horror.item.custom.ScalpelItem;
import net.ridez.horror.item.custom.StrawItem;
import net.ridez.horror.item.custom.ToyGunItem;


public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, HorrorMod.MOD_ID);

    public static final RegistryObject<Item> rotted_pelt = ITEMS.register("rotted_pelt",
            ()->new Item(new Item.Properties().food(ModFoodProperties.rotted_pelt)));
    public static final RegistryObject<Item> pelt = ITEMS.register("pelt",
            ()->new Item(new Item.Properties().food(ModFoodProperties.pelt)));
    public static final RegistryObject<Item> cloth_strap = ITEMS.register("cloth_strap",
            ()->new ClothStrapItem(new Item.Properties()));
    public static final RegistryObject<Item> graft = ITEMS.register("graft",
            ()->new Item(new Item.Properties().food(ModFoodProperties.graft)));
    public static final RegistryObject<Item> heroine = ITEMS.register("heroine",
            ()->new Item(new Item.Properties()));
    public static final RegistryObject<Item> dust = ITEMS.register("dust",
            ()->new Item(new Item.Properties()));
    public static final RegistryObject<Item> straw = ITEMS.register("straw",
            ()->new StrawItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> toy_gun = ITEMS.register("toy_gun",
            ()->new ToyGunItem(new Item.Properties().durability(150)));
    public static final RegistryObject<Item> crank = ITEMS.register("crank",
            ()->new net.ridez.horror.item.custom.CrankItem(new Item.Properties()));
    public static final RegistryObject<Item> salt = ITEMS.register("salt",
            ()->new Item(new Item.Properties()));
    public static final RegistryObject<Item> holy_text = ITEMS.register("holy_text",
            ()->new HolyTextItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> dust_ball = ITEMS.register("dust_ball",
            ()->new Item(new Item.Properties()));
    public static final RegistryObject<Item> aspiraton = ITEMS.register("aspiraton",
            ()->new Item(new Item.Properties()));
    // The Meteorite Pickaxe (King's level 3 trade): the only tool that mines the asteroids in the Torture dimension.
    public static final RegistryObject<Item> meteorite_pickaxe = ITEMS.register("meteorite_pickaxe",
            () -> new MeteoritePickaxeItem(new Item.Properties()));
    // Deadrock: mined from Deadrock Ore (one per block). What it's for isn't decided yet.
    public static final RegistryObject<Item> deadrock = ITEMS.register("deadrock",
            () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> aspiraton_drop = ITEMS.register("aspiraton_drop",
            ()->new Item(new Item.Properties()));
    public static final RegistryObject<Item> chisel = ITEMS.register("chisel",
            () -> new ChiselItem(new Item.Properties().durability(32)));
    public static final RegistryObject<Item> scalpel = ITEMS.register("scalpel",
            () -> new ScalpelItem(new Item.Properties().durability(238).attributes(ScalpelItem.createAttributes())));
    public static final RegistryObject<Item> grape_hugs = ITEMS.register("grape_hugs",
            () -> new GrapeHugsItem(new Item.Properties().food(ModFoodProperties.grape_hugs)));
    public static final RegistryObject<Item> tar_bucket = ITEMS.register("tar_bucket",
            () -> new BucketItem(ModFluids.tar, new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
    public static final RegistryObject<Item> nutrinon_bucket = ITEMS.register("nutrinon_bucket",
            () -> new BucketItem(ModFluids.nutrinon, new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
    public static final RegistryObject<Item> her_favorite_dress = ITEMS.register("her_favorite_dress",
            () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> skinwalker_spawn_egg = ITEMS.register("skinwalker_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.skinwalker, 0xC9A48C, 0x5A1E1E, new Item.Properties()));
    public static final RegistryObject<Item> gustav_spawn_egg = ITEMS.register("gustav_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.gustav, 0x2B2B2B, 0xC9A9A6, new Item.Properties()));
    public static final RegistryObject<Item> walter_spawn_egg = ITEMS.register("walter_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.walter, 0x3B5E2B, 0xE8D44D, new Item.Properties()));
    public static final RegistryObject<Item> frank_spawn_egg = ITEMS.register("frank_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.frank, 0x4A3728, 0x9C2A2A, new Item.Properties()));
    public static final RegistryObject<Item> peter_spawn_egg = ITEMS.register("peter_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.peter, 0x2E3A5C, 0xD9C27A, new Item.Properties()));
    public static final RegistryObject<Item> bjorn_spawn_egg = ITEMS.register("bjorn_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.bjorn, 0xE6D8B0, 0x6B5A44, new Item.Properties()));
    public static final RegistryObject<Item> king_spawn_egg = ITEMS.register("king_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.king, 0x3A2A20, 0x2F4F8F, new Item.Properties()));
    public static final RegistryObject<Item> mother_spawn_egg = ITEMS.register("mother_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.mother, 0x7A4A5C, 0xE0C8B8, new Item.Properties()));
    public static final RegistryObject<Item> sandman_spawn_egg = ITEMS.register("sandman_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.sandman, 0x0B0B12, 0x3C78F0, new Item.Properties()));
    public static final RegistryObject<Item> angel_spawn_egg = ITEMS.register("angel_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.angel, 0xE8E4DA, 0x8A8578, new Item.Properties()));
    public static final RegistryObject<Item> hollow_spawn_egg = ITEMS.register("hollow_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.hollow, 0x4E5638, 0x8C7A3E, new Item.Properties()));
    // Dropped by Sandmen (see their loot table): the vest has four pockets; the boots walk through Tar unslowed.
    public static final RegistryObject<Item> tactical_vest = ITEMS.register("tactical_vest",
            () -> new TacticalVestItem(ModArmorMaterials.tactical.getHolder().orElseThrow(),
                    new Item.Properties().stacksTo(1).durability(ArmorItem.Type.CHESTPLATE.getDurability(33))));
    public static final RegistryObject<Item> tactical_boots = ITEMS.register("tactical_boots",
            () -> new ArmorItem(ModArmorMaterials.tactical.getHolder().orElseThrow(), ArmorItem.Type.BOOTS,
                    new Item.Properties().stacksTo(1).durability(ArmorItem.Type.BOOTS.getDurability(33))));
    public static final RegistryObject<Item> sweet_berry_bush = ITEMS.register("sweet_berry_bush",
            () -> new BerryBushItem(new Item.Properties()));
    public static final RegistryObject<Item> berry_pile = ITEMS.register("berry_pile",
            () -> new Item(new Item.Properties()));
    // Opens the Sandman compound's vault door. A quest item later; for now Sandmen drop it now and then.
    public static final RegistryObject<Item> vault_key = ITEMS.register("vault_key",
            () -> new Item(new Item.Properties().stacksTo(1)));




    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}