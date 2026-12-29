package com.qualityofcraft.mixin;

import com.qualityofcraft.AutoStep;
import com.qualityofcraft.Esp;
import com.qualityofcraft.Freecam;
import com.qualityofcraft.Hitboxes;
import com.qualityofcraft.Jesus;
import com.qualityofcraft.LongJump;
import com.qualityofcraft.Spectate;
import com.qualityofcraft.Speed;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.MovementType;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class) // Entity
public abstract class EntityMixin {
    @Inject(method = "getStepHeight", at = @At("RETURN"), cancellable = true)
    private void qoc$step(CallbackInfoReturnable<Float> cir) {
        cir.setReturnValue(AutoStep.stepHeight((Entity) (Object) this, cir.getReturnValue()));
    }

    @ModifyVariable(method = "move", at = @At("HEAD"), argsOnly = true)
    private Vec3d qoc$speed(Vec3d value, MovementType type, Vec3d movement) {
        Entity self = (Entity) (Object) this;
        return Jesus.rise(self, type, LongJump.apply(self, type, Speed.apply(self, type, value)));
    }

    @Inject(method = "getTargetingMargin", at = @At("RETURN"), cancellable = true)
    private void qoc$hitbox(CallbackInfoReturnable<Float> cir) {
        cir.setReturnValue(Hitboxes.margin((Entity) (Object) this, cir.getReturnValue()));
    }

    /** ESP: the color of its outline. */
    @Inject(method = "getTeamColorValue", at = @At("HEAD"), cancellable = true)
    private void qoc$outlineColor(CallbackInfoReturnable<Integer> cir) {
        int color = Esp.color((Entity) (Object) this);
        if (color >= 0) cir.setReturnValue(color);
    }

    /** ESP works from any distance. */
    @Inject(method = "shouldRender(DDD)Z", at = @At("HEAD"), cancellable = true)
    private void qoc$farAway(double x, double y, double z, CallbackInfoReturnable<Boolean> cir) {
        if (Esp.shows((Entity) (Object) this)) cir.setReturnValue(true);
    }

    @Inject(method = "changeLookDirection", at = @At("HEAD"), cancellable = true)
    private void qoc$look(double dx, double dy, CallbackInfo ci) {
        if (Spectate.active && (Object) this == MinecraftClient.getInstance().player) {
            Spectate.look(dx, dy);
            ci.cancel();
        } else if (Freecam.active && (Object) this == Freecam.owner) {
            Freecam.look(dx, dy);
            ci.cancel();
        }
    }
}
