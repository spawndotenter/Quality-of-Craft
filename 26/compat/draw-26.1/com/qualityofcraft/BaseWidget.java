package com.qualityofcraft;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;

abstract class BaseWidget extends AbstractWidget {
    BaseWidget(int x, int y, int width, int height, Component title) {
        super(x, y, width, height, title);
    }

    protected abstract void draw(GuiGraphicsExtractor ctx);

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor ctx, int mouseX, int mouseY, float delta) {
        draw(ctx);
    }
}
