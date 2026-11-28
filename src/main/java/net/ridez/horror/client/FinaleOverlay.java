package net.ridez.horror.client;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.ridez.horror.network.ModNetwork;

import static net.ridez.horror.dimension.AvolitionLayout.*;

// Avolition's bad ending, on screen (the server runs it: dimension/AvolitionFinale): the unnamed man's lines as
// subtitles low on the screen (his name over them, like a conversation's, fading in and out), his "I'm sorry" chant
// coming apart as his voice distorts (the words shaking more each time, going red, letters breaking); the doorway of
// light crumbling (stone bursting from it, a deep crash, its light gone: heavenClosed); and "run", alone in red at the
// bottom middle of the screen. Drawn over the HUD (AvolitionFade.render, from mixin/GuiMixin).
public final class FinaleOverlay {
    private static final int RUN = 0xFFD01818;
    private static final double RUN_SECONDS = 4.0;
    public static boolean heavenClosed;
    public static boolean wallUp;                       // (the heaven path walled off: AvolitionRenderer draws its glass)
    private static String speaker, text;
    private static double from = -1, until = -1, runFrom = -1;
    private static float distortion;

    private FinaleOverlay() {
    }

    private static double now() {
        return Util.getMillis() / 1000.0;
    }

    public static void say(String pSpeaker, String pText, int pTicks, float pDistortion) {
        speaker = pSpeaker;
        text = pText;
        distortion = pDistortion;
        from = now();
        until = from + pTicks / 20.0;
    }

    public static void effect(ModNetwork.FinaleEffect pEffect) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        switch (pEffect) {
            case HEAVEN_CRUMBLES -> {
                heavenClosed = true;
                AvolitionRenderer.crumble(true);
                if (level != null && mc.player != null) {
                    RandomSource random = level.random;
                    for (int i = 0; i < 400; i++) {
                        double x = GATE_X0 + random.nextDouble() * (GATE_X1 - GATE_X0 + 2), y = FLOOR + random.nextDouble() * GATE_H;
                        double z = GATE_Z0 + random.nextDouble() * (GATE_Z1 - GATE_Z0);
                        level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SMOOTH_STONE.defaultBlockState()), x, y, z,
                                (random.nextDouble() - 0.3) * 0.4, random.nextDouble() * 0.2, (random.nextDouble() - 0.5) * 0.4);
                        if (i % 6 == 0) {
                            level.addParticle(ParticleTypes.LARGE_SMOKE, x, y, z, 0, 0.05, 0);
                        }
                    }
                    level.playLocalSound(mc.player.getX(), mc.player.getY(), mc.player.getZ(), SoundEvents.GENERIC_EXPLODE.value(),
                            SoundSource.AMBIENT, 1.0F, 0.5F, false);
                    level.playLocalSound(mc.player.getX(), mc.player.getY(), mc.player.getZ(), SoundEvents.STONE_BREAK,
                            SoundSource.AMBIENT, 1.0F, 0.6F, false);
                }
            }
            case WALL -> wallUp = true;
            case RUN -> runFrom = now();
            case RESET -> {
                heavenClosed = false;
                wallUp = false;
                AvolitionRenderer.crumble(false);
                from = until = runFrom = -1;
            }
        }
    }

    static void render(GuiGraphics g) {
        Font font = Minecraft.getInstance().font;
        double t = now();
        int w = g.guiWidth(), h = g.guiHeight();
        if (text != null && t < until) {
            float alpha = (float) Mth.clamp(Math.min((t - from) / 0.4, (until - t) / 0.4), 0, 1);
            int y = h - 72;
            TraderDialogueScreen.drawName(g, font, Component.translatable(speaker), w / 2, y - 18, 1.5F);
            drawLine(g, font, text, w / 2, y, alpha, t);
        }
        if (runFrom >= 0 && t - runFrom < RUN_SECONDS) {
            double k = t - runFrom;
            float alpha = (float) Mth.clamp(Math.min(k / 0.3, (RUN_SECONDS - k) / 0.8), 0, 1);
            g.pose().pushPose();
            g.pose().translate(w / 2.0, h - 40, 0);
            g.pose().scale(2.0F, 2.0F, 1.0F);
            String run = "run";
            g.drawString(font, run, -font.width(run) / 2, 0, ((int) (alpha * 255) << 24) | (RUN & 0xFFFFFF), false);
            g.pose().popPose();
        }
    }

    // A line, centred, wrapped; distorted, its letters shake, redden and break apart.
    private static void drawLine(GuiGraphics g, Font font, String pText, int pX, int pY, float pAlpha, double t) {
        int a = (int) (pAlpha * 255) << 24;
        var lines = font.split(Component.literal(pText), 300);
        int y = pY;
        RandomSource random = RandomSource.create((long) (t * 12));
        for (var line : lines) {
            StringBuilder sb = new StringBuilder();
            line.accept((index, style, codePoint) -> {
                sb.appendCodePoint(codePoint);
                return true;
            });
            String s = sb.toString();
            int x = pX - font.width(s) / 2;
            for (int i = 0; i < s.length(); i++) {
                String c = String.valueOf(s.charAt(i));
                float d = distortion;
                int dx = d > 0 ? (int) Math.round((random.nextDouble() - 0.5) * 4 * d) : 0;
                int dy = d > 0 ? (int) Math.round((random.nextDouble() - 0.5) * 6 * d) : 0;
                if (d > 0.5 && random.nextDouble() < (d - 0.5) * 0.5 && c.charAt(0) != ' ') {
                    c = String.valueOf("#%&?!*@$".charAt(random.nextInt(8)));   // (letters breaking)
                }
                int red = (int) Mth.lerp(d, 0xF2, 0xD0), green = (int) Mth.lerp(d, 0xEC, 0x18), blue = (int) Mth.lerp(d, 0xE6, 0x18);
                g.drawString(font, c, x + dx, y + dy, a | (red << 16) | (green << 8) | blue, true);
                x += font.width(c);
            }
            y += font.lineHeight + 2;
        }
    }
}
