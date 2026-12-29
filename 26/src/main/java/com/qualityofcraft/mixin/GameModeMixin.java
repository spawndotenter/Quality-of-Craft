package com.qualityofcraft.mixin;

import com.qualityofcraft.AntiHunger;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Hitting and digging as usual while Anti-Hunger is on. */
@Mixin(MultiPlayerGameMode.class)
public abstract class GameModeMixin {
    @Unique private boolean qoc$sprinting; // a sprinting hit can stop your sprint

    @Inject(method = "attack", at = @At("HEAD"))
    private void qoc$beforeHit(Player player, Entity target, CallbackInfo ci) {
        if (!AntiHunger.active || !(player instanceof LocalPlayer you)) return;
        qoc$sprinting = you.isSprinting();
        AntiHunger.beforeHit(you);
    }

    @Inject(method = "attack", at = @At("RETURN"))
    private void qoc$afterHit(Player player, Entity target, CallbackInfo ci) {
        if (AntiHunger.active && player instanceof LocalPlayer you) AntiHunger.afterHit(you, qoc$sprinting);
    }

    @Inject(method = "startDestroyBlock", at = @At("HEAD"))
    private void qoc$beforeDig(BlockPos pos, Direction side, CallbackInfoReturnable<Boolean> cir) {
        LocalPlayer you = Minecraft.getInstance().player;
        if (AntiHunger.active && you != null) AntiHunger.showGround(you);
    }

    @Inject(method = "startDestroyBlock", at = @At("RETURN"))
    private void qoc$afterDig(BlockPos pos, Direction side, CallbackInfoReturnable<Boolean> cir) {
        LocalPlayer you = Minecraft.getInstance().player;
        if (AntiHunger.active && you != null) AntiHunger.hideGround(you); // unless it's still being dug
    }
}
