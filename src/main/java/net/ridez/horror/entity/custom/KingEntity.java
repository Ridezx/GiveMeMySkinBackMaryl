package net.ridez.horror.entity.custom;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;
import net.ridez.horror.entity.ModTrades;

import java.util.List;

// King: a levelled trader (LevelledTraderEntity). At level 3 he trades the Meteorite Pickaxe, the one tool that can
// break the asteroids in the Torture dimension's caves, for a Toy Gun. (His level 1 and 2 trades are placeholders.)
// Trading with him isn't a crime: it doesn't go on the Sandman record.
public class KingEntity extends LevelledTraderEntity {
    public KingEntity(EntityType<? extends KingEntity> pType, Level pLevel) {
        super(pType, pLevel);
    }

    @Override
    protected List<MerchantOffer> offersFor(int pLevel) {
        return ModTrades.king(pLevel);
    }

    @Override
    protected boolean countsOnRecord() {
        return false;
    }
}
