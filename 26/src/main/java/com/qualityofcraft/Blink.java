package com.qualityofcraft;

import java.util.ArrayDeque;
import java.util.Queue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundClientTickEndPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundMoveVehiclePacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.world.phys.Vec3;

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
    private record Held(Packet<?> packet, Vec3 at) {}

    private static final Queue<Held> held = new ArrayDeque<>(); // in the order they were meant to go
    private static boolean settled; // the server doesn't think you're floating, which it would kick you for after a while
    private static boolean sending;
    private static double lastY;    // in the last position that was sent
    private static LocalPlayer owner;

    private Blink() {}

    public static void toggle() {
        active = !active;
        LocalPlayer player = Minecraft.getInstance().player;
        if (!active || player == null) return;
        settled = held.isEmpty() && canStay(player);
        lastY = player.getY();
    }

    /** Whether to keep this from the server for now. */
    public static boolean hold(Packet<?> packet) {
        if (sending || !(packet instanceof ServerboundMovePlayerPacket || packet instanceof ServerboundMoveVehiclePacket
                || packet instanceof ServerboundPlayerInputPacket || packet instanceof ServerboundPlayerCommandPacket
                || packet instanceof ServerboundClientTickEndPacket)) return false; // the end of each tick tells the moves apart
        LocalPlayer player = Minecraft.getInstance().player;
        follow(player);
        if (player == null || player.isSleeping()) return false;
        if (!held.isEmpty() || active && settled) {
            held.add(new Held(packet, player.position()));
            return true;
        }
        if (packet instanceof ServerboundMovePlayerPacket move) {
            double y = move.getY(lastY);
            settled = canStay(player) || y < lastY - 0.04; // it doesn't count as floating while you go down
            lastY = y;
        }
        return false;
    }

    private static boolean canStay(LocalPlayer player) {
        return player.onGround() || player.isPassenger() || player.isInWater() || player.isInLava()
                || player.isFallFlying() || player.getAbilities().mayfly;
    }

    /** After the server moved you, where you went before that no longer counts. */
    public static void teleported() {
        drop();
        if (owner != null) lastY = owner.getY();
    }

    public static void tick(Minecraft client) {
        follow(client.player);
        if (owner != null && !held.isEmpty() && !(active && settled)) send();
    }

    private static void follow(LocalPlayer player) {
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
        if (any && owner != null) owner.connection.send(ServerboundClientTickEndPacket.INSTANCE);
    }

    private static void send() {
        Vec3 from = held.peek().at;
        int ticks = 0;
        sending = true;
        try {
            while (!held.isEmpty()) {
                if (ticks > 1 && held.peek().at.distanceTo(from) > CATCH_UP) return; // the rest goes next time
                Held next = held.poll();
                if (next.packet instanceof ServerboundClientTickEndPacket) ticks++;
                lastY = next.at.y;
                owner.connection.send(next.packet);
            }
        } finally {
            sending = false;
        }
    }
}
