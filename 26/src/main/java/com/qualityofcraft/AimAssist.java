package com.qualityofcraft;

import java.util.Set;
import java.util.TreeSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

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

    public static void tick(Minecraft client) {
        target = null;
        LocalPlayer player = client.player;
        if (!active || Spectate.away() || ScreenAccess.get(client) != null || player == null || !player.isAlive()
                || player.isSpectator()) return;
        Vec3 eye = player.getEyePosition();
        double range = Config.aimRange * Config.aimRange, best = Config.aimAngle;
        for (Entity entity : client.level.entitiesForRendering()) {
            if (entity == player || !whitelist.contains(Hitboxes.id(entity.getType())) || !KillAura.fair(player, entity)
                    || entity.getBoundingBox().distanceToSqr(eye) > range) continue;
            float[] turn = turn(player, entity, 1);
            if (turn == null) continue;
            double angle = Math.hypot(turn[0], turn[1]);
            if (angle > best || !player.hasLineOfSight(entity)) continue;
            best = angle;
            target = entity;
        }
    }

    /** Every frame, so it looks smooth: goes part of what's left, slowing down as it gets there. */
    public static void frame() {
        long now = System.nanoTime();
        double seconds = Math.min((now - last) / 1e9, 0.1);
        last = now;
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        if (target == null || !active || Spectate.away() || ScreenAccess.get(client) != null || player == null
                || client.isPaused() || target.isRemoved()) return;
        float[] turn = turn(player, target, client.getDeltaTracker().getGameTimeDeltaPartialTick(false));
        if (turn == null) return;
        double part = (1 - Math.exp(-Config.aimStrength * seconds)) / DEGREES;
        player.turn(turn[0] * part, turn[1] * part);
    }

    /** How far right and down to turn for its middle, or for as little up and down as it takes. Null if you're inside it. */
    private static float[] turn(LocalPlayer player, Entity entity, float progress) {
        Vec3 from = player.getEyePosition(progress), to = entity.getPosition(progress).subtract(from);
        double away = Math.hypot(to.x, to.z), height = entity.getBbHeight();
        if (away < 0.2) return null;
        float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
        float top = pitch(to.y + height * (1 - EDGE), away), bottom = pitch(to.y + height * EDGE, away);
        return new float[] {Mth.wrapDegrees(yaw - player.getYRot()),
                Math.clamp(player.getXRot(), top, bottom) - player.getXRot()};
    }

    private static float pitch(double up, double away) {
        return (float) -Math.toDegrees(Math.atan2(up, away));
    }
}
