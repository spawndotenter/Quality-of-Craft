package com.qualityofcraft.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.qualityofcraft.Freecam;
import com.qualityofcraft.Spectate;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class) // Camera
public abstract class CameraMixin {
    @Shadow protected abstract void setPosition(double x, double y, double z);
    @Shadow protected abstract void setRotation(float yaw, float pitch);

    /** Only what you see. To the game the camera is still yours, or it would stop telling the server where you are. */
    @ModifyExpressionValue(method = {"tick", "alignWithEntity"}, at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
            target = "Lnet/minecraft/client/Camera;entity:Lnet/minecraft/world/entity/Entity;"))
    private Entity qoc$follow(Entity entity) {
        return Spectate.follow(entity);
    }

    @ModifyExpressionValue(method = "alignWithEntity", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;getViewYRot(F)F"))
    private float qoc$yaw(float yaw) {
        return Spectate.yaw(yaw);
    }

    @ModifyExpressionValue(method = "alignWithEntity", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;getViewXRot(F)F"))
    private float qoc$pitch(float pitch) {
        return Spectate.pitch(pitch);
    }

    @Inject(method = "alignWithEntity", at = @At("TAIL"))
    private void qoc$freecam(CallbackInfo ci) {
        if (Freecam.active) {
            Freecam.move();
            setRotation(Freecam.yaw, Freecam.pitch);
            setPosition(Freecam.x, Freecam.y, Freecam.z);
        }
    }
}
