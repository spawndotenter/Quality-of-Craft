package com.qualityofcraft.mixin;

import com.qualityofcraft.AutoSwing;
import com.qualityofcraft.Critical;
import com.qualityofcraft.Esp;
import com.qualityofcraft.KillAura;
import com.qualityofcraft.PacketMine;
import com.qualityofcraft.Spectate;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** No attacking, mining or using while the camera is away from you. Also swings for Auto Swing and crits for Critical. */
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Shadow protected abstract boolean startAttack();

    @Inject(method = "handleKeybinds", at = @At("HEAD"))
    private void qoc$spectateKeys(CallbackInfo ci) {
        Spectate.beforeKeys((Minecraft) (Object) this);
    }

    /** A Critical hit that had to wait for its hop. */
    @Inject(method = "handleKeybinds", at = @At("HEAD"))
    private void qoc$heldBackHit(CallbackInfo ci) {
        if (!Critical.ready((Minecraft) (Object) this)) return;
        try {
            if (Critical.isAura()) KillAura.strike((Minecraft) (Object) this);
            else startAttack();
        } finally {
            Critical.landed();
        }
    }

    @Inject(method = "shouldEntityAppearGlowing", at = @At("HEAD"), cancellable = true)
    private void qoc$outline(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (Esp.shows(entity)) cir.setReturnValue(true);
    }

    /** Uses the game's own attack, exactly as if you had clicked. */
    @Inject(method = "handleKeybinds", at = @At("TAIL"))
    private void qoc$autoSwing(CallbackInfo ci) {
        if (AutoSwing.shouldSwing((Minecraft) (Object) this)) startAttack();
    }

    @Inject(method = "startAttack", at = @At("HEAD"))
    private void qoc$beforeAttack(CallbackInfoReturnable<Boolean> cir) {
        Critical.beforeAttack((Minecraft) (Object) this);
    }

    @Inject(method = "startAttack", at = @At("RETURN"))
    private void qoc$afterAttack(CallbackInfoReturnable<Boolean> cir) {
        Critical.afterAttack((Minecraft) (Object) this);
    }

    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void qoc$attack(CallbackInfoReturnable<Boolean> cir) {
        if (Spectate.away()) {
            Spectate.click((Minecraft) (Object) this);
            cir.setReturnValue(false);
        } else if (PacketMine.onAttack((Minecraft) (Object) this)) {
            cir.setReturnValue(true);
        } else if (Critical.holdBack((Minecraft) (Object) this)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void qoc$use(CallbackInfo ci) {
        if (!Spectate.away()) return;
        Spectate.click((Minecraft) (Object) this);
        ci.cancel();
    }

    @Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
    private void qoc$mine(CallbackInfo ci) {
        // Packet Mine handles holding the button itself
        if (Spectate.away() || PacketMine.active) ci.cancel();
    }
}
