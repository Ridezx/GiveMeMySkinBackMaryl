package net.ridez.horror.entity.custom;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;

// A trader whose trust grows with every trade the players make with him (shared by everyone in the world, kept in
// CharacterData, so it survives him dying and coming back): level 1 to start, level 2 after LEVEL_2_TRADES trades,
// level 3 after LEVEL_3_TRADES. offersFor gives his trades for each level. The trade screen shows his level and a
// progress bar to the next one; new trades show straight away when he levels up.
public abstract class LevelledTraderEntity extends TraderEntity {
    public static final int LEVEL_2_TRADES = 10, LEVEL_3_TRADES = 40;

    protected LevelledTraderEntity(EntityType<? extends LevelledTraderEntity> pType, Level pLevel) {
        super(pType, pLevel, List::of);
    }

    protected abstract List<MerchantOffer> offersFor(int pLevel);

    protected static int levelFor(int pTrades) {
        return pTrades >= LEVEL_3_TRADES ? 3 : pTrades >= LEVEL_2_TRADES ? 2 : 1;
    }

    protected int trustLevel() {
        return levelFor(this.characterData().trades(this.characterName()));
    }

    // His trades for his level, keeping how often each has been used today.
    @Override
    protected void prepareOffers() {
        List<MerchantOffer> fresh = this.offersFor(this.trustLevel());
        List<MerchantOffer> old = List.copyOf(this.getOffers());
        this.getOffers().clear();
        for (MerchantOffer offer : fresh) {
            int uses = old.stream().filter(o -> o.getResult().is(offer.getResult().getItem()) && o.getItemCostA().item().equals(offer.getItemCostA().item()))
                    .findFirst().map(MerchantOffer::getUses).orElse(0);
            this.getOffers().add(new MerchantOffer(offer.getItemCostA(), Optional.empty(), offer.getResult(), Math.min(uses, offer.getMaxUses()),
                    offer.getMaxUses(), offer.getXp(), offer.getPriceMultiplier()));
        }
    }

    @Override
    protected int tradeLevel() {
        return this.trustLevel();
    }

    // The trade screen's progress bar uses vanilla's villager XP steps (10 to level 2, 70 to level 3), so the trades
    // made are spread over those.
    @Override
    public int getVillagerXp() {
        if (this.level().isClientSide()) {
            return 0;
        }
        int trades = this.characterData().trades(this.characterName());
        return trades < LEVEL_2_TRADES ? trades
                : trades < LEVEL_3_TRADES ? 10 + (trades - LEVEL_2_TRADES) * 60 / (LEVEL_3_TRADES - LEVEL_2_TRADES) : 70;
    }

    @Override
    public boolean showProgressBar() {
        return !this.level().isClientSide() && this.trustLevel() < 3;
    }

    @Override
    protected void afterTrade(Player pPlayer, MerchantOffer pOffer) {
        int trades = this.characterData().trades(this.characterName());
        if (levelFor(trades) != levelFor(trades - 1) && pPlayer instanceof ServerPlayer player && player.containerMenu instanceof MerchantMenu menu) {
            this.prepareOffers();
            player.sendMerchantOffers(menu.containerId, this.getOffers(), this.trustLevel(), this.getVillagerXp(), this.showProgressBar(), this.canRestock());
        }
    }
}
