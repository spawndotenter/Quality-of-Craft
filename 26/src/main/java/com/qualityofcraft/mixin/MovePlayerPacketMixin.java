package com.qualityofcraft.mixin;

import com.qualityofcraft.Fly;
import com.qualityofcraft.NoFallDamage;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Every movement packet goes through this constructor. No Fall Damage marks falling ones as landed. */
@Mixin(ServerboundMovePlayerPacket.class)
public abstract class MovePlayerPacketMixin {
    @Shadow @Mutable @Final protected boolean onGround;

    @Inject(method = "<init>(DDDFFZZZZ)V", at = @At("RETURN"))
    private void qoc$noFall(double x, double y, double z, float yaw, float pitch, boolean ground,
            boolean horizontalCollision, boolean changePosition, boolean changeLook, CallbackInfo ci) {
        if (ground || Fly.dipping) return;
        if (NoFallDamage.spoofGround() || Fly.spoofGround()) this.onGround = true;
    }
}
