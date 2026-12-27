package com.qualityofcraft.mixin;

import com.qualityofcraft.Nudge;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Applies a Nudge to the once-a-tick position packet. */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin {
    /** The game always sends your position once this reaches 20. */
    @Shadow private int positionReminder;

    @Inject(method = "sendPosition", at = @At("HEAD"))
    private void qoc$beforeSend(CallbackInfo ci) {
        if (Nudge.begin()) positionReminder = 20;
    }

    @Inject(method = "sendPosition", at = @At("RETURN"))
    private void qoc$afterSend(CallbackInfo ci) {
        if (!Nudge.active()) return;
        Nudge.end();
        positionReminder = 20; // report the real position next tick
    }
}
