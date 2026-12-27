package com.qualityofcraft.mixin;

import com.qualityofcraft.Hitboxes;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.Box;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** The game only looks for targets close to your line of sight. Big Hitboxes need a wider look. */
@Mixin(ClientPlayerEntity.class)
public abstract class ClientPlayerEntityMixin {
    @Redirect(method = "getCrosshairTarget(Lnet/minecraft/entity/Entity;DDF)Lnet/minecraft/util/hit/HitResult;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/util/math/Box;expand(DDD)Lnet/minecraft/util/math/Box;"))
    private static Box qoc$search(Box box, double x, double y, double z) {
        double more = Hitboxes.largestMargin();
        return box.expand(x + more, y + more, z + more);
    }
}
