package net.ridez.horror.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.ridez.horror.HorrorMod;
import net.ridez.horror.entity.custom.AngelEntity;
import net.ridez.horror.entity.custom.DustBallProjectile;
import net.ridez.horror.entity.custom.HollowEntity;
import net.ridez.horror.entity.custom.OdieEntity;
import net.ridez.horror.entity.custom.UnnamedChildEntity;
import net.ridez.horror.entity.custom.JackBoxEntity;
import net.ridez.horror.entity.custom.SaltProjectile;
import net.ridez.horror.entity.custom.SkinwalkerEntity;
import net.ridez.horror.entity.custom.SandmanBullet;
import net.ridez.horror.entity.custom.SandmanEntity;
import net.ridez.horror.entity.custom.GustavEntity;
import net.ridez.horror.entity.custom.KingEntity;
import net.ridez.horror.entity.custom.TraderEntity;
import net.ridez.horror.worldgen.HolyPlaces;

import java.util.List;
import java.util.function.Supplier;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, HorrorMod.MOD_ID);

    public static final RegistryObject<EntityType<SaltProjectile>> salt_projectile = ENTITY_TYPES.register("salt_projectile",
            () -> EntityType.Builder.<SaltProjectile>of(SaltProjectile::new, MobCategory.MISC)
                    .sized(0.25f, 0.25f).clientTrackingRange(4).updateInterval(10).build("salt_projectile"));
    public static final RegistryObject<EntityType<DustBallProjectile>> dust_ball_projectile = ENTITY_TYPES.register("dust_ball_projectile",
            () -> EntityType.Builder.<DustBallProjectile>of(DustBallProjectile::new, MobCategory.MISC)
                    .sized(0.25f, 0.25f).clientTrackingRange(4).updateInterval(10).build("dust_ball_projectile"));

    // 2.5x the player's height. Too tall for doorways, so houses are safe.
    public static final RegistryObject<EntityType<SkinwalkerEntity>> skinwalker = ENTITY_TYPES.register("skinwalker",
            () -> EntityType.Builder.<SkinwalkerEntity>of(SkinwalkerEntity::new, MobCategory.MONSTER)
                    .sized(0.9f, 4.5f).clientTrackingRange(10).build("skinwalker"));

    // Odie, the Hat Man: never saved with the world (he's only ever there for a moment), tracked from far off.
    public static final RegistryObject<EntityType<OdieEntity>> odie = ENTITY_TYPES.register("odie",
            () -> EntityType.Builder.<OdieEntity>of(OdieEntity::new, MobCategory.MISC)
                    .sized(0.6f, 2.7f).clientTrackingRange(16).noSave().fireImmune().build("odie"));

    // The unnamed man as a child, in his chair in Avolition: a player's size before the baby scaling (half). Never saved;
    // Avolition puts him back.
    public static final RegistryObject<EntityType<UnnamedChildEntity>> unnamed_child = ENTITY_TYPES.register("unnamed_child",
            () -> EntityType.Builder.<UnnamedChildEntity>of(UnnamedChildEntity::new, MobCategory.MISC)
                    .sized(0.6f, 1.8f).clientTrackingRange(10).noSave().fireImmune().build("unnamed_child"));

    // The unnamed man, in his chair in the house (about 2.9 blocks tall standing; the box is him sitting, legs and all). Saved, since what
    // he's been given is kept with him.
    public static final RegistryObject<EntityType<net.ridez.horror.entity.custom.UnnamedManEntity>> unnamed_man = ENTITY_TYPES.register("unnamed_man",
            () -> EntityType.Builder.<net.ridez.horror.entity.custom.UnnamedManEntity>of(net.ridez.horror.entity.custom.UnnamedManEntity::new, MobCategory.MISC)
                    .sized(1.7f, 2.2f).clientTrackingRange(10).fireImmune().build("unnamed_man"));

    // The jack-in-the-box on the stand beside the boy's throne in Avolition. Never saved; Avolition puts it back.
    public static final RegistryObject<EntityType<JackBoxEntity>> jack_in_the_box = ENTITY_TYPES.register("jack_in_the_box",
            () -> EntityType.Builder.<JackBoxEntity>of(JackBoxEntity::new, MobCategory.MISC)
                    .sized(0.45f, 0.5f).clientTrackingRange(10).noSave().fireImmune().build("jack_in_the_box"));

    // The Sandman: a player's height and width.
    public static final RegistryObject<EntityType<SandmanEntity>> sandman = ENTITY_TYPES.register("sandman",
            () -> EntityType.Builder.<SandmanEntity>of(SandmanEntity::new, MobCategory.CREATURE)
                    .sized(0.6f, 1.75f).clientTrackingRange(10).build("sandman"));
    public static final RegistryObject<EntityType<SandmanBullet>> sandman_bullet = ENTITY_TYPES.register("sandman_bullet",
            () -> EntityType.Builder.<SandmanBullet>of(SandmanBullet::new, MobCategory.MISC)
                    .sized(0.25f, 0.25f).clientTrackingRange(4).updateInterval(10).build("sandman_bullet"));

    // The Hollow: a little taller than a player (it stands about 2 blocks, hunched).
    public static final RegistryObject<EntityType<net.ridez.horror.entity.custom.DeadSkinwalkerEntity>> dead_skinwalker = ENTITY_TYPES.register("dead_skinwalker",
            () -> EntityType.Builder.<net.ridez.horror.entity.custom.DeadSkinwalkerEntity>of(net.ridez.horror.entity.custom.DeadSkinwalkerEntity::new, MobCategory.MISC)
                    .sized(1.5f, 0.8f).clientTrackingRange(10).updateInterval(100).build("dead_skinwalker"));
    public static final RegistryObject<EntityType<HollowEntity>> hollow = ENTITY_TYPES.register("hollow",
            () -> EntityType.Builder.<HollowEntity>of(HollowEntity::new, MobCategory.CREATURE)
                    .sized(0.6f, 1.9f).clientTrackingRange(10).build("hollow"));

    // The Angel: its hitbox is the ring (the wings, out to ~6 blocks across, don't catch anything).
    public static final RegistryObject<EntityType<AngelEntity>> angel = ENTITY_TYPES.register("angel",
            () -> EntityType.Builder.<AngelEntity>of(AngelEntity::new, MobCategory.CREATURE)
                    .sized(1.5f, 1.9f).clientTrackingRange(16).fireImmune().build("angel"));

    public static final RegistryObject<EntityType<GustavEntity>> gustav = ENTITY_TYPES.register("gustav", () -> EntityType.Builder
            .<GustavEntity>of(GustavEntity::new, MobCategory.CREATURE).sized(0.6f, 1.95f).clientTrackingRange(10).build("gustav"));
    public static final RegistryObject<EntityType<TraderEntity>> walter = registerTrader("walter", ModTrades::walter);
    public static final RegistryObject<EntityType<TraderEntity>> frank = registerTrader("frank", ModTrades::frank);
    // the other villager-model characters (no trades yet)
    public static final RegistryObject<EntityType<TraderEntity>> peter = registerTrader("peter", List::of);
    public static final RegistryObject<EntityType<TraderEntity>> bjorn = registerTrader("bjorn", List::of);
    public static final RegistryObject<EntityType<KingEntity>> king = ENTITY_TYPES.register("king", () -> EntityType.Builder
            .<KingEntity>of(KingEntity::new, MobCategory.CREATURE).sized(0.6f, 1.95f).clientTrackingRange(10).build("king"));
    public static final RegistryObject<EntityType<TraderEntity>> mother = registerTrader("mother", List::of);   // (Bjorn's mother)

    // Villager-sized for now; resize once their custom models exist.
    private static RegistryObject<EntityType<TraderEntity>> registerTrader(String name, Supplier<List<MerchantOffer>> trades) {
        return ENTITY_TYPES.register(name, () -> EntityType.Builder.<TraderEntity>of(
                        (type, level) -> new TraderEntity(type, level, trades), MobCategory.CREATURE)
                .sized(0.6f, 1.95f).clientTrackingRange(10).build(name));
    }

    private static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(skinwalker.get(), SkinwalkerEntity.createAttributes().build());
        event.put(odie.get(), OdieEntity.createAttributes().build());
        event.put(unnamed_child.get(), UnnamedChildEntity.createAttributes().build());
        event.put(unnamed_man.get(), net.ridez.horror.entity.custom.UnnamedManEntity.createAttributes().build());
        event.put(sandman.get(), SandmanEntity.createAttributes().build());
        event.put(hollow.get(), HollowEntity.createAttributes().build());
        event.put(angel.get(), AngelEntity.createAttributes().build());
        event.put(gustav.get(), TraderEntity.createAttributes().build());
        event.put(walter.get(), TraderEntity.createAttributes().build());
        event.put(frank.get(), TraderEntity.createAttributes().build());
        event.put(peter.get(), TraderEntity.createAttributes().build());
        event.put(bjorn.get(), TraderEntity.createAttributes().build());
        event.put(king.get(), TraderEntity.createAttributes().build());
        event.put(mother.get(), TraderEntity.createAttributes().build());
    }

    // Natural spawns: only at night and only in the Overworld (its biome modifier already only adds it to
    // Overworld biomes), on solid ground in the dark like other hostile mobs. Spawn eggs ignore these rules.
    private static void registerSpawnPlacements(SpawnPlacementRegisterEvent event) {
        event.register(skinwalker.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                ModEntities::canSkinwalkerSpawn, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(hollow.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                ModEntities::canHollowSpawn, SpawnPlacementRegisterEvent.Operation.REPLACE);
    }

    // Hollows spawn naturally only in holy places' grounds (worldgen/HolySpawns adds them there), on solid ground.
    private static boolean canHollowSpawn(EntityType<HollowEntity> pType, ServerLevelAccessor pLevel, MobSpawnType pReason,
                                          BlockPos pPos, RandomSource pRandom) {
        return pReason != MobSpawnType.NATURAL || (net.minecraft.world.entity.Mob.checkMobSpawnRules(pType, pLevel, pReason, pPos, pRandom)
                && HolyPlaces.inside(pLevel.getLevel(), pPos));
    }

    private static boolean canSkinwalkerSpawn(EntityType<SkinwalkerEntity> pType, ServerLevelAccessor pLevel, MobSpawnType pReason,
                                              BlockPos pPos, RandomSource pRandom) {
        ServerLevel level = pLevel.getLevel();
        return level.dimension() == Level.OVERWORLD && !level.isDay()
                && Monster.checkMonsterSpawnRules(pType, pLevel, pReason, pPos, pRandom)
                && !HolyPlaces.inside(level, pPos);                     // never in a holy place
    }

    public static void register(IEventBus eventBus) {
        ENTITY_TYPES.register(eventBus);
        eventBus.addListener(ModEntities::registerAttributes);
        eventBus.addListener(ModEntities::registerSpawnPlacements);
    }
}
