package net.ridez.horror.entity.custom;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;
import net.ridez.horror.entity.CharacterData;
import net.ridez.horror.entity.ModTrades;
import net.ridez.horror.item.ModItems;

import java.util.List;

// Gustav: a levelled trader (LevelledTraderEntity). Level 1: he only buys Dust. Level 2: Dust Balls and Dust Bricks
// too. Level 3: every trade can be made GUSTAV_TRUSTED_USES times a day instead of GUSTAV_USES, and the Quest button
// comes up when he's right-clicked. In his quest's conversation (dialogue/gustav_quest.json) he begs for Dust and
// offers Her Favorite Dress; agreeing starts Gustav's Quest and adds the dress to his trades, and buying it finishes
// the quest (the dress goes to the unnamed man).
public class GustavEntity extends LevelledTraderEntity {
    public GustavEntity(EntityType<? extends GustavEntity> pType, Level pLevel) {
        super(pType, pLevel);
    }

    @Override
    protected List<MerchantOffer> offersFor(int pLevel) {
        return ModTrades.gustav(pLevel, this.quest() != CharacterData.QuestState.NOT_STARTED);
    }

    private CharacterData.QuestState quest() {
        return this.characterData().quest(this.characterName());
    }

    @Override
    protected boolean hasQuest() {
        return this.trustLevel() >= 3 && this.quest() != CharacterData.QuestState.DONE;
    }

    @Override
    public void startQuest(ServerPlayer pPlayer) {
        if (this.trustLevel() >= 3 && this.quest() == CharacterData.QuestState.NOT_STARTED) {
            this.characterData().setQuest(this.characterName(), CharacterData.QuestState.STARTED);
            this.announce("quest.horrormod.gustav.started");
        }
    }

    @Override
    protected void afterTrade(Player pPlayer, MerchantOffer pOffer) {
        if (pOffer.getResult().is(ModItems.her_favorite_dress.get()) && this.quest() == CharacterData.QuestState.STARTED) {
            this.characterData().setQuest(this.characterName(), CharacterData.QuestState.DONE);
            this.announce("quest.horrormod.gustav.done");
        }
        super.afterTrade(pPlayer, pOffer);
    }

    // Told to every player: the quests are everyone's.
    private void announce(String pKey) {
        ((ServerLevel) this.level()).getServer().getPlayerList().broadcastSystemMessage(
                Component.translatable(pKey).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), false);
    }
}
