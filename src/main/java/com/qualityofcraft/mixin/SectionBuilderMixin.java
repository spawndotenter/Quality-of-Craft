package com.qualityofcraft.mixin;

import com.qualityofcraft.XRay;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.chunk.SectionBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** With X-Ray on, solid ground no longer hides the chunks behind it. */
@Mixin(SectionBuilder.class)
public abstract class SectionBuilderMixin {
    @Redirect(method = "build", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/block/BlockState;isOpaqueFullCube()Z"))
    private boolean qoc$seeThrough(BlockState state) {
        return !XRay.hiding() && state.isOpaqueFullCube();
    }
}
