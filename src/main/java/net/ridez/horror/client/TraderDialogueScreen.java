package net.ridez.horror.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.ridez.horror.entity.custom.TraderEntity;
import net.ridez.horror.network.ModNetwork;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

// Talking to a trader, like a film's subtitles (after Baldur's Gate 3): no boxes, only words over the world, low on
// the screen (the trader, facing the player, left clear above): his name, his line centred under it, typed out letter
// by letter, and then the player's responses (up to four) under that, numbered. Clicking a response (or pressing its number) brings up his reply, and so on until
// the conversation ends. Clicking (or Space / Enter) while he's still speaking shows the whole line at once. The lines
// come from TraderDialogue. Escape, or walking off, ends it and lets the trader go.
public class TraderDialogueScreen extends Screen {
    static final int NAME = 0xFFA0262A, NAME_BRIGHT = 0xFFE8483E, NAME_EDGE = 0xFF1A0505;
    private static final int NUMBER = 0xFF7A3030, NUMBER_LIT = NAME;
    private static final int TEXT = 0xFFF2ECE6, RESPONSE = 0xFFC2B29A, RESPONSE_LIT = 0xFFFFF6E4;
    private static final int MAX_WIDTH = 380, PAD = 0, NUMBER_WIDTH = 14, RESPONSE_GAP = 3, BOTTOM_MARGIN = 34;
    private static final float CHARS_PER_TICK = 4.0F;
    private final TraderEntity trader;
    @Nullable
    private final TraderDialogue dialogue;
    private TraderDialogue.Line line;
    // the laid-out line and responses (redone when the line changes or the window is resized)
    private final List<String> text = new ArrayList<>();
    private final List<List<String>> responses = new ArrayList<>();
    private final List<int[]> responseBounds = new ArrayList<>();   // (top and bottom of each response, on screen)
    private int panelX, panelY, panelWidth, panelHeight, textLength;
    private int ticks;
    private boolean typed;

    public TraderDialogueScreen(TraderEntity pTrader, String pConversation) {
        super(pTrader.getDisplayName());
        this.trader = pTrader;
        this.dialogue = TraderDialogue.load(EntityType.getKey(pTrader.getType()), pConversation);
        TraderDialogue.Line start = this.dialogue == null ? null : this.dialogue.line(this.dialogue.start());
        this.line = start != null ? start : new TraderDialogue.Line("...", List.of());
    }

    @Override
    protected void init() {
        this.layout();
    }

    // What the player can say now: the line's responses, or just "leave" when it has none.
    private List<String> responseTexts() {
        if (this.line.responses().isEmpty()) {
            return List.of(Component.translatable("gui.horrormod.trader.end").getString());
        }
        return this.line.responses().stream().map(TraderDialogue.Response::text).toList();
    }

    private void layout() {
        this.panelWidth = Math.min(this.width - 32, MAX_WIDTH);
        int inner = this.panelWidth - 2 * PAD;
        int lineHeight = this.font.lineHeight + 2;
        this.text.clear();
        this.textLength = 0;
        for (FormattedText part : this.font.getSplitter().splitLines(this.line.text(), inner, Style.EMPTY)) {
            this.text.add(part.getString());
            this.textLength += part.getString().length();
        }
        this.responses.clear();
        int responseLines = 0;
        for (String response : this.responseTexts()) {
            List<String> wrapped = new ArrayList<>();
            for (FormattedText part : this.font.getSplitter().splitLines(response, inner - NUMBER_WIDTH, Style.EMPTY)) {
                wrapped.add(part.getString());
            }
            this.responses.add(wrapped);
            responseLines += wrapped.size();
        }
        this.panelHeight = PAD + lineHeight + 4 + this.text.size() * lineHeight + 8
                + responseLines * lineHeight + (this.responses.size() - 1) * RESPONSE_GAP + PAD;
        this.panelX = (this.width - this.panelWidth) / 2;
        this.panelY = this.height - BOTTOM_MARGIN - this.panelHeight;
        this.responseBounds.clear();
        int y = this.panelY + PAD + lineHeight + 4 + this.text.size() * lineHeight + 8;
        for (List<String> wrapped : this.responses) {
            int bottom = y + wrapped.size() * lineHeight;
            this.responseBounds.add(new int[] {y - 1, bottom - 1});
            y = bottom + RESPONSE_GAP;
        }
    }

    private void show(TraderDialogue.Line pLine) {
        this.line = pLine;
        this.ticks = 0;
        this.typed = false;
        this.layout();
    }

    private void choose(int pIndex) {
        if (!this.typed || pIndex < 0 || pIndex >= this.responses.size()) {
            return;
        }
        if (this.line.responses().isEmpty()) {
            this.onClose();
            return;
        }
        TraderDialogue.Response response = this.line.responses().get(pIndex);
        if ("start_quest".equals(response.action())) {
            ModNetwork.sendToServer(new ModNetwork.TraderAction(this.trader.getId(), ModNetwork.TraderAction.Choice.START_QUEST));
        }
        TraderDialogue.Line next = this.dialogue == null ? null : this.dialogue.line(response.next());
        if (next == null) {
            this.onClose();                                    // (a response that leads nowhere ends it)
        } else {
            this.show(next);
        }
    }

