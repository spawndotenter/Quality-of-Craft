package com.qualityofcraft;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.MovementType;
import net.minecraft.util.math.Vec3d;

/** Jump farther: from the jump until you land, every step sideways is longer. */
public final class LongJump {
    public static boolean active;
    private static boolean jumping; // in the air because of a jump, not a fall

    private LongJump() {}

    public static void toggle() {
        active = !active;
    }

    public static void jumped(Entity entity) {
        if (entity == MinecraftClient.getInstance().player) jumping = true;
    }

    /** Runs at the end of every tick. */
    public static void tick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (player == null || player.isOnGround() || player.isTouchingWater() || player.isInLava()
                || player.isClimbing() || player.hasVehicle() || player.isGliding()
                || player.getAbilities().flying) jumping = false;
    }

    public static Vec3d apply(Entity entity, MovementType type, Vec3d movement) {
        if (!active || !jumping || type != MovementType.SELF) return movement;
        MinecraftClient client = MinecraftClient.getInstance();
        if (entity != client.player) return movement;
        double times = Config.longJump, step = movement.horizontalLength() * times;
        if (!client.isInSingleplayer()) { // as far as the server lets you go in one tick
            double limit = JumpPower.SERVER_STEP;
            double most = Math.sqrt(Math.max(0, limit * limit - movement.y * movement.y));
            if (step > most) times = Math.max(1, times * most / step);
        }
        return new Vec3d(movement.x * times, movement.y, movement.z * times);
    }
}
