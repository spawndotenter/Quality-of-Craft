package com.qualityofcraft.mixin;

import com.qualityofcraft.AutoSwing;
import com.qualityofcraft.Critical;
import com.qualityofcraft.Esp;
import com.qualityofcraft.PacketMine;
import com.qualityofcraft.Spectate;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** No attacking, mining or using while the camera is away from you. Also swings for Auto Swing and crits for Critical. */
@Mixin(MinecraftClient.class)
public abstract class MinecraftClientMixin {
    @Shadow protected abstract boolean doAttack();

    @Inject(method = "handleInputEvents", at = @At("HEAD"))
    private void qoc$spectateKeys(CallbackInfo ci) {
        Spectate.beforeKeys((MinecraftClient) (Object) this);
    }

    @Inject(method = "hasOutline", at = @At("HEAD"), cancellable = true)
    private void qoc$outline(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (Esp.shows(entity)) cir.setReturnValue(true);
    }

    /** Uses the game's own attack, exactly as if you had clicked. */
    @Inject(method = "handleInputEvents", at = @At("TAIL"))
    private void qoc$autoSwing(CallbackInfo ci) {
        if (AutoSwing.shouldSwing((MinecraftClient) (Object) this)) doAttack();
    }

    @Inject(method = "doAttack", at = @At("HEAD"))
    private void qoc$beforeAttack(CallbackInfoReturnable<Boolean> cir) {
        Critical.beforeAttack((MinecraftClient) (Object) this);
    }

    @Inject(method = "doAttack", at = @At("RETURN"))
    private void qoc$afterAttack(CallbackInfoReturnable<Boolean> cir) {
        Critical.afterAttack((MinecraftClient) (Object) this);
    }

    @Inject(method = "doAttack", at = @At("HEAD"), cancellable = true)
    private void qoc$attack(CallbackInfoReturnable<Boolean> cir) {
        if (Spectate.away()) {
            Spectate.click((MinecraftClient) (Object) this);
            cir.setReturnValue(false);
        } else if (PacketMine.onAttack((MinecraftClient) (Object) this)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "doItemUse", at = @At("HEAD"), cancellable = true)
    private void qoc$use(CallbackInfo ci) {
        if (!Spectate.away()) return;
        Spectate.click((MinecraftClient) (Object) this);
        ci.cancel();
    }

    @Inject(method = "handleBlockBreaking", at = @At("HEAD"), cancellable = true)
    private void qoc$mine(CallbackInfo ci) {
        // Packet Mine handles holding the button itself
        if (Spectate.away() || PacketMine.active) ci.cancel();
    }
}
