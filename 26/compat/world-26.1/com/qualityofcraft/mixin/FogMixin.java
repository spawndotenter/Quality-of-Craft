package com.qualityofcraft.mixin;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.resource.ResourceHandle;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.joml.Matrix4fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** No fog on what shows through walls: its lines would fade into the fog's color with distance. */
@Mixin(LevelRenderer.class)
public abstract class FogMixin {
    @Inject(method = "lambda$addLateDebugPass$0", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lcom/mojang/blaze3d/systems/RenderSystem;setShaderFog(Lcom/mojang/blaze3d/buffers/GpuBufferSlice;)V"))
    private void qoc$noFog(GpuBufferSlice fog, ResourceHandle<?> target, CameraRenderState camera, Matrix4fc matrix,
            CallbackInfo ci) {
        RenderSystem.setShaderFog(((GameRendererAccessor) Minecraft.getInstance().gameRenderer)
                .qoc$fogRenderer().getBuffer(FogRenderer.FogMode.NONE));
    }

    @Inject(method = "lambda$addLateDebugPass$0", at = @At("RETURN"))
    private void qoc$fogAgain(GpuBufferSlice fog, ResourceHandle<?> target, CameraRenderState camera, Matrix4fc matrix,
            CallbackInfo ci) {
        RenderSystem.setShaderFog(fog);
    }
}
