package com.qualityofcraft;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;

/** While on, you move horizontally at a fixed number of blocks per second. */
public final class Speed {
    public static boolean active;

    public static void toggle() {
        active = !active;
    }

    public static Vec3 apply(Entity entity, MoverType type, Vec3 movement) {
        if (!active || Spectate.away() || type != MoverType.SELF) return movement;
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        if (entity != player || ScreenAccess.get(client) != null) return movement;
        // Leave flying, gliding, swimming, climbing, riding and sneaking alone
        if (player.getAbilities().flying || player.isFallFlying() || player.onClimbable()
                || player.isInWater() || player.isInLava() || player.isPassenger()
                || ToggleSneak.byHand(player)) {
            return movement;
        }
        Options o = client.options;
        int forward = axis(o.keyUp, o.keyDown);
        int left = axis(o.keyLeft, o.keyRight);
        if (forward == 0 && left == 0) return movement;

        double step = Config.moveSpeed / 20.0; // blocks per tick
        if (forward != 0 && left != 0) step *= Math.sqrt(0.5);
        double angle = Math.toRadians(player.getYRot());
        double x = (-Math.sin(angle) * forward + Math.cos(angle) * left) * step;
        double z = (Math.cos(angle) * forward + Math.sin(angle) * left) * step;
        return new Vec3(x, movement.y, z); // jumping and falling stay normal
    }

    private static int axis(KeyMapping plus, KeyMapping minus) {
        return (plus.isDown() ? 1 : 0) - (minus.isDown() ? 1 : 0);
    }
}
