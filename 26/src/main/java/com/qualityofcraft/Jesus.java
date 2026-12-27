package com.qualityofcraft;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Walk on water and lava. Hold sneak to go under. */
public final class Jesus {
    public static boolean active;

    public static void toggle() {
        active = !active;
    }

    /** You, on the client or on your own singleplayer server. */
    static boolean isYou(Entity entity) {
        Minecraft client = Minecraft.getInstance();
        if (entity == client.player) return entity != null;
        return client.player != null && client.hasSingleplayerServer() && entity instanceof Player
                && entity.getUUID().equals(client.player.getUUID());
    }

    /** A solid shape up to the fluid's surface, or null to leave the block as it is. */
    public static VoxelShape surface(BlockBehaviour.BlockStateBase state, BlockGetter world,
            BlockPos pos, CollisionContext context) {
        if (!active || !(context instanceof EntityCollisionContext)) return null;
        FluidState fluid = state.getFluidState();
        if (fluid.isEmpty()) return null;
        Entity entity = ((EntityCollisionContext) context).getEntity();
        if (entity == null || !isYou(entity) || entity.isShiftKeyDown()) return null;
        double height = fluid.getHeight(world, pos);
        // Servers burn you for touching lava's surface, so stand just above it
        if (fluid.is(FluidTags.LAVA)) height = Math.min(1, height + 0.02);
        if (entity.getY() < pos.getY() + height - 1.0e-5) return null; // already below it
        return Shapes.box(0, 0, 0, 1, height, 1);
    }

    /** True if you're landing on (or in) water or lava. */
    static boolean onFluid(Entity entity) {
        return fluidAt(entity, -0.01) || fluidAt(entity, 0.01);
    }

    private static boolean fluidAt(Entity entity, double offset) {
        BlockPos pos = BlockPos.containing(entity.getX(), entity.getY() + offset, entity.getZ());
        return !entity.level().getFluidState(pos).isEmpty();
    }

    /** True if the first block below you that isn't air is water or lava. */
    static boolean fluidBelow(Entity entity) {
        Level world = entity.level();
        for (int y = (int) Math.floor(entity.getY()); y >= world.getMinY(); y--) {
            BlockPos pos = BlockPos.containing(entity.getX(), y, entity.getZ());
            if (!world.getFluidState(pos).isEmpty()) return true;
            if (!world.getBlockState(pos).isAir()) return false;
        }
        return false;
    }

    /** If you end up in the fluid, carry you back to the top. */
    public static Vec3 rise(Entity entity, MoverType type, Vec3 movement) {
        if (!active || Freecam.active || type != MoverType.SELF) return movement;
        LocalPlayer player = Minecraft.getInstance().player;
        if (entity != player || player.isShiftKeyDown() || player.getAbilities().flying
                || player.isPassenger() || !(player.isInWater() || player.isInLava())) {
            return movement;
        }
        return new Vec3(movement.x, Math.max(movement.y, 0.11), movement.z);
    }
}
