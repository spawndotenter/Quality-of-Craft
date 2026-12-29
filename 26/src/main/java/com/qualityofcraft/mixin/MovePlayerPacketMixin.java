package com.qualityofcraft.mixin;

import com.qualityofcraft.Fly;
import com.qualityofcraft.NoFallDamage;
import com.qualityofcraft.Nudge;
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
    @Shadow @Mutable @Final protected double y;

    @Inject(method = "<init>(DDDFFZZZZ)V", at = @At("RETURN"))
    private void qoc$noFall(double x, double y, double z, float yaw, float pitch, boolean ground,
            boolean horizontalCollision, boolean changePosition, boolean changeLook, CallbackInfo ci) {
        if (Nudge.active() && changePosition) {
            this.y = Nudge.y();
            this.onGround = false;
            return;
        }
        if (ground) return;
        if (NoFallDamage.spoofGround() || Fly.spoofGround()) this.onGround = true;
    }
}
