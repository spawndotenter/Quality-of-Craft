package com.qualityofcraft.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.qualityofcraft.AntiHunger;
import com.qualityofcraft.Hitboxes;
import com.qualityofcraft.Nudge;
import com.qualityofcraft.ToggleSneak;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Toggle Sneak, a Nudge to the once-a-tick position packet, what Anti-Hunger tells the server, and a wider look for big Hitboxes. */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin {
    /** The game always sends your position once this reaches 20. */
    @Shadow private int positionReminder;

    @Inject(method = "aiStep", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lnet/minecraft/client/player/ClientInput;tick()V"))
    private void qoc$sneak(CallbackInfo ci) {
        ToggleSneak.apply((LocalPlayer) (Object) this);
    }

    @ModifyExpressionValue(method = "aiStep", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Input;shift()Z"))
    private boolean qoc$goDown(boolean sneaking) {
        return ToggleSneak.goesDown((LocalPlayer) (Object) this, sneaking);
    }

    @Inject(method = "sendPosition", at = @At("HEAD"))
    private void qoc$beforeMove(CallbackInfo ci) {
        AntiHunger.beforeMove((LocalPlayer) (Object) this);
    }

    @Redirect(method = "sendPosition", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;onGround()Z"))
    private boolean qoc$ground(LocalPlayer player) {
        return AntiHunger.reportedGround();
    }

    @Redirect(method = "sendIsSprintingIfNeeded", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;isSprinting()Z"))
    private boolean qoc$sprinting(LocalPlayer player) {
        return player.isSprinting() && !AntiHunger.hidesSprint(player);
    }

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
