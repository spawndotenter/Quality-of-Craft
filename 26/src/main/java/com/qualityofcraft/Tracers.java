package com.qualityofcraft;

/** Draws a line from your crosshair to each of the entities you pick. Drawn by Overlay. */
public final class Tracers {
    public static boolean active;
    static final Marks marks = new Marks("minecraft:player=FF5555");

    private Tracers() {}

    public static void toggle() {
        active = !active;
    }
}
