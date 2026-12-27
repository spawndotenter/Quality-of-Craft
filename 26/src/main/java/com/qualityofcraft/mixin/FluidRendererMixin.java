package com.qualityofcraft.mixin;

import com.qualityofcraft.XRay;
import net.minecraft.client.renderer.block.FluidRenderer;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Water and lava with X-Ray on: hidden, or drawn even where blocks cover them. */
@Mixin(FluidRenderer.class)
public abstract class FluidRendererMixin {
    @Inject(method = "tesselate", at = @At("HEAD"), cancellable = true)
    private void qoc$hide(CallbackInfo ci) {
        if (XRay.hidesLiquids()) ci.cancel();
    }

    @Inject(method = "shouldRenderFace", at = @At("HEAD"), cancellable = true)
    private static void qoc$side(FluidState fluid, BlockState block, Direction side, FluidState neighbor,
            CallbackInfoReturnable<Boolean> cir) {
        if (XRay.hiding()) cir.setReturnValue(!neighbor.getType().isSame(fluid.getType()));
    }

    @Inject(method = "isFaceOccludedByNeighbor", at = @At("HEAD"), cancellable = true)
    private static void qoc$covered(CallbackInfoReturnable<Boolean> cir) {
        if (XRay.hiding()) cir.setReturnValue(false);
    }
}
