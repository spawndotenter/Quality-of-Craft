package com.qualityofcraft.mixin.sodium;

import com.qualityofcraft.XRay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** LightMixin, for Sodium, which treats the inside of solid blocks as dark. */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.model.light.data.LightDataAccess")
public abstract class SodiumLightMixin {
    @Inject(method = "compute", at = @At("RETURN"), cancellable = true)
    private void qoc$bright(CallbackInfoReturnable<Integer> cir) {
        if (XRay.hiding()) cir.setReturnValue(cir.getReturnValue() | 0xFF); // block light and sky light, 4 bits each
    }
}
