package com.qualityofcraft;

/** Shows the hitboxes of the entities you pick, even through walls. Drawn by Overlay. */
public final class Esp {
    public static boolean active;
    static final Marks marks = new Marks("minecraft:player=FF5555");

    private Esp() {}

    public static void toggle() {
        active = !active;
    }
}
