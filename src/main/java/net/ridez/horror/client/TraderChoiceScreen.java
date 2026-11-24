package net.ridez.horror.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.ridez.horror.entity.custom.TraderEntity;
import net.ridez.horror.network.ModNetwork;

import java.util.ArrayList;
import java.util.List;

// Right-clicking a trader: the trader's name and the buttons Talk, Trade (unless he has nothing to trade) and Quest
// (when he has a quest for the players), below the middle of the screen, with the world left clear behind them (the trader turned to face
// the player). Escape, or walking off, lets the trader go.
public class TraderChoiceScreen extends Screen {
    private static final int BUTTON_WIDTH = 90, BUTTON_HEIGHT = 20, GAP = 8;
    private final TraderEntity trader;
    private final boolean trades;
    private final boolean quest;
    private boolean handedOn;                                  // (Talk or Trade took over: the trader stays held)

    public TraderChoiceScreen(TraderEntity pTrader, boolean pTrades, boolean pQuest) {
        super(pTrader.getDisplayName());
        this.trader = pTrader;
        this.trades = pTrades;
        this.quest = pQuest;
    }

    @Override
    protected void init() {
        List<Button> buttons = new ArrayList<>();
        buttons.add(Button.builder(Component.translatable("gui.horrormod.trader.talk"), b -> this.talk("")).build());
        if (this.trades) {
            buttons.add(Button.builder(Component.translatable("gui.horrormod.trader.trade"), b -> this.trade()).build());
        }
        if (this.quest) {
            buttons.add(Button.builder(Component.translatable("gui.horrormod.trader.quest"), b -> this.talk("_quest")).build());
        }
        int x = this.width / 2 - (buttons.size() * BUTTON_WIDTH + (buttons.size() - 1) * GAP) / 2;
        for (Button button : buttons) {
            button.setRectangle(BUTTON_WIDTH, BUTTON_HEIGHT, x, this.height / 2 + 40);
            this.addRenderableWidget(button);
            x += BUTTON_WIDTH + GAP;
        }
    }

    // Talk (the conversation dialogue/<trader>.json) or Quest (dialogue/<trader>_quest.json).
    private void talk(String pConversation) {
        this.handedOn = true;
        this.minecraft.setScreen(new TraderDialogueScreen(this.trader, pConversation));
    }

    private void trade() {
        this.handedOn = true;
        ModNetwork.sendToServer(new ModNetwork.TraderAction(this.trader.getId(), ModNetwork.TraderAction.Choice.TRADE));
        this.minecraft.setScreen(null);                        // (the trades open over the world when the server sends them)
    }

    @Override
    public void tick() {
        if (!TraderTalkClient.inReach(this.trader)) {
            this.onClose();
        }
    }

    @Override
    public void removed() {
        if (!this.handedOn) {
            ModNetwork.sendToServer(new ModNetwork.TraderAction(this.trader.getId(), ModNetwork.TraderAction.Choice.LEAVE));
        }
    }

    @Override
    public void render(GuiGraphics pGuiGraphics, int pMouseX, int pMouseY, float pPartialTick) {
        super.render(pGuiGraphics, pMouseX, pMouseY, pPartialTick);
        pGuiGraphics.drawCenteredString(this.font, this.title, this.width / 2, this.height / 2 + 26, TraderDialogueScreen.NAME);
    }

    @Override
    public void renderBackground(GuiGraphics pGuiGraphics, int pMouseX, int pMouseY, float pPartialTick) {
        // (no blur or darkening: the trader stays in view)
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
