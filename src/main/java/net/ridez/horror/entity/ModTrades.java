package net.ridez.horror.entity;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.ItemLike;
import net.ridez.horror.block.ModBlocks;
import net.ridez.horror.item.ModItems;

import java.util.ArrayList;
import java.util.List;

// Each trader's trades. "Buys" = the player gives the item and gets paid; "sells" = the player pays.
//
// Balance: Dust, Dust Balls (4 Dust) and Dust Bricks (16 Dust) convert freely by crafting, so prices are
// compared per Dust. Gustav pays at most ~0.33 emeralds' worth per Dust (Bricks at 5 = 0.31, Balls 0.25,
// 5 Coal ~0.33 since fishermen buy 15 Coal per emerald); Walter charges 0.5 per Dust on everything.
// Keep Walter's per-Dust price above Gustav's, or players can buy from Walter and sell to Gustav forever.
public class ModTrades {
    // Uses per trade before it locks until the next day's restock.
    private static final int MAX_USES = 12;

    // Gustav buys Dust goods, more as he comes to trust the players (GustavEntity): at level 1 only Dust, at level 2
    // Dust Balls and Dust Bricks too, at level 3 each trade can be made twice as often, and once his quest has been
    // started he'll part with Her Favorite Dress. (The xp is only what fills the trade screen's progress bar.)
    public static final int GUSTAV_USES = 5, GUSTAV_TRUSTED_USES = 10;

    public static List<MerchantOffer> gustav(int level, boolean sellsDress) {
        int uses = level >= 3 ? GUSTAV_TRUSTED_USES : GUSTAV_USES;
        int xp = level == 1 ? 1 : 2;
        List<MerchantOffer> offers = new ArrayList<>();
        offers.add(trade(ModItems.dust.get(), 1, Items.COAL, 5, uses, xp));
        offers.add(trade(ModItems.dust.get(), 1, Items.COOKED_BEEF, 3, uses, xp));
        if (level >= 2) {
            offers.add(trade(ModItems.dust_ball.get(), 4, Items.EMERALD, 4, uses, xp));
            offers.add(trade(ModBlocks.dustbricks.get(), 1, Items.EMERALD, 5, uses, xp));
        }
        if (sellsDress) {
            offers.add(trade(ModBlocks.dustbricks.get(), 5, ModItems.her_favorite_dress.get(), 1, uses, xp));
        }
        return offers;
    }

    // King: placeholder trades at levels 1 and 2 (to be decided), and at level 3 the Meteorite Pickaxe for a Toy Gun.
    public static List<MerchantOffer> king(int level) {
        List<MerchantOffer> offers = new ArrayList<>();
        offers.add(trade(Items.EMERALD, 1, Items.BREAD, 6, GUSTAV_USES, 1));
        offers.add(trade(Items.COAL, 10, Items.EMERALD, 1, GUSTAV_USES, 1));
        if (level >= 2) {
            offers.add(trade(Items.EMERALD, 3, Items.IRON_INGOT, 2, GUSTAV_USES, 2));
            offers.add(trade(Items.LEATHER, 6, Items.EMERALD, 1, GUSTAV_USES, 2));
        }
        if (level >= 3) {
            offers.add(trade(ModItems.toy_gun.get(), 1, ModItems.meteorite_pickaxe.get(), 1, 3, 2));
        }
        return offers;
    }

    // Walter sells Dust goods.
    public static List<MerchantOffer> walter() {
        return List.of(
                trade(Items.EMERALD, 1, ModItems.dust.get(), 2),
                trade(Items.EMERALD, 20, ModItems.dust_ball.get(), 10),
                trade(Items.EMERALD, 8, ModBlocks.dustbricks.get(), 1));
    }

    // Frank sells the items otherwise only found around the world.
    public static List<MerchantOffer> frank() {
        return List.of(
                trade(Items.EMERALD, 10, ModItems.crank.get(), 1),
                trade(Items.EMERALD, 10, ModItems.heroine.get(), 1),
                trade(Items.EMERALD, 10, ModBlocks.speedy_car.get(), 1),
                trade(Items.IRON_INGOT, 10, ModItems.cloth_strap.get(), 1));
    }

    private static MerchantOffer trade(ItemLike cost, int costCount, ItemLike result, int resultCount) {
        return trade(cost, costCount, result, resultCount, MAX_USES, 1);
    }

    private static MerchantOffer trade(ItemLike cost, int costCount, ItemLike result, int resultCount, int maxUses, int xp) {
        return new MerchantOffer(new ItemCost(cost, costCount), new ItemStack(result, resultCount), maxUses, xp, 0.0F);
    }
}
