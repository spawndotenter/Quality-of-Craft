package com.qualityofcraft;

import java.util.Set;
import java.util.TreeSet;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** Turns your view toward whatever on your list is closest to your crosshair. You can still move the mouse yourself. */
public final class AimAssist {
    public static boolean active;
    static final Set<String> whitelist = new TreeSet<>(KillAura.hostile());
    private static final double EDGE = 0.15; // how far inside its top and bottom to aim, as part of its height
    private static final double DEGREES = 0.15; // what the game turns you by for each step of the mouse

    static Entity target; // picked every tick, and followed every frame
    private static long last;

    private AimAssist() {}

    public static void toggle() {
        active = !active;
    }

    public static void tick(MinecraftClient client) {
        target = null;
        ClientPlayerEntity player = client.player;
        if (!active || Spectate.away() || client.currentScreen != null || player == null || !player.isAlive()
                || player.isSpectator()) return;
        Vec3d eye = player.getEyePos();
        double range = Config.aimRange * Config.aimRange, best = Config.aimAngle;
        for (Entity entity : client.world.getEntities()) {
            if (entity == player || !whitelist.contains(Hitboxes.id(entity.getType())) || !KillAura.fair(player, entity)
                    || entity.getBoundingBox().squaredMagnitude(eye) > range) continue;
            float[] turn = turn(player, entity, 1);
            if (turn == null) continue;
            double angle = Math.hypot(turn[0], turn[1]);
            if (angle > best || !player.canSee(entity)) continue;
            best = angle;
            target = entity;
        }
    }

    /** Every frame, so it looks smooth: goes part of what's left, slowing down as it gets there. */
    public static void frame() {
        long now = System.nanoTime();
        double seconds = Math.min((now - last) / 1e9, 0.1);
        last = now;
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (target == null || !active || Spectate.away() || client.currentScreen != null || player == null
                || client.isPaused() || target.isRemoved()) return;
        float[] turn = turn(player, target, client.getRenderTickCounter().getTickProgress(false));
        if (turn == null) return;
        double part = (1 - Math.exp(-Config.aimStrength * seconds)) / DEGREES;
        player.changeLookDirection(turn[0] * part, turn[1] * part);
    }

    /** How far right and down to turn for its middle, or for as little up and down as it takes. Null if you're inside it. */
    private static float[] turn(ClientPlayerEntity player, Entity entity, float progress) {
        Vec3d from = player.getCameraPosVec(progress), to = entity.getLerpedPos(progress).subtract(from);
        double away = Math.hypot(to.x, to.z), height = entity.getHeight();
        if (away < 0.2) return null;
        float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
        float top = pitch(to.y + height * (1 - EDGE), away), bottom = pitch(to.y + height * EDGE, away);
        return new float[] {MathHelper.wrapDegrees(yaw - player.getYaw()),
                MathHelper.clamp(player.getPitch(), top, bottom) - player.getPitch()};
    }

    private static float pitch(double up, double away) {
        return (float) -Math.toDegrees(Math.atan2(up, away));
    }
}
