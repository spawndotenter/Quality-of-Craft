package com.qualityofcraft;

import java.util.ArrayDeque;
import java.util.Queue;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket;
import net.minecraft.network.packet.c2s.play.ClientTickEndC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInputC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.network.packet.c2s.play.VehicleMoveC2SPacket;
import net.minecraft.util.math.Vec3d;

/**
 * Keeps your movement from the server while it's on, and sends all of it once it's off, like after a lag spike.
 * Everything else, like chat and hits, still goes out right away.
 */
public final class Blink {
    public static boolean active;

    /**
     * How far you catch up each tick. A server puts you back if you go more than 10 blocks in one of its ticks,
     * and with a little lag it can get a few of ours at once.
     */
    private static final double CATCH_UP = 3;

    private static final Queue<Packet<?>> held = new ArrayDeque<>(); // in the order they were meant to go
    private static boolean settled; // the server doesn't think you're floating, which it would kick you for after a while
    private static boolean sending;
    private static double lastY;    // in the last position that was sent
    private static ClientPlayerEntity owner;

    private Blink() {}

    public static void toggle() {
        active = !active;
        ClientPlayerEntity player = MinecraftClient.getInstance().player;
        if (!active || player == null) return;
        settled = held.isEmpty() && canStay(player);
        lastY = player.getY();
    }

    /** Whether to keep this from the server for now. */
    public static boolean hold(Packet<?> packet) {
        if (sending || !(packet instanceof PlayerMoveC2SPacket || packet instanceof VehicleMoveC2SPacket
                || packet instanceof PlayerInputC2SPacket || packet instanceof ClientCommandC2SPacket
                || packet instanceof ClientTickEndC2SPacket)) return false; // the end of each tick tells the moves apart
        ClientPlayerEntity player = MinecraftClient.getInstance().player;
        if (player == null || player != owner || player.isSleeping()) return false;
        if (!held.isEmpty() || active && settled) {
            held.add(packet);
            return true;
        }
        if (packet instanceof PlayerMoveC2SPacket move) {
            double y = move.getY(lastY);
            settled = canStay(player) || y < lastY - 0.04; // it doesn't count as floating while you go down
            lastY = y;
        }
        return false;
    }

    private static boolean canStay(ClientPlayerEntity player) {
        return player.isOnGround() || player.hasVehicle() || player.isTouchingWater() || player.isInLava()
                || player.isGliding() || player.getAbilities().allowFlying;
    }

    /** After the server moved you, where you went before that no longer counts. */
    public static void teleported() {
        held.clear();
        settled = false;
        if (owner != null) lastY = owner.getY();
    }

    public static void tick(MinecraftClient client) {
        if (client.player != owner) { // you left, died or went to another dimension
            if (owner != null) active = false;
            owner = client.player;
            held.clear();
            settled = false;
        }
        if (owner != null && !held.isEmpty() && !(active && settled)) send();
    }

    private static void send() {
        Vec3d from = null;
        int ticks = 0;
        sending = true;
        try {
            while (!held.isEmpty()) {
                Vec3d to = held.peek() instanceof PlayerMoveC2SPacket move && move.changesPosition()
                        ? new Vec3d(move.getX(0), move.getY(0), move.getZ(0))
                        : held.peek() instanceof VehicleMoveC2SPacket ride ? ride.position() : null;
                if (to != null) {
                    if (from == null) from = to;
                    if (ticks > 1 && to.distanceTo(from) > CATCH_UP) return; // the rest goes next time
                    lastY = to.y;
                }
                Packet<?> packet = held.poll();
                if (packet instanceof ClientTickEndC2SPacket) ticks++;
                owner.networkHandler.sendPacket(packet);
            }
        } finally {
            sending = false;
        }
    }
}
