package com.qualityofcraft;

import net.minecraft.entity.Entity;
import net.minecraft.entity.MovementType;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.network.ClientPlayerEntity;

/** While on, you move horizontally at a fixed number of blocks per second. */
public final class Speed {
    public static boolean active;

    public static void toggle() {
        active = !active;
    }

    public static Vec3d apply(Entity entity, MovementType type, Vec3d movement) {
        if (!active || Spectate.away() || type != MovementType.SELF) return movement;
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (entity != player || client.currentScreen != null) return movement;
        // Leave flying, gliding, swimming, climbing, riding and sneaking alone
        if (player.getAbilities().flying || player.isGliding() || player.isClimbing()
                || player.isTouchingWater() || player.isInLava() || player.hasVehicle()
                || ToggleSneak.byHand(player)) {
            return movement;
        }
        GameOptions o = client.options;
        int forward = axis(o.forwardKey, o.backKey);
        int left = axis(o.leftKey, o.rightKey);
        if (forward == 0 && left == 0) return movement;

        double step = Config.moveSpeed / 20.0; // blocks per tick
        if (forward != 0 && left != 0) step *= Math.sqrt(0.5);
        double angle = Math.toRadians(player.getYaw());
        double x = (-Math.sin(angle) * forward + Math.cos(angle) * left) * step;
        double z = (Math.cos(angle) * forward + Math.sin(angle) * left) * step;
        return new Vec3d(x, movement.y, z); // jumping and falling stay normal
    }

    private static int axis(KeyBinding plus, KeyBinding minus) {
        return (plus.isPressed() ? 1 : 0) - (minus.isPressed() ? 1 : 0);
    }
}
