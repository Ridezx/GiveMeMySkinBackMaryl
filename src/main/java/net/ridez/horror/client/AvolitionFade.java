package net.ridez.horror.client;

import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;

// Falling off a path in Avolition: the screen fades to black, holds while the server puts the player back at the start
// (Avolition.FADE_TICKS after it sent the word), and fades back in, so the move back never shows. Drawn over the HUD
// by mixin/GuiMixin.
public class AvolitionFade {
    private static final long OUT = 500, HOLD = 700, IN = 1000;      // milliseconds
    private static long started = -1;

    public static void start() {
        started = Util.getMillis();
    }

    public static void render(GuiGraphics graphics) {
        float cover = AvolitionRenderer.coverAlpha();              // (black while Avolition's scene is being made)
        if (cover > 0) {
            graphics.pose().pushPose();
            graphics.pose().translate(0.0F, 0.0F, 400.0F);
            graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), ((int) (cover * 255) << 24));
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
