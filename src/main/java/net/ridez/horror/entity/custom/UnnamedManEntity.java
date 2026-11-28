package net.ridez.horror.entity.custom;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.ridez.horror.block.ModBlocks;
import net.ridez.horror.block.custom.WingbackChairBlock;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

// The unnamed man, skinless, slumped in his wingback chair (drawn by client/UnnamedManRenderer from the mesh that
// art/tools/unnamed_man_model.py makes). He never gets up and nothing hurts him; his eyes follow whoever looks at him
// (the renderer does that). The only thing he does: when an item lands on a Magic Block beside his chair, he hauls
// himself up out of his slump, reaches over and takes it (the timings below; the renderer draws the reach from REACH).
// What happens then depends on what it is (item tags, so other mods' items can be sorted too):
//  - horrormod:unnamed_man_keeps (the side characters' "skins", the quest items): he keeps it ("Taken", saved);
//  - horrormod:unnamed_man_cherishes (his favourite flower, the orange tulip): he keeps it, and the player who gave it
//    gets +1 ending point (once for each such item, so it can't be farmed);
//  - anything else (when in doubt, this): he throws it back at whoever gave it, hard (2 hearts).
// He answers each with a line (placeholders until the user writes his dialogue; shown as a subtitle).
public class UnnamedManEntity extends Mob {
    // the reach, in ticks: still a moment (looking at it), leaning out, taking it, back, holding it on his knee
    public static final int LEAN_FROM = 20, LEAN_TO = 60, GRAB = 70, THROW_AT = 84, BACK_FROM = 90, BACK_TO = 130, REACH_TICKS = 150;
    public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> KEEPS = net.minecraft.tags.ItemTags.create(
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(net.ridez.horror.HorrorMod.MOD_ID, "unnamed_man_keeps"));
    public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> CHERISHES = net.minecraft.tags.ItemTags.create(
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(net.ridez.horror.HorrorMod.MOD_ID, "unnamed_man_cherishes"));
    private static final float THROW_DAMAGE = 4.0F;         // two hearts
    // his answers (placeholders: his dialogue is the user's to write)
    private static final String SAYS_KEEP = "...Yes. That's part of it.", SAYS_CHERISH = "...Oh. Those were always my favourite.",
            SAYS_THROW = "What is this? Get it out of my sight.";
    private static final int FIND_RANGE = 3;               // how far from his chair a Magic Block can be

