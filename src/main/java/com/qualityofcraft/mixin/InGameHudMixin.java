package com.qualityofcraft.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.qualityofcraft.Spectate;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The hearts, armor bar and hotbar of the player you're spectating, in place of yours. */
@Mixin(InGameHud.class)
public abstract class InGameHudMixin {
    @Inject(method = "getCameraPlayer", at = @At("RETURN"), cancellable = true)
    private void qoc$theirs(CallbackInfoReturnable<PlayerEntity> cir) {
        if (Spectate.active) cir.setReturnValue(Spectate.shown());
    }

    /** Even if you're in creative yourself. */
    @ModifyExpressionValue(method = {"renderMainHud", "renderHeldItemTooltip"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/network/ClientPlayerInteractionManager;hasStatusBars()Z"))
    private boolean qoc$bars(boolean yours) {
        return yours || Spectate.active;
    }

    /** Servers don't tell anyone how much experience or hunger others have. */
    @ModifyExpressionValue(method = {"renderMainHud", "getCurrentBarType"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/network/ClientPlayerInteractionManager;hasExperienceBar()Z"))
    private boolean qoc$noExperience(boolean yours) {
        return yours && !Spectate.active;
    }

    /** So what they're wearing goes in hunger's place. */
    @Inject(method = "renderFood", at = @At("HEAD"), cancellable = true)
    private void qoc$worn(DrawContext ctx, PlayerEntity player, int top, int right, CallbackInfo ci) {
        if (!Spectate.active) return;
        ci.cancel();
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        for (int i = 0; i < slots.length; i++) {
            ItemStack worn = player.getEquippedStack(slots[i]);
            int x = right - 18 * (slots.length - i) + 1;
            ctx.drawItem(worn, x, top - 1);
            ctx.drawStackOverlay(MinecraftClient.getInstance().textRenderer, worn, x, top - 1);
        }
    }

    @ModifyExpressionValue(method = "tick()V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/player/PlayerInventory;getSelectedStack()Lnet/minecraft/item/ItemStack;"))
    private ItemStack qoc$heldName(ItemStack yours) {
        return Spectate.active ? Spectate.shown().getMainHandStack() : yours;
    }
}
