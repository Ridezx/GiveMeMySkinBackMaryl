package net.ridez.horror.quest;

import net.minecraft.server.level.ServerPlayer;

// A player's ending points: how they've played, added up as they finish quests (a good choice +1, a bad one -1), kept
// in their persistent data (through death). Above 0 they're headed for the good ending, otherwise the bad one; the
// jack-in-the-box in Avolition shows which (its happy or its evil jack).
public final class EndingPoints {
    private static final String KEY = "horrormod_ending_points";

    private EndingPoints() {
    }

    public static int get(ServerPlayer pPlayer) {
        return pPlayer.getPersistentData().getInt(KEY);
    }

    public static int add(ServerPlayer pPlayer, int pPoints) {
        int now = get(pPlayer) + pPoints;
        pPlayer.getPersistentData().putInt(KEY, now);
        return now;
    }

    public static boolean good(ServerPlayer pPlayer) {
        return get(pPlayer) > 0;
    }
}
