package com.qualityofcraft.mixin;

import com.qualityofcraft.Overlay;
import com.qualityofcraft.XRay;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockRenderView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Light for X-Ray, since it's dark underground, and a place to draw Overlay's highlights. */
@Mixin(WorldRenderer.class)
public abstract class WorldRendererMixin {
    @Inject(method = "getLightmapCoordinates(Lnet/minecraft/client/render/WorldRenderer$BrightnessGetter;Lnet/minecraft/world/BlockRenderView;Lnet/minecraft/block/BlockState;Lnet/minecraft/util/math/BlockPos;)I",
            at = @At("HEAD"), cancellable = true)
    private static void qoc$bright(WorldRenderer.BrightnessGetter getter, BlockRenderView world, BlockState state,
            BlockPos pos, CallbackInfoReturnable<Integer> cir) {
        if (XRay.hiding()) cir.setReturnValue(15728880); // sky 15, block 15
    }

    @Inject(method = "collectGizmos", at = @At("HEAD"))
    private void qoc$overlay(CallbackInfo ci) {
        Overlay.draw();
    }
}
