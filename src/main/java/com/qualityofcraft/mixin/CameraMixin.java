package com.qualityofcraft.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.qualityofcraft.Freecam;
import com.qualityofcraft.Spectate;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class) // Camera
public abstract class CameraMixin {
    @Shadow protected abstract void setPos(double x, double y, double z);
    @Shadow protected abstract void setRotation(float yaw, float pitch);

    @ModifyVariable(method = "update", at = @At("HEAD"), argsOnly = true)
    private Entity qoc$follow(Entity entity) {
        return Spectate.follow(entity);
    }

    @ModifyExpressionValue(method = "update", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;getYaw(F)F"))
    private float qoc$yaw(float yaw) {
        return Spectate.yaw(yaw);
    }

    @ModifyExpressionValue(method = "update", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;getPitch(F)F"))
    private float qoc$pitch(float pitch) {
        return Spectate.pitch(pitch);
    }

    @Inject(method = "update", at = @At("TAIL"))
    private void qoc$freecam(CallbackInfo ci) {
        if (Freecam.active) {
            Freecam.move();
            setRotation(Freecam.yaw, Freecam.pitch);
            setPos(Freecam.x, Freecam.y, Freecam.z);
        }
    }
}
