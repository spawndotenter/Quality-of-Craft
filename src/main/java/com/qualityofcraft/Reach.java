package com.qualityofcraft;

import net.minecraft.client.MinecraftClient;

/** Hit, mine and place from further away. */
public final class Reach {
    // Vanilla servers refuse anything further than this past the normal reach
    private static final double SERVER_BLOCKS = 1, SERVER_ENTITIES = 3;

    public static boolean active;

    private Reach() {}

    public static void toggle() {
        active = !active;
    }

    /** Extra blocks of reach for mining and placing. */
    public static double blocks() {
        return extra(Config.blockReach, SERVER_BLOCKS);
    }

    /** Extra blocks of reach for attacking and using mobs and players. */
    public static double entities() {
        return extra(Config.entityReach, SERVER_ENTITIES);
    }

    private static double extra(double chosen, double serverLimit) {
        if (!active) return 0;
        return MinecraftClient.getInstance().isInSingleplayer() ? chosen : Math.min(chosen, serverLimit);
    }
}
