package com.qualityofcraft;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;

/**
 * Keeps a totem of undying in your offhand while you have one. It has to be there before the hit
 * that would kill you, so it goes in ahead of time, and the next one goes in when one is used up.
 */
public final class AutoTotem {
    private static final int OFFHAND = 40; // the offhand's place in the inventory

    public static boolean active;

    private AutoTotem() {}

    public static void toggle() {
        active = !active;
    }

    public static void tick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (!active || player == null || !player.isAlive() || player.isSpectator() || player.isCreative()) return;
        if (player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) return;
        // Your inventory is part of every open container, so this works with a chest open too
        for (Slot slot : player.currentScreenHandler.slots) {
            if (slot.inventory != player.getInventory() || slot.getIndex() == OFFHAND
                    || !slot.getStack().isOf(Items.TOTEM_OF_UNDYING)) continue;
            client.interactionManager.clickSlot(
                    player.currentScreenHandler.syncId, slot.id, OFFHAND, SlotActionType.SWAP, player);
            return;
        }
    }
}
