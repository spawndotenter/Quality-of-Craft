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
}
