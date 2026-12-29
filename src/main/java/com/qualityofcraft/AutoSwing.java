package com.qualityofcraft;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.util.hit.EntityHitResult;

/** Attacks whatever you're aiming at, as soon as it's in reach and your weapon is charged. */
public final class AutoSwing {
    public static boolean active;

    public static void toggle() {
        active = !active;
    }

    /** Checked every tick while no menu is open. The game's crosshair target already respects reach. */
    public static boolean shouldSwing(MinecraftClient client) {
        if (!active || Spectate.away() || client.currentScreen != null) return false;
        ClientPlayerEntity player = client.player;
        if (player == null || player.isUsingItem()) return false; // don't interrupt eating or blocking
        if (!(client.crosshairTarget instanceof EntityHitResult)) return false;
        Entity target = ((EntityHitResult) client.crosshairTarget).getEntity();
        if (!(target instanceof LivingEntity) || !target.isAlive() || Friends.is(target) || target instanceof ArmorStandEntity) return false;
        if (target instanceof TameableEntity && ((TameableEntity) target).isOwner(player)) return false; // your pet
        return player.getAttackCooldownProgress(0) >= 1;
    }
}
