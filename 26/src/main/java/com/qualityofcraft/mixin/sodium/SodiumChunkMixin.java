package com.qualityofcraft.mixin.sodium;

import com.qualityofcraft.XRay;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** SectionCompilerMixin, for Sodium's own chunk builder. */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.compile.tasks.ChunkBuilderMeshingTask")
public abstract class SodiumChunkMixin {
    private static final String EXECUTE = "execute(Lnet/caffeinemc/mods/sodium/client/render/chunk/compile/ChunkBuildContext;"
            + "Lnet/caffeinemc/mods/sodium/client/util/task/CancellationToken;)"
            + "Lnet/caffeinemc/mods/sodium/client/render/chunk/compile/ChunkBuildOutput;";

    @Redirect(method = EXECUTE, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;isSolidRender()Z"))
    private boolean qoc$seeThrough(BlockState state) {
        return !XRay.hiding() && state.isSolidRender();
    }

    @Redirect(method = EXECUTE, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;hasBlockEntity()Z"))
    private boolean qoc$chests(BlockState state) {
        return !XRay.oresOnly() && state.hasBlockEntity();
    }
}
