package com.qualityofcraft;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

abstract class BaseScreen extends Screen {
    BaseScreen(Component title) {
        super(title);
    }

    protected abstract void draw(GuiGraphicsExtractor ctx, int mouseX, int mouseY);

    @Override
    public void extractRenderState(GuiGraphicsExtractor ctx, int mouseX, int mouseY, float delta) {
        draw(ctx, mouseX, mouseY);
    }

    /** Whether what's behind this screen comes in slowly instead of all at once. */
    protected abstract boolean fadesIn();

    protected abstract void darken(GuiGraphicsExtractor ctx);

    @Override
    public void extractBackground(GuiGraphicsExtractor ctx, int mouseX, int mouseY, float delta) {
        if (!fadesIn()) {
            super.extractBackground(ctx, mouseX, mouseY, delta);
            return;
        }
        if (minecraft.level == null) extractPanorama(ctx, delta);
        extractBlurredBackground(ctx);
        darken(ctx);
    }
}
