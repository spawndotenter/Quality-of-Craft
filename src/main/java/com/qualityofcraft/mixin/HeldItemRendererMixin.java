package com.qualityofcraft.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.qualityofcraft.Spectate;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.entity.player.PlayerModelPart;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** The hands of the player you're spectating, with what they hold and how they swing and use it, in place of yours. */
@Mixin(HeldItemRenderer.class)
public abstract class HeldItemRendererMixin {
    private static final String RENDER = "renderItem(FLnet/minecraft/client/util/math/MatrixStack;"
            + "Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;Lnet/minecraft/client/network/ClientPlayerEntity;I)V";
    @ModifyExpressionValue(method = "updateHeldItems", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/network/ClientPlayerEntity;getMainHandStack()Lnet/minecraft/item/ItemStack;"))
    private ItemStack qoc$mainHand(ItemStack yours) {
        return Spectate.active ? Spectate.shown().getMainHandStack() : yours;
    }

    @ModifyExpressionValue(method = "updateHeldItems", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/network/ClientPlayerEntity;getOffHandStack()Lnet/minecraft/item/ItemStack;"))
    private ItemStack qoc$offHand(ItemStack yours) {
        return Spectate.active ? Spectate.shown().getOffHandStack() : yours;
    }

    @ModifyExpressionValue(method = "getHandRenderType", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/network/ClientPlayerEntity;getMainHandStack()Lnet/minecraft/item/ItemStack;"))
    private static ItemStack qoc$mainHandKind(ItemStack yours) {
        return Spectate.active ? Spectate.shown().getMainHandStack() : yours;
    }

    @ModifyExpressionValue(method = {"getHandRenderType", "getUsingItemHandRenderType"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/network/ClientPlayerEntity;getOffHandStack()Lnet/minecraft/item/ItemStack;"))
    private static ItemStack qoc$offHandKind(ItemStack yours) {
        return Spectate.active ? Spectate.shown().getOffHandStack() : yours;
    }

    @ModifyExpressionValue(method = "getHandRenderType", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/network/ClientPlayerEntity;isUsingItem()Z"))
    private static boolean qoc$usingKind(boolean yours) {
        return Spectate.active ? Spectate.shown().isUsingItem() : yours;
    }

    @ModifyExpressionValue(method = "getUsingItemHandRenderType", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/network/ClientPlayerEntity;getActiveItem()Lnet/minecraft/item/ItemStack;"))
    private static ItemStack qoc$activeItem(ItemStack yours) {
        return Spectate.active ? Spectate.shown().getActiveItem() : yours;
    }

    @ModifyExpressionValue(method = "getUsingItemHandRenderType", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/network/ClientPlayerEntity;getActiveHand()Lnet/minecraft/util/Hand;"))
    private static Hand qoc$activeHand(Hand yours) {
        return Spectate.active ? Spectate.shown().getActiveHand() : yours;
    }

    @ModifyExpressionValue(method = RENDER, at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
            target = "Lnet/minecraft/client/network/ClientPlayerEntity;preferredHand:Lnet/minecraft/util/Hand;"))
    private Hand qoc$swingingHand(Hand yours) {
        return Spectate.active ? Spectate.shown().preferredHand : yours;
    }

    @WrapOperation(method = RENDER, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/network/ClientPlayerEntity;getHandSwingProgress(F)F"))
    private float qoc$swing(ClientPlayerEntity you, float tickProgress, Operation<Float> usual) {
        return Spectate.active ? Spectate.shown().getHandSwingProgress(tickProgress) : usual.call(you, tickProgress);
    }

    @WrapOperation(method = RENDER, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/network/ClientPlayerEntity;getLerpedPitch(F)F"))
    private float qoc$pitch(ClientPlayerEntity you, float tickProgress, Operation<Float> usual) {
        return Spectate.active ? Spectate.shown().getLerpedPitch(tickProgress) : usual.call(you, tickProgress);
    }

    @ModifyVariable(method = "renderFirstPersonItem", at = @At("HEAD"), argsOnly = true)
    private AbstractClientPlayerEntity qoc$holder(AbstractClientPlayerEntity you) {
        return Spectate.active ? Spectate.shown() : you;
    }

    @ModifyArg(method = {"renderArm", "renderArmHoldingItem"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/render/entity/EntityRenderManager;getPlayerRenderer(Lnet/minecraft/client/network/AbstractClientPlayerEntity;)Lnet/minecraft/client/render/entity/PlayerEntityRenderer;"))
    private AbstractClientPlayerEntity qoc$arm(AbstractClientPlayerEntity you) {
        return Spectate.active ? Spectate.shown() : you;
    }

    @ModifyExpressionValue(method = "renderArm", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/network/ClientPlayerEntity;getSkin()Lnet/minecraft/entity/player/SkinTextures;"))
    private SkinTextures qoc$mapSkin(SkinTextures yours) {
        return Spectate.active ? Spectate.shown().getSkin() : yours;
    }

    @WrapOperation(method = "renderArm", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/network/ClientPlayerEntity;isModelPartVisible(Lnet/minecraft/entity/player/PlayerModelPart;)Z"))
    private boolean qoc$mapSkinSleeve(ClientPlayerEntity you, PlayerModelPart part, Operation<Boolean> usual) {
        return Spectate.active ? Spectate.shown().isModelPartVisible(part) : usual.call(you, part);
    }

    @ModifyExpressionValue(method = "renderArmHoldingItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/network/AbstractClientPlayerEntity;getSkin()Lnet/minecraft/entity/player/SkinTextures;"))
    private SkinTextures qoc$skin(SkinTextures yours) {
        return Spectate.active ? Spectate.shown().getSkin() : yours;
    }

    @WrapOperation(method = "renderArmHoldingItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/network/AbstractClientPlayerEntity;isModelPartVisible(Lnet/minecraft/entity/player/PlayerModelPart;)Z"))
    private boolean qoc$skinSleeve(AbstractClientPlayerEntity you, PlayerModelPart part, Operation<Boolean> usual) {
        return Spectate.active ? Spectate.shown().isModelPartVisible(part) : usual.call(you, part);
    }
}
