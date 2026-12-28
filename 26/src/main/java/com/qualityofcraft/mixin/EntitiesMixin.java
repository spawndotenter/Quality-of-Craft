package com.qualityofcraft.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.qualityofcraft.Spectate;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Leaves out the player whose eyes you're looking through, instead of you. */
@Mixin(targets = Names.ENTITIES)
public abstract class EntitiesMixin {
    private static final String FOLLOWED = "Lnet/minecraft/client/Camera;entity()Lnet/minecraft/world/entity/Entity;";

    // The fourth time it asks is whether to draw you, which it does if the camera is yours.
    @ModifyExpressionValue(method = "extractVisibleEntities", at = {
            @At(value = "INVOKE", target = FOLLOWED, ordinal = 0),
            @At(value = "INVOKE", target = FOLLOWED, ordinal = 1),
            @At(value = "INVOKE", target = FOLLOWED, ordinal = 2)})
    private Entity qoc$followed(Entity you) {
        return Spectate.active ? Spectate.shown() : you;
    }
}
