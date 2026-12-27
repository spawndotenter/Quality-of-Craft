package com.qualityofcraft.mixin.sodium;

import com.qualityofcraft.XRay;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** FluidRendererMixin, for Sodium's own water and lava. */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.compile.pipeline.DefaultFluidRenderer")
public abstract class SodiumFluidMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void qoc$hide(CallbackInfo ci) {
        if (XRay.hidesLiquids()) ci.cancel();
    }

    @Inject(method = "isFullBlockFluidSideVisible", at = @At("HEAD"), cancellable = true)
    private void qoc$side(BlockGetter level, BlockPos pos, Direction side, FluidState fluid,
            CallbackInfoReturnable<Boolean> cir) {
        if (XRay.hiding()) {
            cir.setReturnValue(!level.getFluidState(pos.relative(side)).getType().isSame(fluid.getType()));
        }
    }

    // Sodium 0.8 has a second method by this name, so say which
    @Inject(method = "isFluidSideExposed(Lnet/minecraft/client/renderer/block/BlockAndTintGetter;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;F)Z",
            at = @At("HEAD"), cancellable = true)
    private void qoc$covered(BlockAndTintGetter level, BlockState own, BlockPos neighbor, Direction side, float height,
            CallbackInfoReturnable<Boolean> cir) {
        if (XRay.hiding()) cir.setReturnValue(height > 0);
    }
}
