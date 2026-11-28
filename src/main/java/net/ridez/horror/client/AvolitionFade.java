package net.ridez.horror.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;

import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;

// Arriving in Avolition: until the scene is made, the screen is black with "Loading" and a bar showing how
// far along it is (AvolitionScene.progress), so a slow computer doesn't look as if it has frozen.
// Falling off a path in Avolition: the screen fades to black, holds while the server puts the player back at the start
// (Avolition.FADE_TICKS after it sent the word), and fades back in, so the move back never shows. Drawn over the HUD
// by mixin/GuiMixin.
public class AvolitionFade {
    private static final long OUT = 500, HOLD = 700, IN = 1000;      // milliseconds
    private static long started = -1;

    public static void start() {
        started = Util.getMillis();
    }

    private static final int TEXT = 0xFFB8A8A0, BAR = 0xFF7A1C1C, BAR_BACK = 0xFF241414;

    private static void loading(GuiGraphics graphics) {
        Font font = Minecraft.getInstance().font;
        int cx = graphics.guiWidth() / 2, cy = graphics.guiHeight() / 2;
        int dots = (int) (Util.getMillis() / 400 % 4);
        String text = "Loading" + ".".repeat(dots);
        graphics.drawString(font, text, cx - font.width("Loading") / 2, cy + 6, TEXT, false);
        int w = 160, y = cy + 22;
        float p = Math.max(0.0F, Math.min(1.0F, AvolitionScene.progress));
        graphics.fill(cx - w / 2 - 1, y - 1, cx + w / 2 + 1, y + 3, BAR_BACK);
        graphics.fill(cx - w / 2, y, cx - w / 2 + Math.round(w * p), y + 2, BAR);
    }

    public static void render(GuiGraphics graphics) {
        FinaleOverlay.render(graphics);                            // (Avolition's bad ending: subtitles, "run")
        float cover = AvolitionRenderer.coverAlpha();              // (black while Avolition's scene is being made)
        if (cover > 0) {
            graphics.pose().pushPose();
            graphics.pose().translate(0.0F, 0.0F, 400.0F);
            graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), ((int) (cover * 255) << 24));
            loading(graphics);
            graphics.pose().popPose();
        }
        if (started < 0) {
            return;
        }
        long t = Util.getMillis() - started;
        float alpha;
        if (t < OUT) {
            alpha = t / (float) OUT;
        } else if (t < OUT + HOLD) {
            alpha = 1.0F;
        } else if (t < OUT + HOLD + IN) {
            alpha = 1.0F - (t - OUT - HOLD) / (float) IN;
        } else {
            started = -1;
            return;
        }
        graphics.pose().pushPose();
        graphics.pose().translate(0.0F, 0.0F, 400.0F);
        graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), ((int) (alpha * 255) << 24));
        graphics.pose().popPose();
    }
}
