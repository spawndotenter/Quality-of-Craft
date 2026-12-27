package com.qualityofcraft;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.network.ServerPlayerEntity;

/**
 * Puts a totem of undying in your main hand right before you die, and what you were holding back after.
 * Your offhand is left alone. In singleplayer this happens at the very moment of death. A server only
 * tells you about a hit afterwards, so there the totem goes in when the next hit could be the last.
 */
public final class AutoTotem {
    private static final int BAG = 36;         // hotbar and inventory, without armor and offhand
    private static final int HIT_MEMORY = 100; // ticks a hit is remembered as a sign of the next one
    private static final int LANDING = 4;      // ticks before a deadly landing

    public static boolean active;

    private static ClientPlayerEntity you;
    private static float lastHealth, lastHit;
    private static int hitAge;
    private static int hand = -1, home; // while a totem is out: its hotbar slot, and where it came from

    private AutoTotem() {}

    public static void toggle() {
        active = !active;
    }

    private static boolean isTotem(ItemStack stack) {
        return stack.isOf(Items.TOTEM_OF_UNDYING);
    }

    private static boolean protects(ItemStack stack) {
        return stack.contains(DataComponentTypes.DEATH_PROTECTION);
    }

    private static int findTotem(PlayerInventory inventory) {
        for (int i = 0; i < BAG; i++) if (isTotem(inventory.getStack(i))) return i;
        return -1;
    }

    // Singleplayer: called by the game's own server around its check for a totem

    private static ItemStack held; // what the totem replaced, or null
    private static int heldSlot, totemSlot;

    /** You are about to die: put a totem in your hand if there isn't one in either. */
    public static void beforeDeath(LivingEntity dying, DamageSource source) {
        held = null;
        if (!active || !(dying instanceof ServerPlayerEntity player) || !Jesus.isYou(player)) return;
        if (source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)) return; // /kill and the void ignore totems
        if (protects(player.getMainHandStack()) || protects(player.getOffHandStack())) return;
        PlayerInventory inventory = player.getInventory();
        totemSlot = findTotem(inventory);
        if (totemSlot < 0) return;
        heldSlot = inventory.getSelectedSlot();
        held = inventory.getStack(heldSlot);
        inventory.setStack(heldSlot, inventory.getStack(totemSlot));
        inventory.setStack(totemSlot, ItemStack.EMPTY);
    }

    public static void afterDeath(LivingEntity saved) {
        if (held == null || !(saved instanceof ServerPlayerEntity player)) return;
        PlayerInventory inventory = player.getInventory();
        inventory.setStack(totemSlot, inventory.getStack(heldSlot)); // empty now, unless it wasn't used
        inventory.setStack(heldSlot, held);
        held = null;
    }

    // Servers: from here on it's only what your own game can see and do

    public static void tick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (player == null || client.isInSingleplayer()) {
            hand = -1;
            return;
        }
        float health = player.getHealth() + player.getAbsorptionAmount();
        if (player != you) { // joined or respawned
            you = player;
            lastHealth = health;
            lastHit = 0;
            hand = -1;
        }
        if (health < lastHealth) {
            lastHit = lastHealth - health;
            hitAge = 0;
        } else if (++hitAge > HIT_MEMORY) {
            lastHit = 0;
        }
        lastHealth = health;

        PlayerInventory inventory = player.getInventory();
        boolean danger = active && player.isAlive() && !player.isCreative() && !player.isSpectator()
                && couldDie(client, player, health);
        if (hand >= 0) {
            boolean used = !isTotem(inventory.getStack(hand));
            if (danger && !used && hand == inventory.getSelectedSlot()) return; // still needed
            swap(client, player, home, hand); // your item goes back where it was
            hand = -1;
            return;
        }
        if (!danger || protects(player.getMainHandStack()) || protects(player.getOffHandStack())) return;
        int totem = findTotem(inventory);
        if (totem < 0) return;
        home = totem;
        hand = inventory.getSelectedSlot();
        swap(client, player, home, hand);
    }

    /** Low on hearts, another hit like the last would do it, or landing any moment from too high. */
    private static boolean couldDie(MinecraftClient client, ClientPlayerEntity player, float health) {
        if (health <= Config.totemHearts * 2 || health <= lastHit) return true;
        double fall = player.getVelocity().y;
        return !NoFallDamage.active && fall < 0 && player.fallDistance - 3 >= health
                && !client.world.isSpaceEmpty(player, player.getBoundingBox().stretch(0, fall * LANDING, 0));
    }

    /** Swaps an inventory slot with a hotbar slot. Your inventory is part of every open container. */
    private static void swap(MinecraftClient client, ClientPlayerEntity player, int from, int hotbar) {
        for (Slot slot : player.currentScreenHandler.slots) {
            if (slot.inventory != player.getInventory() || slot.getIndex() != from) continue;
            client.interactionManager.clickSlot(
                    player.currentScreenHandler.syncId, slot.id, hotbar, SlotActionType.SWAP, player);
            return;
        }
    }
}
