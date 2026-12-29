package com.qualityofcraft;

import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;

final class Draw {
    static void hud(Identifier id, Consumer<GuiGraphicsExtractor> element) {
        HudElementRegistry.addLast(id, ctx -> element.accept(ctx));
    }

    /** The list of players moves down for the toast. Moving all of its layer works no matter which mod draws the list. */
    static void belowToast() {
        HudElementRegistry.replaceElement(VanillaHudElements.PLAYER_LIST, list -> new HudElement() {
            @Override
            public void update(DeltaTracker delta) {
                list.update(delta);
            }

            @Override
            public void extractRenderState(GuiGraphicsExtractor ctx) {
                ctx.pose().pushMatrix();
                ctx.pose().translate(0, Toast.room());
                list.extractRenderState(ctx);
                ctx.pose().popMatrix();
            }
        });
    }

    static void image(GuiGraphicsExtractor ctx, Identifier image, int x, int y, float u, float v,
            int w, int h, int regionW, int regionH, int imageW, int imageH) {
        ctx.blit(GuiPipeline.TEXTURED, image, x, y, u, v, w, h, regionW, regionH, imageW, imageH);
    }

    static void image(GuiGraphicsExtractor ctx, Identifier image, int x, int y, float u, float v,
            int w, int h, int regionW, int regionH, int imageW, int imageH, int color) {
        ctx.blit(GuiPipeline.TEXTURED, image, x, y, u, v, w, h, regionW, regionH, imageW, imageH, color);
    }

    static void sprite(GuiGraphicsExtractor ctx, Identifier sprite, int x, int y, int w, int h, int color) {
        ctx.blitSprite(GuiPipeline.TEXTURED, sprite, x, y, w, h, color);
    }

    /** The enabled modules are where the game shows your status effects, so those go to the left. */
    static void replaceEffects() {
        HudElementRegistry.replaceElement(VanillaHudElements.MOB_EFFECTS, effects -> new HudElement() {
            @Override
            public void update(DeltaTracker delta) {
                effects.update(delta);
            }

            @Override
            public void extractRenderState(GuiGraphicsExtractor ctx) {
                if (!EnabledList.isShown() && !Config.hideEffects) effects.extractRenderState(ctx);
            }
        });
    }
}
