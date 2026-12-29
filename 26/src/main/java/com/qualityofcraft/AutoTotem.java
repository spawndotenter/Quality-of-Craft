package com.qualityofcraft;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.vehicle.minecart.MinecartTNT;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Puts a totem of undying in your offhand. Strict always holds one. Smart waits until you're low, or
 * something around you could leave you low: a fall, an explosion, or gliding with an elytra. When one
 * is used, the next goes in right away, since its golden hearts can put you just above "low".
 */
public final class AutoTotem {
    private static final int OFFHAND = 40; // the offhand's place in the inventory
    private static final int BLAST_BLOCKS = 6; // how far to look for beds and anchors

    public static boolean active;

    private static boolean had; // a totem in the offhand, last tick
    private static boolean used; // so the next one is needed
    private static int waited;

    private AutoTotem() {}

    public static void toggle() {
        active = !active;
        waited = Config.totemDelay;
    }

    public static void tick(Minecraft client) {
        LocalPlayer player = client.player;
        if (!active || player == null || !player.isAlive() || player.isSpectator()) {
            had = used = false; // forget what was there before
            return;
        }
        boolean has = player.getOffhandItem().is(Items.TOTEM_OF_UNDYING);
        if (had && !has) {
            waited = 0; // the delay starts again
            // Gone without you moving it, so it saved you
            used = ScreenAccess.get(client) == null && !player.getMainHandItem().is(Items.TOTEM_OF_UNDYING);
        }
        had = has;
        if (has) used = false;
        if (waited < Config.totemDelay) {
            waited++;
            return;
        }
        if (has || !(Config.totemStrict || used || inDanger(client.level, player))) return;
        // Your inventory is part of every open container, so this works with a chest open too
        for (Slot slot : player.containerMenu.slots) {
            if (slot.container != player.getInventory() || slot.getContainerSlot() >= 36
                    || !slot.getItem().is(Items.TOTEM_OF_UNDYING)) continue;
            client.gameMode.handleContainerInput(
                    player.containerMenu.containerId, slot.index, OFFHAND, ContainerInput.SWAP, player);
            waited = 0;
            return;
        }
    }

    private static boolean inDanger(ClientLevel world, LocalPlayer player) {
        if (Config.totemElytra && player.isFallFlying()) return true;
        double left = player.getHealth() + player.getAbsorptionAmount() - Config.totemHealth;
        if (left <= 0) return true;
        if (Config.totemFall && fall(player) >= left) return true;
        return Config.totemExplosion && explosion(world, player, left);
    }

    /** What landing right now would cost you. */
    private static double fall(LocalPlayer player) {
        if (NoFallDamage.active || player.getAbilities().flying || player.isInWater()) return 0;
        return Math.max(0, Math.ceil(player.fallDistance - 3));
    }

    /** Could anything explosive close by take at least this much? */
    private static boolean explosion(ClientLevel world, LocalPlayer player, double left) {
        for (Entity entity : world.getEntities(player, player.getBoundingBox().inflate(12))) {
            float power = 0;
            if (entity instanceof EndCrystal) power = 6;
            else if (entity instanceof PrimedTnt) power = 4;
            else if (entity instanceof MinecartTNT cart && cart.isPrimed()) power = 4;
            else if (entity instanceof Creeper creeper && creeper.getSwelling(1) > 0) {
                power = creeper.isPowered() ? 6 : 3;
            }
            if (power > 0 && blast(world, player, entity.position(), power) >= left) return true;
        }
        // Beds blow up outside the overworld, and charged respawn anchors outside the nether
        boolean beds = world.dimension() != Level.OVERWORLD, anchors = world.dimension() != Level.NETHER;
        BlockPos you = player.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(
                you.offset(-BLAST_BLOCKS, -BLAST_BLOCKS, -BLAST_BLOCKS), you.offset(BLAST_BLOCKS, BLAST_BLOCKS, BLAST_BLOCKS))) {
            BlockState state = world.getBlockState(pos);
            boolean bomb = beds && state.getBlock() instanceof BedBlock || anchors
                    && state.getBlock() instanceof RespawnAnchorBlock && state.getValue(RespawnAnchorBlock.CHARGE) > 0;
            if (bomb && blast(world, player, Vec3.atCenterOf(pos), 5) >= left) return true;
        }
        return false;
    }

    /** The game's own explosion damage, with your armor but not your enchantments. */
    private static double blast(ClientLevel world, LocalPlayer player, Vec3 center, float power) {
        double reach = power * 2, distance = Math.sqrt(player.distanceToSqr(center)) / reach;
        if (distance > 1) return 0;
        double impact = (1 - distance) * exposure(world, player, center);
        if (impact <= 0) return 0;
        double damage = (impact * impact + impact) / 2 * 7 * reach + 1;
        Difficulty difficulty = world.getDifficulty();
        if (difficulty == Difficulty.PEACEFUL) return 0;
        if (difficulty == Difficulty.EASY) damage = Math.min(damage / 2 + 1, damage);
        if (difficulty == Difficulty.HARD) damage *= 1.5;
        double armor = player.getArmorValue(), toughness = player.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
        double blocked = Math.max(armor / 5, Math.min(20, armor - damage / (2 + toughness / 4)));
        return damage * (1 - blocked / 25);
    }

    /** How much of you the explosion can see, from 0 to 1, going by feet, middle and eyes. */
    private static double exposure(ClientLevel world, LocalPlayer player, Vec3 center) {
        Vec3 feet = player.position().add(0, 0.1, 0);
        int seen = 0;
        for (Vec3 part : new Vec3[] {feet, player.getBoundingBox().getCenter(), player.getEyePosition()}) {
            HitResult hit = world.clip(new ClipContext(part, center,
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            // The bomb's own block doesn't shield you from it
            if (hit.getType() == HitResult.Type.MISS || hit.getLocation().distanceToSqr(center) < 0.8) seen++;
        }
        return seen / 3.0;
    }
}
