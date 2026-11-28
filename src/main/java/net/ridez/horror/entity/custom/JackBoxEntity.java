package net.ridez.horror.entity.custom;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.ridez.horror.entity.CharacterData;
import net.ridez.horror.item.ModItems;

// The small jack-in-the-box on the stand beside the boy's throne in Avolition. Talking to the boy (UnnamedChildEntity:
// client/JackBoxScreen, a placeholder Talk and a gold Finish) unlocks it (for everyone: CharacterData,
// "jack_in_the_box" started); then right-clicking the box picks it up (the Crank item; it's gone from the stand for
// good: "jack_in_the_box" done). Until then it can't be taken. Later: the conversation, the winding, the ending (see
// design.md). Never saved: Avolition puts it back on its stand while it's still there to be taken.
public class JackBoxEntity extends Entity {
    public static final String QUEST = "jack_in_the_box";

    public JackBoxEntity(EntityType<?> pType, Level pLevel) {
        super(pType, pLevel);
        this.setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder pBuilder) {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag pTag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag pTag) {
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean hurt(net.minecraft.world.damagesource.DamageSource pSource, float pAmount) {
        return false;
    }

    @Override
    public InteractionResult interact(Player pPlayer, InteractionHand pHand) {
        if (!(pPlayer instanceof ServerPlayer player) || !(this.level() instanceof ServerLevel level)) {
            return InteractionResult.SUCCESS;
        }
        CharacterData data = CharacterData.get(level.getServer());
        if (data.quest(QUEST) == CharacterData.QuestState.STARTED) {
            this.takenBy(player);                                   // (wound later, in the hand: CrankItem)
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    // Picked up: the player takes the box (the Crank item), and it's gone from the stand.
    public void takenBy(ServerPlayer pPlayer) {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        CharacterData data = CharacterData.get(level.getServer());
        if (data.quest(QUEST) != CharacterData.QuestState.STARTED) {
            return;
        }
        ItemStack box = new ItemStack(ModItems.crank.get());
        if (!pPlayer.getInventory().add(box)) {
            pPlayer.drop(box, false);
        }
        data.setQuest(QUEST, CharacterData.QuestState.DONE);
        this.discard();
    }

    // From the boy's screen's Finish: the box can be picked up now.
    public static void unlock(ServerLevel pLevel) {
        CharacterData data = CharacterData.get(pLevel.getServer());
        if (data.quest(QUEST) == CharacterData.QuestState.NOT_STARTED) {
            data.setQuest(QUEST, CharacterData.QuestState.STARTED);
        }
    }
}
