package com.qualityofcraft.mixin;

import com.qualityofcraft.AutoStep;
import com.qualityofcraft.JumpPower;
import com.qualityofcraft.LongJump;
import com.qualityofcraft.NoFallDamage;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Jumping, fall damage, and the step height that players use, which living things have their own of. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @Inject(method = "maxUpStep", at = @At("RETURN"), cancellable = true, require = 0)
    private void qoc$livingStep(CallbackInfoReturnable<Float> cir) {
        cir.setReturnValue(AutoStep.stepHeight((Entity) (Object) this, cir.getReturnValue()));
    }

    @Inject(method = "getJumpPower()F", at = @At("RETURN"), cancellable = true)
    private void qoc$jumpPower(CallbackInfoReturnable<Float> cir) {
        cir.setReturnValue(JumpPower.push((Entity) (Object) this, cir.getReturnValue()));
    }

    @Inject(method = "jumpFromGround", at = @At("HEAD"))
    private void qoc$jumped(CallbackInfo ci) {
        LongJump.jumped((Entity) (Object) this);
    }

    @Inject(method = "calculateFallDamage", at = @At("HEAD"), cancellable = true)
    private void qoc$fallDamage(CallbackInfoReturnable<Integer> cir) {
        if (NoFallDamage.blocks((Entity) (Object) this)) cir.setReturnValue(0);
    }
}
