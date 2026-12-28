package com.qualityofcraft;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;

/** Outlines the entities you pick, even through walls, the way the game does for the Glowing effect. */
public final class Esp {
    public static boolean active;
    static final Marks marks = new Marks("minecraft:player=FF5555");

    private Esp() {}

    public static void toggle() {
        active = !active;
    }

    /** RGB, or -1 if it doesn't get an outline. */
    public static int color(Entity entity) {
        if (!active || entity == MinecraftClient.getInstance().player || Spectate.isEyes(entity)) return -1;
        Marks.Mark mark = marks.all.get(Hitboxes.id(entity.getType()));
        return mark == null ? -1 : mark.rgb();
    }

    public static boolean shows(Entity entity) {
        return color(entity) >= 0;
    }
}
