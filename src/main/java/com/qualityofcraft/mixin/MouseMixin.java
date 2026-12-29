package com.qualityofcraft.mixin;

import com.qualityofcraft.AimAssist;
import net.minecraft.client.Mouse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Aim Assist turns you right after your mouse did, every frame. */
@Mixin(Mouse.class)
public abstract class MouseMixin {
    @Inject(method = "tick", at = @At("RETURN"))
    private void qoc$assist(CallbackInfo ci) {
        AimAssist.frame();
    }
}
