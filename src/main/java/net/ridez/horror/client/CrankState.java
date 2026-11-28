package net.ridez.horror.client;

import net.minecraft.Util;

// The jack-in-the-box being wound in the player's hand, shared between the screen they wind it with (CrankScreen) and
// what's drawn in their hand (CrankItemRenderer): the crank's angle, and when the jack popped and which one.
public final class CrankState {
    static boolean active;
    static double angle;
    static double popped = -1;
    static boolean good;

    private CrankState() {
    }

    // Seconds since the jack popped (or -1).
    static double sincePop() {
        return popped < 0 ? -1 : Util.getMillis() / 1000.0 - popped;
    }

    static void reset() {
        active = false;
        popped = -1;
        angle = 0;
    }
}
