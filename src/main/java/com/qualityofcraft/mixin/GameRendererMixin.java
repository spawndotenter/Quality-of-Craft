package com.qualityofcraft.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.qualityofcraft.Overlay;
import com.qualityofcraft.Spectate;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lets tracers start at the crosshair however the view is swaying, and hides your hand while you spectate. */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Inject(method = {"tiltViewWhenHurt", "bobView"}, at = @At("RETURN"))
    private void qoc$sway(MatrixStack matrices, float tickProgress, CallbackInfo ci) {
        Overlay.sway(matrices.peek().getPositionMatrix());
    }

    @ModifyExpressionValue(method = "renderHand", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/option/Perspective;isFirstPerson()Z"))
    private boolean qoc$noHand(boolean firstPerson) {
        return firstPerson && !Spectate.active;
    }

    @Inject(method = "renderWorld", at = @At("RETURN"))
    private void qoc$done(RenderTickCounter ticks, CallbackInfo ci) {
        Overlay.sway(null);
    }
}
