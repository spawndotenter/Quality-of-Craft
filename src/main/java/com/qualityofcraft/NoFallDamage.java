package com.qualityofcraft;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;

/**
 * Falling never hurts you.
 * Singleplayer: the damage is set to zero. Servers: while you fall, your movement packets say
 * you're on the ground, so the server never counts a fall distance.
 */
public final class NoFallDamage {
    public static boolean active;

    public static void toggle() {
        active = !active;
    }

    /** Singleplayer. Jesus also uses this, but only when you land on water or lava. */
    public static boolean blocks(Entity entity) {
        if (!active && !Jesus.active) return false;
        return Jesus.isYou(entity) && (active || Jesus.onFluid(entity));
    }

    /** Servers: should the movement packet being built say "on the ground"? */
    public static boolean spoofGround() {
        if (!active && !Jesus.active) return false;
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (player == null || client.isInSingleplayer()) return false; // singleplayer uses blocks()
        // Only while falling; flying, gliding and riding have no fall damage to stop
        if (player.isOnGround() || player.fallDistance <= 0 || player.getAbilities().flying
                || player.isGliding() || player.hasVehicle()) {
            return false;
        }
        return active || Jesus.fluidBelow(player); // Jesus: only when falling onto water or lava
    }
}
