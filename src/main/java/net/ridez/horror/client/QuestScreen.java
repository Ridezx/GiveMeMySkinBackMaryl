package net.ridez.horror.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.ridez.horror.entity.CharacterData;
import net.ridez.horror.quest.QuestBook;

import java.util.List;

// The quest menu (J): a dark panel in the mod's colours (like the trader conversations). Down the left, the main
// quests, each with how many of its subquests are done; the one picked is shown on the right: its description, then
// its subquests, each with where it stands (not started, in progress, done) and where its character lives (the
// village's coordinates, once they've been found; "not found yet" before). Clicking a subquest shows its description
// at the foot. Escape or J closes it.
public class QuestScreen extends Screen {
    private static final int PANEL = 0xE60C0909, EDGE = 0xFF5A1414, RED = 0xFFA0262A, TEXT = 0xFFD8C4BC, DIM = 0xFF8A7A76;
    private static final int LIT = 0x40A0262A;
    private static final int STARTED = 0xFFD8A040, DONE = 0xFF8FBF7A;
    private static final int LIST_WIDTH = 120, PAD = 10, ROW = 22;
    private final List<QuestBook.SubState> states;
    private int quest, sub = -1;
    private int x0, y0, w, h;

    public QuestScreen(List<QuestBook.SubState> pStates) {
        super(Component.translatable("quest.horrormod.menu"));
        this.states = pStates;
    }

    @Override
    protected void init() {
        this.w = Math.min(this.width - 40, 440);
        this.h = Math.min(this.height - 40, 270);
        this.x0 = (this.width - this.w) / 2;
        this.y0 = (this.height - this.h) / 2;
    }

    private QuestBook.SubState state(String pId) {
        for (QuestBook.SubState s : this.states) {
            if (s.id().equals(pId)) return s;
        }
        return null;
    }

    private int done(QuestBook.Quest pQuest) {
        int done = 0;
        for (QuestBook.Sub s : pQuest.subs()) {
            QuestBook.SubState st = this.state(s.id());
            if (st != null && st.state() == CharacterData.QuestState.DONE) done++;
        }
        return done;
    }

    // ---------------------------------------------------------------- layout
    private int listY(int pIndex) {
        return this.y0 + PAD + 18 + pIndex * ROW;
    }

    private int detailX() {
        return this.x0 + PAD + LIST_WIDTH + PAD;
    }

    private int subsY() {
        return this.y0 + PAD + 18 + 12 + 3 * (this.font.lineHeight + 1) + 6;
    }

    private int subY(int pIndex) {
        return this.subsY() + pIndex * ROW;
    }

