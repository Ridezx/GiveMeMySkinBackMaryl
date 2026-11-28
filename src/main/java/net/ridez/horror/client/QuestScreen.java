package net.ridez.horror.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.ridez.horror.HorrorMod;
import net.ridez.horror.entity.CharacterData;
import net.ridez.horror.item.ModItems;
import net.ridez.horror.network.ModNetwork;
import net.ridez.horror.quest.QuestBook;

import java.util.ArrayList;
import java.util.List;

// The quest book (J), after FTB Quests' look (which has no Forge 1.21 build). Down the left, a sidebar: the mod's name,
// then groups of chapters, each group folding open and shut: "The Unnamed Man" (his quest), "Subjects" (one chapter per
// character; a question mark, shrouded, until they've been found) and "About & Info" (the user's page: about them and
// the mod, support links, the community, a thank-you). On the right, the chapter picked: its quests as round icons
// joined by lines (grey not started, gold in progress, green done, dark and "?" for someone not met yet); hovering one
// shows its name, where it stands and what it asks; the Unnamed Man's own quest has a Start button until it's started
// (for now: later a cutscene starts it). About & Info shows its text instead. Escape or J closes it.
public class QuestScreen extends Screen {
    private static final int BACK = 0xE0100C0C, SIDEBAR = 0xF0141010, EDGE = 0xFF5A1414, RED = 0xFFC0302C;
    private static final int TEXT = 0xFFE8DCD4, DIM = 0xFF8A7A76, LIT = 0x40A0262A;
    private static final int GROUP_UNNAMED = 0xFFE04A3A, GROUP_SUBJECTS = 0xFFD8A040, GROUP_ABOUT = 0xFF7AB8D8;
    private static final int NOT_STARTED = 0xFF6A6260, STARTED = 0xFFD8A040, DONE = 0xFF7ABF6A, UNKNOWN = 0xFF2A2424;
    private static final int SIDEBAR_W = 150, ROW = 12, NODE = 13;
    private final List<QuestBook.SubState> states;
    private final boolean[] open = {true, true, true};
    private String chapter = "unnamed_man";                         // ("unnamed_man", "subject:<name>", "about")
    private final List<Row> rows = new ArrayList<>();
    private final List<Node> nodes = new ArrayList<>();

    private record Row(int group, String chapter, int y) {
    }

    // A quest on the map: where it is (its middle), its icon, its title and text, its state, whether it's known.
    private record Node(int x, int y, ItemStack icon, Component title, Component text, CharacterData.QuestState state, boolean known,
                        boolean main) {
    }

    public QuestScreen(List<QuestBook.SubState> pStates) {
        super(Component.translatable("quest.horrormod.book.title"));
        this.states = pStates;
    }

    @Override
    protected void init() {
        this.layoutSidebar();
        this.layoutChapter();
    }

    private QuestBook.SubState state(String pId) {
        for (QuestBook.SubState s : this.states) {
            if (s.id().equals(pId)) return s;
        }
        return null;
    }

    // (Familial Bonding, "family", is Bjorn and his mother's one quest: known once either is)
    private boolean found(String pCharacter) {
        if (pCharacter.equals(FAMILY)) {
            return this.found("bjorn") || this.found("mother");
        }
        QuestBook.SubState s = this.state("subject:" + pCharacter);
        return s != null && s.found();
    }

    // The Subjects in the sidebar: the characters, Bjorn and his mother as one (their quest, Familial Bonding).
    private static final String FAMILY = "family";
    private static final List<String> SUBJECT_CHAPTERS = List.of("walter", "gustav", "frank", "peter", FAMILY, "king");

    private static Component name(String pCharacter) {
        return Component.translatable("entity.horrormod." + pCharacter);
    }

