package com.qualityofcraft.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.qualityofcraft.AntiHunger;
import com.qualityofcraft.Hitboxes;
import com.qualityofcraft.ToggleSneak;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.util.math.Box;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Toggle Sneak, what Anti-Hunger tells the server, and a wider look for big Hitboxes. */
@Mixin(ClientPlayerEntity.class)
public abstract class ClientPlayerEntityMixin {
    @Inject(method = "tickMovement", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lnet/minecraft/client/input/Input;tick()V"))
    private void qoc$sneak(CallbackInfo ci) {
        ToggleSneak.apply((ClientPlayerEntity) (Object) this);
    }

    @ModifyExpressionValue(method = "tickMovement", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/util/PlayerInput;sneak()Z"))
    private boolean qoc$goDown(boolean sneaking) {
        return ToggleSneak.goesDown((ClientPlayerEntity) (Object) this, sneaking);
    }

    @Inject(method = "sendMovementPackets", at = @At("HEAD"))
    private void qoc$beforeMove(CallbackInfo ci) {
        AntiHunger.beforeMove((ClientPlayerEntity) (Object) this);
    }

    @Redirect(method = "sendMovementPackets", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/network/ClientPlayerEntity;isOnGround()Z"))
    private boolean qoc$ground(ClientPlayerEntity player) {
        return AntiHunger.reportedGround();
    }

    @Redirect(method = "sendSprintingPacket", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/network/ClientPlayerEntity;isSprinting()Z"))
    private boolean qoc$sprinting(ClientPlayerEntity player) {
        return player.isSprinting() && !AntiHunger.hidesSprint(player);
    }

    /** The game only looks for targets close to your line of sight. Big Hitboxes need a wider look. */
    @Redirect(method = "getCrosshairTarget(Lnet/minecraft/entity/Entity;DDF)Lnet/minecraft/util/hit/HitResult;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/util/math/Box;expand(DDD)Lnet/minecraft/util/math/Box;"))
    private static Box qoc$search(Box box, double x, double y, double z) {
        double more = Hitboxes.largestMargin();
        return box.expand(x + more, y + more, z + more);
    }
}