    @Override
    public void render(GuiGraphics pG, int pMouseX, int pMouseY, float pPartialTick) {
        super.render(pG, pMouseX, pMouseY, pPartialTick);
        pG.fill(this.x0, this.y0, this.x0 + this.w, this.y0 + this.h, PANEL);
        pG.renderOutline(this.x0 - 1, this.y0 - 1, this.w + 2, this.h + 2, EDGE);
        pG.drawString(this.font, this.title, this.x0 + PAD, this.y0 + PAD, RED);
        int split = this.x0 + PAD + LIST_WIDTH + PAD / 2;
        pG.fill(split, this.y0 + PAD + 14, split + 1, this.y0 + this.h - PAD, EDGE);
        // the main quests
        for (int i = 0; i < QuestBook.QUESTS.size(); i++) {
            QuestBook.Quest q = QuestBook.QUESTS.get(i);
            int y = this.listY(i);
            boolean over = this.inside(pMouseX, pMouseY, this.x0 + PAD, y - 2, LIST_WIDTH, ROW - 2);
            if (i == this.quest || over) pG.fill(this.x0 + PAD - 2, y - 2, this.x0 + PAD + LIST_WIDTH, y + ROW - 4, LIT);
            pG.drawString(this.font, Component.translatable("quest.horrormod." + q.id()), this.x0 + PAD, y, i == this.quest ? TEXT : DIM);
            pG.drawString(this.font, Component.translatable("quest.horrormod.progress", this.done(q), q.subs().size()), this.x0 + PAD, y + 10, DIM);
        }
        // the one picked: its name, description, subquests
        QuestBook.Quest q = QuestBook.QUESTS.get(this.quest);
        int dx = this.detailX(), dw = this.x0 + this.w - PAD - dx;
        pG.drawString(this.font, Component.translatable("quest.horrormod." + q.id()), dx, this.y0 + PAD + 18, RED);
        int y = this.y0 + PAD + 30;
        for (FormattedText line : this.font.getSplitter().splitLines(Component.translatable("quest.horrormod." + q.id() + ".desc"), dw, Style.EMPTY)) {
            pG.drawString(this.font, line.getString(), dx, y, TEXT);
            y += this.font.lineHeight + 1;
        }
        for (int i = 0; i < q.subs().size(); i++) {
            QuestBook.Sub s = q.subs().get(i);
            QuestBook.SubState st = this.state(s.id());
            int sy = this.subY(i);
            boolean over = this.inside(pMouseX, pMouseY, dx, sy - 2, dw, ROW - 2);
            if (i == this.sub || over) pG.fill(dx - 2, sy - 2, dx + dw, sy + ROW - 4, LIT);
            CharacterData.QuestState state = st == null ? CharacterData.QuestState.NOT_STARTED : st.state();
            int colour = state == CharacterData.QuestState.DONE ? DONE : state == CharacterData.QuestState.STARTED ? STARTED : DIM;
            pG.drawString(this.font, Component.translatable("quest.horrormod.sub." + s.id()), dx, sy, TEXT);
            Component badge = Component.translatable("quest.horrormod.state." + state.name().toLowerCase());
            pG.drawString(this.font, badge, dx + dw - this.font.width(badge), sy, colour);
            Component where = st != null && st.found()
                    ? Component.translatable("quest.horrormod.lives", st.village().getX(), st.village().getZ())
                    : Component.translatable("quest.horrormod.not_found");
            pG.drawString(this.font, where, dx + 6, sy + 10, DIM);
        }
        // the subquest picked: its description, at the foot
        if (this.sub >= 0) {
            QuestBook.Sub s = q.subs().get(this.sub);
            int fy = this.subY(q.subs().size()) + 4;
            pG.fill(dx - 2, fy - 4, dx + dw, fy - 3, EDGE);
            for (FormattedText line : this.font.getSplitter().splitLines(Component.translatable("quest.horrormod.sub." + s.id() + ".desc"), dw, Style.EMPTY)) {
                if (fy > this.y0 + this.h - PAD - this.font.lineHeight) break;
                pG.drawString(this.font, line.getString(), dx, fy, TEXT);
                fy += this.font.lineHeight + 1;
            }
        }
    }

    private boolean inside(double pX, double pY, int pX0, int pY0, int pW, int pH) {
        return pX >= pX0 && pX < pX0 + pW && pY >= pY0 && pY < pY0 + pH;
    }

    @Override
    public boolean mouseClicked(double pMouseX, double pMouseY, int pButton) {
        for (int i = 0; i < QuestBook.QUESTS.size(); i++) {
            if (this.inside(pMouseX, pMouseY, this.x0 + PAD, this.listY(i) - 2, LIST_WIDTH, ROW - 2)) {
                this.quest = i;
                this.sub = -1;
                return true;
            }
        }
        int dx = this.detailX(), dw = this.x0 + this.w - PAD - dx;
        List<QuestBook.Sub> subs = QuestBook.QUESTS.get(this.quest).subs();
        for (int i = 0; i < subs.size(); i++) {
            if (this.inside(pMouseX, pMouseY, dx, this.subY(i) - 2, dw, ROW - 2)) {
                this.sub = this.sub == i ? -1 : i;
                return true;
            }
        }
        return super.mouseClicked(pMouseX, pMouseY, pButton);
    }

    @Override
    public boolean keyPressed(int pKeyCode, int pScanCode, int pModifiers) {
        if (QuestClient.OPEN_QUESTS.matches(pKeyCode, pScanCode)) {
            this.onClose();
            return true;
        }
        return super.keyPressed(pKeyCode, pScanCode, pModifiers);
    }

    @Override
    public void renderBackground(GuiGraphics pG, int pMouseX, int pMouseY, float pPartialTick) {
        pG.fillGradient(0, 0, this.width, this.height, 0x80000000, 0xA0000000);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
