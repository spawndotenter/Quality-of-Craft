package com.qualityofcraft.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(GameRenderer.class)
public interface GameRendererAccessor {
    @Accessor("fogRenderer")
    FogRenderer qoc$fogRenderer();

    @Invoker("bobHurt")
    void qoc$bobHurt(CameraRenderState camera, PoseStack sway);

    @Invoker("bobView")
    void qoc$bobView(CameraRenderState camera, PoseStack sway);
}
