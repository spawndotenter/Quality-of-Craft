package com.qualityofcraft.mixin;

import com.qualityofcraft.Blink;
import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.network.protocol.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Blink holds back what tells the server where you are. */
@Mixin(ClientCommonPacketListenerImpl.class)
public abstract class ClientCommonPacketListenerMixin {
    @Inject(method = "send", at = @At("HEAD"), cancellable = true)
    private void qoc$hold(Packet<?> packet, CallbackInfo ci) {
        if (Blink.hold(packet)) ci.cancel();
    }
}
