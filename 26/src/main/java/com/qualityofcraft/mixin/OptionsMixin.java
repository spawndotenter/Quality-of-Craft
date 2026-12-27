package com.qualityofcraft.mixin;

import com.qualityofcraft.MenuScreen;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The blur behind this mod's menu follows the mod's own settings. Other menus are left alone. */
@Mixin(Options.class)
public abstract class OptionsMixin {
    @Inject(method = "getMenuBackgroundBlurriness", at = @At("RETURN"), cancellable = true)
    private void qoc$blur(CallbackInfoReturnable<Integer> cir) {
        MenuScreen menu = MenuScreen.current();
        if (menu != null) cir.setReturnValue(menu.blurriness(cir.getReturnValue()));
    }
}
