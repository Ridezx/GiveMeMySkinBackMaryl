package net.ridez.horror.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.ridez.horror.entity.custom.TraderEntity;
import net.ridez.horror.network.ModNetwork;

import java.util.ArrayList;
import java.util.List;

// Right-clicking a trader: the trader's name, and under it the buttons Talk, Trade (unless he has nothing to trade),
// Quest (when he has a quest for the players) and Close, one above the other with a sliver of space between, in the
// main menu's look (HorrorTitleScreen.MenuButton: the blood smear that flows under the pointer), with the world left
// clear behind them (the trader turned to face the player). Close, Escape, or walking off lets the trader go.
public class TraderChoiceScreen extends Screen {
    private static final int BUTTON_WIDTH = 150, BUTTON_HEIGHT = 20, GAP = 3, NAME_SPACE = 26;
    private final TraderEntity trader;
    private final boolean trades;
    private final boolean quest;
    private boolean handedOn;                                  // (Talk or Trade took over: the trader stays held)
    private int top;

    public TraderChoiceScreen(TraderEntity pTrader, boolean pTrades, boolean pQuest) {
        super(pTrader.getDisplayName());
        this.trader = pTrader;
        this.trades = pTrades;
        this.quest = pQuest;
    }

    @Override
    protected void init() {
        List<Button> buttons = new ArrayList<>();
        int index = 0;
        buttons.add(new HorrorTitleScreen.MenuButton(index++, Component.translatable("gui.horrormod.trader.talk"), b -> this.talk("")));
        if (this.trades) {
            buttons.add(new HorrorTitleScreen.MenuButton(index++, Component.translatable("gui.horrormod.trader.trade"), b -> this.trade()));
        }
        if (this.quest) {
            buttons.add(new HorrorTitleScreen.MenuButton(index++, Component.translatable("gui.horrormod.trader.quest"), b -> this.quest()));
        }
        buttons.add(new HorrorTitleScreen.MenuButton(index, Component.translatable("gui.horrormod.trader.close"), b -> this.onClose()));
        // low on the screen, under the character: his name, then the buttons
        int stack = buttons.size() * (BUTTON_HEIGHT + GAP) - GAP;
        this.top = this.height - 36 - stack - NAME_SPACE;
        int y = this.top + NAME_SPACE;
        int x = this.width / 2 - Math.round(BUTTON_WIDTH * 0.4F);       // (one column, about the screen's middle: the smears
        for (Button button : buttons) {                                 //  are different lengths, so the words start together)
            button.setRectangle(BUTTON_WIDTH, BUTTON_HEIGHT, x, y);
            this.addRenderableWidget(button);
            y += BUTTON_HEIGHT + GAP;
        }
    }

    // Talk (the conversation dialogue/<trader>.json) or Quest (dialogue/<trader>_quest.json).
    private void talk(String pConversation) {
        this.handedOn = true;
        this.minecraft.setScreen(new TraderDialogueScreen(this.trader, pConversation));
    }

    // Quest: its conversation, if it has one (dialogue/<trader>_quest.json); otherwise the quest starts straight away.
    private void quest() {
        if (TraderDialogue.load(net.minecraft.world.entity.EntityType.getKey(this.trader.getType()), "_quest") != null) {
            this.talk("_quest");
            return;
        }
        ModNetwork.sendToServer(new ModNetwork.TraderAction(this.trader.getId(), ModNetwork.TraderAction.Choice.START_QUEST));
        this.onClose();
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
        TraderTalkClient.face(this.trader);                         // (the view turning to them)
        super.render(pGuiGraphics, pMouseX, pMouseY, pPartialTick);
        TraderDialogueScreen.drawName(pGuiGraphics, this.font, this.title, this.width / 2, this.top, 2.0F);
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
