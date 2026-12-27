package com.qualityofcraft.mixin;

import com.qualityofcraft.MenuScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.GameOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The blur behind this mod's menu follows the mod's own settings. Other menus are left alone. */
@Mixin(GameOptions.class)
public abstract class GameOptionsMixin {
    @Inject(method = "getMenuBackgroundBlurrinessValue", at = @At("RETURN"), cancellable = true)
    private void qoc$blur(CallbackInfoReturnable<Integer> cir) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null && client.currentScreen instanceof MenuScreen menu) {
            cir.setReturnValue(menu.blurriness(cir.getReturnValue()));
        }
    }
}
