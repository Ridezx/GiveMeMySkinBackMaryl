package net.ridez.horror.entity.custom;

import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

// The unnamed man at the end, in Avolition: with his skin, and a child. He sits in his chair at the far side of the
// plaza, facing whoever comes up the path, and only follows them with his eyes. He's there to talk to (the conversation
// isn't written yet: a placeholder Talk, and Finish, which lets the jack-in-the-box beside him be taken), nothing else: nothing hurts him, nothing moves him. Never saved: Avolition puts him back in his
// chair whenever he's missing (Avolition.keepChild).
public class UnnamedChildEntity extends PathfinderMob {
    public static final float FACING = 0.0F;                    // (south, down the path)

    public UnnamedChildEntity(EntityType<? extends PathfinderMob> pType, Level pLevel) {
        super(pType, pLevel);
        this.setNoGravity(true);
        this.setPersistenceRequired();
        this.refreshDimensions();                               // (a child's size, from isBaby)
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 16.0F, 1.0F));
    }

    // Talking to him: his screen (client/JackBoxScreen: a placeholder Talk, and a gold Finish that unlocks the
    // jack-in-the-box beside him).
    @Override
    protected net.minecraft.world.InteractionResult mobInteract(Player pPlayer, net.minecraft.world.InteractionHand pHand) {
        if (pPlayer instanceof net.minecraft.server.level.ServerPlayer player) {
            net.ridez.horror.network.ModNetwork.sendToPlayer(player, new net.ridez.horror.network.ModNetwork.OpenJackBox(this.getId()));
        }
        return net.minecraft.world.InteractionResult.sidedSuccess(this.level().isClientSide);
    }

    @Override
    public boolean isBaby() {
        return true;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource pSource) {
        return !pSource.is(DamageTypeTags.BYPASSES_INVULNERABILITY);   // (only /kill)
    }

    @Override
    public void tick() {
        super.tick();
        this.setDeltaMovement(Vec3.ZERO);
        this.yBodyRot = FACING;
        this.yBodyRotO = FACING;
        this.setYRot(FACING);
    }

    @Override
    public int getMaxHeadYRot() {
        return 60;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void push(Entity pEntity) {
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double pDistanceToClosestPlayer) {
        return false;
    }
}
