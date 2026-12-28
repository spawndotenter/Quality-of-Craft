package com.qualityofcraft.mixin;

import com.qualityofcraft.Toast;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.ScoreboardObjective;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Moves the list of players down while this mod shows something at the top of the screen. */
@Mixin(PlayerListHud.class)
public abstract class PlayerListHudMixin {
    @Inject(method = "render", at = @At("HEAD"))
    private void qoc$down(DrawContext ctx, int width, Scoreboard scoreboard, ScoreboardObjective objective, CallbackInfo ci) {
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(0, Toast.room());
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void qoc$back(DrawContext ctx, int width, Scoreboard scoreboard, ScoreboardObjective objective, CallbackInfo ci) {
        ctx.getMatrices().popMatrix();
    }
}
