package net.ridez.horror.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.ridez.horror.network.ModNetwork;

// The boy's screen (Avolition): a dark panel in the mod's colours, his name, a placeholder Talk (his conversation isn't
// written yet) and a gold Finish, which unlocks picking up the jack-in-the-box beside him (then right-click it to take it).
public class JackBoxScreen extends Screen {
    private static final int PANEL = 0xE60C0909, EDGE = 0xFF5A1414, RED = 0xFFA0262A, TEXT = 0xFFD8C4BC;
    private final int entityId;
    private boolean talked;

    private JackBoxScreen(int pEntityId, Component pName) {
        super(pName);
        this.entityId = pEntityId;
    }

    public static void open(int pEntityId) {
        Minecraft mc = Minecraft.getInstance();
        var entity = mc.level != null ? mc.level.getEntity(pEntityId) : null;
        mc.setScreen(new JackBoxScreen(pEntityId, entity != null ? entity.getDisplayName() : Component.translatable("entity.horrormod.unnamed_child")));
    }

    @Override
    protected void init() {
        int w = 220, x = (this.width - w) / 2, y = this.height / 2 + 6;
        this.addRenderableWidget(Button.builder(Component.translatable("gui.horrormod.jack_box.talk"), b -> this.talked = true)
                .bounds(x + 10, y, 95, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("gui.horrormod.jack_box.finish").withStyle(ChatFormatting.GOLD), b -> {
            ModNetwork.sendToServer(new ModNetwork.JackBoxFinish(this.entityId));
            this.onClose();
        }).bounds(x + 115, y, 95, 20).build());
    }

    @Override
    public void render(GuiGraphics pG, int pMouseX, int pMouseY, float pPartialTick) {
        int w = 220, h = 78, x = (this.width - w) / 2, y = this.height / 2 - 40;
        pG.fill(x, y, x + w, y + h, PANEL);
        pG.renderOutline(x - 1, y - 1, w + 2, h + 2, EDGE);
        pG.drawString(this.font, this.title, x + 10, y + 8, RED);
        Component line = Component.translatable(this.talked ? "gui.horrormod.jack_box.said" : "gui.horrormod.jack_box.silent");
        pG.drawString(this.font, line, x + 10, y + 24, TEXT);
        super.render(pG, pMouseX, pMouseY, pPartialTick);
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
