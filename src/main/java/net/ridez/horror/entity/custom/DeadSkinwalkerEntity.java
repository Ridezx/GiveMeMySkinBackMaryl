package net.ridez.horror.entity.custom;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

// A dead Skinwalker, lying where it fell (in the buses): the Skinwalker's own model held in the last frame of one of
// its deaths (POSES), so it's already down when first seen. It does nothing; only a creative player can remove it
// (by hitting it). Drawn by client/DeadSkinwalkerRenderer.
public class DeadSkinwalkerEntity extends Entity implements GeoEntity {
    public static final String[] POSES = {"death_standing", "death_on_fours"};
    private static final EntityDataAccessor<Integer> POSE_ID = SynchedEntityData.defineId(DeadSkinwalkerEntity.class, EntityDataSerializers.INT);
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public DeadSkinwalkerEntity(EntityType<? extends DeadSkinwalkerEntity> pType, Level pLevel) {
        super(pType, pLevel);
    }

    public void setPoseId(int pPose) {
        this.entityData.set(POSE_ID, Math.floorMod(pPose, POSES.length));
    }

    public int poseId() {
        return this.entityData.get(POSE_ID);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder pBuilder) {
        pBuilder.define(POSE_ID, 0);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag pTag) {
        this.setPoseId(pTag.getInt("Pose"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag pTag) {
        pTag.putInt("Pose", this.poseId());
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean hurt(DamageSource pSource, float pAmount) {
        if (!this.level().isClientSide && pSource.getEntity() instanceof Player player && player.getAbilities().instabuild) {
            this.discard();
            return true;
        }
        return false;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar pControllers) {
        // (played very fast, so it's already lying still by the time anyone sees it)
        pControllers.add(new AnimationController<>(this, "pose", 0,
                state -> state.setAndContinue(RawAnimation.begin().thenPlayAndHold(POSES[this.poseId()]))).setAnimationSpeed(1000.0));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
