package com.qualityofcraft.mixin;

import com.qualityofcraft.Overlay;
import com.qualityofcraft.Spectate;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lets tracers start at the crosshair however the view is swaying, and lights the hand you see while spectating. */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Inject(method = {"tiltViewWhenHurt", "bobView"}, at = @At("RETURN"))
    private void qoc$sway(MatrixStack matrices, float tickProgress, CallbackInfo ci) {
        Overlay.sway(matrices.peek().getPositionMatrix());
    }

    @ModifyArg(method = "renderHand", index = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/render/entity/EntityRenderManager;getLight(Lnet/minecraft/entity/Entity;F)I"))
    private Entity qoc$handLight(Entity you) {
        return Spectate.active ? Spectate.shown() : you;
    }

    @Inject(method = "renderWorld", at = @At("RETURN"))
    private void qoc$done(RenderTickCounter ticks, CallbackInfo ci) {
        Overlay.sway(null);
    }
}
