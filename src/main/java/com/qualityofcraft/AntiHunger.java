package com.qualityofcraft;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.component.EnchantmentEffectComponentTypes;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.util.Identifier;

/**
 * Lose hunger slower. The server charges you for sprinting along the ground and for jumping off it,
 * going by what your game reports. So this keeps quiet about sprinting, and about touching the ground
 * whenever that makes no difference. Healing, fighting, mining and swimming still cost hunger.
 */
public final class AntiHunger {
    private static final Identifier SPRINT_BOOST = Identifier.ofVanilla("sprinting");

    public static boolean active;

    private static boolean ground;    // what the server is told this tick
    private static boolean wasGround; // really on it, last tick
    private static double lastY;

    private AntiHunger() {}

    public static void toggle() {
        active = !active;
    }

    /** Swimming only works if the server knows you're sprinting. */
    public static boolean hidesSprint(ClientPlayerEntity player) {
        return active && Config.hungerSprint && !player.isTouchingWater();
    }

    /** Runs right before your position is sent, to settle what it says about the ground. */
    public static void beforeMove(ClientPlayerEntity player) {
        boolean real = player.isOnGround();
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

    private static boolean hidesGround(ClientPlayerEntity player) {
        return player.isOnGround() && canHide(player);
    }

    private static boolean canHide(ClientPlayerEntity player) {
        if (!active || !Config.hungerGround || player.isTouchingWater()
                || player.hasVehicle() || player.getAbilities().flying) return false;
        // Digging is five times slower off the ground
        if (MinecraftClient.getInstance().interactionManager.isBreakingBlock() || PacketMine.isBusy()) return false;
        if (Jesus.active && Jesus.onFluid(player)) return false;
        // Frost Walker and Soul Speed need the ground
        return !EnchantmentHelper.hasAnyEnchantmentsWith(
                player.getEquippedStack(EquipmentSlot.FEET), EnchantmentEffectComponentTypes.LOCATION_CHANGED);
    }

    /** Tells the server you're on the ground after all, for something that works better there. */
    public static void showGround(ClientPlayerEntity player) {
        if (hidesGround(player)) sendGround(player, true);
    }

    /** The same, for Packet Mine, which may have only just become busy. */
    static void sayGround(ClientPlayerEntity player) {
        if (!ground && player.isOnGround()) sendGround(player, true);
    }

    public static void hideGround(ClientPlayerEntity player) {
        if (hidesGround(player)) sendGround(player, false);
    }

    private static void sendGround(ClientPlayerEntity player, boolean on) {
        player.networkHandler.sendPacket(new PlayerMoveC2SPacket.OnGroundOnly(on, player.horizontalCollision));
    }

    /** So sword sweeps and the extra knockback of a sprinting hit keep working. */
    public static void beforeHit(ClientPlayerEntity player) {
        if (Critical.isHopping()) return; // that needs the opposite
        showGround(player);
        sendSprint(player, ClientCommandC2SPacket.Mode.START_SPRINTING);
    }

    public static void afterHit(ClientPlayerEntity player, boolean sprinting) {
        if (Critical.isHopping()) return;
        hideGround(player);
        if (sprinting) sendSprint(player, ClientCommandC2SPacket.Mode.STOP_SPRINTING);
    }

    private static void sendSprint(ClientPlayerEntity player, ClientCommandC2SPacket.Mode mode) {
        boolean stop = mode == ClientCommandC2SPacket.Mode.STOP_SPRINTING;
        if (hidesSprint(player) && (stop || player.isSprinting())) {
            player.networkHandler.sendPacket(new ClientCommandC2SPacket(player, mode));
        }
    }

    /** The server sends back your speed without the sprinting part, so put that back. */
    public static void tick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (player == null || !player.isSprinting() || !hidesSprint(player)) return;
        var speed = player.getAttributeInstance(EntityAttributes.MOVEMENT_SPEED);
        if (speed != null && !speed.hasModifier(SPRINT_BOOST)) player.setSprinting(true);
    }
}
