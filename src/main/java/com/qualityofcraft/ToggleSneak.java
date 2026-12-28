package com.qualityofcraft;

import com.qualityofcraft.mixin.EntityAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.input.Input;
import net.minecraft.client.input.KeyboardInput;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.network.packet.c2s.play.PlayerInputC2SPacket;
import net.minecraft.util.PlayerInput;

/** Always sneaking, also when the game isn't listening to your keys: in menus, your inventory and Freecam. */
public final class ToggleSneak {
    public static boolean active;
    private static final int SNEAKING = 1; // which of an entity's flags
    private static Input forced; // the one that was last told to sneak
    private static int forgotten; // ticks since the server last had you sneaking

    private ToggleSneak() {}

    public static void toggle() {
        active = !active;
    }

    /** Runs every tick, right after the keys are read. */
    public static void apply(ClientPlayerEntity player) {
        Input input = player.input;
        if (active && !player.hasVehicle()) { // sneaking would throw you off
            forced = input;
            sneak(input, true);
            // Some things make the server stand you up without your game knowing, so tell it again
            if (((EntityAccessor) player).qoc$getFlag(SNEAKING)) {
                forgotten = 0;
            } else if (++forgotten >= 10) {
                forgotten = 0;
                player.networkHandler.sendPacket(new PlayerInputC2SPacket(input.playerInput));
            }
        } else if (forced == input) {
            forced = null;
            // The keyboard's is made anew every tick, but Freecam's never changes by itself
            if (!(input instanceof KeyboardInput)) sneak(input, false);
        }
    }

    private static void sneak(Input input, boolean on) {
        PlayerInput now = input.playerInput;
        if (now.sneak() != on) {
            input.playerInput = new PlayerInput(
                    now.forward(), now.backward(), now.left(), now.right(), now.jump(), on, now.sprint());
        }
    }

    /** For what sneaking on purpose does in other modules: only counts the key itself while this is on. */
    public static boolean byHand(Entity you) {
        if (!active) return you.isSneaking();
        return !Spectate.away() && MinecraftClient.getInstance().options.sneakKey.isPressed();
    }

    /** Sneaking also moves you down when flying or in water, which would never stop. */
    public static boolean goesDown(ClientPlayerEntity player, boolean sneaking) {
        return active && (player.getAbilities().flying || player.isTouchingWater()) ? byHand(player) : sneaking;
    }
}
