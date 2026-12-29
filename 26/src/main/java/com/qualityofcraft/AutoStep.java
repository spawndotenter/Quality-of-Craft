package com.qualityofcraft;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

/** Lets you walk straight up one-block ledges, like stairs. */
public final class AutoStep {
    public static boolean active;

    public static void toggle() {
        active = !active;
    }

    /** Sneaking keeps the normal step height, so you still can't slip off edges. */
    public static float stepHeight(Entity entity, float normal) {
        if (!active || entity != Minecraft.getInstance().player || ToggleSneak.byHand(entity)) {
            return normal;
        }
        return Math.max(normal, 1.0f);
    }
}
