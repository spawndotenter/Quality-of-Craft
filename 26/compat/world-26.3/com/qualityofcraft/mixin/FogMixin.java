package com.qualityofcraft.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.fog.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** No fog on what shows through walls: its lines would fade into the fog's color with distance. */
@Mixin(LevelRenderer.class)
public abstract class FogMixin {
    @Unique private GpuBufferSlice qoc$fog;

    @Inject(method = "executeAlwaysOnTop", at = @At("HEAD"))
    private void qoc$noFog(CallbackInfo ci) {
        qoc$fog = RenderSystem.getShaderFog();
        RenderSystem.setShaderFog(((GameRendererAccessor) Minecraft.getInstance().gameRenderer)
                .qoc$fogRenderer().getBuffer(FogRenderer.FogMode.NONE));
    }

    @Inject(method = "executeAlwaysOnTop", at = @At("RETURN"))
    private void qoc$fogAgain(CallbackInfo ci) {
        RenderSystem.setShaderFog(qoc$fog);
    }
}
