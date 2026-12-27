package com.qualityofcraft.mixin;

import com.qualityofcraft.XRay;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockRenderView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** It's dark underground, so X-Ray lights everything fully. */
@Mixin(WorldRenderer.class)
public abstract class WorldRendererMixin {
    @Inject(method = "getLightmapCoordinates(Lnet/minecraft/client/render/WorldRenderer$BrightnessGetter;Lnet/minecraft/world/BlockRenderView;Lnet/minecraft/block/BlockState;Lnet/minecraft/util/math/BlockPos;)I",
            at = @At("HEAD"), cancellable = true)
    private static void qoc$bright(WorldRenderer.BrightnessGetter getter, BlockRenderView world, BlockState state,
            BlockPos pos, CallbackInfoReturnable<Integer> cir) {
        if (XRay.hiding()) cir.setReturnValue(15728880); // sky 15, block 15
    }
}
