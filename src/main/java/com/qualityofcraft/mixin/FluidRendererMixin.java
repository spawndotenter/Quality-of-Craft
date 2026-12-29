package com.qualityofcraft.mixin;

import com.qualityofcraft.XRay;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.block.FluidRenderer;
import net.minecraft.fluid.FluidState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.BlockRenderView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Water and lava with X-Ray on: hidden, or drawn even where blocks cover them. */
@Mixin(FluidRenderer.class)
public abstract class FluidRendererMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void qoc$hide(BlockRenderView world, BlockPos pos, VertexConsumer vertices, BlockState block,
            FluidState fluid, CallbackInfo ci) {
        if (XRay.hidesLiquids()) ci.cancel();
    }

    @Inject(method = "shouldRenderSide", at = @At("HEAD"), cancellable = true)
    private static void qoc$side(FluidState fluid, BlockState block, Direction side, FluidState neighbor,
            CallbackInfoReturnable<Boolean> cir) {
        if (XRay.hiding()) cir.setReturnValue(!neighbor.getFluid().matchesType(fluid.getFluid()));
    }

    @Inject(method = "shouldSkipRendering", at = @At("HEAD"), cancellable = true)
    private static void qoc$covered(Direction side, float height, BlockState neighbor,
            CallbackInfoReturnable<Boolean> cir) {
        if (XRay.hiding()) cir.setReturnValue(false);
    }
}
