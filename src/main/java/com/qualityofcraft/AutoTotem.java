package com.qualityofcraft;

import net.minecraft.block.BedBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.RespawnAnchorBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.TntEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.vehicle.TntMinecartEntity;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Difficulty;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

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

    public static void tick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (!active || player == null || !player.isAlive() || player.isSpectator()) {
            had = used = false; // forget what was there before
            return;
        }
        boolean has = player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING);
        if (had && !has) {
            waited = 0; // the delay starts again
            // Gone without you moving it, so it saved you
            used = client.currentScreen == null && !player.getMainHandStack().isOf(Items.TOTEM_OF_UNDYING);
        }
        had = has;
        if (has) used = false;
        if (waited < Config.totemDelay) {
            waited++;
            return;
        }
        if (has || !(Config.totemStrict || used || inDanger(client.world, player))) return;
        // Your inventory is part of every open container, so this works with a chest open too
        for (Slot slot : player.currentScreenHandler.slots) {
            if (slot.inventory != player.getInventory() || slot.getIndex() >= 36
                    || !slot.getStack().isOf(Items.TOTEM_OF_UNDYING)) continue;
            client.interactionManager.clickSlot(
                    player.currentScreenHandler.syncId, slot.id, OFFHAND, SlotActionType.SWAP, player);
            waited = 0;
            return;
        }
    }

    private static boolean inDanger(ClientWorld world, ClientPlayerEntity player) {
        if (Config.totemElytra && player.isGliding()) return true;
        double left = player.getHealth() + player.getAbsorptionAmount() - Config.totemHealth;
        if (left <= 0) return true;
        if (Config.totemFall && fall(player) >= left) return true;
        return Config.totemExplosion && explosion(world, player, left);
    }

    /** What landing right now would cost you. */
    private static double fall(ClientPlayerEntity player) {
        if (NoFallDamage.active || player.getAbilities().flying || player.isTouchingWater()) return 0;
        return Math.max(0, Math.ceil(player.fallDistance - 3));
    }

    /** Could anything explosive close by take at least this much? */
    private static boolean explosion(ClientWorld world, ClientPlayerEntity player, double left) {
        for (Entity entity : world.getOtherEntities(player, player.getBoundingBox().expand(12))) {
            float power = 0;
            if (entity instanceof EndCrystalEntity) power = 6;
            else if (entity instanceof TntEntity) power = 4;
            else if (entity instanceof TntMinecartEntity cart && cart.isPrimed()) power = 4;
            else if (entity instanceof CreeperEntity creeper && creeper.getLerpedFuseTime(1) > 0) {
                power = creeper.isCharged() ? 6 : 3;
            }
            if (power > 0 && blast(world, player, entity.getEntityPos(), power) >= left) return true;
        }
        // Beds blow up outside the overworld, and charged respawn anchors outside the nether
        boolean beds = world.getRegistryKey() != World.OVERWORLD, anchors = world.getRegistryKey() != World.NETHER;
        BlockPos you = player.getBlockPos();
        for (BlockPos pos : BlockPos.iterateOutwards(you, BLAST_BLOCKS, BLAST_BLOCKS, BLAST_BLOCKS)) {
            BlockState state = world.getBlockState(pos);
            boolean bomb = beds && state.getBlock() instanceof BedBlock || anchors
                    && state.getBlock() instanceof RespawnAnchorBlock && state.get(RespawnAnchorBlock.CHARGES) > 0;
            if (bomb && blast(world, player, Vec3d.ofCenter(pos), 5) >= left) return true;
        }
        return false;
    }

    /** The game's own explosion damage, with your armor but not your enchantments. */
    private static double blast(ClientWorld world, ClientPlayerEntity player, Vec3d center, float power) {
        double reach = power * 2, distance = Math.sqrt(player.squaredDistanceTo(center)) / reach;
        if (distance > 1) return 0;
        double impact = (1 - distance) * exposure(world, player, center);
        if (impact <= 0) return 0;
        double damage = (impact * impact + impact) / 2 * 7 * reach + 1;
        Difficulty difficulty = world.getDifficulty();
        if (difficulty == Difficulty.PEACEFUL) return 0;
        if (difficulty == Difficulty.EASY) damage = Math.min(damage / 2 + 1, damage);
        if (difficulty == Difficulty.HARD) damage *= 1.5;
        double armor = player.getArmor(), toughness = player.getAttributeValue(EntityAttributes.ARMOR_TOUGHNESS);
        double blocked = Math.max(armor / 5, Math.min(20, armor - damage / (2 + toughness / 4)));
        return damage * (1 - blocked / 25);
    }

    /** How much of you the explosion can see, from 0 to 1, going by feet, middle and eyes. */
    private static double exposure(ClientWorld world, ClientPlayerEntity player, Vec3d center) {
        Vec3d feet = player.getEntityPos().add(0, 0.1, 0);
        int seen = 0;
        for (Vec3d part : new Vec3d[] {feet, player.getBoundingBox().getCenter(), player.getEyePos()}) {
            HitResult hit = world.raycast(new RaycastContext(part, center,
                    RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, player));
            // The bomb's own block doesn't shield you from it
            if (hit.getType() == HitResult.Type.MISS || hit.getPos().squaredDistanceTo(center) < 0.8) seen++;
        }
        return seen / 3.0;
    }
}
