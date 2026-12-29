package com.qualityofcraft.mixin;

import com.qualityofcraft.Spectate;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** The skin, light and swing of the hands you see while spectating come from the player they belong to. */
@Mixin(LevelExtractor.class)
public abstract class HandOwnerMixin {
    @ModifyArg(method = "extractPlayerState", index = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/extract/LevelExtractor;extractEntity(Lnet/minecraft/world/entity/Entity;F)Lnet/minecraft/client/renderer/entity/state/EntityRenderState;"))
    private Entity qoc$owner(Entity you) {
        return Spectate.active ? Spectate.shown() : you;
    }
}
