package com.qualityofcraft.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import com.qualityofcraft.Spectate;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Esc and Ctrl leave Spectate, instead of what they usually do. */
@Mixin(KeyboardHandler.class)
public abstract class KeyboardMixin {
    @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
    private void qoc$leave(long window, int action, KeyEvent event, CallbackInfo ci) {
        if (action == InputConstants.PRESS && Spectate.leaves(event.key())) ci.cancel();
    }
}
