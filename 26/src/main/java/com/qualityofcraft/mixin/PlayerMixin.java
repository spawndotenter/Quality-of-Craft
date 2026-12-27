package com.qualityofcraft.mixin;

import com.qualityofcraft.Critical;
import com.qualityofcraft.Jesus;
import com.qualityofcraft.Reach;
import com.qualityofcraft.SpeedMine;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Hooks for Critical, Speed Mine and Reach. */
@Mixin(Player.class)
public abstract class PlayerMixin {
    @Inject(method = "attack", at = @At("HEAD"))
    private void qoc$beginHit(Entity target, CallbackInfo ci) {
        Critical.begin((Player) (Object) this);
    }

    @Inject(method = "attack", at = @At("RETURN"))
    private void qoc$endHit(Entity target, CallbackInfo ci) {
        Critical.end();
    }

    @Inject(method = "getAttackStrengthScale", at = @At("HEAD"), cancellable = true)
    private void qoc$charged(float baseTime, CallbackInfoReturnable<Float> cir) {
        if (Critical.forced((Player) (Object) this)) cir.setReturnValue(1.0f);
    }

    @Inject(method = "canCriticalAttack", at = @At("HEAD"), cancellable = true)
    private void qoc$critical(Entity target, CallbackInfoReturnable<Boolean> cir) {
        if (Critical.forced((Player) (Object) this)) cir.setReturnValue(true);
    }

    @Inject(method = "getDestroySpeed", at = @At("RETURN"), cancellable = true)
    private void qoc$mineSpeed(BlockState state, CallbackInfoReturnable<Float> cir) {
        cir.setReturnValue(SpeedMine.speed((Player) (Object) this, cir.getReturnValue()));
    }

    @Inject(method = "blockInteractionRange", at = @At("RETURN"), cancellable = true)
    private void qoc$blockReach(CallbackInfoReturnable<Double> cir) {
        if (Reach.active && Jesus.isYou((Entity) (Object) this)) cir.setReturnValue(cir.getReturnValue() + Reach.blocks());
    }

    @Inject(method = "entityInteractionRange", at = @At("RETURN"), cancellable = true)
    private void qoc$entityReach(CallbackInfoReturnable<Double> cir) {
        if (Reach.active && Jesus.isYou((Entity) (Object) this)) cir.setReturnValue(cir.getReturnValue() + Reach.entities());
    }

    @ModifyVariable(method = "stabAttack", at = @At("HEAD"), argsOnly = true, require = 0)
    private float qoc$spear(float value, EquipmentSlot slot, Entity target, float damage,
            boolean dealDamage, boolean knockback, boolean dismount) {
        return Critical.spear((Player) (Object) this, target, value, dealDamage);
    }
}
