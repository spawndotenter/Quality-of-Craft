package com.qualityofcraft;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

/** Jump again while you're in the air, as often as you like. */
public final class AirJump {
    private static final float JUMP = 0.42f;   // the game's own jump speed
    private static final double SPRINT = 0.2;  // the nudge a sprinting jump gives you

    public static boolean active;
    private static boolean wasHeld;             // one jump per press
    private static boolean wasSupported = true; // so a normal jump off the ground isn't counted

    public static void toggle() {
        active = !active;
    }

    public static void tick(Minecraft client) {
        LocalPlayer player = client.player;
        if (player == null) return;
        boolean held = ScreenAccess.get(client) == null && client.options.keyJump.isDown();
        boolean tapped = held && !wasHeld;
        wasHeld = held;

        // The game handles the jump key itself in all of these
        boolean supported = player.onGround() || player.isInWater() || player.isInLava()
                || player.onClimbable() || player.isPassenger() || player.isFallFlying()
                || player.getAbilities().flying;
        boolean inAir = !supported && !wasSupported;
        wasSupported = supported;
        if (active && tapped && inAir && !Spectate.away()) jump(player);
    }

    /** The same push a normal jump gives, including the extra nudge while sprinting. */
    private static void jump(LocalPlayer player) {
        Vec3 v = player.getDeltaMovement();
        double x = v.x, z = v.z;
        if (player.isSprinting()) {
            double angle = Math.toRadians(player.getYRot());
            x -= Math.sin(angle) * SPRINT;
            z += Math.cos(angle) * SPRINT;
        }
        player.setDeltaMovement(x, JumpPower.push(player, JUMP), z);
        LongJump.jumped(player);
    }
}
