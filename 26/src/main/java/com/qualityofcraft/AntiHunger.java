package com.qualityofcraft;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

/**
 * Lose hunger slower. The server charges you for sprinting along the ground and for jumping off it,
 * going by what your game reports. So this keeps quiet about sprinting, and about touching the ground
 * whenever that makes no difference. Healing, fighting, mining and swimming still cost hunger.
 */
public final class AntiHunger {
    private static final Identifier SPRINT_BOOST = Identifier.withDefaultNamespace("sprinting");

    public static boolean active;

    private static boolean ground;    // what the server is told this tick
    private static boolean wasGround; // really on it, last tick
    private static double lastY;

    private AntiHunger() {}

    public static void toggle() {
        active = !active;
    }

    /** Swimming only works if the server knows you're sprinting. */
    public static boolean hidesSprint(LocalPlayer player) {
        return active && Config.hungerSprint && !player.isInWater();
    }

    /** Runs right before your position is sent, to settle what it says about the ground. */
    public static void beforeMove(LocalPlayer player) {
        boolean real = player.onGround();
        // The server has to see you land, or your falls would add up and hurt later
        boolean landed = real && (!wasGround || player.getY() < lastY);
        ground = real && (landed || !hidesGround(player));
        // The server puts you on the ground by itself, and charges for a jump if you leave it going up.
        // So say you're off it just before, while you haven't moved yet
        if (!real && wasGround && player.getY() > lastY && canHide(player)) sendGround(player, false);
        wasGround = real;
        lastY = player.getY();
    }

    public static boolean reportedGround() {
        return ground;
    }

    private static boolean hidesGround(LocalPlayer player) {
        return player.onGround() && canHide(player);
    }

    private static boolean canHide(LocalPlayer player) {
        if (!active || !Config.hungerGround || player.isInWater()
                || player.isPassenger() || player.getAbilities().flying) return false;
        // Digging is five times slower off the ground
        if (Minecraft.getInstance().gameMode.isDestroying() || PacketMine.isBusy()) return false;
        if (Jesus.active && Jesus.onFluid(player)) return false;
        // Frost Walker and Soul Speed need the ground
        return !EnchantmentHelper.has(
                player.getItemBySlot(EquipmentSlot.FEET), EnchantmentEffectComponents.LOCATION_CHANGED);
    }

    /** Tells the server you're on the ground after all, for something that works better there. */
    public static void showGround(LocalPlayer player) {
        if (hidesGround(player)) sendGround(player, true);
    }

    /** The same, for Packet Mine, which may have only just become busy. */
    static void sayGround(LocalPlayer player) {
        if (!ground && player.onGround()) sendGround(player, true);
    }

    public static void hideGround(LocalPlayer player) {
        if (hidesGround(player)) sendGround(player, false);
    }

    private static void sendGround(LocalPlayer player, boolean on) {
        player.connection.send(new ServerboundMovePlayerPacket.StatusOnly(on, player.horizontalCollision));
    }

    /** So sword sweeps and the extra knockback of a sprinting hit keep working. */
    public static void beforeHit(LocalPlayer player) {
        if (Critical.isHopping()) return; // that needs the opposite
        showGround(player);
        sendSprint(player, ServerboundPlayerCommandPacket.Action.START_SPRINTING);
    }

    public static void afterHit(LocalPlayer player, boolean sprinting) {
        if (Critical.isHopping()) return;
        hideGround(player);
        if (sprinting) sendSprint(player, ServerboundPlayerCommandPacket.Action.STOP_SPRINTING);
    }

    private static void sendSprint(LocalPlayer player, ServerboundPlayerCommandPacket.Action mode) {
        boolean stop = mode == ServerboundPlayerCommandPacket.Action.STOP_SPRINTING;
        if (hidesSprint(player) && (stop || player.isSprinting())) {
            player.connection.send(new ServerboundPlayerCommandPacket(player, mode));
        }
    }

    /** The server sends back your speed without the sprinting part, so put that back. */
    public static void tick(Minecraft client) {
        LocalPlayer player = client.player;
        if (player == null || !player.isSprinting() || !hidesSprint(player)) return;
        var speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null && !speed.hasModifier(SPRINT_BOOST)) player.setSprinting(true);
    }
}
