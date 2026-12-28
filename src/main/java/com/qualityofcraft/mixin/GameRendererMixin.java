package com.qualityofcraft.mixin;

import com.qualityofcraft.Overlay;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lets tracers start at the crosshair however the view is swaying. */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Inject(method = {"tiltViewWhenHurt", "bobView"}, at = @At("RETURN"))
    private void qoc$sway(MatrixStack matrices, float tickProgress, CallbackInfo ci) {
        Overlay.sway(matrices.peek().getPositionMatrix());
    }

    @Inject(method = "renderWorld", at = @At("RETURN"))
    private void qoc$done(RenderTickCounter ticks, CallbackInfo ci) {
        Overlay.sway(null);
    }
}
