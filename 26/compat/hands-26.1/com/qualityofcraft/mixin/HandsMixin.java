package com.qualityofcraft.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.qualityofcraft.Spectate;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.ItemStack;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** The hands of the player you're spectating, with what they hold and how they swing and use it, in place of yours. */
@Mixin(ItemInHandRenderer.class)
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

    @ModifyExpressionValue(method = {"evaluateWhichHandsToRender", "selectionUsingItemWhileHoldingBowLike"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;getOffhandItem()Lnet/minecraft/world/item/ItemStack;"))
    private static ItemStack qoc$offHandKind(ItemStack yours) {
        return Spectate.active ? Spectate.shown().getOffhandItem() : yours;
    }

    @ModifyExpressionValue(method = "evaluateWhichHandsToRender", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;isUsingItem()Z"))
    private static boolean qoc$usingKind(boolean yours) {
        return Spectate.active ? Spectate.shown().isUsingItem() : yours;
    }

    @ModifyExpressionValue(method = "selectionUsingItemWhileHoldingBowLike", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;getUseItem()Lnet/minecraft/world/item/ItemStack;"))
    private static ItemStack qoc$activeItem(ItemStack yours) {
        return Spectate.active ? Spectate.shown().getUseItem() : yours;
    }

    @ModifyExpressionValue(method = "selectionUsingItemWhileHoldingBowLike", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;getUsedItemHand()Lnet/minecraft/world/InteractionHand;"))
    private static InteractionHand qoc$activeHand(InteractionHand yours) {
        return Spectate.active ? Spectate.shown().getUsedItemHand() : yours;
    }

    @ModifyExpressionValue(method = Names.HANDS, at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
            target = "Lnet/minecraft/client/player/LocalPlayer;swingingArm:Lnet/minecraft/world/InteractionHand;"))
    private InteractionHand qoc$swingingHand(InteractionHand yours) {
        return Spectate.active ? Spectate.shown().swingingArm : yours;
    }

    @WrapOperation(method = Names.HANDS, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;getAttackAnim(F)F"))
    private float qoc$swing(LocalPlayer you, float partialTick, Operation<Float> usual) {
        return Spectate.active ? Spectate.shown().getAttackAnim(partialTick) : usual.call(you, partialTick);
    }

    @WrapOperation(method = Names.HANDS, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;getXRot(F)F"))
    private float qoc$pitch(LocalPlayer you, float partialTick, Operation<Float> usual) {
        return Spectate.active ? Spectate.shown().getXRot(partialTick) : usual.call(you, partialTick);
    }

    @ModifyVariable(method = Names.HAND, at = @At("HEAD"), argsOnly = true)
    private AbstractClientPlayer qoc$holder(AbstractClientPlayer you) {
        return Spectate.active ? Spectate.shown() : you;
    }

    @ModifyArg(method = {"renderMapHand", "renderPlayerArm"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/EntityRenderDispatcher;getPlayerRenderer(Lnet/minecraft/client/player/AbstractClientPlayer;)Lnet/minecraft/client/renderer/entity/player/AvatarRenderer;"))
    private AbstractClientPlayer qoc$arm(AbstractClientPlayer you) {
        return Spectate.active ? Spectate.shown() : you;
    }

    @ModifyExpressionValue(method = "renderMapHand", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;getSkin()Lnet/minecraft/world/entity/player/PlayerSkin;"))
    private PlayerSkin qoc$mapSkin(PlayerSkin yours) {
        return Spectate.active ? Spectate.shown().getSkin() : yours;
    }

    @WrapOperation(method = "renderMapHand", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;isModelPartShown(Lnet/minecraft/world/entity/player/PlayerModelPart;)Z"))
    private boolean qoc$mapSkinSleeve(LocalPlayer you, PlayerModelPart part, Operation<Boolean> usual) {
        return Spectate.active ? Spectate.shown().isModelPartShown(part) : usual.call(you, part);
    }

    @ModifyExpressionValue(method = "renderPlayerArm", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/AbstractClientPlayer;getSkin()Lnet/minecraft/world/entity/player/PlayerSkin;"))
    private PlayerSkin qoc$skin(PlayerSkin yours) {
        return Spectate.active ? Spectate.shown().getSkin() : yours;
    }

    @WrapOperation(method = "renderPlayerArm", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/AbstractClientPlayer;isModelPartShown(Lnet/minecraft/world/entity/player/PlayerModelPart;)Z"))
    private boolean qoc$skinSleeve(AbstractClientPlayer you, PlayerModelPart part, Operation<Boolean> usual) {
        return Spectate.active ? Spectate.shown().isModelPartShown(part) : usual.call(you, part);
    }
}
