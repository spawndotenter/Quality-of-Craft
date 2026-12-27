package com.qualityofcraft;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;

/** Mine faster. The server checks break times itself, so this does most of its work offline. */
public final class SpeedMine {
    public static boolean active;

    public static void toggle() {
        active = !active;
    }

    /** How many times faster you think you mine than the server does. */
    static float unknownToServer() {
        return active && !MinecraftClient.getInstance().isInSingleplayer() ? Config.mineSpeed : 1;
    }

    public static float speed(PlayerEntity player, float normal) {
        if (!active || !Jesus.isYou(player)) return normal;
        return normal * Config.mineSpeed;
    }
}
