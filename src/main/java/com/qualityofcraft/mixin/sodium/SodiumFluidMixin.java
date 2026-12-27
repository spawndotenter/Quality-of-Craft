package com.qualityofcraft.mixin.sodium;

import com.qualityofcraft.XRay;
import net.minecraft.block.BlockState;
import net.minecraft.fluid.FluidState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.BlockRenderView;
import net.minecraft.world.BlockView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** FluidRendererMixin, for Sodium's own water and lava. */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.compile.pipeline.DefaultFluidRenderer", remap = false)
public abstract class SodiumFluidMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true, remap = false)
    private void qoc$hide(CallbackInfo ci) {
        if (XRay.hidesLiquids()) ci.cancel();
    }

    @Inject(method = "isFullBlockFluidSideVisible", at = @At("HEAD"), cancellable = true, remap = false)
    private void qoc$side(BlockView world, BlockPos pos, Direction side, FluidState fluid,
            CallbackInfoReturnable<Boolean> cir) {
        if (XRay.hiding()) {
            cir.setReturnValue(!world.getFluidState(pos.offset(side)).getFluid().matchesType(fluid.getFluid()));
        }
    }

    @Inject(method = "isFluidSideExposed", at = @At("HEAD"), cancellable = true, remap = false)
    private void qoc$covered(BlockRenderView world, BlockState own, BlockPos neighbor, Direction side, float height,
            CallbackInfoReturnable<Boolean> cir) {
        if (XRay.hiding()) cir.setReturnValue(height > 0);
    }
}