    private static ItemStack egg(String pCharacter) {
        var item = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(HorrorMod.MOD_ID, pCharacter + "_spawn_egg"));
        return item == Items.AIR ? new ItemStack(ModItems.pelt.get()) : new ItemStack(item);
    }

    // ---------------------------------------------------------------- the sidebar
    private void layoutSidebar() {
        this.rows.clear();
        int y = 34;
        String[][] groups = {{"unnamed_man"}, SUBJECT_CHAPTERS.stream().map(s -> "subject:" + s).toArray(String[]::new), {"about"}};
        for (int g = 0; g < groups.length; g++) {
            this.rows.add(new Row(g, null, y));
            y += ROW + 2;
            if (this.open[g]) {
                for (String c : groups[g]) {
                    this.rows.add(new Row(g, c, y));
                    y += ROW;
                }
            }
            y += 4;
        }
    }

    private Component groupName(int pGroup) {
        return Component.translatable(pGroup == 0 ? "quest.horrormod.group.unnamed_man" : pGroup == 1 ? "quest.horrormod.group.subjects"
                : "quest.horrormod.group.about");
    }

    private Component chapterName(String pChapter) {
        if (pChapter.equals("unnamed_man")) return Component.translatable("quest.horrormod.unnamed_man");
        if (pChapter.equals("about")) return Component.translatable("quest.horrormod.group.about");
        String who = pChapter.substring("subject:".length());
        if (!this.found(who)) return Component.literal("???");
        return who.equals(FAMILY) ? Component.translatable("quest.horrormod.sub.bjorn") : name(who);
    }

    // ---------------------------------------------------------------- the chapter's map
    private int mapX0() {
        return SIDEBAR_W + 20;
    }

    private void layoutChapter() {
        this.nodes.clear();
        int cx = (this.mapX0() + this.width) / 2, top = 70;
        if (this.chapter.equals("unnamed_man")) {
            QuestBook.SubState main = this.state(QuestBook.MAIN);
            CharacterData.QuestState mainState = main == null ? CharacterData.QuestState.NOT_STARTED : main.state();
            this.nodes.add(new Node(cx, top, new ItemStack(ModItems.pelt.get()), Component.translatable("quest.horrormod.unnamed_man"),
                    Component.translatable("quest.horrormod.unnamed_man.desc"), mainState, true, true));
            List<QuestBook.Sub> subs = QuestBook.QUESTS.get(0).subs();
            int n = subs.size(), first = top + 56, spacing = Mth.clamp((this.height - 24 - first) / Math.max(1, n - 1), 26, 40);
            for (int i = 0; i < n; i++) {                               // (down from it, one under another)
                QuestBook.Sub sub = subs.get(i);
                boolean family = sub.character().equals("bjorn");
                boolean known = this.found(family ? FAMILY : sub.character());
                QuestBook.SubState st = this.state(sub.id());
                int x = cx, y = first + i * spacing;
                this.nodes.add(new Node(x, y, egg(family ? "mother" : sub.character()),
                        !known ? Component.literal("???") : family ? Component.translatable("quest.horrormod.complete_named", Component.translatable("quest.horrormod.sub.bjorn"))
                                : Component.translatable("quest.horrormod.complete", name(sub.character())),
                        known ? Component.translatable("quest.horrormod.sub." + sub.id() + ".desc") : Component.translatable("quest.horrormod.unknown"),
                        st == null ? CharacterData.QuestState.NOT_STARTED : st.state(), known, false));
            }
        } else if (this.chapter.startsWith("subject:")) {
            String who = this.chapter.substring("subject:".length());
            boolean known = this.found(who);
            // (their quests, one under another: finding them (Bjorn and his mother each), their own quest, and what's
            // still to be written)
            int y = top + 10, step = 40;
            for (String person : who.equals(FAMILY) ? List.of("bjorn", "mother") : List.of(who)) {
                boolean met = this.found(person);
                QuestBook.SubState st = this.state("subject:" + person);
                this.nodes.add(new Node(cx, y, egg(person), met ? Component.translatable("quest.horrormod.find", name(person)) : Component.literal("???"),
                        !met ? Component.translatable("quest.horrormod.unknown") : st.village().equals(net.minecraft.core.BlockPos.ZERO)
                                ? Component.translatable("quest.horrormod.met") : Component.translatable("quest.horrormod.lives", st.village().getX(), st.village().getZ()),
                        met ? CharacterData.QuestState.DONE : CharacterData.QuestState.NOT_STARTED, met, false));
                y += step;
            }
            String sub = who.equals("frank") ? "lucas" : who.equals(FAMILY) ? "bjorn" : who;
            QuestBook.SubState quest = this.state(sub);
            this.nodes.add(new Node(cx, y, new ItemStack(ModItems.pelt.get()),
                    known ? Component.translatable("quest.horrormod.sub." + sub) : Component.literal("???"),
                    known ? Component.translatable("quest.horrormod.sub." + sub + ".desc") : Component.translatable("quest.horrormod.unknown"),
                    quest == null ? CharacterData.QuestState.NOT_STARTED : quest.state(), known, false));
            y += step;
            this.nodes.add(new Node(cx, y, new ItemStack(Items.WRITABLE_BOOK), known ? Component.translatable("quest.horrormod.placeholder") : Component.literal("???"),
                    Component.translatable("quest.horrormod.placeholder.desc"), CharacterData.QuestState.NOT_STARTED, known, false));
        }
        this.clearWidgets();
        QuestBook.SubState main = this.state(QuestBook.MAIN);
        if (this.chapter.equals("unnamed_man") && (main == null || main.state() == CharacterData.QuestState.NOT_STARTED)) {
            this.addRenderableWidget(net.minecraft.client.gui.components.Button.builder(Component.translatable("quest.horrormod.start"),
                    b -> ModNetwork.sendToServer(ModNetwork.QuestRequest.START_MAIN)).bounds(cx - 30, top + 22, 60, 16).build());
        }
    }

    // ---------------------------------------------------------------- drawing
    @Override
    public void render(GuiGraphics g, int pMouseX, int pMouseY, float pPartialTick) {
        g.fill(0, 0, this.width, this.height, BACK);
        // the sidebar
        g.fill(0, 0, SIDEBAR_W, this.height, SIDEBAR);
        g.fill(SIDEBAR_W, 0, SIDEBAR_W + 1, this.height, EDGE);
        g.drawString(this.font, this.title, 6, 10, RED);
        g.fill(4, 24, SIDEBAR_W - 4, 25, EDGE);
        for (Row row : this.rows) {
            boolean over = pMouseX < SIDEBAR_W && pMouseY >= row.y() - 1 && pMouseY < row.y() + ROW - 1;
            if (row.chapter() == null) {
                int colour = row.group() == 0 ? GROUP_UNNAMED : row.group() == 1 ? GROUP_SUBJECTS : GROUP_ABOUT;
                g.drawString(this.font, (this.open[row.group()] ? "▼ " : "▶ "), 5, row.y(), colour);
                g.drawString(this.font, this.groupName(row.group()), 16, row.y(), colour);
            } else {
                if (row.chapter().equals(this.chapter) || over) g.fill(2, row.y() - 2, SIDEBAR_W - 2, row.y() + ROW - 2, LIT);
                g.drawString(this.font, this.chapterName(row.chapter()), 20, row.y(), row.chapter().equals(this.chapter) ? TEXT : DIM);
            }
        }
        // the chapter
        g.drawString(this.font, this.chapterName(this.chapter), this.mapX0(), 12, RED);
        if (this.chapter.equals("about")) {
            this.renderAbout(g);
        } else {
            for (int i = 1; i < this.nodes.size(); i++) {           // (the lines joining them, each to the one above)
                Node a = this.nodes.get(i - 1), n = this.nodes.get(i);
                this.line(g, a.x(), a.y(), n.x(), n.y(), n.known() ? 0xFF6A4A40 : 0xFF2E2828);
            }
            Node hovered = null;
            for (Node n : this.nodes) {
                this.drawNode(g, n);
                if ((pMouseX - n.x()) * (pMouseX - n.x()) + (pMouseY - n.y()) * (pMouseY - n.y()) <= NODE * NODE) hovered = n;
            }
            if (hovered != null) {
                List<Component> tip = new ArrayList<>();
                tip.add(hovered.title());
                if (hovered.known()) tip.add(Component.translatable("quest.horrormod.state." + hovered.state().name().toLowerCase()).withColor(this.stateColour(hovered)));
                for (FormattedText line : this.font.getSplitter().splitLines(hovered.text(), 200, Style.EMPTY)) {
                    tip.add(Component.literal(line.getString()).withColor(DIM));
                }
                g.renderComponentTooltip(this.font, tip, pMouseX, pMouseY);
            }
        }
        super.render(g, pMouseX, pMouseY, pPartialTick);
    }

    private int stateColour(Node n) {
        return !n.known() ? UNKNOWN : n.state() == CharacterData.QuestState.DONE ? DONE : n.state() == CharacterData.QuestState.STARTED ? STARTED : NOT_STARTED;
    }

    // A quest: a round icon in a ring of its state's colour (shrouded, a question mark, for someone not met).
    private void drawNode(GuiGraphics g, Node n) {
        int r = n.main() ? NODE + 3 : NODE;
        this.disc(g, n.x(), n.y(), r, this.stateColour(n));
        this.disc(g, n.x(), n.y(), r - 2, 0xFF1A1414);
        if (n.known()) {
            g.renderItem(n.icon(), n.x() - 8, n.y() - 8);
        } else {
            g.drawCenteredString(this.font, "?", n.x(), n.y() - 4, DIM);
        }
    }

    private void disc(GuiGraphics g, int cx, int cy, int r, int colour) {
        for (int dy = -r; dy <= r; dy++) {
            int dx = (int) Math.sqrt(r * r - dy * dy);
            g.fill(cx - dx, cy + dy, cx + dx + 1, cy + dy + 1, colour);
        }
    }

    private void line(GuiGraphics g, int x0, int y0, int x1, int y1, int colour) {
        int steps = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
        for (int i = 0; i <= steps; i += 2) {
            int x = x0 + (x1 - x0) * i / Math.max(1, steps), y = y0 + (y1 - y0) * i / Math.max(1, steps);
            g.fill(x - 1, y - 1, x + 1, y + 1, colour);
        }
    }

    // About & Info: the user's page (its text in the lang file: about them and the mod, support, the community, thanks).
    private void renderAbout(GuiGraphics g) {
        int x = this.mapX0(), y = 32, w = Math.min(360, this.width - x - 20);
        for (String part : new String[]{"me", "mod", "support", "community", "thanks"}) {
            g.drawString(this.font, Component.translatable("quest.horrormod.about." + part), x, y, GROUP_ABOUT);
            y += this.font.lineHeight + 3;
            for (FormattedText line : this.font.getSplitter().splitLines(Component.translatable("quest.horrormod.about." + part + ".text"), w, Style.EMPTY)) {
                g.drawString(this.font, line.getString(), x, y, TEXT);
                y += this.font.lineHeight + 1;
            }
            y += 8;
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int pMouseX, int pMouseY, float pPartialTick) {
        // (drawn in render)
    }

    @Override
    public boolean mouseClicked(double pX, double pY, int pButton) {
        if (pX < SIDEBAR_W) {
            for (Row row : this.rows) {
                if (pY >= row.y() - 1 && pY < row.y() + ROW - 1) {
                    if (row.chapter() == null) {
                        this.open[row.group()] = !this.open[row.group()];
                        this.layoutSidebar();
                    } else {
                        this.chapter = row.chapter();
                        this.layoutChapter();
                    }
                    return true;
                }
            }
        }
        return super.mouseClicked(pX, pY, pButton);
    }

    @Override
    public boolean keyPressed(int pKey, int pScan, int pModifiers) {
        if (QuestClient.OPEN_QUESTS.matches(pKey, pScan)) {
            this.onClose();
            return true;
        }
        return super.keyPressed(pKey, pScan, pModifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
