package com.qualityofcraft;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;

/** Jump higher. The multiplier is for the height you reach, not the push. */
public final class JumpPower {
    // Vanilla servers put you back if you move more than 10 blocks in one tick
    static final double SERVER_STEP = 9.8;
    private static final double GRAVITY = 0.08, DRAG = 0.98; // the game's own, every tick

    public static boolean active;

    private JumpPower() {}

    public static void toggle() {
        active = !active;
    }

    /** The push that takes you the chosen number of times higher than this one would. */
    public static float push(Entity entity, float normal) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!active || entity != client.player || normal <= 0) return normal;
        double target = height(normal) * Config.jumpPower, low = 0, high = normal * Math.max(1, Config.jumpPower);
        for (int i = 0; i < 40; i++) {
            double middle = (low + high) / 2;
            if (height(middle) < target) low = middle;
            else high = middle;
        }
        return (float) (client.isInSingleplayer() ? high : Math.min(high, SERVER_STEP));
    }

    private static double height(double speed) {
        double height = 0;
        for (; speed > 0; speed = (speed - GRAVITY) * DRAG) height += speed;
        return height;
    }
}
