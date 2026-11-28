package net.ridez.horror.client;

import com.mojang.math.Axis;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.ridez.horror.network.ModNetwork;
import org.lwjgl.glfw.GLFW;

// Winding the jack-in-the-box held in the right hand (the Crank, used): the world stays in view, the left hand comes
// across and turns the box's crank (drawn in the hand by CrankItemRenderer, from CrankState) while the player turns a
// handle round a wheel low on the left of the screen; it plays its tune, a note every quarter turn. After a while of
// turning (5 to 11 seconds, a different time each go) the lid flies open and the jack pops out, in 3D, in the hand:
// happy for a player headed for the good ending (bouncing on its spring, a burst of colour round it, a bright chime);
// evil for the bad one (no warning: the same tune, then it shoots up and lunges at you, the screen shaking and
// flushing red, a curse sounding). Then it's over (ModNetwork.CrankDone: in Avolition, the evil one starts the bad
// ending). Escape before it pops puts it down unwound.
public class CrankScreen extends Screen {
    private static final double WHEEL = 34, GRAB = 14;                  // (the wheel's radius; how near its handle grabs it)
    private static final double HAPPY_TIME = 3.6, EVIL_TIME = 3.0;      // (how long each jack's show lasts, seconds)
    // its tune, in semitones (a nursery tune, as music boxes play)
    private static final int[] TUNE = {0, 0, 2, 2, 4, 7, 4, 0, 0, 0, 2, 2, 4, 0, 0, 0, 2, 2, 4, 7, 4, 0, 9, 2, 5, 4, 0};
    private final boolean good;
    private final double windFor;                                       // (how long it must be turned before it pops)
    private double turned, wound, lastTurn = -1;
    private int note;
    private boolean grabbing, sent;
    private long lastMillis;

    public CrankScreen(boolean pGood) {
        super(Component.translatable("gui.horrormod.crank"));
        this.good = pGood;
        this.windFor = 5 + RandomSource.create().nextDouble() * 6;
        CrankState.reset();
        CrankState.active = true;
        CrankState.good = pGood;
        CrankState.angle = -Math.PI / 2;
    }

    public static void open(boolean pGood) {
        Minecraft.getInstance().setScreen(new CrankScreen(pGood));
    }

    private static double now() {
        return Util.getMillis() / 1000.0;
    }

    // (the wheel low on the left of the screen, where a racing game's steering wheel would be)
    private double wheelX() {
        return WHEEL + 46;
    }

    private double wheelY() {
        return this.height - WHEEL - 42;
    }

    @Override
    public boolean mouseClicked(double pX, double pY, int pButton) {
        if (pButton == GLFW.GLFW_MOUSE_BUTTON_LEFT && CrankState.popped < 0) {
            double hx = this.wheelX() + Math.cos(CrankState.angle) * WHEEL, hy = this.wheelY() + Math.sin(CrankState.angle) * WHEEL;
            if ((pX - hx) * (pX - hx) + (pY - hy) * (pY - hy) < GRAB * GRAB) {
                this.grabbing = true;
            }
        }
        return true;
    }

    @Override
    public boolean mouseReleased(double pX, double pY, int pButton) {
        this.grabbing = false;
        return true;
    }

    // Turning it: the handle follows the mouse round the wheel, clockwise only (turned back, it stays where it is).
    @Override
    public boolean mouseDragged(double pX, double pY, int pButton, double pDragX, double pDragY) {
        if (!this.grabbing || CrankState.popped >= 0) {
            return true;
        }
        double a = Math.atan2(pY - this.wheelY(), pX - this.wheelX());
        double d = Mth.wrapDegrees(Math.toDegrees(a - CrankState.angle));
        if (d <= 0) {
            return true;                                                // (the screen's y runs down: clockwise is + here)
        }
        CrankState.angle = a;
        if (d > 0.5) {
            this.turned += d;
            this.lastTurn = now();
            while (this.turned >= 90) {                                 // (a note every quarter turn)
                this.turned -= 90;
                this.playNote();
            }
        }
        return true;
    }

