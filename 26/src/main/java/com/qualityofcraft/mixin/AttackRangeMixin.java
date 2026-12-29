package com.qualityofcraft.mixin;

import com.qualityofcraft.Jesus;
import com.qualityofcraft.Reach;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.component.AttackRange;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Reach for weapons that set their own range, like spears. */
@Mixin(AttackRange.class)
public abstract class AttackRangeMixin {
    @Inject(method = "effectiveMaxRange", at = @At("RETURN"), cancellable = true)
    private void qoc$reach(Entity entity, CallbackInfoReturnable<Float> cir) {
        if (Reach.active && Jesus.isYou(entity)) cir.setReturnValue(cir.getReturnValue() + (float) Reach.entities());
    }
}
