package com.qualityofcraft.mixin;

import com.qualityofcraft.Overlay;
import net.minecraft.client.renderer.extract.LevelExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A place to draw Overlay's highlights, just before the game gathers up everything of the kind. */
@Mixin(LevelExtractor.class)
public abstract class OverlayMixin {
    @Inject(method = "extractGizmos", at = @At("HEAD"))
    private void qoc$overlay(CallbackInfo ci) {
        Overlay.draw(((LevelExtractor) (Object) this)::collectPerFrameMainThreadGizmos);
    }
}
