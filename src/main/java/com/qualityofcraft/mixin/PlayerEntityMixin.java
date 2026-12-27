package com.qualityofcraft.mixin;

import com.qualityofcraft.Critical;
import com.qualityofcraft.Jesus;
import com.qualityofcraft.Reach;
import com.qualityofcraft.SpeedMine;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Hooks for Critical, Speed Mine and Reach. */
@Mixin(PlayerEntity.class)
public abstract class PlayerEntityMixin {
    @Inject(method = "attack", at = @At("HEAD"))
    private void qoc$beginHit(Entity target, CallbackInfo ci) {
        Critical.begin((PlayerEntity) (Object) this);
    }

    @Inject(method = "attack", at = @At("RETURN"))
    private void qoc$endHit(Entity target, CallbackInfo ci) {
        Critical.end();
    }

    @Inject(method = "getAttackCooldownProgress", at = @At("HEAD"), cancellable = true)
    private void qoc$charged(float baseTime, CallbackInfoReturnable<Float> cir) {
        if (Critical.forced((PlayerEntity) (Object) this)) cir.setReturnValue(1.0f);
    }

    @Inject(method = "isCriticalHit", at = @At("HEAD"), cancellable = true)
    private void qoc$critical(Entity target, CallbackInfoReturnable<Boolean> cir) {
        if (Critical.forced((PlayerEntity) (Object) this)) cir.setReturnValue(true);
    }

    @Inject(method = "getBlockBreakingSpeed", at = @At("RETURN"), cancellable = true)
    private void qoc$mineSpeed(BlockState state, CallbackInfoReturnable<Float> cir) {
        cir.setReturnValue(SpeedMine.speed((PlayerEntity) (Object) this, cir.getReturnValue()));
    }

    @Inject(method = "getBlockInteractionRange", at = @At("RETURN"), cancellable = true)
    private void qoc$blockReach(CallbackInfoReturnable<Double> cir) {
        if (Reach.active && Jesus.isYou((Entity) (Object) this)) cir.setReturnValue(cir.getReturnValue() + Reach.blocks());
    }

    @Inject(method = "getEntityInteractionRange", at = @At("RETURN"), cancellable = true)
    private void qoc$entityReach(CallbackInfoReturnable<Double> cir) {
        if (Reach.active && Jesus.isYou((Entity) (Object) this)) cir.setReturnValue(cir.getReturnValue() + Reach.entities());
    }

    @ModifyVariable(method = "pierce", at = @At("HEAD"), argsOnly = true, require = 0)
    private float qoc$spear(float value, EquipmentSlot slot, Entity target, float damage,
            boolean dealDamage, boolean knockback, boolean dismount) {
        return Critical.spear((PlayerEntity) (Object) this, target, value, dealDamage);
    }
}
