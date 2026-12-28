package com.qualityofcraft.mixin;

import com.qualityofcraft.Spectate;
import net.minecraft.client.Keyboard;
import net.minecraft.client.input.KeyInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Esc and Ctrl leave Spectate, instead of what they usually do. */
@Mixin(Keyboard.class)
public abstract class KeyboardMixin {
    @Inject(method = "onKey", at = @At("HEAD"), cancellable = true)
    private void qoc$leave(long window, int action, KeyInput input, CallbackInfo ci) {
        if (action == 1 && Spectate.leaves(input.key())) ci.cancel(); // 1 = pressed
    }
}