    private void playNote() {
        float pitch = (float) Math.pow(2, (TUNE[this.note % TUNE.length] - 6) / 12.0);   // (the same for both: no warning)
        this.note++;
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BELL, pitch));
    }

    @Override
    public void render(GuiGraphics g, int pMouseX, int pMouseY, float pPartialTick) {
        long ms = Util.getMillis();
        double dt = this.lastMillis == 0 ? 0 : Math.min(0.1, (ms - this.lastMillis) / 1000.0);
        this.lastMillis = ms;
        double t = now();
        if (CrankState.popped < 0 && this.lastTurn > 0 && t - this.lastTurn < 0.2) {   // (wound while it's being turned)
            this.wound += dt;
            if (this.wound >= this.windFor) {
                this.pop();
            }
        }
        double since = CrankState.sincePop();
        // the evil one: the screen shakes and flushes red
        if (!this.good && since >= 0) {
            float red = (float) Mth.clamp(1 - Math.abs(since - 0.5) / 1.6, 0, 1) * 0.55F;
            g.fill(0, 0, this.width, this.height, ((int) (red * 255) << 24) | 0x8A0000);
        }
        if (CrankState.popped < 0) {
            this.drawWheel(g);
        }
        if (CrankState.popped < 0 && this.wound <= 0) {
            g.drawCenteredString(this.font, Component.translatable("gui.horrormod.crank.hint"), (int) this.wheelX(),
                    (int) (this.wheelY() - WHEEL - 18), 0xFFE8DCD4);
        }
        if (since >= 0 && since > (this.good ? HAPPY_TIME : EVIL_TIME) && !this.sent) {
            this.sent = true;
            ModNetwork.sendToServer(new ModNetwork.CrankDone());
            this.onClose();
        }
    }

    // The wheel on the screen: a ring, a spoke to the handle, the handle (lit while it's held).
    private void drawWheel(GuiGraphics g) {
        double cx = this.wheelX(), cy = this.wheelY();
        int segments = 48;
        for (int i = 0; i < segments; i++) {
            double a = Math.PI * 2 * i / segments;
            int x = (int) Math.round(cx + Math.cos(a) * WHEEL), y = (int) Math.round(cy + Math.sin(a) * WHEEL);
            g.fill(x - 1, y - 1, x + 1, y + 1, 0x90E8DCD4);
        }
        g.pose().pushPose();
        g.pose().translate(cx, cy, 0);
        g.pose().mulPose(Axis.ZP.rotation((float) CrankState.angle));
        g.fill(0, -2, (int) WHEEL, 2, 0xFF96969C);
        g.fill((int) WHEEL - 6, -6, (int) WHEEL + 6, 6, 0xFF50505A);
        g.fill((int) WHEEL - 5, -5, (int) WHEEL + 5, 5, this.grabbing ? 0xFFE0E0E6 : 0xFFB0B0B8);
        g.pose().popPose();
        g.fill((int) cx - 4, (int) cy - 4, (int) cx + 4, (int) cy + 4, 0xFF60606A);
    }

    private void pop() {
        CrankState.popped = now();
        this.grabbing = false;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return;
        }
        Vec3 eye = mc.player.getEyePosition(), look = mc.player.getLookAngle();
        Vec3 at = eye.add(look.scale(1.2)).add(0, -0.3, 0);
        RandomSource random = mc.level.random;
        if (this.good) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.PLAYER_LEVELUP, 1.2F));
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_CHIME, 1.5F));
            for (int i = 0; i < 60; i++) {                              // (a burst of colour)
                mc.level.addParticle(ParticleTypes.TOTEM_OF_UNDYING, at.x, at.y, at.z,
                        (random.nextDouble() - 0.5) * 0.5, random.nextDouble() * 0.4, (random.nextDouble() - 0.5) * 0.5);
            }
        } else {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.ELDER_GUARDIAN_CURSE, 0.8F, 1.0F));
            for (int i = 0; i < 30; i++) {
                mc.level.addParticle(ParticleTypes.LARGE_SMOKE, at.x, at.y, at.z,
                        (random.nextDouble() - 0.5) * 0.1, random.nextDouble() * 0.08, (random.nextDouble() - 0.5) * 0.1);
            }
        }
    }

    @Override
    public void removed() {
        CrankState.reset();
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return CrankState.popped < 0;                                   // (once it's popped, it plays out)
    }

    @Override
    public void renderBackground(GuiGraphics g, int pMouseX, int pMouseY, float pPartialTick) {
        // (none: the world and the box in the hand stay in view)
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
