package com.qualityofcraft;

import com.qualityofcraft.mixin.EntityAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Input;

/** Always sneaking, also when the game isn't listening to your keys: in menus, your inventory and Freecam. */
public final class ToggleSneak {
    public static boolean active;
    private static final int SNEAKING = 1; // which of an entity's flags
    private static ClientInput forced; // the one that was last told to sneak
    private static int forgotten; // ticks since the server last had you sneaking

    private ToggleSneak() {}

    public static void toggle() {
        active = !active;
    }

    /** Runs every tick, right after the keys are read. */
    public static void apply(LocalPlayer player) {
        ClientInput input = player.input;
        if (active && !player.isPassenger()) { // sneaking would throw you off
            forced = input;
            sneak(input, true);
            // Some things make the server stand you up without your game knowing, so tell it again
            if (((EntityAccessor) player).qoc$getFlag(SNEAKING)) {
                forgotten = 0;
            } else if (++forgotten >= 10) {
                forgotten = 0;
                player.connection.send(new ServerboundPlayerInputPacket(input.keyPresses));
            }
        } else if (forced == input) {
            forced = null;
            // The keyboard's is made anew every tick, but Freecam's never changes by itself
            if (!(input instanceof KeyboardInput)) sneak(input, false);
        }
    }

    private static void sneak(ClientInput input, boolean on) {
        Input now = input.keyPresses;
        if (now.shift() != on) {
            input.keyPresses = new Input(
                    now.forward(), now.backward(), now.left(), now.right(), now.jump(), on, now.sprint());
        }
    }

    /** For what sneaking on purpose does in other modules: only counts the key itself while this is on. */
    public static boolean byHand(Entity you) {
        if (!active) return you.isShiftKeyDown();
        return !Spectate.away() && Minecraft.getInstance().options.keyShift.isDown();
    }

    /** Sneaking also moves you down when flying or in water, which would never stop. */
    public static boolean goesDown(LocalPlayer player, boolean sneaking) {
        return active && (player.getAbilities().flying || player.isInWater()) ? byHand(player) : sneaking;
    }
}
