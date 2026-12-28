package com.qualityofcraft;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.input.Input;
import net.minecraft.client.input.KeyboardInput;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.util.PlayerInput;

/** Always sneaking, also when the game isn't listening to your keys: in menus, your inventory and Freecam. */
public final class ToggleSneak {
    public static boolean active;
    private static Input forced; // the one that was last told to sneak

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
        return !Freecam.active && MinecraftClient.getInstance().options.sneakKey.isPressed();
    }

    /** Sneaking also moves you down when flying or in water, which would never stop. */
    public static boolean goesDown(ClientPlayerEntity player, boolean sneaking) {
        return active && (player.getAbilities().flying || player.isTouchingWater()) ? byHand(player) : sneaking;
    }
}
