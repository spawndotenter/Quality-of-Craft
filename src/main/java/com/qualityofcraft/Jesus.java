package com.qualityofcraft;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.EntityShapeContext;
import net.minecraft.block.ShapeContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/** Walk on water and lava. Hold sneak to go under. */
public final class Jesus {
    public static boolean active;

    public static void toggle() {
        active = !active;
    }

    /** You, on the client or on your own singleplayer server. */
    static boolean isYou(Entity entity) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (entity == client.player) return entity != null;
        return client.player != null && client.isInSingleplayer() && entity instanceof PlayerEntity
                && entity.getUuid().equals(client.player.getUuid());
    }

    /** A solid shape up to the fluid's surface, or null to leave the block as it is. */
    public static VoxelShape surface(AbstractBlock.AbstractBlockState state, BlockView world,
            BlockPos pos, ShapeContext context) {
        if (!active || !(context instanceof EntityShapeContext)) return null;
        FluidState fluid = state.getFluidState();
        if (fluid.isEmpty()) return null;
        Entity entity = ((EntityShapeContext) context).getEntity();
        if (entity == null || !isYou(entity) || entity.isSneaking()) return null;
        double height = fluid.getHeight(world, pos);
        // Servers burn you for touching lava's surface, so stand just above it
        if (fluid.isIn(FluidTags.LAVA)) height = Math.min(1, height + 0.02);
        if (entity.getY() < pos.getY() + height - 1.0e-5) return null; // already below it
        return VoxelShapes.cuboid(0, 0, 0, 1, height, 1);
    }

    /** True if you're landing on (or in) water or lava. */
    static boolean onFluid(Entity entity) {
        return fluidAt(entity, -0.01) || fluidAt(entity, 0.01);
    }

    private static boolean fluidAt(Entity entity, double offset) {
        BlockPos pos = BlockPos.ofFloored(entity.getX(), entity.getY() + offset, entity.getZ());
        return !entity.getEntityWorld().getFluidState(pos).isEmpty();
    }

    /** True if the first block below you that isn't air is water or lava. */
    static boolean fluidBelow(Entity entity) {
        World world = entity.getEntityWorld();
        for (int y = (int) Math.floor(entity.getY()); y >= world.getBottomY(); y--) {
            BlockPos pos = BlockPos.ofFloored(entity.getX(), y, entity.getZ());
            if (!world.getFluidState(pos).isEmpty()) return true;
            if (!world.getBlockState(pos).isAir()) return false;
        }
        return false;
    }

    /** If you end up in the fluid, carry you back to the top. */
    public static Vec3d rise(Entity entity, MovementType type, Vec3d movement) {
        if (!active || Freecam.active || type != MovementType.SELF) return movement;
        ClientPlayerEntity player = MinecraftClient.getInstance().player;
        if (entity != player || player.isSneaking() || player.getAbilities().flying
                || player.hasVehicle() || !(player.isTouchingWater() || player.isInLava())) {
            return movement;
        }
        return new Vec3d(movement.x, Math.max(movement.y, 0.11), movement.z);
    }
}
