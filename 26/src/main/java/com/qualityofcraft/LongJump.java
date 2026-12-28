package com.qualityofcraft;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;

/** Jump farther: from the jump until you land, every step sideways is longer. */
public final class LongJump {
    public static boolean active;
    private static boolean jumping; // in the air because of a jump, not a fall

    private LongJump() {}

    public static void toggle() {
        active = !active;
    }

    public static void jumped(Entity entity) {
        if (entity == Minecraft.getInstance().player) jumping = true;
    }

    /** Runs at the end of every tick. */
    public static void tick(Minecraft client) {
        LocalPlayer player = client.player;
        if (player == null || player.onGround() || player.isInWater() || player.isInLava()
                || player.onClimbable() || player.isPassenger() || player.isFallFlying()
                || player.getAbilities().flying) jumping = false;
    }

    public static Vec3 apply(Entity entity, MoverType type, Vec3 movement) {
        if (!active || !jumping || type != MoverType.SELF) return movement;
        Minecraft client = Minecraft.getInstance();
        if (entity != client.player) return movement;
        double times = Config.longJump, step = movement.horizontalDistance() * times;
        if (!client.isLocalServer()) { // as far as the server lets you go in one tick
            double limit = JumpPower.SERVER_STEP;
            double most = Math.sqrt(Math.max(0, limit * limit - movement.y * movement.y));
            if (step > most) times = Math.max(1, times * most / step);
        }
        return new Vec3(movement.x * times, movement.y, movement.z * times);
    }
}
