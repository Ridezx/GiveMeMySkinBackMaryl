package net.ridez.horror.worldgen;

// What the world is busy building while it loads (see WorldSetup), for the loading screen to show (client/HorrorScreens
// reads it; in single player the server runs in the same game, so it's read straight from here). Null when idle.
public final class LoadingStatus {
    private static volatile String line;
    private static volatile float progress, base, span = 1.0F;
    private static volatile String detail;

    private LoadingStatus() {
    }

    // what's being built now (a lang key), and how far through all of it (0..1)
    public static void set(String pLine, float pProgress) {
        line = pLine;
        progress = pProgress;
        detail = null;
    }

    // Starts step pStep of pSteps (what's being built: a lang key); within() then moves the line along inside it, so a
    // slow step never looks stuck (someone on a slow computer mustn't think the game has frozen and quit).
    public static void begin(String pLine, int pStep, int pSteps) {
        base = pStep / (float) pSteps;
        span = 1.0F / pSteps;
        set(pLine, base);
    }

    // how far through the current step (0..1), and a count to show after the line ("12/64"), or null
    public static void within(float pFraction, String pDetail) {
        progress = base + span * Math.max(0.0F, Math.min(1.0F, pFraction));
        detail = pDetail;
    }

    // Part pPhase (from 0) of pPhases in this step, item pDone of pTotal in that part: the line moves, and it shows
    // "phase/phases  done/total", so something is always counting.
    public static void count(int pPhase, int pPhases, int pDone, int pTotal) {
        float f = (pPhase + (pTotal > 0 ? Math.min(1.0F, pDone / (float) pTotal) : 0.0F)) / pPhases;
        within(f, (pPhase + 1) + "/" + pPhases + "   " + pDone + "/" + pTotal);
    }

    public static String detail() {
        return detail;
    }

    public static void done() {
        line = null;
    }

    public static String line() {
        return line;
    }

    public static float progress() {
        return progress;
    }
}
