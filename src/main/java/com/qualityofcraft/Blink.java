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

    /** Something for the server, and where you were by then. */
    private record Held(Packet<?> packet, Vec3d at) {}

    private static final Queue<Held> held = new ArrayDeque<>(); // in the order they were meant to go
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
        follow(player);
        if (player == null || player.isSleeping()) return false;
        if (!held.isEmpty() || active && settled) {
            held.add(new Held(packet, player.getEntityPos()));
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
        drop();
        if (owner != null) lastY = owner.getY();
    }

    public static void tick(MinecraftClient client) {
        follow(client.player);
        if (owner != null && !held.isEmpty() && !(active && settled)) send();
    }

    private static void follow(ClientPlayerEntity player) {
        if (player == owner) return; // or you left, died or went to another dimension
        if (owner != null) active = false;
        owner = player;
        drop();
    }

    private static void drop() {
        boolean any = !held.isEmpty();
        held.clear();
        settled = false;
        // The end of a tick you already moved in was dropped too, and newer servers don't allow two moves in one
        if (any && owner != null) owner.networkHandler.sendPacket(ClientTickEndC2SPacket.INSTANCE);
    }

    private static void send() {
        Vec3d from = held.peek().at;
        int ticks = 0;
        sending = true;
        try {
            while (!held.isEmpty()) {
                if (ticks > 1 && held.peek().at.distanceTo(from) > CATCH_UP) return; // the rest goes next time
                Held next = held.poll();
                if (next.packet instanceof ClientTickEndC2SPacket) ticks++;
                lastY = next.at.y;
                owner.networkHandler.sendPacket(next.packet);
            }
        } finally {
            sending = false;
        }
    }
}
