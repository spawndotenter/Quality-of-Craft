package com.qualityofcraft.mixin;

import com.qualityofcraft.Hitboxes;
import com.qualityofcraft.Nudge;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Applies a Nudge to the once-a-tick position packet, and looks wider for big Hitboxes. */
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

    /** The game only looks for targets close to your line of sight. Big Hitboxes need a wider look. */
    @Redirect(method = "pick(Lnet/minecraft/world/entity/Entity;DDF)Lnet/minecraft/world/phys/HitResult;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/AABB;inflate(DDD)Lnet/minecraft/world/phys/AABB;"))
    private static AABB qoc$search(AABB box, double x, double y, double z) {
        double more = Hitboxes.largestMargin();
        return box.inflate(x + more, y + more, z + more);
    }
}
