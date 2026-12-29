package com.qualityofcraft;

import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.hit.EntityHitResult;

/**
 * Turns melee hits into critical hits.
 * In singleplayer the mod forces the server-side flag. In multiplayer, right before the attack
 * packet is sent, the client reports a tiny jump so the vanilla server-side crit check passes.
 */
public final class Critical {
    public static boolean active;
    private static PlayerEntity critting; // set while a singleplayer hit is being worked out
    private static boolean sentPacket;    // set while the last multiplayer attack was packet-crit

    public static void toggle() {
        active = !active;
    }

    /** Singleplayer: begin forcing a crit for one hit. */
    public static void begin(PlayerEntity attacker) {
        critting = rollSingleplayer(attacker) ? attacker : null;
    }

    public static void end() {
        critting = null;
    }

    public static boolean forced(PlayerEntity player) {
        return critting != null && critting == player;
    }

    public static float spear(PlayerEntity attacker, Entity target, float damage, boolean dealsDamage) {
        if (!dealsDamage || !rollSingleplayer(attacker)) return damage;
        attacker.addCritParticles(target);
        return damage * 1.5f;
    }

    private static boolean rollSingleplayer(PlayerEntity attacker) {
        return active && attacker instanceof ServerPlayerEntity && Jesus.isYou(attacker) && roll();
    }

    /**
     * Multiplayer: before the attack packet goes out, tell the server we jumped. Vanilla's crit
     * check on the server is "in the air, moving down, not on a ladder/in water, not sprinting,
     * not riding". So we also pause sprint for a moment.
     */
    public static void beforeAttack(MinecraftClient client) {
        beforeAttack(client, client.crosshairTarget instanceof EntityHitResult);
    }

    /** The same, for an attack that may not be where you're aiming. */
    static void beforeAttack(MinecraftClient client, boolean hits) {
        if (!hits || !shouldSendCrit(client)) return;
        ClientPlayerEntity player = client.player;
        ClientPlayNetworkHandler handler = player.networkHandler;
        boolean sprinting = player.isSprinting() && !AntiHunger.hidesSprint(player); // as far as the server knows
        if (sprinting) handler.sendPacket(
                new ClientCommandC2SPacket(player, ClientCommandC2SPacket.Mode.STOP_SPRINTING));
        // Tiny hop: up then settle, both airborne. The attack packet that follows is seen as a crit.
        handler.sendPacket(new PlayerMoveC2SPacket.PositionAndOnGround(
                player.getX(), player.getY() + 0.0625, player.getZ(), false, false));
        handler.sendPacket(new PlayerMoveC2SPacket.PositionAndOnGround(
                player.getX(), player.getY() + 0.00001, player.getZ(), false, false));
        sentPacket = true;
        wasSprinting = sprinting;
    }

    private static boolean wasSprinting;

    public static void afterAttack(MinecraftClient client) {
        if (!sentPacket) return;
        sentPacket = false;
        ClientPlayerEntity player = client.player;
        if (player == null) return;
        ClientPlayNetworkHandler handler = player.networkHandler;
        // Settle back to the real position, so the server's next move check lines up
        handler.sendPacket(new PlayerMoveC2SPacket.PositionAndOnGround(
                player.getX(), player.getY(), player.getZ(),
                player.isOnGround(), player.horizontalCollision));
        if (wasSprinting) handler.sendPacket(
                new ClientCommandC2SPacket(player, ClientCommandC2SPacket.Mode.START_SPRINTING));
    }

    /** Whether the server has been told you're in the air for this hit. */
    static boolean isHopping() {
        return sentPacket;
    }

    private static boolean shouldSendCrit(MinecraftClient client) {
        if (!active || Spectate.away()) return false;
        ClientPlayerEntity player = client.player;
        if (player == null || player.isSpectator()) return false;
        if (client.isInSingleplayer()) return false; // singleplayer uses the forced path
        // Server would reject anyway
        if (!player.isOnGround()) return false; // already airborne; vanilla crit may already apply
        if (player.isTouchingWater() || player.isInLava()) return false;
        if (player.hasVehicle() || player.isClimbing()) return false;
        return roll();
    }

    private static boolean roll() {
        return ThreadLocalRandom.current().nextInt(100) < Config.critChance;
    }
}
