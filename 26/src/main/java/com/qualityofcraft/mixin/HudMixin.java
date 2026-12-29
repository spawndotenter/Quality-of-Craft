package com.qualityofcraft.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.qualityofcraft.Freecam;
import com.qualityofcraft.Spectate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The hearts, armor bar and hotbar of the player you're spectating, in place of yours. And a crosshair for Freecam. */
@Mixin(targets = Names.HUD)
public abstract class HudMixin {
    @Unique private static final int WORN_UP = 12; // clear of the locator bar below, and the arrows on top of it

    @Inject(method = "getCameraPlayer", at = @At("RETURN"), cancellable = true)
    private void qoc$theirs(CallbackInfoReturnable<Player> cir) {
        if (Spectate.active) cir.setReturnValue(Spectate.shown());
    }

    /** To aim at the player you want to spectate. The game thinks you're in third person, which has none. */
    @ModifyExpressionValue(method = "extractCrosshair", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/CameraType;isFirstPerson()Z"))
    private boolean qoc$crosshair(boolean firstPerson) {
        return firstPerson || Freecam.active;
    }

    /** Even if you're in creative yourself. */
    @ModifyExpressionValue(method = {"extractHotbarAndDecorations", "extractSelectedItemName"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;canHurtPlayer()Z"))
    private boolean qoc$bars(boolean yours) {
        return yours || Spectate.active;
    }

    /** Servers don't tell anyone how much experience or hunger others have. */
    @ModifyExpressionValue(method = {"extractHotbarAndDecorations", "nextContextualInfoState"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;hasExperience()Z"))
    private boolean qoc$noExperience(boolean yours) {
        return yours && !Spectate.active;
    }

    /** So what they're wearing goes in hunger's place. */
    @Inject(method = "extractFood", at = @At("HEAD"), cancellable = true)
    private void qoc$worn(GuiGraphicsExtractor ctx, Player player, int top, int right, CallbackInfo ci) {
        if (!Spectate.active) return;
        ci.cancel();
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        for (int i = 0; i < slots.length; i++) {
            ItemStack worn = player.getItemBySlot(slots[i]);
            int x = right - 18 * (slots.length - i) + 1;
            ctx.item(worn, x, top - WORN_UP);
            ctx.itemDecorations(Minecraft.getInstance().font, worn, x, top - WORN_UP);
        }
    }

    /** The bubbles go above that. */
    @ModifyVariable(method = "extractAirBubbles", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private int qoc$airUp(int top) {
        return Spectate.active ? top - WORN_UP : top;
    }

    @ModifyExpressionValue(method = "tick()V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Inventory;getSelectedItem()Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack qoc$heldName(ItemStack yours) {
        return Spectate.active ? Spectate.shown().getMainHandItem() : yours;
    }
}
