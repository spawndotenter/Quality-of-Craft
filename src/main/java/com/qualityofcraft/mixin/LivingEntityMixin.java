package com.qualityofcraft.mixin;

import com.qualityofcraft.AutoStep;
import com.qualityofcraft.AutoTotem;
import com.qualityofcraft.NoFallDamage;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Living things have their own step height, which is the one players use. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @Inject(method = "getStepHeight", at = @At("RETURN"), cancellable = true, require = 0)
    private void qoc$livingStep(CallbackInfoReturnable<Float> cir) {
        cir.setReturnValue(AutoStep.stepHeight((Entity) (Object) this, cir.getReturnValue()));
    }

    @Inject(method = "computeFallDamage", at = @At("HEAD"), cancellable = true)
    private void qoc$fallDamage(CallbackInfoReturnable<Integer> cir) {
        if (NoFallDamage.blocks((Entity) (Object) this)) cir.setReturnValue(0);
    }

    @Inject(method = "tryUseDeathProtector", at = @At("HEAD"))
    private void qoc$totemOut(DamageSource source, CallbackInfoReturnable<Boolean> cir) {
        AutoTotem.beforeDeath((LivingEntity) (Object) this, source);
    }

    @Inject(method = "tryUseDeathProtector", at = @At("RETURN"))
    private void qoc$totemBack(DamageSource source, CallbackInfoReturnable<Boolean> cir) {
        AutoTotem.afterDeath((LivingEntity) (Object) this);
    }
}
