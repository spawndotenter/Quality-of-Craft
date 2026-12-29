package com.qualityofcraft.mixin;

import com.qualityofcraft.XRay;
import net.minecraft.core.BlockPos;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.world.level.BlockAndLightGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Light for X-Ray, since it's dark underground. */
@Mixin(LevelRenderer.class)
public abstract class LightMixin {
    @Inject(method = "getLightCoords(Lnet/minecraft/client/renderer/LevelRenderer$BrightnessGetter;Lnet/minecraft/world/level/BlockAndLightGetter;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;)I",
            at = @At("HEAD"), cancellable = true)
    private static void qoc$bright(LevelRenderer.BrightnessGetter getter, BlockAndLightGetter level, BlockState state,
            BlockPos pos, CallbackInfoReturnable<Integer> cir) {
        if (XRay.hiding()) cir.setReturnValue(15728880); // sky 15, block 15
    }
}
