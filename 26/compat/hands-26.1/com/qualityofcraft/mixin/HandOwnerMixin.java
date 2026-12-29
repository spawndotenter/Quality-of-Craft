package com.qualityofcraft.mixin;

import com.qualityofcraft.Spectate;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Lights the hand you see while spectating like the player it belongs to. */
@Mixin(GameRenderer.class)
public abstract class HandOwnerMixin {
    @ModifyArg(method = "renderItemInHand", index = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/EntityRenderDispatcher;getPackedLightCoords(Lnet/minecraft/world/entity/Entity;F)I"))
    private Entity qoc$light(Entity you) {
        return Spectate.active ? Spectate.shown() : you;
    }
}