    private static final EntityDataAccessor<Integer> REACH = SynchedEntityData.defineId(UnnamedManEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> TARGET = SynchedEntityData.defineId(UnnamedManEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<ItemStack> HELD = SynchedEntityData.defineId(UnnamedManEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Boolean> THROWING = SynchedEntityData.defineId(UnnamedManEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Vector3f> FLING = SynchedEntityData.defineId(UnnamedManEntity.class, EntityDataSerializers.VECTOR3);

    private int itemId = -1;
    private BlockPos magic = BlockPos.ZERO;
    private java.util.UUID giver;
    private final List<ItemStack> taken = new ArrayList<>();

    public UnnamedManEntity(EntityType<? extends Mob> pType, Level pLevel) {
        super(pType, pLevel);
        this.setPersistenceRequired();
        this.setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20.0).add(Attributes.MOVEMENT_SPEED, 0.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder pBuilder) {
        super.defineSynchedData(pBuilder);
        pBuilder.define(REACH, 0);
        pBuilder.define(TARGET, new Vector3f());
        pBuilder.define(HELD, ItemStack.EMPTY);
        pBuilder.define(THROWING, false);
        pBuilder.define(FLING, new Vector3f());
    }

    // whether he's throwing what he took back (and where at: the giver's eyes, world)
    public boolean throwing() {
        return this.entityData.get(THROWING);
    }

    public Vector3f fling() {
        return this.entityData.get(FLING);
    }

    // how far through the reach (ticks, between ticks too); 0 when he's still
    public float reach(float pPartialTick) {
        int r = this.entityData.get(REACH);
        return r <= 0 ? 0.0F : r - 1 + pPartialTick;
    }

    // where the item is (world), while he reaches for it
    public Vector3f target() {
        return this.entityData.get(TARGET);
    }

    public ItemStack held() {
        return this.entityData.get(HELD);
    }

    @Override
    public void tick() {
        super.tick();
        this.sitInChair();
        if (!this.level().isClientSide) {
            this.serverTick();
        }
    }

    // In the middle of the chair under him, facing the way it does (with its slight turn).
    private void sitInChair() {
        BlockPos pos = this.blockPosition();
        BlockState chair = this.level().getBlockState(pos);
        if (!(chair.getBlock() instanceof WingbackChairBlock)) {
            return;
        }
        Direction facing = chair.getValue(HorizontalDirectionalBlock.FACING);
        float yaw = facing.toYRot() + switch (chair.getValue(WingbackChairBlock.TURN)) {
            case 1 -> 22.5F;                                   // (clockwise seen from above)
            case 2 -> -22.5F;
            default -> 0.0F;
        };
        this.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        this.setDeltaMovement(Vec3.ZERO);
        this.setYRot(yaw);
        this.yRotO = yaw;
        this.setYBodyRot(yaw);
        this.yBodyRotO = yaw;
        this.setYHeadRot(yaw);
        this.yHeadRotO = yaw;
        this.setXRot(0.0F);
    }

    private void serverTick() {
        int r = this.entityData.get(REACH);
        if (r == 0) {
            if (this.tickCount % 10 == 0) {
                this.findItem();
            }
            return;
        }
        r++;
        ItemEntity item = this.itemId >= 0 && this.level().getEntity(this.itemId) instanceof ItemEntity e && e.isAlive() ? e : null;
        if (item != null && r < GRAB) {
            if (r >= LEAN_TO - 8) {                           // his fingers hook it and draw it to the near edge
                Vec3 to = this.nearEdge(item.position());
                item.setPos(item.position().lerp(to, 0.3));
                item.setDeltaMovement(Vec3.ZERO);
            }
            item.setPickUpDelay(10);
            this.entityData.set(TARGET, item.position().toVector3f());
        }
        net.minecraft.world.entity.player.Player giver = this.giver();
        if (r == GRAB) {
            if (item != null) {
                ItemStack stack = item.getItem().copy();
                item.discard();
                this.entityData.set(HELD, stack);
                this.level().playSound(null, this.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, 0.4F, 0.6F);
                this.answer(stack, giver);
            }
            this.itemId = -1;
        }
        if (this.throwing() && r > GRAB && r <= THROW_AT && giver != null) {
            this.entityData.set(FLING, giver.getEyePosition().toVector3f());
        }
        if (this.throwing() && r == THROW_AT) {
            this.throwBack(giver);
        }
        if (r >= REACH_TICKS) {
            r = 0;
            this.entityData.set(HELD, ItemStack.EMPTY);
            this.entityData.set(THROWING, false);
        }
        this.entityData.set(REACH, r);
    }

    // the player who put it there (whoever dropped it, or the nearest player)
    private net.minecraft.world.entity.player.Player giver() {
        if (this.giver != null && this.level().getPlayerByUUID(this.giver) instanceof net.minecraft.world.entity.player.Player p && p.isAlive()) {
            return p;
        }
        return this.level().getNearestPlayer(this, 12.0);
    }

    // What he makes of it (see the class comment).
    private void answer(ItemStack pStack, net.minecraft.world.entity.player.Player pGiver) {
        String says;
        if (pStack.is(KEEPS)) {
            this.taken.add(pStack);
            says = SAYS_KEEP;
        } else if (pStack.is(CHERISHES)) {
            this.taken.add(pStack);
            says = SAYS_CHERISH;
            if (pGiver instanceof net.minecraft.server.level.ServerPlayer player) {
                CompoundTag given = player.getPersistentData().getCompound("horrormod_cherished_given");
                String key = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(pStack.getItem()).toString();
                if (!given.getBoolean(key)) {
                    given.putBoolean(key, true);
                    player.getPersistentData().put("horrormod_cherished_given", given);
                    net.ridez.horror.quest.EndingPoints.add(player, 1);
                }
            }
        } else {
            this.entityData.set(THROWING, true);
            says = SAYS_THROW;
        }
        if (pGiver instanceof net.minecraft.server.level.ServerPlayer player) {
            net.ridez.horror.network.ModNetwork.sendToPlayer(player,
                    new net.ridez.horror.network.ModNetwork.FinaleSubtitle("entity.horrormod.unnamed_man", says, 70, 0.0F));
        }
    }

    // He hurls it back at the giver: it hits them (2 hearts) and drops at their feet.
    private void throwBack(net.minecraft.world.entity.player.Player pGiver) {
        ItemStack stack = this.entityData.get(HELD);
        this.entityData.set(HELD, ItemStack.EMPTY);
        if (stack.isEmpty()) {
            return;
        }
        Vec3 from = this.position().add(0.0, 1.5, 0.0);
        Vec3 to = pGiver != null ? pGiver.getEyePosition() : from.add(this.getLookAngle().scale(3.0));
        ItemEntity thrown = new ItemEntity(this.level(), from.x, from.y, from.z, stack);
        thrown.setDeltaMovement(to.subtract(from).normalize().scale(0.6).add(0.0, 0.12, 0.0));
        thrown.setPickUpDelay(20);
        this.level().addFreshEntity(thrown);
        this.level().playSound(null, this.blockPosition(), SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.HOSTILE, 1.0F, 0.7F);
        if (pGiver != null && pGiver.distanceToSqr(this) < 16.0 * 16.0) {
            pGiver.hurt(this.damageSources().mobAttack(this), THROW_DAMAGE);
        }
    }

    // An item come to rest on top of a Magic Block near his chair.
    private void findItem() {
        BlockPos at = this.blockPosition();
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-FIND_RANGE, -1, -FIND_RANGE), at.offset(FIND_RANGE, 1, FIND_RANGE))) {
            if (!this.level().getBlockState(p).is(ModBlocks.Magic_Block.get())) {
                continue;
            }
            AABB top = new AABB(p.getX(), p.getY() + 0.9, p.getZ(), p.getX() + 1, p.getY() + 1.6, p.getZ() + 1);
            for (ItemEntity item : this.level().getEntitiesOfClass(ItemEntity.class, top, e -> e.isAlive() && e.onGround())) {
                this.itemId = item.getId();
                this.magic = p.immutable();
                this.giver = item.getOwner() != null ? item.getOwner().getUUID() : null;
                this.entityData.set(TARGET, item.position().toVector3f());
                this.entityData.set(REACH, 1);
                return;
            }
        }
    }

    // the point on the Magic Block's top nearest him, at the item's height
    private Vec3 nearEdge(Vec3 pItem) {
        double x = Math.max(this.magic.getX() + 0.1, Math.min(this.magic.getX() + 0.9, this.getX()));
        double z = Math.max(this.magic.getZ() + 0.1, Math.min(this.magic.getZ() + 0.9, this.getZ()));
        return new Vec3(x, pItem.y, z);
    }

    // Talking to him (for now: right-clicking him) lets time run, stood still at sunset since the world began.
    @Override
    protected net.minecraft.world.InteractionResult mobInteract(net.minecraft.world.entity.player.Player pPlayer, net.minecraft.world.InteractionHand pHand) {
        if (!this.level().isClientSide && this.level().getServer() != null) {
            net.ridez.horror.worldgen.house.UnnamedHouse.startTime(this.level().getServer());
        }
        return net.minecraft.world.InteractionResult.sidedSuccess(this.level().isClientSide);
    }

    // ---- he stays put and comes to no harm (only /kill and the like remove him)
    @Override
    public boolean hurt(DamageSource pSource, float pAmount) {
        return pSource.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && super.hurt(pSource, pAmount);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    // solid, like a boat: nobody walks through his legs (his box covers him and his legs, square round the chair)
    @Override
    public boolean canBeCollidedWith() {
        return true;
    }

    @Override
    public void push(Entity pEntity) {
    }

    @Override
    protected void doPush(Entity pEntity) {
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double pDistance) {
        return false;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return this.getBoundingBox().inflate(2.5, 0.5, 2.5);     // (his reach)
    }

    // ---- what he's been given
    public List<ItemStack> taken() {
        return this.taken;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag pTag) {
        super.addAdditionalSaveData(pTag);
        ListTag list = new ListTag();
        for (ItemStack stack : this.taken) {
            if (!stack.isEmpty()) {
                list.add(stack.save(this.registryAccess()));
            }
        }
        pTag.put("Taken", list);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag pTag) {
        super.readAdditionalSaveData(pTag);
        this.taken.clear();
        ListTag list = pTag.getList("Taken", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            ItemStack.parse(this.registryAccess(), list.getCompound(i)).ifPresent(this.taken::add);
        }
    }
}
