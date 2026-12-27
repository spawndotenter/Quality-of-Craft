package com.qualityofcraft.mixin;

import com.qualityofcraft.Freecam;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class) // Camera
public abstract class CameraMixin {
    @Shadow protected abstract void setPosition(double x, double y, double z);
    @Shadow protected abstract void setRotation(float yaw, float pitch);

    @Inject(method = "alignWithEntity", at = @At("TAIL"))
    private void qoc$freecam(CallbackInfo ci) {
        if (Freecam.active) {
            Freecam.move();
            setRotation(Freecam.yaw, Freecam.pitch);
            setPosition(Freecam.x, Freecam.y, Freecam.z);
        }
    }
}
