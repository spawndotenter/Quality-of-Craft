package com.qualityofcraft;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.EntityHitResult;

/** Attacks whatever you're aiming at, as soon as it's in reach and your weapon is charged. */
public final class AutoSwing {
    public static boolean active;

    public static void toggle() {
        active = !active;
    }

    /** Checked every tick while no menu is open. The game's crosshair target already respects reach. */
    public static boolean shouldSwing(Minecraft client) {
        if (!active || Spectate.away() || ScreenAccess.get(client) != null) return false;
        LocalPlayer player = client.player;
        if (player == null || player.isUsingItem()) return false; // don't interrupt eating or blocking
        if (!(client.hitResult instanceof EntityHitResult)) return false;
        Entity target = ((EntityHitResult) client.hitResult).getEntity();
        if (!(target instanceof LivingEntity) || !target.isAlive() || Friends.is(target) || target instanceof ArmorStand) return false;
        if (target instanceof TamableAnimal && ((TamableAnimal) target).isOwnedBy(player)) return false; // your pet
        return player.getAttackStrengthScale(0) >= 1;
    }
}
