package com.qualityofcraft;

import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;

/**
 * Turns melee hits into critical hits.
 * In singleplayer the mod forces the server-side flag. In multiplayer, right before the attack
 * packet is sent, the client reports a tiny jump so the vanilla server-side crit check passes.
 */
public final class Critical {
    public static boolean active;
    private static Player critting; // set while a singleplayer hit is being worked out
    private static boolean sentPacket;    // set while the last multiplayer attack was packet-crit

    public static void toggle() {
        active = !active;
    }

    /** Singleplayer: begin forcing a crit for one hit. */
    public static void begin(Player attacker) {
        critting = rollSingleplayer(attacker) ? attacker : null;
    }

    public static void end() {
        critting = null;
    }

    public static boolean forced(Player player) {
        return critting != null && critting == player;
    }

    public static float spear(Player attacker, Entity target, float damage, boolean dealsDamage) {
        if (!dealsDamage || !rollSingleplayer(attacker)) return damage;
        attacker.crit(target);
        return damage * 1.5f;
    }

    private static boolean rollSingleplayer(Player attacker) {
        return active && attacker instanceof ServerPlayer && Jesus.isYou(attacker) && roll();
    }

    /**
     * Multiplayer: before the attack packet goes out, tell the server we jumped. Vanilla's crit
     * check on the server is "in the air, moving down, not on a ladder/in water, not sprinting,
     * not riding". So we also pause sprint for a moment.
     */
    public static void beforeAttack(Minecraft client) {
        beforeAttack(client, client.hitResult instanceof EntityHitResult);
    }

    /** The same, for an attack that may not be where you're aiming. */
    static void beforeAttack(Minecraft client, boolean hits) {
        if (Moves.ONE_PER_TICK) {
            if (landing) pauseSprint(client.player);
            return;
        }
        if (!hits || !shouldSendCrit(client)) return;
        LocalPlayer player = client.player;
        ClientPacketListener handler = player.connection;
        pauseSprint(player);
        // Tiny hop: up then settle, both airborne. The attack packet that follows is seen as a crit.
        handler.send(new ServerboundMovePlayerPacket.Pos(
                player.getX(), player.getY() + 0.0625, player.getZ(), false, false));
        handler.send(new ServerboundMovePlayerPacket.Pos(
                player.getX(), player.getY() + 0.00001, player.getZ(), false, false));
        sentPacket = true;
    }

    private static void pauseSprint(LocalPlayer player) {
        wasSprinting = player.isSprinting() && !AntiHunger.hidesSprint(player); // as far as the server knows
        if (wasSprinting) player.connection.send(
                new ServerboundPlayerCommandPacket(player, ServerboundPlayerCommandPacket.Action.STOP_SPRINTING));
    }

    private static int hop;         // ticks left before a held-back hit lands
    private static boolean landing; // set while that hit is being made
    private static boolean aura;    // it's Kill Aura's, not a click

    /**
     * Newer servers take one position a tick, so the hop needs two of them: up, then down.
     * Your hit waits for it, a tenth of a second. Returns true if this click should wait.
     */
    public static boolean holdBack(Minecraft client) {
        return holdBack(client, false);
    }

    static boolean holdBack(Minecraft client, boolean forAura) {
        if (!Moves.ONE_PER_TICK || landing) return false;
        if (hop > 0) return true; // already on its way
        if (!forAura && !(client.hitResult instanceof EntityHitResult) || !shouldSendCrit(client)) return false;
        aura = forAura;
        hop = forAura ? 3 : 2; // Kill Aura acts after this tick's position went out, so its hop starts a tick later
        Nudge.next(client.player.getY() + 0.0625);
        return true;
    }

    /** Runs every tick before clicks are handled. True when the held-back hit should land now. */
    public static boolean ready(Minecraft client) {
        if (hop == 0) return false;
        LocalPlayer player = client.player;
        if (player == null) {
            hop = 0;
            Nudge.clear();
            return false;
        }
        if (--hop > 0) {
            if (hop == 1 && player.onGround()) Nudge.next(player.getY() + 0.00001);
            return false;
        }
        return landing = true;
    }

    /** Whether the held-back hit is Kill Aura's to make. */
    public static boolean isAura() {
        return aura;
    }

    public static void landed() {
        landing = false;
    }

    private static boolean wasSprinting;

    public static void afterAttack(Minecraft client) {
        if (!sentPacket && !landing) return;
        sentPacket = false;
        LocalPlayer player = client.player;
        if (player == null) return;
        ClientPacketListener handler = player.connection;
        // Settle back to the real position, so the server's next move check lines up
        if (!landing) handler.send(new ServerboundMovePlayerPacket.Pos(
                player.getX(), player.getY(), player.getZ(),
                player.onGround(), player.horizontalCollision));
        if (wasSprinting) handler.send(
                new ServerboundPlayerCommandPacket(player, ServerboundPlayerCommandPacket.Action.START_SPRINTING));
    }

    /** Whether the server has been told you're in the air for this hit. */
    static boolean isHopping() {
        return sentPacket || landing;
    }

    private static boolean shouldSendCrit(Minecraft client) {
        if (!active || Spectate.away()) return false;
        LocalPlayer player = client.player;
        if (player == null || player.isSpectator()) return false;
        if (client.isLocalServer()) return false; // singleplayer uses the forced path
        // Server would reject anyway
        if (!player.onGround()) return false; // already airborne; vanilla crit may already apply
        if (player.isInWater() || player.isInLava()) return false;
        if (player.isPassenger() || player.onClimbable()) return false;
        return roll();
    }

    private static boolean roll() {
        return ThreadLocalRandom.current().nextInt(100) < Config.critChance;
    }
}
