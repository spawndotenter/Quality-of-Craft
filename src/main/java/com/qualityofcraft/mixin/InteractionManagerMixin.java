package com.qualityofcraft.mixin;

import com.qualityofcraft.AntiHunger;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Hitting and digging as usual while Anti-Hunger is on. */
@Mixin(ClientPlayerInteractionManager.class)
public abstract class InteractionManagerMixin {
    @Unique private boolean qoc$sprinting; // a sprinting hit can stop your sprint

    @Inject(method = "attackEntity", at = @At("HEAD"))
    private void qoc$beforeHit(PlayerEntity player, Entity target, CallbackInfo ci) {
        if (!AntiHunger.active || !(player instanceof ClientPlayerEntity you)) return;
        qoc$sprinting = you.isSprinting();
        AntiHunger.beforeHit(you);
    }

    @Inject(method = "attackEntity", at = @At("RETURN"))
    private void qoc$afterHit(PlayerEntity player, Entity target, CallbackInfo ci) {
        if (AntiHunger.active && player instanceof ClientPlayerEntity you) AntiHunger.afterHit(you, qoc$sprinting);
    }

    @Inject(method = "attackBlock", at = @At("HEAD"))
    private void qoc$beforeDig(BlockPos pos, Direction side, CallbackInfoReturnable<Boolean> cir) {
        ClientPlayerEntity you = MinecraftClient.getInstance().player;
        if (AntiHunger.active && you != null) AntiHunger.showGround(you);
    }

    @Inject(method = "attackBlock", at = @At("RETURN"))
    private void qoc$afterDig(BlockPos pos, Direction side, CallbackInfoReturnable<Boolean> cir) {
        ClientPlayerEntity you = MinecraftClient.getInstance().player;
        if (AntiHunger.active && you != null) AntiHunger.hideGround(you); // unless it's still being dug
    }
}
