package com.qualityofcraft.mixin;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.systems.RenderSystem;
import com.qualityofcraft.Overlay;
import com.qualityofcraft.XRay;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.fog.FogRenderer;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.Handle;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockRenderView;
import org.joml.Matrix4f;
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

    // The step that draws what shows through walls. Its lines would fade into the fog's color with distance.
    @Inject(method = "method_75413", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lcom/mojang/blaze3d/systems/RenderSystem;setShaderFog(Lcom/mojang/blaze3d/buffers/GpuBufferSlice;)V"))
    private void qoc$noFog(GpuBufferSlice fog, Handle<?> target, CameraRenderState camera, Matrix4f matrix, CallbackInfo ci) {
        RenderSystem.setShaderFog(((GameRendererAccessor) MinecraftClient.getInstance().gameRenderer)
                .qoc$fogRenderer().getFogBuffer(FogRenderer.FogType.NONE));
    }

    @Inject(method = "method_75413", at = @At("RETURN"))
    private void qoc$fogAgain(GpuBufferSlice fog, Handle<?> target, CameraRenderState camera, Matrix4f matrix, CallbackInfo ci) {
        RenderSystem.setShaderFog(fog);
    }
}
