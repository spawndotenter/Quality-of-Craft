package com.qualityofcraft;

/**
 * Lets a module change the height in your next ordinary position packet instead of sending an extra
 * one. Nothing moves on screen, and the packet after it reports your real position again.
 */
public final class Nudge {
    private static double height = Double.NaN;  // waiting for the next packet
    private static double sending = Double.NaN; // being applied right now

    private Nudge() {}

    static void next(double y) {
        height = y;
    }

    static void clear() {
        height = Double.NaN;
    }

    /** Called just before the game sends your position. */
    public static boolean begin() {
        sending = height;
        height = Double.NaN;
        return active();
    }

    public static void end() {
        sending = Double.NaN;
    }

    public static boolean active() {
        return !Double.isNaN(sending);
    }

    public static double y() {
        return sending;
    }
}
