package net.ridez.horror.client;

import net.minecraft.client.Minecraft;
import net.ridez.horror.entity.custom.TraderEntity;
import net.ridez.horror.network.ModNetwork;

// The player's side of right-clicking a trader: the server has stopped it and turned it to face them, and asks for
// the Talk / Trade choice to be shown (with Quest when the character has a quest for the players now).
public class TraderTalkClient {
    private TraderTalkClient() {
    }

    public static void openChoice(int pEntityId, boolean pTrades, boolean pQuest) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null && minecraft.level.getEntity(pEntityId) instanceof TraderEntity trader) {
            minecraft.setScreen(new TraderChoiceScreen(trader, pTrades, pQuest));
        } else {
            ModNetwork.sendToServer(new ModNetwork.TraderAction(pEntityId, ModNetwork.TraderAction.Choice.LEAVE));
        }
    }

    // True while the player is still close enough to the trader to keep talking (the screens close otherwise).
    static boolean inReach(TraderEntity pTrader) {
        Minecraft minecraft = Minecraft.getInstance();
        return pTrader.isAlive() && !pTrader.isRemoved() && minecraft.player != null
                && minecraft.player.distanceToSqr(pTrader) <= TraderEntity.MAX_TALK_DISTANCE_SQR;
    }
}
