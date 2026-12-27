package com.qualityofcraft;

import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

final class Draw {
    static void hud(Identifier id, Consumer<GuiGraphicsExtractor> element) {
        HudElementRegistry.addLast(id, (ctx, delta) -> element.accept(ctx));
    }

    static void image(GuiGraphicsExtractor ctx, Identifier image, int x, int y, float u, float v,
            int w, int h, int regionW, int regionH, int imageW, int imageH) {
        ctx.blit(RenderPipelines.GUI_TEXTURED, image, x, y, u, v, w, h, regionW, regionH, imageW, imageH);
    }

    static void image(GuiGraphicsExtractor ctx, Identifier image, int x, int y, float u, float v,
            int w, int h, int regionW, int regionH, int imageW, int imageH, int color) {
        ctx.blit(RenderPipelines.GUI_TEXTURED, image, x, y, u, v, w, h, regionW, regionH, imageW, imageH, color);
    }
}
