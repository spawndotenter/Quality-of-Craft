package com.qualityofcraft.mixin;

import com.qualityofcraft.XRay;
import net.minecraft.client.renderer.chunk.SectionCompiler;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** With X-Ray on, solid ground no longer hides the chunks behind it, and chests and the like can go too. */
@Mixin(SectionCompiler.class)
public abstract class SectionCompilerMixin {
    @Redirect(method = "compile", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;isSolidRender()Z"))
    private boolean qoc$seeThrough(BlockState state) {
        return !XRay.hiding() && state.isSolidRender();
    }

    @Redirect(method = "compile", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;hasBlockEntity()Z"))
    private boolean qoc$chests(BlockState state) {
        return !XRay.oresOnly() && state.hasBlockEntity();
    }
}