    private int shownChars(float pPartialTick) {
        return this.typed ? this.textLength : Math.min(this.textLength, (int) ((this.ticks + pPartialTick) * CHARS_PER_TICK));
    }

    @Override
    public void tick() {
        if (!TraderTalkClient.inReach(this.trader)) {
            this.onClose();
            return;
        }
        this.ticks++;
        if (!this.typed && this.ticks * CHARS_PER_TICK >= this.textLength) {
            this.typed = true;
        }
    }

    private int hovered(double pMouseX, double pMouseY) {
        if (pMouseX < this.panelX || pMouseX >= this.panelX + this.panelWidth) {
            return -1;
        }
        for (int i = 0; i < this.responseBounds.size(); i++) {
            int[] bounds = this.responseBounds.get(i);
            if (pMouseY >= bounds[0] && pMouseY < bounds[1]) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public boolean mouseClicked(double pMouseX, double pMouseY, int pButton) {
        if (pButton != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return false;
        }
        if (!this.typed) {
            this.typed = true;
        } else {
            this.choose(this.hovered(pMouseX, pMouseY));
        }
        return true;
    }

    @Override
    public boolean keyPressed(int pKeyCode, int pScanCode, int pModifiers) {
        if (pKeyCode >= GLFW.GLFW_KEY_1 && pKeyCode <= GLFW.GLFW_KEY_4) {
            this.choose(pKeyCode - GLFW.GLFW_KEY_1);
            return true;
        }
        if (pKeyCode == GLFW.GLFW_KEY_SPACE || pKeyCode == GLFW.GLFW_KEY_ENTER || pKeyCode == GLFW.GLFW_KEY_KP_ENTER) {
            if (!this.typed) {
                this.typed = true;
            } else if (this.line.responses().isEmpty()) {
                this.onClose();
            }
            return true;
        }
        return super.keyPressed(pKeyCode, pScanCode, pModifiers);
    }

    @Override
    public void removed() {
        ModNetwork.sendToServer(new ModNetwork.TraderAction(this.trader.getId(), ModNetwork.TraderAction.Choice.LEAVE));
    }

    @Override
    public void render(GuiGraphics pGuiGraphics, int pMouseX, int pMouseY, float pPartialTick) {
        TraderTalkClient.face(this.trader);                         // (the view turning to them)
        super.render(pGuiGraphics, pMouseX, pMouseY, pPartialTick);
        int x0 = this.panelX, y0 = this.panelY, centre = x0 + this.panelWidth / 2;
        int lineHeight = this.font.lineHeight + 2;
        int y = y0 + PAD;
        drawName(pGuiGraphics, this.font, this.title, centre, y - 6, 1.5F);
        y += lineHeight + 4;
        // the line, centred, typed out (each row placed by its whole width, so it doesn't shift as it's typed)
        int left = this.shownChars(pPartialTick);
        for (String part : this.text) {
            if (left <= 0) {
                break;
            }
            pGuiGraphics.drawString(this.font, part.substring(0, Mth.clamp(left, 0, part.length())), centre - this.font.width(part) / 2, y, TEXT);
            left -= part.length();
            y += lineHeight;
        }
        if (!this.typed) {
            return;
        }
        // the responses, numbered, the one under the mouse lit
        int lit = this.hovered(pMouseX, pMouseY);
        for (int i = 0; i < this.responses.size(); i++) {
            int colour = i == lit ? RESPONSE_LIT : RESPONSE;
            int ry = this.responseBounds.get(i)[0] + 1;
            pGuiGraphics.drawString(this.font, (i + 1) + ".", x0 + PAD, ry, i == lit ? NUMBER_LIT : NUMBER);
            for (String part : this.responses.get(i)) {
                pGuiGraphics.drawString(this.font, part, x0 + PAD + NUMBER_WIDTH, ry, colour);
                ry += lineHeight;
            }
        }
    }

    // A character's name, large and clear over the world: bright red with a dark edge all round, centred on x, its top at y.
    static void drawName(GuiGraphics pGuiGraphics, net.minecraft.client.gui.Font pFont, Component pName, int pX, int pY, float pScale) {
        pGuiGraphics.pose().pushPose();
        pGuiGraphics.pose().translate(pX, pY, 0);
        pGuiGraphics.pose().scale(pScale, pScale, 1.0F);
        int w = pFont.width(pName);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                if (dx != 0 || dy != 0) {
                    pGuiGraphics.drawString(pFont, pName.getString(), -w / 2 + dx, dy, NAME_EDGE, false);
                }
            }
        }
        pGuiGraphics.drawString(pFont, pName.getString(), -w / 2, 0, NAME_BRIGHT, false);
        pGuiGraphics.pose().popPose();
    }

    @Override
    public void renderBackground(GuiGraphics pGuiGraphics, int pMouseX, int pMouseY, float pPartialTick) {
        // (no blur or darkening: the trader stays in view above the words)
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
