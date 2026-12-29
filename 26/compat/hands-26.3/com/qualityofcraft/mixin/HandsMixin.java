package com.qualityofcraft.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.qualityofcraft.Spectate;
import net.minecraft.client.player.FirstPersonHandsAndItems;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** What the player you're spectating holds and how they swing and use it, in place of yours. HandOwnerMixin does the rest. */
@Mixin(FirstPersonHandsAndItems.class)
public abstract class HandsMixin {
    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;getMainHandItem()Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack qoc$mainHand(ItemStack yours) {
        return Spectate.active ? Spectate.shown().getMainHandItem() : yours;
    }

    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;getOffhandItem()Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack qoc$offHand(ItemStack yours) {
        return Spectate.active ? Spectate.shown().getOffhandItem() : yours;
    }

    @ModifyExpressionValue(method = "evaluateWhichHandsToRender", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;getMainHandItem()Lnet/minecraft/world/item/ItemStack;"))
    private static ItemStack qoc$mainHandKind(ItemStack yours) {
        return Spectate.active ? Spectate.shown().getMainHandItem() : yours;
    }

    @ModifyExpressionValue(method = "evaluateWhichHandsToRender", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;getOffhandItem()Lnet/minecraft/world/item/ItemStack;"))
    private static ItemStack qoc$offHandKind(ItemStack yours) {
        return Spectate.active ? Spectate.shown().getOffhandItem() : yours;
    }

    @ModifyExpressionValue(method = "evaluateWhichHandsToRender", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;isUsingItem()Z"))
    private static boolean qoc$usingKind(boolean yours) {
        return Spectate.active ? Spectate.shown().isUsingItem() : yours;
    }

    @ModifyExpressionValue(method = "evaluateWhichHandsToRender", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;getUseItem()Lnet/minecraft/world/item/ItemStack;"))
    private static ItemStack qoc$activeItem(ItemStack yours) {
        return Spectate.active ? Spectate.shown().getUseItem() : yours;
    }

    @ModifyExpressionValue(method = "evaluateWhichHandsToRender", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;getUsedItemHand()Lnet/minecraft/world/InteractionHand;"))
    private static InteractionHand qoc$activeHand(InteractionHand yours) {
        return Spectate.active ? Spectate.shown().getUsedItemHand() : yours;
    }

    @ModifyExpressionValue(method = "extractRenderState", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;getCurrentSwing()Lnet/minecraft/world/entity/LivingEntity$SwingDescription;"))
    private LivingEntity.SwingDescription qoc$swing(LivingEntity.SwingDescription yours) {
        return Spectate.active ? Spectate.shown().getCurrentSwing() : yours;
    }

    @ModifyExpressionValue(method = "extractRenderState", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;isScoping()Z"))
    private boolean qoc$scoping(boolean yours) {
        return Spectate.active ? Spectate.shown().isScoping() : yours;
    }

    @ModifyExpressionValue(method = "extractRenderState", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;getUseItemRemainingTicks()I"))
    private int qoc$useTicks(int yours) {
        return Spectate.active ? Spectate.shown().getUseItemRemainingTicks() : yours;
    }

    @ModifyExpressionValue(method = "extractRenderState", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;getMainArm()Lnet/minecraft/world/entity/HumanoidArm;"))
    private HumanoidArm qoc$mainArm(HumanoidArm yours) {
        return Spectate.active ? Spectate.shown().getMainArm() : yours;
    }
}
